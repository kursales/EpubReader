package com.kurs.epubreader.domain.usecase

import android.net.Uri
import com.kurs.epubreader.domain.model.Book
import com.kurs.epubreader.domain.repository.LibraryRepository
import javax.inject.Inject

class AddBookFromEpubUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {
    suspend operator fun invoke(uri: Uri): Book? = repository.addBookFromEpub(uri)
}
