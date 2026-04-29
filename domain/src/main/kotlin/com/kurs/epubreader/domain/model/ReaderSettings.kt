package com.kurs.epubreader.domain.model

enum class ReaderThemeOption {
    System,
    Light,
    Dark,
}

enum class ReaderFontFamily {
    Serif,
    SansSerif,
}

data class ReaderSettings(
    val themeOption: ReaderThemeOption = ReaderThemeOption.System,
    val fontSizeSp: Float = 18f,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.Serif,
)
