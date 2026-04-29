package com.kurs.epubreader.feature.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun BookDetailsRoute(
    bookId: String,
    reloadKey: Any? = null,
    onBackClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: BookDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(bookId, reloadKey) {
        viewModel.load(bookId)
    }

    val contentState = state ?: return
    BookDetailsScreen(
        state = contentState,
        onBackClick = onBackClick,
        onContinueClick = viewModel::onContinueClick,
        onChooseChapterClick = viewModel::onChooseChapterClick,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}
