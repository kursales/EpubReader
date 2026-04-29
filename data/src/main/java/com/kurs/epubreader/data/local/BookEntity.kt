package com.kurs.epubreader.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val progressPercent: Int,
    val lastChapterIndex: Int,
    val lastPageIndex: Int,
    val totalPages: Int,
    val localPath: String,
    val createdAt: Long,
)
