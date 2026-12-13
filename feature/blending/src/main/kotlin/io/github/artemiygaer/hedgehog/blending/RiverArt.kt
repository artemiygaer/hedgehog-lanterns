package io.github.artemiygaer.hedgehog.blending

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.design.HedgehogGuide
import io.github.artemiygaer.hedgehog.design.HedgehogReaction
import io.github.artemiygaer.hedgehog.design.LanternArt
import kotlin.math.roundToInt

@Composable
internal fun RiverScene(
    progress: Float,
    speaking: Boolean,
    repeat: () -> Unit,
    modifier: Modifier,
    flowers: Boolean = false,
) {
    val distance by animateFloatAsState(progress, tween(760), label = "Путь ёжика")
    BoxWithConstraints(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val y = h * 0.72f
            val water = Color(0xFF368B89)
            drawRect(Brush.verticalGradient(listOf(water, Color(0x00153C44)), y, h), Offset(0f, y))
            repeat(17) { i ->
                val x = ((i * 43) % 97) / 100f * w
                val top = h * (0.03f + (i % 5) * 0.08f)
                val tree =
                    Path().apply {
                        moveTo(x, top)
                        lineTo(x + h * .21f, y)
                        lineTo(x - h * .21f, y)
                        close()
                    }
                drawPath(tree, if (i % 2 == 0) Color(0xFF25574A) else Color(0xFF1E463F))
                val wave = Offset(x * .88f, y + h * (.045f + (i % 5) * .046f))
                drawLine(
                    Color(0x8074D7C8),
                    wave,
                    wave + Offset(w * .065f, 0f),
                    1.5.dp.toPx(),
                    StrokeCap.Round,
                )
            }
            for (p in listOf(0f, .94f)) {
                drawOval(
                    Color(0xFF30513F),
                    Offset((p - .11f) * w, y - h * .08f),
                    Size(w * .29f, h * .27f),
                )
                drawOval(
                    Color(0xFF619157),
                    Offset((p - .11f) * w, y - h * .1f),
                    Size(w * .29f, h * .16f),
                )
            }
            drawRoundRect(
                Color(0xFF57392D),
                Offset(w * .1f, y),
                Size(w * .8f, h * .08f),
                CornerRadius(5f),
            )
            repeat(11) { i ->
                val plank = w * .8f / 11
                drawRoundRect(
                    if (i % 2 == 0) Color(0xFFCB9358) else Color(0xFFB97C46),
                    Offset(w * .1f + i * plank, y - h * .017f),
                    Size(plank - 1.dp.toPx(), h * .057f),
                    CornerRadius(3f),
                )
            }
            if (flowers) {
                for (i in 0..2) {
                    val x = w * (.89f + .038f * i)
                    val top = y - h * (.18f + (i % 2) * .08f)
                    drawLine(Color(0xFF95B954), Offset(x, y), Offset(x, top), 2.dp.toPx())
                    drawCircle(Color(0xFFFF6352), h * .04f, Offset(x, top))
                    drawCircle(Color(0xFF542E32), h * .016f, Offset(x, top))
                }
            }
        }
        val lamp = maxHeight * .33f
        Row(
            Modifier.fillMaxWidth().padding(horizontal = maxWidth * .10f),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            repeat(3) { i -> LanternArt(progress * 3 >= i + 1, false, Modifier.size(lamp)) }
        }
        val side = minOf(maxHeight * .60f, maxWidth * .29f)
        val travel = with(LocalDensity.current) { (maxWidth - side).toPx() }
        HedgehogGuide(
            speaking,
            repeat,
            Modifier.offset { IntOffset((travel * distance).roundToInt(), 0) }
                .padding(top = maxHeight * .72f - side * .90f)
                .size(side),
            reaction = if (progress >= 1f) HedgehogReaction.Wave else null,
            actionLabel = "Повторить с ёжиком",
        )
    }
}

