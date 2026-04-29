package com.kurs.epubreader.feature.details

data class BookDetailsUiState(
    val title: String,
    val author: String,
    val progressPercent: Int,
    val currentPage: Int,
    val totalPages: Int,
    val hasSavedPosition: Boolean,
    val loading: Boolean = false,
)
