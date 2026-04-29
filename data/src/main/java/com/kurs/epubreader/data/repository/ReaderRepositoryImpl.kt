package com.kurs.epubreader.data.repository

import com.kurs.epubreader.data.parser.EpubDocumentParser
import com.kurs.epubreader.domain.model.ReaderDocument
import com.kurs.epubreader.domain.repository.ReaderRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class ReaderRepositoryImpl @Inject constructor(
    private val parser: EpubDocumentParser,
) : ReaderRepository {
    private val chaptersCache = ConcurrentHashMap<String, List<ReaderDocument>>()
    private val cacheMutex = Mutex()
    private val uuidLikeRegex = Regex(
        pattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    )

    override suspend fun loadDocument(localPath: String): ReaderDocument? {
        val chapters = loadAllReadableChapters(localPath)
        return chapters?.firstOrNull()
    }

    override suspend fun loadReadableChapterAt(localPath: String, chapterIndex: Int): ReaderDocument? {
        chaptersCache[localPath]?.let { cached ->
            return cached
                .map(::sanitizeDocument)
                .getOrNull(chapterIndex.coerceAtLeast(0))
        }
        return parser.parseReadableChapterAt(localPath, chapterIndex)?.let(::sanitizeDocument)
    }

    override suspend fun loadAllReadableChapters(localPath: String): List<ReaderDocument>? {
        chaptersCache[localPath]?.let { cached ->
            val sanitizedCached = cached.map(::sanitizeDocument)
            chaptersCache[localPath] = sanitizedCached
            return sanitizedCached
        }
        return cacheMutex.withLock {
            chaptersCache[localPath]?.let { cached ->
                val sanitizedCached = cached.map(::sanitizeDocument)
                chaptersCache[localPath] = sanitizedCached
                return@withLock sanitizedCached
            }
            val parsed = parser.parseAllReadableChapters(localPath) ?: return@withLock null
            val sanitizedParsed = parsed.map(::sanitizeDocument)
            chaptersCache[localPath] = sanitizedParsed
            sanitizedParsed
        }
    }

    private fun sanitizeDocument(document: ReaderDocument): ReaderDocument {
        val cleanedTitle = if (uuidLikeRegex.matches(document.chapterTitle.trim())) "Глава" else document.chapterTitle
        val cleanedContent = document.content.filterNot { item ->
            val text = (item as? com.kurs.epubreader.domain.model.ReaderContentItem.Text)?.value?.trim()
            text != null && uuidLikeRegex.matches(text)
        }
        return document.copy(
            chapterTitle = cleanedTitle,
            content = cleanedContent,
        )
    }
}
