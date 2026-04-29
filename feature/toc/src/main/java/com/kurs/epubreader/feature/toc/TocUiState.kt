package com.kurs.epubreader.feature.toc

sealed interface TocUiState {
    data object Loading : TocUiState
    data class Content(
        val items: List<TocItemUi>,
        val currentChapterIndex: Int,
    ) : TocUiState
    data class Error(val messageResId: Int) : TocUiState
}

data class TocItemUi(
    val chapterIndex: Int,
    val title: String,
    val level: Int,
)
