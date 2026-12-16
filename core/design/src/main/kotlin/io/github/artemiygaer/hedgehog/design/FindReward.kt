package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

private const val LAND = .46f

@Composable
fun FindReward(
    find: ForestFind,
    reaction: HedgehogReaction,
    glyph: String,
    previousFinds: Int,
    speaking: Boolean,
    collected: Boolean,
    onListen: () -> Unit,
    onCollect: () -> Unit,
    nextLabel: String,
    nextEnabled: Boolean,
    onNext: () -> Unit,
    height: Dp,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val clock = remember(find) { Animatable(if (collected) 1f else 0f) }
    LaunchedEffect(collected, motion) {
        if (collected && clock.value < 1f) {
            if (motion) clock.animateTo(1f, tween(1460, easing = LinearEasing))
            else clock.snapTo(1f)
        }
    }
    val landed by remember(clock) { derivedStateOf { clock.value >= LAND } }
    val sprite = rememberFindArt().getValue(find)
    val color =
        when (find) {
            ForestFind.Firefly -> Color(0xFFA0FFE7)
            ForestFind.Leaf -> Color(0xFFFFAD6B)
            ForestFind.Lantern -> Color(0xFFFFDA74)
            ForestFind.Mushroom -> Color(0xFFE7BDFF)
            ForestFind.Apple -> Color(0xFFFF938B)
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LetterTile(glyph, limit = 60.dp, highlighted = true, onClick = onListen)
        Text(
            "Получилось!",
            color = ForestColors.Amber,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    Box(Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().height(height)) {
                Canvas(Modifier.matchParentSize()) {
                    val h = size.height
                    val at = Offset(center.x, h * .57f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(color.copy(alpha = .28f), Color.Transparent),
                            at,
                            h * .57f,
                        ),
                        h * .57f,
                        at,
                    )
                    drawOval(
                        Brush.radialGradient(
                            listOf(Color(0xFF68966B), Color.Transparent),
                            Offset(center.x, h * .9f),
                            size.width * .46f,
                        ),
                        Offset(size.width * .04f, h * .81f),
                        Size(size.width * .92f, h * .18f),
                    )
                    for (i in 0..15) {
                        val x =
                            center.x +
                                (if (i % 2 == 0) 1 else -1) * size.width * (.29f + i % 7 * .027f)
                        val y = h * (.15f + (i * 7 % 16) * .045f)
                        drawCircle(
                            color.copy(alpha = .44f),
                            h * (.004f + i % 3 * .002f),
                            Offset(x, y),
                        )
                    }
                }
                HedgehogGuide(
                    speaking,
                    onListen,
                    Modifier.fillMaxSize(),
                    reaction =
                        when {
                            landed -> reaction
                            collected -> HedgehogReaction.Watch
                            find == ForestFind.Apple -> HedgehogReaction.Run
                            find == ForestFind.Lantern -> HedgehogReaction.Lantern
                            else -> HedgehogReaction.Hop
                        },
                    actionLabel = "Ёжик, повтори звук",
                    finds = previousFinds or if (landed) find.mask else 0,
                    landing = find,
                    event = if (landed) 1 else 0,
                    showSoundBadge = false,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ForestFindButton(find, collected, onCollect)
                LanternButton(
                    nextLabel,
                    onNext,
                    Modifier.weight(1f),
                    enabled = nextEnabled,
                    trailing = LanternIcon.Play,
                )
            }
        }
        // Этот слой не перехватывает касания. Награду можно пропустить в любой момент.
        if (collected && motion)
            Canvas(Modifier.matchParentSize()) {
                val t = clock.value
                if (t >= 1f) return@Canvas
                val h = height.toPx()
                val width = minOf(size.width * .89f, h * .96f)
                val pose = find.pose(0f)
                val start = Offset(40.dp.toPx(), (size.height + h + 10.dp.toPx()) / 2)
                val end = Offset(center.x, h * .55f) + pose.at * width
                if (t < LAND) {
                    val u = t / LAND
                    fly(
                        sprite,
                        find,
                        color,
                        start,
                        end,
                        u * u * (3f - 2f * u),
                        width * pose.size,
                        pose.degrees,
                        h,
                    )
                } else {
                    burst(find, color, end, (t - LAND) / (1f - LAND), width)
                }
            }
    }
}

