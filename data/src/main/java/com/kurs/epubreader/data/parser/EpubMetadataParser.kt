package com.kurs.epubreader.data.parser

import java.io.File
import javax.inject.Inject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class EpubMetadata(
    val title: String,
    val author: String,
)

class EpubMetadataParser @Inject constructor() {

    /** Reads metadata from an unpacked EPUB root directory (after [com.kurs.epubreader.data.epub.EpubUnpacker.unpack]). */
    fun parse(directory: File): EpubMetadata? {
        return runCatching {
            if (!directory.isDirectory) return null
            val containerFile = File(directory, "META-INF/container.xml")
            if (!containerFile.isFile || !isFileUnderRoot(containerFile, directory)) return null
            val opfRelative = parseRootFilePath(containerFile.readText()) ?: return null
            val opfFile = File(directory, opfRelative.normalizeZipPath())
            if (!opfFile.isFile || !isFileUnderRoot(opfFile, directory)) return null
            parseOpfMetadata(opfFile.readText())
        }.getOrNull()
    }

    private fun isFileUnderRoot(file: File, root: File): Boolean {
        val f = file.canonicalFile
        val r = root.canonicalFile
        val prefix = r.absolutePath + File.separator
        return f.absolutePath == r.absolutePath || f.absolutePath.startsWith(prefix)
    }

    private fun parseRootFilePath(containerXml: String): String? {
        val parser = newParser(containerXml)
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.endsWith("rootfile", ignoreCase = true)) {
                return parser.getAttributeValue(null, "full-path") ?: parser.getAttributeValue(null, "fullPath")
            }
            eventType = parser.next()
        }
        return null
    }

    private fun parseOpfMetadata(opfXml: String): EpubMetadata {
        val parser = newParser(opfXml)
        var title: String? = null
        var author: String? = null
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.substringAfter(':').lowercase()) {
                    "title" -> if (title.isNullOrBlank()) title = parser.nextText().trim()
                    "creator" -> if (author.isNullOrBlank()) author = parser.nextText().trim()
                }
            }
            eventType = parser.next()
        }
        return EpubMetadata(
            title = title.takeUnless { it.isNullOrBlank() } ?: "��� ��������",
            author = author.takeUnless { it.isNullOrBlank() } ?: "����� ����������",
        )
    }

    private fun newParser(xml: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newPullParser().apply { setInput(xml.reader()) }
    }

    private fun String.normalizeZipPath(): String = replace('\\', '/').trimStart('/')
}
