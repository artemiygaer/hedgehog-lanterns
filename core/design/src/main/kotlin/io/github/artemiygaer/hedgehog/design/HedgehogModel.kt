package io.github.artemiygaer.hedgehog.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Point3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Point3) = Point3(x + other.x, y + other.y, z + other.z)
    operator fun times(scale: Float) = Point3(x * scale, y * scale, z * scale)
}

internal data class HedgehogPose(
    val turn: Float,
    val travel: Float,
    val hop: Float,
    val stride: Float,
    val wave: Float,
    val reaching: Float,
    val eyeX: Float,
    val eyeY: Float,
    val blink: Float,
    val wink: Boolean,
    val mouth: Float,
    val delighted: Boolean,
)

/** Ортографическая камера. Эллипсы вычисляются из проекции трёх осей каждой 3D детали. */
internal class HedgehogCamera(private val origin: Offset, private val unit: Float, yaw: Float) {
    private val sine = sin(yaw)
    private val cosine = cos(yaw)
    private val tilt = 0.13f

    fun vector(p: Point3): Offset {
        val depth = p.z * cosine + p.x * sine
        return Offset((p.x * cosine - p.z * sine) * unit, -(p.y - depth * tilt) * unit)
    }

    fun project(p: Point3) = origin + vector(p)

    fun depth(p: Point3) = p.z * cosine + p.x * sine + p.y * tilt

    fun DrawScope.solid(p: Point3, radius: Point3, light: Color, shade: Color) {
        val center = project(p)
        val x = vector(Point3(radius.x, 0f, 0f))
        val y = vector(Point3(0f, radius.y, 0f))
        val z = vector(Point3(0f, 0f, radius.z))
        val xx = x.x * x.x + y.x * y.x + z.x * z.x
        val yy = x.y * x.y + y.y * y.y + z.y * z.y
        val xy = x.x * x.y + y.x * y.y + z.x * z.y
        val spread = sqrt((xx - yy) * (xx - yy) + 4f * xy * xy)
        val major = sqrt((xx + yy + spread) / 2f)
        val minor = sqrt(((xx + yy - spread) / 2f).coerceAtLeast(0.25f))
        val angle = atan2(2f * xy, xx - yy) / 2f
        val litX = -0.33f * cos(angle) - 0.42f * sin(angle)
        val litY = 0.33f * sin(angle) - 0.42f * cos(angle)
        rotate(angle * 180f / PI.toFloat(), center) {
            drawOval(
                Brush.radialGradient(
                    0f to light, 0.46f to lerp(light, shade, 0.36f), 1f to shade,
                    center = center + Offset(major * litX, major * litY),
                    radius = major * 1.5f,
                ),
                center - Offset(major, minor),
                Size(major * 2f, minor * 2f),
            )
        }
    }
}

private val Cream = Color(0xFFFFE6B1)
private val Caramel = Color(0xFFB97448)
private val Fur = Color(0xFFDE9B60)
private val Chocolate = Color(0xFF472639)
private val QuillLight = Color(0xFFB56F4C)
private val QuillShade = Color(0xFF49293B)

private data class Quill(val root: Point3, val tip: Point3, val width: Float, val hue: Float)

private val quills = List(48) { index ->
    val row = index / 12
    val y = -0.53f + row * 0.43f
    val rim = sqrt(1f - y * y)
    val angle = (index % 12 + (row % 2) * 0.46f) * (2f * PI.toFloat() / 12f)
    val normal = Point3(cos(angle) * rim, y, sin(angle) * rim)
    val root = Point3(normal.x * 0.86f - 0.16f, normal.y * 0.80f + 0.02f, normal.z * 0.54f - 0.12f)
    Quill(
        root,
        root + (normal + Point3(-0.25f, 0.64f, -0.08f)) * (0.25f + (index % 7) * 0.012f),
        0.14f + (index % 3) * 0.015f,
        (index * 7 % 13) / 13f,
    )
}

