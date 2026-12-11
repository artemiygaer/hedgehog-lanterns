package io.github.artemiygaer.hedgehog.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LetterTile(
    glyph: String,
    modifier: Modifier = Modifier,
    limit: Dp = 118.dp,
    highlighted: Boolean = false,
    marker: LanternIcon? = null,
    onClick: (() -> Unit)? = null,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, limit)
        val shape = RoundedCornerShape(21)
        val border = if (highlighted) ForestColors.Amber else ForestColors.Leaf
        Box(
            Modifier.size(side)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(ForestColors.Cream, if (highlighted) ForestColors.Amber else ForestColors.Mint)
                    )
                )
                .border(if (highlighted) 3.dp else 2.dp, border, shape)
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = null, indication = null, role = Role.Button, onClick = onClick,
                    ) else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val fontSize = (side.value * 0.63f / LocalDensity.current.fontScale).sp
            Text(
                glyph,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Black,
                color = ForestColors.Ink,
                maxLines = 1,
            )
            if (marker != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = 4.dp)
                        .size(22.dp).background(ForestColors.Pine, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    DrawIcon(marker, ForestColors.Cream, Modifier.size(13.dp))
                }
            }
        }
    }
}
