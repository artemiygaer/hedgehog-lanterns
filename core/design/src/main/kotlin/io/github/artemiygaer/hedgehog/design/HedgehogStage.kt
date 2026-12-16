package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal const val TURN = (2 * PI).toFloat()

enum class HedgehogReaction {
    Hop, Wave, Wink, Fireflies, Leaf, Lantern, Guide, Run, Walk, Watch, Apple, Mushroom,
    Sad, Clap, Joy, Triumph,
}

private enum class HedgehogFrame(val drawable: Int, val extra: Boolean = false) {
    Side(R.drawable.hedgehog_side), Blink(R.drawable.hedgehog_blink),
    Wave(R.drawable.hedgehog_wave), Run(R.drawable.hedgehog_run), Turning(R.drawable.hedgehog_turning),
    Front(R.drawable.hedgehog_front),
    FrontWave(R.drawable.hedgehog_front_wave), FrontBlink(R.drawable.hedgehog_front_blink),
    LookLeft(R.drawable.hedgehog_look_left), LookRight(R.drawable.hedgehog_look_right), Wink(R.drawable.hedgehog_wink),
    Sad(R.drawable.hedgehog_sad, true), Delight(R.drawable.hedgehog_delight, true),
    Champion(R.drawable.hedgehog_champion, true),
}

