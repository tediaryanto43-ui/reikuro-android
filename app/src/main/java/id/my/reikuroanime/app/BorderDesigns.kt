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
