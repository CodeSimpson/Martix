package com.cubematrix.ui.threviews

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.cubematrix.data.local.entity.CubeEntity
import java.io.File

/**
 * 将三视图渲染为 PNG 并保存/分享。
 */
object ThreeViewExporter {

    private const val N = 6
    private const val CELL = 80
    private const val VIEW = N * CELL           // 单视图边长 480
    private const val LABEL_H = 64
    private const val GAP = 24
    private const val MARGIN = 24

    /** 渲染标准三视图布局为 Bitmap（俯视在上、主视+侧视在下，含格线与标签）。 */
    fun renderToBitmap(cubes: List<CubeEntity>, outline: Boolean): Bitmap {
        val front = ThreeViewProjection.project(cubes, ViewType.FRONT)
        val top = ThreeViewProjection.project(cubes, ViewType.TOP)
        val side = ThreeViewProjection.project(cubes, ViewType.SIDE)

        val width = MARGIN * 2 + VIEW * 2 + GAP
        val height = MARGIN * 2 + LABEL_H + VIEW + GAP + LABEL_H + VIEW
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bg = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        val gridPaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 2f; style = Paint.Style.STROKE; isAntiAlias = true }
        val cellPaint = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }
        val labelPaint = Paint().apply { color = Color.DKGRAY; textSize = 36f; textAlign = Paint.Align.CENTER; isAntiAlias = true }

        // 俯视图（居中置顶）
        val topX = (width - VIEW) / 2
        val topY = MARGIN + LABEL_H
        drawView(canvas, top, outline, topX, topY, gridPaint, cellPaint)
        canvas.drawText("俯视图 Top", width / 2f, (MARGIN + LABEL_H / 2 + 12).toFloat(), labelPaint)

        // 主视图 + 侧视图（底行）
        val bottomY = topY + VIEW + GAP + LABEL_H
        val frontX = (width - (VIEW * 2 + GAP)) / 2
        drawView(canvas, front, outline, frontX, bottomY, gridPaint, cellPaint)
        canvas.drawText("主视图 Front", (frontX + VIEW / 2).toFloat(), (bottomY - LABEL_H / 2 + 12).toFloat(), labelPaint)
        val sideX = frontX + VIEW + GAP
        drawView(canvas, side, outline, sideX, bottomY, gridPaint, cellPaint)
        canvas.drawText("侧视图 Side", (sideX + VIEW / 2).toFloat(), (bottomY - LABEL_H / 2 + 12).toFloat(), labelPaint)

        return bmp
    }

    private fun drawView(
        canvas: Canvas, colors: IntArray, outline: Boolean,
        ox: Int, oy: Int, gridPaint: Paint, cellPaint: Paint
    ) {
        for (col in 0 until N) {
            for (row in 0 until N) {
                val c = colors[col * N + row]
                if (c != 0) {
                    cellPaint.color = if (outline) Color.BLACK else c
                    val left = ox + col * CELL
                    val top = oy + (N - 1 - row) * CELL
                    canvas.drawRect(left.toFloat(), top.toFloat(), (left + CELL).toFloat(), (top + CELL).toFloat(), cellPaint)
                }
            }
        }
        for (i in 0..N) {
            val p = ox + i * CELL
            canvas.drawLine(p.toFloat(), oy.toFloat(), p.toFloat(), (oy + VIEW).toFloat(), gridPaint)
            val q = oy + i * CELL
            canvas.drawLine(ox.toFloat(), q.toFloat(), (ox + VIEW).toFloat(), q.toFloat(), gridPaint)
        }
    }

    /** 保存到图库（Q+ 用 MediaStore，pre-Q 存应用外部目录并返回 FileProvider uri）。 */
    fun saveToGallery(context: Context, bitmap: Bitmap, name: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CubeMatrix")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
                val file = File(dir, "$name.png")
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun share(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享三视图").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
