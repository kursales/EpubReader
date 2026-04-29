package com.kurs.epubreader.domain.repository

import com.kurs.epubreader.domain.model.ReaderDocument

interface ReaderRepository {
    suspend fun loadDocument(localPath: String): ReaderDocument?
    suspend fun loadReadableChapterAt(localPath: String, chapterIndex: Int): ReaderDocument?

    /** Spine-ordered chapters with extractable `<p>` text; never empty for a valid unpacked EPUB dir. */
    suspend fun loadAllReadableChapters(localPath: String): List<ReaderDocument>?
}
