package id.my.reikuroanime.app

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val TAU = (PI * 2).toFloat()
private const val BOX = 1.36f

// Border Common bergerak lebih pelan supaya halus.
private val CommonBorders = setOf(
    "border-sakura-dream", "border-nature-spirit", "border-butterfly-fantasy", "border-crystal-royal",
    "border-cyber-neon", "border-digital-glitch", "border-mechanical-gear"
)

// Avatar bulat dengan border di atasnya. Bagian tengah tetap transparan.
@Composable
fun BorderAvatar(code: String?, avatarUrl: String?, avatarSize: Dp) {
    val context = LocalContext.current
    val systemOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val full = avatarSize * BOX
    Box(Modifier.size(full), contentAlignment = Alignment.Center) {
        RemoteImage(avatarUrl, Modifier.size(avatarSize).clip(CircleShape))
        if (systemOn && !LiteMode.on) MovingBorder(code ?: "", full)
        else Canvas(Modifier.size(full)) { drawBorder(code ?: "", 0.15f) }
    }
}

@Composable
private fun MovingBorder(code: String, full: Dp) {
    val phase = rememberInfiniteTransition(label = "border").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (code in CommonBorders) 8000 else 4000, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(Modifier.size(full)) { drawBorder(code, phase.value) }
}

private fun DrawScope.drawBorder(code: String, p: Float) {
    val radius = size.minDimension / 2f / BOX
    when (code) {
        "border-thunder-lightning" -> thunder(radius, p)
        "border-inferno-flame" -> flame(radius, p)
        "border-galaxy-universe" -> galaxy(radius, p)
        "border-eternal-ice" -> ice(radius, p)
        "border-divine-glory" -> glory(radius, p)
        "border-shadow-abyss" -> abyss(radius, p)
        "border-sakura-dream" -> sakura(radius, p)
        "border-nature-spirit" -> nature(radius, p)
        "border-arcane-magic" -> arcane(radius, p)
        "border-dragon-emperor" -> dragon(radius, p)
        "border-butterfly-fantasy" -> butterfly(radius, p)
        "border-crystal-royal" -> crystal(radius, p)
        "border-cyber-neon" -> cyber(radius, p)
        "border-holographic-rainbow" -> holo(radius, p)
        "border-digital-glitch" -> glitch(radius, p)
        "border-mechanical-gear" -> gear(radius, p)
        "border-royal-monarch" -> royal(radius, p)
        "border-moonlight-celestial" -> moon(radius, p)
        "border-demon-overlord" -> demon(radius, p)
        "border-eternal-legend" -> eternal(radius, p)
        else -> drawCircle(BlueTheme.Cyan, radius, style = Stroke(radius * 0.05f))
    }
}

private fun DrawScope.at(angle: Float, r: Float): Offset =
    Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)

private fun noise(a: Int, b: Int): Float {
    val x = sin(a * 12.9898f + b * 78.233f) * 43758.547f
    return x - floor(x)
}

private fun DrawScope.glow(color: Color, r: Float, w: Float, strength: Float) {
    drawCircle(color.copy(alpha = 0.12f * strength), r, style = Stroke(w * 4f))
    drawCircle(color.copy(alpha = 0.25f * strength), r, style = Stroke(w * 2.3f))
    drawCircle(color, r, style = Stroke(w))
}

