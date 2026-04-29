package com.kurs.epubreader.domain.usecase

import com.kurs.epubreader.domain.model.ReaderSettings
import com.kurs.epubreader.domain.repository.ReaderSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetReaderSettingsUseCase @Inject constructor(
    private val repository: ReaderSettingsRepository,
) {
    operator fun invoke(): Flow<ReaderSettings> = repository.getReaderSettings()
}
