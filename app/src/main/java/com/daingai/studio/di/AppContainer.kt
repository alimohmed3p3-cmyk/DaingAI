package com.daingai.studio.di

import android.content.Context
import androidx.room.Room
import com.daingai.studio.data.ai.AiRepository
import com.daingai.studio.data.export.ExportRepository
import com.daingai.studio.data.local.AppDatabase
import com.daingai.studio.data.local.SettingsDataStore
import com.daingai.studio.data.repository.ProjectRepository
import com.daingai.studio.data.repository.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val db: AppDatabase = Room.databaseBuilder(
        appContext, AppDatabase::class.java, "daingai.db"
    ).fallbackToDestructiveMigration().build()

    private val settingsDataStore = SettingsDataStore(appContext)

    val settingsRepository = SettingsRepository(settingsDataStore)
    val projectRepository = ProjectRepository(db.projectDao(), appContext)
    val aiRepository = AiRepository(settingsRepository)
    val exportRepository = ExportRepository(appContext)
}
