package com.daingai.studio.data.ai

import com.daingai.studio.domain.model.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

class RemoteAiService(private val settings: AppSettings) : AiService {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    override suspend fun generateImage(prompt: String, style: String, width: Int, height: Int): Result<String> = runCatching {
        if (settings.aiProvider == AiProviderType.GEMINI) {
            return@runCatching DemoAiService().generateImage(prompt, style, width, height).getOrThrow()
        }
        val base = if (settings.aiProvider == AiProviderType.OPENROUTER) settings.openRouterBaseUrl else settings.openAiBaseUrl
        val key = if (settings.aiProvider == AiProviderType.OPENROUTER) settings.openRouterApiKey else settings.openAiApiKey
        val body = json.encodeToString(OpenAiImageReq(model = settings.imageModel, prompt = "$prompt, style: $style", size = pickSize(width, height)))
        val req = Request.Builder()
            .url(base.trimEnd('/') + "/images/generations")
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Image API error: ${resp.code} ${text.take(200)}")
            val parsed = json.decodeFromString<OpenAiImageResp>(text)
            parsed.data.firstOrNull()?.url
                ?: parsed.data.firstOrNull()?.b64Json?.let { "data:image/png;base64,$it" }
                ?: error("No image returned")
        }
    }

    override suspend fun magicCopy(prompt: String, sourceText: String?, targetLang: String): Result<String> = runCatching {
        val system = "You are Daing AI copywriter. Return only the requested copy text, no quotes."
        val user = buildString {
            append("Task: ").append(prompt)
            if (!sourceText.isNullOrBlank()) append("\nSource text: ").append(sourceText)
            append("\nTarget language: ").append(targetLang)
        }
        chat(system, user)
    }

    override suspend fun magicDesign(prompt: String, width: Int, height: Int): Result<DesignProject> = runCatching {
        val system = "You are a design layout generator. Output ONLY valid JSON with keys: name, background{type,color1,color2,gradientAngle}, elements[]. Element types: text{x,y,width,height,rotation,opacity,text,fontSize,color,bold,alignment,fontFamily}, shape{x,y,width,height,rotation,opacity,shapeType,fillColor,strokeColor,strokeWidth}, image{x,y,width,height,rotation,opacity,src,cornerRadius}. Use ARGB hex integers for colors. Coordinates in px for canvas ${width}x${height}. No markdown."
        val user = "Create an editable design for: $prompt"
        val raw = chat(system, user)
        parseDesignJson(raw, width, height, prompt)
    }

    private fun chat(system: String, user: String): String {
        return when (settings.aiProvider) {
            AiProviderType.GEMINI -> geminiChat(system, user)
            else -> openAiCompatibleChat(system, user)
        }
    }

    private fun openAiCompatibleChat(system: String, user: String): String {
        val base = if (settings.aiProvider == AiProviderType.OPENROUTER) settings.openRouterBaseUrl else settings.openAiBaseUrl
        val key = if (settings.aiProvider == AiProviderType.OPENROUTER) settings.openRouterApiKey else settings.openAiApiKey
        val body = json.encodeToString(
            ChatReq(
                model = settings.textModel,
                messages = listOf(ChatMsg("system", system), ChatMsg("user", user))
            )
        )
        val req = Request.Builder()
            .url(base.trimEnd('/') + "/chat/completions")
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Chat API error: ${resp.code} ${text.take(200)}")
            val parsed = json.decodeFromString<ChatResp>(text)
            parsed.choices.firstOrNull()?.message?.content?.trim().orEmpty().ifBlank { error("Empty AI response") }
        }
    }

    private fun geminiChat(system: String, user: String): String {
        val model = settings.textModel.ifBlank { "gemini-1.5-flash" }
        val url = settings.geminiBaseUrl.trimEnd('/') + "/v1beta/models/$model:generateContent?key=${settings.geminiApiKey}"
        val body = json.encodeToString(GeminiReq(contents = listOf(GeminiContent(parts = listOf(GeminiPart("$system\n\n$user"))))))
        val req = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Gemini error: ${resp.code} ${text.take(200)}")
            val parsed = json.decodeFromString<GeminiResp>(text)
            parsed.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim().orEmpty().ifBlank { error("Empty Gemini response") }
        }
    }

    private fun parseDesignJson(raw: String, width: Int, height: Int, prompt: String): DesignProject {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = json.parseToJsonElement(cleaned)
        return runCatching { json.decodeFromJsonElement(AiDesignSchema.serializer(), obj).toProject(width, height) }
            .getOrElse { kotlinx.coroutines.runBlocking { DemoAiService().magicDesign(prompt, width, height).getOrThrow().copy(name = prompt.take(32)) } }
    }

    private fun pickSize(w: Int, h: Int): String = when {
        w == h -> "1024x1024"
        h > w -> "1024x1536"
        else -> "1536x1024"
    }
}

