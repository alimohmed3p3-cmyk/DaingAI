package com.daingai.studio.data.repository

import com.daingai.studio.data.local.SettingsDataStore
import com.daingai.studio.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settingsFlow: Flow<AppSettings> = dataStore.flow

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.update(transform)
    }
}
