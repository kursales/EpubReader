package com.kurs.epubreader.domain.model

data class ReaderDocument(
    val chapterTitle: String,
    val content: List<ReaderContentItem>,
)

sealed interface ReaderContentItem {
    data class Text(val value: String) : ReaderContentItem
    data class Image(val bytes: ByteArray) : ReaderContentItem
}
