package io.github.artemiygaer.hedgehog.design

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*

val LocalMouthOpening = staticCompositionLocalOf<() -> Float> { { 0f } }

/** Координаты улыбки на исходных кадрах 720 × 600. Нос, глаза и лапы неподвижны. */
internal fun DrawScope.drawSpeakingMouth(
    body: Offset,
    width: Float,
    front: Boolean,
    amount: Float,
    sad: Boolean = false,
) {
    val k = width / 720f
    val lip =
        body +
            when {
                sad -> Offset(2f, 71f)
                front -> Offset(3f, 60f)
                else -> Offset(235f, 58f)
            } * k
    val half = if (front && !sad) 55f else 34f
    val rise =
        when {
            sad -> -15f
            front -> 24f
            else -> 10f
        }
    val gap = amount * if (front && !sad) 39f else 27f
    translate(lip.x, lip.y) {
        scale(k, k, Offset.Zero) {
            val mouth =
                Path().apply {
                    moveTo(-half, -rise)
                    quadraticTo(0f, rise - gap * .58f, half, -rise)
                    cubicTo(
                        half * .56f,
                        rise * .34f + gap,
                        -half * .56f,
                        rise * .34f + gap,
                        -half,
                        -rise,
                    )
                    close()
                }
            drawPath(
                mouth,
                Brush.verticalGradient(
                    listOf(Color(0xFF35140F), Color(0xFF81351F)),
                    minOf(-rise, 0f),
                    gap,
                ),
            )
            clipPath(mouth) {
                val y = gap * .24f
                drawOval(
                    Brush.verticalGradient(listOf(Color(0xFFEB8664), Color(0xFFB04637)), y, gap),
                    Offset(-half * .59f, y),
                    Size(half * 1.12f, gap),
                )
            }
            drawPath(mouth, Color(0x99592819), style = Stroke(2.4f))
        }
    }
}

/** У победных поз рот уже открыт. Двигаются только язык и тень под верхней губой. */
internal fun DrawScope.drawCheerfulSpeech(
    body: Offset,
    width: Float,
    amount: Float,
    champion: Boolean,
) {
    val k = width / 720f
    val lip = body + Offset(3f, if (champion) 14f else 11f) * k
    translate(lip.x, lip.y) {
        scale(k, k, Offset.Zero) {
            val depth = if (champion) 58f else 54f
            val inside =
                Path().apply {
                    moveTo(-50f, -17f)
                    quadraticTo(0f, 17f, 50f, -17f)
                    cubicTo(36f, 23f, 25f, depth, 0f, depth)
                    cubicTo(-25f, depth, -36f, 23f, -50f, -17f)
                }
            clipPath(inside) {
                val tongue = 10f + 24f * amount
                drawPath(
                    inside,
                    Brush.verticalGradient(
                        listOf(Color(0xFF3C0F0C), Color(0xFF852523)),
                        -12f,
                        depth,
                    ),
                )
                drawOval(
                    Brush.radialGradient(
                        listOf(Color(0xFFF99084), Color(0xFFBF473E)),
                        Offset(0f, tongue + 13f),
                        34f,
                    ),
                    Offset(-33f, tongue),
                    Size(66f, depth),
                )
            }
        }
    }
}
