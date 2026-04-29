package com.kurs.epubreader.feature.toc

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kurs.epubreader.core.resources.R as CoreR
import com.kurs.epubreader.core.ui.ErrorState
import com.kurs.epubreader.core.ui.LoadingState

@Composable
fun TocRoute(
    bookId: String,
    localPath: String,
    currentChapterIndex: Int,
    modifier: Modifier = Modifier,
    viewModel: TocViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(bookId, localPath, currentChapterIndex) {
        viewModel.load(
            bookId = bookId,
            localPath = localPath,
            currentChapterIndex = currentChapterIndex,
        )
    }
    TocScreen(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TocScreen(
    state: TocUiState,
    onEvent: (TocUserEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = CoreR.string.toc_title)) },
                navigationIcon = {
                    IconButton(onClick = { onEvent(TocUserEvent.Back) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = CoreR.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                ),
            )
        },
    ) { innerPadding ->
        when (state) {
            TocUiState.Loading -> {
                LoadingState(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                )
            }

            is TocUiState.Error -> {
                ErrorState(
                    message = stringResource(id = state.messageResId),
                    onRetry = { onEvent(TocUserEvent.Retry) },
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                )
            }

            is TocUiState.Content -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(state.items) { item ->
                        val isCurrent = item.chapterIndex == state.currentChapterIndex
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) {
                                        colors.surfaceVariant
                                    } else {
                                        colors.background
                                    },
                                )
                                .clickable {
                                    onEvent(TocUserEvent.ItemClick(item.chapterIndex))
                                },
                        ) {
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isCurrent) colors.onSurface else colors.onBackground,
                                    )
                                },
                                leadingContent = {
                                    if (isCurrent) {
                                        Icon(
                                            painter = painterResource(CoreR.drawable.ic_bookmark),
                                            contentDescription = null,
                                        )
                                    }
                                },
                                modifier = Modifier.padding(start = (16 + item.level * 16).dp),
                            )
                            HorizontalDivider(
                                modifier = Modifier.alpha(0.3f),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TocScreenPreview() {
    Surface {
        TocScreen(
            state = TocUiState.Content(
                items = listOf(
                    TocItemUi(0, "Test", 0),
                ),
                currentChapterIndex = 1,
            ),
            onEvent = {},
        )
    }
}
