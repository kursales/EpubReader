package com.kurs.epubreader.domain.model

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val progressPercent: Int,
    val lastChapterIndex: Int,
    //-1 means no saved reading page
    val lastPageIndex: Int,
    val totalPages: Int,
    // Absolute path to the unpacked EPUB root directory
    val localPath: String,
)
