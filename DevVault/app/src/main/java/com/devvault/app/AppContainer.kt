package com.devvault.app

import android.content.Context
import androidx.room.Room
import com.devvault.data.DevVaultDatabase
import com.devvault.data.EntryRepositoryImpl
import com.devvault.data.TagRepositoryImpl
import com.devvault.data.local.files.LocalFileStorage
import com.devvault.data.local.preferences.SettingsRepositoryImpl
import com.devvault.data.local.preferences.settingsDataStore
import com.devvault.domain.repository.EntryRepository
import com.devvault.domain.repository.SettingsRepository
import com.devvault.domain.repository.TagRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val database = Room.databaseBuilder(applicationContext, DevVaultDatabase::class.java, "devvault.db").build()
    val fileStorage = LocalFileStorage(applicationContext, database)
    val entryRepository: EntryRepository = EntryRepositoryImpl(database, fileStorage)
    val tagRepository: TagRepository = TagRepositoryImpl(database)
    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(applicationContext.settingsDataStore)
    private val mutableStorageError = MutableStateFlow<String?>(null)
    val storageError = mutableStorageError.asStateFlow()

    /** Presentation should display storageError and offer retry when it is non-null. */
    suspend fun recoverStorage() {
        try {
            fileStorage.recover()
            mutableStorageError.value = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            mutableStorageError.value = error.message ?: "Attachment cleanup failed"
        }
    }
}
