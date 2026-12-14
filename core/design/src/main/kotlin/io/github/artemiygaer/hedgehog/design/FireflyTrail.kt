package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
fun Cottage(modifier: Modifier) {
    Canvas(modifier) { cottage(center, size.minDimension * .94f, true) }
}

private fun DrawScope.glow(p: Offset, r: Float, color: Color) {
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), p, r), r, p)
}

// Тот же домик служит узнаваемой кнопкой на карте и целью на опушке.
private fun DrawScope.cottage(at: Offset, side: Float, lit: Boolean) {
    val u = side / 100f
    fun p(x: Int, y: Int) = at + Offset((x - 50) * u, (y - 50) * u)
    val wood = Color(0xFF582F31)
    val lamp = if (lit) Color(0xFFFFEF91) else Color(0xFF416476)
    if (lit) glow(at, side * .76f, Color(0x99FFB34C))
    drawRoundRect(wood, p(63, 12), Size(u * 14, u * 30), CornerRadius(3 * u))
    drawRoundRect(Color(0xFFF4BB7D), p(61, 10), Size(18 * u, 7 * u), CornerRadius(2 * u))
    drawRoundRect(wood, p(12, 40), Size(76 * u, 55 * u), CornerRadius(8 * u))
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color(0xFFB36A45), Color(0xFFFFC276)),
            p(0, 42).y,
            p(0, 89).y,
        ),
        p(15, 41),
        Size(70 * u, 49 * u),
        CornerRadius(6 * u),
    )
    for (i in 0..3) drawLine(Color(0x504C2120), p(15, 57 + i * 9), p(85, 57 + i * 9), 1.5f * u)
    val roof =
        Path().apply {
            moveTo(p(2, 44).x, p(2, 44).y)
            quadraticTo(p(30, 27).x, p(30, 27).y, p(47, 4).x, p(47, 4).y)
            lineTo(p(53, 4).x, p(53, 4).y)
            quadraticTo(p(70, 27).x, p(70, 27).y, p(98, 44).x, p(98, 44).y)
            lineTo(p(94, 52).x, p(94, 52).y)
            lineTo(p(6, 52).x, p(6, 52).y)
            close()
        }
    drawPath(
        roof,
        Brush.verticalGradient(listOf(Color(0xFFFF9964), Color(0xFFD04342)), p(0, 5).y, p(0, 53).y),
    )
    drawPath(roof, wood, style = Stroke(3.2f * u, join = StrokeJoin.Round))
    drawCircle(wood, 10 * u, p(50, 34))
    drawCircle(lamp, 6.6f * u, p(50, 34))
    drawRoundRect(wood, p(23, 60), Size(25 * u, 35 * u), CornerRadius(10 * u))
    drawCircle(Color(0xFFFFD883), 2.3f * u, p(42, 78))
    if (lit) glow(p(66, 70), 32 * u, Color(0xDDFFF990))
    drawRoundRect(wood, p(53, 57), Size(26 * u, 26 * u), CornerRadius(4 * u))
    drawRoundRect(lamp, p(56, 60), Size(20 * u, 20 * u), CornerRadius(3 * u))
    drawLine(wood, p(66, 60), p(66, 80), 2.2f * u)
    drawLine(wood, p(56, 70), p(76, 70), 2.2f * u)
}

private fun DrawScope.forest() {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF172A50), Color(0xFF427778), Color(0xFF347547)))
    )
    val moon = Offset(w * .17f, h * .19f)
    glow(moon, h * .22f, Color(0x60FDF7BD))
    drawCircle(Color(0xFFFFEBBA), h * .086f, moon)
    drawCircle(Color(0xFF243F5B), h * .078f, moon + Offset(h * .038f, -h * .025f))
    for (i in 0..29) {
        val x = ((i * 29 + 7) % 101) * .01f
        val y = ((i * 19 + 3) % 52) * .009f
        drawCircle(Color(0xBFF3FFDE), h * (.003f + .0017f * (i % 3)), Offset(x * w, y * h))
    }
    for (row in 0..1) {
        val tint = if (row == 0) Color(0xFF24515A) else Color(0xFF153F41)
        for (i in 0..12) {
            val x = w * ((i + .4f * row) / 12f)
            val foot = h * (.68f + .045f * row)
            val tree =
                h * (.20f + (i * 7 + row * 5) % 11 * .023f + if (i == 0 || i == 12) .24f else 0f)
            for (j in 0..2) {
                val y = foot - tree * (1 - j * .25f)
                val width = tree * (.17f + j * .059f)
                drawPath(
                    Path().apply {
                        moveTo(x, y)
                        lineTo(x + width, y + tree * .49f)
                        lineTo(x - width, y + tree * .49f)
                        close()
                    },
                    tint,
                )
            }
        }
    }
    drawOval(
        Brush.verticalGradient(listOf(Color(0xFF4F8650), Color(0xFF163F40)), h * .6f, h),
        Offset(-w * .25f, h * .59f),
        Size(w * 1.5f, h * .8f),
    )
    for (i in 0..31) {
        val p = Offset(((i * 39) % 101) * .01f * w, h * (.70f + .012f * ((i * 19) % 25)))
        drawLine(Color(0x995DA864), p, p + Offset(.011f * w, -.03f * h), h * .009f, StrokeCap.Round)
        if (i % 3 == 0)
            drawCircle(
                if (i % 2 == 0) Color(0xFFFFBC93) else Color(0xFFDBB8FF),
                h * .011f,
                p + Offset(.011f * w, -.035f * h),
            )
    }
}

