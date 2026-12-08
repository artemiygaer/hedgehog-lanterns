package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource

@Composable
fun ForestBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2C5752), ForestColors.Night, Color(0xFF102829))))
        val moon = Offset(size.width * 0.79f, size.height * 0.16f)
        val halo = size.width * 0.42f
        drawCircle(
            Brush.radialGradient(listOf(Color(0x2FDEDA8C), Color.Transparent), moon, halo),
            halo,
            moon,
        )
        repeat(23) { i ->
            val x = ((i * 73 + 31) % 211) / 211f * size.width
            val y = ((i * 43 + 17) % 167) / 167f * size.height * 0.86f
            drawCircle(ForestColors.Cream.copy(alpha = if (i % 5 == 0) 0.65f else 0.26f), if (i % 5 == 0) 2.5f else 1.4f, Offset(x, y))
        }
        for (i in 0..7) {
            val step = size.width / 7f
            val base = Offset(i * step, size.height * (0.72f + i % 3 * 0.065f))
            pine(base, step * (0.41f + i % 2 * 0.12f), size.height * (0.24f + i % 4 * 0.045f))
        }
    }
}

private fun DrawScope.pine(base: Offset, half: Float, height: Float) {
    val color = Color(0xFF153636).copy(alpha = 0.42f)
    drawPath(Path().apply {
        moveTo(base.x, base.y - height)
        for (tier in 0..2) {
            val y = base.y - height * (0.55f - tier * 0.22f)
            val edge = half * (0.61f + tier * 0.19f)
            lineTo(base.x + edge, y)
            lineTo(base.x + edge * 0.63f, y)
        }
        lineTo(base.x + half * 0.17f, base.y)
        lineTo(base.x - half * 0.17f, base.y)
        for (tier in 2 downTo 0) {
            val y = base.y - height * (0.55f - tier * 0.22f)
            val edge = half * (0.61f + tier * 0.19f)
            lineTo(base.x - edge * 0.63f, y)
            lineTo(base.x - edge, y)
        }
        close()
    }, color)
}

@Composable
fun Hedgehog(
    modifier: Modifier = Modifier,
    waving: Float = 0f,
    wink: Boolean = false,
    mouth: Float = 0f,
) {
    Canvas(modifier) {
        withTransform({
            scale(size.width / 240f, size.height / 220f, Offset.Zero)
        }) {
            val spine = Color(0xFF67413C)
            val dark = Color(0xFF443033)
            val pale = Color(0xFFFFC992)
            drawOval(Color(0x40021114), Offset(20f, 187f), Size(204f, 26f))
            drawPath(Path().apply {
                moveTo(22f, 154f)
                cubicTo(7f, 118f, 25f, 76f, 39f, 56f)
                lineTo(44f, 76f)
                lineTo(65f, 34f)
                lineTo(75f, 59f)
                lineTo(103f, 26f)
                lineTo(109f, 51f)
                lineTo(139f, 22f)
                lineTo(144f, 52f)
                lineTo(173f, 41f)
                lineTo(171f, 66f)
                lineTo(200f, 64f)
                lineTo(188f, 92f)
                cubicTo(216f, 129f, 192f, 184f, 153f, 191f)
                cubicTo(83f, 204f, 37f, 183f, 22f, 154f)
                close()
            }, Brush.linearGradient(listOf(Color(0xFFA56646), spine), Offset(62f, 42f), Offset(136f, 190f)))
            drawOval(dark, Offset(75f, 174f), Size(42f, 22f))
            drawOval(dark, Offset(143f, 175f), Size(40f, 22f))
            drawCircle(pale, 19f, Offset(107f, 102f))
            drawCircle(Color(0xFFDF8B78), 12f, Offset(105f, 102f))
            drawPath(Path().apply {
                moveTo(89f, 133f)
                cubicTo(89f, 106f, 111f, 80f, 145f, 84f)
                cubicTo(161f, 85f, 171f, 95f, 179f, 108f)
                cubicTo(190f, 129f, 205f, 130f, 220f, 132f)
                cubicTo(218f, 159f, 186f, 180f, 152f, 182f)
                cubicTo(120f, 183f, 91f, 171f, 89f, 133f)
                close()
            }, Brush.linearGradient(listOf(Color(0xFFFFDDA8), pale, Color(0xFFEFA980)), Offset(121f, 88f), Offset(181f, 180f)))
            drawOval(Color(0xFF482E32), Offset(206f, 125f), Size(22f, 16f))
            drawCircle(Color(0xFFD2A28B), 2.6f, Offset(213f, 129f))
            if (wink) {
                drawPath(Path().apply {
                    moveTo(155f, 118f)
                    quadraticTo(162f, 109f, 170f, 117f)
                }, dark, style = Stroke(3f))
            } else {
                drawOval(dark, Offset(157f, 110f), Size(11f, 14f))
                drawCircle(Color.White, 2f, Offset(160.5f, 113.8f))
            }
            drawOval(Color(0xBCE7837F), Offset(143f, 132f), Size(24f, 13f))
            drawPath(Path().apply {
                moveTo(175f, 145f)
                quadraticTo(181f, 153f + 13f * mouth, 190f, 148f)
                quadraticTo(182f, 150f - 3f * mouth, 175f, 145f)
                close()
            }, dark)
            rotate(waving, Offset(108f, 154f)) {
                drawPath(Path().apply {
                    moveTo(104f, 149f)
                    quadraticTo(116f, 157f, 133f, 156f)
                    quadraticTo(139f, 168f, 124f, 174f)
                    quadraticTo(106f, 179f, 98f, 163f)
                    close()
                }, Color(0xFFE2A177))
            }
            for ((x, y) in listOf(39f to 127f, 65f to 105f, 76f to 143f, 92f to 73f, 52f to 151f)) {
                drawArc(Color(0x8DE8A570), 200f, 105f, false, Offset(x, y), Size(13f, 12f), style = Stroke(2.3f))
            }
        }
    }
}

@Composable
fun LanternArt(lit: Boolean, animate: Boolean, modifier: Modifier = Modifier) {
    val strength = if (lit && animate && ValueAnimator.areAnimatorsEnabled()) {
        val transition = rememberInfiniteTransition(label = "lantern light")
        val pulse by transition.animateFloat(
            0.75f, 1f,
            infiniteRepeatable(tween(1000), RepeatMode.Reverse),
            label = "lantern pulse",
        )
        pulse
    } else {
        1f
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (lit) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(ForestColors.Amber.copy(alpha = 0.56f * strength), Color.Transparent),
                        radius = size.minDimension * 0.49f,
                    ),
                    radius = size.minDimension * 0.49f,
                )
            }
        }
        Image(
            painter = painterResource(if (lit) R.drawable.lantern_on else R.drawable.lantern_off),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth(0.84f),
        )
    }
}
