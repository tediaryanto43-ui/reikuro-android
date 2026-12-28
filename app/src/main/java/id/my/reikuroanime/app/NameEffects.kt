package id.my.reikuroanime.app

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

private const val NTAU = (PI * 2).toFloat()

private val Rainbow = listOf(
    Color(0xFFFF5C7A), Color(0xFFFFB703), Color(0xFFD8F35A), Color(0xFF2EF2C9),
    Color(0xFF3DB8FF), Color(0xFFA98BFF), Color(0xFFFF6FD8), Color(0xFFFF5C7A)
)

// Nama tetap teks asli; efek hanya mengubah warna, cahaya, dan hiasan.
@Composable
fun NameText(code: String?, name: String, fontSize: TextUnit) {
    if (code == null) {
        Text(name, color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    val context = LocalContext.current
    val systemOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    if (systemOn && !LiteMode.on) {
        val raw = rememberInfiniteTransition(label = "name").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
            label = "namePhase"
        )
        val phase by remember(raw) {
            androidx.compose.runtime.derivedStateOf { (raw.value * 90).toInt() / 90f }
        }
        EffectName(code, name, fontSize, phase)
    } else EffectName(code, name, fontSize, 0.15f)
}

@Composable
private fun EffectName(code: String, name: String, fontSize: TextUnit, p: Float) {
    val w = with(LocalDensity.current) { fontSize.toPx() * 7f }
    val wave = sin(NTAU * p)
    val beat = 0.5f + 0.5f * sin(NTAU * p * 2)

    fun flow(colors: List<Color>, shift: Float, width: Float = w): Brush =
        Brush.linearGradient(colors, Offset(shift * width, 0f), Offset(shift * width + width, width * 0.15f), TileMode.Repeated)

    fun down(a: Color, b: Color, c: Color): Brush = Brush.verticalGradient(listOf(a, b, c))

    fun shine(base: Color, light: Color): Brush {
        val x = -w + p * 2f * w
        return Brush.linearGradient(
            0f to base, 0.38f to base, 0.5f to light, 0.62f to base, 1f to base,
            start = Offset(x, 0f), end = Offset(x + w, w * 0.2f)
        )
    }

    val brush: Brush = when (code) {
        "name-rainbow-gradient" -> flow(Rainbow, wave * 0.12f)
        "name-rainbow-flow" -> flow(Rainbow, p)
        "name-ocean-blue" -> flow(listOf(Color(0xFF5CF2FF), Color(0xFF1E90FF), Color(0xFF4A6CFF), Color(0xFF5CF2FF)), wave * 0.3f)
        "name-purple-galaxy" -> flow(listOf(Color(0xFFD9A8FF), Color(0xFF8B3DFF), Color(0xFFFF8FE0), Color(0xFFD9A8FF)), p)
        "name-crimson-red" -> down(Color(0xFFFF8A8A), Color(0xFFFF1F3D), Color(0xFFC4001D))
        "name-golden-gradient" -> flow(listOf(Color(0xFFFFF1A8), Color(0xFFFFC83D), Color(0xFFC98F14), Color(0xFFFFF1A8)), wave * 0.2f)
        "name-silver-gradient" -> flow(listOf(Color.White, Color(0xFFAAB7C8), Color(0xFF7E8CA0), Color.White), wave * 0.2f)
        "name-neon-glow" -> SolidColor(Color(0xFFEFFFFF))
        "name-golden-shine" -> shine(Color(0xFFE0A92E), Color(0xFFFFFFF0))
        "name-ice-glow" -> down(Color.White, Color(0xFFBDEBFF), Color(0xFF5CC8FF))
        "name-electric-glow" -> SolidColor(Color.White)
        "name-fire-glow" -> down(Color(0xFFFFF3A0), Color(0xFFFF9D00), Color(0xFFFF3B00))
        "name-divine-light" -> down(Color.White, Color(0xFFFFF1C2), Color(0xFFFFD45A))
        "name-electric-pulse" -> flow(listOf(Color(0xFFBDF6FF), Color(0xFF00D9FF), Color(0xFFBDF6FF)), p)
        "name-holographic" -> flow(listOf(Color(0xFF9DFFF0), Color(0xFFC9A8FF), Color(0xFFFFB8E6), Color(0xFFFFF6B0), Color(0xFF9DFFF0)), -p, w * 0.6f)
        "name-shimmer" -> shine(Color(0xFF6FB6FF), Color.White)
        "name-glitch-text" -> SolidColor(Color.White)
        "name-shadow-wave" -> down(Color(0xFFE8E0FF), Color(0xFF9C8CC9), Color(0xFF6A55A8))
        "name-cosmic-flow" -> flow(listOf(Color(0xFF4F7DFF), Color(0xFFB04CFF), Color(0xFFFF4DA6), Color(0xFF35D6FF), Color(0xFF4F7DFF)), p)
        "name-eternal-legend" -> flow(Rainbow, p, w * 0.8f)
        else -> SolidColor(Color.White)
    }

    val glow: Color? = when (code) {
        "name-crimson-red" -> Color(0xFFFF1F3D)
        "name-neon-glow" -> Color(0xFF00E5FF)
        "name-ice-glow" -> Color(0xFF6FD3FF)
        "name-electric-glow" -> Color(0xFF2F8CFF)
        "name-fire-glow" -> Color(0xFFFF4A00)
        "name-divine-light" -> Color(0xFFFFC83D)
        "name-electric-pulse" -> Color(0xFF00B8FF)
        "name-golden-shine" -> Color(0xAAFFC83D)
        "name-purple-galaxy" -> Color(0xFF8B3DFF)
        "name-cosmic-flow" -> Color(0xFF6C3DFF)
        "name-eternal-legend" -> Color(0xFFFF9BE8)
        else -> null
    }
    val strength = if (code == "name-electric-pulse") beat * beat * beat else beat
    val style = TextStyle(
        brush = brush,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        shadow = glow?.let { Shadow(it, Offset.Zero, 8f + 20f * strength) }
    )

    Box(
        Modifier.drawBehind { nameDecor(code, p) }.padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (code == "name-glitch-text") {
            val step = (p * 30).toInt() % 30
            val broken = random(step, 1) > 0.65f
            val x = if (broken) 2f + random(step, 2) * 4f else 1f
            val y = if (broken) (random(step, 3) - 0.5f) * 4f else 0f
            NameCopy(name, style, Color(0xCCFF245A), -x, y)
            NameCopy(name, style, Color(0xCC00F0FF), x, -y)
        }
        if (code == "name-shadow-wave") {
            for (i in 3 downTo 1) {
                val a = NTAU * p - i * 0.9f
                NameCopy(name, style, Color(0xFF6A3DBA).copy(alpha = 0.65f - i * 0.15f), sin(a) * i * 2.5f, i * 1.2f)
            }
        }
        Text(name, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun NameCopy(name: String, style: TextStyle, color: Color, x: Float, y: Float) {
    Text(
        name, style = style.copy(brush = SolidColor(color), shadow = null),
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.offset(x.dp, y.dp)
    )
}

private fun random(a: Int, b: Int): Float {
    val x = sin(a * 12.9898f + b * 78.233f) * 43758.547f
    return x - floor(x)
}

private fun DrawScope.stars(p: Float, count: Int, color: Color) {
    for (i in 0 until count) {
        val shine = sin(NTAU * p * 2 + i * 1.9f).coerceAtLeast(0f)
        val c = Offset(random(i, 4) * size.width, if (i % 2 == 0) random(i, 5) * size.height * 0.3f else size.height * (0.7f + random(i, 5) * 0.3f))
        val l = 4.dp.toPx() * shine
        val tint = color.copy(alpha = shine)
        drawLine(tint, Offset(c.x - l, c.y), Offset(c.x + l, c.y), 1.dp.toPx())
        drawLine(tint, Offset(c.x, c.y - l), Offset(c.x, c.y + l), 1.dp.toPx())
    }
}

private fun DrawScope.rising(p: Float, count: Int, color: Color, dot: Float) {
    for (i in 0 until count) {
        val q = (p + random(i, 6)) % 1f
        drawCircle(
            color.copy(alpha = 1f - q), dot.dp.toPx() * (1f - q * 0.5f),
            Offset(random(i, 7) * size.width, size.height * (1f - q))
        )
    }
}

private fun DrawScope.bolt(p: Float, base: Float, seed: Int, color: Color) {
    val step = (p * 36).toInt() % 36
    val path = Path()
    for (j in 0..14) {
        val x = size.width * j / 14f
        val y = size.height * base + (random(step + seed, j) - 0.5f) * size.height * 0.3f
        if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color.copy(alpha = 0.45f), style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.nameDecor(code: String, p: Float) {
    when (code) {
        "name-purple-galaxy" -> stars(p, 10, Color.White)
        "name-ice-glow" -> {
            for (i in 0 until 9) {
                val q = (p + random(i, 8)) % 1f
                drawCircle(Color.White.copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)), 1.5.dp.toPx(), Offset(random(i, 9) * size.width, q * size.height))
            }
        }
        "name-electric-glow" -> {
            bolt(p, 0.14f, 11, Color(0xFF2F8CFF))
            bolt(p, 0.86f, 57, Color(0xFF2F8CFF))
        }
        "name-electric-pulse" -> if (sin(NTAU * p * 2) > 0.1f) bolt(p, 0.5f, 23, Color(0xFF00D9FF))
        "name-fire-glow" -> rising((p * 3) % 1f, 16, Color(0xFFFF8A00), 2.5f)
        "name-divine-light" -> {
            val c = Offset(size.width / 2f, size.height / 2f)
            for (i in 0 until 9) {
                val x = size.width * i / 8f
                val light = 0.12f + 0.2f * (0.5f + 0.5f * sin(NTAU * p + i * 1.4f))
                drawLine(Color(0xFFFFE9A0).copy(alpha = light), c, Offset(x, 0f), 2.dp.toPx())
            }
            rising(p, 8, Color(0xFFFFF1B0), 1.5f)
        }
        "name-shimmer" -> stars(p, 5, Color.White)
        "name-golden-shine" -> stars(p, 4, Color(0xFFFFF1B0))
        "name-cosmic-flow" -> {
            for (i in 0 until 14) {
                val a = NTAU * (p + i / 14f)
                val c = Offset(size.width / 2f + kotlin.math.cos(a) * size.width * 0.48f, size.height / 2f + sin(a) * size.height * 0.42f)
                drawCircle(Rainbow[(i + 3) % 7], 1.8.dp.toPx(), c)
            }
        }
        "name-eternal-legend" -> {
            stars(p, 10, Color(0xFFFFF1B0))
            rising((p * 2) % 1f, 10, Color(0xFF9DEBFF), 1.8f)
            if (sin(NTAU * p) > 0.6f) bolt(p, 0.88f, 71, Color(0xFFFF6FD8))
        }
    }
}
