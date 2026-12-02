package com.daingai.studio.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.daingai.studio.domain.model.AiProviderType
import com.daingai.studio.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DARK = booleanPreferencesKey("dark_mode")
        val PROVIDER = stringPreferencesKey("ai_provider")
        val OPENAI_KEY = stringPreferencesKey("openai_key")
        val GEMINI_KEY = stringPreferencesKey("gemini_key")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_key")
        val OPENAI_BASE = stringPreferencesKey("openai_base")
        val GEMINI_BASE = stringPreferencesKey("gemini_base")
        val OPENROUTER_BASE = stringPreferencesKey("openrouter_base")
        val IMAGE_MODEL = stringPreferencesKey("image_model")
        val TEXT_MODEL = stringPreferencesKey("text_model")
    }

    val flow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            darkMode = p[Keys.DARK] ?: true,
            aiProvider = runCatching { AiProviderType.valueOf(p[Keys.PROVIDER] ?: "DEMO") }.getOrDefault(AiProviderType.DEMO),
            openAiApiKey = p[Keys.OPENAI_KEY] ?: "",
            geminiApiKey = p[Keys.GEMINI_KEY] ?: "",
            openRouterApiKey = p[Keys.OPENROUTER_KEY] ?: "",
            openAiBaseUrl = p[Keys.OPENAI_BASE] ?: "https://api.openai.com/v1/",
            geminiBaseUrl = p[Keys.GEMINI_BASE] ?: "https://generativelanguage.googleapis.com/",
            openRouterBaseUrl = p[Keys.OPENROUTER_BASE] ?: "https://openrouter.ai/api/v1/",
            imageModel = p[Keys.IMAGE_MODEL] ?: "gpt-image-1",
            textModel = p[Keys.TEXT_MODEL] ?: "gpt-4o-mini"
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val current = AppSettings(
                darkMode = p[Keys.DARK] ?: true,
                aiProvider = runCatching { AiProviderType.valueOf(p[Keys.PROVIDER] ?: "DEMO") }.getOrDefault(AiProviderType.DEMO),
                openAiApiKey = p[Keys.OPENAI_KEY] ?: "",
                geminiApiKey = p[Keys.GEMINI_KEY] ?: "",
                openRouterApiKey = p[Keys.OPENROUTER_KEY] ?: "",
                openAiBaseUrl = p[Keys.OPENAI_BASE] ?: "https://api.openai.com/v1/",
                geminiBaseUrl = p[Keys.GEMINI_BASE] ?: "https://generativelanguage.googleapis.com/",
                openRouterBaseUrl = p[Keys.OPENROUTER_BASE] ?: "https://openrouter.ai/api/v1/",
                imageModel = p[Keys.IMAGE_MODEL] ?: "gpt-image-1",
                textModel = p[Keys.TEXT_MODEL] ?: "gpt-4o-mini"
            )
            val s = transform(current)
            p[Keys.DARK] = s.darkMode
            p[Keys.PROVIDER] = s.aiProvider.name
            p[Keys.OPENAI_KEY] = s.openAiApiKey
            p[Keys.GEMINI_KEY] = s.geminiApiKey
            p[Keys.OPENROUTER_KEY] = s.openRouterApiKey
            p[Keys.OPENAI_BASE] = s.openAiBaseUrl
            p[Keys.GEMINI_BASE] = s.geminiBaseUrl
            p[Keys.OPENROUTER_BASE] = s.openRouterBaseUrl
            p[Keys.IMAGE_MODEL] = s.imageModel
            p[Keys.TEXT_MODEL] = s.textModel
        }
    }
}
