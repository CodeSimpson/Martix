package com.cubematrix.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubematrix.data.local.entity.CubeEntity
import com.cubematrix.data.repository.ProjectRepository
import com.cubematrix.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EditorViewModel(
    private val repository: ProjectRepository = ServiceLocator.repository
) : ViewModel() {

    data class Cursor(val x: Int, val y: Int, val z: Int)

    /** 单格状态变更：oldColor/newColor 为 null 表示该格无方块。 */
    private data class CubeChange(val x: Int, val y: Int, val z: Int, val oldColor: Int?, val newColor: Int?)
    private class EditorAction(val changes: List<CubeChange>)

    private var currentProjectId: String? = null

    private val _cubes = MutableStateFlow<List<CubeEntity>>(emptyList())
    val cubes: StateFlow<List<CubeEntity>> = _cubes.asStateFlow()

    private val _selectedColor = MutableStateFlow(0xFF1E6FFF.toInt())
    val selectedColor: StateFlow<Int> = _selectedColor.asStateFlow()

    private val _recentColors = MutableStateFlow<List<Int>>(emptyList())
    val recentColors: StateFlow<List<Int>> = _recentColors.asStateFlow()

    private val _recolorMode = MutableStateFlow(false)
    val recolorMode: StateFlow<Boolean> = _recolorMode.asStateFlow()

    private val _cursor = MutableStateFlow(Cursor(0, 0, 0))
    val cursor: StateFlow<Cursor> = _cursor.asStateFlow()

    private val undoStack = mutableListOf<EditorAction>()
    private val redoStack = mutableListOf<EditorAction>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    fun load(projectId: String) {
        if (projectId == currentProjectId) return
        currentProjectId = projectId
        undoStack.clear(); redoStack.clear(); updateUndoRedoState()
        viewModelScope.launch {
            repository.observeCubes(projectId).collect { _cubes.value = it }
        }
    }

    fun setSelectedColor(color: Int) {
        _selectedColor.value = color
        _recentColors.value = (listOf(color) + _recentColors.value.filter { it != color }).take(8)
    }

    fun setRecolorMode(on: Boolean) { _recolorMode.value = on }

    fun moveCursor(x: Int, y: Int, z: Int) {
        _cursor.value = Cursor(x.coerceIn(0, 5), y.coerceIn(0, 5), z.coerceIn(0, 5))
    }

    private fun colorAt(x: Int, y: Int, z: Int): Int? =
        _cubes.value.firstOrNull { it.x == x && it.y == y && it.z == z }?.color

    private fun record(action: EditorAction) {
        undoStack.add(action)
        while (undoStack.size > 20) undoStack.removeAt(0)
        redoStack.clear()
        updateUndoRedoState()
    }

    private fun updateUndoRedoState() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun placeAtCursor(projectId: String) {
        val c = _cursor.value
        if (colorAt(c.x, c.y, c.z) != null) return  // 占用时不放置
        val color = _selectedColor.value
        record(EditorAction(listOf(CubeChange(c.x, c.y, c.z, oldColor = null, newColor = color))))
        viewModelScope.launch {
            repository.upsertCube(projectId, c.x, c.y, c.z, color)
            if (c.y < 5) _cursor.value = c.copy(y = c.y + 1)
        }
    }

    fun deleteAtCursor(projectId: String) {
        val c = _cursor.value
        val old = colorAt(c.x, c.y, c.z) ?: return
        record(EditorAction(listOf(CubeChange(c.x, c.y, c.z, oldColor = old, newColor = null))))
        viewModelScope.launch { repository.deleteCubeAt(projectId, c.x, c.y, c.z) }
    }

    fun removeCubeAt(projectId: String, x: Int, y: Int, z: Int) {
        val old = colorAt(x, y, z) ?: return
        record(EditorAction(listOf(CubeChange(x, y, z, oldColor = old, newColor = null))))
        viewModelScope.launch { repository.deleteCubeAt(projectId, x, y, z) }
    }

    fun recolorCube(projectId: String, x: Int, y: Int, z: Int) {
        val old = colorAt(x, y, z) ?: return
        val new = _selectedColor.value
        if (old == new) return
        record(EditorAction(listOf(CubeChange(x, y, z, oldColor = old, newColor = new))))
        viewModelScope.launch { repository.upsertCube(projectId, x, y, z, new) }
    }

    fun clearProject(projectId: String) {
        val snapshot = _cubes.value
        if (snapshot.isEmpty()) return
        record(EditorAction(snapshot.map { CubeChange(it.x, it.y, it.z, oldColor = it.color, newColor = null) }))
        viewModelScope.launch { repository.clearProject(projectId) }
    }

    fun undo(projectId: String) {
        val action = undoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            for (ch in action.changes) {
                if (ch.oldColor != null) repository.upsertCube(projectId, ch.x, ch.y, ch.z, ch.oldColor)
                else repository.deleteCubeAt(projectId, ch.x, ch.y, ch.z)
            }
            redoStack.add(action)
            updateUndoRedoState()
        }
    }

    fun redo(projectId: String) {
        val action = redoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            for (ch in action.changes) {
                if (ch.newColor != null) repository.upsertCube(projectId, ch.x, ch.y, ch.z, ch.newColor)
                else repository.deleteCubeAt(projectId, ch.x, ch.y, ch.z)
            }
            undoStack.add(action)
            updateUndoRedoState()
        }
    }
}
