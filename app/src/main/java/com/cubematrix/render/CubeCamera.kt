package com.cubematrix.render

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

enum class ViewPreset { ISO, FRONT, TOP, SIDE }

/**
 * 轨道相机：方位角/俯仰/距离/目标点，透视↔正交。
 * 字段由 UI(触摸) 线程写、GL 线程读，统一用 synchronized 快照。
 */
class CubeCamera {
    var azimuth: Float = 45f          // 度
    var elevation: Float = 30f        // 度，钳制 ±89
    var distance: Float = 20f         // 世界单位
    var centerX: Float = 3f
    var centerY: Float = 3f
    var centerZ: Float = 3f
    private var ortho: Boolean = false

    private val viewM = FloatArray(16)
    private val projM = FloatArray(16)

    fun rotate(dAz: Float, dEl: Float) {
        synchronized(this) {
            azimuth = ((azimuth - dAz) % 360f + 360f) % 360f
            elevation = (elevation + dEl).coerceIn(-89f, 89f)
        }
    }

    fun zoom(factor: Float) {
        synchronized(this) {
            // 限制缩放在 0.5×–2×（默认 distance=20 → [10,40]）
            if (factor > 0f) distance = (distance / factor).coerceIn(10f, 40f)
        }
    }

    fun pan(dx: Float, dy: Float) {
        synchronized(this) {
            val dir = eyeDir()
            val upWorld = floatArrayOf(0f, 1f, 0f)
            val right = cross(dir, upWorld)
            normalize(right)
            val vup = cross(right, dir)
            normalize(vup)
            val s = distance * 0.0025f
            // 钳制目标点，避免平移出主界面范围而丢失视图
            centerX = (centerX - (right[0] * dx + vup[0] * dy) * s).coerceIn(-2f, 8f)
            centerY = (centerY - (right[1] * dx + vup[1] * dy) * s).coerceIn(-2f, 8f)
            centerZ = (centerZ - (right[2] * dx + vup[2] * dy) * s).coerceIn(-2f, 8f)
        }
    }

    fun setOrtho(value: Boolean) { synchronized(this) { ortho = value } }
    fun isOrtho(): Boolean = synchronized(this) { ortho }

    fun applyPreset(p: ViewPreset) {
        synchronized(this) {
            when (p) {
                ViewPreset.ISO -> { azimuth = 45f; elevation = 30f }
                ViewPreset.FRONT -> { azimuth = 0f; elevation = 0f }
                ViewPreset.TOP -> { azimuth = 0f; elevation = 89f }
                ViewPreset.SIDE -> { azimuth = 270f; elevation = 0f }
            }
        }
    }

    /** 双击：重置旋转/缩放/平移到初始视角（不动投影模式与游标）。 */
    fun reset() {
        synchronized(this) {
            azimuth = 45f
            elevation = 30f
            distance = 20f
            centerX = 3f
            centerY = 3f
            centerZ = 3f
        }
    }

    /** 将当前视图/投影矩阵写入给定数组。 */
    fun snapshot(outView: FloatArray, outProj: FloatArray, aspect: Float) {
        synchronized(this) {
            val dir = eyeDir()
            val eyeX = centerX + distance * dir[0]
            val eyeY = centerY + distance * dir[1]
            val eyeZ = centerZ + distance * dir[2]
            Matrix.setLookAtM(viewM, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, 0f, 1f, 0f)
            if (ortho) {
                val halfH = distance * 0.5f
                val halfW = halfH * aspect
                Matrix.orthoM(projM, 0, -halfW, halfW, -halfH, halfH, 0.1f, 200f)
            } else {
                val fov = 45.0
                val near = 0.1
                val far = 200.0
                val top = (near * Math.tan(Math.toRadians(fov / 2.0))).toFloat()
                val bottom = -top
                val right = top * aspect
                val left = -right
                Matrix.frustumM(projM, 0, left, right, bottom, top, near.toFloat(), far.toFloat())
            }
            System.arraycopy(viewM, 0, outView, 0, 16)
            System.arraycopy(projM, 0, outProj, 0, 16)
        }
    }

    private fun eyeDir(): FloatArray {
        val az = Math.toRadians(azimuth.toDouble())
        val el = Math.toRadians(elevation.toDouble())
        return floatArrayOf(
            (cos(el) * sin(az)).toFloat(),
            sin(el).toFloat(),
            (cos(el) * cos(az)).toFloat()
        )
    }

    private fun cross(a: FloatArray, b: FloatArray): FloatArray = floatArrayOf(
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0]
    )

    private fun normalize(v: FloatArray) {
        val l = Math.sqrt((v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).toDouble()).toFloat()
        if (l > 0f) { v[0] /= l; v[1] /= l; v[2] /= l }
    }
}
