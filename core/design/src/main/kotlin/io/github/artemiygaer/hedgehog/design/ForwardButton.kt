package io.github.artemiygaer.hedgehog.design

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Одна и та же зелёная стрелка для переходов. Нажимается вся плашка. */
@Composable
internal fun ForwardButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    restart: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val arrow = remember(label, enabled) { Animatable(0f) }
    LaunchedEffect(arrow) {
        if (enabled && ValueAnimator.areAnimatorsEnabled()) {
            delay(550)
            repeat(2) {
                arrow.animateTo(1f, tween(240))
                arrow.animateTo(0f, tween(280))
            }
        }
    }
    val edge = if (enabled) Color(0xFF178553) else ForestColors.Pine
    val fill =
        if (enabled) listOf(ForestColors.ForwardTop, ForestColors.ForwardBottom)
        else listOf(ForestColors.ButtonDisabled, ForestColors.ButtonDisabled)
    Box(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(edge)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(bottom = 5.dp)
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 60.dp)
                .graphicsLayer { translationY = if (pressed) 4.dp.toPx() else 0f }
                .background(Brush.verticalGradient(fill), CircleShape)
                .padding(start = 16.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                Modifier.weight(1f, fill = false),
                color = ForestColors.Ink,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(14.dp))
            Box(
                Modifier.size(50.dp)
                    .graphicsLayer {
                        if (restart) rotationZ = -arrow.value * 38f
                        else translationX = arrow.value * 5.dp.toPx()
                    }
                    .background(Color(0xFFFFFCE8), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                val green = Color(0xFF065D35)
                if (restart) DrawIcon(LanternIcon.Restart, green, Modifier.size(39.dp))
                else
                    Canvas(Modifier.fillMaxSize()) {
                        val u = size.minDimension / 50f
                        fun line(a: Float, b: Float, x: Float, y: Float) =
                            drawLine(
                                green,
                                Offset(a * u, b * u),
                                Offset(x * u, y * u),
                                6.5f * u,
                                StrokeCap.Round,
                            )
                        line(11f, 25f, 38f, 25f)
                        line(26f, 13f, 38f, 25f)
                        line(26f, 37f, 38f, 25f)
                    }
            }
        }
    }
}
