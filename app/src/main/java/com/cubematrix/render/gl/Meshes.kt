package com.cubematrix.render.gl

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

private fun floatBuffer(values: FloatArray): FloatBuffer {
    val bb = ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder())
    val fb = bb.asFloatBuffer()
    fb.put(values)
    fb.position(0)
    return fb
}

/**
 * 带(位置+法线)的网格，使用 Lit 着色器 + uniform 颜色。用于方块与地面。
 */
class LitMesh(program: ShaderProgram, vertices: FloatArray, indices: ShortArray) {
    private val aPos = program.attrib("aPos")
    private val aNormal = program.attrib("aNormal")
    private val uMVP = program.uniform("uMVP")
    private val uMV = program.uniform("uMV")
    private val uColor = program.uniform("uColor")
    private val vbo: Int
    private val ibo: Int
    private val indexCount = indices.size

    init {
        val b = IntArray(2)
        GLES20.glGenBuffers(2, b, 0)
        vbo = b[0]; ibo = b[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, floatBuffer(vertices), GLES20.GL_STATIC_DRAW)

        val ibb = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder())
        val sb = ibb.asShortBuffer(); sb.put(indices); sb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, sb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(mvp: FloatArray, mv: FloatArray, color: FloatArray) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, 12)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uMV, 1, false, mv, 0)
        GLES20.glUniform4fv(uColor, 1, color, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

/**
 * 带(位置+颜色)的线条网格，使用 Flat 着色器。每顶点 7 float：pos(3)+color(4)，GL_LINES。
 */
class LineMesh(program: ShaderProgram, vertices: FloatArray) {
    private val aPos = program.attrib("aPos")
    private val aColor = program.attrib("aColor")
    private val uMVP = program.uniform("uMVP")
    private val vbo: Int
    private val count = vertices.size / 7

    init {
        val b = IntArray(1)
        GLES20.glGenBuffers(1, b, 0)
        vbo = b[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, floatBuffer(vertices), GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(view: FloatArray, proj: FloatArray) {
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, proj, 0, view, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 28, 0)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, 28, 12)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aColor)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
}

/** 构建场景线条：地面网格 + 边界框 + 坐标轴。 */
fun buildSceneLines(): FloatArray {
    val v = ArrayList<Float>(512)
    fun line(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: FloatArray) {
        v.add(x0); v.add(y0); v.add(z0); v.add(color[0]); v.add(color[1]); v.add(color[2]); v.add(color[3])
        v.add(x1); v.add(y1); v.add(z1); v.add(color[0]); v.add(color[1]); v.add(color[2]); v.add(color[3])
    }
    val G = 6f
    val grid = floatArrayOf(0.42f, 0.42f, 0.45f, 0.85f)
    val bounds = floatArrayOf(0.3f, 0.3f, 0.32f, 0.7f)
    val axisX = floatArrayOf(1f, 0.3f, 0.3f, 1f)
    val axisY = floatArrayOf(0.3f, 0.9f, 0.3f, 1f)
    val axisZ = floatArrayOf(0.3f, 0.5f, 1f, 1f)
    // 地面网格 (y=0)
    for (i in 0..6) {
        line(i.toFloat(), 0f, 0f, i.toFloat(), 0f, G, grid)
        line(0f, 0f, i.toFloat(), G, 0f, i.toFloat(), grid)
    }
    // 后墙网格（x=0 与 z=0 平面，构成 3D 参考笼，准确反映三维位置）
    val wall = floatArrayOf(0.25f, 0.25f, 0.28f, 0.4f)
    for (i in 0..6) {
        line(0f, 0f, i.toFloat(), 0f, G, i.toFloat(), wall)   // x=0 墙，z=i 线
        line(0f, i.toFloat(), 0f, 0f, i.toFloat(), G, wall)   // x=0 墙，y=i 线
        line(i.toFloat(), 0f, 0f, i.toFloat(), G, 0f, wall)   // z=0 墙，x=i 线
        line(0f, i.toFloat(), 0f, G, i.toFloat(), 0f, wall)   // z=0 墙，y=i 线
    }
    // 边界框 12 条棱
    line(0f, 0f, 0f, G, 0f, 0f, bounds); line(G, 0f, 0f, G, 0f, G, bounds)
    line(G, 0f, G, 0f, 0f, G, bounds); line(0f, 0f, G, 0f, 0f, 0f, bounds)
    line(0f, G, 0f, G, G, 0f, bounds); line(G, G, 0f, G, G, G, bounds)
    line(G, G, G, 0f, G, G, bounds); line(0f, G, G, 0f, G, 0f, bounds)
    line(0f, 0f, 0f, 0f, G, 0f, bounds); line(G, 0f, 0f, G, G, 0f, bounds)
    line(G, 0f, G, G, G, G, bounds); line(0f, 0f, G, 0f, G, G, bounds)
    // 坐标轴
    line(0f, 0f, 0f, G, 0f, 0f, axisX)   // X 红
    line(0f, 0f, 0f, 0f, G, 0f, axisY)   // Y 绿
    line(0f, 0f, 0f, 0f, 0f, G, axisZ)   // Z 蓝
    return v.toFloatArray()
}

// ---- 几何体常量 ----

val CUBE_VERTS: FloatArray by lazy {
    floatArrayOf(
        // +X 法线 (1,0,0)
        1f, 0f, 0f, 1f, 0f, 0f,  1f, 1f, 0f, 1f, 0f, 0f,  1f, 1f, 1f, 1f, 0f, 0f,  1f, 0f, 1f, 1f, 0f, 0f,
        // -X 法线 (-1,0,0)
        0f, 0f, 1f, -1f, 0f, 0f, 0f, 1f, 1f, -1f, 0f, 0f, 0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 0f, -1f, 0f, 0f,
        // +Y 法线 (0,1,0)
        0f, 1f, 0f, 0f, 1f, 0f,  0f, 1f, 1f, 0f, 1f, 0f,  1f, 1f, 1f, 0f, 1f, 0f,  1f, 1f, 0f, 0f, 1f, 0f,
        // -Y 法线 (0,-1,0)
        0f, 0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f, 0f, 0f, -1f, 0f, 1f, 0f, 1f, 0f, -1f, 0f,
        // +Z 法线 (0,0,1)
        0f, 0f, 1f, 0f, 0f, 1f,  0f, 1f, 1f, 0f, 0f, 1f,  1f, 1f, 1f, 0f, 0f, 1f,  1f, 0f, 1f, 0f, 0f, 1f,
        // -Z 法线 (0,0,-1)
        1f, 0f, 0f, 0f, 0f, -1f, 1f, 1f, 0f, 0f, 0f, -1f, 0f, 1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 0f, 0f, -1f
    )
}

val CUBE_INDICES: ShortArray by lazy {
    shortArrayOf(
        0, 1, 2, 0, 2, 3,        // +X
        4, 5, 6, 4, 6, 7,        // -X
        8, 9, 10, 8, 10, 11,     // +Y
        12, 13, 14, 12, 14, 15,  // -Y
        16, 17, 18, 16, 18, 19,  // +Z
        20, 21, 22, 20, 22, 23   // -Z
    )
}

val GROUND_VERTS: FloatArray by lazy {
    floatArrayOf(
        0f, 0f, 0f, 0f, 1f, 0f,
        6f, 0f, 0f, 0f, 1f, 0f,
        6f, 0f, 6f, 0f, 1f, 0f,
        0f, 0f, 6f, 0f, 1f, 0f
    )
}

val GROUND_INDICES: ShortArray by lazy { shortArrayOf(0, 1, 2, 0, 2, 3) }

/**
 * 仅位置 + uniform 颜色的线条网格（GL_LINES）。用于方块描边。
 */
class LineMeshU(program: ShaderProgram, positions: FloatArray) {
    private val aPos = program.attrib("aPos")
    private val uMVP = program.uniform("uMVP")
    private val uColor = program.uniform("uColor")
    private val vbo: Int
    private val count = positions.size / 3

    init {
        val b = IntArray(1)
        GLES20.glGenBuffers(1, b, 0)
        vbo = b[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, positions.size * 4, floatBuffer(positions), GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(mvp: FloatArray, color: FloatArray) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniform4fv(uColor, 1, color, 0)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
}

/** 单位立方体 [0,1]³ 的 12 条边（24 个顶点，仅位置）。 */
val CUBE_EDGE_VERTS: FloatArray by lazy {
    floatArrayOf(
        // 底面 4 条
        0f, 0f, 0f, 1f, 0f, 0f,   1f, 0f, 0f, 1f, 0f, 1f,   1f, 0f, 1f, 0f, 0f, 1f,   0f, 0f, 1f, 0f, 0f, 0f,
        // 顶面 4 条
        0f, 1f, 0f, 1f, 1f, 0f,   1f, 1f, 0f, 1f, 1f, 1f,   1f, 1f, 1f, 0f, 1f, 1f,   0f, 1f, 1f, 0f, 1f, 0f,
        // 竖直 4 条
        0f, 0f, 0f, 0f, 1f, 0f,   1f, 0f, 0f, 1f, 1f, 0f,   1f, 0f, 1f, 1f, 1f, 1f,   0f, 0f, 1f, 0f, 1f, 1f
    )
}

/**
 * 实心三角形网格（仅位置 + uniform 颜色）。用于方块描边（粗边线，不受 GPU 线宽限制）。
 */
class TriMeshU(program: ShaderProgram, positions: FloatArray, indices: ShortArray) {
    private val aPos = program.attrib("aPos")
    private val uMVP = program.uniform("uMVP")
    private val uColor = program.uniform("uColor")
    private val vbo: Int
    private val ibo: Int
    private val indexCount = indices.size

    init {
        val b = IntArray(2)
        GLES20.glGenBuffers(2, b, 0)
        vbo = b[0]; ibo = b[1]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, positions.size * 4, floatBuffer(positions), GLES20.GL_STATIC_DRAW)
        val ibb = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder())
        val sb = ibb.asShortBuffer(); sb.put(indices); sb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, sb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(mvp: FloatArray, color: FloatArray) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniform4fv(uColor, 1, color, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

private fun addBox(
    v: ArrayList<Float>, idx: ArrayList<Short>,
    x0: Float, y0: Float, z0: Float, sx: Float, sy: Float, sz: Float
) {
    val base = v.size / 3
    val c = floatArrayOf(
        x0, y0, z0, x0 + sx, y0, z0, x0 + sx, y0 + sy, z0, x0, y0 + sy, z0,
        x0, y0, z0 + sz, x0 + sx, y0, z0 + sz, x0 + sx, y0 + sy, z0 + sz, x0, y0 + sy, z0 + sz
    )
    for (i in c.indices) v.add(c[i])
    val tris = intArrayOf(
        0, 1, 2, 0, 2, 3,        // -Z
        4, 6, 5, 4, 7, 6,        // +Z
        0, 4, 5, 0, 5, 1,        // -Y
        3, 2, 6, 3, 6, 7,        // +Y
        0, 3, 7, 0, 7, 4,        // -X
        1, 5, 6, 1, 6, 2         // +X
    )
    for (i in tris) idx.add((base + i).toShort())
}

/** 单位立方体 12 条边的实心细杆几何（thickness 为杆粗，世界单位）。 */
fun buildCubeEdgeSolid(thickness: Float): Pair<FloatArray, ShortArray> {
    val v = ArrayList<Float>(768)
    val idx = ArrayList<Short>(1536)
    val h = thickness / 2
    val edges = arrayOf(0f to 0f, 0f to 1f, 1f to 0f, 1f to 1f)
    for (yz in edges) addBox(v, idx, 0f, yz.first - h, yz.second - h, 1f, thickness, thickness)
    for (xz in edges) addBox(v, idx, xz.first - h, 0f, xz.second - h, thickness, 1f, thickness)
    for (xy in edges) addBox(v, idx, xy.first - h, xy.second - h, 0f, thickness, thickness, 1f)
    return v.toFloatArray() to idx.toShortArray()
}

val CUBE_EDGE_SOLID: Pair<FloatArray, ShortArray> by lazy { buildCubeEdgeSolid(0.03f) }

/** 单位地板方块（XZ 平面 [0,1]²），用于游标所在格高亮。 */
val UNIT_FLOOR_QUAD_VERTS: FloatArray = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 1f, 0f, 0f, 1f)
val UNIT_FLOOR_QUAD_INDICES: ShortArray = shortArrayOf(0, 1, 2, 0, 2, 3)
