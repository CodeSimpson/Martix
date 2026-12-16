package com.cubematrix.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PickingTest {

    @Test
    fun rayAABB_hit_along_z() {
        val o = floatArrayOf(0f, 0f, -5f)
        val d = floatArrayOf(0f, 0f, 1f)
        val min = floatArrayOf(-1f, -1f, -1f)
        val max = floatArrayOf(1f, 1f, 1f)
        val hit = Picking.rayAABB(o, d, min, max)
        assertNotNull(hit)
        assertTrue("t=${hit!!.t} 应 > 0", hit.t > 0f)
        // 进入面法线指向 -Z（外法线）
        assertEquals(-1f, hit.normal[2], 0.001f)
    }

    @Test
    fun rayAABB_miss() {
        val o = floatArrayOf(10f, 10f, -5f)
        val d = floatArrayOf(0f, 0f, 1f)
        val min = floatArrayOf(-1f, -1f, -1f)
        val max = floatArrayOf(1f, 1f, 1f)
        assertNull(Picking.rayAABB(o, d, min, max))
    }

    @Test
    fun pickCube_returns_nearest() {
        val cubes = listOf(
            CubeInstance(0, 0, 5, 0xFF0000FF.toInt()),   // 远
            CubeInstance(0, 0, 2, 0xFF0000AA.toInt())     // 近（z=2）
        )
        val o = floatArrayOf(0.5f, 0.5f, -5f)
        val d = floatArrayOf(0f, 0f, 1f)
        val hit = Picking.pickCube(o, d, cubes)
        assertNotNull(hit)
        assertEquals(2, hit!!.z)
    }

    @Test
    fun pickPlacement_on_ground() {
        // 无方块，射线打地面 y=0
        val o = floatArrayOf(2.5f, 5f, 2.5f)
        val d = floatArrayOf(0f, -1f, 0f)
        val target = Picking.pickPlacement(o, d, emptyList())
        assertNotNull(target)
        assertEquals(2, target!![0])  // floor(2.5)=2
        assertEquals(0, target[1])    // y=0
        assertEquals(2, target[2])
    }

    @Test
    fun pickPlacement_adjacent_to_cube_top() {
        // 方块在 (0,0,0)，射线从上往下打其顶面 → 放置在 (0,1,0)
        val cubes = listOf(CubeInstance(0, 0, 0, 0xFF0000FF.toInt()))
        val o = floatArrayOf(0.5f, 5f, 0.5f)
        val d = floatArrayOf(0f, -1f, 0f)
        val target = Picking.pickPlacement(o, d, cubes)
        assertNotNull(target)
        assertEquals(0, target!![0])
        assertEquals(1, target[1])
        assertEquals(0, target[2])
    }
}
