package com.kurs.epubreader.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kurs.epubreader.domain.model.ReaderSettings
import com.kurs.epubreader.domain.usecase.GetReaderSettingsUseCase
import com.kurs.epubreader.domain.usecase.UpdateReaderSettingsUseCase
import com.kurs.epubreader.domain.navigation.Navigator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeOption: AppThemeOption = AppThemeOption.System,
    val fontSizeSp: Float = 18f,
    val fontFamily: AppFontFamilyOption = AppFontFamilyOption.Serif,
)

sealed interface SettingsUserEvent {
    data object BackClick : SettingsUserEvent
    data class ThemeSelected(val option: AppThemeOption) : SettingsUserEvent
    data class FontSizeChanged(val value: Float) : SettingsUserEvent
    data class FontFamilySelected(val option: AppFontFamilyOption) : SettingsUserEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val navigator: Navigator,
    private val getReaderSettingsUseCase: GetReaderSettingsUseCase,
    private val updateReaderSettingsUseCase: UpdateReaderSettingsUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            getReaderSettingsUseCase().collect { settings ->
                _state.value = SettingsUiState(
                    themeOption = settings.themeOption.toAppThemeOption(),
                    fontSizeSp = settings.fontSizeSp,
                    fontFamily = settings.fontFamily.toAppFontFamilyOption(),
                )
            }
        }
    }

    fun onEvent(event: SettingsUserEvent) {
        when (event) {
            SettingsUserEvent.BackClick -> navigator.pop()
            is SettingsUserEvent.ThemeSelected -> {
                _state.update { it.copy(themeOption = event.option) }
                persistSettings()
            }
            is SettingsUserEvent.FontSizeChanged -> {
                _state.update { it.copy(fontSizeSp = event.value) }
                persistSettings()
            }
            is SettingsUserEvent.FontFamilySelected -> {
                _state.update { it.copy(fontFamily = event.option) }
                persistSettings()
            }
        }
    }

    private fun persistSettings() {
        val currentState = _state.value
        viewModelScope.launch {
            updateReaderSettingsUseCase(
                ReaderSettings(
                    themeOption = currentState.themeOption.toDomainThemeOption(),
                    fontSizeSp = currentState.fontSizeSp,
                    fontFamily = currentState.fontFamily.toDomainFontFamily(),
                ),
            )
        }
    }
}
