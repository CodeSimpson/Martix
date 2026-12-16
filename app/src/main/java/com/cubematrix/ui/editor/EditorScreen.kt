package com.cubematrix.ui.editor

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cubematrix.data.local.entity.CubeEntity
import com.cubematrix.render.CubeInstance
import com.cubematrix.render.CubeRenderView
import com.cubematrix.render.CubeSurfaceView
import com.cubematrix.render.ViewPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    projectId: String,
    onBack: () -> Unit,
    onOpenThreeReviews: () -> Unit,
    viewModel: EditorViewModel = viewModel()
) {
    LaunchedEffect(projectId) { viewModel.load(projectId) }
    val cubes by viewModel.cubes.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val cursor by viewModel.cursor.collectAsState()
    val recolorMode by viewModel.recolorMode.collectAsState()
    val recentColors by viewModel.recentColors.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    var surfaceView by remember { mutableStateOf<CubeSurfaceView?>(null) }
    var ortho by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var showStats by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cubematrix_prefs", Context.MODE_PRIVATE) }
    var showGuide by remember { mutableStateOf(!prefs.getBoolean("guide_shown", false)) }

    val cursorOccupied = cubes.any { it.x == cursor.x && it.y == cursor.y && it.z == cursor.z }
    val cursorCube = remember(cursor, selectedColor, cursorOccupied) {
        CubeInstance(cursor.x, cursor.y, cursor.z, if (cursorOccupied) 0xFFE63946.toInt() else selectedColor)
    }
    val bgColor = MaterialTheme.colorScheme.background
    val placeAction: () -> Unit = { if (!cursorOccupied) viewModel.placeAtCursor(projectId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("3D 编辑器") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undo(projectId) }, enabled = canUndo) {
                        Icon(Icons.Filled.Undo, contentDescription = "撤销")
                    }
                    IconButton(onClick = { viewModel.redo(projectId) }, enabled = canRedo) {
                        Icon(Icons.Filled.Redo, contentDescription = "重做")
                    }
                    IconButton(onClick = { showStats = true }) {
                        Icon(Icons.Filled.Analytics, contentDescription = "统计")
                    }
                    IconButton(onClick = onOpenThreeReviews) {
                        Icon(Icons.Filled.GridView, contentDescription = "三视图")
                    }
                }
            )
        },
        bottomBar = {
            EditorControlBar(
                ortho = ortho,
                onOrthoChange = { ortho = it; surfaceView?.setProjectionOrtho(it) },
                onPreset = { surfaceView?.applyPreset(it) },
                selectedColor = selectedColor,
                onColorSelected = viewModel::setSelectedColor,
                onPlace = placeAction,
                onDelete = { viewModel.deleteAtCursor(projectId) },
                onClear = { showClearDialog = true },
                onReset = { surfaceView?.resetView() },
                onCursorChange = { x, y, z -> viewModel.moveCursor(x, y, z) },
                onToggleRecolor = { viewModel.setRecolorMode(!recolorMode) },
                onOpenPicker = { showPicker = true },
                onToggleGrid = { showGrid = !showGrid },
                recolorMode = recolorMode,
                showGrid = showGrid,
                cubeCount = cubes.size,
                cursor = cursor,
                cursorOccupied = cursorOccupied
            )
        }
    ) { padding ->
        CubeRenderView(
            cubes = cubes.map { CubeInstance(it.x, it.y, it.z, it.color) },
            cursor = cursorCube,
            bgColor = bgColor,
            onMoveCursor = { x, y, z -> viewModel.moveCursor(x, y, z) },
            onDeleteCube = { x, y, z -> viewModel.removeCubeAt(projectId, x, y, z) },
            onPlace = placeAction,
            onRecolor = { x, y, z -> viewModel.recolorCube(projectId, x, y, z) },
            recolorMode = recolorMode,
            showGrid = showGrid,
            modifier = Modifier.fillMaxSize().padding(padding),
            onReady = { surfaceView = it }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空所有方块？") },
            text = { Text("将删除本项目的全部方块，此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    viewModel.clearProject(projectId)
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            }
        )
    }

    if (showPicker) {
        ColorPickerDialog(
            initial = selectedColor,
            recent = recentColors,
            onConfirm = { viewModel.setSelectedColor(it); showPicker = false },
            onDismiss = { showPicker = false }
        )
    }

    if (showStats) {
        StatsDialog(cubes = cubes, onDismiss = { showStats = false })
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = {
                prefs.edit().putBoolean("guide_shown", true).apply(); showGuide = false
            },
            title = { Text("使用指引") },
            text = {
                Column {
                    Text(
                        "• 点选空格：移动游标\n" +
                        "• 双击：放置方块\n" +
                        "• 长按方块：删除\n" +
                        "• 单指拖动：旋转视角\n" +
                        "• 双指捏合：缩放\n" +
                        "• 双指拖动：平移\n" +
                        "• 底栏：坐标步进 / 颜色 / 视角预设\n" +
                        "• 顶栏：撤销重做 / 统计 / 三视图"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().putBoolean("guide_shown", true).apply(); showGuide = false
                }) { Text("知道了") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditorControlBar(
    ortho: Boolean,
    onOrthoChange: (Boolean) -> Unit,
    onPreset: (ViewPreset) -> Unit,
    selectedColor: Int,
    onColorSelected: (Int) -> Unit,
    onPlace: () -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onReset: () -> Unit,
    onCursorChange: (Int, Int, Int) -> Unit,
    onToggleRecolor: () -> Unit,
    onOpenPicker: () -> Unit,
    onToggleGrid: () -> Unit,
    recolorMode: Boolean,
    showGrid: Boolean,
    cubeCount: Int,
    cursor: EditorViewModel.Cursor,
    cursorOccupied: Boolean
) {
    Surface(tonalElevation = 3.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 主操作：放置 + 视图下拉 + 更多
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlace,
                    enabled = !cursorOccupied,
                    modifier = Modifier.weight(1f)
                ) { Text("放置") }
                ViewDropdown(
                    ortho = ortho,
                    onOrthoChange = onOrthoChange,
                    showGrid = showGrid,
                    onToggleGrid = onToggleGrid,
                    onPreset = onPreset,
                    onReset = onReset
                )
                MoreOverflow(
                    recolorMode = recolorMode,
                    onToggleRecolor = onToggleRecolor,
                    onDelete = onDelete,
                    onClear = onClear
                )
            }
            // 游标坐标
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AxisStepper("X", cursor.x,
                    onDec = { onCursorChange(cursor.x - 1, cursor.y, cursor.z) },
                    onInc = { onCursorChange(cursor.x + 1, cursor.y, cursor.z) })
                AxisStepper("Y", cursor.y,
                    onDec = { onCursorChange(cursor.x, cursor.y - 1, cursor.z) },
                    onInc = { onCursorChange(cursor.x, cursor.y + 1, cursor.z) })
                AxisStepper("Z", cursor.z,
                    onDec = { onCursorChange(cursor.x, cursor.y, cursor.z - 1) },
                    onInc = { onCursorChange(cursor.x, cursor.y, cursor.z + 1) })
            }
            // 颜色：调色盘（独立一块）+ 自定义（独立一块）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PRESET_COLORS) { c ->
                        ColorDot(color = c, selected = c == selectedColor, onClick = { onColorSelected(c) })
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CustomColorDot(onClick = onOpenPicker)
                }
            }
            // 状态提示
            Text(
                if (recolorMode) "改色模式：点选方块以当前色覆盖（更多中退出）"
                else "方块 $cubeCount/216 · 游标 (${cursor.x},${cursor.y},${cursor.z})${if (cursorOccupied) " · 已占用" else ""} · 点选/双击放置 · 长按删除",
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    recolorMode -> MaterialTheme.colorScheme.primary
                    cursorOccupied -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun ViewDropdown(
    ortho: Boolean,
    onOrthoChange: (Boolean) -> Unit,
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    onPreset: (ViewPreset) -> Unit,
    onReset: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(if (ortho) "正交" else "透视")
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("透视") }, onClick = { onOrthoChange(false); expanded = false })
            DropdownMenuItem(text = { Text("正交") }, onClick = { onOrthoChange(true); expanded = false })
            HorizontalDivider()
            DropdownMenuItem(text = { Text("正视") }, onClick = { onPreset(ViewPreset.FRONT); expanded = false })
            DropdownMenuItem(text = { Text("俯视") }, onClick = { onPreset(ViewPreset.TOP); expanded = false })
            DropdownMenuItem(text = { Text("侧视") }, onClick = { onPreset(ViewPreset.SIDE); expanded = false })
            HorizontalDivider()
            DropdownMenuItem(text = { Text(if (showGrid) "网格：开" else "网格：关") }, onClick = { onToggleGrid(); expanded = false })
            DropdownMenuItem(text = { Text("复位视角") }, onClick = { onReset(); expanded = false })
        }
    }
}

