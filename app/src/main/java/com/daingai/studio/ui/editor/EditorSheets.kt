package com.daingai.studio.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.daingai.studio.data.export.ExportFormat
import com.daingai.studio.domain.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayerSheet(
    project: DesignProject, selectedId: String?,
    onDismiss: () -> Unit, onSelect: (String) -> Unit, onDelete: (String) -> Unit,
    onDuplicate: (String) -> Unit, onToggleLock: (String) -> Unit, onToggleVisible: (String) -> Unit,
    onMove: (String, Int) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp)) {
            Text("Layers", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                itemsIndexed(project.elements.asReversed()) { revIdx, el ->
                    val idx = project.elements.lastIndex - revIdx
                    val selected = el.id == selectedId
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onSelect(el.id) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            when (el) { is CanvasElement.TextElement -> Icons.Default.TextFields; is CanvasElement.ImageElement -> Icons.Default.Image; is CanvasElement.ShapeElement -> Icons.Default.Category },
                            null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(el.name, Modifier.weight(1f))
                        IconButton(onClick = { onToggleVisible(el.id) }) { Icon(if (el.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, "vis") }
                        IconButton(onClick = { onToggleLock(el.id) }) { Icon(if (el.locked) Icons.Default.Lock else Icons.Default.LockOpen, "lock") }
                        IconButton(onClick = { if (idx < project.elements.lastIndex) onMove(el.id, +1) }) { Icon(Icons.Default.ArrowUpward, "up") }
                        IconButton(onClick = { if (idx > 0) onMove(el.id, -1) }) { Icon(Icons.Default.ArrowDownward, "down") }
                        IconButton(onClick = { onDuplicate(el.id) }) { Icon(Icons.Default.ContentCopy, "dup") }
                        IconButton(onClick = { onDelete(el.id) }) { Icon(Icons.Default.Delete, "del") }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(onDismiss: () -> Unit, onAddText: () -> Unit, onAddShape: () -> Unit, onAddImage: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add Element", style = MaterialTheme.typography.titleLarge)
            ListItem(headlineContent = { Text("Text") }, leadingContent = { Icon(Icons.Default.TextFields, null) }, modifier = Modifier.clickable { onAddText() })
            ListItem(headlineContent = { Text("Image from Gallery") }, leadingContent = { Icon(Icons.Default.Image, null) }, modifier = Modifier.clickable { onAddImage() })
            ListItem(headlineContent = { Text("Shape") }, leadingContent = { Icon(Icons.Default.Category, null) }, modifier = Modifier.clickable { onAddShape() })
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextToolSheet(project: DesignProject, selectedId: String?, onDismiss: () -> Unit, onUpdate: (String, (CanvasElement) -> CanvasElement) -> Unit, onAiCopy: (String, String) -> Unit) {
    val el = selectedId?.let { id -> project.elements.firstOrNull { it.id == id } } as? CanvasElement.TextElement
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Text", style = MaterialTheme.typography.titleLarge)
            if (el == null) {
                Text("Select a text layer to edit.")
            } else {
                OutlinedTextField(value = el.text, onValueChange = { v -> onUpdate(el.id) { (it as CanvasElement.TextElement).copy(text = v) } }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = el.bold, onClick = { onUpdate(el.id) { (it as CanvasElement.TextElement).copy(bold = !el.bold) } }, label = { Text("B") })
                    FilterChip(selected = el.italic, onClick = { onUpdate(el.id) { (it as CanvasElement.TextElement).copy(italic = !el.italic) } }, label = { Text("I") })
                    FilterChip(selected = el.underline, onClick = { onUpdate(el.id) { (it as CanvasElement.TextElement).copy(underline = !el.underline) } }, label = { Text("U") })
                }
                Text("Alignment")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextAlignment.entries.forEach { a ->
                        FilterChip(selected = el.alignment == a, onClick = { onUpdate(el.id) { (it as CanvasElement.TextElement).copy(alignment = a) } }, label = { Text(a.name.take(1)) })
                    }
                }
                Text("Font")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Sans","Serif","Monospace","Cairo","Tajawal","Amiri").forEach { f ->
                        FilterChip(selected = el.fontFamily == f, onClick = { onUpdate(el.id) { (it as CanvasElement.TextElement).copy(fontFamily = f) } }, label = { Text(f) })
                    }
                }
                Text("Size: ${el.fontSize.toInt()}")
                Slider(value = el.fontSize, onValueChange = { v -> onUpdate(el.id) { (it as CanvasElement.TextElement).copy(fontSize = v) } }, valueRange = 12f..140f)
                ColorRow("Color", el.color) { c -> onUpdate(el.id) { (it as CanvasElement.TextElement).copy(color = c) } }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Shadow"); Spacer(Modifier.weight(1f)); Switch(checked = el.shadowEnabled, onCheckedChange = { v -> onUpdate(el.id) { (it as CanvasElement.TextElement).copy(shadowEnabled = v) } }) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Background pill"); Spacer(Modifier.weight(1f)); Switch(checked = el.backgroundPill, onCheckedChange = { v -> onUpdate(el.id) { (it as CanvasElement.TextElement).copy(backgroundPill = v) } }) }
                HorizontalDivider()
                Text("AI Magic Copywriter")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { onAiCopy("Write a catchy headline", "en") }, label = { Text("Headline") })
                    AssistChip(onClick = { onAiCopy("Write a social caption", "en") }, label = { Text("Caption") })
                    AssistChip(onClick = { onAiCopy("Rewrite and improve", "en") }, label = { Text("Rewrite") })
                    AssistChip(onClick = { onAiCopy("Translate", "ar") }, label = { Text("AR") })
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShapeToolSheet(onDismiss: () -> Unit, onAdd: (CanvasElement.ShapeElement) -> Unit) {
    val shapes = ShapeType.entries
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp)) {
            Text("Shapes & Icons", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            shapes.forEach { s ->
                ListItem(headlineContent = { Text(s.name.replace('_', ' ')) }, modifier = Modifier.clickable {
                    onAdd(CanvasElement.ShapeElement(name = s.name.lowercase().replaceFirstChar { it.uppercase() }, shapeType = s, x = 120f, y = 120f, width = 300f, height = if (s == ShapeType.LINE) 24f else 240f))
                })
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundSheet(bg: CanvasBackground, onDismiss: () -> Unit, onChange: (CanvasBackground) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Background", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackgroundType.entries.forEach { t ->
                    FilterChip(selected = bg.type == t, onClick = { onChange(bg.copy(type = t)) }, label = { Text(t.name.take(4)) })
                }
            }
            ColorRow("Color 1", bg.color1) { c -> onChange(bg.copy(color1 = c)) }
            if (bg.type == BackgroundType.LINEAR_GRADIENT || bg.type == BackgroundType.RADIAL_GRADIENT) {
                ColorRow("Color 2", bg.color2) { c -> onChange(bg.copy(color2 = c)) }
            }
            if (bg.type == BackgroundType.LINEAR_GRADIENT) {
                Text("Angle: ${bg.gradientAngle.toInt()}°")
                Slider(value = bg.gradientAngle, onValueChange = { onChange(bg.copy(gradientAngle = it)) }, valueRange = 0f..360f)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSheet(onDismiss: () -> Unit, onMagicDesign: (String) -> Unit, onGenerateImage: (String, String) -> Unit) {
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Realistic") }
    val styles = listOf("Realistic", "3D", "Anime", "Minimal Vector", "Logo")
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daing AI", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Describe your design or image") }, modifier = Modifier.fillMaxWidth())
            Text("Image style")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { styles.forEach { s -> FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) }) } }
            Button(onClick = { if (prompt.isNotBlank()) onMagicDesign(prompt) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("Magic Design (Template)") }
            OutlinedButton(onClick = { if (prompt.isNotBlank()) onGenerateImage(prompt, style) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Image, null); Spacer(Modifier.width(8.dp)); Text("Generate Image") }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun ExportDialog(onDismiss: () -> Unit, onExport: (ExportFormat, Int, Boolean) -> Unit, onPdf: () -> Unit) {
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var quality by remember { mutableStateOf(95f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = format == ExportFormat.PNG, onClick = { format = ExportFormat.PNG }, label = { Text("PNG") })
                    FilterChip(selected = format == ExportFormat.JPG, onClick = { format = ExportFormat.JPG }, label = { Text("JPG") })
                }
                if (format == ExportFormat.JPG) {
                    Text("Quality: ${quality.toInt()}")
                    Slider(value = quality, onValueChange = { quality = it }, valueRange = 50f..100f)
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onExport(format, quality.toInt(), false) }) { Text("Save") }
                TextButton(onClick = { onExport(format, quality.toInt(), true) }) { Text("Share") }
                TextButton(onClick = onPdf) { Text("PDF") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageToolSheet(
    element: CanvasElement.ImageElement,
    onDismiss: () -> Unit,
    onUpdate: (CanvasElement.ImageElement) -> Unit,
    onRemoveBackground: () -> Unit,
    isBusy: Boolean
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Image Options", style = MaterialTheme.typography.titleLarge)
            Text("Opacity: ${(element.opacity * 100).toInt()}%")
            Slider(
                value = element.opacity,
                onValueChange = { onUpdate(element.copy(opacity = it)) },
                valueRange = 0f..1f
            )
            Text("Corner radius: ${element.cornerRadius.toInt()}")
            Slider(
                value = element.cornerRadius,
                onValueChange = { onUpdate(element.copy(cornerRadius = it)) },
                valueRange = 0f..200f
            )
            Text("Brightness: ${(element.brightness * 100).toInt()}%")
            Slider(
                value = element.brightness,
                onValueChange = { onUpdate(element.copy(brightness = it)) },
                valueRange = -1f..1f
            )
            Text("Contrast: ${(element.contrast * 100).toInt()}%")
            Slider(
                value = element.contrast,
                onValueChange = { onUpdate(element.copy(contrast = it)) },
                valueRange = 0.2f..2f
            )
            Text("Saturation: ${(element.saturation * 100).toInt()}%")
            Slider(
                value = element.saturation,
                onValueChange = { onUpdate(element.copy(saturation = it)) },
                valueRange = 0f..2f
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Grayscale")
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = element.grayscale,
                    onCheckedChange = { onUpdate(element.copy(grayscale = it)) }
                )
            }
            Button(
                onClick = onRemoveBackground,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.AutoFixHigh, null)
                }
                Spacer(Modifier.width(8.dp))
                Text("Remove Background (AI)")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun ColorRow(label: String, value: Long, onPick: (Long) -> Unit) {
    val colors = listOf(0xFFFFFFFF, 0xFF000000, 0xFF7C4DFF, 0xFF22D3EE, 0xFFFF3366, 0xFFFFD166, 0xFF06D6A0, 0xFF1A73E8)
    Column {
        Text(label)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            colors.forEach { c ->
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).background(Color(c)).clickable { onPick(c) }
                    .then(if (value == c) Modifier.background(Color.Transparent) else Modifier))
            }
        }
    }
}
