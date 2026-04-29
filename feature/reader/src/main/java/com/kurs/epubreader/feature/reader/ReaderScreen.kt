package com.kurs.epubreader.feature.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kurs.epubreader.domain.model.ReaderContentItem
import com.kurs.epubreader.domain.model.ReaderFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    bookId: String,
    localPath: String,
    initialChapterIndex: Int,
    initialPageIndex: Int,
    readerFontSizeSp: Float,
    readerFontFamily: ReaderFontFamily,
    modifier: Modifier = Modifier,
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(bookId, localPath) {
        viewModel.onEvent(ReaderUserEvent.Initialize(bookId = bookId, localPath = localPath))
    }
    ReaderScreenState(
        state = state,
        pagingResetKey = localPath,
        initialChapterIndex = initialChapterIndex,
        initialPageIndex = initialPageIndex,
        readerFontSizeSp = readerFontSizeSp,
        readerFontFamily = readerFontFamily,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderScreenState(
    state: ReaderUiState,
    pagingResetKey: String,
    initialChapterIndex: Int,
    initialPageIndex: Int,
    readerFontSizeSp: Float,
    readerFontFamily: ReaderFontFamily,
    onEvent: (ReaderUserEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is ReaderUiState.Loading, is ReaderUiState.Error -> {
            ReaderStatusScaffold(
                isLoading = state is ReaderUiState.Loading,
                errorMessage = (state as? ReaderUiState.Error)?.let { stringResource(id = it.messageResId) },
                onBackClick = { onEvent(ReaderUserEvent.BackClick) },
                modifier = modifier,
            )
        }
        is ReaderUiState.Content -> {
            ReaderContent(
                state = state,
                pagingResetKey = pagingResetKey,
                initialChapterIndex = initialChapterIndex,
                initialPageIndex = initialPageIndex,
                readerFontSizeSp = readerFontSizeSp,
                readerFontFamily = readerFontFamily,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
    }
}

@OptIn(ExperimentalTextApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ReaderContent(
    state: ReaderUiState.Content,
    pagingResetKey: String,
    initialChapterIndex: Int,
    initialPageIndex: Int,
    readerFontSizeSp: Float,
    readerFontFamily: ReaderFontFamily,
    onEvent: (ReaderUserEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val typography = MaterialTheme.typography
    var paginationFontSizeSp by remember { mutableFloatStateOf(readerFontSizeSp) }
    var paginationFontFamily by remember { mutableStateOf(readerFontFamily) }
    LaunchedEffect(readerFontSizeSp) {
        delay(250)
        paginationFontSizeSp = readerFontSizeSp
    }
    LaunchedEffect(readerFontFamily) {
        paginationFontFamily = readerFontFamily
    }
    val bodyStyle = remember(colors, typography, paginationFontSizeSp, paginationFontFamily) {
        typography.bodyMedium.copy(
            fontSize = paginationFontSizeSp.sp,
            lineHeight = (paginationFontSizeSp * 1.45f).sp,
            fontFamily = paginationFontFamily.toComposeFontFamily(),
            color = colors.onSurface,
        )
    }
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val sliderIsDragged by sliderInteractionSource.collectIsDraggedAsState()
    var sliderTargetPage by remember { mutableIntStateOf(state.sliderPage) }
    LaunchedEffect(state.sliderPage, sliderIsDragged) {
        if (!sliderIsDragged) {
            sliderTargetPage = state.sliderPage
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            ReaderTopBar(
                title = state.appBarTitle,
                currentChapterIndex = state.currentChapterIndex,
                onBackClick = { onEvent(ReaderUserEvent.BackClick) },
                onTocClick = { onEvent(ReaderUserEvent.TocClick) },
                onSettingsClick = { onEvent(ReaderUserEvent.SettingsClick) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth(),
        ) {
            val wPx = with(density) { maxWidth.roundToPx() }
            val hPx = with(density) { maxHeight.roundToPx() }
            val navReservePx = with(density) { 44.dp.roundToPx() }
            val hContent = (hPx - navReservePx).coerceAtLeast(1)
            val itemSpacingPx = with(density) { 8.dp.roundToPx() }
            val placeholderPaged = remember {
                PaginatedReaderBook(
                    pages = listOf(listOf(ReaderContentItem.Text("\u00A0"))),
                    chapterStartPages = listOf(0),
                )
            }
            var paged by remember(pagingResetKey) { mutableStateOf<PaginatedReaderBook?>(null) }
            LaunchedEffect(
                wPx,
                hContent,
                state.chapters,
                state.chapterTitles,
                bodyStyle,
                itemSpacingPx,
            ) {
                if (wPx <= 0 || hContent <= 0) {
                    paged = placeholderPaged
                    return@LaunchedEffect
                }
                val newPaged = withContext(Dispatchers.Default) {
                    paginateChaptersForViewport(
                        state.chapters,
                        textMeasurer = textMeasurer,
                        textStyle = bodyStyle,
                        maxWidthPx = wPx,
                        maxHeightPx = hContent,
                        itemSpacingPx = itemSpacingPx,
                    )
                }
                paged = newPaged
            }
            val effectivePaged = paged ?: placeholderPaged
            val lastPage = (effectivePaged.pages.size - 1).coerceAtLeast(0)
            val totalPages = effectivePaged.pages.size.coerceAtLeast(1)
            val pagerState = rememberPagerState(
                pageCount = { effectivePaged.pages.size.coerceAtLeast(1) },
            )
            ReaderSideEffects(
                state = state,
                pagingResetKey = pagingResetKey,
                initialChapterIndex = initialChapterIndex,
                initialPageIndex = initialPageIndex,
                wPx = wPx,
                hContent = hContent,
                paged = paged,
                chapterStartPages = effectivePaged.chapterStartPages,
                totalPages = totalPages,
                lastPage = lastPage,
                currentPagerPage = pagerState.currentPage,
                onEvent = onEvent,
                scrollToPage = pagerState::scrollToPage,
                pagerCurrentPageFlow = { snapshotFlow { pagerState.currentPage } },
            )
            val imageH = (maxHeight - with(density) { 44.dp }) * 0.42f
            if (paged == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.primary)
                }
                return@BoxWithConstraints
            }
            Column(Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    val pageItems = effectivePaged.pages.getOrElse(page) { emptyList() }
                    ReaderPage(
                        pageItems = pageItems,
                        bodyStyle = bodyStyle,
                        imageMaxHeight = imageH,
                        imageRequestForBytes = { bytes ->
                            coil.request.ImageRequest.Builder(context)
                                .data(bytes)
                                .crossfade(false)
                                .build()
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                ReaderBottomSlider(
                    sliderPage = state.sliderPage.toFloat(),
                    pageLabel = state.pageLabel,
                    lastPage = lastPage,
                    sliderIsDragged = sliderIsDragged,
                    interactionSource = sliderInteractionSource,
                    onValueChange = {
                        sliderTargetPage = it.toInt().coerceIn(0, lastPage)
                        onEvent(ReaderUserEvent.SliderPageChanged(sliderTargetPage))
                    },
                    onValueChangeFinished = {
                        val target = sliderTargetPage.coerceIn(0, lastPage)
                        if (target != pagerState.currentPage) {
                            scope.launch { pagerState.scrollToPage(target) }
                        }
                    },
                )
            }
        }
        }
    }
}

private fun ReaderFontFamily.toComposeFontFamily(): FontFamily = when (this) {
    ReaderFontFamily.Serif -> FontFamily.Serif
    ReaderFontFamily.SansSerif -> FontFamily.SansSerif
}

@Composable
private fun ReaderSideEffects(
    state: ReaderUiState.Content,
    pagingResetKey: String,
    initialChapterIndex: Int,
    initialPageIndex: Int,
    wPx: Int,
    hContent: Int,
    paged: PaginatedReaderBook?,
    chapterStartPages: List<Int>,
    totalPages: Int,
    lastPage: Int,
    currentPagerPage: Int,
    onEvent: (ReaderUserEvent) -> Unit,
    scrollToPage: suspend (Int) -> Unit,
    pagerCurrentPageFlow: () -> kotlinx.coroutines.flow.Flow<Int>,
) {
    LaunchedEffect(totalPages, currentPagerPage, lastPage) {
        onEvent(
            ReaderUserEvent.TotalPagesChanged(
                totalPages = totalPages,
                currentPage = currentPagerPage,
                lastPage = lastPage,
            ),
        )
    }
    LaunchedEffect(
        pagingResetKey,
        initialChapterIndex,
        initialPageIndex,
        wPx,
        hContent,
        paged,
        chapterStartPages,
        totalPages,
        lastPage,
    ) {
        if (paged != null && chapterStartPages.isNotEmpty() && wPx > 0 && hContent > 0) {
            onEvent(
                ReaderUserEvent.PaginationReady(
                    totalPages = totalPages,
                    chapterStartPages = chapterStartPages,
                    initialChapterIndex = initialChapterIndex,
                    initialPageIndex = initialPageIndex,
                    lastPage = lastPage,
                ),
            )
        }
    }
    LaunchedEffect(state.pendingScrollPage, lastPage) {
        val pending = state.pendingScrollPage ?: return@LaunchedEffect
        val target = pending.coerceIn(0, lastPage)
        if (target != currentPagerPage) {
            scrollToPage(target)
        }
        onEvent(ReaderUserEvent.ConsumePendingScrollPage)
    }
    LaunchedEffect(chapterStartPages, lastPage) {
        pagerCurrentPageFlow()
            .map { it.coerceIn(0, lastPage) }
            .distinctUntilChanged()
            .collect { page ->
                onEvent(ReaderUserEvent.PageChanged(page = page, chapterStartPages = chapterStartPages))
            }
    }
    LaunchedEffect(
        state.sliderPage,
        state.currentChapterIndex,
        state.initialPositionApplied,
    ) {
        if (state.initialPositionApplied) {
            onEvent(ReaderUserEvent.ReaderPositionSettled)
        }
    }
}
