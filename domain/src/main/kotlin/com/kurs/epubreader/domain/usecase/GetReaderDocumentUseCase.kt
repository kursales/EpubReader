package com.kurs.epubreader.domain.usecase

import com.kurs.epubreader.domain.model.ReaderDocument
import com.kurs.epubreader.domain.repository.ReaderRepository
import javax.inject.Inject

class GetReaderDocumentUseCase @Inject constructor(
    private val repository: ReaderRepository,
) {
    suspend operator fun invoke(localPath: String): ReaderDocument? = repository.loadDocument(localPath)
    suspend fun loadChapterAt(localPath: String, chapterIndex: Int): ReaderDocument? =
        repository.loadReadableChapterAt(localPath, chapterIndex)

    suspend fun loadAllChapters(localPath: String): List<ReaderDocument>? =
        repository.loadAllReadableChapters(localPath)
}
