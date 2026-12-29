package id.my.reikuroanime.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warna per fungsi, dipakai di seluruh aplikasi
object AccentColors {
    val Primary = Color(0xFF60A5FA)
    val Info = Color(0xFF22D3EE)
    val Success = Color(0xFF22C55E)
    val Premium = Color(0xFFFBBF24)
    val Warning = Color(0xFFFB923C)
    val Danger = Color(0xFFF87171)
    val Token = Color(0xFFA78BFA)
    val Social = Color(0xFFF472B6)
    val Disabled = Color(0xFF9AAAC0)
    val PrimaryButton = Color(0xFF2563EB)
    val SuccessButton = Color(0xFF15803D)
    val DangerButton = Color(0xFFB91C1C)
    val PremiumButton = Color(0xFFB45309)

    fun section(title: String): Color = when {
        title.startsWith("Continue") -> Info
        title.startsWith("New Update") -> Success
        title.startsWith("Trending") -> Warning
        title.startsWith("New Arrivals") -> Social
        else -> Primary
    }

    // Ikon menu Profil
    fun menu(kind: Int): Color = when (kind) {
        0 -> Info
        2 -> Success
        else -> Primary
    }

    // Warna tetap untuk genre atau kategori: nama sama, warna sama
    fun forKey(key: String): Color {
        val list = listOf(Primary, Info, Success, Premium, Warning, Token, Social)
        return list[Math.floorMod(key.trim().lowercase().hashCode(), list.size)]
    }
}

@Composable
fun MultiColorBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        modifier = modifier.clip(shape).background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), shape).padding(horizontal = 10.dp, vertical = 4.dp),
        color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1
    )
}

@Composable
fun MultiColorChip(text: String, color: Color, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        modifier = modifier.clip(shape).background(color.copy(alpha = if (selected) 0.3f else 0.12f))
            .border(1.dp, color.copy(alpha = if (selected) 0.9f else 0.4f), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1
    )
}

@Composable
fun MultiColorButton(text: String, color: Color, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (enabled) color else Color(0xFF334155))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
}

// Cahaya lembut di belakang ikon, tidak mengubah ukuran
@Composable
fun MultiColorIcon(color: Color, modifier: Modifier = Modifier, content: @Composable (Color) -> Unit) {
    Box(
        modifier.drawBehind { drawCircle(color.copy(alpha = 0.14f), radius = size.maxDimension * 0.58f) },
        contentAlignment = Alignment.Center
    ) { content(color) }
}
