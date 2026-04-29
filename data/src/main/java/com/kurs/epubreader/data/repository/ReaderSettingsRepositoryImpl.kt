package com.kurs.epubreader.data.repository

import com.kurs.epubreader.data.local.ReaderSettingsDataStore
import com.kurs.epubreader.domain.model.ReaderSettings
import com.kurs.epubreader.domain.repository.ReaderSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ReaderSettingsRepositoryImpl @Inject constructor(
    private val readerSettingsDataStore: ReaderSettingsDataStore,
) : ReaderSettingsRepository {
    override fun getReaderSettings(): Flow<ReaderSettings> = readerSettingsDataStore.getSettings()

    override suspend fun updateReaderSettings(settings: ReaderSettings) {
        readerSettingsDataStore.updateSettings(settings)
    }
}
