package id.my.reikuroanime.app

import android.provider.Settings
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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

private const val TAU = (2.0 * PI).toFloat()

private fun frac(x: Float): Float = ((x % 1f) + 1f) % 1f
private fun wave(p: Float, k: Int = 1, o: Float = 0f): Float = 0.5f + 0.5f * sin((p * k + o) * TAU)

private fun DrawScope.shine(t: Float, lebar: Float = 0.45f, alpha: Float = 0.3f, color: Color = Color.White) {
    if (t <= 0f || t >= 1f) return
    val w = size.width
    val h = size.height
    val x = -h * 2 + (w + h * 4) * t
    drawLine(color.copy(alpha = alpha), Offset(x, h * 1.2f), Offset(x + h * 0.8f, -h * 0.2f), strokeWidth = h * lebar)
}

private fun DrawScope.dot(x: Float, y: Float, r: Float, color: Color, alpha: Float) {
    drawCircle(color.copy(alpha = alpha.coerceIn(0f, 1f)), radius = r.dp.toPx(), center = Offset(x, y))
}

private fun DrawScope.star(x: Float, y: Float, r: Float, color: Color, alpha: Float) {
    val d = r.dp.toPx()
    val c = color.copy(alpha = alpha.coerceIn(0f, 1f))
    drawLine(c, Offset(x - d, y), Offset(x + d, y), strokeWidth = 1.dp.toPx())
    drawLine(c, Offset(x, y - d), Offset(x, y + d), strokeWidth = 1.dp.toPx())
}

// Titik di sepanjang pinggiran plat, t = 0..1.
private fun DrawScope.edge(t: Float): Offset {
    val w = size.width
    val h = size.height
    val d = frac(t) * 2f * (w + h)
    return when {
        d < w -> Offset(d, 0f)
        d < w + h -> Offset(w, d - w)
        d < 2 * w + h -> Offset(w - (d - w - h), h)
        else -> Offset(0f, h - (d - 2 * w - h))
    }
}

private fun DrawScope.comet(t: Float, color: Color, arah: Float = 1f) {
    for (i in 0 until 9) {
        val o = edge(t - arah * i * 0.014f)
        dot(o.x, o.y, 1.8f - i * 0.15f, color, 1f - i * 0.11f)
    }
}

private fun DrawScope.orbit(t: Float, rx: Float, ry: Float, n: Int, color: Color, r: Float = 1.2f) {
    for (i in 0 until n) {
        val a = (t + i.toFloat() / n) * TAU
        dot(size.width / 2 + cos(a) * size.width * rx, size.height / 2 + sin(a) * size.height * ry, r, color, 0.55f + 0.4f * sin(a))
    }
}

private fun DrawScope.zigzag(x: Float, color: Color, alpha: Float) {
    val h = size.height
    val s = h * 0.3f
    val path = Path().apply {
        moveTo(x, 0f)
        lineTo(x - s, h * 0.4f)
        lineTo(x + s * 0.6f, h * 0.55f)
        lineTo(x - s * 0.5f, h)
    }
    drawPath(path, color.copy(alpha = alpha * 0.5f), style = Stroke(width = 3.dp.toPx()))
    drawPath(path, Color.White.copy(alpha = alpha), style = Stroke(width = 1.dp.toPx()))
}

private fun DrawScope.liquid(p: Float, level: Float, k: Int, o: Float, color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, h)
        for (i in 0..16) {
            val x = w * i / 16f
            lineTo(x, h * level + sin((i / 16f * 1.5f + p * k + o) * TAU) * h * 0.14f)
        }
        lineTo(w, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.flowBorder(p: Float, color: Color, corner: CornerRadius, tebal: Float) {
    val len = size.width * 0.7f
    val h = size.height
    val x0 = p * (len * len + h * h) / len
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to Color.Transparent,
            0.35f to color,
            0.5f to Color.White,
            0.65f to color,
            1f to Color.Transparent,
            start = Offset(x0, 0f),
            end = Offset(x0 + len, h),
            tileMode = TileMode.Repeated
        ),
        cornerRadius = corner,
        style = Stroke(width = tebal.dp.toPx())
    )
}