@Composable
private fun MoreOverflow(
    recolorMode: Boolean,
    onToggleRecolor: () -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "更多")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("删除（游标处）") }, onClick = { onDelete(); expanded = false })
            DropdownMenuItem(text = { Text(if (recolorMode) "退出改色模式" else "进入改色模式") }, onClick = { onToggleRecolor(); expanded = false })
            HorizontalDivider()
            DropdownMenuItem(text = { Text("清空所有方块") }, onClick = { onClear(); expanded = false })
        }
    }
}

@Composable
private fun AxisStepper(label: String, value: Int, onDec: () -> Unit, onInc: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        IconButton(onClick = onDec, enabled = value > 0, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Remove, contentDescription = "$label 减")
        }
        Text("$value", modifier = Modifier.width(20.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = onInc, enabled = value < 5, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Add, contentDescription = "$label 加")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    SuggestionChip(onClick = onClick, label = { Text(label) })
}

@Composable
private fun ColorDot(color: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(Color(color), CircleShape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun CustomColorDot(onClick: () -> Unit) {
    val rainbow = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Brush.sweepGradient(rainbow))
            .clickable(onClick = onClick)
    )
}

@Composable
private fun ColorPickerDialog(
    initial: Int,
    recent: List<Int>,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val hsv = remember { FloatArray(3).also { AndroidColor.colorToHSV(initial, it) } }
    var h by remember { mutableStateOf(hsv[0]) }
    var s by remember { mutableStateOf(hsv[1]) }
    var v by remember { mutableStateOf(hsv[2]) }
    val argb = AndroidColor.HSVToColor(floatArrayOf(h, s, v))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义颜色") },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(48.dp).background(Color(argb)))
                Spacer(Modifier.height(12.dp))
                Text("色相 ${h.toInt()}°")
                GradientSlider(h, 0f..360f, Brush.horizontalGradient(
                    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                )) { h = it }
                Spacer(Modifier.height(8.dp))
                Text("饱和度 ${(s * 100).toInt()}%")
                GradientSlider(s, 0f..1f, Brush.horizontalGradient(
                    listOf(Color(AndroidColor.HSVToColor(floatArrayOf(h, 0f, v))),
                        Color(AndroidColor.HSVToColor(floatArrayOf(h, 1f, v))))
                )) { s = it }
                Spacer(Modifier.height(8.dp))
                Text("明度 ${(v * 100).toInt()}%")
                GradientSlider(v, 0f..1f, Brush.horizontalGradient(
                    listOf(Color.Black, Color(AndroidColor.HSVToColor(floatArrayOf(h, s, 1f))))
                )) { v = it }
                if (recent.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("最近", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recent) { c ->
                            ColorDot(color = c, selected = c == argb, onClick = {
                                val a = FloatArray(3)
                                AndroidColor.colorToHSV(c, a)
                                h = a[0]; s = a[1]; v = a[2]
                            })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(argb) }) { Text("确定") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun GradientSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    brush: Brush,
    onValueChange: (Float) -> Unit
) {
    Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(4.dp))) {
        Box(Modifier.fillMaxSize().background(brush))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxSize(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun StatsDialog(cubes: List<CubeEntity>, onDismiss: () -> Unit) {
    val dist = remember(cubes) {
        cubes.groupingBy { it.color }.eachCount().entries.sortedByDescending { it.value }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("统计") },
        text = {
            Column {
                Text("总方块数：${cubes.size} / 216", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                if (dist.isNotEmpty()) {
                    Text("颜色分布", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    dist.forEach { (color, count) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(20.dp).background(Color(color), CircleShape))
                            Text("$count 个", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                } else {
                    Text("暂无方块", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

private val PRESET_COLORS = listOf(
    0xFF1E6FFF.toInt(), 0xFFE63946.toInt(), 0xFF2A9D8F.toInt(),
    0xFFF4A261.toInt(), 0xFFE9C46A.toInt(), 0xFF8338EC.toInt(),
    0xFF3A86FF.toInt(), 0xFF06D6A0.toInt(), 0xFFFF006E.toInt(),
    0xFFFB5607.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt()
)