private fun DrawScope.fly(
    sprite: ImageBitmap,
    find: ForestFind,
    color: Color,
    start: Offset,
    end: Offset,
    t: Float,
    targetSize: Float,
    tilt: Float,
    height: Float,
) {
    fun point(u: Float): Offset {
        val arc = 4 * u * (1 - u)
        val sway =
            when (find) {
                ForestFind.Firefly -> sin(u * TURN) * .26f
                ForestFind.Leaf -> sin(u * TURN * 1.35f) * .16f
                ForestFind.Lantern -> -.13f
                else -> -.05f
            }
        val lift =
            when (find) {
                ForestFind.Lantern -> .14f
                ForestFind.Apple -> .46f
                ForestFind.Mushroom -> .44f
                else -> .39f
            }
        return start + (end - start) * u + Offset(sway, -lift) * height * arc
    }
    for (i in 1..10) {
        val tail = (t - i * .023f).coerceAtLeast(0f)
        val r = (11 - i) * .44.dp.toPx() * sin(PI * t).toFloat().coerceAtLeast(0f)
        drawCircle(color.copy(alpha = (11 - i) * .062f), r, point(tail))
    }
    val p = point(t)
    val angle =
        tilt * t +
            when (find) {
                ForestFind.Leaf -> 48f * sin(TURN * t * 1.5f)
                ForestFind.Apple -> 360f * t
                ForestFind.Firefly -> 36f * sin(t * TURN * 2)
                else -> 18f * sin(TURN * t)
            }
    val side = 55.dp.toPx() * (1 - t) + targetSize * t + sin(PI * t).toFloat() * 14.dp.toPx()
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = .85f), Color.Transparent), p, side * .86f),
        side * .86f,
        p,
    )
    // Тень приближается к предмету и сжимается в момент посадки.
    val shade = side * (.59f - .26f * sin(PI * t).toFloat())
    drawOval(
        Color(0x44182923),
        p + Offset(-shade, side * .44f + height * .09f * sin(PI * t).toFloat()),
        Size(shade * 2f, shade * .34f),
    )
    rotate(angle, p) { drawCharacter(sprite, p, Size(side, side)) }
}

private fun DrawScope.burst(find: ForestFind, color: Color, at: Offset, t: Float, width: Float) {
    val fade = (1 - t) * (1 - t)
    val radius = width * (.08f + .26f * (1 - fade))
    drawCircle(
        Brush.radialGradient(
            listOf(color.copy(alpha = .82f * fade), Color.Transparent),
            at,
            radius,
        ),
        radius,
        at,
    )
    if (find == ForestFind.Lantern || find == ForestFind.Firefly) {
        drawCircle(color.copy(alpha = fade * .7f), radius, at, style = Stroke(2.dp.toPx()))
    }
    repeat(14) { i ->
        val angle = (i + .2f) * TURN / 14
        val speed = .65f + (i % 3) * .23f
        val offset = Offset(cos(angle), sin(angle)) * radius * speed
        val p = at + offset + Offset(0f, width * (.16f * t * t - .07f * t))
        val r = width * (.014f + i % 4 * .006f) * (1 - t)
        val tint = (if (i % 3 == 0) Color(0xFFFFF5CE) else color).copy(alpha = 1 - t * t)
        if (p.y < r || p.y + r > size.height - 84.dp.toPx()) return@repeat
        rotate(i * 23f + t * 160f, p) {
            when {
                find == ForestFind.Leaf ->
                    drawOval(tint, p - Offset(r * .6f, r * 1.45f), Size(1.2f * r, 2.9f * r))
                find == ForestFind.Apple && i % 3 == 0 -> {
                    drawCircle(tint, r * .66f, p - Offset(.48f * r, 0f))
                    drawCircle(tint, r * .66f, p + Offset(.48f * r, 0f))
                    drawPath(
                        Path().apply {
                            moveTo(p.x - r, p.y + r * .4f)
                            lineTo(p.x + r, p.y + r * .4f)
                            lineTo(p.x, p.y + r * 1.6f)
                            close()
                        },
                        tint,
                    )
                }
                find == ForestFind.Mushroom || i % 2 == 0 -> drawCircle(tint, r, p)
                else -> {
                    drawLine(tint, p - Offset(r, 0f), p + Offset(r, 0f), r * .5f, StrokeCap.Round)
                    drawLine(tint, p - Offset(0f, r), p + Offset(0f, r), r * .5f, StrokeCap.Round)
                }
            }
        }
    }
}