// Gerak khas tiap gelar. Nomor = urutan gelar mulai dari 0.
private fun DrawScope.platEffect(index: Int, p: Float, glow: Color, small: Boolean) {
    val w = size.width
    val h = size.height
    val few = if (small) 3 else 6
    when (index) {
        0 -> shine(p / 0.65f, 0.7f, 0.28f)
        1 -> { shine(p / 0.18f, 0.25f, 0.55f); shine((p - 0.24f) / 0.18f, 0.25f, 0.55f) }
        2 -> {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, glow.copy(alpha = 0.3f + 0.3f * wave(p, 2))), 0f, h))
            for (i in 0 until few) {
                val t = frac(p * 2 + i * 0.173f)
                dot(w * frac(0.08f + i * 0.381f), h * (1f - t), 1.3f, Color(0xFFFFC15A), 1f - t)
            }
        }
        3 -> for (i in 0 until few) {
            val a = wave(p, 2, i * 0.29f)
            star(w * frac(0.07f + i * 0.381f), h * (0.2f + 0.6f * frac(i * 0.617f)), 1f + 2.5f * a, Color.White, a * a)
        }
        4 -> for (i in 0 until 2) {
            val x = w * (0.5f + 0.4f * sin((p + i * 0.5f) * TAU))
            drawOval(glow.copy(alpha = 0.25f), Offset(x - h, h * (0.1f + i * 0.45f)), Size(h * 2f, h * 0.4f))
        }
        5 -> drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.75f * wave(p, 2)), Color.Transparent), center, w * 0.5f))
        6 -> {
            val a = wave(p)
            drawRect(Brush.horizontalGradient(listOf(glow.copy(alpha = 0.7f * a), Color.Transparent), 0f, w * 0.45f))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, glow.copy(alpha = 0.7f * (1f - a))), w * 0.55f, w))
        }
        7 -> {
            val x = w * wave(p)
            for (i in 1..3) drawLine(glow.copy(alpha = 0.18f), Offset(0f, h * i / 4f), Offset(w, h * i / 4f), strokeWidth = 1f)
            drawRect(glow.copy(alpha = 0.22f), Offset(x - h * 0.3f, 0f), Size(h * 0.6f, h))
            drawLine(glow, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5.dp.toPx())
        }
        8 -> {
            val t = frac(p * 3)
            if (t < 0.4f) {
                val n = (p * 3).toInt()
                zigzag(w * (0.18f + 0.3f * n), glow, 1f - t / 0.4f)
                zigzag(w * (0.82f - 0.25f * n), glow, 0.7f * (1f - t / 0.4f))
            }
        }
        9 -> { comet(p, glow, 1f); comet(0.5f - p, Color.White, -1f) }
        10 -> {
            liquid(p, 0.68f, 1, 0f, Color(0x88FFB52E))
            for (i in 0 until few) {
                val t = frac(p * 2 + i * 0.21f)
                star(w * frac(i * 0.381f + t * 0.2f), h * (0.9f - t), 2f, Color(0xFFFFE08A), 1f - t)
            }
        }
        11 -> for (i in 0 until 3) {
            val t = frac(p + i / 3f)
            drawOval(glow.copy(alpha = 0.8f * (1f - t)), Offset(w / 2 - w * 0.55f * t, h / 2 - h * 0.7f * t), Size(w * 1.1f * t, h * 1.4f * t), style = Stroke(width = 1.dp.toPx()))
        }
        12 -> {
            val beat = maxOf(0f, 1f - abs(p - 0.1f) / 0.07f, 0.8f * (1f - abs(p - 0.28f) / 0.07f))
            drawRect(glow.copy(alpha = 0.45f * beat))
            drawRect(glow.copy(alpha = 0.9f * beat), style = Stroke(width = 3.dp.toPx()))
        }
        13 -> {
            val x = -w + 2f * w * p
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0x99D7E6F5), Color(0x55101820), Color(0x99D7E6F5), Color.Transparent),
                    x, x + w
                )
            )
        }
        14 -> {
            drawOval(glow.copy(alpha = 0.45f), Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.8f), style = Stroke(width = 1.dp.toPx()))
            for (i in 0 until 7) orbit(p - i * 0.02f, 0.4f, 0.4f, 1, glow, 2f - i * 0.22f)
        }
        15 -> orbit(p, 0.44f, 0.36f, few + 1, glow, 1.4f)
        16 -> for (j in 0 until 2) {
            val path = Path()
            for (i in 0..20) {
                val y = h / 2 + sin((i / 20f * 2f + (if (j == 0) p else -p) + j * 0.5f) * TAU) * h * 0.32f
                if (i == 0) path.moveTo(0f, y) else path.lineTo(w * i / 20f, y)
            }
            drawPath(path, glow.copy(alpha = 0.6f), style = Stroke(width = 1.5.dp.toPx()))
        }
        17 -> {
            val t = p / 0.6f
            if (t < 1f) {
                drawLine(glow.copy(alpha = 0.7f), Offset(w * 0.5f * t, 0f), Offset(w * 0.5f * t - h * 0.5f, h), strokeWidth = h * 0.3f)
                drawLine(glow.copy(alpha = 0.7f), Offset(w - w * 0.5f * t, 0f), Offset(w - w * 0.5f * t + h * 0.5f, h), strokeWidth = h * 0.3f)
            } else {
                val a = 1f - (p - 0.6f) / 0.4f
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f * a), Color.Transparent), center, w * 0.35f))
            }
        }
        18 -> {
            for (i in -3..3) {
                val a = wave(p, 1, i * 0.14f)
                drawLine(Color.White.copy(alpha = 0.08f + 0.22f * a), Offset(w / 2, -h * 0.4f), Offset(w / 2 + i * w * 0.2f, h), strokeWidth = 3.dp.toPx())
            }
            drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.3f + 0.25f * wave(p)), Color.Transparent), Offset(w / 2, 0f), w * 0.45f))
        }
        19 -> {
            orbit(p, 0.46f, 0.4f, 3, glow, 1.7f)
            orbit(-p * 2, 0.3f, 0.25f, if (small) 2 else 4, Color(0xFFFF5A5A), 1.1f)
        }
        20 -> {
            val t = p / 0.7f
            shine(t - 0.08f, 0.2f, 0.45f, Color(0xFFFF9BE8))
            shine(t, 0.2f, 0.45f, Color(0xFF9BF6FF))
            shine(t + 0.08f, 0.2f, 0.45f, Color(0xFFFFF59B))
            for (i in 0 until few) {
                val a = wave(p, 3, i * 0.37f)
                star(w * frac(0.11f + i * 0.381f), h * (0.15f + 0.7f * frac(i * 0.617f)), 2.5f * a, Color.White, a)
            }
        }
        21 -> {
            flowBorder(p, glow, CornerRadius(h * 0.17f), 3f)
            flowBorder(frac(p + 0.5f), Color(0xFFAFC4FF), CornerRadius(h * 0.17f), 2f)
        }
        22 -> {
            liquid(p, 0.45f, 1, 0f, Color(0x77FFD24A))
            liquid(p, 0.68f, -2, 0.3f, Color(0x99FFB000))
            shine((p - 0.5f) / 0.4f, 0.35f, 0.4f, Color(0xFFFFF4C2))
        }
        23 -> {
            val n = if (small) 8 else 14
            for (i in 0 until n) {
                val t = frac(p + i.toFloat() / n)
                val s = sin(t * 3f * TAU)
                dot(w * (0.5f + 0.44f * s), h * (1f - t), 1.6f, glow, 0.95f)
                dot(w * (0.5f - 0.44f * s), h * (1f - t), 1.1f, Color.White, 0.75f)
            }
        }
        24 -> {
            drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.25f + 0.3f * wave(p, 2)), Color.Transparent), center, w * 0.55f))
            orbit(p, 0.45f, 0.38f, 4, glow, 1.7f)
            orbit(-p * 2, 0.33f, 0.28f, 3, Color.White, 1f)
            val t = frac(p * 2)
            if (t < 0.25f) {
                zigzag(w * 0.14f, glow, 1f - t * 4f)
                zigzag(w * 0.86f, glow, 1f - t * 4f)
            }
        }
    }
}

