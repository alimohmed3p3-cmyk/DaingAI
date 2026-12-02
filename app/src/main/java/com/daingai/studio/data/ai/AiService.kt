package com.daingai.studio.data.ai

import com.daingai.studio.domain.model.DesignProject

interface AiService {
    suspend fun generateImage(prompt: String, style: String, width: Int, height: Int): Result<String>
    suspend fun magicCopy(prompt: String, sourceText: String?, targetLang: String): Result<String>
    suspend fun magicDesign(prompt: String, width: Int, height: Int): Result<DesignProject>
}
