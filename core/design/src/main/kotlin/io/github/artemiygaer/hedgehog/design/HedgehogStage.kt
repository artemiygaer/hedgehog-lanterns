package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val TURN = (2 * PI).toFloat()

enum class HedgehogReaction { Hop, Wave, Wink, Fireflies, Leaf, Lantern, Guide, Run, Apple, Mushroom }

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
) {
    var taps by remember(reaction, event) { mutableIntStateOf(0) }
    var focus by remember { mutableStateOf(Offset.Zero) }
    val action = if (taps > 0) gesture else reaction
    val actionTime = remember(action, event, taps) { Animatable(0f) }
    val motion = ValueAnimator.areAnimatorsEnabled()
    LaunchedEffect(actionTime, motion) {
        if (action != null && motion) {
            actionTime.animateTo(1f, tween(if (action == HedgehogReaction.Run) 1650 else 1260, easing = LinearEasing))
        }
    }
    val clock = if (motion) rememberInfiniteTransition(label = "hedgehog idle").animateFloat(
        0f, 20f, infiniteRepeatable(tween(20_000, easing = LinearEasing)), label = "forest time",
    ) else null

    Box(
        modifier.semantics { contentDescription = actionLabel }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val tap = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    focus = Offset(2f * tap.position.x / size.width - 1f, 1f - 2f * tap.position.y / size.height)
                }
            }
            .clickable(role = Role.Button) {
                taps++
                onTap()
            },
    ) {
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            val time = clock?.value ?: 0f
            val phase = if (motion) actionTime.value else 0.4f
            val energy = if (action != null && phase < 1f) sin(phase * PI).toFloat() else 0f
            val run = if (action == HedgehogReaction.Run) sin(phase * TURN) * energy else 0f
            val stride = if (action == HedgehogReaction.Run) sin(phase * TURN * 5f) * energy else 0f
            val orbit = ForestFind.Firefly.inCollection(finds) || action == HedgehogReaction.Fireflies && energy > 0f
            val fly = orbitPoint(time, 0)
            val gaze = when {
                taps > 0 && energy > 0f -> focus
                orbit -> Offset(fly.x * 0.58f, fly.y * 0.56f)
                run != 0f -> Offset(cos(phase * TURN), 0.10f)
                else -> Offset(sin(time * TURN / 5f) * 0.30f, -0.15f)
            }
            val wave = when (action) {
                HedgehogReaction.Wave -> energy * (0.72f + 0.25f * sin(phase * TURN * 3f))
                HedgehogReaction.Hop -> energy * 0.74f
                HedgehogReaction.Lantern -> energy * 0.57f
                else -> 0f
            }
            val jump = when (action) {
                HedgehogReaction.Hop, HedgehogReaction.Mushroom -> energy * abs(sin(phase * TURN)) * 0.42f
                HedgehogReaction.Run -> abs(stride) * 0.11f
                else -> 0f
            }
            val turn = when (action) {
                HedgehogReaction.Run -> -0.24f - cos(phase * TURN) * energy * 0.52f
                HedgehogReaction.Apple, HedgehogReaction.Leaf -> -0.24f + sin(phase * TURN) * energy * 0.66f
                else -> -0.24f - gaze.x * 0.30f
            }
            val blink = if (!motion) 1f else ((abs(time % 3.8f - 2.8f) - 0.023f) / 0.095f).coerceIn(0.06f, 1f)
            val delighted = action != null && action != HedgehogReaction.Guide && energy > 0.16f
            val mouth = when {
                speaking && motion -> 0.20f + 0.65f * abs(sin(time * TURN * 2.8f))
                speaking -> 0.55f
                delighted -> energy * 0.86f
                else -> 0f
            }
            val pose = HedgehogPose(
                turn, run, jump, stride, wave,
                if (action == HedgehogReaction.Guide) energy * 0.9f else energy * 0.07f,
                gaze.x, gaze.y, blink, action == HedgehogReaction.Wink && phase in 0.27f..0.60f,
                mouth, delighted,
            )
            val unit = minOf(size.width / 3.7f, size.height / 2.66f)
            val body = Offset(center.x + pose.travel * size.width * 0.25f, size.height * 0.58f)
            val ground = body + Offset(0.04f * unit, 0.91f * unit)
            val shadow = Size(unit * (1.80f - jump * 0.56f), unit * 0.30f)
            drawOval(
                Brush.radialGradient(listOf(Color(0xB4152223), Color.Transparent), ground, shadow.width * 0.47f),
                ground - Offset(shadow.width / 2f, shadow.height / 2f), shadow,
            )
            val camera = HedgehogCamera(
                body - Offset(0f, (pose.hop + sin(time * TURN / 3.3f) * 0.023f) * unit), unit, pose.turn,
            )
            if (orbit) drawOrbit(camera, time, near = false)
            drawHedgehogModel(camera, pose, finds, ForestFind.Lantern.inCollection(finds))
            if (orbit) drawOrbit(camera, time, near = true)
            if (delighted) drawCelebration(camera, action, phase, energy)
            if (action == HedgehogReaction.Guide && energy > 0f) {
                val tip = ground + Offset(-unit * 0.5f, unit * 0.1f)
                val tint = ForestColors.Amber.copy(alpha = energy)
                val wing = unit * 0.13f
                drawLine(tint, tip - Offset(wing, wing), tip, 2.dp.toPx(), StrokeCap.Round)
                drawLine(tint, tip + Offset(wing, -wing), tip, 2.dp.toPx(), StrokeCap.Round)
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(27.dp).background(ForestColors.Pine, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            DrawIcon(LanternIcon.Sound, if (speaking) ForestColors.Amber else ForestColors.Cream, Modifier.size(15.dp))
        }
    }
}

private fun DrawScope.drawCelebration(
    camera: HedgehogCamera,
    action: HedgehogReaction?,
    phase: Float,
    energy: Float,
) {
    val colors = when (action) {
        HedgehogReaction.Apple -> listOf(ForestColors.Peach, ForestColors.Berry, ForestColors.Amber)
        HedgehogReaction.Leaf, HedgehogReaction.Mushroom -> listOf(ForestColors.Mint, ForestColors.Leaf, ForestColors.Peach)
        else -> listOf(ForestColors.Cream, ForestColors.Amber, Color(0xFF92EED2))
    }
    val unit = camera.vector(Point3(1f, 0f, 0f)).getDistance()
    repeat(10) { index ->
        val angle = index * TURN / 10f + phase * 1.48f
        val distance = 0.75f + phase * 0.56f
        val p = camera.project(Point3(cos(angle) * distance, 0.32f + sin(angle) * distance * 0.70f, 0.3f))
        val length = unit * (0.031f + index % 3 * 0.016f + energy * 0.021f)
        val tint = colors[index % colors.size].copy(alpha = energy * 0.94f)
        drawCircle(tint.copy(alpha = energy * 0.26f), length * 1.8f, p)
        drawLine(tint, p - Offset(length, 0f), p + Offset(length, 0f), length * 0.33f, StrokeCap.Round)
        drawLine(tint, p - Offset(0f, length), p + Offset(0f, length), length * 0.33f, StrokeCap.Round)
    }
}
