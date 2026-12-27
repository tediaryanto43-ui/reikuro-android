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

// Avatar bulat dengan border di atasnya. Bagian tengah tetap transparan.
@Composable
fun BorderAvatar(code: String?, avatarUrl: String?, avatarSize: Dp) {
    val context = LocalContext.current
    val systemOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    if (code == LEGENDARY_CODE) {
        LegendaryAvatar(avatarUrl, avatarSize, systemOn && !LiteMode.on)
        return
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
    val phase by rememberInfiniteTransition(label = "border").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(Modifier.size(full)) { drawBorder(code, phase) }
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

private fun DrawScope.sakura(radius: Float, p: Float) {
    val r = radius * 1.09f
    glow(Color(0xFFFF8FC7), r, radius * 0.05f, 0.8f + 0.2f * sin(TAU * p * 2))
    for (i in 0 until 6) {
        val c = at(TAU * i / 6 + TAU * p / 3, r)
        for (k in 0 until 5) petal(c, TAU * k / 5 + TAU * p, radius * 0.17f, Color(0xFFFFB7D9))
        drawCircle(Color(0xFFFFE27A), radius * 0.035f, c)
    }
    for (i in 0 until 12) {
        val q = (p + noise(i, 17)) % 1f
        val c = at(noise(i, 18) * TAU + q * 0.9f, r + q * radius * 0.16f)
        petal(c, TAU * q * 2 + i, radius * 0.09f, Color(0xFFFF9FCE).copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)))
    }
}

