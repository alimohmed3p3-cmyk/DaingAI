package com.daingai.studio.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AiProviderType { OPENAI, GEMINI, OPENROUTER, DEMO }

@Serializable
data class AppSettings(
    val darkMode: Boolean = true,
    val aiProvider: AiProviderType = AiProviderType.DEMO,
    val openAiApiKey: String = "",
    val geminiApiKey: String = "",
    val openRouterApiKey: String = "",
    val openAiBaseUrl: String = "https://api.openai.com/v1/",
    val geminiBaseUrl: String = "https://generativelanguage.googleapis.com/",
    val openRouterBaseUrl: String = "https://openrouter.ai/api/v1/",
    val imageModel: String = "gpt-image-1",
    val textModel: String = "gpt-4o-mini"
)
