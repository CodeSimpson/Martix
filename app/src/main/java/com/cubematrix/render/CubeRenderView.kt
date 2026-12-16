package com.cubematrix.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Compose 对 CubeSurfaceView 的封装。
 * 通过 pointerInteropFilter 将触摸 MotionEvent 转发给 GLSurfaceView（Compose 默认不向
 * AndroidView 子 View 派发触摸，需显式转发）。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CubeRenderView(
    cubes: List<CubeInstance>,
    cursor: CubeInstance?,
    bgColor: Color,
    onMoveCursor: (Int, Int, Int) -> Unit,
    onDeleteCube: (Int, Int, Int) -> Unit,
    onPlace: () -> Unit,
    onRecolor: (Int, Int, Int) -> Unit,
    recolorMode: Boolean,
    showGrid: Boolean,
    modifier: Modifier = Modifier,
    onReady: (CubeSurfaceView) -> Unit = {}
) {
    var view by remember { mutableStateOf<CubeSurfaceView?>(null) }
    AndroidView(
        modifier = modifier.pointerInteropFilter { event ->
            view?.onTouchEvent(event) ?: false
        },
        factory = { ctx ->
            CubeSurfaceView(ctx).also {
                view = it
                onReady(it)
            }
        },
        update = { v ->
            v.cubes = cubes
            v.cursor = cursor
            v.bgColor = floatArrayOf(bgColor.red, bgColor.green, bgColor.blue, 1f)
            v.onMoveCursor = onMoveCursor
            v.onDeleteCube = onDeleteCube
            v.onPlace = onPlace
            v.onRecolor = onRecolor
            v.recolorMode = recolorMode
            v.showGrid = showGrid
        }
    )
}
