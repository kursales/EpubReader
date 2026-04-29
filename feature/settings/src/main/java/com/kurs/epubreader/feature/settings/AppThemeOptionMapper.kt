package com.kurs.epubreader.feature.settings

import com.kurs.epubreader.domain.model.ReaderFontFamily
import com.kurs.epubreader.domain.model.ReaderThemeOption

fun AppThemeOption.toDomainThemeOption(): ReaderThemeOption = when (this) {
    AppThemeOption.System -> ReaderThemeOption.System
    AppThemeOption.Light -> ReaderThemeOption.Light
    AppThemeOption.Dark -> ReaderThemeOption.Dark
}

fun ReaderThemeOption.toAppThemeOption(): AppThemeOption = when (this) {
    ReaderThemeOption.System -> AppThemeOption.System
    ReaderThemeOption.Light -> AppThemeOption.Light
    ReaderThemeOption.Dark -> AppThemeOption.Dark
}

fun AppFontFamilyOption.toDomainFontFamily(): ReaderFontFamily = when (this) {
    AppFontFamilyOption.Serif -> ReaderFontFamily.Serif
    AppFontFamilyOption.SansSerif -> ReaderFontFamily.SansSerif
}

fun ReaderFontFamily.toAppFontFamilyOption(): AppFontFamilyOption = when (this) {
    ReaderFontFamily.Serif -> AppFontFamilyOption.Serif
    ReaderFontFamily.SansSerif -> AppFontFamilyOption.SansSerif
}
