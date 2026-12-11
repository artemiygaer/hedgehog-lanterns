package io.github.artemiygaer.hedgehog.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawCarriedFinds(camera: HedgehogCamera, carried: Int) {
    if (ForestFind.Leaf.inCollection(carried)) {
        drawFind(ForestFind.Leaf, camera, Point3(-0.88f, 0.63f, 0.06f), 1f)
    }
    if (ForestFind.Mushroom.inCollection(carried)) {
        drawFind(ForestFind.Mushroom, camera, Point3(-0.135f, 0.93f, -0.21f), 0.90f)
    }
    if (ForestFind.Apple.inCollection(carried)) {
        drawFind(ForestFind.Apple, camera, Point3(-0.64f, 0.97f, 0.16f), 0.92f)
    }
}

internal fun DrawScope.drawCarriedLantern(camera: HedgehogCamera) = with(camera) {
    val p = Point3(0.94f, -0.59f, 0.75f)
    val center = project(p)
    val radius = vector(Point3(0.43f, 0f, 0f)).getDistance()
    drawCircle(Brush.radialGradient(listOf(Color(0xDBFFC265), Color.Transparent), center, radius), radius, center)
    solid(p, Point3(0.112f, 0.136f, 0.076f), Color(0xFFFFFFC5), Color(0xFFE88B3E))
    for (y in listOf(-0.123f, 0.121f)) {
        solid(p + Point3(0f, y, 0.025f), Point3(0.138f, 0.041f, 0.080f), Color(0xFFD49D63), Color(0xFF744344))
    }
}

internal fun DrawScope.drawFind(find: ForestFind, camera: HedgehogCamera, anchor: Point3, scale: Float) = with(camera) {
    fun point(x: Float, y: Float, z: Float = 0f) = project(anchor + Point3(x, y, z) * scale)
    fun prop(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, light: Color, shade: Color) {
        solid(anchor + Point3(x, y, z) * scale, Point3(w, h, d) * scale, light, shade)
    }

    when (find) {
        ForestFind.Leaf -> {
            val base = point(0.19f, -0.13f)
            val tip = point(-0.38f, 0.20f, 0.10f)
            val top = point(-0.05f, 0.35f, 0.03f)
            val lower = point(-0.26f, -0.12f, 0.25f)
            drawPath(Path().apply {
                moveTo(base.x, base.y)
                quadraticTo(top.x, top.y, tip.x, tip.y)
                quadraticTo(lower.x, lower.y, base.x, base.y)
                close()
            }, Brush.linearGradient(listOf(Color(0xFFFFDC7D), Color(0xFFE78A43), Color(0xFF8C4144)), top, lower))
            drawLine(Color(0xFF855047), base, point(-0.28f, 0.15f, 0.10f),
                vector(Point3(0.028f, 0f, 0f)).getDistance(), StrokeCap.Round)
        }
        ForestFind.Mushroom -> {
            prop(0f, -0.14f, 0f, 0.085f, 0.166f, 0.087f, Color(0xFFFFE7B8), Color(0xFFBA794D))
            prop(0f, 0f, 0f, 0.244f, 0.076f, 0.17f, Color(0xFFFFD798), Color(0xFFAB5B4C))
            prop(0f, 0.10f, 0f, 0.247f, 0.152f, 0.177f, Color(0xFFFF956B), Color(0xFFAF3651))
            prop(-0.086f, 0.159f, 0.137f, 0.053f, 0.026f, 0.020f, Color(0xFFFFEFC8), Color(0xFFFFC795))
            prop(0.095f, 0.093f, 0.165f, 0.039f, 0.028f, 0.02f, Color(0xFFFFEFC8), Color(0xFFFFC795))
            prop(0.002f, 0.218f, 0.091f, 0.032f, 0.019f, 0.02f, Color(0xFFFFEFC8), Color(0xFFFFC795))
        }
        ForestFind.Apple -> {
            val blush = Color(0xFFFF9C73)
            val red = Color(0xFFBD354F)
            prop(0.071f, -0.046f, 0f, 0.148f, 0.184f, 0.132f, blush, red)
            prop(-0.071f, -0.038f, 0.025f, 0.159f, 0.180f, 0.14f, blush, red)
            drawLine(Color(0xFF79403D), point(0f, 0.103f, 0.055f), point(0.061f, 0.253f, 0.045f),
                vector(Point3(0.046f, 0f, 0f)).getDistance(), StrokeCap.Round)
            prop(0.123f, 0.217f, 0.03f, 0.097f, 0.053f, 0.050f, Color(0xFFD8EA86), Color(0xFF519457))
        }
        ForestFind.Firefly -> {
            val glow = point(0f, -0.112f, 0f)
            val radius = vector(Point3(0.38f * scale, 0f, 0f)).getDistance()
            drawCircle(Brush.radialGradient(listOf(Color(0xD9FFCE66), Color.Transparent), glow, radius), radius, glow)
            for (side in listOf(-1f, 1f)) {
                prop(side * 0.115f, 0.047f, 0.006f, 0.102f, 0.065f, 0.04f, Color.White, ForestColors.Leaf)
            }
            prop(0f, 0f, 0.06f, 0.079f, 0.14f, 0.064f, Color(0xFF976857), Color(0xFF42303A))
            prop(0f, -0.111f, 0.082f, 0.073f, 0.081f, 0.056f, Color(0xFFFFFFC2), Color(0xFFFFAD39))
        }
        ForestFind.Lantern -> Unit
    }
}

internal fun orbitPoint(turn: Float, index: Int): Point3 {
    val angle = (turn * 0.65f + index / 5f) * 2f * PI.toFloat()
    return Point3(cos(angle) * (1.36f + index * 0.075f),
        0.42f + sin(angle * 2f + index) * 0.40f + index * 0.11f, sin(angle) * 0.90f)
}

internal fun DrawScope.drawOrbit(camera: HedgehogCamera, time: Float, near: Boolean) {
    repeat(5) { index ->
        val p = orbitPoint(time, index)
        if ((camera.depth(p) >= 0f) == near) {
            val scale = 0.44f + 0.10f * abs(sin(time * 4f + index))
            drawFind(ForestFind.Firefly, camera, p, scale)
        }
    }
}
