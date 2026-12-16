package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class ForestFind(val action: String, internal val sprite: Int) {
    Firefly("Поймать светлячка", R.drawable.find_firefly),
    Leaf("Поднять листик", R.drawable.find_leaf),
    Lantern("Зажечь маленький фонарик", R.drawable.lantern_on),
    Mushroom("Подобрать грибочек", R.drawable.find_mushroom),
    Apple("Подобрать яблоко", R.drawable.find_apple);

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
    val arrival = remember { Animatable(if (motion && !collected) 0f else 1f) }
    LaunchedEffect(motion) {
        if (motion) arrival.animateTo(1f, tween(540))
    }
    val pulse = if (!collected && motion) {
        rememberInfiniteTransition(label = "forest find").animateFloat(
            0.15f, 1f, infiniteRepeatable(tween(840), RepeatMode.Reverse), label = "find glow",
        )
    } else null

    Box(
        modifier.size(80.dp)
            .graphicsLayer {
                translationY = (1f - arrival.value) * size.height * 0.18f
                scaleX = 0.84f + 0.16f * arrival.value
                scaleY = scaleX
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!collected) {
            Canvas(Modifier.fillMaxSize()) {
                val glow = pulse?.value ?: 0.76f
                val radius = size.minDimension * (0.47f + glow * 0.11f)
                val tint = Color(0xFFA8FFE4).copy(alpha = 0.38f + glow * 0.52f)
                drawCircle(Brush.radialGradient(listOf(tint, tint, Color.Transparent), center, radius), radius)
                drawCircle(tint, size.minDimension * 0.433f, style = Stroke(1.7.dp.toPx()))
            }
        }
        Surface(
            onClick = onCollect,
            enabled = !collected,
            shape = CircleShape,
            color = if (collected) ForestColors.Moss else ForestColors.Cream,
            modifier = Modifier.size(66.dp).semantics {
                contentDescription = when {
                    !collected -> find.action
                    find == ForestFind.Lantern -> "Маленький фонарик горит"
                    else -> "Находка у ёжика"
                }
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (collected) {
                    DrawIcon(LanternIcon.Check, ForestColors.Cream, Modifier.size(34.dp))
                } else {
                    val art = Modifier.size(56.dp).graphicsLayer {
                        val t = (pulse?.value ?: .575f) - .575f
                        when (find) {
                            ForestFind.Leaf -> {rotationZ=29f*t; translationX=size.width*.07f*t}
                            ForestFind.Mushroom -> translationY=-size.height*.14f*t
                            ForestFind.Apple -> rotationZ=20f*t
                            ForestFind.Firefly -> {translationX=size.width*.16f*t; translationY=-size.height*.13f*t}
                            ForestFind.Lantern -> {
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f,.14f)
                                rotationZ = 15f*t
                            }
                        }
                    }
                    if (find == ForestFind.Lantern) LanternArt(lit = false, animate = false, art)
                    else Image(painterResource(find.sprite), null, art)
                }
            }
        }
    }
}
