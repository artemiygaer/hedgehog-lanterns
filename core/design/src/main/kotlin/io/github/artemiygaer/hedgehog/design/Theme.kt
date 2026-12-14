package io.github.artemiygaer.hedgehog.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ForestColors {
    val Night = Color(0xFF142F31)
    val Pine = Color(0xFF234944)
    val Moss = Color(0xFF315D51)
    val Leaf = Color(0xFFB7D6AB)
    val Mint = Color(0xFFD8EAC8)
    val Cream = Color(0xFFFFF3D0)
    val Amber = Color(0xFFFFCF78)
    val Peach = Color(0xFFF4AE80)
    val Berry = Color(0xFFE9ACC3)
    val Ink = Color(0xFF0C201E)
    val ButtonMint = Color(0xFFB4DDBA)
    val ButtonAmber = Color(0xFFFFC266)
    val ButtonActive = Color(0xFF284F49)
    val ButtonDisabled = Color(0xFF98B5A7)
    val ForwardTop = Color(0xFF88E995)
    val ForwardBottom = Color(0xFF48CF87)
}

private val colors = darkColorScheme(
    primary = ForestColors.Amber,
    onPrimary = ForestColors.Ink,
    secondary = ForestColors.Leaf,
    onSecondary = ForestColors.Ink,
    background = ForestColors.Night,
    onBackground = ForestColors.Cream,
    surface = ForestColors.Pine,
    onSurface = ForestColors.Cream,
    surfaceVariant = ForestColors.Moss,
    onSurfaceVariant = ForestColors.Mint,
    outline = ForestColors.Leaf.copy(alpha = 0.6f),
)

private val heading = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    letterSpacing = (-0.65).sp,
)

private val typography = Typography(
    headlineLarge = heading.copy(fontSize = 36.sp, lineHeight = 38.sp),
    headlineMedium = heading.copy(fontSize = 28.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp),
)

@Composable
fun LanternTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(LocalContentColor provides ForestColors.Cream, content = content)
    }
}
