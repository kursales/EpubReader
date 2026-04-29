package com.kurs.epubreader.domain.usecase

import com.kurs.epubreader.domain.model.ReaderSettings
import com.kurs.epubreader.domain.repository.ReaderSettingsRepository
import javax.inject.Inject

class UpdateReaderSettingsUseCase @Inject constructor(
    private val repository: ReaderSettingsRepository,
) {
    suspend operator fun invoke(settings: ReaderSettings) {
        repository.updateReaderSettings(settings)
    }
}
