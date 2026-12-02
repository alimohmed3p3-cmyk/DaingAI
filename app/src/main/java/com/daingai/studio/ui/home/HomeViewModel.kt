package com.daingai.studio.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daingai.studio.data.repository.ProjectRepository
import com.daingai.studio.domain.model.DesignProject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val projectRepository: ProjectRepository) : ViewModel() {
    val projects: StateFlow<List<DesignProject>> = projectRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteProject(id: String) { viewModelScope.launch { projectRepository.deleteProject(id) } }
    fun duplicateProject(id: String) { viewModelScope.launch { projectRepository.duplicateProject(id) } }
    fun renameProject(project: DesignProject, name: String) {
        viewModelScope.launch { projectRepository.saveProject(project.copy(name = name)) }
    }
}
