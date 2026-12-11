package io.github.artemiygaer.hedgehog.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val MintLight = Color(0xFFA8FFE4)
private val PaleViolet = Color(0xFFE2C9FF)

@Composable
internal fun rememberFindArt(): Map<ForestFind, ImageBitmap> {
    val images = ForestFind.entries.map { ImageBitmap.imageResource(it.sprite) }
    return remember(images) { ForestFind.entries.zip(images).toMap() }
}

internal fun DrawScope.drawCarriedFinds(
    art: Map<ForestFind, ImageBitmap>,
    hedgehog: ImageBitmap,
    center: Offset,
    frame: Size,
    facing: Float,
    finds: Int,
) {
    val width = frame.width
    val turn = when {
        facing >= 0.64f -> 1f
        facing >= 0.23f -> 0.5f
        else -> 0f
    }

    fun pinned(find: ForestFind, offset: Offset, scale: Float, tilt: Float) {
        if (!find.inCollection(finds)) return
        val at = center + offset * width
        val side = width * scale
        val contact = at + Offset(0.018f, 0.255f) * side
        val shadow = Size(side * 0.91f, side * 0.50f)
        drawOval(
            Brush.radialGradient(listOf(Color(0xBB281508), Color.Transparent), contact, shadow.width * 0.48f),
            contact - Offset(shadow.width / 2f, shadow.height * 0.43f),
            shadow,
        )
        rotate(tilt, at) {
            drawCharacter(art.getValue(find), at, Size(side, side))
        }

        // Берём передние иголки из того же кадра, чтобы сохранить их свет и фактуру.
        val edge = Path().apply {
            moveTo(contact.x - side * 0.55f, contact.y + side * 0.03f)
            for (index in 0..5) {
                val x = contact.x - side * 0.43f + index * side * 0.165f
                val tip = if (index % 2 == 0) -0.10f else -0.19f
                lineTo(x, contact.y + side * tip)
                lineTo(x + side * 0.11f, contact.y + side * 0.07f)
            }
            lineTo(contact.x + side * 0.58f, contact.y + side * 0.38f)
            lineTo(contact.x - side * 0.55f, contact.y + side * 0.38f)
            close()
        }
        clipPath(edge) {
            drawCharacter(hedgehog, center, frame)
        }
    }

    pinned(ForestFind.Mushroom, Offset(-0.075f + turn * 0.17f, -0.30f), 0.25f, -12f + turn * 16f)
    pinned(ForestFind.Apple, Offset(-0.26f + turn * 0.065f, -0.255f - turn * 0.045f), 0.246f, -14f)
    pinned(ForestFind.Leaf, Offset(-0.35f + turn * 0.042f, -0.125f - turn * 0.018f), 0.243f, -43f)
    if (ForestFind.Lantern.inCollection(finds)) {
        val lantern = center + Offset(width * 0.37f, width * 0.26f)
        val radius = width * 0.14f
        drawCircle(
            Brush.radialGradient(listOf(Color(0xCAFFC472), Color.Transparent), lantern, radius),
            radius, lantern,
        )
        rotate(7f, lantern) {
            drawCharacter(art.getValue(ForestFind.Lantern), lantern, Size(width * 0.25f, width * 0.25f))
        }
    }
}

internal fun orbitPoint(time: Float, index: Int): Offset {
    val angle = time * (0.91f + index * 0.083f) + index * TURN / 4f
    val x = cos(angle)
    return Offset(x * (0.53f + index * 0.025f), -0.20f - (1f - abs(x)) * 0.34f + sin(angle) * 0.035f)
}

internal fun DrawScope.drawOrbit(firefly: ImageBitmap, origin: Offset, width: Float, time: Float) {
    repeat(4) { index ->
        val point = orbitPoint(time, index)
        val light = 0.65f + 0.33f * sin(time * 3.2f + index)
        val radius = (width * (0.080f + light * 0.032f)).coerceAtMost(size.minDimension * 0.22f)
        val at = insideStage(origin + point * width, radius * 0.57f)
        val tint = if (index % 2 == 0) MintLight else ForestColors.Cream
        drawCircle(
            Brush.radialGradient(
                0f to tint.copy(alpha = light * 0.69f),
                0.40f to tint.copy(alpha = light * 0.35f),
                1f to Color.Transparent,
                center = at, radius = radius,
            ),
            radius, at,
        )
        val body = width * 0.145f
        rotate(point.x * 47f, at) { drawCharacter(firefly, at, Size(body, body)) }
    }
}

internal fun DrawScope.drawCharacter(bitmap: ImageBitmap, center: Offset, frame: Size) {
    drawImage(
        bitmap,
        dstOffset = IntOffset(
            (center.x - frame.width / 2f).roundToInt(), (center.y - frame.height / 2f).roundToInt(),
        ),
        dstSize = IntSize(frame.width.roundToInt().coerceAtLeast(1), frame.height.roundToInt().coerceAtLeast(1)),
    )
}

internal fun DrawScope.drawCelebration(
    center: Offset,
    width: Float,
    action: HedgehogReaction?,
    phase: Float,
    energy: Float,
) {
    val accent = when (action) {
        HedgehogReaction.Apple, HedgehogReaction.Mushroom -> PaleViolet
        HedgehogReaction.Lantern -> ForestColors.Amber
        else -> MintLight
    }
    repeat(9) { index ->
        val angle = ((index + 0.4f) / 8.8f * PI).toFloat()
        val radius = width * (0.56f + phase * 0.072f)
        val p = insideStage(center + Offset(cos(angle) * radius, -sin(angle) * radius * 0.94f), width * 0.062f)
        val length = width * (0.022f + index % 3 * 0.007f + energy * 0.008f)
        val tint = (if (index % 3 == 0) Color.White else accent).copy(alpha = energy * 0.95f)
        drawCircle(Color(0xFF103735).copy(alpha = energy * 0.61f), length * 1.9f, p)
        drawCircle(tint.copy(alpha = energy * 0.27f), length * 1.75f, p)
        drawLine(tint, p - Offset(length, 0f), p + Offset(length, 0f), length * 0.37f, StrokeCap.Round)
        drawLine(tint, p - Offset(0f, length), p + Offset(0f, length), length * 0.37f, StrokeCap.Round)
    }
}

private fun DrawScope.insideStage(point: Offset, padding: Float): Offset =
    Offset(point.x.coerceIn(padding, size.width - padding), point.y.coerceIn(padding, size.height - padding))
