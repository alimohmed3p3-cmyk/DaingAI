package com.daingai.studio.data.ai

import com.daingai.studio.domain.model.*
import java.util.UUID
import kotlin.math.min

class DemoAiService : AiService {
    override suspend fun generateImage(prompt: String, style: String, width: Int, height: Int): Result<String> {
        val seed = (prompt + style).hashCode().toUInt().toString(16)
        val url = "https://picsum.photos/seed/$seed/${min(width, 1024)}/${min(height, 1024)}"
        return Result.success(url)
    }

    override suspend fun magicCopy(prompt: String, sourceText: String?, targetLang: String): Result<String> {
        val base = sourceText?.takeIf { it.isNotBlank() } ?: prompt
        val text = when {
            targetLang.startsWith("ar") -> "تصميم مميز: $base"
            prompt.contains("rewrite", true) -> "Discover: $base — crafted to stand out."
            prompt.contains("caption", true) -> "$base\n#DaingAI #Design #Create"
            else -> "Unleash your vision: $base"
        }
        return Result.success(text)
    }

    override suspend fun magicDesign(prompt: String, width: Int, height: Int): Result<DesignProject> {
        val p = prompt.lowercase()
        val palette = when {
            "coffee" in p -> longArrayOf(0xFF2C1810, 0xFFF5E6D3, 0xFFC67C4E)
            "sale" in p || "discount" in p -> longArrayOf(0xFF1A0B2E, 0xFFFF3366, 0xFFFFD166)
            "food" in p -> longArrayOf(0xFF1B4332, 0xFFFFE66D, 0xFFFFFFFF)
            else -> longArrayOf(0xFF121018, 0xFF7C4DFF, 0xFF22D3EE)
        }
        val headline = when {
            "coffee" in p -> "Fresh Coffee"
            "sale" in p || "discount" in p -> "MEGA SALE"
            else -> "Daing AI Design"
        }
        val sub = when {
            "50%" in p || "sale" in p -> "Up to 50% OFF Today"
            "coffee" in p -> "Brewed with passion"
            else -> prompt.take(40).ifBlank { "Created with Daing AI" }
        }
        val bg = CanvasBackground(type = BackgroundType.LINEAR_GRADIENT, color1 = palette[0], color2 = 0xFF000000 or (palette[0] and 0x00FFFFFF).inv() and 0x00333333.let { palette[0] }, gradientAngle = 135f)
        val elements = listOf(
            CanvasElement.ShapeElement(
                id = UUID.randomUUID().toString(), name = "Accent Circle",
                x = width * 0.65f, y = -width * 0.1f, width = width * 0.6f, height = width * 0.6f,
                shapeType = ShapeType.CIRCLE, fillColor = palette[1], opacity = 0.18f
            ),
            CanvasElement.ShapeElement(
                id = UUID.randomUUID().toString(), name = "Accent Bar",
                x = width * 0.08f, y = height * 0.55f, width = width * 0.18f, height = 12f,
                shapeType = ShapeType.ROUNDED_RECTANGLE, fillColor = palette[2]
            ),
            CanvasElement.TextElement(
                id = UUID.randomUUID().toString(), name = "Headline",
                x = width * 0.08f, y = height * 0.35f, width = width * 0.84f, height = height * 0.12f,
                text = headline, fontSize = (width * 0.09f).coerceAtLeast(36f), color = 0xFFFFFFFF,
                bold = true, alignment = TextAlignment.LEFT, fontFamily = "Sans"
            ),
            CanvasElement.TextElement(
                id = UUID.randomUUID().toString(), name = "Subtitle",
                x = width * 0.08f, y = height * 0.60f, width = width * 0.84f, height = height * 0.08f,
                text = sub, fontSize = (width * 0.045f).coerceAtLeast(20f), color = palette[1],
                alignment = TextAlignment.LEFT, fontFamily = "Sans"
            ),
            CanvasElement.ShapeElement(
                id = UUID.randomUUID().toString(), name = "CTA",
                x = width * 0.08f, y = height * 0.72f, width = width * 0.35f, height = height * 0.07f,
                shapeType = ShapeType.ROUNDED_RECTANGLE, fillColor = palette[2]
            ),
            CanvasElement.TextElement(
                id = UUID.randomUUID().toString(), name = "CTA Text",
                x = width * 0.08f, y = height * 0.735f, width = width * 0.35f, height = height * 0.05f,
                text = "Shop Now", fontSize = (width * 0.035f).coerceAtLeast(16f), color = 0xFF121212,
                bold = true, alignment = TextAlignment.CENTER
            )
        )
        return Result.success(
            DesignProject(
                name = prompt.take(32).ifBlank { "AI Design" },
                width = width, height = height,
                background = bg,
                elements = elements
            )
        )
    }
}
