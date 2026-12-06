package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class HedgehogReaction {
    Hop, Wave, Wink, Fireflies, Leaf, Lantern;

    companion object {
        fun forAnswer(lessonIndex: Int, taskIndex: Int): HedgehogReaction =
            entries[(lessonIndex * 5 + taskIndex) % entries.size]
    }
}

@Composable
fun HedgehogStage(reaction: HedgehogReaction?, modifier: Modifier = Modifier) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val timeline = remember(reaction) { Animatable(0f) }
    LaunchedEffect(reaction, motion) {
        if (reaction != null && motion) {
            timeline.animateTo(1f, tween(durationMillis = 1320, easing = LinearEasing))
        }
    }
    val phase = if (motion) timeline.value else 0.4f
    val beat = sin(PI * phase).toFloat()
    val wave = when (reaction) {
        HedgehogReaction.Wave -> -beat * (70f + 32f * sin(phase * PI * 7).toFloat())
        HedgehogReaction.Leaf -> -beat * 46f
        HedgehogReaction.Lantern -> -beat * 32f
        else -> 0f
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Hedgehog(
            Modifier.fillMaxHeight(0.85f).fillMaxWidth(0.75f).graphicsLayer {
                when (reaction) {
                    HedgehogReaction.Hop -> {
                        translationY = -size.height * 0.13f *
                            abs(sin(phase * PI * 2).toFloat()) * (1f - 0.35f * phase)
                        rotationZ = 7f * sin(phase * PI * 2).toFloat()
                    }
                    HedgehogReaction.Leaf -> rotationZ = -10f * beat
                    HedgehogReaction.Fireflies -> translationX = -size.width * beat * 0.07f
                    else -> Unit
                }
            },
            waving = wave,
            wink = reaction == HedgehogReaction.Wink && phase in 0.2f..0.64f,
        )
        when (reaction) {
            HedgehogReaction.Hop, HedgehogReaction.Fireflies, HedgehogReaction.Wink ->
                Sparks(reaction, phase, Modifier.fillMaxSize())
            HedgehogReaction.Leaf -> FallingLeaf(phase, Modifier.fillMaxSize())
            HedgehogReaction.Lantern -> LanternArt(
                lit = true,
                animate = false,
                modifier = Modifier.align(Alignment.BottomEnd).size(64.dp).graphicsLayer {
                    translationY = -size.height * beat * 0.55f
                    rotationZ = 16f * cos(phase * PI).toFloat() * beat
                },
            )
            else -> Unit
        }
    }
}

@Composable
private fun Sparks(reaction: HedgehogReaction, progress: Float, modifier: Modifier) {
    Canvas(modifier) {
        val count = if (reaction == HedgehogReaction.Fireflies) 6 else 3
        for (i in 0 until count) {
            val angle = (i / count.toFloat() + progress * 0.65f) * 2 * PI
            val space = if (reaction == HedgehogReaction.Wink) 0.11f else 0.25f + progress * 0.11f
            val x = size.width * (0.58f + cos(angle).toFloat() * space)
            val y = size.height * (0.43f + sin(angle).toFloat() * space)
            val radius = size.minDimension * (0.022f + (i % 3) * 0.006f)
            val color = if (i % 2 == 0) ForestColors.Amber else ForestColors.Leaf
            val alpha = 0.86f * sin(PI * progress).toFloat()
            drawCircle(color.copy(alpha = alpha * 0.24f), radius * 2.4f, Offset(x, y))
            drawCircle(color.copy(alpha = alpha), radius, Offset(x, y))
        }
    }
}

@Composable
private fun FallingLeaf(progress: Float, modifier: Modifier) {
    Canvas(modifier) {
        val x = size.width * (0.29f + 0.53f * progress)
        val y = size.height * (0.1f + 0.33f * progress)
        val radius = size.minDimension * 0.085f
        val alpha = sin(progress * PI).toFloat()
        rotate(300f * progress, Offset(x, y)) {
            drawPath(Path().apply {
                moveTo(x - radius, y)
                quadraticTo(x, y - radius * 1.65f, x + radius, y)
                quadraticTo(x, y + radius * 1.3f, x - radius, y)
                close()
            }, ForestColors.Peach.copy(alpha = alpha))
            drawLine(Color(0xFFC6684A).copy(alpha = alpha), Offset(x - radius, y), Offset(x + radius * 0.65f, y), 2f)
        }
    }
}
