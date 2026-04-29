package com.kurs.epubreader.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import com.kurs.epubreader.domain.usecase.GetReaderDocumentUseCase
import com.kurs.epubreader.domain.usecase.UpdateReadingPositionUseCase
import com.kurs.epubreader.core.resources.R as CoreR
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val navigator: Navigator,
    private val getReaderDocumentUseCase: GetReaderDocumentUseCase,
    private val updateReadingPositionUseCase: UpdateReadingPositionUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()
    private var lastSavedKey: String? = null
    private var currentBookId: String = ""
    private var currentLocalPath: String = ""

    private fun setReaderContext(bookId: String, localPath: String) {
        currentBookId = bookId
        currentLocalPath = localPath
    }

    private fun load(localPath: String) {
        viewModelScope.launch {
            _state.value = ReaderUiState.Loading
            lastSavedKey = null
            val documents = withContext(Dispatchers.IO) {
                getReaderDocumentUseCase.loadAllChapters(localPath)
            }
            _state.value = when {
                documents.isNullOrEmpty() -> ReaderUiState.Error(CoreR.string.reader_open_epub_failed)
                else -> ReaderUiState.Content(
                    chapterTitles = documents.map { it.chapterTitle },
                    chapters = documents.map { it.content },
                )
            }
        }
    }

    private fun onPaginationReady(
        totalPages: Int,
        chapterStartPages: List<Int>,
        initialChapterIndex: Int,
        initialPageIndex: Int,
        lastPage: Int,
    ) {
        val content = _state.value as? ReaderUiState.Content ?: return
        if (totalPages <= 0 || chapterStartPages.isEmpty()) return
        val targetPage = if (initialPageIndex >= 0) {
            initialPageIndex.coerceIn(0, lastPage)
        } else {
            val chapter = initialChapterIndex.coerceIn(0, chapterStartPages.lastIndex)
            chapterStartPages[chapter].coerceIn(0, lastPage)
        }
        val denominator = (totalPages - 1).coerceAtLeast(1)
        _state.value = content.copy(
            totalPages = totalPages,
            lastKnownProgressRatio = targetPage.toFloat() / denominator.toFloat(),
            previousTotalPages = totalPages,
            initialPositionApplied = true,
            pendingScrollPage = targetPage,
        )
    }

    private fun onTotalPagesChanged(totalPages: Int, currentPage: Int, lastPage: Int) {
        val content = _state.value as? ReaderUiState.Content ?: return
        if (totalPages <= 0) return
        if (!content.initialPositionApplied || content.previousTotalPages <= 0) {
            _state.value = content.copy(totalPages = totalPages, previousTotalPages = totalPages)
            return
        }
        if (totalPages == content.previousTotalPages) {
            _state.value = content.copy(totalPages = totalPages)
            return
        }
        val targetPage = (content.lastKnownProgressRatio * (totalPages - 1).coerceAtLeast(0).toFloat())
            .roundToInt()
            .coerceIn(0, lastPage)
        _state.value = content.copy(
            totalPages = totalPages,
            previousTotalPages = totalPages,
            pendingScrollPage = if (targetPage != currentPage) targetPage else null,
        )
    }

    private fun onPageChanged(page: Int, chapterStartPages: List<Int>) {
        val content = _state.value as? ReaderUiState.Content ?: return
        val safeTotalPages = content.totalPages.coerceAtLeast(1)
        val safePage = page.coerceIn(0, (safeTotalPages - 1).coerceAtLeast(0))
        val chapterIndex = chapterIndexForPage(safePage, chapterStartPages)
        val denominator = (safeTotalPages - 1).coerceAtLeast(1)
        _state.value = content.copy(
            currentChapterIndex = chapterIndex,
            appBarTitle = content.chapterTitles.getOrElse(chapterIndex) { "" },
            pageLabel = "${safePage + 1} / $safeTotalPages",
            sliderPage = safePage,
            lastKnownProgressRatio = safePage.toFloat() / denominator.toFloat(),
        )
    }

    private fun onSliderPageChanged(page: Int) {
        val content = _state.value as? ReaderUiState.Content ?: return
        _state.value = content.copy(sliderPage = page.coerceAtLeast(0))
    }

    private fun consumePendingScrollPage() {
        val content = _state.value as? ReaderUiState.Content ?: return
        if (content.pendingScrollPage == null) return
        _state.value = content.copy(pendingScrollPage = null)
    }

    private fun onBackClick() {
        navigator.pop()
    }

    private fun onSettingsClick() {
        navigator.goTo(NavKey.Settings)
    }

    private fun onTocClick() {
        val content = _state.value as? ReaderUiState.Content ?: return
        if (currentBookId.isBlank() || currentLocalPath.isBlank()) return
        navigator.goTo(
            NavKey.Toc(
                bookId = currentBookId,
                localPath = currentLocalPath,
                currentChapterIndex = content.currentChapterIndex,
            ),
        )
    }

    private fun onReaderPositionSettled() {
        val content = _state.value as? ReaderUiState.Content ?: return
        saveReadingPosition(
            bookId = currentBookId,
            chapterIndex = content.currentChapterIndex,
            currentPage = content.sliderPage,
            totalPages = content.totalPages,
        )
    }

    fun onEvent(event: ReaderUserEvent) {
        when (event) {
            is ReaderUserEvent.Initialize -> {
                setReaderContext(bookId = event.bookId, localPath = event.localPath)
                load(localPath = event.localPath)
            }
            ReaderUserEvent.BackClick -> onBackClick()
            ReaderUserEvent.TocClick -> onTocClick()
            ReaderUserEvent.SettingsClick -> onSettingsClick()
            is ReaderUserEvent.PaginationReady -> onPaginationReady(
                totalPages = event.totalPages,
                chapterStartPages = event.chapterStartPages,
                initialChapterIndex = event.initialChapterIndex,
                initialPageIndex = event.initialPageIndex,
                lastPage = event.lastPage,
            )
            is ReaderUserEvent.TotalPagesChanged -> onTotalPagesChanged(
                totalPages = event.totalPages,
                currentPage = event.currentPage,
                lastPage = event.lastPage,
            )
            is ReaderUserEvent.PageChanged -> onPageChanged(
                page = event.page,
                chapterStartPages = event.chapterStartPages,
            )
            is ReaderUserEvent.SliderPageChanged -> onSliderPageChanged(event.page)
            ReaderUserEvent.ConsumePendingScrollPage -> consumePendingScrollPage()
            ReaderUserEvent.ReaderPositionSettled -> onReaderPositionSettled()
        }
    }

    private fun saveReadingPosition(bookId: String, chapterIndex: Int, currentPage: Int, totalPages: Int) {
        if (bookId.isBlank() || totalPages <= 0) return
        val progress = (((currentPage + 1).coerceAtLeast(1).toFloat() / totalPages.toFloat()) * 100f).toInt()
        val saveKey = "$bookId:$chapterIndex:$currentPage:$totalPages:$progress"
        if (saveKey == lastSavedKey) return
        lastSavedKey = saveKey
        viewModelScope.launch {
            updateReadingPositionUseCase(
                bookId = bookId,
                progressPercent = progress,
                chapterIndex = chapterIndex,
                pageIndex = currentPage,
                totalPages = totalPages,
            )
        }
    }
}
