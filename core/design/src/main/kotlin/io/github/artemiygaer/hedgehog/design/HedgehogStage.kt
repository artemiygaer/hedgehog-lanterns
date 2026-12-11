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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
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
    val facing = animateFloatAsState(
        if (taps > 0 || action == HedgehogReaction.Wave || action == HedgehogReaction.Wink) 1f else 0f,
        if (motion) tween(450) else snap(), label = "hedgehog facing player",
    )
    val side = rememberHedgehogSprite(HedgehogView.Side)
    val turning = rememberHedgehogSprite(HedgehogView.Turning)
    val front = rememberHedgehogSprite(HedgehogView.Front)
    val blinkFrame = rememberHedgehogSprite(HedgehogView.Side, R.drawable.hedgehog_blink)
    val talkFrame = rememberHedgehogSprite(HedgehogView.Side, R.drawable.hedgehog_talk)
    val waveFrame = rememberHedgehogSprite(HedgehogView.Side, R.drawable.hedgehog_wave)
    val runFrame = rememberHedgehogSprite(HedgehogView.Side, R.drawable.hedgehog_run)
    val frontTalk = rememberHedgehogSprite(HedgehogView.Front, R.drawable.hedgehog_front_talk)
    val frontWave = rememberHedgehogSprite(HedgehogView.Front, R.drawable.hedgehog_front_wave)
    val findArt = rememberFindArt()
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
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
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
                orbit -> Offset(fly.x, -fly.y)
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
            val lean = when (action) {
                HedgehogReaction.Run -> -stride * 4f
                HedgehogReaction.Apple, HedgehogReaction.Leaf -> sin(phase * TURN) * energy * 8f
                else -> gaze.x * 2.5f
            }
            val blink = if (motion) (1f - abs(time % 3.8f - 2.8f) / 0.13f).coerceIn(0f, 1f) else 0f
            val delighted = action != null && action != HedgehogReaction.Guide && energy > 0.16f
            val mouth = when {
                speaking && motion -> 0.20f + 0.65f * abs(sin(time * TURN * 2.8f))
                speaking -> 0.55f
                delighted -> energy * 0.86f
                else -> 0f
            }
            val pose = HedgehogMotion(
                gaze = gaze,
                blink = blink,
                wink = action == HedgehogReaction.Wink && phase in 0.27f..0.60f,
                mouth = mouth,
                wave = if (action == HedgehogReaction.Guide) energy * 0.73f else wave,
                stride = stride,
            )
            val width = minOf(size.width * 0.89f, size.height * 1.12f)
            val height = width * (600f / 720f)
            val body = Offset(center.x + run * (size.width - width * 0.82f) * 0.5f, size.height * 0.55f)
            val ground = body + Offset(0f, height * 0.47f)
            val shadow = Size(width * (0.65f - jump * 0.27f), height * 0.19f)
            drawOval(
                Brush.radialGradient(listOf(Color(0xB4152223), Color.Transparent), ground, shadow.width * 0.47f),
                ground - Offset(shadow.width / 2f, shadow.height / 2f), shadow,
            )
            val moving = body - Offset(0f, (jump + sin(time * TURN / 3.3f) * 0.023f) * height * 0.55f)
            if (orbit) drawOrbit(findArt.getValue(ForestFind.Firefly), moving, width, time, near = false)
            val angle = facing.value
            val blend = if (angle < 0.5f) ((angle - 0.19f) / 0.24f).coerceIn(0f, 1f)
                else ((angle - 0.59f) / 0.23f).coerceIn(0f, 1f)
            val sidePose = when {
                action == HedgehogReaction.Run && abs(stride) > 0.20f -> runFrame
                wave > 0.56f -> waveFrame
                blink > 0.76f -> blinkFrame
                mouth > 0.55f -> talkFrame
                else -> side
            }
            val frontPose = when {
                wave > 0.58f -> frontWave
                mouth > 0.54f -> frontTalk
                else -> front
            }
            val earlier = if (angle < 0.5f) sidePose else turning
            val later = if (angle < 0.5f) turning else frontPose
            val direction = if (action == HedgehogReaction.Run && energy > 0.12f && cos(phase * TURN) < -0.23f) -1f else 1f
            rotate(lean, moving) {
                scale(direction, 1f, moving) {
                    if (blend < 1f) with(earlier) { draw(moving, Size(width, height), pose, 1f - blend) }
                    if (blend > 0f) with(later) { draw(moving, Size(width, height), pose, blend) }
                    drawCarriedFinds(findArt, moving, width, angle, finds)
                }
            }
            if (orbit) drawOrbit(findArt.getValue(ForestFind.Firefly), moving, width, time, near = true)
            if (delighted) drawCelebration(moving, width, action, phase, energy)
            if (action == HedgehogReaction.Guide && energy > 0f) {
                val tip = ground + Offset(-width * 0.15f, width * 0.03f)
                val tint = ForestColors.Amber.copy(alpha = energy)
                val wing = width * 0.043f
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

@Composable
private fun rememberHedgehogSprite(view: HedgehogView, drawable: Int = view.sprite): HedgehogSprite {
    val texture = ImageBitmap.imageResource(drawable)
    return remember(texture, view) { HedgehogSprite(view, texture.asAndroidBitmap()) }
}

@Composable
private fun rememberFindArt(): Map<ForestFind, ImageBitmap> {
    val firefly = ImageBitmap.imageResource(ForestFind.Firefly.sprite)
    val leaf = ImageBitmap.imageResource(ForestFind.Leaf.sprite)
    val lantern = ImageBitmap.imageResource(ForestFind.Lantern.sprite)
    val mushroom = ImageBitmap.imageResource(ForestFind.Mushroom.sprite)
    val apple = ImageBitmap.imageResource(ForestFind.Apple.sprite)
    return remember(firefly, leaf, lantern, mushroom, apple) {
        mapOf(ForestFind.Firefly to firefly, ForestFind.Leaf to leaf, ForestFind.Lantern to lantern,
            ForestFind.Mushroom to mushroom, ForestFind.Apple to apple)
    }
}

private fun DrawScope.drawCarriedFinds(
    art: Map<ForestFind, ImageBitmap>,
    center: Offset,
    width: Float,
    facing: Float,
    finds: Int,
) {
    fun prop(find: ForestFind, offset: Offset, scale: Float, turn: Float) {
        if (!find.inCollection(finds)) return
        val at = center + offset * width
        rotate(turn, at) { drawSprite(art.getValue(find), at, width * scale) }
    }
    prop(ForestFind.Leaf, Offset(-0.31f + 0.05f * facing, -0.12f), 0.30f, -39f)
    prop(ForestFind.Mushroom, Offset(-0.08f + 0.15f * facing, -0.26f), 0.25f, -13f)
    prop(ForestFind.Apple, Offset(-0.22f, -0.24f), 0.25f, -17f)
    if (ForestFind.Lantern.inCollection(finds)) {
        val lantern = center + Offset(width * 0.36f, width * 0.23f)
        val radius = width * 0.17f
        drawCircle(Brush.radialGradient(listOf(Color(0xAAFFD080), Color.Transparent), lantern, radius), radius, lantern)
        prop(ForestFind.Lantern, Offset(0.36f, 0.23f), 0.26f, 7f)
    }
}

private fun orbitPoint(time: Float, index: Int): Offset {
    val angle = time * (0.93f + index * 0.045f) + index * TURN / 5f
    return Offset(cos(angle) * (0.50f + index * 0.026f), -0.14f + sin(angle * 2f + index) * 0.15f)
}

private fun DrawScope.drawOrbit(firefly: ImageBitmap, origin: Offset, width: Float, time: Float, near: Boolean) {
    repeat(5) { index ->
        val angle = time * (0.93f + index * 0.045f) + index * TURN / 5f
        if ((sin(angle) >= 0f) == near) {
            val at = origin + orbitPoint(time, index) * width
            val light = 0.57f + 0.42f * sin(time * 3.4f + index)
            val radius = width * (0.066f + light * 0.031f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFC45C).copy(alpha = light * 0.83f), Color.Transparent), at, radius),
                radius, at,
            )
            rotate(35f * sin(angle), at) { drawSprite(firefly, at, width * 0.113f) }
        }
    }
}

