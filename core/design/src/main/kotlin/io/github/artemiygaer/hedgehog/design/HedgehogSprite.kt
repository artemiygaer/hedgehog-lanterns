package io.github.artemiygaer.hedgehog.design

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.max

internal enum class HedgehogView(
    val sprite: Int,
    val leftEye: Offset,
    val rightEye: Offset,
    val mouth: Offset,
    val leftPaw: Offset,
    val rightPaw: Offset,
    val backPaw: Offset,
) {
    Side(R.drawable.hedgehog_side, Offset(0.70f, 0.49f), Offset(0.86f, 0.41f),
        Offset(0.82f, 0.59f), Offset(0.50f, 0.91f), Offset(0.77f, 0.90f), Offset(0.20f, 0.90f)),
    Turning(R.drawable.hedgehog_turning, Offset(0.56f, 0.49f), Offset(0.77f, 0.46f),
        Offset(0.68f, 0.62f), Offset(0.45f, 0.91f), Offset(0.73f, 0.91f), Offset(0.23f, 0.89f)),
    Front(R.drawable.hedgehog_front, Offset(0.40f, 0.47f), Offset(0.60f, 0.47f),
        Offset(0.50f, 0.60f), Offset(0.38f, 0.91f), Offset(0.62f, 0.91f), Offset(0.27f, 0.88f)),
}

internal data class HedgehogMotion(
    val gaze: Offset,
    val blink: Float,
    val wink: Boolean,
    val mouth: Float,
    val wave: Float,
    val stride: Float,
)

/** Мягко смещает участки текстуры, сохраняя свет и фактуру утверждённого рисунка. */
internal class HedgehogSprite(private val view: HedgehogView, private val bitmap: Bitmap) {
    private data class MeshPoint(
        val u: Float, val v: Float,
        val left: Float, val right: Float, val lip: Float,
        val near: Float, val far: Float, val back: Float,
    )

    private val columns = 48
    private val rows = 40
    private val points = Array((columns + 1) * (rows + 1)) { index ->
        val u = (index % (columns + 1)) / columns.toFloat()
        val v = (index / (columns + 1)) / rows.toFloat()
        MeshPoint(
            u, v,
            influence(u, v, view.leftEye, 0.094f, 0.092f),
            influence(u, v, view.rightEye, 0.082f, 0.092f),
            influence(u, v, view.mouth, 0.15f, 0.09f),
            influence(u, v, view.leftPaw, 0.17f, 0.15f),
            influence(u, v, view.rightPaw, 0.15f, 0.15f),
            influence(u, v, view.backPaw, 0.13f, 0.12f),
        )
    }
    private val vertices = FloatArray(points.size * 2)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun DrawScope.draw(center: Offset, frame: Size, motion: HedgehogMotion, opacity: Float) {
        val origin = center - Offset(frame.width / 2f, frame.height / 2f)
        val squint = if (motion.wink) 1f else motion.blink
        val rising = motion.stride.coerceAtLeast(0f)
        val falling = (-motion.stride).coerceAtLeast(0f)
        for ((index, point) in points.withIndex()) {
            with(point) {
                val eyes = max(left, right) * (1f - motion.blink * 0.62f)
                val x = u + eyes * motion.gaze.x * 0.035f + lip * (u - view.mouth.x) * motion.mouth * 0.38f +
                    (near - far + back * 0.75f) * motion.stride * 0.053f + near * motion.wave * 0.071f
                val y = v + eyes * motion.gaze.y * -0.024f -
                    (v - view.leftEye.y) * squint * left * 1.12f -
                    (v - view.rightEye.y) * motion.blink * right * 1.12f +
                    lip * motion.mouth * 0.025f -
                    near * (motion.wave * 0.133f + rising * 0.035f) - far * falling * 0.035f
                vertices[index * 2] = origin.x + x * frame.width
                vertices[index * 2 + 1] = origin.y + y * frame.height
            }
        }
        paint.alpha = (opacity.coerceIn(0f, 1f) * 255f).toInt()
        drawIntoCanvas {
            it.nativeCanvas.drawBitmapMesh(bitmap, columns, rows, vertices, 0, null, 0, paint)
        }
    }

    private fun influence(x: Float, y: Float, pivot: Offset, radiusX: Float, radiusY: Float): Float {
        val dx = (x - pivot.x) / radiusX
        val dy = (y - pivot.y) / radiusY
        val t = (1f - dx * dx - dy * dy).coerceAtLeast(0f)
        return t * t * (3f - 2f * t)
    }
}
