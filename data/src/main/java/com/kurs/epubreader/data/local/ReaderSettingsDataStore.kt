package com.kurs.epubreader.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kurs.epubreader.domain.model.ReaderFontFamily
import com.kurs.epubreader.domain.model.ReaderSettings
import com.kurs.epubreader.domain.model.ReaderThemeOption
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReaderSettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    fun getSettings(): Flow<ReaderSettings> = dataStore.data.map { preferences ->
        ReaderSettings(
            themeOption = preferences[Keys.ThemeOption]?.toThemeOption() ?: ReaderThemeOption.System,
            fontSizeSp = preferences[Keys.FontSizeSp] ?: DEFAULT_FONT_SIZE_SP,
            fontFamily = preferences[Keys.FontFamily]?.toFontFamily() ?: DEFAULT_FONT_FAMILY,
        )
    }

    suspend fun updateSettings(settings: ReaderSettings) {
        dataStore.edit { mutablePreferences ->
            mutablePreferences[Keys.ThemeOption] = settings.themeOption.name
            mutablePreferences[Keys.FontSizeSp] = settings.fontSizeSp
            mutablePreferences[Keys.FontFamily] = settings.fontFamily.name
        }
    }

    private fun String.toThemeOption(): ReaderThemeOption = runCatching {
        ReaderThemeOption.valueOf(this)
    }.getOrDefault(ReaderThemeOption.System)

    private fun String.toFontFamily(): ReaderFontFamily = runCatching {
        ReaderFontFamily.valueOf(this)
    }.getOrDefault(DEFAULT_FONT_FAMILY)

    private object Keys {
        val ThemeOption = stringPreferencesKey("reader_theme_option")
        val FontSizeSp = floatPreferencesKey("reader_font_size_sp")
        val FontFamily = stringPreferencesKey("reader_font_family")
    }

    private companion object {
        const val DEFAULT_FONT_SIZE_SP = 18f
        val DEFAULT_FONT_FAMILY = ReaderFontFamily.Serif
    }
}
