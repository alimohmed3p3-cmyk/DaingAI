package com.daingai.studio.ui.editor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.daingai.studio.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

@Composable
fun CanvasViewport(
    project: DesignProject,
    selectedId: String?,
    zoom: Float,
    pan: Offset,
    onSelect: (String?) -> Unit,
    onTransform: (id: String, x: Float, y: Float, w: Float, h: Float, rotation: Float, record: Boolean) -> Unit,
    onZoomPan: (Float, Offset) -> Unit
) {
    val ctx = LocalContext.current
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    val imageCache = remember { mutableStateMapOf<String, ImageBitmap?>() }

    // preload image bitmaps
    LaunchedEffect(project.elements, project.background) {
        val srcs = project.elements.filterIsInstance<CanvasElement.ImageElement>().map { it.src } +
            listOfNotNull(project.background.imageSrc)
        srcs.distinct().forEach { src ->
            if (src.isBlank() || imageCache.containsKey(src)) return@forEach
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    when {
                        src.startsWith("content://") -> ctx.contentResolver.openInputStream(android.net.Uri.parse(src))?.use { BitmapFactory.decodeStream(it) }
                        src.startsWith("http") -> java.net.URL(src).openStream().use { BitmapFactory.decodeStream(it) }
                        src.startsWith("data:image") -> {
                            val bytes = android.util.Base64.decode(src.substringAfter(","), android.util.Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                        else -> BitmapFactory.decodeFile(src)
                    }
                }.getOrNull()?.asImageBitmap()
            }
            imageCache[src] = bmp
        }
    }

    val canvasW = project.width.toFloat()
    val canvasH = project.height.toFloat()
    val fitScale = remember(viewSize, project.width, project.height) {
        if (viewSize.width == 0 || viewSize.height == 0) 1f
        else min((viewSize.width * 0.92f) / canvasW, (viewSize.height * 0.92f) / canvasH)
    }
    val totalScale = fitScale * zoom
    val canvasOffset = remember(viewSize, pan, totalScale, canvasW, canvasH) {
        Offset(
            (viewSize.width - canvasW * totalScale) / 2f + pan.x,
            (viewSize.height - canvasH * totalScale) / 2f + pan.y
        )
    }

    fun screenToCanvas(p: Offset): Offset = (p - canvasOffset) / totalScale

    var dragMode by remember { mutableStateOf<DragMode>(DragMode.None) }
    var dragStartCanvas by remember { mutableStateOf(Offset.Zero) }
    var startElement by remember { mutableStateOf<CanvasElement?>(null) }

    Box(Modifier.fillMaxSize().onSizeChanged { viewSize = it }) {
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(project, selectedId, totalScale, canvasOffset) {
                    detectTapGestures { tap ->
                        val c = screenToCanvas(tap)
                        val hit = project.elements.asReversed().firstOrNull { el ->
                            el.visible && c.x >= el.x && c.x <= el.x + el.width && c.y >= el.y && c.y <= el.y + el.height
                        }
                        onSelect(hit?.id)
                    }
                }
                .pointerInput(project, selectedId, totalScale, canvasOffset) {
                    detectTransformGestures { centroid, panChange, zoomChange, rotChange ->
                        val sel = selectedId?.let { id -> project.elements.firstOrNull { it.id == id } }
                        if (sel != null && !sel.locked) {
                            val c = screenToCanvas(centroid)
                            if (c.x >= sel.x - 40 && c.x <= sel.x + sel.width + 40 && c.y >= sel.y - 40 && c.y <= sel.y + sel.height + 40) {
                                val dx = panChange.x / totalScale
                                val dy = panChange.y / totalScale
                                val newW = (sel.width * zoomChange).coerceIn(30f, canvasW * 2f)
                                val newH = (sel.height * zoomChange).coerceIn(30f, canvasH * 2f)
                                val newX = sel.x + dx - (newW - sel.width) / 2f
                                val newY = sel.y + dy - (newH - sel.height) / 2f
                                onTransform(sel.id, newX, newY, newW, newH, sel.rotation + rotChange, false)
                                return@detectTransformGestures
                            }
                        }
                        onZoomPan((zoom * zoomChange).coerceIn(0.25f, 5f), pan + panChange)
                    }
                }
                .pointerInput(project, selectedId, totalScale, canvasOffset) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val c = screenToCanvas(offset)
                            val sel = selectedId?.let { id -> project.elements.firstOrNull { it.id == id } }
                            if (sel != null && !sel.locked) {
                                val handle = hitHandle(sel, c)
                                if (handle != Handle.NONE) {
                                    dragMode = DragMode.Resize(handle); dragStartCanvas = c; startElement = sel; return@detectDragGestures
                                }
                                if (c.x >= sel.x && c.x <= sel.x + sel.width && c.y >= sel.y && c.y <= sel.y + sel.height) {
                                    dragMode = DragMode.Move; dragStartCanvas = c; startElement = sel; return@detectDragGestures
                                }
                            }
                            dragMode = DragMode.PanCanvas; dragStartCanvas = offset; startElement = null
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            when (val dm = dragMode) {
                                is DragMode.Move -> {
                                    val sel = startElement ?: return@detectDragGestures
                                    val cur = project.elements.firstOrNull { it.id == sel.id } ?: sel
                                    val nx = cur.x + dragAmount.x / totalScale
                                    val ny = cur.y + dragAmount.y / totalScale
                                    onTransform(cur.id, nx, ny, cur.width, cur.height, cur.rotation, false)
                                }
                                is DragMode.Resize -> {
                                    val sel = startElement ?: return@detectDragGestures
                                    val cur = project.elements.firstOrNull { it.id == sel.id } ?: sel
                                    val dx = dragAmount.x / totalScale
                                    val dy = dragAmount.y / totalScale
                                    var nx = cur.x; var ny = cur.y; var nw = cur.width; var nh = cur.height
                                    when (dm.handle) {
                                        Handle.BR -> { nw += dx; nh += dy }
                                        Handle.BL -> { nx += dx; nw -= dx; nh += dy }
                                        Handle.TR -> { ny += dy; nw += dx; nh -= dy }
                                        Handle.TL -> { nx += dx; ny += dy; nw -= dx; nh -= dy }
                                        Handle.NONE -> {}
                                    }
                                    nw = nw.coerceAtLeast(30f); nh = nh.coerceAtLeast(30f)
                                    onTransform(cur.id, nx, ny, nw, nh, cur.rotation, false)
                                }
                                DragMode.PanCanvas -> onZoomPan(zoom, pan + dragAmount)
                                DragMode.None -> {}
                            }
                        },
                        onDragEnd = {
                            if (dragMode is DragMode.Move || dragMode is DragMode.Resize) {
                                val id = startElement?.id
                                val cur = id?.let { project.elements.firstOrNull { e -> e.id == it } }
                                if (cur != null) onTransform(cur.id, cur.x, cur.y, cur.width, cur.height, cur.rotation, true)
                            }
                            dragMode = DragMode.None; startElement = null
                        },
                        onDragCancel = { dragMode = DragMode.None; startElement = null }
                    )
                }
        ) {
            // checkerboard for transparency
            drawRect(Color(0xFFCCCCCC), topLeft = canvasOffset, size = Size(canvasW * totalScale, canvasH * totalScale))
            val tile = 20f * totalScale
            var yy = 0f
            while (yy < canvasH * totalScale) {
                var xx = 0f
                while (xx < canvasW * totalScale) {
                    if (((xx / tile).toInt() + (yy / tile).toInt()) % 2 == 0) {
                        drawRect(Color.White, topLeft = canvasOffset + Offset(xx, yy), size = Size(tile, tile))
                    }
                    xx += tile
                }
                yy += tile
            }

            drawIntoCanvas { c ->
                c.save()
                c.translate(canvasOffset.x, canvasOffset.y)
                c.scale(totalScale, totalScale)
                // background
                drawBg(c, project)
                // elements
                project.elements.forEach { el ->
                    if (!el.visible) return@forEach
                    c.save()
                    val cx = el.x + el.width / 2f; val cy = el.y + el.height / 2f
                    c.rotate(el.rotation, cx, cy)
                    when (el) {
                        is CanvasElement.ShapeElement -> drawShapeCompose(c, el)
                        is CanvasElement.ImageElement -> drawImageCompose(c, el, imageCache[el.src])
                        is CanvasElement.TextElement -> drawTextCompose(c, el)
                    }
                    c.restore()
                }
                // selection
                selectedId?.let { id -> project.elements.firstOrNull { it.id == id } }?.let { sel ->
                    c.save()
                    val cx = sel.x + sel.width / 2f; val cy = sel.y + sel.height / 2f
                    c.rotate(sel.rotation, cx, cy)
                    val p = android.graphics.Paint().apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 2f / totalScale.coerceAtLeast(0.001f); color = android.graphics.Color.CYAN }
                    c.nativeCanvas.drawRect(sel.x, sel.y, sel.x + sel.width, sel.y + sel.height, p)
                    val hs = 10f / totalScale.coerceAtLeast(0.001f)
                    val fill = android.graphics.Paint().apply { style = android.graphics.Paint.Style.FILL; color = android.graphics.Color.WHITE }
                    for ((hx, hy) in handlePoints(sel)) {
                        c.nativeCanvas.drawRect(hx - hs, hy - hs, hx + hs, hy + hs, fill)
                        c.nativeCanvas.drawRect(hx - hs, hy - hs, hx + hs, hy + hs, p)
                    }
                    c.restore()
                }
                c.restore()
            }
        }
    }
}

