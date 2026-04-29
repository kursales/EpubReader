package com.kurs.epubreader.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import com.kurs.epubreader.domain.usecase.GetBooksUseCase
import com.kurs.epubreader.feature.library.LibraryBookItemUi
import com.kurs.epubreader.feature.library.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class BookDetailsViewModel @Inject constructor(
    private val navigator: Navigator,
    private val getBooksUseCase: GetBooksUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<BookDetailsUiState?>(null)
    val state: StateFlow<BookDetailsUiState?> = _state.asStateFlow()

    private var currentBook: LibraryBookItemUi? = null
    private var currentBookId: String? = null

    fun load(bookId: String) {
        currentBookId = bookId
        viewModelScope.launch {
            val book = getBooksUseCase().firstOrNull { it.id == bookId }?.toUi()
            currentBook = book
            _state.value = book?.toDetailsState()
        }
    }

    fun onContinueClick() {
        val bookId = currentBookId ?: currentBook?.id ?: return
        viewModelScope.launch {
            val latestBook = getBooksUseCase().firstOrNull { it.id == bookId }?.toUi() ?: return@launch
            currentBook = latestBook
            _state.value = latestBook.toDetailsState()
            navigator.goTo(
                NavKey.Reader(
                    bookId = latestBook.id,
                    localPath = latestBook.localPath,
                    initialChapterIndex = latestBook.lastChapterIndex.coerceAtLeast(0),
                    initialPageIndex = latestBook.lastPageIndex.coerceAtLeast(0),
                ),
            )
        }
    }

    fun onChooseChapterClick() {
        val book = currentBook ?: return
        navigator.goTo(
            NavKey.Toc(
                bookId = book.id,
                localPath = book.localPath,
                currentChapterIndex = book.lastChapterIndex.coerceAtLeast(0),
            ),
        )
    }

    private fun LibraryBookItemUi.toDetailsState(): BookDetailsUiState {
        val hasSavedPosition = lastPageIndex >= 0
        return BookDetailsUiState(
            title = title.replace(" ", "\n"),
            author = author,
            progressPercent = progressPercent,
            currentPage = (lastPageIndex + 1).coerceAtLeast(1),
            totalPages = totalPages,
            hasSavedPosition = hasSavedPosition,
        )
    }
}
