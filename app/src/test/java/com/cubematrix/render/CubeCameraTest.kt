package com.cubematrix.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeCameraTest {

    @Test
    fun zoom_clamps_to_10_40() {
        val c = CubeCamera()
        c.zoom(0.001f)              // distance/0.001 → 远超上限
        assertEquals(40f, c.distance)
        c.zoom(1000f)              // distance/1000 → 低于下限
        assertEquals(10f, c.distance)
    }

    @Test
    fun rotate_clamps_elevation_to_89() {
        val c = CubeCamera()
        c.rotate(0f, 1000f)
        assertEquals(89f, c.elevation)
        c.rotate(0f, -2000f)
        assertEquals(-89f, c.elevation)
    }

    @Test
    fun pan_clamps_center_to_minus2_8() {
        val c = CubeCamera()
        c.pan(100000f, 0f)
        assertTrue("centerX=${c.centerX} 应 ≤ 8", c.centerX <= 8f)
        assertTrue("centerX=${c.centerX} 应 ≥ -2", c.centerX >= -2f)
        c.pan(-100000f, 100000f)
        assertTrue(c.centerX in -2f..8f)
        assertTrue(c.centerY in -2f..8f)
        assertTrue(c.centerZ in -2f..8f)
    }

    @Test
    fun reset_restores_defaults() {
        val c = CubeCamera()
        c.rotate(100f, 100f)
        c.zoom(0.001f)
        c.pan(100f, 100f)
        c.reset()
        assertEquals(45f, c.azimuth)
        assertEquals(30f, c.elevation)
        assertEquals(20f, c.distance)
        assertEquals(3f, c.centerX)
        assertEquals(3f, c.centerY)
        assertEquals(3f, c.centerZ)
    }

    @Test
    fun side_preset_is_left_view_azimuth_270() {
        val c = CubeCamera()
        c.applyPreset(ViewPreset.SIDE)
        // 方位角 270° → 视线方向 (-1,0,0) → 相机在 -X（左视图）
        assertEquals(270f, c.azimuth)
        assertEquals(0f, c.elevation)
    }
}
