package com.kurs.epubreader.domain.usecase

import com.kurs.epubreader.domain.model.Book
import com.kurs.epubreader.domain.repository.LibraryRepository
import javax.inject.Inject

class GetBooksUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {
    suspend operator fun invoke(): List<Book> = repository.getBooks()
}
