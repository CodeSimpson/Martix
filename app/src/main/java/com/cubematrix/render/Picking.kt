package com.cubematrix.render

import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * 屏幕坐标 → 世界射线 → 网格命中。供"点选定位/长按删除"使用。
 */
object Picking {

    data class Ray(val origin: FloatArray, val dir: FloatArray)
    data class Hit(val t: Float, val normal: FloatArray)

    /** 屏幕点 (px) 经当前 view/proj 反投影为世界射线。 */
    fun screenToRay(sx: Float, sy: Float, width: Int, height: Int, view: FloatArray, proj: FloatArray): Ray {
        if (width <= 0 || height <= 0) return Ray(FloatArray(3), floatArrayOf(0f, 0f, -1f))
        val ndcX = 2f * sx / width - 1f
        val ndcY = 1f - 2f * sy / height
        val vp = FloatArray(16)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        val inv = FloatArray(16)
        if (!Matrix.invertM(inv, 0, vp, 0)) return Ray(FloatArray(3), floatArrayOf(0f, 0f, -1f))
        val near = FloatArray(4)
        val far = FloatArray(4)
        Matrix.multiplyMV(near, 0, inv, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(far, 0, inv, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
        if (abs(near[3]) < 1e-6f || abs(far[3]) < 1e-6f) return Ray(FloatArray(3), floatArrayOf(0f, 0f, -1f))
        val ox = near[0] / near[3]; val oy = near[1] / near[3]; val oz = near[2] / near[3]
        val fx = far[0] / far[3]; val fy = far[1] / far[3]; val fz = far[2] / far[3]
        val dx = fx - ox; val dy = fy - oy; val dz = fz - oz
        val l = sqrt(dx * dx + dy * dy + dz * dz)
        val dir = if (l > 0f) floatArrayOf(dx / l, dy / l, dz / l) else floatArrayOf(0f, 0f, -1f)
        return Ray(floatArrayOf(ox, oy, oz), dir)
    }

    /** 射线-AABB（slab 法）。返回命中参数 t 与进入面外法线。 */
    fun rayAABB(o: FloatArray, d: FloatArray, min: FloatArray, max: FloatArray): Hit? {
        var tmin = Float.NEGATIVE_INFINITY
        var tmax = Float.POSITIVE_INFINITY
        var enterAxis = -1
        var enterSign = 0
        for (a in 0..2) {
            val da = d[a]
            if (abs(da) < 1e-6f) {
                if (o[a] < min[a] || o[a] > max[a]) return null
            } else {
                val t1: Float; val t2: Float; val n1: Int
                if (da > 0f) { t1 = (min[a] - o[a]) / da; t2 = (max[a] - o[a]) / da; n1 = -1 }
                else { t1 = (max[a] - o[a]) / da; t2 = (min[a] - o[a]) / da; n1 = 1 }
                if (t1 > tmin) { tmin = t1; enterAxis = a; enterSign = n1 }
                if (t2 < tmax) tmax = t2
                if (tmin > tmax) return null
            }
        }
        val t = if (tmin >= 0f) tmin else if (tmax >= 0f) tmax else return null
        val normal = FloatArray(3)
        if (enterAxis >= 0) normal[enterAxis] = enterSign.toFloat()
        return Hit(t, normal)
    }

    /** 单击放置：命中最近的"可放置面"，返回目标空格 [x,y,z] 或 null。 */
    fun pickPlacement(o: FloatArray, d: FloatArray, cubes: List<CubeInstance>): IntArray? {
        var bestT = Float.POSITIVE_INFINITY
        var bestCube: CubeInstance? = null
        var bestNormal = FloatArray(3)
        for (c in cubes) {
            val min = floatArrayOf(c.x.toFloat(), c.y.toFloat(), c.z.toFloat())
            val max = floatArrayOf((c.x + 1).toFloat(), (c.y + 1).toFloat(), (c.z + 1).toFloat())
            val hit = rayAABB(o, d, min, max) ?: continue
            if (hit.t >= 0f && hit.t < bestT) { bestT = hit.t; bestCube = c; bestNormal = hit.normal }
        }
        var groundT = Float.POSITIVE_INFINITY
        var groundCell: IntArray? = null
        if (abs(d[1]) > 1e-6f) {
            val t = -o[1] / d[1]
            if (t > 0f) {
                val px = o[0] + t * d[0]; val pz = o[2] + t * d[2]
                val cx = floor(px.toDouble()).toInt()
                val cz = floor(pz.toDouble()).toInt()
                if (cx in 0..5 && cz in 0..5) { groundT = t; groundCell = intArrayOf(cx, 0, cz) }
            }
        }
        if (bestCube != null && bestT <= groundT) {
            val c = bestCube!!
            val nx = c.x + normToInt(bestNormal[0])
            val ny = c.y + normToInt(bestNormal[1])
            val nz = c.z + normToInt(bestNormal[2])
            return if (inRange(nx, ny, nz) && !occupied(nx, ny, nz, cubes)) intArrayOf(nx, ny, nz) else null
        }
        if (groundCell != null) {
            val g = groundCell!!
            return if (!occupied(g[0], 0, g[2], cubes)) g else null
        }
        return null
    }

    /** 长按删除：返回命中的方块或 null。 */
    fun pickCube(o: FloatArray, d: FloatArray, cubes: List<CubeInstance>): CubeInstance? {
        var bestT = Float.POSITIVE_INFINITY
        var best: CubeInstance? = null
        for (c in cubes) {
            val min = floatArrayOf(c.x.toFloat(), c.y.toFloat(), c.z.toFloat())
            val max = floatArrayOf((c.x + 1).toFloat(), (c.y + 1).toFloat(), (c.z + 1).toFloat())
            val hit = rayAABB(o, d, min, max) ?: continue
            if (hit.t >= 0f && hit.t < bestT) { bestT = hit.t; best = c }
        }
        return best
    }

    private fun normToInt(v: Float) = when { v > 0.5f -> 1; v < -0.5f -> -1; else -> 0 }
    private fun inRange(x: Int, y: Int, z: Int) = x in 0..5 && y in 0..5 && z in 0..5
    private fun occupied(x: Int, y: Int, z: Int, cubes: List<CubeInstance>) =
        cubes.any { it.x == x && it.y == y && it.z == z }
}
