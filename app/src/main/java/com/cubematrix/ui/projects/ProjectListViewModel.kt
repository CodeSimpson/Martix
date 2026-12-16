package com.cubematrix.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubematrix.data.local.entity.ProjectEntity
import com.cubematrix.data.repository.ProjectRepository
import com.cubematrix.di.ServiceLocator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectListViewModel(
    private val repository: ProjectRepository = ServiceLocator.repository
) : ViewModel() {
    val projects: StateFlow<List<ProjectEntity>> =
        repository.observeProjects().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun createProject(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val project = repository.createProject(name)
            onCreated(project.id)
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch { repository.deleteProject(project) }
    }

    fun renameProject(id: String, name: String) {
        viewModelScope.launch { repository.renameProject(id, name) }
    }
}
