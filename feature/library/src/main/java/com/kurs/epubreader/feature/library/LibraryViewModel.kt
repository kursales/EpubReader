package com.kurs.epubreader.feature.library

import android.net.Uri
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import com.kurs.epubreader.domain.model.ReaderFontFamily
import com.kurs.epubreader.domain.usecase.AddBookFromEpubUseCase
import com.kurs.epubreader.domain.usecase.GetBooksUseCase
import com.kurs.epubreader.domain.usecase.GetReaderDocumentUseCase
import com.kurs.epubreader.domain.usecase.GetReaderSettingsUseCase
import com.kurs.epubreader.domain.usecase.UpdateReadingPositionUseCase
import android.content.Context
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryListUiState(
    val books: List<LibraryBookItemUi> = emptyList(),
    val isLoading: Boolean = false,
    val isAddBookSheetVisible: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val navigator: Navigator,
    private val getBooksUseCase: GetBooksUseCase,
    private val addBookFromEpubUseCase: AddBookFromEpubUseCase,
    private val getReaderDocumentUseCase: GetReaderDocumentUseCase,
    private val updateReadingPositionUseCase: UpdateReadingPositionUseCase,
    private val getReaderSettingsUseCase: GetReaderSettingsUseCase,
) : ViewModel() {

    private var fontSizeRecalcJob: Job? = null
    private var lastKnownReaderTypography: ReaderTypographySettings? = null
    private val _state = MutableStateFlow(LibraryListUiState())
    val state: StateFlow<LibraryListUiState> = _state.asStateFlow()

    init {
        observeReaderFontSettings()
        loadBooks(showLoading = true)
    }

    fun addBookFromEpub(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching { addBookFromEpubUseCase(uri) }
            val isSuccess = result.getOrNull() != null
            _state.value = _state.value.copy(
                isAddBookSheetVisible = false,
                errorMessage = if (isSuccess) null else "Не удалось добавить книгу. Проверьте EPUB-файл.",
            )
            if (isSuccess) {
                loadBooks(showLoading = true)
            }
        }
    }

    fun onBookClick(bookId: String) {
        navigator.goTo(NavKey.BookDetails(bookId))
    }

    fun onAddBookClick() {
        _state.value = _state.value.copy(isAddBookSheetVisible = true)
    }

    fun onAddBookSheetDismiss() {
        _state.value = _state.value.copy(isAddBookSheetVisible = false)
    }

    fun onErrorDialogDismiss() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun onSettingsClick() {
        navigator.goTo(NavKey.Settings)
    }

    fun refreshBooks() {
        loadBooks(showLoading = false)
    }

    private fun onReaderTypographyChanged(newTypography: ReaderTypographySettings) {
        if (newTypography.fontSizeSp <= 0f) return
        val oldTypography = lastKnownReaderTypography
        lastKnownReaderTypography = newTypography
        if (oldTypography == null || oldTypography == newTypography) return
        fontSizeRecalcJob?.cancel()
        fontSizeRecalcJob = viewModelScope.launch {
            delay(200)
            withContext(Dispatchers.Default) {
                recalculateBooksPagination(newTypography = newTypography)
            }
            loadBooks(showLoading = false)
        }
    }

    private fun observeReaderFontSettings() {
        viewModelScope.launch {
            getReaderSettingsUseCase()
                .distinctUntilChanged()
                .collect { settings ->
                    onReaderTypographyChanged(
                        ReaderTypographySettings(
                            fontSizeSp = settings.fontSizeSp,
                            fontFamily = settings.fontFamily,
                        ),
                    )
                }
        }
    }

    private suspend fun recalculateBooksPagination(newTypography: ReaderTypographySettings) {
        val books = getBooksUseCase()
        if (books.isEmpty()) return

        val metrics = appContext.resources.displayMetrics
        val density = Density(metrics.density)
        val widthPx = metrics.widthPixels.coerceAtLeast(1)
        val navReservePx = with(density) { 44.dp.roundToPx() }
        val pageHeightPx = (metrics.heightPixels - navReservePx).coerceAtLeast(1)
        val itemSpacingPx = with(density) { 8.dp.roundToPx() }

        val textMeasurer = TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(appContext),
            defaultDensity = density,
            defaultLayoutDirection = LayoutDirection.Ltr,
            cacheSize = 64,
        )
        val textStyle = TextStyle(
            fontSize = newTypography.fontSizeSp.sp,
            lineHeight = (newTypography.fontSizeSp * 1.45f).sp,
            fontFamily = newTypography.fontFamily.toComposeFontFamily(),
        )

        books.forEach { book ->
            if (book.lastPageIndex < 0 || book.totalPages <= 0) return@forEach
            val documents = getReaderDocumentUseCase.loadAllChapters(book.localPath) ?: return@forEach
            if (documents.isEmpty()) return@forEach
            val chapters = documents.map { it.content }
            val paged = paginateChaptersForViewport(
                chapters = chapters,
                textMeasurer = textMeasurer,
                textStyle = textStyle,
                maxWidthPx = widthPx,
                maxHeightPx = pageHeightPx,
                itemSpacingPx = itemSpacingPx,
            )
            val newTotalPages = paged.pages.size.coerceAtLeast(1)
            val oldDenominator = (book.totalPages - 1).coerceAtLeast(1)
            val progressRatio = book.lastPageIndex.toFloat() / oldDenominator.toFloat()
            val newPageIndex = (progressRatio * (newTotalPages - 1).toFloat())
                .roundToInt()
                .coerceIn(0, newTotalPages - 1)
            val newProgressPercent = (((newPageIndex + 1).toFloat() / newTotalPages.toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)

            updateReadingPositionUseCase(
                bookId = book.id,
                progressPercent = newProgressPercent,
                chapterIndex = chapterIndexForPage(newPageIndex, paged.chapterStartPages),
                pageIndex = newPageIndex,
                totalPages = newTotalPages,
            )
        }
    }

    private fun chapterIndexForPage(globalPage: Int, chapterStartPages: List<Int>): Int {
        if (chapterStartPages.isEmpty()) return 0
        var idx = 0
        for (i in chapterStartPages.indices) {
            if (globalPage >= chapterStartPages[i]) idx = i
        }
        return idx
    }

    private fun loadBooks(showLoading: Boolean) {
        viewModelScope.launch {
            if (showLoading) {
                _state.value = _state.value.copy(isLoading = true)
            }
            val books = getBooksUseCase().map { it.toUi() }
            _state.value = _state.value.copy(
                books = books,
                isLoading = false,
            )
        }
    }

    private fun ReaderFontFamily.toComposeFontFamily(): FontFamily = when (this) {
        ReaderFontFamily.Serif -> FontFamily.Serif
        ReaderFontFamily.SansSerif -> FontFamily.SansSerif
    }

    private data class ReaderTypographySettings(
        val fontSizeSp: Float,
        val fontFamily: ReaderFontFamily,
    )
}