private fun DrawScope.gem(x: Float, y: Float, r: Float, color: Color) {
    val d = r.dp.toPx()
    val path = Path().apply { moveTo(x, y - d); lineTo(x + d * 0.7f, y); lineTo(x, y + d); lineTo(x - d * 0.7f, y); close() }
    drawPath(path, color)
    drawPath(path, Color.White, style = Stroke(width = 0.7f.dp.toPx()))
}

// Lapisan tambahan per tingkat (1 Basic .. 5 Supreme).
private fun DrawScope.tierDecor(index: Int, tier: Int, p: Float, glow: Color, small: Boolean) {
    val w = size.width
    val h = size.height
    if (tier == 1) shine((p - 0.7f) / 0.3f, 0.2f, 0.18f)
    if (tier == 2) comet(frac(p + index * 0.2f), glow)
    if (tier == 3) {
        val x = -w + 2f * w * p
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent), x, x + w))
        comet(p, glow)
    }
    if (tier >= 4) {
        gem(0f, h / 2, 4f, glow)
        gem(w, h / 2, 4f, glow)
        comet(p, Color.White)
        comet(p + 0.5f, glow)
    }
    if (tier >= 2 && !small) for (i in 0 until tier) {
        val t = frac(p * 2 + i * 0.27f)
        dot(w * frac(0.13f + i * 0.29f), -t * h * 0.3f, 1f, glow, 1f - t)
    }
    if (tier == 5) {
        gem(w / 2, 0f, 5f, glow)
        gem(w / 2 - 9.dp.toPx(), 0f, 3f, glow)
        gem(w / 2 + 9.dp.toPx(), 0f, 3f, glow)
        if (!small) orbit(p, 0.58f, 0.72f, 3, Color(0xFF9BF6FF), 1.3f)
    }
}