private fun DrawScope.thunder(radius: Float, p: Float) {
    val r = radius * 1.08f
    val pulse = 0.6f + 0.4f * sin(TAU * p * 4)
    glow(Color(0xFF1E8CFF), r, radius * 0.06f, pulse)
    val step = (p * 40).toInt() % 40
    for (i in 0 until 3) {
        val start = TAU * p + i * TAU / 3
        val path = Path()
        for (j in 0..12) {
            val jitter = (noise(step + i * 50, j) - 0.5f) * radius * 0.34f
            val point = at(start + j * 0.13f, r + jitter)
            if (j == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        drawPath(path, Color(0x6600D9FF), style = Stroke(radius * 0.11f, cap = StrokeCap.Round))
        drawPath(path, Color.White, style = Stroke(radius * 0.028f, cap = StrokeCap.Round))
    }
    for (i in 0 until 10) {
        val a = noise(i, step / 4) * TAU
        val from = r + noise(i, 7) * radius * 0.12f
        drawLine(
            Color(0xFFB9E5FF).copy(alpha = noise(i, step)),
            at(a, from), at(a + 0.05f, from + radius * 0.13f), radius * 0.025f
        )
    }
}

private fun DrawScope.flameTongues(r: Float, p: Float, width: Float, height: Float, count: Int, color: Color) {
    for (i in 0 until count) {
        val a = TAU * i / count + TAU * p
        val wave = 0.5f + 0.5f * sin(TAU * p * 7 + i * 1.7f)
        val tip = at(a + 0.16f, r + height * (0.4f + 0.6f * wave))
        val left = at(a - width, r)
        val right = at(a + width, r)
        val c1 = at(a - width * 0.3f, r + height * 0.55f)
        val c2 = at(a + width, r + height * 0.3f)
        val path = Path()
        path.moveTo(left.x, left.y)
        path.quadraticTo(c1.x, c1.y, tip.x, tip.y)
        path.quadraticTo(c2.x, c2.y, right.x, right.y)
        path.close()
        drawPath(path, color)
    }
}

private fun DrawScope.flame(radius: Float, p: Float) {
    val r = radius * 1.04f
    glow(Color(0xFFFF5A00), r, radius * 0.08f, 0.8f + 0.2f * sin(TAU * p * 5))
    flameTongues(r, p, 0.13f, radius * 0.30f, 26, Color(0xCCFF4A00))
    flameTongues(r, p, 0.09f, radius * 0.18f, 26, Color(0xFFFFB300))
    drawCircle(Color(0xFFFFE9A0), r, style = Stroke(radius * 0.03f))
    for (i in 0 until 10) {
        val q = (p * 3 + noise(i, 1)) % 1f
        val a = noise(i, 2) * TAU + q * 0.5f
        drawCircle(Color(0xFFFFC24A).copy(alpha = 1f - q), radius * 0.028f, at(a, r + q * radius * 0.29f))
    }
}

private fun DrawScope.galaxy(radius: Float, p: Float) {
    val r = radius * 1.10f
    glow(Color(0x558A4DFF), r, radius * 0.11f, 1f)
    rotate(p * 360f) {
        drawCircle(
            Brush.sweepGradient(
                listOf(Color(0xFF5B2BD6), Color(0xFFFF6FD8), Color(0xFF087BFF), Color(0xFF1B1464), Color(0xFF5B2BD6)),
                center
            ),
            r, style = Stroke(radius * 0.14f)
        )
    }
    for (i in 0 until 48) {
        val k = i % 24
        val a = TAU * p + (i / 24) * PI.toFloat() + k * 0.12f
        drawCircle(
            Color.White.copy(alpha = 0.85f - k * 0.03f),
            radius * (0.035f - k * 0.0009f),
            at(a, radius * 1.02f + k * radius * 0.011f)
        )
    }
    for (i in 0 until 8) {
        val shine = 0.5f + 0.5f * sin(TAU * p * 3 + i * 2.1f)
        val c = at(noise(i, 3) * TAU, radius * (1.08f + noise(i, 4) * 0.2f))
        val l = radius * 0.08f * shine
        val color = Color.White.copy(alpha = shine)
        drawLine(color, Offset(c.x - l, c.y), Offset(c.x + l, c.y), radius * 0.018f)
        drawLine(color, Offset(c.x, c.y - l), Offset(c.x, c.y + l), radius * 0.018f)
    }
}

private fun DrawScope.ice(radius: Float, p: Float) {
    val r = radius * 1.07f
    glow(Color(0xFF7FD8FF), r, radius * 0.09f, 0.75f + 0.25f * sin(TAU * p * 2))
    for (i in 0 until 26) {
        val a = TAU * i / 26
        val h = radius * (0.08f + 0.2f * noise(i, 5))
        val light = 0.55f + 0.45f * sin(a - TAU * p)
        val tip = at(a, r + h)
        val left = at(a - 0.09f, r + radius * 0.02f)
        val back = at(a, r - radius * 0.06f)
        val right = at(a + 0.09f, r + radius * 0.02f)
        val path = Path()
        path.moveTo(tip.x, tip.y)
        path.lineTo(left.x, left.y)
        path.lineTo(back.x, back.y)
        path.lineTo(right.x, right.y)
        path.close()
        drawPath(path, Color(0xFFCDF3FF).copy(alpha = 0.45f + 0.55f * light))
    }
    drawArc(
        Color.White, p * 360f, 55f, false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2),
        style = Stroke(radius * 0.06f, cap = StrokeCap.Round)
    )
    for (i in 0 until 9) {
        val q = (p + noise(i, 6)) % 1f
        drawCircle(
            Color.White.copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)),
            radius * 0.026f, at(noise(i, 8) * TAU, r + q * radius * 0.26f)
        )
    }
}

private fun DrawScope.glory(radius: Float, p: Float) {
    val r = radius * 1.08f
    for (i in 0 until 24) {
        val a = TAU * i / 24 + TAU * p / 4
        val wave = 0.5f + 0.5f * sin(TAU * p * 3 + i * PI.toFloat() / 2)
        drawLine(
            Color(0xFFFFE08A).copy(alpha = 0.3f + 0.6f * wave),
            at(a, r), at(a, r + radius * (0.1f + 0.15f * wave)), radius * 0.035f, StrokeCap.Round
        )
    }
    glow(Color(0xFFFFC83D), r, radius * 0.09f, 0.8f + 0.2f * sin(TAU * p * 2))
    drawCircle(Color(0xFFFFF6D0), r, style = Stroke(radius * 0.025f))
    drawArc(
        Color.White, p * 720f, 45f, false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2),
        style = Stroke(radius * 0.07f, cap = StrokeCap.Round)
    )
    for (i in 0 until 8) {
        val q = (p * 2 + noise(i, 11)) % 1f
        drawCircle(
            Color(0xFFFFF1B0).copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)),
            radius * 0.03f, at(noise(i, 12) * TAU, r + q * radius * 0.25f)
        )
    }
}

