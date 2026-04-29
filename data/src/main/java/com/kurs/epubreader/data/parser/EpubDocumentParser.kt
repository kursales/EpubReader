package com.kurs.epubreader.data.parser

import com.kurs.epubreader.domain.model.ReaderContentItem
import com.kurs.epubreader.domain.model.ReaderDocument
import java.io.File
import javax.inject.Inject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

private typealias EntryLoader = (String) -> ByteArray?

class EpubDocumentParser @Inject constructor() {
    /** [localPath] must be the root directory of an unpacked EPUB (same as [Book.localPath]). */
    fun parse(localPath: String): ReaderDocument? {
        val context = parseContext(localPath) ?: return null
        val loadEntry = context.loadEntry
        val packageDir = context.packageDir
        val packageData = context.packageData

        packageData.spineIdRefs.forEach { idRef ->
            val href = packageData.manifest[idRef] ?: return@forEach
            val chapter = tryLoadReadableChapter(loadEntry, packageDir, href) ?: return@forEach
            return ReaderDocument(
                chapterTitle = chapter.title ?: "Глава",
                content = chapter.content,
            )
        }

        return ReaderDocument(
            chapterTitle = "Глава",
            content = listOf(ReaderContentItem.Text("Нет текста для отображения")),
        )
    }

    fun parseReadableChapterAt(localPath: String, chapterIndex: Int): ReaderDocument? {
        val context = parseContext(localPath) ?: return null
        val targetIndex = chapterIndex.coerceAtLeast(0)
        var readableIndex = 0
        context.packageData.spineIdRefs.forEach { idRef ->
            val href = context.packageData.manifest[idRef] ?: return@forEach
            val chapter = tryLoadReadableChapter(context.loadEntry, context.packageDir, href) ?: return@forEach
            if (readableIndex == targetIndex) {
                return ReaderDocument(
                    chapterTitle = chapter.title ?: "Глава",
                    content = chapter.content,
                )
            }
            readableIndex++
        }
        return null
    }

    /**
     * All spine items with any extractable text ([p], [h1]–[h6]) and/or images, in spine order.
     */
    fun parseAllReadableChapters(localPath: String): List<ReaderDocument>? {
        val context = parseContext(localPath) ?: return null
        val loadEntry = context.loadEntry
        val packageDir = context.packageDir
        val packageData = context.packageData
        val fromSpine = collectReadableChapters(loadEntry, packageDir, packageData)
        val fromIndex = collectReadableChaptersFromIndex(loadEntry, packageDir, packageData)
        if (fromIndex.size > fromSpine.size) return fromIndex
        if (fromSpine.isNotEmpty()) return fromSpine

        val fallback = resolveFirstReadableChapter(loadEntry, packageDir, packageData)
        return listOf(
            if (fallback != null) {
                ReaderDocument(
                    chapterTitle = fallback.title ?: "Глава",
                    content = fallback.content,
                )
            } else {
                ReaderDocument(
                    chapterTitle = "Глава",
                    content = listOf(ReaderContentItem.Text("Нет текста для отображения")),
                )
            },
        )
    }

    private fun parseContext(localPath: String): ParseContext? {
        val root = File(localPath)
        if (!root.isDirectory) return null
        val loadEntry = directoryLoader(root)
        val containerBytes = loadEntry("META-INF/container.xml") ?: return null
        val opfPath = parseRootFilePath(containerBytes.decodeToString())?.normalizeZipPath() ?: return null
        val opfBytes = loadEntry(opfPath) ?: return null
        val packageDir = opfPath.substringBeforeLast('/', "")
        val packageData = parsePackage(opfBytes.decodeToString()) ?: return null
        return ParseContext(
            loadEntry = loadEntry,
            packageDir = packageDir,
            packageData = packageData,
        )
    }

