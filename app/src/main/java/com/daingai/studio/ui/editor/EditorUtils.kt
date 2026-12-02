package com.daingai.studio.ui.editor

import com.daingai.studio.domain.model.CanvasElement
import com.daingai.studio.domain.model.DesignProject

fun DesignProject.selectedElement(selectedId: String?): CanvasElement? =
    selectedId?.let { id -> elements.firstOrNull { it.id == id } }
