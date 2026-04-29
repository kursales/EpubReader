package com.kurs.epubreader.domain.repository

import com.kurs.epubreader.domain.model.ReaderSettings
import kotlinx.coroutines.flow.Flow

interface ReaderSettingsRepository {
    fun getReaderSettings(): Flow<ReaderSettings>
    suspend fun updateReaderSettings(settings: ReaderSettings)
}