// Plat gelar. small = true untuk komentar (tanpa aura luar, partikel dikurangi).
@Composable
fun TitlePlate(name: String, modifier: Modifier = Modifier, small: Boolean = false, penuh: Boolean = !small, bergerak: Boolean = true) {
    val index = PLATS.indexOfFirst { it.name.equals(name.trim(), ignoreCase = true) }
    if (index < 0) {
        Text(name, modifier = modifier, color = Color(0xFF3FE0FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        return
    }
    val plat = PLATS[index]
    val tier = index / 5 + 1
    val glow = Color(plat.glow)

    // Ikut pengaturan HP: kalau animasi dimatikan, plat diam.
    val context = LocalContext.current
    val motion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f && !LiteMode.on
    }

    // Animasi hanya berjalan saat plat terlihat di layar.
    var visible by remember { mutableStateOf(false) }
    val phase: State<Float> = if (visible && motion && bergerak) {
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
            .height(if (small) 22.dp else 26.dp)
            .widthIn(min = if (small) 52.dp else 64.dp)
            .drawBehind {
                val p = phase.value
                val w = size.width
                val h = size.height
                val radius = h * 0.17f
                val corner = CornerRadius(radius)

                if (penuh && !LiteMode.on) {
                    val step = 1.5.dp.toPx()
                    val layers = if (tier >= 4) 3 else 2
                    for (i in 1..layers) {
                        drawRoundRect(
                            color = glow.copy(alpha = (0.06f + 0.03f * tier * wave(p)) / i),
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
                if (!LiteMode.on) {
                    clipPath(shape) { platEffect(index, p, glow, !penuh) }
                    tierDecor(index, tier, p, glow, !penuh)
                }

                drawRoundRect(color = glow.copy(alpha = 0.45f), cornerRadius = corner, style = Stroke(width = 1.dp.toPx()))
                if (!LiteMode.on && penuh && tier >= 4 && index != 21) flowBorder(p, glow, corner, 1.2f)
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
            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 5f))
        )
    }
}

// Warna cahaya plat, dipakai animasi gelar baru.
fun titleGlow(name: String): Color =
    Color(PLATS.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }?.glow ?: 0xFF3FE0FF)