private enum class Handle { NONE, TL, TR, BL, BR }
private sealed class DragMode { data object None : DragMode(); data object Move : DragMode(); data object PanCanvas : DragMode(); data class Resize(val handle: Handle) : DragMode() }

private fun handlePoints(el: CanvasElement): List<Pair<Float, Float>> = listOf(
    el.x to el.y, (el.x + el.width) to el.y, el.x to (el.y + el.height), (el.x + el.width) to (el.y + el.height)
)

private fun hitHandle(el: CanvasElement, p: Offset): Handle {
    val r = 24f
    return when {
        abs(p.x - el.x) < r && abs(p.y - el.y) < r -> Handle.TL
        abs(p.x - (el.x + el.width)) < r && abs(p.y - el.y) < r -> Handle.TR
        abs(p.x - el.x) < r && abs(p.y - (el.y + el.height)) < r -> Handle.BL
        abs(p.x - (el.x + el.width)) < r && abs(p.y - (el.y + el.height)) < r -> Handle.BR
        else -> Handle.NONE
    }
}

private fun drawBg(c: androidx.compose.ui.graphics.drawscope.DrawScope, project: DesignProject) {
    // Drawn via native canvas for simplicity
}
private fun drawBg(c: androidx.compose.ui.graphics.Canvas, project: DesignProject) {
    val bg = project.background
    val w = project.width.toFloat(); val h = project.height.toFloat()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    when (bg.type) {
        BackgroundType.SOLID -> { paint.color = bg.color1.toInt(); c.nativeCanvas.drawRect(0f, 0f, w, h, paint) }
        BackgroundType.TRANSPARENT -> { /* checkerboard already drawn */ }
        BackgroundType.LINEAR_GRADIENT -> {
            val r = Math.toRadians(bg.gradientAngle.toDouble())
            val cx = w / 2f; val cy = h / 2f; val len = max(w, h)
            val x0 = cx - cos(r).toFloat() * len; val y0 = cy - sin(r).toFloat() * len
            val x1 = cx + cos(r).toFloat() * len; val y1 = cy + sin(r).toFloat() * len
            paint.shader = android.graphics.LinearGradient(x0, y0, x1, y1, bg.color1.toInt(), bg.color2.toInt(), android.graphics.Shader.TileMode.CLAMP)
            c.nativeCanvas.drawRect(0f, 0f, w, h, paint)
        }
        BackgroundType.RADIAL_GRADIENT -> {
            paint.shader = android.graphics.RadialGradient(w/2f, h/2f, max(w,h)/2f, bg.color1.toInt(), bg.color2.toInt(), android.graphics.Shader.TileMode.CLAMP)
            c.nativeCanvas.drawRect(0f,0f,w,h,paint)
        }
        BackgroundType.IMAGE -> { paint.color = bg.color1.toInt(); c.nativeCanvas.drawRect(0f,0f,w,h,paint) }
    }
}

