package com.kurs.epubreader.domain.navigation

sealed interface NavKey {
    data object Library : NavKey
    data class BookDetails(val bookId: String) : NavKey
    data class Reader(
        val bookId: String,
        val localPath: String,
        val initialChapterIndex: Int = 0,
        val initialPageIndex: Int = -1,
    ) : NavKey
    data class Toc(
        val bookId: String,
        val localPath: String,
        val currentChapterIndex: Int,
    ) : NavKey
    data object Settings : NavKey
}
