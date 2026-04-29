package com.kurs.epubreader.domain.usecase

import com.kurs.epubreader.domain.repository.LibraryRepository
import javax.inject.Inject

class UpdateReadingPositionUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {
    suspend operator fun invoke(
        bookId: String,
        progressPercent: Int,
        chapterIndex: Int,
        pageIndex: Int,
        totalPages: Int,
    ) {
        repository.updateReadingPosition(
            bookId = bookId,
            progressPercent = progressPercent,
            chapterIndex = chapterIndex,
            pageIndex = pageIndex,
            totalPages = totalPages,
        )
    }
}
