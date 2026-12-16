package com.cubematrix.render

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import kotlin.math.hypot

/**
 * 承载 3D 渲染的 GLSurfaceView，内置轨道相机手势与自定义点击检测：
 * 单指拖动旋转、双指捏合缩放、双指拖动平移、单击移动游标、双击放置、长按删除。
 * 自定义检测使用更宽松的 slop/超时，避免轻微滑动导致点击丢失。
 */
class CubeSurfaceView(context: Context) : GLSurfaceView(context) {
    private val camera = CubeCamera()
    val renderer: CubeRenderer

    @Volatile var cubes: List<CubeInstance> = emptyList()
    @Volatile var cursor: CubeInstance? = null
    @Volatile var bgColor: FloatArray = floatArrayOf(0.95f, 0.95f, 0.97f, 1f)
    @Volatile var showGrid: Boolean = true

    /** 单击空格 → 移动游标到 [x,y,z]。 */
    var onMoveCursor: ((Int, Int, Int) -> Unit)? = null
    /** 长按已有方块 → 删除 [x,y,z]。 */
    var onDeleteCube: ((Int, Int, Int) -> Unit)? = null
    /** 双击 → 在游标处放置方块。 */
    var onPlace: (() -> Unit)? = null
    /** 改色模式：单击命中方块 → 用当前色覆盖。 */
    var onRecolor: ((Int, Int, Int) -> Unit)? = null
    @Volatile var recolorMode: Boolean = false

    private val scaleDetector: ScaleGestureDetector
    private val handler = Handler(Looper.getMainLooper())
    private var lastX = 0f
    private var lastY = 0f
    private var lastMidX = 0f
    private var lastMidY = 0f
    private var mode = NONE

    // 自定义点击检测状态
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var moved = false
    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f
    private val longPressRunnable = Runnable { if (!moved) handleLongPress(downX, downY) }

    init {
        setEGLContextClientVersion(2)
        renderer = CubeRenderer(camera) {
            CubeRenderer.RenderState(cubes, cursor, bgColor, showGrid)
        }
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                camera.zoom(detector.scaleFactor)
                return true
            }
        })
    }

    fun setProjectionOrtho(ortho: Boolean) = camera.setOrtho(ortho)
    fun applyPreset(p: ViewPreset) = camera.applyPreset(p)
    fun resetView() = camera.reset()

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y; downTime = SystemClock.uptimeMillis(); moved = false
                mode = ROTATE; lastX = e.x; lastY = e.y
                handler.postDelayed(longPressRunnable, LONG_PRESS_TIMEOUT)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.pointerCount == 2) {
                    mode = PAN; moved = true; handler.removeCallbacks(longPressRunnable)
                    lastMidX = midX(e); lastMidY = midY(e)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!moved && hypot(e.x - downX, e.y - downY) > TAP_SLOP) {
                    moved = true; handler.removeCallbacks(longPressRunnable)
                }
                if (mode == ROTATE && e.pointerCount == 1) {
                    camera.rotate((e.x - lastX) * 0.3f, (e.y - lastY) * 0.3f)
                    lastX = e.x; lastY = e.y
                } else if (mode == PAN && e.pointerCount >= 2) {
                    val mx = midX(e); val my = midY(e)
                    camera.pan(mx - lastMidX, my - lastMidY)
                    lastMidX = mx; lastMidY = my
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                mode = ROTATE; lastX = e.x; lastY = e.y
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (!moved && SystemClock.uptimeMillis() - downTime < TAP_TIMEOUT) {
                    val now = SystemClock.uptimeMillis()
                    if (now - lastTapTime < DOUBLE_TAP_TIMEOUT && hypot(e.x - lastTapX, e.y - lastTapY) < TAP_SLOP) {
                        // 双击 → 放置
                        if (!recolorMode) {
                            onPlace?.invoke()
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        lastTapTime = 0
                    } else {
                        // 单击 → 移动游标 / 改色
                        handleTap(e.x, e.y)
                        lastTapTime = now; lastTapX = e.x; lastTapY = e.y
                    }
                }
                mode = NONE
            }
        }
        return true
    }

    private fun handleTap(sx: Float, sy: Float) {
        val v = FloatArray(16); val p = FloatArray(16)
        val wh = renderer.copyMatrices(v, p)
        if (wh[0] <= 0 || wh[1] <= 0) return
        // 用当前相机状态生成最新视图/投影矩阵，消除一帧滞后带来的拾取偏差
        camera.snapshot(v, p, wh[0].toFloat() / wh[1].toFloat())
        val ray = Picking.screenToRay(sx, sy, wh[0], wh[1], v, p)
        if (recolorMode) {
            val cube = Picking.pickCube(ray.origin, ray.dir, cubes)
            if (cube != null) onRecolor?.invoke(cube.x, cube.y, cube.z)
        } else {
            val target = Picking.pickPlacement(ray.origin, ray.dir, cubes)
            if (target != null) onMoveCursor?.invoke(target[0], target[1], target[2])
        }
    }

    private fun handleLongPress(sx: Float, sy: Float) {
        if (recolorMode) return
        val v = FloatArray(16); val p = FloatArray(16)
        val wh = renderer.copyMatrices(v, p)
        if (wh[0] <= 0 || wh[1] <= 0) return
        camera.snapshot(v, p, wh[0].toFloat() / wh[1].toFloat())
        val ray = Picking.screenToRay(sx, sy, wh[0], wh[1], v, p)
        val cube = Picking.pickCube(ray.origin, ray.dir, cubes)
        if (cube != null) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onDeleteCube?.invoke(cube.x, cube.y, cube.z)
        }
    }

    private fun midX(e: MotionEvent) = (e.getX(0) + e.getX(1)) / 2f
    private fun midY(e: MotionEvent) = (e.getY(0) + e.getY(1)) / 2f

    companion object {
        private const val NONE = 0
        private const val ROTATE = 1
        private const val PAN = 2
        private const val TAP_SLOP = 36f             // 比系统 slop 宽松，减少点击丢失
        private const val TAP_TIMEOUT = 400L
        private const val DOUBLE_TAP_TIMEOUT = 350L
        private const val LONG_PRESS_TIMEOUT = 500L
    }
}