@Composable
fun HedgehogGuide(
    speaking: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    reaction: HedgehogReaction? = null,
    gesture: HedgehogReaction = HedgehogReaction.Wave,
    actionLabel: String = "Позвать ёжика",
    finds: Int = 0,
    event: Int = 0,
    showSoundBadge: Boolean = true,
    landing: ForestFind? = null,
    preloadExpressions: Boolean = false,
) {
    var taps by remember(reaction, event) { mutableIntStateOf(0) }
    val action = if (taps > 0) gesture else reaction
    val articulation = LocalMouthOpening.current
    val expression = when (action) {
        HedgehogReaction.Sad -> HedgehogFrame.Sad
        HedgehogReaction.Clap, HedgehogReaction.Joy -> HedgehogFrame.Delight
        HedgehogReaction.Triumph -> HedgehogFrame.Champion
        else -> null
    }
    val actionTime = remember(action, event, taps) { Animatable(0f) }
    val motion = ValueAnimator.areAnimatorsEnabled()
    val facing = animateFloatAsState(
        when {
            expression != null || taps > 0 || action == HedgehogReaction.Wave || action == HedgehogReaction.Wink -> 1f
            action == HedgehogReaction.Fireflies -> 0.44f
            else -> 0f
        },
        if (motion) tween(325) else snap(),
        label = "hedgehog facing player",
    )
    val looksAtPlayer by remember(facing) { derivedStateOf { facing.value >= 0.64f } }
    // В прогулке декодируем все позы при знакомстве, чтобы не задерживать первый прыжок.
    val frames = HedgehogFrame.entries
        .filter { preloadExpressions || !it.extra || it == expression }
        .associateWith { ImageBitmap.imageResource(it.drawable) }
    val findArt = rememberFindArt()
    LaunchedEffect(actionTime, motion) {
        if (action != null && motion) {
            val duration = when (action) {
                HedgehogReaction.Run -> 1650
                HedgehogReaction.Walk -> 780
                HedgehogReaction.Watch -> 650
                HedgehogReaction.Sad -> 980
                HedgehogReaction.Joy, HedgehogReaction.Triumph -> 1760
                else -> 1260
            }
            actionTime.animateTo(1f, tween(duration, easing = LinearEasing))
        }
    }
    val clock = if (motion) rememberInfiniteTransition(label = "hedgehog idle").animateFloat(
        0f, 198f, infiniteRepeatable(tween(198_000, easing = LinearEasing)), label = "forest time",
    ) else null

    Box(
        modifier.semantics {
            contentDescription = if (taps > 0 && looksAtPlayer) "$actionLabel. Ёжик смотрит на тебя" else actionLabel
        }.clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = actionLabel) {
            taps++
            onTap()
        },
    ) {
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            val time = clock?.value ?: 0f
            val phase = if (motion) actionTime.value else 0.4f
            val energy = if (action != null && phase < 1f) sin(phase * PI).toFloat() else 0f
            val run = if (action == HedgehogReaction.Run) sin(phase * TURN) * energy else 0f
            val stride = when (action) {
                HedgehogReaction.Run -> sin(phase * TURN * 5f) * energy
                HedgehogReaction.Walk -> sin(phase * TURN * 2f) * energy
                else -> 0f
            }
            val orbit = ForestFind.Firefly.inCollection(finds) || action == HedgehogReaction.Fireflies && energy > 0f
            val watching = action == HedgehogReaction.Watch
            val look = when {
                watching && landing == ForestFind.Lantern -> phase * 2f - 1f
                watching -> -.5f
                orbit && !(taps > 0 && (energy > 0f || speaking)) -> orbitPoint(time, 0).x
                else -> 0f
            }
            val wave = when (action) {
                HedgehogReaction.Wave -> energy * .90f
                HedgehogReaction.Guide, HedgehogReaction.Hop -> energy * 0.77f
                HedgehogReaction.Lantern -> energy * 0.63f
                else -> 0f
            }
            val hop = when (action) {
                HedgehogReaction.Clap -> .10f * abs(sin(phase * TURN * 2f)) * energy
                HedgehogReaction.Joy, HedgehogReaction.Triumph -> {
                    // Два прыжка по параболе с меньшим вторым отскоком.
                    val u = ((phase - .12f) / .40f).coerceIn(0f,2f)
                    val p = u % 1f
                    (if (u < 1f) .32f else .17f) * 4f * p * (1f - p)
                }
                HedgehogReaction.Hop, HedgehogReaction.Mushroom -> energy * abs(sin(phase * TURN)) * 0.36f
                HedgehogReaction.Run -> abs(stride) * 0.10f
                HedgehogReaction.Walk -> abs(stride) * 0.18f
                else -> 0f
            }
            val angle = if (watching) energy else facing.value
            val lean = when (action) {
                HedgehogReaction.Sad -> -5f * energy
                HedgehogReaction.Clap -> 4f * energy * sin(phase * TURN * 3f)
                HedgehogReaction.Joy, HedgehogReaction.Triumph -> 9f * energy * sin(phase * TURN * 2f)
                HedgehogReaction.Run, HedgehogReaction.Walk -> -stride * 4f
                HedgehogReaction.Apple, HedgehogReaction.Leaf -> sin(phase * TURN) * energy * 7f
                else -> (if (speaking) 0f else look * 2.5f) + sin(angle * PI).toFloat() * 3f
            }
            val blink = motion && abs(time % 3.8f - 2.8f) < 0.070f
            val delighted = action != null && !watching && action != HedgehogReaction.Guide &&
                action != HedgehogReaction.Sad && energy > .01f
            val mouth = when {
                !motion -> 0f
                speaking -> articulation()
                delighted && action != HedgehogReaction.Walk -> (energy * 2f - 1f).coerceAtLeast(0f)
                else -> 0f
            }
            val face = when {
                angle >= 0.64f -> when {
                    action == HedgehogReaction.Wink && phase in 0.26f..0.64f -> HedgehogFrame.Wink
                    wave > 0.47f -> HedgehogFrame.FrontWave
                    speaking -> HedgehogFrame.Front
                    look < -0.29f -> HedgehogFrame.LookLeft
                    look > 0.29f -> HedgehogFrame.LookRight
                    else -> HedgehogFrame.Front
                }
                angle >= 0.23f -> HedgehogFrame.Turning
                abs(stride) > 0.19f -> HedgehogFrame.Run
                wave > 0.47f -> HedgehogFrame.Wave
                else -> HedgehogFrame.Side
            }
            val width = minOf(size.width * 0.89f, size.height * (if (landing != null) .96f else 1.10f))
            if (width <= 0f) return@Canvas
            val height = width * (600f / 720f)
            val body = Offset(center.x + run * (size.width - width * 0.82f) * 0.5f, size.height * 0.55f)
            val ground = body + Offset(0f, height * 0.47f)
            val shadow = Size(width * (0.65f - hop * 0.27f), height * 0.17f)
            drawOval(
                Brush.radialGradient(listOf(Color(0xA6132425), Color.Transparent), ground, shadow.width * 0.46f),
                ground - Offset(shadow.width / 2f, shadow.height / 2f), shadow,
            )
            val moving = body - Offset(0f, hop * height * 0.55f)
            val direction = if (action == HedgehogReaction.Run && energy > 0.12f && cos(phase * TURN) < -0.23f) -1f else 1f
            rotate(lean, moving) {
                scale(direction, 1f, moving) {
                    val frame = Size(width, height)
                    val pose = if (expression != null && angle >= .64f) expression else face
                    val hedgehog = frames.getValue(pose)
                    // При взмахе лапой и шаге держим нос и линию земли на том же уровне.
                    val extended = pose == HedgehogFrame.Run || pose == HedgehogFrame.Wave
                    val origin = if (extended) moving - Offset(0f,height*.016f) else moving
                    val bounds = if (extended) Size(width*1.10f,height*1.04f) else frame
                    drawCharacter(hedgehog, origin, bounds)
                    // При моргании заменяем только два небольших участка вокруг глаз.
                    if (blink && (pose == HedgehogFrame.Side || pose == HedgehogFrame.Front)) {
                        val front = pose == HedgehogFrame.Front
                        val k = width / 720f
                        val eyes = Path().apply {
                            if (front) {
                                for (x in listOf(-69f,73f)) addOval(Rect(moving+Offset(x,-21f)*k, 36f*k))
                            } else {
                                addOval(Rect(moving+Offset(132f,-12f)*k, 34f*k))
                                addOval(Rect(moving+Offset(252f,-55f)*k, 26f*k))
                            }
                        }
                        clipPath(eyes) {
                            if (front) drawCharacter(frames.getValue(HedgehogFrame.FrontBlink),
                                moving-Offset(0f,4f*k), Size(width*1.04f,height*1.03f))
                            else drawCharacter(frames.getValue(HedgehogFrame.Blink),
                                moving-Offset(0f,17f*k), Size(width*1.12f,height*1.09f))
                        }
                    }
                    if (mouth > .02f) {
                        val k = width / 720f
                        when (pose) {
                            HedgehogFrame.Side -> drawSpeakingMouth(moving, width, false, mouth)
                            HedgehogFrame.Front, HedgehogFrame.Wink ->
                                drawSpeakingMouth(moving, width, true, mouth)
                            HedgehogFrame.FrontWave ->
                                drawSpeakingMouth(moving-Offset(0f,8f*k),width,true,mouth)
                            HedgehogFrame.Run, HedgehogFrame.Wave ->
                                drawSpeakingMouth(origin-Offset(5f,5f)*k,width,false,mouth)
                            HedgehogFrame.Sad -> drawSpeakingMouth(moving, width, true, mouth, sad=true)
                            HedgehogFrame.Delight, HedgehogFrame.Champion ->
                                if (speaking) drawCheerfulSpeech(moving,width,mouth,pose==HedgehogFrame.Champion)
                            else -> Unit
                        }
                    }
                    drawCarriedFinds(findArt, hedgehog, moving, frame, angle, finds,
                        landing.takeIf { motion && taps == 0 }, phase)
                    if (action == HedgehogReaction.Triumph && angle >= .64f) {
                        drawVictoryCrown(moving, width)
                    }
                }
            }
            if (orbit) drawOrbit(findArt.getValue(ForestFind.Firefly), moving, width, time)
            if (delighted && action != HedgehogReaction.Walk) drawCelebration(moving, width, action, phase, energy)
            if (action == HedgehogReaction.Guide && energy > 0f) {
                val tip = ground + Offset(-width * 0.16f, width * 0.03f)
                val tint = ForestColors.Amber.copy(alpha = energy)
                val wing = width * 0.043f
                drawLine(tint, tip - Offset(wing, wing), tip, 2.dp.toPx(), StrokeCap.Round)
                drawLine(tint, tip + Offset(wing, -wing), tip, 2.dp.toPx(), StrokeCap.Round)
            }
        }
        if (showSoundBadge) Box(
            Modifier.align(Alignment.TopEnd).size(27.dp).background(ForestColors.Pine, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            DrawIcon(LanternIcon.Sound, if (speaking) ForestColors.Amber else ForestColors.Cream, Modifier.size(15.dp))
        }
    }
}