@Composable
fun FireflyTrail(
    steps: Int,
    total: Int,
    speaking: Boolean,
    onListen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val progress = remember { Animatable(steps.toFloat()) }
    LaunchedEffect(steps) {
        if (motion) progress.animateTo(steps.toFloat(), tween(850))
        else progress.snapTo(steps.toFloat())
    }
    val moving by remember { derivedStateOf { progress.isRunning } }
    val time =
        if (motion)
            rememberInfiniteTransition(label = "Светлячки")
                .animateFloat(
                    0f,
                    TURN,
                    infiniteRepeatable(tween(4200, easing = LinearEasing)),
                    label = "Полёт",
                )
        else null
    BoxWithConstraints(modifier.clip(RoundedCornerShape(26.dp))) {
        Canvas(Modifier.matchParentSize()) { forest() }
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val t = time?.value ?: 0f
            val traveled = progress.value
            cottage(Offset(w * .825f, h * .454f), min(w * .31f, h * .55f), traveled >= total - .15f)
            for (i in 1..total) {
                val x = w * (.14f + i * .54f / total)
                val base = Offset(x, h * (.874f - .021f * i))
                val light = (traveled - i + 1).coerceIn(0f, 1f)
                val gold = Color(0xFFFFDA68)
                val r = min(w * .041f, h * .07f)
                drawOval(Color(0xFF173538), base - Offset(r, r * .28f), Size(r * 2, r * 1.12f))
                drawOval(
                    lerp(Color(0xFF7FA292), gold, light),
                    base - Offset(r, r * .52f),
                    Size(r * 2, r * 1.04f),
                )
                if (light > 0) {
                    val p =
                        Offset(
                            x + sin(i + t) * h * .04f,
                            base.y - (h * (.60f + .06f * sin(i * 4f + t * 2)) * light),
                        )
                    glow(p, h * .12f, Color(0xCDFFDF49))
                    for (dir in listOf(-1, 1)) rotate(36f * dir, p) {
                        drawOval(
                            Color(0xD6DAFFFF),
                            p - Offset(h * .014f, h * .056f),
                            Size(h * .028f, h * .054f),
                        )
                    }
                    drawCircle(Color(0xFFFFF8AE), h * .024f, p)
                    if (light < 1f)
                        for (j in 1..7) {
                            drawCircle(
                                gold.copy(alpha = 1 - light),
                                h * .007f,
                                p +
                                    Offset(
                                        cos(j * TURN / 7f) * light * r * 2,
                                        sin(j * TURN / 7f) * light * r * 2,
                                    ),
                            )
                        }
                }
            }
        }
        val span = minOf(maxWidth * .33f, maxHeight * .59f)
        val width = maxWidth
        val height = maxHeight
        HedgehogGuide(
            speaking,
            onListen,
            Modifier.offset {
                    val fraction = progress.value / total
                    IntOffset(
                        (width * (.145f + .51f * fraction) - span * .5f).roundToPx(),
                        (height * (.886f - .10f * fraction) - span * .83f).roundToPx(),
                    )
                }
                .size(span),
            reaction =
                when {
                    moving -> HedgehogReaction.Walk
                    steps == total -> HedgehogReaction.Wave
                    steps > 0 -> HedgehogReaction.Wink
                    else -> null
                },
            actionLabel = "Ёжик, повтори",
            showSoundBadge = false,
            event = steps,
        )
    }
}
