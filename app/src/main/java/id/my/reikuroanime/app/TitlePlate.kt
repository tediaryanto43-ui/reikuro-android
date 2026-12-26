package id.my.reikuroanime.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private class Plat(val name: String, val dark: Long, val light: Long, val glow: Long)

// Urutan = urutan gelar. Tiap 5 gelar = satu tingkat efek.
private val PLATS = listOf(
    Plat("nova", 0xFF424242, 0xFFE0E0E0, 0xFFFFFFFF),
    Plat("ace", 0xFF3D4654, 0xFFCFDDF0, 0xFFDCEBFF),
    Plat("blaze", 0xFF4A1C08, 0xFFFF8A3D, 0xFFFF7A1A),
    Plat("frost", 0xFF103A55, 0xFFA9E8FF, 0xFFB9F0FF),
    Plat("raven", 0xFF050507, 0xFF54545E, 0xFF8A8AA0),
    Plat("shadow", 0xFF12081F, 0xFF6A3FA8, 0xFF9B5CFF),
    Plat("phantom", 0xFF0B2A30, 0xFF86D9D6, 0xFF9FFFF5),
    Plat("hunter", 0xFF04251A, 0xFF23B27A, 0xFF3CFFAA),
    Plat("striker", 0xFF06184A, 0xFF1F7BFF, 0xFF3D9BFF),
    Plat("vortex", 0xFF041C3C, 0xFF00B8D9, 0xFF00E5FF),
    Plat("phoenix", 0xFF5A0E08, 0xFFFFB52E, 0xFFFFC13B),
    Plat("mystic", 0xFF22084A, 0xFFC07BFF, 0xFFD59BFF),
    Plat("rogue", 0xFF25030B, 0xFFB0153A, 0xFFFF2E5E),
    Plat("titan", 0xFF1B242E, 0xFF7F9BB5, 0xFFA8D0F0),
    Plat("eclipse", 0xFF000000, 0xFF2A2415, 0xFFFFC83D),
    Plat("legend", 0xFF4A3200, 0xFFF2C14E, 0xFFFFD65A),
    Plat("elite", 0xFF022E20, 0xFF12C98A, 0xFF4DFFC3),
    Plat("royal", 0xFF081A5C, 0xFFC9A23A, 0xFFFFD86B),
    Plat("divine", 0xFF6B5A2E, 0xFFFFF3C4, 0xFFFFF0B0),
    Plat("imperial", 0xFF4C0210, 0xFFD9A531, 0xFFFFB93B),
    Plat("celestial", 0xFF0A2458, 0xFF8FD8FF, 0xFFBDEBFF),
    Plat("eternal", 0xFF2C3038, 0xFFE8ECF5, 0xFFFFFFFF),
    Plat("supreme", 0xFF3A2500, 0xFFFFD24A, 0xFFFFE07A),
    Plat("ascendant", 0xFF01030A, 0xFF1C4C9E, 0xFF45B4FF),
    Plat("sovereign", 0xFF000000, 0xFF6E5310, 0xFFFFD700)
)

// Plat gelar. small = true untuk komentar (animasi dikurangi).
@Composable
fun TitlePlate(name: String, modifier: Modifier = Modifier, small: Boolean = false) {
    val index = PLATS.indexOfFirst { it.name.equals(name.trim(), ignoreCase = true) }
    if (index < 0) {
        Text(name, modifier = modifier, color = Color(0xFF3FE0FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        return
    }
    val plat = PLATS[index]
    val tier = index / 5 + 1
    val glow = Color(plat.glow)

    // Animasi hanya berjalan saat plat terlihat di layar.
    var visible by remember { mutableStateOf(false) }
    val phase: State<Float> = if (visible) {
        rememberInfiniteTransition(label = "plat").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
            label = "fase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { visible = it.boundsInWindow().height > 0f }
            .height(if (small) 18.dp else 22.dp)
            .widthIn(min = if (small) 52.dp else 64.dp)
            .drawBehind {
                val p = phase.value
                val w = size.width
                val h = size.height
                val radius = h * 0.17f
                val corner = CornerRadius(radius)
                val pulse = 0.5f + 0.5f * sin(p * 2f * PI.toFloat())

                if (!small) {
                    val step = 1.5.dp.toPx()
                    val layers = if (tier >= 4) 3 else 2
                    for (i in 1..layers) {
                        drawRoundRect(
                            color = glow.copy(alpha = (0.06f + 0.03f * tier * pulse) / i),
                            topLeft = Offset(-i * step, -i * step),
                            size = Size(w + 2 * i * step, h + 2 * i * step),
                            cornerRadius = CornerRadius(radius + i * step)
                        )
                    }
                }

                drawRoundRect(
                    brush = Brush.linearGradient(
                        0f to Color(plat.dark),
                        0.3f to Color(plat.dark),
                        1f to Color(plat.light),
                        start = Offset.Zero,
                        end = Offset(w * 0.8f, h * 1.6f)
                    ),
                    cornerRadius = corner
                )

                val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, corner)) }
                clipPath(shape) {
                    // Kilau bergerak kiri ke kanan.
                    if (p > 0f && p < 0.45f) {
                        val x = -h * 2 + (w + h * 4) * (p / 0.45f)
                        drawLine(Color.White.copy(alpha = 0.3f), Offset(x, h * 1.2f), Offset(x + h * 0.8f, -h * 0.2f), strokeWidth = h * 0.45f)
                    }
                    if (!small && tier >= 3) {
                        val count = (tier - 2) * 3 + 1
                        for (i in 0 until count) {
                            val t = (p + i * 0.137f) % 1f
                            val x = w * (0.05f + 0.9f * ((i * 0.381f) % 1f))
                            drawCircle(glow.copy(alpha = (1f - t) * 0.9f), radius = 1.dp.toPx(), center = Offset(x, h * (1f - t)))
                        }
                    }
                    if (!small && tier == 5 && p > 0.7f && p < 0.8f) {
                        drawRect(Color.White.copy(alpha = 0.22f * (1f - abs(p - 0.75f) / 0.05f)))
                    }
                }

                drawRoundRect(color = glow.copy(alpha = 0.45f), cornerRadius = corner, style = Stroke(width = 1.dp.toPx()))

                // Cahaya mengalir di pinggiran (tingkat 2 ke atas).
                if (!small && tier >= 2) {
                    val len = w * 0.7f
                    val x0 = p * (len * len + h * h) / len
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0f to Color.Transparent,
                            0.35f to glow,
                            0.5f to Color.White,
                            0.65f to glow,
                            1f to Color.Transparent,
                            start = Offset(x0, 0f),
                            end = Offset(x0 + len, h),
                            tileMode = TileMode.Repeated
                        ),
                        cornerRadius = corner,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
            .padding(horizontal = if (small) 9.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.uppercase(),
            color = Color.White,
            fontSize = if (small) 10.sp else 12.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 4f))
        )
    }
}

// Warna cahaya plat, dipakai animasi gelar baru.
fun titleGlow(name: String): Color =
    Color(PLATS.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }?.glow ?: 0xFF3FE0FF)
