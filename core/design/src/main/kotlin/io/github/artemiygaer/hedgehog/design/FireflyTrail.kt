package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
fun Cottage(modifier: Modifier) {
    Canvas(modifier) { cottage(center, size.minDimension * .94f, true) }
}

internal fun DrawScope.glow(p: Offset, r: Float, color: Color) {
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
    failed: Boolean,
    celebrating: Boolean,
    onSpark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val progress = remember { Animatable(steps.toFloat()) }
    val celebration = remember { Animatable(1f) }
    val emphasis by
        animateFloatAsState(
            if (failed) 1f else 0f,
            if (motion) tween(440) else snap(),
            label = "Удивление",
        )
    val moving by remember(steps) { derivedStateOf { progress.value < steps } }
    val end = steps == total && !failed
    val enabled = steps > 0 && !failed
    val onChime by rememberUpdatedState(onSpark)
    var finger by remember { mutableStateOf<Offset?>(null) }
    var release by remember { mutableStateOf(Offset.Zero) }
    var launches by remember { mutableIntStateOf(0) }
    var encores by remember { mutableIntStateOf(0) }
    val flight = remember { Animatable(1f) }
    fun send(point: Offset) {
        release = point
        finger = null
        launches++
        onChime()
    }
    LaunchedEffect(launches) {
        if (launches > 0 && motion) {
            flight.snapTo(0f)
            flight.animateTo(1f, tween(1450, easing = LinearEasing))
        }
    }
    LaunchedEffect(steps, encores) {
        val walk = progress.value != steps.toFloat()
        if (walk && motion)
            progress.animateTo(steps.toFloat(), tween(760, easing = FastOutSlowInEasing))
        else progress.snapTo(steps.toFloat())
        if ((walk || encores > 0) && motion) {
            celebration.snapTo(0f)
            celebration.animateTo(1f, tween(if (end) 2050 else 1280, easing = LinearEasing))
        }
    }
    val time =
        if (motion)
            rememberInfiniteTransition(label = "Светлячки")
                .animateFloat(
                    0f,
                    TURN,
                    infiniteRepeatable(tween(5600, easing = LinearEasing)),
                    label = "Взмахи крыльев",
                )
        else null
    BoxWithConstraints(modifier.clip(RoundedCornerShape(26.dp))) {
        Canvas(Modifier.matchParentSize()) {
            forest()
            meadow()
        }
        val interactive =
            if (!enabled) Modifier
            else
                Modifier.semantics {
                        contentDescription = "Провести светлячка к домику"
                        role = Role.Button
                        onClick {
                            send(Offset(.32f, .25f))
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { send(Offset(it.x / size.width, it.y / size.height)) }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragCancel = { finger = null },
                            onDragEnd = { finger?.let { send(it) } },
                            onDrag = { change, _ ->
                                change.consume()
                                finger =
                                    Offset(
                                        (change.position.x / size.width).coerceIn(.03f, .97f),
                                        (change.position.y / size.height).coerceIn(.08f, .94f),
                                    )
                            },
                        )
                    }
        Canvas(Modifier.matchParentSize().then(interactive)) {
            val w = size.width
            val h = size.height
            val t = time?.value ?: 0f
            val k = progress.value
            val p = flight.value
            val house = Offset(w * .835f, h * .45f)
            val lamp = house + Offset(w * .048f, h * .102f)
            val lit =
                k >= total - .12f || enabled && (p in .55f..0.98f || (!motion && launches > 0))
            for (i in 0..7) {
                val at = Offset(w * (.05f + .112f * i), h * (.085f + .044f * sin(i * 8f)))
                twinkle(
                    at,
                    h * (.008f + .007f * (1 + sin(t * 2 + i))),
                    ForestColors.Cream.copy(alpha = .74f),
                )
            }
            if (lit) {
                for (i in 0..3) {
                    val f = (t / TURN * 2f + i * .25f) % 1f
                    val at =
                        house + Offset(h * (.10f + sin(t * 3 + i) * .04f), -h * (.18f + .3f * f))
                    drawCircle(
                        Color(0xFFFFE6B9).copy(alpha = .36f * (1 - f)),
                        h * (.012f + .034f * f),
                        at,
                    )
                }
            }
            cottage(house, min(w * .30f, h * .535f), lit)
            for (i in 1..total) {
                val x = w * (.15f + i * .50f / total)
                val base = Offset(x, h * (.88f - .021f * i))
                val light = (k - i + 1).coerceIn(0f, 1f)
                val r = min(w * .044f, h * .081f)
                val gold = Color(0xFFFFD75F)
                if (light > 0f) glow(base, 1.9f * r, gold.copy(alpha = .46f * light))
                drawOval(
                    Color(0x660C241E),
                    base - Offset(r * 1.05f, r * .13f),
                    Size(r * 2.15f, r * 1.13f),
                )
                drawOval(
                    lerp(Color(0xFF365056), Color(0xFFBB7135), light),
                    base - Offset(r, r * .34f),
                    Size(r * 2, r * 1.12f),
                )
                val stone = lerp(Color(0xFF739C99), gold, light)
                drawOval(
                    Brush.verticalGradient(
                        listOf(lerp(stone, Color.White, .52f), stone),
                        base.y - r * .5f,
                        base.y + r * .3f,
                    ),
                    base - Offset(r, r * .53f),
                    Size(r * 2, r * 1.06f),
                )
                drawCircle(Color(0x77FFFFFF), r * .095f, base - Offset(r * .43f, r * .19f))
                if (light > 0f) {
                    val top =
                        Offset(
                            x + sin(i + t) * h * .027f,
                            h * (.212f + .056f * sin(i * 4f + t * 2)),
                        )
                    val fly =
                        base +
                            (top - base) * light +
                            Offset(sin(light * PI).toFloat() * h * .10f, 0f)
                    lightBug(fly, h * .027f, t + i, if (i % 2 == 0) Color(0xFFB7FF8B) else gold)
                }
            }
            if (enabled && (finger != null || p < 1f)) {
                val start = finger ?: release
                val from = Offset(start.x * w, start.y * h)
                val u = if (finger == null) (p / .56f).coerceIn(0f, 1f) else 0f
                fun arc(v: Float) =
                    from + (lamp - from) * v - Offset(0f, h * .19f * sin(v * PI.toFloat()))
                if (u < 1f) {
                    for (i in 1..10) {
                        val fade = (1 - i * .09f) * u
                        drawCircle(
                            ForestColors.Cream.copy(alpha = fade),
                            h * .013f * (1 - i * .06f),
                            arc((u - i * .035f).coerceAtLeast(0f)),
                        )
                    }
                    lightBug(arc(u), h * .046f, t * 2)
                } else burst(lamp, (p - .56f) / .44f, 2)
            }
            if (failed) drawRect(Color(0xFF10263F).copy(alpha = .52f * emphasis))
        }
        val cheers =
            when (steps) {
                1 -> HedgehogReaction.Wink
                2 -> HedgehogReaction.Wave
                3 -> HedgehogReaction.Clap
                4 -> HedgehogReaction.Joy
                else -> HedgehogReaction.Triumph
            }
        val reaction =
            when {
                failed -> HedgehogReaction.Sad
                moving -> HedgehogReaction.Walk
                celebrating && steps > 0 -> cheers
                else -> null
            }
        val earned = if (moving) steps - 1 else steps
        val finds =
            (if (earned >= 2) ForestFind.Leaf.mask else 0) or
                (if (earned >= 3) ForestFind.Lantern.mask else 0) or
                (if (earned >= 4) ForestFind.Apple.mask else 0)
        val span = minOf(maxWidth * .39f, maxHeight * .70f)
        val width = maxWidth
        val height = maxHeight
        HedgehogGuide(
            speaking,
            {
                if (celebrating && !moving) encores++
                onListen()
            },
            Modifier.size(span).graphicsLayer {
                val fraction = progress.value / total
                val x = .18f + .435f * fraction
                translationX = width.toPx() * (x + (.5f - x) * emphasis) - span.toPx() * .5f
                translationY =
                    height.toPx() * (.884f - .10f * fraction * (1 - emphasis)) - span.toPx() * .906f
                transformOrigin = TransformOrigin(.5f, .9f)
                scaleX = 1f + emphasis * .32f
                scaleY = scaleX
            },
            reaction = reaction,
            finds = finds,
            landing =
                if (!celebrating || moving) null
                else
                    when (steps) {
                        2 -> ForestFind.Leaf
                        3 -> ForestFind.Lantern
                        4 -> ForestFind.Apple
                        else -> null
                    },
            gesture =
                when {
                    failed -> HedgehogReaction.Sad
                    end -> HedgehogReaction.Triumph
                    celebrating -> cheers
                    else -> HedgehogReaction.Wave
                },
            actionLabel =
                when {
                    failed -> "Грустный ёжик"
                    end -> "Дать пять ёжику"
                    celebrating -> "Порадоваться с ёжиком"
                    else -> "Ёжик, повтори"
                },
            showSoundBadge = false,
            preloadExpressions = true,
            event = steps,
        )
        Canvas(Modifier.matchParentSize()) {
            if (failed || !motion) return@Canvas
            val phase = celebration.value
            val star = Offset(size.width * (.18f + .435f * steps / total), size.height * .45f)
            burst(star, phase, steps)
            if (end) {
                burst(Offset(size.width * .23f, size.height * .38f), (phase - .16f) * 1.32f, 4)
                burst(Offset(size.width * .82f, size.height * .32f), (phase - .42f) * 1.8f, 3)
            }
        }
    }
}
