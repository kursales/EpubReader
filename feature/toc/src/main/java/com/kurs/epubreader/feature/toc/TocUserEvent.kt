package com.kurs.epubreader.feature.toc

sealed interface TocUserEvent {
    data class ItemClick(val chapterIndex: Int) : TocUserEvent
    data object Back : TocUserEvent
    data object Retry : TocUserEvent
}
