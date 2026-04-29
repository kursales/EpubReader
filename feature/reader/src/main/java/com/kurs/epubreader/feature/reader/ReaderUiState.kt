package com.kurs.epubreader.feature.reader

import com.kurs.epubreader.domain.model.ReaderContentItem

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Content(
        val chapterTitles: List<String>,
        val chapters: List<List<ReaderContentItem>>,
        val appBarTitle: String = "",
        val pageLabel: String = "\u2014",
        val sliderPage: Int = 0,
        val currentChapterIndex: Int = 0,
        val totalPages: Int = 1,
        val lastKnownProgressRatio: Float = 0f,
        val previousTotalPages: Int = 0,
        val initialPositionApplied: Boolean = false,
        val pendingScrollPage: Int? = null,
    ) : ReaderUiState
    data class Error(val messageResId: Int) : ReaderUiState
}
