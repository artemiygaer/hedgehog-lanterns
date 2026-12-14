package io.github.artemiygaer.hedgehog.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Доли ширины кадра. Полёт и поза на иголках используют одну точку посадки.
internal data class FindPose(val at: Offset, val size: Float, val degrees: Float)

internal fun ForestFind.pose(turn: Float) = when (this) {
    ForestFind.Mushroom -> FindPose(Offset(-.075f + turn * .17f, -.30f), .25f, -12f + turn * 16f)
    ForestFind.Apple -> FindPose(Offset(-.26f + turn * .065f, -.255f - turn * .045f), .246f, -14f)
    ForestFind.Leaf -> FindPose(Offset(-.35f + turn * .042f, -.125f - turn * .018f), .243f, -43f)
    ForestFind.Lantern -> FindPose(Offset(.37f, .26f), .25f, 7f)
    ForestFind.Firefly -> FindPose(Offset(-.48f, -.25f), .15f, 0f)
}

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
    landing: ForestFind?,
    phase: Float,
) {
    val width = frame.width
    val turn = when {
        facing >= 0.64f -> 1f
        facing >= 0.23f -> 0.5f
        else -> 0f
    }

    fun pinned(find: ForestFind) {
        if (!find.inCollection(finds)) return
        val pose = find.pose(turn)
        val spring = if (landing == find) sin(phase * TURN * 3f) * (1f-phase) * (1f-phase) else 0f
        val at = center + pose.at * width - Offset(0f, .023f * width * spring)
        val side = width * pose.size * (1f + .12f * spring)
        val contact = at + Offset(0.018f, 0.255f) * side
        val shadow = Size(side * 0.91f, side * 0.50f)
        drawOval(
            Brush.radialGradient(listOf(Color(0xBB281508), Color.Transparent), contact, shadow.width * 0.48f),
            contact - Offset(shadow.width / 2f, shadow.height * 0.43f),
            shadow,
        )
        rotate(pose.degrees + spring * if (find == ForestFind.Leaf) 24f else 10f, at) {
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

    pinned(ForestFind.Mushroom)
    pinned(ForestFind.Apple)
    pinned(ForestFind.Leaf)
    if (ForestFind.Lantern.inCollection(finds)) {
        val pose = ForestFind.Lantern.pose(turn)
        val lantern = center + pose.at * width
        val flare = if (landing == ForestFind.Lantern) sin(phase * TURN * .5f) else 0f
        val radius = width * (0.17f + .25f * flare)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xCAFFC472), Color.Transparent), lantern, radius),
            radius, lantern,
        )
        rotate(pose.degrees + 12f * flare * sin(phase * TURN * 2f), lantern) {
            drawCharacter(art.getValue(ForestFind.Lantern), lantern, Size(width * pose.size, width * pose.size))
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
    // Дробная координата центра сохраняет плавность медленных движений головы и лап.
    val w = frame.width.roundToInt().coerceAtLeast(1)
    val h = frame.height.roundToInt().coerceAtLeast(1)
    translate(center.x - w * .5f, center.y - h * .5f) {
        drawImage(bitmap, dstSize = IntSize(w, h), filterQuality = FilterQuality.Medium)
    }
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
    val count = when (action) {
        HedgehogReaction.Wink -> 5
        HedgehogReaction.Wave -> 7
        HedgehogReaction.Joy -> 12
        HedgehogReaction.Triumph -> 15
        else -> 9
    }
    repeat(count) { index ->
        val angle = ((index + 0.4f) / (count - .2f) * PI).toFloat()
        val radius = width * (.49f + phase * .19f + index % 2 * .045f)
        val p = insideStage(center + Offset(cos(angle) * radius, -sin(angle) * radius * .85f), width * .052f)
        val shine = energy * (.66f + .34f * sin(TURN * phase * 2f + index * 1.8f))
        val r = width * (.018f + .038f * shine)
        val tint = if (index % 3 == 0) ForestColors.Amber else accent
        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=shine*.78f), Color.Transparent),p,r*2.35f),r*2.35f,p)
        rotate((index % 2 * 2 - 1) * (phase - .5f) * 90f, p) {
            twinkle(p, r, Color(0xFFFFFDE1).copy(alpha=energy))
        }
    }
}

private fun DrawScope.insideStage(point: Offset, padding: Float): Offset =
    Offset(point.x.coerceIn(padding, size.width - padding), point.y.coerceIn(padding, size.height - padding))
