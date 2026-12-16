package com.cubematrix.render

/**
 * 渲染层不可变方块描述。坐标为网格整数坐标 (0..5)，color 为 ARGB。
 */
data class CubeInstance(
    val x: Int,
    val y: Int,
    val z: Int,
    val color: Int
)
