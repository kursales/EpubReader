package com.kurs.epubreader.feature.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kurs.epubreader.core.resources.R as CoreR
import com.kurs.epubreader.core.ui.ErrorState
import com.kurs.epubreader.core.ui.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderStatusScaffold(
    isLoading: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val title = if (isLoading) {
        stringResource(id = CoreR.string.loading)
    } else {
        stringResource(id = CoreR.string.error_title)
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.labelSmall) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = CoreR.string.reader_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                ),
            )
        },
    ) { inner ->
        if (isLoading) {
            LoadingState(
                modifier = Modifier
                    .padding(inner)
                    .fillMaxSize(),
            )
        } else {
            ErrorState(
                message = errorMessage.orEmpty(),
                onRetry = null,
                modifier = Modifier
                    .padding(inner)
                    .fillMaxSize(),
            )
        }
    }
}
