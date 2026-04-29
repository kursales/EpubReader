package com.kurs.epubreader.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.kurs.epubreader.data.local.AppDatabase
import com.kurs.epubreader.data.local.BooksDao
import com.kurs.epubreader.data.repository.LibraryRepositoryImpl
import com.kurs.epubreader.data.repository.ReaderRepositoryImpl
import com.kurs.epubreader.data.repository.ReaderSettingsRepositoryImpl
import com.kurs.epubreader.domain.repository.LibraryRepository
import com.kurs.epubreader.domain.repository.ReaderRepository
import com.kurs.epubreader.domain.repository.ReaderSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindReaderRepository(impl: ReaderRepositoryImpl): ReaderRepository

    @Binds
    @Singleton
    abstract fun bindReaderSettingsRepository(impl: ReaderSettingsRepositoryImpl): ReaderSettingsRepository

    companion object {
        @Provides
        @Singleton
        fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "epub-reader.db",
        ).build()

        @Provides
        fun provideBooksDao(database: AppDatabase): BooksDao = database.booksDao()

        @Provides
        @Singleton
        fun provideReaderSettingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("reader_settings.preferences_pb")
        }
    }
}
