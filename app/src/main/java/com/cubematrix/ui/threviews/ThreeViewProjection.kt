package com.cubematrix.ui.threviews

import com.cubematrix.data.local.entity.CubeEntity

enum class ViewType { FRONT, TOP, SIDE }

/**
 * 正交投影：将方块投影到 6×6 网格，每格取该方向上"最前方"（depth 最大）可见方块的颜色。
 * 约定：网格索引 = col*N + row（row 0 = 底部）。
 *
 * - FRONT 主视图：投影到 XY 平面，depth = z（+Z 为观察方向）
 * - TOP    俯视图：投影到 XZ 平面，depth = y（+Y 为观察方向）；row = N-1-z（z 翻转，使前方 +Z 在下方，与编辑器俯视一致）
 * - SIDE   侧视图：投影到 YZ 平面，depth = x（+X 为观察方向）
 */
object ThreeViewProjection {
    const val N = 6

    fun project(cubes: List<CubeEntity>, view: ViewType): IntArray {
        val color = IntArray(N * N)          // 0 = 空格
        val depth = IntArray(N * N) { -1 }   // 当前该格最大 depth
        for (c in cubes) {
            val (col, row, d) = when (view) {
                ViewType.FRONT -> Triple(c.x, c.y, c.z)
                ViewType.TOP -> Triple(c.x, N - 1 - c.z, c.y)
                ViewType.SIDE -> Triple(c.z, c.y, c.x)
            }
            if (col !in 0 until N || row !in 0 until N) continue
            val idx = col * N + row
            if (d > depth[idx]) {
                depth[idx] = d
                color[idx] = c.color
            }
        }
        return color
    }
}