private fun DrawScope.drawSprite(bitmap: ImageBitmap, center: Offset, side: Float) {
    val length = side.roundToInt().coerceAtLeast(1)
    drawImage(
        bitmap,
        dstOffset = IntOffset((center.x - length / 2f).roundToInt(), (center.y - length / 2f).roundToInt()),
        dstSize = IntSize(length, length),
    )
}

private fun DrawScope.drawCelebration(
    center: Offset,
    width: Float,
    action: HedgehogReaction?,
    phase: Float,
    energy: Float,
) {
    val colors = when (action) {
        HedgehogReaction.Apple -> listOf(ForestColors.Peach, ForestColors.Berry, ForestColors.Amber)
        HedgehogReaction.Leaf, HedgehogReaction.Mushroom -> listOf(ForestColors.Mint, ForestColors.Leaf, ForestColors.Peach)
        else -> listOf(ForestColors.Cream, ForestColors.Amber, Color(0xFF92EED2))
    }
    val unit = width * 0.37f
    repeat(10) { index ->
        val angle = index * TURN / 10f + phase * 1.48f
        val distance = 0.75f + phase * 0.56f
        val p = center + Offset(cos(angle) * distance, -0.32f - sin(angle) * distance * 0.70f) * unit
        val length = unit * (0.031f + index % 3 * 0.016f + energy * 0.021f)
        val tint = colors[index % colors.size].copy(alpha = energy * 0.94f)
        drawCircle(tint.copy(alpha = energy * 0.26f), length * 1.8f, p)
        drawLine(tint, p - Offset(length, 0f), p + Offset(length, 0f), length * 0.33f, StrokeCap.Round)
        drawLine(tint, p - Offset(0f, length), p + Offset(0f, length), length * 0.33f, StrokeCap.Round)
    }
}
