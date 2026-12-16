package com.cubematrix.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.cubematrix.render.gl.CUBE_EDGE_SOLID
import com.cubematrix.render.gl.CUBE_INDICES
import com.cubematrix.render.gl.CUBE_VERTS
import com.cubematrix.render.gl.GROUND_INDICES
import com.cubematrix.render.gl.GROUND_VERTS
import com.cubematrix.render.gl.LitMesh
import com.cubematrix.render.gl.LineMesh
import com.cubematrix.render.gl.ShaderProgram
import com.cubematrix.render.gl.ShaderSources
import com.cubematrix.render.gl.TriMeshU
import com.cubematrix.render.gl.UNIT_FLOOR_QUAD_INDICES
import com.cubematrix.render.gl.UNIT_FLOOR_QUAD_VERTS
import com.cubematrix.render.gl.buildSceneLines
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class CubeRenderer(
    private val camera: CubeCamera,
    private val stateProvider: () -> RenderState
) : GLSurfaceView.Renderer {

    data class RenderState(
        val cubes: List<CubeInstance>,
        val cursor: CubeInstance?,
        val bgColor: FloatArray,
        val showGrid: Boolean
    )

    private lateinit var lit: ShaderProgram
    private lateinit var flat: ShaderProgram
    private lateinit var flatU: ShaderProgram
    private lateinit var cubeMesh: LitMesh
    private lateinit var groundMesh: LitMesh
    private lateinit var lineMesh: LineMesh
    private lateinit var cubeEdges: TriMeshU
    private lateinit var cursorFloorQuad: TriMeshU

    private val view = FloatArray(16)
    private val proj = FloatArray(16)
    private val model = FloatArray(16)
    private val mv = FloatArray(16)
    private val mvp = FloatArray(16)

    private var w = 1
    private var h = 1

    private val matrixLock = Any()
    private val lastView = FloatArray(16)
    private val lastProj = FloatArray(16)
    private var lastW = 1
    private var lastH = 1

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        lit = ShaderProgram(ShaderSources.LIT_VS, ShaderSources.LIT_FS)
        flat = ShaderProgram(ShaderSources.FLAT_VS, ShaderSources.FLAT_FS)
        flatU = ShaderProgram(ShaderSources.FLAT_U_VS, ShaderSources.FLAT_U_FS)
        cubeMesh = LitMesh(lit, CUBE_VERTS, CUBE_INDICES)
        groundMesh = LitMesh(lit, GROUND_VERTS, GROUND_INDICES)
        lineMesh = LineMesh(flat, buildSceneLines())
        cubeEdges = TriMeshU(flatU, CUBE_EDGE_SOLID.first, CUBE_EDGE_SOLID.second)
        cursorFloorQuad = TriMeshU(flatU, UNIT_FLOOR_QUAD_VERTS, UNIT_FLOOR_QUAD_INDICES)
        // 视空间方向光，设一次即持久（uniform 驻留于 program 对象）
        lit.use()
        GLES20.glUniform3f(lit.uniform("uLightDir"), 0.3f, 0.8f, 0.5f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = width.coerceAtLeast(1)
        h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = stateProvider()
        GLES20.glClearColor(state.bgColor[0], state.bgColor[1], state.bgColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = w.toFloat() / h.toFloat()
        camera.snapshot(view, proj, aspect)
        synchronized(matrixLock) {
            System.arraycopy(view, 0, lastView, 0, 16)
            System.arraycopy(proj, 0, lastProj, 0, 16)
            lastW = w; lastH = h
        }

        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // 1. 地面（不透明）
        Matrix.setIdentityM(model, 0)
        Matrix.multiplyMM(mv, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, proj, 0, mv, 0)
        groundMesh.draw(mvp, mv, GROUND_COLOR)

        // 2. 网格 / 坐标轴 / 边界框（固定参考，先于方块绘制，不随方块移动）
        if (state.showGrid) lineMesh.draw(view, proj)

        // 3. 已放置方块（不透明）
        for (c in state.cubes) drawCube(c, translucent = false)

        // 4. 游标：地板格高亮（x,z）+ 半透明游标方块
        state.cursor?.let { cur ->
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, cur.x.toFloat(), 0.02f, cur.z.toFloat())
            Matrix.multiplyMM(mv, 0, view, 0, model, 0)
            Matrix.multiplyMM(mvp, 0, proj, 0, mv, 0)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            cursorFloorQuad.draw(mvp, floatArrayOf(0.9f, 0.77f, 0.27f, 0.45f))
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
            drawCube(cur, translucent = true)
        }
    }

    private fun drawCube(c: CubeInstance, translucent: Boolean) {
        if (translucent) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
        }
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, c.x.toFloat(), c.y.toFloat(), c.z.toFloat())
        Matrix.multiplyMM(mv, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, proj, 0, mv, 0)
        val alpha = if (translucent) 0.55f else 1f
        cubeMesh.draw(mvp, mv, colorToRgba(c.color, alpha))
        // 描边：实心细杆（粗边），polygon offset 避免与面 z-fight
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-1f, -2f)
        cubeEdges.draw(mvp, edgeColor(c.color, alpha))
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        if (translucent) {
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    /** 供触摸拾取读取最新视图/投影矩阵与视口。 */
    fun copyMatrices(outView: FloatArray, outProj: FloatArray): IntArray = synchronized(matrixLock) {
        System.arraycopy(lastView, 0, outView, 0, 16)
        System.arraycopy(lastProj, 0, outProj, 0, 16)
        intArrayOf(lastW, lastH)
    }

    companion object {
        private val GROUND_COLOR = floatArrayOf(0.5f, 0.5f, 0.52f, 1f)

        fun colorToRgba(argb: Int, alpha: Float): FloatArray {
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            return floatArrayOf(r, g, b, alpha)
        }

        /** 描边色 = 方块色减半，并对深色兜底 0.2，保证黑方块也有可见边线。 */
        private fun edgeColor(argb: Int, alpha: Float): FloatArray {
            val r = (((argb shr 16) and 0xFF) / 255f) * 0.5f
            val g = (((argb shr 8) and 0xFF) / 255f) * 0.5f
            val b = ((argb and 0xFF) / 255f) * 0.5f
            return floatArrayOf(maxOf(r, 0.2f), maxOf(g, 0.2f), maxOf(b, 0.2f), alpha)
        }
    }
}
