package com.kurs.epubreader.feature.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.kurs.epubreader.domain.model.ReaderContentItem

data class PaginatedReaderBook(
    val pages: List<List<ReaderContentItem>>,
    val chapterStartPages: List<Int>,
)

/** Upper bound for text measure [Constraints.maxHeight] (must stay small; device-specific limits apply). */
private const val MEASURE_MAX_TEXT_BLOCK_HEIGHT = 3000
private const val TEXT_HEIGHT_CACHE_LIMIT = 2048

fun paginateChaptersForViewport(
    chapters: List<List<ReaderContentItem>>,
    textMeasurer: TextMeasurer,
    textStyle: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
    itemSpacingPx: Int,
    dropCapExtraPx: Int = 40,
    imageMaxHeightRatio: Float = 0.42f,
    dropCapUsedLayoutPx: Int = 20,
): PaginatedReaderBook {
    val w = maxWidthPx.coerceAtLeast(1)
    val h = maxHeightPx.coerceAtLeast(1)
    if (w <= 0 || h <= 0) {
        return PaginatedReaderBook(pages = listOf(emptyList()), chapterStartPages = listOf(0))
    }
    if (chapters.isEmpty() || chapters.all { it.isEmpty() }) {
        return PaginatedReaderBook(
            pages = listOf(listOf(ReaderContentItem.Text("\u00A0"))),
            chapterStartPages = listOf(0),
        )
    }

    val imageH = (h * imageMaxHeightRatio).toInt().coerceIn(1, h)
    val oneLineH = textMeasurer.measure(
        text = AnnotatedString("Ay"),
        style = textStyle,
        constraints = Constraints(maxWidth = w, maxHeight = h),
    ).size.height

    val textHeightCache = object : LinkedHashMap<String, Int>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>): Boolean {
            return size > TEXT_HEIGHT_CACHE_LIMIT
        }
    }

    fun textH(s: String): Int = if (s.isEmpty()) {
        0
    } else {
        textHeightCache[s] ?: textMeasurer.measure(
            text = AnnotatedString(s),
            style = textStyle,
            softWrap = true,
            overflow = TextOverflow.Clip,
            maxLines = Int.MAX_VALUE,
            constraints = Constraints(maxWidth = w, maxHeight = MEASURE_MAX_TEXT_BLOCK_HEIGHT),
        ).size.height.also { measuredHeight ->
            textHeightCache[s] = measuredHeight
        }
    }

    data class FitResult(val length: Int, val height: Int)

    fun fitLen(s: String, maxH: Int): FitResult {
        if (s.isEmpty() || maxH < oneLineH) {
            return FitResult(length = 0, height = 0)
        }
        var lo = 0
        var hi = s.length
        var bestHeight = 0
        while (lo < hi) {
            val m = (lo + hi + 1) ushr 1
            val measuredHeight = textH(s.substring(0, m))
            if (measuredHeight <= maxH) {
                lo = m
                bestHeight = measuredHeight
            } else {
                hi = m - 1
            }
        }
        if (lo in 1 until s.length) {
            val pre = s.substring(0, lo)
            val sp = maxOf(pre.lastIndexOf(' '), pre.lastIndexOf('\n'))
            if (sp > lo / 3) {
                val adjustedLength = (sp + 1).coerceIn(0, s.length)
                return FitResult(length = adjustedLength, height = textH(s.substring(0, adjustedLength)))
            }
        }
        if (lo > 0 && bestHeight == 0) {
            bestHeight = textH(s.substring(0, lo))
        }
        return FitResult(length = lo, height = bestHeight)
    }

    val pages = mutableListOf<MutableList<ReaderContentItem>>()
    val chapterStartPages = mutableListOf<Int>()
    var current = mutableListOf<ReaderContentItem>()
    var used = 0
    var needGap = false
    var firstText = true
    var firstChapter = true

    fun rem(): Int {
        var v = h - used
        if (needGap) v -= itemSpacingPx
        return v.coerceAtLeast(0)
    }

    fun flush() {
        if (current.isNotEmpty()) {
            pages.add(current)
            current = mutableListOf()
        }
        used = 0
        needGap = false
        firstText = true
    }

    for (ch in chapters) {
        if (!firstChapter) {
            flush()
        }
        firstChapter = false
        chapterStartPages.add(pages.size)
        for (it in ch) {
            when (it) {
                is ReaderContentItem.Image -> {
                    var needH = (if (needGap) itemSpacingPx else 0) + minOf(imageH, h)
                    if (rem() < needH) {
                        flush()
                    }
                    needH = (if (needGap) itemSpacingPx else 0) + minOf(imageH, h)
                    if (rem() < needH) {
                        continue
                    }
                    if (needGap) {
                        used += itemSpacingPx
                    }
                    current.add(it)
                    used += minOf(imageH, h)
                    needGap = true
                    firstText = true
                }
                is ReaderContentItem.Text -> {
                    var rest = it.value
                    if (rest.isEmpty()) continue
                    while (rest.isNotEmpty()) {
                        var budget = rem() - (if (firstText) dropCapExtraPx else 0)
                        if (budget < oneLineH) {
                            flush()
                            budget = rem() - (if (firstText) dropCapExtraPx else 0)
                        }
                        if (budget < oneLineH) {
                            break
                        }
                        var fit = fitLen(rest, budget)
                        var n = fit.length
                        if (n == 0) {
                            n = 1
                            fit = FitResult(length = n, height = textH(rest.substring(0, n)))
                        }
                        val p = rest.substring(0, n)
                        if (needGap) {
                            used += itemSpacingPx
                        }
                        val wasFirst = firstText
                        current.add(ReaderContentItem.Text(p))
                        used += fit.height + (if (wasFirst) dropCapUsedLayoutPx else 0)
                        needGap = true
                        firstText = false
                        rest = rest.substring(n)
                    }
                }
            }
        }
    }
    if (current.isNotEmpty()) {
        pages.add(current)
    }
    if (pages.isEmpty()) {
        pages.add(mutableListOf(ReaderContentItem.Text("\u00A0")))
    }
    if (chapterStartPages.isEmpty()) {
        chapterStartPages.add(0)
    }
    return PaginatedReaderBook(
        pages = pages.map { it.toList() },
        chapterStartPages = chapterStartPages,
    )
}
