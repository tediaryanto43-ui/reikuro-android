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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// REIKURO FLAT: pusat warna dan permukaan
object BlueTheme {
    val Bg = Color(0xFF050B16)
    val BgAlt = Color(0xFF071B38)
    val Panel = Color(0xFF0A2E63)
    val Deep = Color(0xFF163A5F)
    val Royal = Color(0xFF1D4ED8)
    val Electric = Color(0xFF2563EB)
    val Cyan = Color(0xFF00D9FF)
    val Gold = Color(0xFFFFD700)
    val Ice = Color(0xFFB9E5FF)
    val Text = Color(0xFFFFFFFF)
    val Soft = Color(0xFF9AAAC0)
    val Disabled = Color(0xFF64748B)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFDC3545)
}

// Permukaan solid: kartu, menu, input
fun Modifier.blueSolid(radius: Dp = 16.dp, color: Color = BlueTheme.BgAlt): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(color)
        .border(1.dp, BlueTheme.Deep, RoundedCornerShape(radius))

// Navbar, popup, sheet: solid (nama lama dipertahankan agar pemanggil tidak berubah)
fun Modifier.blueGlass(radius: Dp = 20.dp): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(BlueTheme.BgAlt)
        .border(1.dp, BlueTheme.Deep, RoundedCornerShape(radius))

// Tombol utama dan Premium: warna Primary polos
fun Modifier.blueGlossy(radius: Dp = 14.dp): Modifier =
    this.clip(RoundedCornerShape(radius))
        .background(BlueTheme.Electric)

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
