package com.daingai.studio.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
sealed class CanvasElement {
    abstract val id: String
    abstract val x: Float
    abstract val y: Float
    abstract val width: Float
    abstract val height: Float
    abstract val rotation: Float
    abstract val opacity: Float
    abstract val locked: Boolean
    abstract val visible: Boolean
    abstract val name: String

    @Serializable
    @SerialName("text")
    data class TextElement(
        override val id: String = UUID.randomUUID().toString(),
        override val x: Float = 100f,
        override val y: Float = 100f,
        override val width: Float = 400f,
        override val height: Float = 120f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        override val name: String = "Text",
        val text: String = "Double tap to edit",
        val fontFamily: String = "Sans",
        val fontSize: Float = 48f,
        val color: Long = 0xFFFFFFFF,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val alignment: TextAlignment = TextAlignment.CENTER,
        val letterSpacing: Float = 0f,
        val lineHeight: Float = 1.2f,
        val shadowEnabled: Boolean = false,
        val shadowColor: Long = 0x88000000,
        val shadowRadius: Float = 8f,
        val shadowOffsetX: Float = 2f,
        val shadowOffsetY: Float = 2f,
        val backgroundPill: Boolean = false,
        val backgroundColor: Long = 0x66000000,
        val backgroundRadius: Float = 16f
    ) : CanvasElement()

    @Serializable
    @SerialName("image")
    data class ImageElement(
        override val id: String = UUID.randomUUID().toString(),
        override val x: Float = 100f,
        override val y: Float = 100f,
        override val width: Float = 400f,
        override val height: Float = 400f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        override val name: String = "Image",
        val src: String = "", // local path, content URI, or URL
        val cornerRadius: Float = 0f,
        val brightness: Float = 0f,   // -1..1
        val contrast: Float = 1f,     // 0..2
        val saturation: Float = 1f,   // 0..2
        val grayscale: Boolean = false
    ) : CanvasElement()

    @Serializable
    @SerialName("shape")
    data class ShapeElement(
        override val id: String = UUID.randomUUID().toString(),
        override val x: Float = 100f,
        override val y: Float = 100f,
        override val width: Float = 300f,
        override val height: Float = 200f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        override val name: String = "Shape",
        val shapeType: ShapeType = ShapeType.RECTANGLE,
        val fillColor: Long = 0xFF7C4DFF,
        val strokeColor: Long = 0xFFFFFFFF,
        val strokeWidth: Float = 0f
    ) : CanvasElement()
}

@Serializable
enum class TextAlignment { LEFT, CENTER, RIGHT }

@Serializable
enum class ShapeType { RECTANGLE, ROUNDED_RECTANGLE, CIRCLE, TRIANGLE, STAR, LINE, ARROW }

@Serializable
enum class BackgroundType { SOLID, LINEAR_GRADIENT, RADIAL_GRADIENT, IMAGE, TRANSPARENT }

@Serializable
data class CanvasBackground(
    val type: BackgroundType = BackgroundType.SOLID,
    val color1: Long = 0xFF121018,
    val color2: Long = 0xFF1E1B2E,
    val gradientAngle: Float = 45f,
    val imageSrc: String? = null
)

@Serializable
data class DesignProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Design",
    val width: Int = 1080,
    val height: Int = 1080,
    val background: CanvasBackground = CanvasBackground(),
    val elements: List<CanvasElement> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val thumbnailPath: String? = null
)

@Serializable
data class ProjectTemplate(
    val id: String,
    val name: String,
    val category: String,
    val project: DesignProject
)
