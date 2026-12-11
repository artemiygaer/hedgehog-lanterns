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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
