package com.cubematrix.ui.threviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubematrix.data.local.entity.CubeEntity
import com.cubematrix.data.repository.ProjectRepository
import com.cubematrix.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ThreeReviewsViewModel(
    private val repository: ProjectRepository = ServiceLocator.repository
) : ViewModel() {
    private var currentProjectId: String? = null

    private val _cubes = MutableStateFlow<List<CubeEntity>>(emptyList())
    val cubes: StateFlow<List<CubeEntity>> = _cubes.asStateFlow()

    fun load(projectId: String) {
        if (projectId == currentProjectId) return
        currentProjectId = projectId
        // 用 Flow 订阅，3D 编辑变化时三视图实时同步
        viewModelScope.launch {
            repository.observeCubes(projectId).collect { _cubes.value = it }
        }
    }
}
