package com.cubematrix.ui.threviews

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import android.widget.Toast
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeReviewsScreen(
    projectId: String,
    onBack: () -> Unit,
    viewModel: ThreeReviewsViewModel = viewModel()
) {
    LaunchedEffect(projectId) { viewModel.load(projectId) }
    val cubes by viewModel.cubes.collectAsState()
    var outline by remember { mutableStateOf(false) }
    var enlarged by remember { mutableStateOf<ViewType?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val front = remember(cubes) { ThreeViewProjection.project(cubes, ViewType.FRONT) }
    val top = remember(cubes) { ThreeViewProjection.project(cubes, ViewType.TOP) }
    val side = remember(cubes) { ThreeViewProjection.project(cubes, ViewType.SIDE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("三视图") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    FilterChip(
                        selected = outline,
                        onClick = { outline = !outline },
                        label = { Text("黑白") }
                    )
                    IconButton(onClick = {
                        scope.launch {
                            val bmp = ThreeViewExporter.renderToBitmap(cubes, outline)
                            val name = "cubematrix_${System.currentTimeMillis()}"
                            val uri = ThreeViewExporter.saveToGallery(context, bmp, name)
                            if (uri != null) {
                                Toast.makeText(context, "已导出 $name.png", Toast.LENGTH_SHORT).show()
                                ThreeViewExporter.share(context, uri)
                            } else {
                                Toast.makeText(context, "导出失败", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "导出")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶行：俯视图（与主视同宽，置于主视正上方）+ 右侧留白
            Row(Modifier.weight(0.6f).fillMaxWidth()) {
                LabeledView("俯视图 Top", top, outline, Modifier.weight(2f)) {
                    enlarged = ViewType.TOP
                }
                Spacer(Modifier.weight(1f))
            }
            // 底行：主视图（大，为主）+ 左视图（小）
            Row(Modifier.weight(1.4f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledView("主视图 Front", front, outline, Modifier.weight(2f)) {
                    enlarged = ViewType.FRONT
                }
                LabeledView("侧视图 Side", side, outline, Modifier.weight(1f)) {
                    enlarged = ViewType.SIDE
                }
            }
            Text(
                "方块 ${cubes.size}/216 · 点击视图放大 · 显示最前方可见色",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    enlarged?.let { vt ->
        val colors = when (vt) {
            ViewType.FRONT -> front
            ViewType.TOP -> top
            ViewType.SIDE -> side
        }
        val label = when (vt) {
            ViewType.FRONT -> "主视图 Front"
            ViewType.TOP -> "俯视图 Top"
            ViewType.SIDE -> "侧视图 Side"
        }
        Dialog(
            onDismissRequest = { enlarged = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize().clickable { enlarged = null }) {
                Column(Modifier.fillMaxSize()) {
                    Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                    ViewGridCanvas(colors, outline, Modifier.fillMaxSize().padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LabeledView(
    label: String,
    colors: IntArray,
    outline: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(modifier.fillMaxWidth().clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        // 方块化（aspectRatio 1），紧贴标题，避免标题与视图间距过大
        ViewGridCanvas(colors, outline, Modifier.aspectRatio(1f))
    }
}

@Composable
private fun ViewGridCanvas(colors: IntArray, outline: Boolean, modifier: Modifier) {
    val gridColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    Canvas(modifier = modifier.background(surfaceColor)) {
        val n = ThreeViewProjection.N
        val w = minOf(size.width, size.height)
        val cell = w / n
        val offX = (size.width - cell * n) / 2
        val offY = (size.height - cell * n) / 2
        // 单元格（row 0 = 底部）
        for (col in 0 until n) {
            for (row in 0 until n) {
                val c = colors[col * n + row]
                if (c != 0) {
                    val left = offX + col * cell
                    val topPx = offY + (n - 1 - row) * cell
                    val color = if (outline) Color.Black else Color(c)
                    drawRect(color, topLeft = Offset(left, topPx), size = Size(cell, cell))
                }
            }
        }
        // 格线
        val sw = 1.dp.toPx()
        for (i in 0..n) {
            val x = offX + i * cell
            val y = offY + i * cell
            drawLine(gridColor, Offset(x, offY), Offset(x, offY + cell * n), sw)
            drawLine(gridColor, Offset(offX, y), Offset(offX + cell * n, y), sw)
        }
    }
}