private fun DrawScope.nature(radius: Float, p: Float) {
    val r = radius * 1.08f
    glow(Color(0xFF1FA35C), r, radius * 0.04f, 0.8f + 0.2f * sin(TAU * p * 2))
    for (vine in 0 until 2) {
        val path = Path()
        for (j in 0..72) {
            val a = TAU * j / 72
            val point = at(a, r + sin(a * 8 + vine * PI.toFloat()) * radius * 0.06f)
            if (j == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        drawPath(path, if (vine == 0) Color(0xFF8A5A2B) else Color(0xFF2E7D46), style = Stroke(radius * 0.05f))
    }
    for (i in 0 until 14) {
        val a = TAU * i / 14
        val sway = sin(TAU * p * 2 + i * 1.3f) * 0.35f
        val side = if (i % 2 == 0) 0.7f else -0.7f
        petal(at(a, r), a + side + sway, radius * 0.19f, if (i % 2 == 0) Color(0xFF4FD97A) else Color(0xFF9BE15D))
    }
    for (i in 0 until 9) {
        val q = (p + noise(i, 19)) % 1f
        drawCircle(
            Color(0xFFD8FF9A).copy(alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f)),
            radius * 0.028f, at(noise(i, 20) * TAU - q * 0.6f, r + q * radius * 0.25f)
        )
    }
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

private fun DrawScope.butterfly(radius: Float, p: Float) {
    val r = radius * 1.14f
    glow(Color(0xFF4FC3FF), radius * 1.05f, radius * 0.035f, 0.8f + 0.2f * sin(TAU * p * 2))
    val colors = listOf(Color(0xFF7FE3FF), Color(0xFFD59BFF), Color(0xFFFF9FD5))
    for (i in 0 until 5) {
        val a = TAU * i / 5 + TAU * p
        val c = at(a, r + sin(TAU * p * 3 + i) * radius * 0.05f)
        val flap = 0.45f + 0.55f * kotlin.math.abs(sin(TAU * p * 12 + i * 1.3f))
        val face = a + PI.toFloat() / 2
        val color = colors[i % 3]
        for (side in intArrayOf(-1, 1)) {
            petal(c, face + side * 1.2f * flap, radius * 0.19f, color)
            petal(c, face + side * 2.3f * flap, radius * 0.12f, color.copy(alpha = 0.75f))
        }
        drawCircle(Color.White, radius * 0.028f, c)
        for (k in 1..4) drawCircle(color.copy(alpha = 0.6f - k * 0.13f), radius * 0.018f, at(a - k * 0.12f, r))
    }
}

private fun DrawScope.crystal(radius: Float, p: Float) {
    val r = radius * 1.11f
    glow(Color(0xFF5AA9FF), r, radius * 0.04f, 0.8f + 0.2f * sin(TAU * p * 2))
    for (i in 0 until 16) {
        val a = TAU * i / 16
        val big = i % 4 == 0
        val high = radius * (if (big) 0.22f else 0.13f)
        val wide = if (big) 0.13f else 0.1f
        val light = 0.5f + 0.5f * sin(a * 2 - TAU * p * 2)
        val top = at(a, r + high)
        val bottom = at(a, r - radius * 0.08f)
        shape(Color(0xFF8FD0FF).copy(alpha = 0.55f + 0.45f * light), top, at(a - wide, r), bottom)
        shape(Color(0xFFE6D9FF).copy(alpha = 0.55f + 0.45f * (1f - light)), top, at(a + wide, r), bottom)
    }
    for (i in 0 until 6) {
        val shine = sin(TAU * p * 2 + i * 1.9f).coerceAtLeast(0f)
        val c = at(noise(i, 23) * TAU, r + noise(i, 24) * radius * 0.16f)
        val l = radius * 0.11f * shine
        drawLine(Color.White.copy(alpha = shine), Offset(c.x - l, c.y), Offset(c.x + l, c.y), radius * 0.02f)
        drawLine(Color.White.copy(alpha = shine), Offset(c.x, c.y - l), Offset(c.x, c.y + l), radius * 0.02f)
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

private fun DrawScope.cyber(radius: Float, p: Float) {
    val inner = radius * 1.07f
    val outer = radius * 1.21f
    glow(Color(0xFF00D9FF), inner, radius * 0.04f, 0.7f + 0.3f * sin(TAU * p * 4))
    for (i in 0 until 12) arcRing(Color(0xFF9FF4FF), inner + radius * 0.07f, p * 360f + i * 30f, 14f, radius * 0.035f)
    for (i in 0 until 3) {
        val start = -p * 720f + i * 120f
        arcRing(Color(0x55FF2BD6), outer, start, 70f, radius * 0.11f)
        arcRing(Color(0xFFFF2BD6), outer, start, 70f, radius * 0.035f)
    }
    for (i in 0 until 8) {
        val c = at(TAU * i / 8 + TAU * p * 2, outer)
        val side = radius * 0.06f
        drawRect(
            Color.White.copy(alpha = 0.35f + 0.65f * noise(i, (p * 16).toInt() % 16)),
            topLeft = Offset(c.x - side / 2, c.y - side / 2), size = Size(side, side)
        )
    }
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

private fun DrawScope.glitch(radius: Float, p: Float) {
    val r = radius * 1.1f
    val step = (p * 32).toInt() % 32
    val broken = noise(step, 33) > 0.62f
    val shift = radius * (if (broken) 0.05f + noise(step, 34) * 0.07f else 0.025f)
    drawCircle(Color(0xCCFF245A), r, Offset(center.x - shift, center.y), style = Stroke(radius * 0.06f))
    drawCircle(Color(0xCC00F0FF), r, Offset(center.x + shift, center.y), style = Stroke(radius * 0.06f))
    drawCircle(Color.White, r, style = Stroke(radius * 0.025f))
    if (broken) for (i in 0 until 6) {
        val c = at(noise(step, 40 + i) * TAU, r)
        val w = radius * (0.12f + noise(step, 50 + i) * 0.2f)
        val color = if (i % 2 == 0) Color(0xFF00F0FF) else Color(0xFFFF245A)
        drawRect(color, topLeft = Offset(c.x - w / 2, c.y), size = Size(w, radius * 0.045f))
    }
    for (i in 0 until 10) {
        val c = at(noise(i, 35) * TAU, r + noise(i, step) * radius * 0.2f)
        drawRect(Color.White.copy(alpha = noise(step, i + 60)), topLeft = c, size = Size(radius * 0.035f, radius * 0.035f))
    }
}

private fun DrawScope.gear(radius: Float, p: Float) {
    val r = radius * 1.09f
    for (i in 0 until 20) {
        val a = TAU * i / 20 + TAU * p / 4
        drawLine(Color(0xFF9DAEC2), at(a, r), at(a, r + radius * 0.14f), radius * 0.13f)
    }
    drawCircle(Color(0xFF66788F), r, style = Stroke(radius * 0.12f))
    drawCircle(Color(0xFFDCE7F5), r - radius * 0.045f, style = Stroke(radius * 0.02f))
    for (i in 0 until 4) drawCircle(Color(0xFFFFC857), radius * 0.035f, at(TAU * i / 4 + TAU * p / 4, r))
    for (g in 0 until 2) {
        val c = at(PI.toFloat() * 0.25f + g * PI.toFloat(), r + radius * 0.06f)
        val turn = -TAU * p * (if (g == 0) 1 else 2)
        for (i in 0 until 8) {
            val a = TAU * i / 8 + turn
            val tip = Offset(c.x + cos(a) * radius * 0.18f, c.y + sin(a) * radius * 0.18f)
            drawLine(Color(0xFFD99A3D), c, tip, radius * 0.06f)
        }
        drawCircle(Color(0xFFFFC857), radius * 0.11f, c)
        drawCircle(Color(0xFF3A2A12), radius * 0.04f, c)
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