internal fun DrawScope.drawHedgehogModel(
    camera: HedgehogCamera,
    pose: HedgehogPose,
    carried: Int,
    withLantern: Boolean,
) = with(camera) {
    fun ball(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, light: Color, shade: Color) =
        solid(Point3(x, y, z), Point3(w, h, d), light, shade)

    fun spike(quill: Quill) {
        val root = project(quill.root)
        val tip = project(quill.tip)
        val width = vector(Point3(quill.width, 0f, 0f)).getDistance()
        val direction = tip - root
        val perpendicular = Offset(-direction.y, direction.x) * (width / direction.getDistance().coerceAtLeast(2f))
        val light = lerp(QuillLight, Color(0xFFF3B37B), quill.hue * 0.55f)
        drawPath(Path().apply {
            moveTo((root - perpendicular).x, (root - perpendicular).y)
            val bend = root + direction * 0.57f - perpendicular * 0.43f
            quadraticTo(bend.x, bend.y, tip.x, tip.y)
            val edge = root + direction * 0.58f + perpendicular * 0.65f
            quadraticTo(edge.x, edge.y, root.x + perpendicular.x, root.y + perpendicular.y)
            close()
        }, Brush.linearGradient(listOf(QuillShade, QuillLight, light), root, tip + Offset(0.1f, 0.1f)))
    }

    val ordered = quills.sortedBy { depth(it.root) }
    for (quill in ordered) if (depth(quill.root) < -0.12f) spike(quill)
    ball(-0.15f, 0.01f, -0.12f, 0.89f, 0.81f, 0.54f, QuillLight, QuillShade)
    for (quill in ordered) if (depth(quill.root) >= -0.12f) spike(quill)
    drawCarriedFinds(this, carried)

    for (side in listOf(-1f, 1f)) {
        val stride = pose.stride * side
        val x = 0.31f + 0.43f * side + stride * 0.20f
        val y = -0.81f + stride.coerceAtLeast(0f) * 0.18f
        ball(x, y, 0.40f, 0.22f, 0.12f, 0.23f, Fur, Chocolate)
        for (toe in -1..1) {
            ball(x + toe * 0.084f, y - 0.01f, 0.59f, 0.06f, 0.056f, 0.065f, Fur, Caramel)
        }
    }
    ball(0.15f, -0.28f, 0.38f, 0.57f, 0.50f, 0.30f, Cream, Caramel)
    for (side in listOf(-1f, 1f)) {
        val x = 0.33f + side * 0.36f
        ball(x, 0.50f, 0.33f, 0.18f, 0.20f, 0.11f, Cream, Caramel)
        ball(x, 0.52f, 0.42f, 0.109f, 0.125f, 0.045f, Color(0xFFF5B095), Color(0xFFAD5B54))
    }
    ball(0.34f, 0.13f, 0.53f, 0.60f, 0.48f, 0.35f, Cream, Caramel)
    ball(0.37f, -0.10f, 0.77f, 0.35f, 0.22f, 0.23f, Color(0xFFFFECCD), Caramel)

    for (side in listOf(-1f, 1f)) {
        val x = 0.34f + side * 0.205f
        val eye = Point3(x, 0.23f, 0.818f)
        val openness = if (pose.wink && side > 0) 0.04f else pose.blink
        val cheek = Point3(x + side * 0.13f, 0.02f, 0.81f)
        solid(cheek, Point3(0.102f, 0.051f, 0.035f), Color(0xFFFCAE93), Color(0xFFE18C6F))
        if (openness < 0.16f) {
            curve(eye, 0.103f, 0.060f, this, Chocolate)
        } else {
            solid(eye, Point3(0.122f, 0.146f * openness, 0.044f), Color.White, Color(0xFFDEBC95))
            val pupil = eye + Point3(pose.eyeX * 0.041f, pose.eyeY * 0.039f * openness, 0.041f)
            solid(pupil, Point3(0.072f, 0.091f * openness, 0.037f), Color(0xFF986149), Chocolate)
            val catchlight = project(pupil + Point3(-0.026f, 0.030f * openness, 0.027f))
            val radius = vector(Point3(0.024f, 0f, 0f)).getDistance()
            drawCircle(Color(0xFFFFF8E8), radius, catchlight)
        }
        val brow = eye + Point3(side * 0.014f, 0.180f + if (pose.delighted) 0.048f else 0f, -0.043f)
        curve(brow, 0.089f, 0.048f, this, Caramel)
    }
    ball(0.41f, -0.044f, 1.00f, 0.143f, 0.087f, 0.090f, Color(0xFF9B6B63), Chocolate)
    val smile = Point3(0.39f, -0.20f, 0.938f)
    if (pose.mouth > 0.17f) {
        solid(smile, Point3(0.115f, 0.086f * pose.mouth, 0.025f), Color(0xFF7C3A46), Chocolate)
        solid(smile + Point3(0.010f, -0.030f * pose.mouth, 0.023f),
            Point3(0.067f, 0.024f * pose.mouth, 0.012f), Color(0xFFF6A08E), Color(0xFFD57573))
    } else {
        curve(smile, 0.114f, -0.084f, this, Chocolate)
    }

    for (side in listOf(-1f, 1f)) {
        val raised = if (side > 0) pose.wave else pose.reaching
        val tip = Point3(0.15f + side * (0.48f + raised * 0.22f),
            -0.45f + raised * 0.63f + pose.stride * side * 0.065f, 0.70f + raised * 0.12f)
        val base = Point3(0.15f + side * 0.43f, -0.32f, 0.53f)
        val width = vector(Point3(0.21f, 0f, 0f)).getDistance()
        drawLine(Caramel, project(base), project(tip), width, StrokeCap.Round)
        solid(tip, Point3(0.158f, 0.119f + raised * 0.025f, 0.114f), Cream, Caramel)
        for (toe in -1..1) {
            solid(tip + Point3(toe * 0.050f, 0.047f, 0.091f),
                Point3(0.026f, 0.031f, 0.015f), Color(0xFFE6A672), Caramel)
        }
    }
    if (withLantern) drawCarriedLantern(this)
}

private fun DrawScope.curve(p: Point3, width: Float, arc: Float, camera: HedgehogCamera, color: Color) {
    val left = camera.project(p + Point3(-width, 0f, 0f))
    val right = camera.project(p + Point3(width, 0f, 0f))
    val middle = camera.project(p + Point3(0f, arc, 0f))
    val stroke = camera.vector(Point3(0.022f, 0f, 0f)).getDistance().coerceAtLeast(1f)
    drawPath(Path().apply {
        moveTo(left.x, left.y)
        quadraticTo(middle.x, middle.y, right.x, right.y)
    }, color, style = Stroke(stroke, cap = StrokeCap.Round))
}
