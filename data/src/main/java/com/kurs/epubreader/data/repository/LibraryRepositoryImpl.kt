package com.kurs.epubreader.data.repository

import android.content.Context
import android.net.Uri
import com.kurs.epubreader.data.epub.EpubUnpacker
import com.kurs.epubreader.data.local.BookEntity
import com.kurs.epubreader.data.local.BooksDao
import com.kurs.epubreader.data.local.toDomain
import com.kurs.epubreader.data.parser.EpubMetadataParser
import com.kurs.epubreader.domain.model.Book
import com.kurs.epubreader.domain.repository.LibraryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val parser: EpubMetadataParser,
    private val booksDao: BooksDao,
) : LibraryRepository {
    override suspend fun getBooks(): List<Book> = booksDao.getAll().map { it.toDomain() }

    override suspend fun addBookFromEpub(uri: Uri): Book? {
        val bookId = "book_${System.currentTimeMillis()}"
        val bookDir = File(File(context.filesDir, "books"), bookId).apply { mkdirs() }
        val unpacked = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                EpubUnpacker.unpack(input, bookDir)
            } ?: false
        }.getOrDefault(false)
        if (!unpacked) {
            bookDir.deleteRecursively()
            return null
        }
        val metadata = parser.parse(bookDir) ?: run {
            bookDir.deleteRecursively()
            return null
        }
        val book = Book(
            id = bookId,
            title = metadata.title,
            author = metadata.author,
            progressPercent = 0,
            lastChapterIndex = 0,
            lastPageIndex = -1,
            totalPages = 0,
            localPath = bookDir.absolutePath,
        )
        booksDao.upsert(
            BookEntity(
                id = book.id,
                title = book.title,
                author = book.author,
                progressPercent = book.progressPercent,
                lastChapterIndex = book.lastChapterIndex,
                lastPageIndex = book.lastPageIndex,
                totalPages = book.totalPages,
                localPath = book.localPath,
                createdAt = System.currentTimeMillis(),
            ),
        )
        return book
    }

    override suspend fun updateReadingPosition(
        bookId: String,
        progressPercent: Int,
        chapterIndex: Int,
        pageIndex: Int,
        totalPages: Int,
    ) {
        booksDao.updateReadingPosition(
            bookId = bookId,
            progressPercent = progressPercent.coerceIn(0, 100),
            chapterIndex = chapterIndex.coerceAtLeast(0),
            pageIndex = pageIndex.coerceAtLeast(0),
            totalPages = totalPages.coerceAtLeast(0),
        )
    }
}
