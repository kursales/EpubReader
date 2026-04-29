package com.kurs.epubreader.domain.repository

import android.net.Uri
import com.kurs.epubreader.domain.model.Book

interface LibraryRepository {
    suspend fun getBooks(): List<Book>
    suspend fun addBookFromEpub(uri: Uri): Book?
    suspend fun updateReadingPosition(
        bookId: String,
        progressPercent: Int,
        chapterIndex: Int,
        pageIndex: Int,
        totalPages: Int,
    )
}
