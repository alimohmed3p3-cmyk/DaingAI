package com.daingai.studio.ui.editor

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daingai.studio.di.AppContainer
import com.daingai.studio.domain.model.*
import com.daingai.studio.ui.home.simpleFactory
import com.daingai.studio.util.BackgroundRemover
import com.daingai.studio.util.loadBitmap
import com.daingai.studio.util.saveBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    container: AppContainer,
    projectId: String?,
    initialWidth: Int,
    initialHeight: Int,
    initialName: String,
    initialPrompt: String,
    onBack: () -> Unit
) {
    val vm: EditorViewModel = viewModel(factory = simpleFactory { EditorViewModel(container.projectRepository, container.aiRepository, container.exportRepository) })
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showLayers by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showTextSheet by remember { mutableStateOf(false) }
    var showShapeSheet by remember { mutableStateOf(false) }
    var showBgSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showImageSheet by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val path = withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "images").apply { mkdirs() }
                val file = File(dir, "img_${System.currentTimeMillis()}.png")
                ctx.contentResolver.openInputStream(uri)?.use { inp -> FileOutputStream(file).use { out -> inp.copyTo(out) } }
                file.absolutePath
            }
            val p = ui.project
            vm.addElement(CanvasElement.ImageElement(name = "Image", src = path, x = p.width * 0.1f, y = p.height * 0.1f, width = p.width * 0.8f, height = p.height * 0.5f))
        }
    }

    LaunchedEffect(projectId, initialWidth, initialHeight, initialName, initialPrompt) {
        vm.load(projectId, initialWidth, initialHeight, initialName, initialPrompt)
    }

    LaunchedEffect(ui.message) {
        val msg = ui.message ?: return@LaunchedEffect
        if (msg.startsWith("SHARE:")) {
            val uri = Uri.parse(msg.removePrefix("SHARE:"))
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = ctx.contentResolver.getType(uri) ?: "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "Share design"))
        } else {
            snackbar.showSnackbar(msg)
        }
        vm.clearMessage()
    }

    fun removeBackground(element: CanvasElement.ImageElement) {
        scope.launch {
            val bitmap = loadBitmap(ctx, element.src)
            if (bitmap == null) {
                snackbar.showSnackbar("Could not load image")
                return@launch
            }
            val cutout = BackgroundRemover.remove(bitmap)
            if (cutout == null) {
                snackbar.showSnackbar("No subject detected in this image")
                return@launch
            }
            val path = saveBitmap(ctx, cutout, "cutout")
            vm.updateElement(element.id, { (it as CanvasElement.ImageElement).copy(src = path) })
            snackbar.showSnackbar("Background removed")
            showImageSheet = false
        }
    }

    val selectedElement = ui.selectedId?.let { id -> ui.project.elements.firstOrNull { it.id == id } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui.project.name, maxLines = 1) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { vm.undo() }, enabled = ui.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo") }
                    IconButton(onClick = { vm.redo() }, enabled = ui.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo") }
                    IconButton(onClick = { showLayers = true }) { Icon(Icons.Default.Layers, "Layers") }
                    IconButton(onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) { renderProject(ctx, ui.project) }
                            vm.save(bmp)
                        }
                    }) { Icon(Icons.Default.Save, "Save") }
                    IconButton(onClick = { vm.showExport(true) }) { Icon(Icons.Default.IosShare, "Export") }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                IconButton(onClick = { showAddSheet = true }) { Icon(Icons.Default.AddBox, "Add") }
                IconButton(onClick = { showTextSheet = true }) { Icon(Icons.Default.TextFields, "Text") }
                IconButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Default.Image, "Image") }
                IconButton(onClick = { showShapeSheet = true }) { Icon(Icons.Default.Category, "Shapes") }
                IconButton(onClick = { showBgSheet = true }) { Icon(Icons.Default.FormatColorFill, "Background") }
                IconButton(onClick = { showAiSheet = true }) { Icon(Icons.Default.AutoAwesome, "AI") }
                Spacer(Modifier.weight(1f))
                if (selectedElement is CanvasElement.ImageElement) {
                    IconButton(onClick = { showImageSheet = true }) { Icon(Icons.Default.Tune, "Image options") }
                }
                if (selectedElement != null) {
                    IconButton(onClick = { vm.duplicateSelected() }) { Icon(Icons.Default.ContentCopy, "Duplicate") }
                    IconButton(onClick = { vm.deleteSelected() }) { Icon(Icons.Default.Delete, "Delete") }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(MaterialTheme.colorScheme.surfaceVariant)) {
            CanvasViewport(
                project = ui.project,
                selectedId = ui.selectedId,
                zoom = ui.zoom,
                pan = ui.pan,
                onSelect = vm::select,
                onTransform = { id, x, y, w, h, r, record -> vm.updateElement(id, { e -> e.withTransform(x, y, w, h, r) }, record) },
                onZoomPan = vm::updateZoomPan
            )
            if (ui.isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }

    if (showLayers) LayerSheet(ui.project, ui.selectedId, onDismiss = { showLayers = false }, onSelect = vm::select, onDelete = { vm.updateElements(ui.project.elements.filterNot { e -> e.id == it }); if (ui.selectedId == it) vm.select(null) }, onDuplicate = { id -> vm.select(id); vm.duplicateSelected() }, onToggleLock = vm::toggleLock, onToggleVisible = vm::toggleVisible, onMove = { id, delta -> vm.select(id); if (delta > 0) vm.bringForward() else vm.sendBackward() })
    if (showAddSheet) AddSheet(onDismiss = { showAddSheet = false }, onAddText = { vm.addElement(CanvasElement.TextElement(name = "Text", x = ui.project.width * 0.15f, y = ui.project.height * 0.4f, width = ui.project.width * 0.7f, height = 120f)); showAddSheet = false; showTextSheet = true }, onAddShape = { showAddSheet = false; showShapeSheet = true }, onAddImage = { showAddSheet = false; imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
    if (showTextSheet) TextToolSheet(ui.project, ui.selectedId, onDismiss = { showTextSheet = false }, onUpdate = { id, t -> vm.updateElement(id, t) }, onAiCopy = { prompt, lang -> vm.magicCopy(prompt, lang) })
    if (showShapeSheet) ShapeToolSheet(onDismiss = { showShapeSheet = false }, onAdd = { vm.addElement(it); showShapeSheet = false })
    if (showBgSheet) BackgroundSheet(ui.project.background, onDismiss = { showBgSheet = false }, onChange = vm::setBackground)
    if (showImageSheet && selectedElement is CanvasElement.ImageElement) ImageToolSheet(
        element = selectedElement,
        onDismiss = { showImageSheet = false },
        onUpdate = { updated -> vm.updateElement(updated.id, { updated }, record = false) },
        onRemoveBackground = { removeBackground(selectedElement) },
        isBusy = ui.isLoading
    )
    if (showAiSheet) AiSheet(onDismiss = { showAiSheet = false }, onMagicDesign = { vm.generateMagicDesign(it); showAiSheet = false }, onGenerateImage = { p, s -> vm.generateImage(p, s); showAiSheet = false })
    if (ui.showExportDialog) ExportDialog(onDismiss = { vm.showExport(false) }, onExport = { format, quality, share ->
        scope.launch {
            val bmp = withContext(Dispatchers.Default) { renderProject(ctx, ui.project) }
            vm.export(bmp, ui.project.name.replace("\\s+".toRegex(), "_"), format, quality, share)
        }
    }, onPdf = {
        scope.launch {
            val bmp = withContext(Dispatchers.Default) { renderProject(ctx, ui.project) }
            vm.exportPdf(bmp, ui.project.name.replace("\\s+".toRegex(), "_"))
        }
    })
}

fun CanvasElement.withTransform(x: Float, y: Float, w: Float, h: Float, r: Float): CanvasElement = when (this) {
    is CanvasElement.TextElement -> copy(x = x, y = y, width = w, height = h, rotation = r)
    is CanvasElement.ImageElement -> copy(x = x, y = y, width = w, height = h, rotation = r)
    is CanvasElement.ShapeElement -> copy(x = x, y = y, width = w, height = h, rotation = r)
}

suspend fun renderProject(context: android.content.Context, project: DesignProject): android.graphics.Bitmap = withContext(Dispatchers.IO) {
    val cache = mutableMapOf<String, android.graphics.Bitmap?>()
    fun load(src: String): android.graphics.Bitmap? = cache.getOrPut(src) {
        runCatching {
            when {
                src.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(src))?.use { BitmapFactory.decodeStream(it) }
                src.startsWith("http") -> {
                    val conn = java.net.URL(src).openConnection(); conn.connectTimeout = 10000; conn.readTimeout = 15000
                    conn.getInputStream().use { BitmapFactory.decodeStream(it) }
                }
                src.startsWith("data:image") -> {
                    val b64 = src.substringAfter(",")
                    val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                else -> BitmapFactory.decodeFile(src)
            }
        }.getOrNull()
    }
    com.daingai.studio.ui.editor.CanvasRenderer.render(project, ::load)
}
