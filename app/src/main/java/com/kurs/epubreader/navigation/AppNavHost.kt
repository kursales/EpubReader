package com.kurs.epubreader.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import com.kurs.epubreader.feature.details.BookDetailsRoute
import com.kurs.epubreader.feature.library.LibraryScreen
import com.kurs.epubreader.feature.reader.ReaderScreen
import com.kurs.epubreader.feature.settings.toDomainFontFamily
import com.kurs.epubreader.feature.settings.AppThemeOption
import com.kurs.epubreader.feature.settings.SettingsScreen
import com.kurs.epubreader.feature.settings.SettingsViewModel
import com.kurs.epubreader.feature.toc.TocRoute
import com.kurs.epubreader.ui.theme.EpubReaderTheme

@Composable
fun AppNavHost(
    navigator: Navigator,
    navigationViewModel: MainNavigationViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val backStack = navigationViewModel.backStack
    val settingsState by settingsViewModel.state.collectAsState()
    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = when (settingsState.themeOption) {
        AppThemeOption.System -> isSystemDark
        AppThemeOption.Light -> false
        AppThemeOption.Dark -> true
    }

    EpubReaderTheme(darkTheme = isDarkTheme) {
        NavDisplay(
            backStack = backStack,
            onBack = navigator::pop,
            entryProvider = entryProvider {
                entry<NavKey.Library> {
                    LibraryScreen()
                }
                entry<NavKey.BookDetails> { route ->
                    BookDetailsRoute(
                        bookId = route.bookId,
                        reloadKey = settingsState.fontSizeSp,
                        onBackClick = navigator::pop,
                        onSettingsClick = { navigator.goTo(NavKey.Settings) },
                    )
                }
                entry<NavKey.Reader> { route ->
                    ReaderScreen(
                        bookId = route.bookId,
                        localPath = route.localPath,
                        initialChapterIndex = route.initialChapterIndex,
                        initialPageIndex = route.initialPageIndex,
                        readerFontSizeSp = settingsState.fontSizeSp,
                        readerFontFamily = settingsState.fontFamily.toDomainFontFamily(),
                    )
                }
                entry<NavKey.Toc> { route ->
                    TocRoute(
                        bookId = route.bookId,
                        localPath = route.localPath,
                        currentChapterIndex = route.currentChapterIndex,
                    )
                }
                entry<NavKey.Settings> {
                    SettingsScreen(viewModel = settingsViewModel)
                }
            },
        )
    }
}
