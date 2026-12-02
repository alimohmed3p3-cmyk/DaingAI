package com.daingai.studio.data.ai

import com.daingai.studio.data.repository.SettingsRepository
import com.daingai.studio.domain.model.AiProviderType
import com.daingai.studio.domain.model.AppSettings
import com.daingai.studio.domain.model.DesignProject
import kotlinx.coroutines.flow.first

class AiRepository(private val settingsRepository: SettingsRepository) {
    private val demo = DemoAiService()

    private suspend fun service(): AiService {
        val s = settingsRepository.settingsFlow.first()
        return when (s.aiProvider) {
            AiProviderType.DEMO -> demo
            AiProviderType.OPENAI, AiProviderType.OPENROUTER, AiProviderType.GEMINI -> {
                val key = when (s.aiProvider) {
                    AiProviderType.OPENAI -> s.openAiApiKey
                    AiProviderType.OPENROUTER -> s.openRouterApiKey
                    AiProviderType.GEMINI -> s.geminiApiKey
                    else -> ""
                }
                if (key.isBlank()) demo else RemoteAiService(s)
            }
        }
    }

    suspend fun generateImage(prompt: String, style: String, w: Int, h: Int): Result<String> =
        runCatching { service().generateImage(prompt, style, w, h).getOrThrow() }

    suspend fun magicCopy(prompt: String, sourceText: String?, targetLang: String): Result<String> =
        runCatching { service().magicCopy(prompt, sourceText, targetLang).getOrThrow() }

    suspend fun magicDesign(prompt: String, w: Int, h: Int): Result<DesignProject> =
        runCatching { service().magicDesign(prompt, w, h).getOrThrow() }
}
