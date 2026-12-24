package id.my.reikuroanime.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// REIKURO BLUEWAVE: pusat warna dan permukaan
object BlueTheme {
    val Bg = Color(0xFF050B16)
    val BgAlt = Color(0xFF071B38)
    val Panel = Color(0xFF0A2E63)
    val Deep = Color(0xFF163A5F)
    val Royal = Color(0xFF0756B8)
    val Electric = Color(0xFF087BFF)
    val Cyan = Color(0xFF00D9FF)
    val Ice = Color(0xFFB9E5FF)
    val Text = Color(0xFFFFFFFF)
    val Soft = Color(0xFF9AAAC0)
}

// Permukaan solid: kartu, menu, input
fun Modifier.blueSolid(radius: Dp = 16.dp, color: Color = BlueTheme.BgAlt): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(color)
        .border(1.dp, BlueTheme.Deep, RoundedCornerShape(radius))

// Permukaan kaca tiruan: navbar, popup, sheet (cukup pekat agar tulisan terbaca)
fun Modifier.blueGlass(radius: Dp = 20.dp): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(
            Brush.verticalGradient(
                listOf(Color(0xE6163A5F), Color(0xF2071B38))
            )
        )
        .border(
            1.dp,
            Brush.verticalGradient(
                listOf(Color(0x66B9E5FF), Color(0x1A00D9FF))
            ),
            RoundedCornerShape(radius)
        )

// Permukaan mengkilap: tombol utama dan Premium
fun Modifier.blueGlossy(radius: Dp = 14.dp): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(
            Brush.verticalGradient(
                0f to Color(0xFF3A9BFF),
                0.48f to BlueTheme.Electric,
                0.52f to Color(0xFF066AE0),
                1f to BlueTheme.Royal
            )
        )
        .border(1.dp, Color(0x80B9E5FF), RoundedCornerShape(radius))

// Efek mengecil halus saat ditekan
@Composable
fun Modifier.bluePress(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(180),
        label = "bluePress"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
