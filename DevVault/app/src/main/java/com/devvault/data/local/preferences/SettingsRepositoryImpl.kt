package com.devvault.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.devvault.domain.model.SortOrder
import com.devvault.domain.model.ThemeMode
import com.devvault.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(private val store: DataStore<Preferences>) : SettingsRepository {
    private val sortOrderKey = stringPreferencesKey("sort_order")
    private val themeModeKey = stringPreferencesKey("theme_mode")

    override fun observeThemeMode() = store.data.map { preferences ->
        ThemeMode.entries.firstOrNull { it.name == preferences[themeModeKey] } ?: ThemeMode.SYSTEM
    }.distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[themeModeKey] = mode.name }
    }

    // Missing or unknown values use the default; storage errors propagate to the UI collector.
    override fun observeSortOrder() = store.data.map { preferences ->
        val stored = preferences[sortOrderKey]
        SortOrder.entries.firstOrNull { it.name == stored } ?: SortOrder.UPDATED_DESC
    }.distinctUntilChanged()

    override suspend fun setSortOrder(order: SortOrder) {
        store.edit { it[sortOrderKey] = order.name }
    }
}