@Serializable private data class OpenAiImageReq(val model: String, val prompt: String, val size: String)
@Serializable private data class OpenAiImageResp(val data: List<OpenAiImageData> = emptyList())
@Serializable private data class OpenAiImageData(val url: String? = null, @SerialName("b64_json") val b64Json: String? = null)
@Serializable private data class ChatReq(val model: String, val messages: List<ChatMsg>)
@Serializable private data class ChatMsg(val role: String, val content: String)
@Serializable private data class ChatResp(val choices: List<ChatChoice> = emptyList())
@Serializable private data class ChatChoice(val message: ChatMsg? = null)
@Serializable private data class GeminiReq(val contents: List<GeminiContent>)
@Serializable private data class GeminiContent(val parts: List<GeminiPart>)
@Serializable private data class GeminiPart(val text: String)
@Serializable private data class GeminiResp(val candidates: List<GeminiCand> = emptyList())
@Serializable private data class GeminiCand(val content: GeminiContent? = null)

@Serializable private data class AiDesignSchema(
    val name: String = "AI Design",
    val background: AiBg? = null,
    val elements: List<AiEl> = emptyList()
) {
    fun toProject(w: Int, h: Int): DesignProject = DesignProject(
        name = name,
        width = w, height = h,
        background = background?.toBg() ?: CanvasBackground(),
        elements = elements.mapNotNull { it.toElement() }
    )
}
@Serializable private data class AiBg(val type: String = "SOLID", val color1: Long = 0xFF121018, val color2: Long = 0xFF1E1B2E, val gradientAngle: Float = 45f) {
    fun toBg() = CanvasBackground(
        type = runCatching { BackgroundType.valueOf(type) }.getOrDefault(BackgroundType.SOLID),
        color1 = color1, color2 = color2, gradientAngle = gradientAngle
    )
}
@Serializable private data class AiEl(
    val type: String = "text",
    val x: Float = 0f, val y: Float = 0f, val width: Float = 200f, val height: Float = 80f,
    val rotation: Float = 0f, val opacity: Float = 1f,
    val text: String? = null, val fontSize: Float? = null, val color: Long? = null, val bold: Boolean? = null,
    val alignment: String? = null, val fontFamily: String? = null,
    val shapeType: String? = null, val fillColor: Long? = null, val strokeColor: Long? = null, val strokeWidth: Float? = null,
    val src: String? = null, val cornerRadius: Float? = null
) {
    fun toElement(): CanvasElement? = when (type.lowercase()) {
        "text" -> CanvasElement.TextElement(
            id = UUID.randomUUID().toString(), x = x, y = y, width = width, height = height, rotation = rotation, opacity = opacity,
            text = text ?: "Text", fontSize = fontSize ?: 48f, color = color ?: 0xFFFFFFFF, bold = bold ?: false,
            alignment = runCatching { TextAlignment.valueOf(alignment ?: "CENTER") }.getOrDefault(TextAlignment.CENTER),
            fontFamily = fontFamily ?: "Sans"
        )
        "shape" -> CanvasElement.ShapeElement(
            id = UUID.randomUUID().toString(), x = x, y = y, width = width, height = height, rotation = rotation, opacity = opacity,
            shapeType = runCatching { ShapeType.valueOf(shapeType ?: "RECTANGLE") }.getOrDefault(ShapeType.RECTANGLE),
            fillColor = fillColor ?: 0xFF7C4DFF, strokeColor = strokeColor ?: 0xFFFFFFFF, strokeWidth = strokeWidth ?: 0f
        )
        "image" -> src?.let {
            CanvasElement.ImageElement(
                id = UUID.randomUUID().toString(), x = x, y = y, width = width, height = height, rotation = rotation, opacity = opacity,
                src = it, cornerRadius = cornerRadius ?: 0f
            )
        }
        else -> null
    }
}