@Composable
internal fun Picture(word: String, modifier: Modifier) {
    Canvas(modifier) {
        val scale = size.minDimension / 100f
        translate((size.width - size.minDimension) / 2, (size.height - size.minDimension) / 2) {
            scale(scale, scale, Offset.Zero) {
                drawOval(Color(0x22243B33), Offset(18f, 84f), Size(64f, 8f))
                when (word) {
                    "МАК" -> poppy()
                    "СОК" -> juice()
                    "СОМ" -> fish()
                }
            }
        }
    }
}

private fun DrawScope.poppy() {
    val green = Color(0xFF418544)
    drawPath(
        Path().apply {
            moveTo(52f, 88f)
            quadraticTo(40f, 58f, 54f, 30f)
        },
        green,
        style = Stroke(5f, cap = StrokeCap.Round),
    )
    rotate(-36f, Offset(65f, 66f)) { drawOval(green, Offset(46f, 59f), Size(37f, 15f)) }
    rotate(40f, Offset(34f, 69f)) { drawOval(Color(0xFF76A436), Offset(18f, 63f), Size(34f, 13f)) }
    val center = Offset(50f, 34f)
    repeat(5) { i ->
        rotate(72f * i, center) {
            drawOval(
                Brush.verticalGradient(listOf(Color(0xFFFF6241), Color(0xFFA71728)), 4f, 38f),
                Offset(33f, 4f),
                Size(34f, 35f),
            )
        }
    }
    drawCircle(Color(0xFF463132), 10f, center)
    drawCircle(Color(0xFFE9B839), 5f, center)
}

private fun DrawScope.juice() {
    drawPath(
        Path().apply {
            moveTo(49f, 60f)
            lineTo(62f, 13f)
            lineTo(80f, 8f)
        },
        Color(0xFF21887B),
        style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        Path().apply {
            moveTo(20f, 26f)
            lineTo(78f, 26f)
            lineTo(70f, 87f)
            lineTo(28f, 87f)
            close()
        },
        Color(0xFF9CCBC8),
        style = Stroke(3f),
    )
    drawPath(
        Path().apply {
            moveTo(24f, 37f)
            lineTo(74f, 37f)
            lineTo(68f, 84f)
            lineTo(30f, 84f)
            close()
        },
        Brush.verticalGradient(listOf(Color(0xFFFFBE26), Color(0xFFE5630A)), 37f, 83f),
    )
    drawLine(Color(0x88FFFFFF), Offset(31f, 35f), Offset(36f, 75f), 4f, StrokeCap.Round)
    val center = Offset(72f, 67f)
    drawCircle(Color(0xFFFF8B19), 17f, center)
    repeat(8) { i ->
        rotate(45f * i, center) {
            drawArc(Color(0xFFFFDF7C), 0f, 38f, true, Offset(58f, 53f), Size(28f, 28f))
        }
    }
}

private fun DrawScope.fish() {
    val fin = Color(0xFF217E80)
    drawPath(
        Path().apply {
            moveTo(60f, 50f)
            lineTo(93f, 29f)
            quadraticTo(84f, 51f, 94f, 70f)
            close()
        },
        fin,
    )
    drawOval(fin, Offset(37f, 22f), Size(23f, 28f))
    drawOval(
        Brush.verticalGradient(
            listOf(Color(0xFF153F58), Color(0xFF408CA0), Color(0xFF9FD3C9)),
            28f,
            72f,
        ),
        Offset(13f, 28f),
        Size(66f, 44f),
    )
    drawOval(fin, Offset(45f, 54f), Size(24f, 13f))
    drawCircle(Color.White, 8f, Offset(31f, 43f))
    drawCircle(Color(0xFF163744), 4.8f, Offset(29f, 44f))
    val whiskers =
        Path().apply {
            moveTo(26f, 57f)
            quadraticTo(3f, 56f, 6f, 76f)
            moveTo(26f, 57f)
            quadraticTo(50f, 53f, 49f, 79f)
            moveTo(25f, 58f)
            quadraticTo(17f, 68f, 19f, 78f)
        }
    drawPath(whiskers, Color(0xFF173944), style = Stroke(2.5f, cap = StrokeCap.Round))
}
