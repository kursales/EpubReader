package com.kurs.epubreader.feature.reader

sealed interface ReaderUserEvent {
    data class Initialize(val bookId: String, val localPath: String) : ReaderUserEvent
    data object BackClick : ReaderUserEvent
    data object TocClick : ReaderUserEvent
    data object SettingsClick : ReaderUserEvent
    data class PaginationReady(
        val totalPages: Int,
        val chapterStartPages: List<Int>,
        val initialChapterIndex: Int,
        val initialPageIndex: Int,
        val lastPage: Int,
    ) : ReaderUserEvent
    data class TotalPagesChanged(
        val totalPages: Int,
        val currentPage: Int,
        val lastPage: Int,
    ) : ReaderUserEvent
    data class PageChanged(val page: Int, val chapterStartPages: List<Int>) : ReaderUserEvent
    data class SliderPageChanged(val page: Int) : ReaderUserEvent
    data object ConsumePendingScrollPage : ReaderUserEvent
    data object ReaderPositionSettled : ReaderUserEvent
}
