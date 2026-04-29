package com.kurs.epubreader.feature.toc

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import com.kurs.epubreader.domain.usecase.GetReaderDocumentUseCase
import com.kurs.epubreader.core.resources.R as CoreR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class TocViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val navigator: Navigator,
    private val getReaderDocumentUseCase: GetReaderDocumentUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<TocUiState>(TocUiState.Loading)
    val state: StateFlow<TocUiState> = _state.asStateFlow()
    private var currentBookId: String = ""
    private var currentLocalPath: String = ""

    fun load(bookId: String, localPath: String, currentChapterIndex: Int) {
        currentBookId = bookId
        currentLocalPath = localPath
        viewModelScope.launch {
            _state.value = TocUiState.Loading
            val chapters = withContext(Dispatchers.IO) {
                getReaderDocumentUseCase.loadAllChapters(localPath)?.map { it.chapterTitle }.orEmpty()
            }
            if (chapters.isEmpty()) {
                _state.value = TocUiState.Error(CoreR.string.toc_unavailable)
                return@launch
            }
            val items = chapters.mapIndexed { index, title ->
                val normalizedTitle = title.toDisplayChapterTitle(index)
                TocItemUi(
                    chapterIndex = index,
                    title = normalizedTitle,
                    level = chapterLevelFor(normalizedTitle),
                )
            }
            val selected = currentChapterIndex.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
            _state.value = TocUiState.Content(
                items = items,
                currentChapterIndex = selected,
            )
        }
    }

    fun onEvent(event: TocUserEvent) {
        when (event) {
            TocUserEvent.Back -> navigator.pop()
            is TocUserEvent.ItemClick -> {
                if (currentBookId.isBlank() || currentLocalPath.isBlank()) return
                navigator.replace(
                    NavKey.Reader(
                        bookId = currentBookId,
                        localPath = currentLocalPath,
                        initialChapterIndex = event.chapterIndex,
                        initialPageIndex = -1,
                    ),
                )
            }
            TocUserEvent.Retry -> {
                val currentState = _state.value as? TocUiState.Content ?: return
                _state.value = currentState
            }
        }
    }

    private fun chapterLevelFor(title: String): Int {
        val trimmed = title.trim()
        val prefix = trimmed.takeWhile { it.isDigit() || it == '.' }
        val dots = prefix.count { it == '.' }
        return dots.coerceIn(0, 4)
    }

    private fun String.toDisplayChapterTitle(index: Int): String {
        val value = trim()
        if (value.isBlank()) return appContext.getString(CoreR.string.toc_chapter_fallback, index + 1)
        val normalized = value.lowercase()
        if (normalized in setOf("unknown", "неизвестно", "untitled", "без названия")) {
            return appContext.getString(CoreR.string.toc_chapter_fallback, index + 1)
        }
        return value
    }
}
