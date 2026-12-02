package com.daingai.studio.ui.editor

import android.graphics.*
import androidx.compose.ui.geometry.Offset
import com.daingai.studio.domain.model.*
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object CanvasRenderer {
    fun render(project: DesignProject, imageProvider: (String) -> Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(project.width, project.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawBackground(canvas, project)
        project.elements.forEach { el ->
            if (!el.visible) return@forEach
            canvas.save()
            val cx = el.x + el.width / 2f
            val cy = el.y + el.height / 2f
            canvas.rotate(el.rotation, cx, cy)
            val alpha = (el.opacity.coerceIn(0f, 1f) * 255).toInt()
            when (el) {
                is CanvasElement.ShapeElement -> drawShape(canvas, el, alpha)
                is CanvasElement.ImageElement -> drawImage(canvas, el, alpha, imageProvider)
                is CanvasElement.TextElement -> drawText(canvas, el, alpha)
            }
            canvas.restore()
        }
        return bmp
    }

    private fun drawBackground(canvas: Canvas, project: DesignProject) {
        val bg = project.background
        val w = project.width.toFloat()
        val h = project.height.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (bg.type) {
            BackgroundType.SOLID -> { paint.color = bg.color1.toInt(); canvas.drawRect(0f, 0f, w, h, paint) }
            BackgroundType.TRANSPARENT -> { canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR) }
            BackgroundType.LINEAR_GRADIENT -> {
                val r = Math.toRadians(bg.gradientAngle.toDouble())
                val cx = w / 2f; val cy = h / 2f; val len = maxOf(w, h)
                val x0 = cx - cos(r).toFloat() * len; val y0 = cy - sin(r).toFloat() * len
                val x1 = cx + cos(r).toFloat() * len; val y1 = cy + sin(r).toFloat() * len
                paint.shader = LinearGradient(x0, y0, x1, y1, bg.color1.toInt(), bg.color2.toInt(), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            BackgroundType.RADIAL_GRADIENT -> {
                paint.shader = RadialGradient(w / 2f, h / 2f, maxOf(w, h) / 2f, bg.color1.toInt(), bg.color2.toInt(), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            BackgroundType.IMAGE -> {
                val img = bg.imageSrc?.let { /* caller should pre-resolve; fallback solid */ null }
                paint.color = bg.color1.toInt(); canvas.drawRect(0f, 0f, w, h, paint)
            }
        }
    }

    private fun drawShape(canvas: Canvas, el: CanvasElement.ShapeElement, alpha: Int) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = el.fillColor.toInt(); this.alpha = ((color ushr 24) * (alpha / 255f)).toInt().coerceIn(0,255) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = el.strokeColor.toInt(); strokeWidth = el.strokeWidth; this.alpha = ((color ushr 24) * (alpha / 255f)).toInt().coerceIn(0,255) }
        val r = RectF(el.x, el.y, el.x + el.width, el.y + el.height)
        when (el.shapeType) {
            ShapeType.RECTANGLE -> { canvas.drawRect(r, fill); if (el.strokeWidth > 0) canvas.drawRect(r, stroke) }
            ShapeType.ROUNDED_RECTANGLE -> { val rad = min(el.width, el.height) * 0.12f; canvas.drawRoundRect(r, rad, rad, fill); if (el.strokeWidth > 0) canvas.drawRoundRect(r, rad, rad, stroke) }
            ShapeType.CIRCLE -> { canvas.drawOval(r, fill); if (el.strokeWidth > 0) canvas.drawOval(r, stroke) }
            ShapeType.TRIANGLE -> {
                val path = Path().apply { moveTo(r.centerX(), r.top); lineTo(r.right, r.bottom); lineTo(r.left, r.bottom); close() }
                canvas.drawPath(path, fill); if (el.strokeWidth > 0) canvas.drawPath(path, stroke)
            }
            ShapeType.STAR -> {
                val path = starPath(r); canvas.drawPath(path, fill); if (el.strokeWidth > 0) canvas.drawPath(path, stroke)
            }
            ShapeType.LINE -> { val p = Paint(fill).apply { style = Paint.Style.STROKE; strokeWidth = maxOf(4f, el.strokeWidth) }; canvas.drawLine(r.left, r.centerY(), r.right, r.centerY(), p) }
            ShapeType.ARROW -> {
                val p = Paint(fill).apply { style = Paint.Style.STROKE; strokeWidth = maxOf(6f, el.strokeWidth); strokeCap = Paint.Cap.ROUND }
                canvas.drawLine(r.left, r.centerY(), r.right - 20f, r.centerY(), p)
                val path = Path().apply { moveTo(r.right, r.centerY()); lineTo(r.right - 28f, r.centerY() - 18f); lineTo(r.right - 28f, r.centerY() + 18f); close() }
                canvas.drawPath(path, Paint(fill).apply { style = Paint.Style.FILL })
            }
        }
    }

    private fun starPath(r: RectF): Path {
        val path = Path()
        val cx = r.centerX(); val cy = r.centerY()
        val outer = min(r.width(), r.height()) / 2f
        val inner = outer * 0.45f
        for (i in 0 until 10) {
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val rad = if (i % 2 == 0) outer else inner
            val x = cx + cos(angle).toFloat() * rad
            val y = cy + sin(angle).toFloat() * rad
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun drawImage(canvas: Canvas, el: CanvasElement.ImageElement, alpha: Int, imageProvider: (String) -> Bitmap?) {
        val bmp = imageProvider(el.src) ?: return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.alpha = ((alpha)).coerceIn(0, 255)
            colorFilter = colorMatrixFilter(el.brightness, el.contrast, el.saturation, el.grayscale)
        }
        val dst = RectF(el.x, el.y, el.x + el.width, el.y + el.height)
        canvas.save()
        if (el.cornerRadius > 0f) {
            val path = Path().apply { addRoundRect(dst, el.cornerRadius, el.cornerRadius, Path.Direction.CW) }
            canvas.clipPath(path)
        }
        canvas.drawBitmap(bmp, null, dst, paint)
        canvas.restore()
    }

    fun colorMatrixFilter(brightness: Float, contrast: Float, saturation: Float, grayscale: Boolean): ColorMatrixColorFilter {
        val cm = ColorMatrix()
        val c = contrast.coerceIn(0f, 2f)
        val b = (brightness.coerceIn(-1f, 1f) * 255f)
        val contrastMatrix = ColorMatrix(floatArrayOf(
            c,0f,0f,0f,b, 0f,c,0f,0f,b, 0f,0f,c,0f,b, 0f,0f,0f,1f,0f
        ))
        cm.postConcat(contrastMatrix)
        val sat = ColorMatrix(); sat.setSaturation(if (grayscale) 0f else saturation.coerceIn(0f, 2f))
        cm.postConcat(sat)
        return ColorMatrixColorFilter(cm)
    }

    private fun drawText(canvas: Canvas, el: CanvasElement.TextElement, alpha: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.color.toInt()
            this.alpha = (((color ushr 24).coerceAtLeast(1)) * (alpha / 255f)).toInt().coerceIn(0, 255)
            textSize = el.fontSize
            isFakeBoldText = el.bold
            textSkewX = if (el.italic) -0.25f else 0f
            isUnderlineText = el.underline
            letterSpacing = el.letterSpacing / (el.fontSize.coerceAtLeast(1f))
            typeface = typefaceFor(el.fontFamily, el.bold)
        }
        if (el.shadowEnabled) paint.setShadowLayer(el.shadowRadius, el.shadowOffsetX, el.shadowOffsetY, el.shadowColor.toInt())

        val lines = wrapText(el.text, paint, el.width)
        val lineH = paint.fontSpacing * el.lineHeight
        val totalH = lines.size * lineH
        var y = el.y + (el.height - totalH) / 2f - paint.fontMetrics.ascent
        if (el.backgroundPill) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = el.backgroundColor.toInt() }
            val pad = 12f
            val bgRect = RectF(el.x - pad, el.y + (el.height - totalH) / 2f - pad, el.x + el.width + pad, el.y + (el.height + totalH) / 2f + pad)
            canvas.drawRoundRect(bgRect, el.backgroundRadius, el.backgroundRadius, bgPaint)
        }
        for (line in lines) {
            val x = when (el.alignment) {
                TextAlignment.LEFT -> el.x
                TextAlignment.CENTER -> el.x + (el.width - paint.measureText(line)) / 2f
                TextAlignment.RIGHT -> el.x + el.width - paint.measureText(line)
            }
            canvas.drawText(line, x, y, paint)
            y += lineH
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        for (para in text.split("\n")) {
            val words = para.split(" ")
            var line = ""
            for (word in words) {
                val cand = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(cand) <= maxWidth || line.isEmpty()) line = cand
                else { out.add(line); line = word }
            }
            out.add(line)
        }
        return out.ifEmpty { listOf("") }
    }

    private fun typefaceFor(family: String, bold: Boolean): Typeface {
        val base = when (family.lowercase()) {
            "serif" -> Typeface.SERIF
            "monospace" -> Typeface.MONOSPACE
            "cairo" -> Typeface.SANS_SERIF // fallback; real font loaded in Compose
            "tajawal" -> Typeface.SANS_SERIF
            "amiri" -> Typeface.SERIF
            else -> Typeface.SANS_SERIF
        }
        return Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
}