    private fun collectReadableChapters(
        loadEntry: EntryLoader,
        packageDir: String,
        packageData: EpubPackageData,
    ): List<ReaderDocument> = buildList {
        for ((index, idRef) in packageData.spineIdRefs.withIndex()) {
            val href = packageData.manifest[idRef] ?: continue
            val chapter = tryLoadReadableChapter(loadEntry, packageDir, href) ?: continue
            add(
                ReaderDocument(
                    chapterTitle = chapter.title ?: "Глава ${index + 1}",
                    content = chapter.content,
                ),
            )
        }
    }

    private fun collectReadableChaptersFromIndex(
        loadEntry: EntryLoader,
        packageDir: String,
        packageData: EpubPackageData,
    ): List<ReaderDocument> {
        val candidateIndexHrefs = linkedSetOf<String>()
        packageData.spineIdRefs.forEach { idRef ->
            val href = packageData.manifest[idRef] ?: return@forEach
            if (looksLikeIndexFile(href)) {
                candidateIndexHrefs.add(href)
            }
        }
        packageData.manifestMeta.values.forEach { item ->
            if (item.properties.contains("nav", ignoreCase = true) || looksLikeIndexFile(item.href)) {
                candidateIndexHrefs.add(item.href)
            }
        }
        if (candidateIndexHrefs.isEmpty()) return emptyList()

        val chapterLinks = linkedSetOf<ResolvedChapterLink>()
        candidateIndexHrefs.forEach { indexHref ->
            val indexPath = joinZipPath(packageDir, indexHref.normalizeZipPath())
            val indexBytes = loadEntry(indexPath) ?: return@forEach
            val indexXml = indexBytes.decodeToString()
            val indexDir = indexPath.substringBeforeLast('/', "")
            extractChapterLinks(indexXml).forEach { link ->
                val cleanHref = link.href.substringBefore('#').trim()
                if (cleanHref.isBlank() || isExternalHref(cleanHref)) return@forEach
                val resolvedPath = resolveZipHref(indexDir, cleanHref)
                if (resolvedPath == indexPath) return@forEach
                chapterLinks.add(
                    ResolvedChapterLink(
                        path = resolvedPath,
                        title = link.title.takeIf { it.isNotBlank() },
                    ),
                )
            }
        }

        if (chapterLinks.isEmpty()) return emptyList()
        return chapterLinks.mapNotNull { link ->
            val chapter = tryLoadReadableChapter(loadEntry, packageDir, link.path) ?: return@mapNotNull null
            ReaderDocument(
                chapterTitle = link.title ?: chapter.title ?: "Глава",
                content = chapter.content,
            )
        }
    }

    private fun directoryLoader(root: File): EntryLoader {
        val rootCanon = root.canonicalFile
        val prefix = rootCanon.absolutePath + File.separator
        return load@{ relativePath ->
            val norm = relativePath.normalizeZipPath().trimStart('/')
            if (norm.isBlank()) return@load null
            val target = File(rootCanon, norm)
            if (!target.isFile) return@load null
            val canon = target.canonicalFile
            if (canon.absolutePath != rootCanon.absolutePath && !canon.absolutePath.startsWith(prefix)) {
                return@load null
            }
            runCatching { target.readBytes() }.getOrNull()
        }
    }