private fun drawShapeCompose(c: androidx.compose.ui.graphics.Canvas, el: CanvasElement.ShapeElement) {
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.FILL; color = el.fillColor.toInt(); alpha = ((Color(el.fillColor).alpha) * el.opacity * 255).toInt().coerceIn(0,255) }
    val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; color = el.strokeColor.toInt(); strokeWidth = el.strokeWidth; alpha = ((Color(el.strokeColor).alpha) * el.opacity * 255).toInt().coerceIn(0,255) }
    val r = android.graphics.RectF(el.x, el.y, el.x + el.width, el.y + el.height)
    when (el.shapeType) {
        ShapeType.RECTANGLE -> { c.nativeCanvas.drawRect(r, fill); if (el.strokeWidth > 0) c.nativeCanvas.drawRect(r, stroke) }
        ShapeType.ROUNDED_RECTANGLE -> { val rad = min(el.width, el.height) * 0.12f; c.nativeCanvas.drawRoundRect(r, rad, rad, fill); if (el.strokeWidth > 0) c.nativeCanvas.drawRoundRect(r, rad, rad, stroke) }
        ShapeType.CIRCLE -> { c.nativeCanvas.drawOval(r, fill); if (el.strokeWidth > 0) c.nativeCanvas.drawOval(r, stroke) }
        ShapeType.TRIANGLE -> { val p = android.graphics.Path().apply { moveTo(r.centerX(), r.top); lineTo(r.right, r.bottom); lineTo(r.left, r.bottom); close() }; c.nativeCanvas.drawPath(p, fill); if (el.strokeWidth > 0) c.nativeCanvas.drawPath(p, stroke) }
        ShapeType.STAR -> { val p = star(r); c.nativeCanvas.drawPath(p, fill); if (el.strokeWidth > 0) c.nativeCanvas.drawPath(p, stroke) }
        ShapeType.LINE -> { c.nativeCanvas.drawLine(r.left, r.centerY(), r.right, r.centerY(), android.graphics.Paint(fill).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = max(4f, el.strokeWidth) }) }
        ShapeType.ARROW -> {
            val lp = android.graphics.Paint(fill).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = max(6f, el.strokeWidth); strokeCap = android.graphics.Paint.Cap.ROUND }
            c.nativeCanvas.drawLine(r.left, r.centerY(), r.right - 20f, r.centerY(), lp)
            val ap = android.graphics.Path().apply { moveTo(r.right, r.centerY()); lineTo(r.right - 28f, r.centerY() - 18f); lineTo(r.right - 28f, r.centerY() + 18f); close() }
            c.nativeCanvas.drawPath(ap, android.graphics.Paint(fill).apply { style = android.graphics.Paint.Style.FILL })
        }
    }
}
private fun star(r: android.graphics.RectF): android.graphics.Path {
    val path = android.graphics.Path()
    val cx = r.centerX(); val cy = r.centerY(); val outer = min(r.width(), r.height()) / 2f; val inner = outer * 0.45f
    for (i in 0 until 10) { val a = Math.toRadians((i * 36 - 90).toDouble()); val rad = if (i % 2 == 0) outer else inner; val x = cx + cos(a).toFloat() * rad; val y = cy + sin(a).toFloat() * rad; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
    path.close(); return path
}

private fun drawImageCompose(c: androidx.compose.ui.graphics.Canvas, el: CanvasElement.ImageElement, img: ImageBitmap?) {
    val dst = android.graphics.RectF(el.x, el.y, el.x + el.width, el.y + el.height)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        alpha = (el.opacity * 255).toInt().coerceIn(0,255)
        colorFilter = CanvasRenderer.colorMatrixFilter(el.brightness, el.contrast, el.saturation, el.grayscale)
    }
    c.nativeCanvas.save()
    if (el.cornerRadius > 0f) {
        val path = android.graphics.Path().apply { addRoundRect(dst, el.cornerRadius, el.cornerRadius, android.graphics.Path.Direction.CW) }
        c.nativeCanvas.clipPath(path)
    }
    if (img != null) {
        c.nativeCanvas.drawBitmap(img.asAndroidBitmap(), null, dst, paint)
    } else {
        val ph = android.graphics.Paint().apply { color = android.graphics.Color.DKGRAY; alpha = 80 }
        c.nativeCanvas.drawRect(dst, ph)
    }
    c.nativeCanvas.restore()
}

