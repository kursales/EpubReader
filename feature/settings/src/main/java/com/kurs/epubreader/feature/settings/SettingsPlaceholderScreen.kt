package com.kurs.epubreader.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kurs.epubreader.core.resources.R as CoreR

enum class AppThemeOption {
    System,
    Light,
    Dark,
}

enum class AppFontFamilyOption {
    Serif,
    SansSerif,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsUserEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = CoreR.string.settings_reading_title)) },
                navigationIcon = {
                    IconButton(onClick = { onEvent(SettingsUserEvent.BackClick) }) {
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
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = stringResource(id = CoreR.string.settings_preview_page),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground,
            )
            ReaderPreview(
                themeOption = state.themeOption,
                fontSizeSp = state.fontSizeSp,
                fontFamily = state.fontFamily,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = CoreR.string.settings_app_theme),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onBackground,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeOption.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = state.themeOption == option,
                            onClick = { onEvent(SettingsUserEvent.ThemeSelected(option)) },
                            shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppThemeOption.entries.size,
                            ),
                            label = {
                                Text(
                                    when (option) {
                                        AppThemeOption.System -> stringResource(id = CoreR.string.settings_theme_system)
                                        AppThemeOption.Light -> stringResource(id = CoreR.string.settings_theme_light)
                                        AppThemeOption.Dark -> stringResource(id = CoreR.string.settings_theme_dark)
                                    },
                                )
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = CoreR.string.settings_text_size),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onBackground,
                    )
                    Text(
                        text = stringResource(id = CoreR.string.settings_size_sp, state.fontSizeSp.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary,
                    )
                }
                Slider(
                    value = state.fontSizeSp,
                    onValueChange = { newSize ->
                        onEvent(SettingsUserEvent.FontSizeChanged(newSize))
                    },
                    valueRange = 14f..28f,
                    steps = 13,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = CoreR.string.settings_font_family),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onBackground,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppFontFamilyOption.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = state.fontFamily == option,
                            onClick = { onEvent(SettingsUserEvent.FontFamilySelected(option)) },
                            shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppFontFamilyOption.entries.size,
                            ),
                            label = {
                                Text(
                                    when (option) {
                                        AppFontFamilyOption.Serif -> stringResource(id = CoreR.string.settings_font_serif)
                                        AppFontFamilyOption.SansSerif -> stringResource(id = CoreR.string.settings_font_sans)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderPreview(
    themeOption: AppThemeOption,
    fontSizeSp: Float,
    fontFamily: AppFontFamilyOption,
) {
    val materialColors = MaterialTheme.colorScheme
    val previewBackground = when (themeOption) {
        AppThemeOption.System -> materialColors.surface
        AppThemeOption.Light -> Color(0xFFFFFBFE)
        AppThemeOption.Dark -> Color(0xFF171316)
    }
    val previewTextColor = when (themeOption) {
        AppThemeOption.System -> materialColors.onSurface
        AppThemeOption.Light -> Color(0xFF1F1B20)
        AppThemeOption.Dark -> Color(0xFFF1DEE7)
    }
    val previewFontFamily = when (fontFamily) {
        AppFontFamilyOption.Serif -> FontFamily.Serif
        AppFontFamilyOption.SansSerif -> FontFamily.SansSerif
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(previewBackground)
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(id = CoreR.string.settings_preview_text),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.45f).sp,
                    color = previewTextColor,
                    fontFamily = previewFontFamily,
                ),
            )
        }
    }
}