    private fun parseRootFilePath(containerXml: String): String? {
        val parser = newParser(containerXml)
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.endsWith("rootfile", ignoreCase = true)) {
                return parser.getAttributeValue(null, "full-path")
                    ?: parser.getAttributeValue(null, "fullPath")
            }
            eventType = parser.next()
        }
        return null
    }

    private fun parsePackage(opfXml: String): EpubPackageData? {
        val parser = newParser(opfXml)
        val manifest = mutableMapOf<String, String>()
        val manifestMeta = mutableMapOf<String, ManifestItem>()
        val spineIdRefs = mutableListOf<String>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.substringAfter(':').lowercase()) {
                    "item" -> {
                        val id = parser.getAttributeValue(null, "id")
                        val href = parser.getAttributeValue(null, "href")
                        val mediaType = parser.getAttributeValue(null, "media-type").orEmpty()
                        val properties = parser.getAttributeValue(null, "properties").orEmpty()
                        if (!id.isNullOrBlank() && !href.isNullOrBlank()) {
                            manifest[id] = href
                            manifestMeta[id] = ManifestItem(
                                href = href,
                                mediaType = mediaType,
                                properties = properties,
                            )
                        }
                    }
                    "itemref" -> {
                        val idRef = parser.getAttributeValue(null, "idref")
                        if (!idRef.isNullOrBlank()) {
                            spineIdRefs.add(idRef)
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (spineIdRefs.isEmpty()) return null
        return EpubPackageData(
            manifest = manifest,
            manifestMeta = manifestMeta,
            spineIdRefs = spineIdRefs,
        )
    }

    private fun parseTitle(chapterXml: String): String? {
        val parser = newParser(chapterXml)
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.substringAfter(':').equals("title", ignoreCase = true)) {
                val text = normalizeChapterTitle(parser.nextText())
                if (text != null) return text
            }
            eventType = parser.next()
        }
        return parseHeadingTitle(chapterXml)
    }

    private fun parseHeadingTitle(chapterXml: String): String? {
        val parser = newParser(chapterXml)
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                val name = parser.xmlLocalName().lowercase()
                if (name in blockTextTags) {
                    val titleBuilder = StringBuilder()
                    appendPlainTextFromSubtree(parser, titleBuilder)
                    val normalized = normalizeChapterTitle(titleBuilder.toString())
                    if (normalized != null) return normalized
                }
            }
            eventType = parser.next()
        }
        return null
    }

    private fun extractChapterLinks(xml: String): List<IndexChapterLink> {
        val parser = newParser(xml)
        val links = mutableListOf<IndexChapterLink>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.xmlLocalName().equals("a", ignoreCase = true)) {
                val href = parser.getAttributeValue(null, "href")?.trim().orEmpty()
                if (href.isNotBlank() && !isExternalHref(href) && !href.startsWith("#")) {
                    val titleBuilder = StringBuilder()
                    appendPlainTextFromSubtree(parser, titleBuilder)
                    val title = titleBuilder.toString().stripHtml().decodeHtmlEntities().trim()
                    links.add(IndexChapterLink(href = href, title = title))
                }
            }
            eventType = parser.next()
        }
        return links
    }

    private fun normalizeChapterTitle(rawTitle: String?): String? {
        val normalized = rawTitle.orEmpty().decodeHtmlEntities().trim()
        if (normalized.isBlank()) return null
        val simplified = normalized.lowercase()
        if (simplified in setOf("unknown", "неизвестно", "untitled", "без названия")) return null
        if (uuidLikeTitleRegex.matches(normalized)) return null
        return normalized
    }

    private val uuidLikeTitleRegex = Regex(
        pattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    )

    private fun looksLikeIndexFile(href: String): Boolean {
        val lower = href.lowercase()
        return "toc" in lower || "index" in lower || "contents" in lower || "nav" in lower
    }

    private fun isExternalHref(href: String): Boolean {
        val lower = href.lowercase()
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("mailto:") ||
            lower.startsWith("tel:")
    }

    private fun newParser(xml: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newPullParser().apply { setInput(xml.reader()) }
    }

    private fun joinZipPath(baseDir: String, relative: String): String {
        if (baseDir.isBlank()) return relative.normalizeZipPath()
        return "$baseDir/${relative.normalizeZipPath()}".normalizeZipPath()
    }

    private fun resolveZipHref(chapterDir: String, href: String): String {
        val baseParts = chapterDir.split('/').filter { it.isNotEmpty() }.toMutableList()
        val rel = href.normalizeZipPath().trimStart('/')
        for (segment in rel.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (baseParts.isNotEmpty()) baseParts.removeAt(baseParts.lastIndex)
                else -> baseParts.add(segment)
            }
        }
        return baseParts.joinToString("/")
    }

    private fun tryLoadReadableChapter(
        loadEntry: EntryLoader,
        packageDir: String,
        href: String,
    ): ParsedChapter? {
        val contentPath = joinZipPath(packageDir, href.normalizeZipPath())
        val chapterBytes = loadEntry(contentPath) ?: return null
        val chapterXml = chapterBytes.decodeToString()
        val content = extractContentItems(chapterXml, contentPath, loadEntry)
        if (content.isEmpty()) return null
        return ParsedChapter(
            title = parseTitle(chapterXml),
            content = content,
        )
    }

    private fun resolveFirstReadableChapter(
        loadEntry: EntryLoader,
        packageDir: String,
        packageData: EpubPackageData,
    ): ParsedChapter? {
        packageData.spineIdRefs.forEach { idRef ->
            val href = packageData.manifest[idRef] ?: return@forEach
            if (!href.contains("chapters/", ignoreCase = true)) return@forEach
            tryLoadReadableChapter(loadEntry, packageDir, href)?.let { return it }
        }

        packageData.spineIdRefs.forEach { idRef ->
            val href = packageData.manifest[idRef] ?: return@forEach
            tryLoadReadableChapter(loadEntry, packageDir, href)?.let { return it }
        }
        return null
    }

    private fun String.normalizeZipPath(): String = replace('\\', '/').trimStart('/')

    private fun extractContentItems(
        chapterXml: String,
        chapterPath: String,
        loadEntry: EntryLoader,
    ): List<ReaderContentItem> {
        return runCatching { extractContentItemsInDocumentOrder(chapterXml, chapterPath, loadEntry) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: extractContentItemsRegex(chapterXml, chapterPath, loadEntry)
    }

    /**
     * XHTML/HTML in true document order. Fixes images inside [div] / [figure] / between [p] (regex path put those at the end).
     */
    private fun extractContentItemsInDocumentOrder(
        chapterXml: String,
        chapterPath: String,
        loadEntry: EntryLoader,
    ): List<ReaderContentItem> {
        val chapterDir = chapterPath.substringBeforeLast('/', "")
        val items = mutableListOf<ReaderContentItem>()
        val parser = newParser(chapterXml)
        if (!advanceToBodyOrContentRoot(parser)) {
            return emptyList()
        }
        if (parser.eventType != XmlPullParser.START_TAG) {
            return emptyList()
        }
        val root = parser.xmlLocalName().lowercase()
        if (root in blockTextTags) {
            parseBlockWithInlineImages(parser, items, chapterDir, loadEntry, root)
        } else {
            parseElementChildren(parser, items, chapterDir, loadEntry)
        }
        return items
    }

    private val flowContainerTags = setOf(
        "html", "body", "div", "section", "article", "main", "aside", "header", "footer", "nav",
        "blockquote", "center", "figure", "figcaption", "li", "dd", "dt",
        "td", "th", "tr", "tbody", "thead", "tfoot", "table", "ol", "ul", "pre",
    )

    private val blockTextTags = setOf("p", "h1", "h2", "h3", "h4", "h5", "h6")

    private val skipEntirelyTags = setOf("head", "script", "style", "title", "meta", "link", "noscript")

    private fun XmlPullParser.xmlLocalName(): String {
        val n = name ?: return ""
        return n.substringAfterLast(':', n)
    }

    private fun advanceToBodyOrContentRoot(parser: XmlPullParser): Boolean {
        var e = parser.eventType
        if (e == XmlPullParser.START_DOCUMENT) {
            e = parser.next()
        }
        val contentRoots = blockTextTags + setOf(
            "body", "html", "div", "section", "article", "main", "blockquote", "figure",
        )
        while (e != XmlPullParser.END_DOCUMENT) {
            if (e == XmlPullParser.START_TAG) {
                when (parser.xmlLocalName().lowercase()) {
                    in contentRoots -> return true
                    "head" -> skipElementSubtree(parser)
                }
            }
            e = parser.next()
        }
        return false
    }

    private fun skipElementSubtree(parser: XmlPullParser) {
        if (parser.eventType != XmlPullParser.START_TAG) return
        val name = parser.xmlLocalName()
        val depth0 = parser.depth
        var e = parser.next()
        while (e != XmlPullParser.END_DOCUMENT) {
            if (e == XmlPullParser.END_TAG && parser.depth == depth0 && parser.xmlLocalName().equals(name, true)) {
                return
            }
            e = parser.next()
        }
    }

    /**
     * [parser] is on START of a container; walks children until the matching end tag. Does not read past the end tag.
     */
    private fun parseElementChildren(
        parser: XmlPullParser,
        items: MutableList<ReaderContentItem>,
        chapterDir: String,
        loadEntry: EntryLoader,
    ) {
        if (parser.eventType != XmlPullParser.START_TAG) return
        val containerName = parser.xmlLocalName()
        val containerDepth = parser.depth
        var e = parser.next()
        while (e != XmlPullParser.END_DOCUMENT) {
            if (e == XmlPullParser.END_TAG &&
                parser.depth == containerDepth &&
                parser.xmlLocalName().equals(containerName, ignoreCase = true)
            ) {
                return
            }
            when (e) {
                XmlPullParser.START_TAG -> {
                    val n = parser.xmlLocalName().lowercase()
                    when {
                        n in blockTextTags -> {
                            parseBlockWithInlineImages(parser, items, chapterDir, loadEntry, n)
                        }
                        n in flowContainerTags -> {
                            parseElementChildren(parser, items, chapterDir, loadEntry)
                        }
                        n == "img" -> {
                            addImageFromXmlEvent(parser, chapterDir, loadEntry, items)
                            skipElementSubtree(parser)
                        }
                        n in skipEntirelyTags -> {
                            skipElementSubtree(parser)
                        }
                        else -> {
                            skipElementSubtree(parser)
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF -> {
                    val raw = parser.text
                    if (!raw.isNullOrBlank()) {
                        val t = raw
                            .replace(Regex("[ \t]+"), " ")
                            .replace(Regex("\n+"), " ")
                            .trim()
                        if (t.isNotEmpty()) {
                            addTextItemIfReadable(items, t.decodeHtmlEntities())
                        }
                    }
                }
            }
            e = parser.next()
        }
    }

    private fun addImageFromXmlEvent(
        parser: XmlPullParser,
        chapterDir: String,
        loadEntry: EntryLoader,
        items: MutableList<ReaderContentItem>,
    ) {
        val src = listOf(
            parser.getAttributeValue(null, "src"),
            parser.getAttributeValue("http://www.w3.org/1999/xlink", "href"),
        ).firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
        if (src.isNotEmpty()) {
            addImageBySrc(src, chapterDir, loadEntry, items)
        }
    }

    /**
     * On START of [p] or [h1]–[h6]; leaves parser on the matching END tag of that block.
     */
    private fun parseBlockWithInlineImages(
        parser: XmlPullParser,
        items: MutableList<ReaderContentItem>,
        chapterDir: String,
        loadEntry: EntryLoader,
        blockTag: String,
    ) {
        val startDepth = parser.depth
        val tag = blockTag.lowercase()
        if (parser.eventType != XmlPullParser.START_TAG) return
        var e = parser.next()
        val sb = StringBuilder()
        fun flush() {
            if (sb.isNotEmpty()) {
                val t = sb.toString().stripHtml().decodeHtmlEntities().trim()
                if (t.isNotEmpty()) {
                    addTextItemIfReadable(items, t)
                }
                sb.clear()
            }
        }
        while (e != XmlPullParser.END_DOCUMENT) {
            if (e == XmlPullParser.END_TAG &&
                parser.xmlLocalName().equals(tag, ignoreCase = true) &&
                parser.depth == startDepth
            ) {
                flush()
                return
            }
            when (e) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF -> {
                    sb.append(parser.text)
                }
                XmlPullParser.START_TAG -> {
                    when (parser.xmlLocalName().lowercase()) {
                        "img" -> {
                            flush()
                            addImageFromXmlEvent(parser, chapterDir, loadEntry, items)
                            skipElementSubtree(parser)
                        }
                        "br" -> {
                            sb.append('\n')
                            skipElementSubtree(parser)
                        }
                        else -> {
                            appendPlainTextFromSubtree(parser, sb)
                        }
                    }
                }
            }
            e = parser.next()
        }
    }

    /**
     * [parser] is on a START of an inline element; appends all descendant text, leaves on its END.
     */
    private fun appendPlainTextFromSubtree(parser: XmlPullParser, out: StringBuilder) {
        if (parser.eventType != XmlPullParser.START_TAG) return
        val n = parser.xmlLocalName()
        val d0 = parser.depth
        if (n.equals("br", ignoreCase = true)) {
            out.append('\n')
            skipElementSubtree(parser)
            return
        }
        var e = parser.next()
        while (e != XmlPullParser.END_DOCUMENT) {
            if (e == XmlPullParser.END_TAG && parser.depth == d0 && parser.xmlLocalName().equals(n, ignoreCase = true)) {
                return
            }
            when (e) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF -> out.append(parser.text)
                XmlPullParser.START_TAG -> {
                    when (parser.xmlLocalName().lowercase()) {
                        "br" -> {
                            out.append('\n')
                            skipElementSubtree(parser)
                        }
                        else -> appendPlainTextFromSubtree(parser, out)
                    }
                }
            }
            e = parser.next()
        }
    }

    private val imgInFragmentRe = Regex(
        """<img\b[^>]*\s*src\s*=\s*(?:"(?<a>[^"]+)"|'(?<b>[^']+)'|(?<c>[^\s>]+))""",
        RegexOption.IGNORE_CASE,
    )

    private fun appendBlockInDocumentOrder(
        blockInner: String,
        chapterDir: String,
        loadEntry: EntryLoader,
        items: MutableList<ReaderContentItem>,
    ) {
        val imgMatches = imgInFragmentRe.findAll(blockInner)
            .mapNotNull { m ->
                val src = listOfNotNull(
                    m.groups["a"]?.value,
                    m.groups["b"]?.value,
                    m.groups["c"]?.value,
                ).firstOrNull()?.trim().orEmpty()
                if (src.isBlank()) {
                    return@mapNotNull null
                }
                m.range to src
            }
            .sortedBy { it.first.first }

        if (imgMatches.none()) {
            val text = blockInner.stripHtml().decodeHtmlEntities().trim()
            if (text.isNotBlank()) {
                addTextItemIfReadable(items, text)
            }
            return
        }

        var from = 0
        for ((range, src) in imgMatches) {
            val before = if (from <= range.first) {
                blockInner.substring(from, range.first)
            } else {
                ""
            }
            val t = before.stripHtml().decodeHtmlEntities().trim()
            if (t.isNotBlank()) {
                addTextItemIfReadable(items, t)
            }
            addImageBySrc(src, chapterDir, loadEntry, items)
            from = range.last + 1
        }
        if (from < blockInner.length) {
            val after = blockInner.substring(from)
            val t2 = after.stripHtml().decodeHtmlEntities().trim()
            if (t2.isNotBlank()) {
                addTextItemIfReadable(items, t2)
            }
        }
    }

    private fun extractContentItemsRegex(
        chapterXml: String,
        chapterPath: String,
        loadEntry: EntryLoader,
    ): List<ReaderContentItem> {
        val chapterDir = chapterPath.substringBeforeLast('/', "")
        val items = mutableListOf<ReaderContentItem>()
        val blockRe = Regex(
            """<((?:[pP]|[hH][1-6]))\b[^>]*>(.*?)</\1>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        val blockInnerRanges = mutableListOf<IntRange>()
        for (m in blockRe.findAll(chapterXml)) {
            val inner = m.groups[2]?.value.orEmpty()
            m.groups[2]?.range?.let { blockInnerRanges.add(it) }
            appendBlockInDocumentOrder(inner, chapterDir, loadEntry, items)
        }
        val imgTagRe = Regex(
            """<img\b[^>]*\s*src\s*=\s*(?:"(?<a>[^"]+)"|'(?<b>[^']+)'|(?<c>[^\s>]+))""",
            RegexOption.IGNORE_CASE,
        )
        for (m in imgTagRe.findAll(chapterXml)) {
            if (blockInnerRanges.any { inner ->
                    inner.first <= m.range.first && m.range.last <= inner.last
                }
            ) {
                continue
            }
            val rawSrc = listOfNotNull(
                m.groups["a"]?.value,
                m.groups["b"]?.value,
                m.groups["c"]?.value,
            ).firstOrNull()?.trim().orEmpty()
            addImageBySrc(rawSrc, chapterDir, loadEntry, items)
        }
        val svgImageRe = Regex(
            """<(?:[A-Za-z]+:)?image\b[^>]*\b(?:xlink:)?href\s*=\s*(?:"(?<a>[^"]+)"|'(?<b>[^']+)'|(?<c>[^\s>]+))""",
            RegexOption.IGNORE_CASE,
        )
        for (m in svgImageRe.findAll(chapterXml)) {
            if (blockInnerRanges.any { inner ->
                    inner.first <= m.range.first && m.range.last <= inner.last
                }
            ) {
                continue
            }
            val rawSrc = listOfNotNull(
                m.groups["a"]?.value,
                m.groups["b"]?.value,
                m.groups["c"]?.value,
            ).firstOrNull()?.trim().orEmpty()
            addImageBySrc(rawSrc, chapterDir, loadEntry, items)
        }
        return items
    }

    private fun addImageBySrc(
        rawSrc: String,
        chapterDir: String,
        loadEntry: EntryLoader,
        items: MutableList<ReaderContentItem>,
    ) {
        if (rawSrc.isBlank() || rawSrc.startsWith("data:", ignoreCase = true)) return
        val imagePath = resolveZipHref(chapterDir, rawSrc.decodeSrcForPath())
        val imageBytes = loadEntry(imagePath) ?: return
        if (imageBytes.isNotEmpty()) {
            items.add(ReaderContentItem.Image(imageBytes))
        }
    }

    private fun addTextItemIfReadable(items: MutableList<ReaderContentItem>, text: String) {
        val normalized = text.trim()
        if (normalized.isEmpty()) return
        if (uuidLikeTitleRegex.matches(normalized)) return
        items.add(ReaderContentItem.Text(normalized))
    }

    private fun String.decodeSrcForPath(): String = trim().decodeHtmlEntities()

    private fun String.stripHtml(): String = replace(Regex("<[^>]+>"), " ")
        .replace(Regex("\\s+"), " ")

    private fun String.decodeHtmlEntities(): String = this
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    private data class EpubPackageData(
        val manifest: Map<String, String>,
        val manifestMeta: Map<String, ManifestItem>,
        val spineIdRefs: List<String>,
    )

    private data class ManifestItem(
        val href: String,
        val mediaType: String,
        val properties: String,
    )

    private data class IndexChapterLink(
        val href: String,
        val title: String,
    )

    private data class ResolvedChapterLink(
        val path: String,
        val title: String?,
    )

    private data class ParsedChapter(
        val title: String?,
        val content: List<ReaderContentItem>,
    )

    private data class ParseContext(
        val loadEntry: EntryLoader,
        val packageDir: String,
        val packageData: EpubPackageData,
    )
}
