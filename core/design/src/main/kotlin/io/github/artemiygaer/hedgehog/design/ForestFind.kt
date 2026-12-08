package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class ForestFind(val action: String) {
    Firefly("Поймать светлячка"),
    Leaf("Поднять листик"),
    Lantern("Зажечь маленький фонарик"),
}

@Composable
fun ForestFindButton(
    find: ForestFind,
    collected: Boolean,
    onCollect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val arrival = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion) {
        if (motion) arrival.animateTo(1f, tween(540))
    }

    Surface(
        onClick = onCollect,
        enabled = !collected,
        shape = CircleShape,
        color = if (collected) ForestColors.Moss else ForestColors.Cream,
        modifier = modifier.size(65.dp)
            .graphicsLayer {
                translationY = (1f - arrival.value) * size.height * 0.6f
                scaleX = 0.84f + 0.16f * arrival.value
                scaleY = scaleX
            }
            .semantics {
                contentDescription = when {
                    !collected -> find.action
                    find == ForestFind.Lantern -> "Маленький фонарик горит"
                    else -> "Находка у ёжика"
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                find == ForestFind.Lantern -> LanternArt(lit = collected, animate = collected, Modifier.size(58.dp))
                collected -> DrawIcon(LanternIcon.Check, ForestColors.Cream)
                else -> FindIllustration(find, Modifier.size(52.dp))
            }
        }
    }
}

@Composable
private fun FindIllustration(find: ForestFind, modifier: Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val u = size.minDimension
        if (find == ForestFind.Firefly) {
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFCE6C), Color.Transparent), center, u * 0.45f),
                radius = u * 0.45f,
            )
            for (x in listOf(0.20f, 0.50f)) {
                drawOval(Color(0xFF8DAE8C), Offset(u * x, u * 0.30f), Size(u * 0.30f, u * 0.21f))
            }
            drawOval(ForestColors.Pine, Offset(u * 0.43f, u * 0.33f), Size(u * 0.14f, u * 0.30f))
            drawCircle(Color(0xFFE08936), u * 0.115f, Offset(u * 0.5f, u * 0.61f))
        } else {
            drawPath(Path().apply {
                moveTo(u * 0.18f, u * 0.73f)
                quadraticTo(u * 0.17f, u * 0.29f, u * 0.82f, u * 0.26f)
                quadraticTo(u * 0.75f, u * 0.79f, u * 0.18f, u * 0.73f)
                close()
            }, Color(0xFFCE7946))
            drawLine(ForestColors.Pine, Offset(u * 0.25f, u * 0.69f), Offset(u * 0.68f, u * 0.39f), 2.dp.toPx())
        }
    }
}
