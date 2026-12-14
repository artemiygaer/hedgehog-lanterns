package io.github.artemiygaer.hedgehog.design

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val Honey = Color(0xFFFFCF57)
private val Shine = Color(0xFFFFF8C0)
private val Petals =
    listOf(Color(0xFFFFBFAF), Color(0xFFDAC5FF), Color(0xFFFFDF77), Color(0xFFA8FFDC))

internal fun DrawScope.drawVictoryCrown(center: Offset, width: Float) {
    val r = width * .135f
    val p = center - Offset(0f, width * .304f)
    rotate(-8f, p) {
        val points =
            listOf(
                Offset(-1f, -.65f),
                Offset(-.48f, -.2f),
                Offset(0f, -.94f),
                Offset(.48f, -.2f),
                Offset(1f, -.65f),
                Offset(.78f, .36f),
                Offset(-.78f, .36f),
            )
        val crown =
            Path().apply {
                points.forEachIndexed { i, point ->
                    val v = p + point * r
                    if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
                }
                close()
            }
        drawPath(
            crown,
            Brush.verticalGradient(listOf(Shine, Honey, Color(0xFFED8725)), p.y - r, p.y + r * .32f),
        )
        drawPath(crown, Color(0xFFC66812), style = Stroke(r * .075f, join = StrokeJoin.Round))
        for (i in 0..4 step 2) drawCircle(Shine, r * .112f, p + points[i] * r)
        drawLine(
            Honey,
            p + Offset(-.77f, .31f) * r,
            p + Offset(.77f, .31f) * r,
            r * .19f,
            StrokeCap.Round,
        )
        drawCircle(Color(0xFFCD4A49), .17f * r, p)
        drawCircle(Shine, .052f * r, p - Offset(.048f, .06f) * r)
    }
}

internal fun DrawScope.lightBug(at: Offset, r: Float, t: Float, tint: Color = Honey) {
    glow(at, r * 4.2f, tint.copy(alpha = .65f))
    rotate(sin(t) * 13f, at) {
        val wings = .70f + .25f * sin(t * 10f)
        for (i in -1..1 step 2) {
            rotate(i * (30f + 36f * wings), at) {
                val pos = at - Offset(r * .53f, r * 2.7f)
                val extent = Size(r * 1.06f, r * 2.40f)
                drawOval(Color(0xD6D9FFFF), pos, extent)
                drawOval(Color.White.copy(alpha = .64f), pos, extent, style = Stroke(r * .10f))
            }
        }
        drawCircle(Color(0xFF81532C), .69f * r, at - Offset(0f, .91f * r))
        drawCircle(Brush.radialGradient(listOf(Color.White, Shine, tint), at, r), r, at)
        drawCircle(Shine, .19f * r, at - Offset(-.15f * r, 1.08f * r))
    }
}

internal fun DrawScope.twinkle(at: Offset, r: Float, color: Color) {
    val shape =
        Path().apply {
            moveTo(at.x, at.y - r)
            quadraticTo(at.x + .1f * r, at.y - .1f * r, at.x + r * .78f, at.y)
            quadraticTo(at.x + .1f * r, at.y + .1f * r, at.x, at.y + r)
            quadraticTo(at.x - .1f * r, at.y + .1f * r, at.x - .78f * r, at.y)
            quadraticTo(at.x - .1f * r, at.y - .1f * r, at.x, at.y - r)
        }
    drawPath(shape, color)
}

internal fun DrawScope.burst(at: Offset, phase: Float, power: Int) {
    if (phase <= 0 || phase >= 1) return
    val count = 5 + power * 4
    val h = size.height
    val r = h * (.17f + power * .057f)
    for (i in 0 until count) {
        val pct = (phase * 1.26f - .07f * (i % 4)).coerceIn(0f, 1f)
        if (pct <= 0f || pct >= 1f) continue
        val angle = TURN * i / count
        val range = r * (.7f + .1f * (i % 5))
        val pos =
            at +
                Offset(
                    cos(angle) * range * pct,
                    (sin(angle) * range - h * .27f) * pct + h * .37f * pct * pct,
                )
        val hue = Petals[i % Petals.size]
        val fade = sin(PI.toFloat() * pct)
        val rad = h * (.013f + .006f * (i % 3)) * fade
        if (i % 2 == 0) twinkle(pos, rad * 1.4f, hue)
        else
            rotate(i * 117f + 360 * pct, pos) {
                drawRoundRect(
                    hue,
                    pos - Offset(rad * .4f, rad),
                    Size(.8f * rad, rad * 2),
                    CornerRadius(rad * .3f),
                )
            }
    }
}

internal fun DrawScope.meadow() {
    val h = size.height
    val w = size.width
    for (i in 0..49) {
        val pos = Offset(w * (i * .02f), h * (1f + .035f * sin(i * 7f)))
        val length = h * (.035f + .01f * (i % 5))
        drawLine(
            if (i % 2 == 0) Color(0xFF408663) else Color(0xFF297459),
            pos,
            pos + Offset(sin(i * 3.1f) * length * .56f, -length),
            length * .14f,
            StrokeCap.Round,
        )
        if (i % 6 == 2) {
            val p = pos - Offset(0f, length * 1.4f)
            drawLine(Color(0xFF71A15B), pos, p, h * .006f)
            for (j in 0..4) {
                val a = j * TURN / 5
                drawCircle(Petals[i / 6 % 3], h * .009f, p + Offset(cos(a), sin(a)) * h * .013f)
            }
            drawCircle(Shine, h * .009f, p)
        }
    }
    for (i in 0..1) {
        val p = Offset(w * (.90f + .049f * i), h * (.816f + .066f * i))
        val r = h * (.047f - .014f * i)
        drawOval(Color(0x88304430), p + Offset(-r, r * .66f), Size(2 * r, .45f * r))
        drawRoundRect(
            Color(0xFFFFE6B0),
            p - Offset(.35f * r, .37f * r),
            Size(.70f * r, 1.29f * r),
            CornerRadius(.21f * r),
        )
        drawArc(
            Brush.verticalGradient(listOf(Color(0xFFFF9667), Color(0xFFB63D37)), p.y - r, p.y),
            180f,
            180f,
            true,
            p - Offset(r, r),
            Size(r * 2, r * 2),
        )
        drawCircle(Shine, r * .16f, p - Offset(.36f * r, .45f * r))
        drawCircle(Shine, r * .12f, p - Offset(-.21f * r, .65f * r))
    }
}
