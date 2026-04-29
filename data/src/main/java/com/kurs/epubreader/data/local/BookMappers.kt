package com.kurs.epubreader.data.local

import com.kurs.epubreader.domain.model.Book

fun BookEntity.toDomain(): Book = Book(
    id = id,
    title = title,
    author = author,
    progressPercent = progressPercent,
    lastChapterIndex = lastChapterIndex,
    lastPageIndex = lastPageIndex,
    totalPages = totalPages,
    localPath = localPath,
)
