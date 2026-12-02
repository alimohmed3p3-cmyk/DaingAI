package com.daingai.studio.ui.editor

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daingai.studio.data.ai.AiRepository
import com.daingai.studio.data.export.ExportFormat
import com.daingai.studio.data.export.ExportRepository
import com.daingai.studio.data.repository.ProjectRepository
import com.daingai.studio.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class EditorUiState(
    val project: DesignProject = DesignProject(),
    val selectedId: String? = null,
    val zoom: Float = 1f,
    val pan: Offset = Offset.Zero,
    val isLoading: Boolean = false,
    val message: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showExportDialog: Boolean = false
)

class EditorViewModel(
    private val projectRepository: ProjectRepository,
    private val aiRepository: AiRepository,
    private val exportRepository: ExportRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(EditorUiState())
    val ui: StateFlow<EditorUiState> = _ui.asStateFlow()

    private val undoStack = ArrayDeque<List<CanvasElement>>()
    private val redoStack = ArrayDeque<List<CanvasElement>>()
    private val maxHistory = 30

    fun load(projectId: String?, width: Int, height: Int, name: String, prompt: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val project = if (projectId != null) {
                projectRepository.getProject(projectId)
            } else null
            val base = project ?: DesignProject(name = name, width = width, height = height)
            _ui.update { it.copy(project = base, isLoading = false) }
            pushHistory(base.elements)
            if (project == null && prompt.isNotBlank()) {
                generateMagicDesign(prompt)
            }
        }
    }

    fun clearMessage() { _ui.update { it.copy(message = null) } }

    private fun pushHistory(elements: List<CanvasElement>) {
        val snapshot = elements.map { it.copyElement() }
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.addLast(snapshot)
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        _ui.update { it.copy(canUndo = undoStack.size > 1, canRedo = redoStack.isNotEmpty()) }
    }

    fun updateElements(newElements: List<CanvasElement>, record: Boolean = true) {
        _ui.update { it.copy(project = it.project.copy(elements = newElements, updatedAt = System.currentTimeMillis())) }
        if (record) pushHistory(newElements)
    }

    fun select(id: String?) { _ui.update { it.copy(selectedId = id) } }

    fun updateZoomPan(zoom: Float, pan: Offset) { _ui.update { it.copy(zoom = zoom, pan = pan) } }

    fun undo() {
        if (undoStack.size <= 1) return
        val current = undoStack.removeLast()
        redoStack.addLast(current)
        val prev = undoStack.last()
        _ui.update { it.copy(project = it.project.copy(elements = prev.map { e -> e.copyElement() }), selectedId = null) }
        syncHistoryFlags()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(next)
        _ui.update { it.copy(project = it.project.copy(elements = next.map { e -> e.copyElement() }), selectedId = null) }
        syncHistoryFlags()
    }

    fun addElement(element: CanvasElement) {
        updateElements(_ui.value.project.elements + element)
        select(element.id)
    }

    fun updateElement(id: String, transform: (CanvasElement) -> CanvasElement, record: Boolean = true) {
        val els = _ui.value.project.elements.map { if (it.id == id) transform(it) else it }
        updateElements(els, record)
    }

    fun deleteSelected() {
        val id = _ui.value.selectedId ?: return
        updateElements(_ui.value.project.elements.filterNot { it.id == id })
        select(null)
    }

    fun duplicateSelected() {
        val id = _ui.value.selectedId ?: return
        val el = _ui.value.project.elements.firstOrNull { it.id == id } ?: return
        val copy = el.copyElement(newId = UUID.randomUUID().toString(), offsetX = 24f, offsetY = 24f)
        addElement(copy)
    }

    fun bringForward() { reorderSelected(+1) }
    fun sendBackward() { reorderSelected(-1) }

    private fun reorderSelected(delta: Int) {
        val id = _ui.value.selectedId ?: return
        val list = _ui.value.project.elements.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (newIdx == idx) return
        val el = list.removeAt(idx)
        list.add(newIdx, el)
        updateElements(list)
    }

    fun toggleLock(id: String) { updateElement(id, { it.withLocked(!it.locked) }) }
    fun toggleVisible(id: String) { updateElement(id, { it.withVisible(!it.visible) }) }

    fun setBackground(bg: CanvasBackground) {
        _ui.update { it.copy(project = it.project.copy(background = bg, updatedAt = System.currentTimeMillis())) }
    }

    fun setProjectName(name: String) { _ui.update { it.copy(project = it.project.copy(name = name)) } }

    fun save(thumbnail: Bitmap?) {
        viewModelScope.launch {
            val saved = projectRepository.saveProject(_ui.value.project, thumbnail)
            _ui.update { it.copy(project = saved, message = "Project saved") }
        }
    }

    fun showExport(show: Boolean) { _ui.update { it.copy(showExportDialog = show) } }

    fun export(bitmap: Bitmap, name: String, format: ExportFormat, quality: Int, share: Boolean) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val result = if (share) exportRepository.createShareUri(bitmap, name, format, quality)
            else exportRepository.saveToGallery(bitmap, name, format, quality)
            _ui.update { it.copy(isLoading = false, showExportDialog = false) }
            result.onSuccess { uri ->
                _ui.update { it.copy(message = if (share) "SHARE:${uri}" else "Exported to Gallery") }
            }.onFailure { e -> _ui.update { it.copy(message = "Export failed: ${e.message}") } }
        }
    }

    fun exportPdf(bitmap: Bitmap, name: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val res = exportRepository.savePdf(bitmap, name)
            _ui.update { it.copy(isLoading = false, showExportDialog = false) }
            res.onSuccess { uri -> _ui.update { it.copy(message = "SHARE:$uri") } }
                .onFailure { e -> _ui.update { it.copy(message = "PDF export failed: ${e.message}") } }
        }
    }

    fun generateMagicDesign(prompt: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val p = _ui.value.project
            val res = aiRepository.magicDesign(prompt, p.width, p.height)
            res.onSuccess { generated ->
                val merged = p.copy(background = generated.background, elements = generated.elements, updatedAt = System.currentTimeMillis())
                _ui.update { it.copy(project = merged, isLoading = false, selectedId = null) }
                pushHistory(merged.elements)
            }.onFailure { e -> _ui.update { it.copy(isLoading = false, message = "AI design failed: ${e.message}") } }
        }
    }

    fun generateImage(prompt: String, style: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val p = _ui.value.project
            val res = aiRepository.generateImage(prompt, style, p.width, p.height)
            res.onSuccess { src ->
                val el = CanvasElement.ImageElement(
                    name = "AI Image", src = src,
                    x = p.width * 0.1f, y = p.height * 0.1f,
                    width = p.width * 0.8f, height = p.height * 0.5f
                )
                addElement(el)
                _ui.update { it.copy(isLoading = false) }
            }.onFailure { e -> _ui.update { it.copy(isLoading = false, message = "Image generation failed: ${e.message}") } }
        }
    }

    fun magicCopy(prompt: String, targetLang: String) {
        val id = _ui.value.selectedId ?: return
        val el = _ui.value.project.elements.firstOrNull { it.id == id } as? CanvasElement.TextElement ?: return
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val res = aiRepository.magicCopy(prompt, el.text, targetLang)
            res.onSuccess { text ->
                updateElement(id, { (it as CanvasElement.TextElement).copy(text = text) })
                _ui.update { it.copy(isLoading = false) }
            }.onFailure { e -> _ui.update { it.copy(isLoading = false, message = "Copy failed: ${e.message}") } }
        }
    }

    fun removeBackground(id: String, bitmap: Bitmap, onResult: (Bitmap?) -> Unit) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            try {
                val result = com.daingai.studio.util.BackgroundRemover.remove(bitmap)
                onResult(result)
                if (result == null) _ui.update { it.copy(message = "No subject detected") }
            } catch (e: Exception) {
                _ui.update { it.copy(message = "Background removal failed: ${e.message}") }
                onResult(null)
            } finally {
                _ui.update { it.copy(isLoading = false) }
            }
        }
    }
}

fun CanvasElement.copyElement(newId: String = id, offsetX: Float = 0f, offsetY: Float = 0f): CanvasElement = when (this) {
    is CanvasElement.TextElement -> copy(id = newId, x = x + offsetX, y = y + offsetY)
    is CanvasElement.ImageElement -> copy(id = newId, x = x + offsetX, y = y + offsetY)
    is CanvasElement.ShapeElement -> copy(id = newId, x = x + offsetX, y = y + offsetY)
}

fun CanvasElement.withLocked(v: Boolean): CanvasElement = when (this) {
    is CanvasElement.TextElement -> copy(locked = v)
    is CanvasElement.ImageElement -> copy(locked = v)
    is CanvasElement.ShapeElement -> copy(locked = v)
}
fun CanvasElement.withVisible(v: Boolean): CanvasElement = when (this) {
    is CanvasElement.TextElement -> copy(visible = v)
    is CanvasElement.ImageElement -> copy(visible = v)
    is CanvasElement.ShapeElement -> copy(visible = v)
}
