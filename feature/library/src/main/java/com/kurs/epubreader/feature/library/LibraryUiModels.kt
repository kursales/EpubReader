package com.kurs.epubreader.feature.library

import com.kurs.epubreader.domain.model.Book

data class LibraryBookItemUi(
    val id: String,
    val title: String,
    val author: String,
    val progressPercent: Int,
    val lastChapterIndex: Int,
    val lastPageIndex: Int,
    val totalPages: Int,
    val localPath: String,
)

fun Book.toUi(): LibraryBookItemUi = LibraryBookItemUi(
    id = id,
    title = title,
    author = author,
    progressPercent = progressPercent,
    lastChapterIndex = lastChapterIndex,
    lastPageIndex = lastPageIndex,
    totalPages = totalPages,
    localPath = localPath,
)