private fun drawTextCompose(c: androidx.compose.ui.graphics.Canvas, el: CanvasElement.TextElement) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = el.color.toInt()
        alpha = ((Color(el.color).alpha) * el.opacity * 255).toInt().coerceIn(0,255)
        textSize = el.fontSize
        isFakeBoldText = el.bold
        textSkewX = if (el.italic) -0.25f else 0f
        isUnderlineText = el.underline
        typeface = when (el.fontFamily.lowercase()) { "serif","amiri" -> android.graphics.Typeface.SERIF; "monospace" -> android.graphics.Typeface.MONOSPACE; else -> android.graphics.Typeface.SANS_SERIF }
        typeface = android.graphics.Typeface.create(typeface, if (el.bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
    }
    if (el.shadowEnabled) paint.setShadowLayer(el.shadowRadius, el.shadowOffsetX, el.shadowOffsetY, el.shadowColor.toInt())
    val lines = wrap(el.text, paint, el.width)
    val lineH = paint.fontSpacing * el.lineHeight
    val totalH = lines.size * lineH
    var y = el.y + (el.height - totalH) / 2f - paint.fontMetrics.ascent
    if (el.backgroundPill) {
        val bgP = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = el.backgroundColor.toInt() }
        val pad = 12f
        c.nativeCanvas.drawRoundRect(android.graphics.RectF(el.x - pad, el.y + (el.height - totalH)/2f - pad, el.x + el.width + pad, el.y + (el.height + totalH)/2f + pad), el.backgroundRadius, el.backgroundRadius, bgP)
    }
    lines.forEach { line ->
        val x = when (el.alignment) { TextAlignment.LEFT -> el.x; TextAlignment.CENTER -> el.x + (el.width - paint.measureText(line)) / 2f; TextAlignment.RIGHT -> el.x + el.width - paint.measureText(line) }
        c.nativeCanvas.drawText(line, x, y, paint)
        y += lineH
    }
}

private fun wrap(text: String, paint: android.graphics.Paint, maxWidth: Float): List<String> {
    val out = mutableListOf<String>()
    text.split("\n").forEach { para ->
        val words = para.split(" "); var line = ""
        for (w in words) { val cand = if (line.isEmpty()) w else "$line $w"; if (paint.measureText(cand) <= maxWidth || line.isEmpty()) line = cand else { out.add(line); line = w } }
        out.add(line)
    }
    return out.ifEmpty { listOf("") }
}
