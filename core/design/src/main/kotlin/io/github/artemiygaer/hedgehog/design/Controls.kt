package io.github.artemiygaer.hedgehog.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

enum class LanternIcon { Back, Sound, Play, Check, Hint, Book, Lock, Settings, Restart }

@Composable
fun RoundControl(
    icon: LanternIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(52.dp)
            .border(1.dp, ForestColors.Leaf.copy(alpha = 0.36f), CircleShape)
            .semantics { contentDescription = label },
    ) {
        DrawIcon(icon, if (highlighted) ForestColors.Amber else ForestColors.Cream)
    }
}

@Composable
fun LanternButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: LanternIcon? = null,
    secondary: Boolean = false,
) {
    if ((trailing == LanternIcon.Play || trailing == LanternIcon.Restart) && !secondary) {
        ForwardButton(label, onClick, modifier, enabled, restart = trailing == LanternIcon.Restart)
        return
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (secondary) ForestColors.ButtonMint else ForestColors.ButtonAmber,
            contentColor = ForestColors.Ink,
            disabledContainerColor = ForestColors.ButtonDisabled,
            disabledContentColor = ForestColors.Ink,
        ),
    ) {
        if (trailing == null) {
            Text(label, Modifier.fillMaxWidth(), color = ForestColors.Ink,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(20.dp))
                Text(label, Modifier.weight(1f), color = ForestColors.Ink,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                DrawIcon(trailing, ForestColors.Ink, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun DrawIcon(icon: LanternIcon, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val unit = size.width / 24f
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(color, point(x1, y1), point(x2, y2), unit * 2f, StrokeCap.Round)
        }
        when (icon) {
            LanternIcon.Restart -> {
                drawArc(color, -86f, 304f, false, point(4f, 4f),
                    androidx.compose.ui.geometry.Size(16f * unit, 16f * unit),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.6f * unit, cap = StrokeCap.Round))
                line(4.5f, 3f, 4.5f, 8.5f)
                line(4.5f, 8.5f, 10f, 8.5f)
            }
            LanternIcon.Back -> {
                line(20f, 12f, 4f, 12f)
                line(4f, 12f, 11f, 5f)
                line(4f, 12f, 11f, 19f)
            }
            LanternIcon.Sound -> {
                drawPath(Path().apply {
                    moveTo(3f * unit, 9f * unit)
                    lineTo(7f * unit, 9f * unit)
                    lineTo(12f * unit, 5f * unit)
                    lineTo(12f * unit, 19f * unit)
                    lineTo(7f * unit, 15f * unit)
                    lineTo(3f * unit, 15f * unit)
                    close()
                }, color)
                line(16f, 8f, 18f, 12f)
                line(18f, 12f, 16f, 16f)
                line(20f, 5f, 23f, 12f)
                line(23f, 12f, 20f, 19f)
            }
            LanternIcon.Play -> drawPath(Path().apply {
                moveTo(9f * unit, 5f * unit)
                lineTo(19f * unit, 12f * unit)
                lineTo(9f * unit, 19f * unit)
                close()
            }, color)
            LanternIcon.Check -> {
                line(4f, 12f, 9f, 17f)
                line(9f, 17f, 20f, 6f)
            }
            LanternIcon.Hint -> {
                drawCircle(color, 6f * unit, point(12f, 9f))
                line(9f, 15f, 10f, 18f)
                line(15f, 15f, 14f, 18f)
                line(10f, 18f, 14f, 18f)
                line(11f, 21f, 13f, 21f)
            }
            LanternIcon.Book -> {
                line(3f, 5f, 3f, 18f)
                line(21f, 5f, 21f, 18f)
                line(3f, 5f, 8f, 5f)
                line(16f, 5f, 21f, 5f)
                line(8f, 5f, 12f, 8f)
                line(16f, 5f, 12f, 8f)
                line(3f, 18f, 8f, 18f)
                line(16f, 18f, 21f, 18f)
                line(8f, 18f, 12f, 21f)
                line(16f, 18f, 12f, 21f)
                line(12f, 8f, 12f, 21f)
            }
            LanternIcon.Lock -> {
                line(8f, 11f, 8f, 7f)
                line(16f, 11f, 16f, 7f)
                line(8f, 7f, 10f, 5f)
                line(16f, 7f, 14f, 5f)
                line(10f, 5f, 14f, 5f)
                line(7f, 12f, 17f, 12f)
                line(7f, 12f, 7f, 19f)
                line(17f, 12f, 17f, 19f)
                line(7f, 19f, 17f, 19f)
            }
            LanternIcon.Settings -> {
                line(4f, 6f, 20f, 6f)
                line(4f, 12f, 20f, 12f)
                line(4f, 18f, 20f, 18f)
                drawCircle(color, 2.8f * unit, point(8f, 6f))
                drawCircle(color, 2.8f * unit, point(16f, 12f))
                drawCircle(color, 2.8f * unit, point(10f, 18f))
            }
        }
    }
}
