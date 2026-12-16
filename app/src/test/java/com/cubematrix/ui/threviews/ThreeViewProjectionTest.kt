package com.cubematrix.ui.threviews

import com.cubematrix.data.local.entity.CubeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreeViewProjectionTest {
    private fun cube(x: Int, y: Int, z: Int, color: Int) =
        CubeEntity(projectId = "p", x = x, y = y, z = z, color = color)

    @Test
    fun front_shows_frontmost_maxZ() {
        // 同 (x=0,y=0)，z 不同：主视图取最大 z
        val cubes = listOf(cube(0, 0, 0, 0xFF0000FF.toInt()), cube(0, 0, 5, 0xFF0000AA.toInt()))
        val grid = ThreeViewProjection.project(cubes, ViewType.FRONT)
        assertEquals(0xFF0000AA.toInt(), grid[0 * 6 + 0])
    }

    @Test
    fun top_shows_frontmost_maxY() {
        val cubes = listOf(cube(0, 0, 0, 0xFF0000FF.toInt()), cube(0, 5, 0, 0xFF0000AA.toInt()))
        val grid = ThreeViewProjection.project(cubes, ViewType.TOP)
        // TOP: col=x=0, row=N-1-z=5-0=5（z 翻转，前方在下方）
        assertEquals(0xFF0000AA.toInt(), grid[0 * 6 + 5])
    }

    @Test
    fun side_shows_frontmost_maxX() {
        // 侧视图（从 +X 看）：同 (y=0,z=0)，x 不同 → 取最大 x
        val cubes = listOf(cube(5, 0, 0, 0xFF0000FF.toInt()), cube(0, 0, 0, 0xFF0000AA.toInt()))
        val grid = ThreeViewProjection.project(cubes, ViewType.SIDE)
        assertEquals(0xFF0000FF.toInt(), grid[0 * 6 + 0])
    }

    @Test
    fun empty_cubes_all_zero() {
        val grid = ThreeViewProjection.project(emptyList(), ViewType.FRONT)
        for (c in grid) assertEquals(0, c)
    }

    @Test
    fun single_cube_in_correct_cell() {
        val cubes = listOf(cube(2, 3, 0, 0xFF112233.toInt()))
        val front = ThreeViewProjection.project(cubes, ViewType.FRONT)
        assertEquals(0xFF112233.toInt(), front[2 * 6 + 3])
        assertEquals(0, front[0 * 6 + 0])
    }

    @Test
    fun grid_size_is_36() {
        val grid = ThreeViewProjection.project(emptyList(), ViewType.TOP)
        assertEquals(36, grid.size)
    }

    @Test
    fun performance_216_cubes_under_5ms() {
        val cubes = (0..5).flatMap { x ->
            (0..5).flatMap { y ->
                (0..5).map { z -> cube(x, y, z, 0xFF000000.toInt() or (x * 36 + y * 6 + z)) }
            }
        }
        assertEquals(216, cubes.size)
        val start = System.nanoTime()
        val grid = ThreeViewProjection.project(cubes, ViewType.FRONT)
        val ms = (System.nanoTime() - start) / 1_000_000
        assertEquals(36, grid.size)
        assertTrue("投影 216 方块耗时 ${ms}ms，应 < 5ms", ms < 5)
    }
}
