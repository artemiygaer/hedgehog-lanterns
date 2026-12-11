package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class ForestFind(val action: String) {
    Firefly("Поймать светлячка"),
    Leaf("Поднять листик"),
    Lantern("Зажечь маленький фонарик"),
    Mushroom("Подобрать грибочек"),
    Apple("Подобрать яблоко");

    val mask: Int get() = 1 shl ordinal
    internal fun inCollection(collection: Int) = collection and mask != 0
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
            if (find == ForestFind.Lantern) {
                LanternArt(lit = collected, animate = collected, Modifier.size(58.dp))
            } else {
                Canvas(Modifier.size(51.dp)) {
                    val camera = HedgehogCamera(center, size.minDimension * 1.65f, -0.1f)
                    drawFind(find, camera, Point3(0f, 0f, 0f), 1f)
                }
            }
        }
    }
}
