package com.kurs.epubreader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BooksDao {
    @Query("SELECT * FROM books ORDER BY createdAt DESC")
    suspend fun getAll(): List<BookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Query(
        "UPDATE books SET progressPercent = :progressPercent, lastChapterIndex = :chapterIndex, lastPageIndex = :pageIndex, totalPages = :totalPages WHERE id = :bookId",
    )
    suspend fun updateReadingPosition(
        bookId: String,
        progressPercent: Int,
        chapterIndex: Int,
        pageIndex: Int,
        totalPages: Int,
    )
}
