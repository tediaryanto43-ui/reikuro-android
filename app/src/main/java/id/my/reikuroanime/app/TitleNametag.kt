package id.my.reikuroanime.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Waktu (detik) yang dipakai saat animasi dimatikan: nametag tampil diam pada pose ini.
internal const val NAMETAG_STATIC_TIME = 1.2f

// Rupa satu Nametag Gelar: gaya huruf, ruang untuk ornamen, dan fungsi gambar.
// draw menggambar latar dan ornamen DI BELAKANG teks; ukurannya mengikuti size.height.
class NametagStyle(
    val textColor: Color,
    val family: FontFamily,
    val weight: FontWeight,
    val letterSpacing: TextUnit,
    val fontSize: TextUnit,
    val padH: Dp,
    val padV: Dp,
    val draw: DrawScope.(Float) -> Unit,
)

// Bingkai emas sederhana untuk gelar yang desainnya belum dibuat.
internal fun nametagStyleFallback(): NametagStyle = NametagStyle(
    textColor = HomeGold,
    family = FontFamily.Default,
    weight = FontWeight.Bold,
    letterSpacing = 0.5.sp,
    fontSize = 14.sp,
    padH = 14.dp,
    padV = 6.dp,
    draw = { _ ->
        val r = size.height * 0.3f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2A2108), Color(0xFF141006))),
            cornerRadius = CornerRadius(r, r)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(HomeGold, Color(0xFF7A5600), HomeGold)),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = size.height * 0.05f)
        )
    }
)

// Memilih rupa nametag menurut id gelar (1 sampai 25).
internal fun nametagStyleFor(id: Int): NametagStyle = when (id) {
    in 1..5 -> nametagStyleSet1(id)
    in 6..10 -> nametagStyleSet2(id)
    in 11..15 -> nametagStyleSet3(id)
    in 16..20 -> nametagStyleSet4(id)
    in 21..25 -> nametagStyleSet5(id)
    else -> nametagStyleFallback()
}

// Nametag Gelar: tulisan gelar di dalam ornamen. animate = saklar Animasi Nametag.
// Animasi hanya berjalan saat animate hidup DAN nametag terlihat di layar; pewaktu
// mengikuti frame layar sehingga berhenti sendiri saat aplikasi di latar belakang.
@Composable
fun TitleNametag(titleId: Int, name: String, animate: Boolean, modifier: Modifier = Modifier) {
    val style = remember(titleId) { nametagStyleFor(titleId) }
    val view = LocalView.current
    var onScreen by remember { mutableStateOf(true) }
    val active = animate && onScreen
    val time = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active) {
        if (active) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                // Dibatasi sekitar 30 frame per detik agar ringan di HP spesifikasi rendah.
                if (now - last >= 33_000_000L) {
                    var next = time.floatValue + (now - last) / 1_000_000_000f
                    if (next > 3600f) next -= 3600f
                    time.floatValue = next
                    last = now
                }
            }
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                onScreen = b.bottom > 0f && b.top < view.height.toFloat()
            }
            .drawBehind {
                val t = if (animate) time.floatValue else NAMETAG_STATIC_TIME
                style.draw(this, t)
            }
            .padding(horizontal = style.padH, vertical = style.padV),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            color = style.textColor,
            fontFamily = style.family,
            fontWeight = style.weight,
            fontSize = style.fontSize,
            letterSpacing = style.letterSpacing,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
