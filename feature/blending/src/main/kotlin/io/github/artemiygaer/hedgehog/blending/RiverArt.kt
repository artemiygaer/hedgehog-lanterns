package io.github.artemiygaer.hedgehog.blending

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import kotlin.math.*

private val planks =
    (0..RiverCourse.bridge.steps.size).map { RiverCourse.distance(RiverCourse.bridge, it) } +
        (1..RiverCourse.meadow.steps.size).map { RiverCourse.distance(RiverCourse.meadow, it) }

@Composable
internal fun RiverScene(
    progress: Float,
    speaking: Boolean,
    repeat: () -> Unit,
    modifier: Modifier,
    flowers: Boolean = false,
    success: Boolean = false,
    turn: Int = 0,
    prize: String? = null,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    // У каждого задания свой экземпляр сцены. Возобновление не проигрывает уже пройденный путь.
    val start = remember { progress }
    val phase = remember(success) { Animatable(if (success && motion) 0f else 1f) }
    LaunchedEffect(phase) {
        if (phase.value == 0f) phase.animateTo(1f, tween(1560, easing = LinearEasing))
    }
    val walking by
        remember(phase, progress) {
            derivedStateOf { success && progress > start && phase.value < .5f }
        }
    fun distance(): Float {
        if (!success || progress <= start) return progress
        val t = FastOutSlowInEasing.transform((phase.value * 2f).coerceIn(0f, 1f))
        return start + (progress - start) * t
    }
    val reaction =
        when {
            walking -> HedgehogReaction.Walk
            progress >= 1f -> HedgehogReaction.Wave
            !success -> null
            (progress * 3).toInt() > (start * 3).toInt() -> HedgehogReaction.Lantern
            turn % 3 == 0 -> HedgehogReaction.Hop
            turn % 3 == 1 -> HedgehogReaction.Wink
            else -> HedgehogReaction.Fireflies
        }
    BoxWithConstraints(modifier) {
        val side = minOf(maxHeight * .60f, maxWidth * .29f)
        val travel = with(LocalDensity.current) { (maxWidth - side).toPx() }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val y = h * 0.72f
            val water = Color(0xFF388F92)
            val walked = distance()
            val step = phase.value
            val feet = (w - travel) * .5f + travel * walked
            val glow = if (success) sin(PI * step).toFloat().coerceAtLeast(0f) else 0f
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF367D70)), 0f, y),
                size = Size(w, y),
            )
            drawRect(Brush.verticalGradient(listOf(water, Color(0x00153C44)), y, h), Offset(0f, y))
            repeat(17) { i ->
                val x = ((i * 43) % 97) / 100f * w
                val top = h * (0.03f + (i % 5) * 0.08f)
                val tree =
                    Path().apply {
                        val wide = (y - top) * .27f
                        moveTo(x, top)
                        lineTo(x + wide * .65f, top + (y - top) * .52f)
                        lineTo(x + wide * .38f, top + (y - top) * .48f)
                        lineTo(x + wide, y)
                        lineTo(x - wide, y)
                        lineTo(x - wide * .38f, top + (y - top) * .48f)
                        lineTo(x - wide * .65f, top + (y - top) * .52f)
                        close()
                    }
                drawPath(tree, if (i % 2 == 0) Color(0xFF25574A) else Color(0xFF1E463F))
                val wave = Offset(x * .88f + glow * h * .055f, y + h * (.045f + (i % 5) * .046f))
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
            planks.forEachIndexed { i, at ->
                val x = (w - travel) * .5f + travel * at
                val left = x - travel * (at - planks.getOrElse(i - 1) { -.08f }) * .5f
                val right = x + travel * (planks.getOrElse(i + 1) { 1.08f } - at) * .5f
                val lit = i > 0 && at <= walked
                val top =
                    y - h * .025f +
                        h * .018f * glow * (1f - abs(x - feet) / (right - left)).coerceAtLeast(0f)
                drawRoundRect(
                    if (lit) Color(0xFFFFCF78)
                    else if (i % 2 == 0) Color(0xFFC68954) else Color(0xFFAD7247),
                    Offset(left, top),
                    Size((right - left - 1.dp.toPx()).coerceAtLeast(0f), h * .066f),
                    CornerRadius(2.dp.toPx()),
                )
                drawLine(
                    if (lit) Color(0xFFFFF3C1) else Color(0xFFE6AC70),
                    Offset(left + 2.dp.toPx(), top),
                    Offset(right - 3.dp.toPx(), top),
                    h * .014f,
                    StrokeCap.Round,
                )
                if (lit) drawCircle(Color(0xFFFFF8C0), h * .013f, Offset(x, top + h * .035f))
            }
            if (glow > 0f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFDC76).copy(alpha = .72f * glow), Color.Transparent),
                        Offset(feet, y),
                        h * .32f,
                    ),
                    h * .32f,
                    Offset(feet, y),
                )
                repeat(3) { i ->
                    val t = (step * 1.35f - i * .16f).coerceIn(0f, 1f)
                    val r = h * (.04f + .28f * t)
                    val center = Offset(feet - h * .09f * i, y + h * (.12f + .04f * i))
                    drawOval(
                        Color(0xFFB8F8DD).copy(alpha = (1 - t) * glow),
                        center - Offset(r, r * .16f),
                        Size(r * 2, r * .32f),
                        style = Stroke(1.4.dp.toPx()),
                    )
                }
            }
            if (flowers) {
                val growth =
                    if (prize == "МАК")
                        FastOutSlowInEasing.transform((step * 1.6f).coerceAtMost(1f))
                    else 1f
                for (i in 0..2) {
                    val x = w * (.89f + .038f * i)
                    val top = y - growth * h * (.18f + (i % 2) * .08f)
                    drawLine(Color(0xFF95B954), Offset(x, y), Offset(x, top), 2.dp.toPx())
                    drawCircle(Color(0xFFFF6352), growth * h * .04f, Offset(x, top))
                    drawCircle(Color(0xFF542E32), growth * h * .016f, Offset(x, top))
                }
            }
            if (prize == "СОМ" && glow > 0f) {
                val jump = (2 * step - 1)
                val x = w * (.78f - .42f * step)
                val top = y + h * (.31f - .79f * (1 - jump * jump))
                clipRect(bottom = y + h * .24f) {
                    translate(x - h * .2f, top) {
                        rotate(-jump * 40, Offset(h * .2f, h * .2f)) {
                            scale(h * .004f, h * .004f, Offset.Zero) { fish() }
                        }
                    }
                }
            }
            if (prize == "СОК" && glow > 0f) {
                translate(feet - h * .63f, y - h * (.38f + .25f * glow)) {
                    scale(h * .004f * glow, h * .004f * glow, Offset.Zero) { juice() }
                }
            }
        }
        val lamp = maxHeight * .33f
        Row(
            Modifier.fillMaxWidth().padding(horizontal = maxWidth * .10f),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            repeat(3) { i ->
                val lit = (if (walking) start else progress) * 3 >= i + 1
                LanternArt(lit, success && lit, Modifier.size(lamp))
            }
        }
        HedgehogGuide(
            speaking,
            repeat,
            Modifier.offset { IntOffset((travel * distance()).roundToInt(), 0) }
                .padding(top = maxHeight * .72f - side * .90f)
                .size(side),
            reaction = reaction,
            actionLabel = "Повторить с ёжиком",
            showSoundBadge = false,
        )
        if (success && motion)
            Canvas(Modifier.fillMaxSize()) {
                val t = phase.value
                if (t >= 1f) return@Canvas
                val h = size.height
                val feet = (size.width - travel) * .5f + travel * distance()
                repeat(10) { i ->
                    val age = ((t - (i % 4) * .06f) / .82f).coerceIn(0f, 1f)
                    val energy = sin(age * PI).toFloat().coerceAtLeast(0f)
                    val angle = (i + .5f) * PI / 10
                    val d = h * (.23f + .45f * age)
                    val x = feet + cos(angle).toFloat() * d
                    val y = h * (.59f + .24f * age * age) - sin(angle).toFloat() * d
                    val r = h * (.028f + .01f * (i % 3)) * energy
                    if (r > 0f) sparkle(Offset(x, y), r, energy)
                }
            }
    }
}

private fun DrawScope.sparkle(at: Offset, r: Float, energy: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFBE47).copy(alpha = energy), Color.Transparent),
            at,
            3 * r,
        ),
        3 * r,
        at,
    )
    drawPath(
        Path().apply {
            moveTo(at.x, at.y - r * 1.4f)
            quadraticTo(at.x + .2f * r, at.y - .2f * r, at.x + r, at.y)
            quadraticTo(at.x + .2f * r, at.y + .2f * r, at.x, at.y + r * 1.4f)
            quadraticTo(at.x - .2f * r, at.y + .2f * r, at.x - r, at.y)
            quadraticTo(at.x - .2f * r, at.y - .2f * r, at.x, at.y - r * 1.4f)
        },
        Color(0xFFFFF7BB),
    )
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