private fun DrawScope.abyss(radius: Float, p: Float) {
    val r = radius * 1.08f
    glow(Color(0xFF3A1466), r, radius * 0.12f, 1f)
    for (layer in 0 until 3) {
        val path = Path()
        val dir = if (layer == 1) -1 else 1
        for (j in 0..72) {
            val a = TAU * j / 72
            val wave = sin(a * (5 + layer) + dir * TAU * p * (layer + 1))
            val point = at(a, r + wave * radius * 0.08f)
            if (j == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        drawPath(path, Color(0xFF8B3DFF).copy(alpha = 0.7f - layer * 0.18f), style = Stroke(radius * (0.04f + layer * 0.03f)))
    }
    for (i in 0 until 14) {
        val q = (p + noise(i, 13)) % 1f
        drawCircle(
            Color(0xFF1A0630).copy(alpha = (1f - q) * 0.9f),
            radius * (0.04f + 0.05f * q), at(noise(i, 14) * TAU + q, r + q * radius * 0.18f)
        )
    }
    for (i in 0 until 8) {
        val q = (p * 2 + noise(i, 15)) % 1f
        drawCircle(Color(0xFFD9A8FF).copy(alpha = 1f - q), radius * 0.022f, at(noise(i, 16) * TAU - q, r + q * radius * 0.25f))
    }
}

private fun DrawScope.petal(c: Offset, angle: Float, length: Float, color: Color) {
    val dx = cos(angle) * length
    val dy = sin(angle) * length
    val path = Path()
    path.moveTo(c.x, c.y)
    path.quadraticTo(c.x + dx * 0.5f - dy * 0.6f, c.y + dy * 0.5f + dx * 0.6f, c.x + dx, c.y + dy)
    path.quadraticTo(c.x + dx * 0.5f + dy * 0.6f, c.y + dy * 0.5f - dx * 0.6f, c.x, c.y)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.shape(color: Color, a: Offset, b: Offset, c: Offset) {
    val path = Path()
    path.moveTo(a.x, a.y)
    path.lineTo(b.x, b.y)
    path.lineTo(c.x, c.y)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.arcane(radius: Float, p: Float) {
    val inner = radius * 1.05f
    val outer = radius * 1.25f
    glow(Color(0xFF9B5CFF), inner, radius * 0.04f, 0.8f + 0.2f * sin(TAU * p * 3))
    drawCircle(Color(0xFFC9A6FF), outer, style = Stroke(radius * 0.022f))
    for (i in 0 until 12) {
        val a = TAU * i / 12 + TAU * p / 2
        val color = Color(0xFFEBDCFF).copy(alpha = 0.55f + 0.45f * sin(TAU * p * 2 + i))
        val low = radius * 1.09f
        val high = radius * 1.21f
        drawLine(color, at(a, low), at(a, high), radius * 0.022f)
        drawLine(color, at(a, high), at(a + 0.1f, radius * 1.15f), radius * 0.022f)
        if (i % 2 == 0) drawLine(color, at(a - 0.09f, low), at(a + 0.09f, radius * 1.15f), radius * 0.022f)
    }
    for (turn in 0 until 2) {
        val start = -TAU * p / 3 + turn * PI.toFloat() / 3
        val corners = Array(3) { at(start + TAU * it / 3, inner) }
        for (k in 0 until 3) drawLine(Color(0x66B889FF), corners[k], corners[(k + 1) % 3], radius * 0.015f)
    }
    for (i in 0 until 6) {
        val c = at(TAU * i / 6 - TAU * p, outer)
        drawCircle(Color(0x669B5CFF), radius * 0.07f, c)
        drawCircle(Color.White, radius * 0.03f, c)
    }
}

private fun DrawScope.dragon(radius: Float, p: Float) {
    val r = radius * 1.11f
    val head = TAU * p
    glow(Color(0xFFB3261E), r, radius * 0.035f, 0.8f + 0.2f * sin(TAU * p * 4))
    fun h(x: Float, y: Float) = at(head + x, r + y * radius)
    fun body(i: Int) = at(head - i * 0.09f, r + sin(i * 0.45f - TAU * p * 6) * radius * 0.04f)
    for (i in 54 downTo 1) {
        val w = radius * (0.17f - i * 0.0028f)
        if (i % 3 == 0) {
            val a = head - i * 0.09f
            shape(Color(0xFFFF5A2B), at(a + 0.06f, r + w * 0.4f), at(a - 0.06f, r + w * 1.25f), at(a - 0.05f, r + w * 0.4f))
        }
        drawLine(Color(0xFF8A4B08), body(i), body(i - 1), w, StrokeCap.Round)
        drawLine(Color(0xFFE8A81E), body(i), body(i - 1), w * 0.72f, StrokeCap.Round)
        drawLine(Color(0xFFFFE58A), body(i), body(i - 1), w * 0.22f, StrokeCap.Round)
        if (i % 2 == 0) drawCircle(Color(0xFF8A4B08), w * 0.13f, body(i))
    }
    for (i in intArrayOf(8, 30)) {
        val a = head - i * 0.09f
        for (k in -1..1) drawLine(Color(0xFFFFC83D), at(a, r - radius * 0.05f), at(a + k * 0.07f, r - radius * 0.17f), radius * 0.025f, StrokeCap.Round)
    }
    shape(Color(0xFFFFF1B0), h(0f, 0.08f), h(-0.3f, 0.22f), h(0.08f, 0.1f))
    shape(Color(0xFFFFD766), h(0.08f, 0.09f), h(-0.14f, 0.23f), h(0.15f, 0.08f))
    shape(Color(0xFFE8A81E), h(-0.05f, 0.12f), h(0.2f, 0.09f), h(-0.05f, -0.02f))
    shape(Color(0xFFFFC83D), h(0.2f, 0.09f), h(0.36f, 0.02f), h(-0.02f, -0.01f))
    shape(Color(0xFFC9820F), h(-0.02f, -0.04f), h(0.29f, -0.11f), h(0f, -0.13f))
    drawCircle(Color.White, radius * 0.036f, h(0.11f, 0.055f))
    drawCircle(Color(0xFFE5261F), radius * 0.022f, h(0.115f, 0.055f))
    val swing = sin(TAU * p * 8) * 0.04f
    for (side in floatArrayOf(0.17f, -0.2f)) {
        val whisker = Path()
        val start = h(0.3f, if (side > 0) 0.04f else -0.08f)
        val mid = h(0.24f, side + swing)
        val end = h(0.02f, side - swing)
        whisker.moveTo(start.x, start.y)
        whisker.quadraticTo(mid.x, mid.y, end.x, end.y)
        drawPath(whisker, Color(0xFFFFF1B0), style = Stroke(radius * 0.018f, cap = StrokeCap.Round))
    }
    for (i in 0 until 9) {
        val q = (p * 4 + noise(i, 21)) % 1f
        drawCircle(
            Color(0xFFFF7A1A).copy(alpha = 1f - q),
            radius * (0.02f + q * 0.04f), h(0.36f + q * 0.35f, (noise(i, 22) - 0.5f) * q * 0.28f)
        )
    }
}

private fun DrawScope.arcRing(color: Color, r: Float, start: Float, sweep: Float, width: Float) {
    drawArc(
        color, start, sweep, false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2),
        style = Stroke(width, cap = StrokeCap.Round)
    )
}

private fun DrawScope.rainbowRing(r: Float, width: Float, degrees: Float) {
    rotate(degrees) {
        drawCircle(
            Brush.sweepGradient(
                listOf(Color(0xFFFF4D6D), Color(0xFFFFB703), Color(0xFFB8F35A), Color(0xFF00D9FF), Color(0xFF6C63FF), Color(0xFFFF6FD8), Color(0xFFFF4D6D)),
                center
            ),
            r, style = Stroke(width)
        )
    }
}

private fun DrawScope.twinkle(c: Offset, l: Float, color: Color) {
    drawLine(color, Offset(c.x - l, c.y), Offset(c.x + l, c.y), l * 0.24f, StrokeCap.Round)
    drawLine(color, Offset(c.x, c.y - l), Offset(c.x, c.y + l), l * 0.24f, StrokeCap.Round)
}

private fun DrawScope.holo(radius: Float, p: Float) {
    val r = radius * 1.09f
    drawCircle(Color.White.copy(alpha = 0.14f), r, style = Stroke(radius * 0.3f))
    rainbowRing(r, radius * 0.14f, p * 360f)
    rainbowRing(radius * 1.23f, radius * 0.03f, -p * 720f)
    for (i in 0 until 2) arcRing(Color.White.copy(alpha = 0.85f), r, p * 720f + i * 180f, 28f, radius * 0.05f)
    for (i in 0 until 7) {
        val shine = sin(TAU * p * 3 + i * 1.7f).coerceAtLeast(0f)
        twinkle(at(noise(i, 31) * TAU, radius * (1.08f + noise(i, 32) * 0.18f)), radius * 0.1f * shine, Color.White.copy(alpha = shine))
    }
}

private fun DrawScope.royal(radius: Float, p: Float) {
    val r = radius * 1.07f
    glow(Color(0xFFFFC83D), r, radius * 0.08f, 0.8f + 0.2f * sin(TAU * p * 2))
    drawCircle(Color(0xFFB57A12), r + radius * 0.1f, style = Stroke(radius * 0.025f))
    for (i in 0 until 12) {
        val c = at(TAU * i / 12 + TAU * p / 3, r)
        drawCircle(if (i % 2 == 0) Color(0xFFE5264F) else Color(0xFF2F8CFF), radius * 0.042f, c)
    }
    arcRing(Color.White, r, p * 360f, 40f, radius * 0.05f)
    fun pt(x: Float, y: Float) = Offset(center.x + x * radius, center.y + y * radius)
    val gold = Color(0xFFFFD45A)
    shape(gold, pt(-0.36f, -1.02f), pt(-0.4f, -1.27f), pt(-0.12f, -1.02f))
    shape(gold, pt(-0.2f, -1.02f), pt(0f, -1.33f), pt(0.2f, -1.02f))
    shape(gold, pt(0.12f, -1.02f), pt(0.4f, -1.27f), pt(0.36f, -1.02f))
    drawLine(Color(0xFFC98F14), pt(-0.36f, -1.01f), pt(0.36f, -1.01f), radius * 0.09f, StrokeCap.Round)
    drawCircle(Color(0xFFE5264F), radius * 0.04f, pt(0f, -1.09f))
    val shine = sin(TAU * p * 2).coerceAtLeast(0f)
    twinkle(pt(0f, -1.27f), radius * 0.12f * shine, Color.White.copy(alpha = shine))
}

private fun DrawScope.moon(radius: Float, p: Float) {
    val r = radius * 1.08f
    glow(Color(0xFF6E8BFF), r, radius * 0.04f, 0.75f + 0.25f * sin(TAU * p * 2))
    arcRing(Color(0xFFDDE6FF), r, p * 360f + 180f, 110f, radius * 0.05f)
    val c = at(TAU * p - PI.toFloat() / 2, r)
    val m = radius * 0.19f
    drawCircle(Color(0x44FFF3B0), m * 1.3f, c)
    val path = Path()
    for (j in 0..16) {
        val t = -PI.toFloat() / 2 + PI.toFloat() * j / 16
        val x = c.x + cos(t) * m
        val y = c.y + sin(t) * m
        if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    for (j in 16 downTo 0) {
        val t = -PI.toFloat() / 2 + PI.toFloat() * j / 16
        path.lineTo(c.x + cos(t) * m * 0.35f, c.y + sin(t) * m)
    }
    path.close()
    drawPath(path, Color(0xFFFFF3B0))
    for (i in 0 until 12) {
        val shine = 0.5f + 0.5f * sin(TAU * p * 3 + i * 2.3f)
        twinkle(
            at(TAU * i / 12 + noise(i, 36) * 0.4f, radius * (1.1f + noise(i, 37) * 0.17f)),
            radius * (0.03f + 0.05f * noise(i, 38)), Color.White.copy(alpha = shine)
        )
    }
}

private fun DrawScope.demon(radius: Float, p: Float) {
    val r = radius * 1.05f
    glow(Color(0xFFE00024), r, radius * 0.08f, 0.7f + 0.3f * sin(TAU * p * 6))
    flameTongues(r, p, 0.14f, radius * 0.27f, 22, Color(0xCC5A0010))
    flameTongues(r, p, 0.09f, radius * 0.16f, 22, Color(0xCCFF1F3D))
    drawCircle(Color(0xFF14000A), r, style = Stroke(radius * 0.045f))
    fun pt(x: Float, y: Float) = Offset(center.x + x * radius, center.y + y * radius)
    for (side in floatArrayOf(-1f, 1f)) {
        val horn = Path()
        val a = pt(side * 0.38f, -0.98f)
        val b = pt(side * 0.98f, -0.92f)
        val tip = pt(side * 0.78f, -1.3f)
        val d = pt(side * 0.74f, -0.98f)
        val e = pt(side * 0.6f, -0.72f)
        horn.moveTo(a.x, a.y)
        horn.quadraticTo(d.x, d.y, tip.x, tip.y)
        horn.quadraticTo(b.x, b.y, e.x, e.y)
        horn.close()
        drawPath(horn, Color(0xFF2A0009))
        drawPath(horn, Color(0xFFFF3B55), style = Stroke(radius * 0.025f))
    }
    for (i in 0 until 9) {
        val q = (p * 3 + noise(i, 39)) % 1f
        drawCircle(Color(0xFFFF4A5E).copy(alpha = 1f - q), radius * 0.028f, at(noise(i, 41) * TAU, r + q * radius * 0.28f))
    }
}

private fun DrawScope.eternal(radius: Float, p: Float) {
    val r = radius * 1.07f
    val flap = sin(TAU * p * 2) * 0.12f
    for (k in 0 until 5) {
        val long = radius * (0.31f - k * 0.03f)
        val color = Color.hsv((p * 360f + k * 45f) % 360f, 0.45f, 1f)
        val right = -0.25f + k * 0.2f
        val left = PI.toFloat() + 0.25f - k * 0.2f
        petal(at(right, r), right - 0.45f + flap, long, color)
        petal(at(left, r), left + 0.45f - flap, long, color)
    }
    drawCircle(Color.White.copy(alpha = 0.18f), r, style = Stroke(radius * 0.26f))
    rainbowRing(r, radius * 0.12f, p * 360f)
    drawCircle(Color(0xFFFFF6D0), r, style = Stroke(radius * 0.022f))
    val step = (p * 40).toInt() % 40
    for (i in 0 until 2) {
        val start = -TAU * p * 2 + i * PI.toFloat()
        val path = Path()
        for (j in 0..10) {
            val point = at(start + j * 0.12f, r + (noise(step + i * 50, j) - 0.5f) * radius * 0.3f)
            if (j == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        drawPath(path, Color.White, style = Stroke(radius * 0.025f, cap = StrokeCap.Round))
    }
    for (i in 0 until 10) {
        val shine = sin(TAU * p * 3 + i * 1.9f).coerceAtLeast(0f)
        twinkle(at(noise(i, 42) * TAU, radius * (1.1f + noise(i, 43) * 0.19f)), radius * 0.1f * shine, Color(0xFFFFF1B0).copy(alpha = shine))
    }
}

// ---------- Border Common ----------

// Cincin bertingkat: bayangan, badan, garis terang, dan pantulan yang berputar pelan.
private fun DrawScope.bevel(r: Float, w: Float, dark: Color, mid: Color, light: Color, p: Float) {
    drawCircle(dark, r, style = Stroke(w * 1.6f))
    drawCircle(mid, r, style = Stroke(w))
    drawCircle(light.copy(alpha = 0.85f), r - w * 0.24f, style = Stroke(w * 0.22f))
    arcRing(Color.White.copy(alpha = 0.22f), r, p * 360f - 100f, 70f, w * 0.7f)
    arcRing(Color.White.copy(alpha = 0.6f), r, p * 360f - 78f, 26f, w * 0.34f)
    arcRing(light.copy(alpha = 0.45f), r, p * 360f + 85f, 40f, w * 0.34f)
}

// Kilau yang hanya lewat sesekali.
private fun DrawScope.shimmer(r: Float, w: Float, p: Float) {
    val q = p / 0.22f
    if (q >= 1f) return
    val a = sin(q * PI.toFloat()).coerceIn(0f, 1f)
    val start = -210f + q * 300f
    arcRing(Color.White.copy(alpha = 0.28f * a), r, start, 55f, w * 2.2f)
    arcRing(Color.White.copy(alpha = 0.9f * a), r, start + 18f, 20f, w * 0.7f)
}

private fun DrawScope.blossom(c: Offset, turn: Float, size: Float) {
    drawCircle(Color(0x40FF8FC7), size * 1.15f, c)
    for (k in 0 until 5) {
        val a = TAU * k / 5 + turn
        petal(c, a, size, Color(0xFFFF9CCB))
        petal(c, a, size * 0.72f, Color(0xFFFFD3E8))
        drawLine(Color(0x99E0609A), c, Offset(c.x + cos(a) * size * 0.5f, c.y + sin(a) * size * 0.5f), size * 0.06f, StrokeCap.Round)
    }
    drawCircle(Color(0xFFE8A070), size * 0.24f, c)
    drawCircle(Color(0xFFFFEBA0), size * 0.14f, c)
}

private fun DrawScope.sakura(radius: Float, p: Float) {
    val r = radius * 1.09f
    glow(Color(0xFFFF8FC7), r, radius * 0.035f, 0.8f + 0.2f * sin(TAU * p * 3))
    bevel(r, radius * 0.06f, Color(0xFF7A3150), Color(0xFFE8A0A8), Color(0xFFFFE3D6), p)
    drawCircle(Color(0x88FFC4DD), r + radius * 0.08f, style = Stroke(radius * 0.012f))
    shimmer(r, radius * 0.06f, p)
    for (i in 0 until 12) {
        val c = at(TAU * (i + 0.5f) / 12 + TAU * p / 3, r + radius * 0.07f)
        drawCircle(Color(0xFFFF9CCB), radius * 0.024f, c)
        drawCircle(Color.White, radius * 0.01f, c)
    }
    for (i in 0 until 6) {
        val big = i % 2 == 0
        blossom(at(TAU * i / 6 + TAU * p / 3, r), TAU * p * (if (big) 0.4f else -0.4f), radius * (if (big) 0.165f else 0.11f))
    }
    for (i in 0 until 10) {
        val q = (p * 2 + noise(i, 17)) % 1f
        val c = at(noise(i, 18) * TAU + q * 0.8f, r + q * radius * 0.18f)
        petal(c, TAU * q + i, radius * 0.085f, Color(0xFFFFB7D9).copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)))
    }
}

private fun DrawScope.leaf(c: Offset, angle: Float, length: Float, dark: Color, light: Color) {
    val tip = Offset(c.x + cos(angle) * length, c.y + sin(angle) * length)
    petal(c, angle, length, dark)
    petal(c, angle, length * 0.78f, light)
    drawLine(Color(0xCC1D5B34), c, tip, length * 0.055f, StrokeCap.Round)
}

private fun DrawScope.nature(radius: Float, p: Float) {
    val r = radius * 1.09f
    glow(Color(0xFF1FA35C), r, radius * 0.03f, 0.8f + 0.2f * sin(TAU * p * 3))
    val vines = listOf(Color(0xFF5C3A1C), Color(0xFF9A6A35), Color(0xFF2E8B57))
    vines.forEachIndexed { v, color ->
        val path = Path()
        for (j in 0..96) {
            val a = TAU * j / 96
            val point = at(a, r + sin(a * 9 + v * TAU / 3) * radius * 0.045f)
            if (j == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        drawPath(path, color, style = Stroke(radius * (if (v == 2) 0.028f else 0.046f)))
    }
    shimmer(r, radius * 0.06f, p)
    for (i in 0 until 16) {
        val a = TAU * i / 16
        val sway = sin(TAU * p * 3 + i * 1.3f) * 0.22f
        val side = if (i % 2 == 0) 0.75f else -0.75f
        val long = radius * (if (i % 4 < 2) 0.19f else 0.13f)
        leaf(
            at(a, r), a + side + sway, long,
            if (i % 2 == 0) Color(0xFF23804A) else Color(0xFF5E9E34),
            if (i % 2 == 0) Color(0xFF55E08A) else Color(0xFFB2EA6B)
        )
    }
    for (i in 0 until 5) {
        val c = at(TAU * i / 5 + 0.3f, r)
        val shine = sin(TAU * p * 2 + i * 1.7f).coerceAtLeast(0f)
        drawCircle(Color(0xCC9BE8FF), radius * 0.033f, c)
        drawCircle(Color.White, radius * 0.012f, Offset(c.x - radius * 0.01f, c.y - radius * 0.01f))
        twinkle(c, radius * 0.08f * shine, Color.White.copy(alpha = shine))
    }
    for (i in 0 until 8) {
        val q = (p * 2 + noise(i, 19)) % 1f
        val c = at(noise(i, 20) * TAU - q * 0.6f, r + q * radius * 0.23f)
        val a = sin(q * PI.toFloat()).coerceIn(0f, 1f)
        drawCircle(Color(0xFFD8FF9A).copy(alpha = 0.3f * a), radius * 0.055f, c)
        drawCircle(Color(0xFFF4FFC8).copy(alpha = a), radius * 0.022f, c)
    }
}

private fun DrawScope.butterfly(radius: Float, p: Float) {
    val r = radius * 1.14f
    val ring = radius * 1.06f
    glow(Color(0xFF4FC3FF), ring, radius * 0.028f, 0.8f + 0.2f * sin(TAU * p * 3))
    bevel(ring, radius * 0.055f, Color(0xFF27336B), Color(0xFF7FA8FF), Color(0xFFE4F6FF), p)
    drawCircle(Color(0x88D59BFF), ring + radius * 0.075f, style = Stroke(radius * 0.012f))
    shimmer(ring, radius * 0.055f, p)
    for (i in 0 until 20) {
        val shine = 0.5f + 0.5f * sin(TAU * p * 4 + i * 1.8f)
        drawCircle(Color(0xFFE6D9FF).copy(alpha = 0.25f + 0.6f * shine), radius * 0.013f, at(TAU * i / 20, ring + radius * 0.075f))
    }
    val wings = listOf(Color(0xFF5FD4FF), Color(0xFFB98BFF), Color(0xFF8FB4FF))
    for (i in 0 until 5) {
        val a = TAU * i / 5 + TAU * p
        val c = at(a, r + sin(TAU * p * 6 + i) * radius * 0.035f)
        val flap = 0.55f + 0.45f * kotlin.math.abs(sin(TAU * p * 12 + i * 1.3f))
        val face = a + PI.toFloat() / 2
        val color = wings[i % 3]
        for (k in 1..5) drawCircle(color.copy(alpha = 0.55f - k * 0.09f), radius * (0.022f - k * 0.002f), at(a - k * 0.11f, r))
        drawCircle(color.copy(alpha = 0.22f), radius * 0.14f, c)
        for (side in intArrayOf(-1, 1)) {
            val up = face + side * 1.2f * flap
            val down = face + side * 2.3f * flap
            petal(c, up, radius * 0.18f, color)
            petal(c, up, radius * 0.11f, Color(0xFFE8F8FF))
            petal(c, down, radius * 0.12f, color.copy(alpha = 0.8f))
            petal(c, down, radius * 0.065f, Color(0xFFF1E4FF))
            val feeler = face + side * 0.35f
            drawLine(Color(0xFFE8F8FF), c, Offset(c.x + cos(feeler) * radius * 0.11f, c.y + sin(feeler) * radius * 0.11f), radius * 0.01f, StrokeCap.Round)
        }
        drawLine(
            Color.White,
            Offset(c.x - cos(face) * radius * 0.055f, c.y - sin(face) * radius * 0.055f),
            Offset(c.x + cos(face) * radius * 0.045f, c.y + sin(face) * radius * 0.045f),
            radius * 0.03f, StrokeCap.Round
        )
    }
}

private fun DrawScope.crystal(radius: Float, p: Float) {
    val r = radius * 1.11f
    glow(Color(0xFF5AA9FF), r, radius * 0.03f, 0.8f + 0.2f * sin(TAU * p * 3))
    bevel(r, radius * 0.07f, Color(0xFF26466E), Color(0xFFA9C4E4), Color(0xFFF4FAFF), p)
    drawCircle(Color(0x99CFE6FF), r - radius * 0.085f, style = Stroke(radius * 0.012f))
    shimmer(r, radius * 0.07f, p)
    for (i in 0 until 16) {
        val a = TAU * i / 16
        val big = i % 4 == 0
        val mid = i % 4 == 2
        val high = radius * (if (big) 0.22f else if (mid) 0.15f else 0.09f)
        val wide = if (big) 0.12f else if (mid) 0.09f else 0.06f
        val light = 0.5f + 0.5f * sin(a - TAU * p * 2)
        val top = at(a, r + high)
        val left = at(a - wide, r)
        val right = at(a + wide, r)
        val bottom = at(a, r - radius * 0.08f)
        val core = at(a, r + high * 0.18f)
        shape(Color(0xFF4F93E0), top, left, bottom)
        shape(Color(0xFF7A78D8), top, right, bottom)
        shape(Color(0xFFBFE6FF).copy(alpha = 0.4f + 0.6f * light), top, left, core)
        shape(Color(0xFFE6D9FF).copy(alpha = 1f - 0.6f * light), top, right, core)
        shape(Color.White.copy(alpha = 0.15f + 0.45f * light), core, left, bottom)
        drawLine(Color.White.copy(alpha = 0.8f), top, core, radius * 0.01f)
    }
    for (i in 0 until 4) {
        val shine = sin(TAU * (p * 3 - i / 4f)).coerceAtLeast(0f)
        twinkle(at(TAU * i / 4, r + radius * 0.2f), radius * 0.11f * shine * shine, Color.White.copy(alpha = shine))
    }
}

private fun DrawScope.cyber(radius: Float, p: Float) {
    val inner = radius * 1.07f
    val outer = radius * 1.22f
    val cyan = Color(0xFF00D9FF)
    val pink = Color(0xFFFF2BD6)
    glow(cyan, inner, radius * 0.03f, 0.8f + 0.2f * sin(TAU * p * 6))
    bevel(inner, radius * 0.055f, Color(0xFF06314A), cyan, Color(0xFFE5FDFF), p)
    shimmer(inner, radius * 0.055f, p)
    for (i in 0 until 36) arcRing(Color(0x889FF4FF), inner + radius * 0.07f, p * 360f + i * 10f, 3f, radius * 0.025f)
    drawCircle(Color(0x3300D9FF), outer, style = Stroke(radius * 0.012f))
    for (i in 0 until 3) {
        val start = -p * 360f + i * 120f
        arcRing(Color(0x44FF2BD6), outer, start, 68f, radius * 0.11f)
        arcRing(pink, outer, start, 68f, radius * 0.032f)
        arcRing(Color(0xFFFFC8F3), outer + radius * 0.045f, start + 16f, 30f, radius * 0.012f)
        for (end in floatArrayOf(start, start + 68f)) {
            val c = at(end * PI.toFloat() / 180f, outer)
            drawCircle(pink, radius * 0.034f, c)
            drawCircle(Color.White, radius * 0.014f, c)
        }
    }
    for (i in 0 until 4) {
        val a = TAU * i / 4 + PI.toFloat() / 4
        val from = at(a, inner + radius * 0.06f)
        val elbow = at(a, inner + radius * 0.13f)
        val end = at(a + 0.13f, outer - radius * 0.01f)
        drawLine(Color(0xCC9FF4FF), from, elbow, radius * 0.016f, StrokeCap.Round)
        drawLine(Color(0xCC9FF4FF), elbow, end, radius * 0.016f, StrokeCap.Round)
        val beat = 0.5f + 0.5f * sin(TAU * p * 4 + i * PI.toFloat() / 2)
        drawCircle(cyan.copy(alpha = 0.35f * beat), radius * 0.06f, end)
        drawCircle(Color.White.copy(alpha = 0.4f + 0.6f * beat), radius * 0.022f, end)
    }
    for (i in 0 until 2) {
        val head = TAU * p * 2 + i * PI.toFloat()
        for (k in 0 until 7) drawCircle(Color(0xFFBFF8FF).copy(alpha = 1f - k / 7f), radius * (0.03f - k * 0.003f), at(head - k * 0.06f, outer))
    }
}

private fun DrawScope.glitch(radius: Float, p: Float) {
    val r = radius * 1.1f
    val step = (p * 64).toInt() % 64
    val broken = step % 16 < 3
    val cyan = Color(0xFF00F0FF)
    val red = Color(0xFFFF245A)
    val shift = radius * (if (broken) 0.05f + noise(step, 34) * 0.055f else 0.022f + 0.008f * sin(TAU * p * 8))
    drawCircle(Color(0x22FFFFFF), r, style = Stroke(radius * 0.16f))
    drawCircle(red.copy(alpha = 0.8f), r, Offset(center.x - shift, center.y), style = Stroke(radius * 0.058f))
    drawCircle(cyan.copy(alpha = 0.8f), r, Offset(center.x + shift, center.y), style = Stroke(radius * 0.058f))
    bevel(r, radius * 0.032f, Color(0xFF1A1030), Color(0xFFDDE7FF), Color.White, p)
    shimmer(r, radius * 0.04f, p)
    for (i in 0 until 3) {
        arcRing(if (i == 1) red else cyan, r + radius * 0.1f, -p * 360f + i * 120f, 34f, radius * 0.018f)
        arcRing(Color(0x99FFFFFF), r + radius * 0.1f, -p * 360f + i * 120f + 40f, 5f, radius * 0.018f)
    }
    // Garis pindai hanya di tepi, tidak melewati wajah.
    val q = (p * 3) % 1f
    val dy = (q * 2 - 1) * r
    val dx = kotlin.math.sqrt((r * r - dy * dy).coerceAtLeast(0f))
    for (side in floatArrayOf(-1f, 1f)) {
        val x = center.x + side * dx
        drawLine(cyan.copy(alpha = 0.85f), Offset(x - radius * 0.08f, center.y + dy), Offset(x + radius * 0.08f, center.y + dy), radius * 0.022f, StrokeCap.Round)
    }
    if (broken) for (i in 0 until 6) {
        val c = at(noise(step, 40 + i) * TAU, r)
        val w = radius * (0.1f + noise(step, 50 + i) * 0.18f)
        drawRect(if (i % 2 == 0) cyan else red, topLeft = Offset(c.x - w / 2, c.y), size = Size(w, radius * 0.04f))
        drawRect(Color.White, topLeft = Offset(c.x - w / 4, c.y + radius * 0.045f), size = Size(w / 2, radius * 0.012f))
    }
    for (i in 0 until 10) {
        val c = at(noise(i, 35) * TAU, r + radius * (0.08f + noise(i, 36) * 0.13f))
        val a = 0.5f + 0.5f * sin(TAU * p * 5 + i * 2.1f)
        val side = radius * (0.022f + noise(i, 37) * 0.022f)
        drawRect((if (i % 3 == 0) red else if (i % 3 == 1) cyan else Color.White).copy(alpha = a), topLeft = c, size = Size(side, side))
    }
}

private fun DrawScope.wheel(c: Offset, size: Float, turn: Float, teeth: Int, dark: Color, mid: Color) {
    for (i in 0 until teeth) {
        val a = TAU * i / teeth + turn
        val tip = Offset(c.x + cos(a) * size, c.y + sin(a) * size)
        drawLine(dark, c, tip, size * 0.36f)
        drawLine(mid, c, Offset(c.x + cos(a) * size * 0.94f, c.y + sin(a) * size * 0.94f), size * 0.22f)
    }
    drawCircle(dark, size * 0.72f, c)
    drawCircle(mid, size * 0.6f, c)
    for (i in 0 until 4) {
        val a = TAU * i / 4 + turn
        drawCircle(dark, size * 0.12f, Offset(c.x + cos(a) * size * 0.4f, c.y + sin(a) * size * 0.4f))
    }
    drawCircle(Color(0xFF2B1F10), size * 0.18f, c)
    drawCircle(Color(0xFFFFF0C2), size * 0.07f, c)
}

private fun DrawScope.gear(radius: Float, p: Float) {
    val r = radius * 1.09f
    val turn = TAU * p / 4
    for (i in 0 until 20) {
        val a = TAU * i / 20 + turn
        val path = Path()
        val points = listOf(at(a - 0.085f, r), at(a - 0.05f, r + radius * 0.15f), at(a + 0.05f, r + radius * 0.15f), at(a + 0.085f, r))
        path.moveTo(points[0].x, points[0].y)
        for (k in 1..3) path.lineTo(points[k].x, points[k].y)
        path.close()
        drawPath(path, Color(0xFF8497AE))
        drawLine(Color(0xFFDCE7F5), points[1], points[2], radius * 0.016f, StrokeCap.Round)
    }
    bevel(r, radius * 0.11f, Color(0xFF34455C), Color(0xFF7D90A8), Color(0xFFEAF2FF), p)
    drawCircle(Color(0xFFD99A3D), r - radius * 0.082f, style = Stroke(radius * 0.028f))
    drawCircle(Color(0xFFFFE0A0), r - radius * 0.092f, style = Stroke(radius * 0.008f))
    for (i in 0 until 40) arcRing(Color(0x77202C3E), r + radius * 0.02f, p * 90f + i * 9f, 2.5f, radius * 0.05f)
    shimmer(r, radius * 0.11f, p)
    for (i in 0 until 8) {
        val c = at(TAU * i / 8 + turn, r)
        drawCircle(Color(0xFF6B4A18), radius * 0.036f, c)
        drawCircle(Color(0xFFFFC857), radius * 0.028f, c)
        drawCircle(Color(0xFFFFF3CC), radius * 0.01f, Offset(c.x - radius * 0.008f, c.y - radius * 0.008f))
    }
    for (g in 0 until 2) {
        val c = at(PI.toFloat() * 0.25f + g * PI.toFloat(), r + radius * 0.06f)
        wheel(c, radius * 0.18f, -TAU * p * (if (g == 0) 1 else 2), 8, Color(0xFF8A5A1E), Color(0xFFFFC857))
    }
}
