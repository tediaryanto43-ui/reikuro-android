package id.my.reikuroanime.app

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val TAU = (PI * 2).toFloat()
private val Night = Color(0xFF030812)
private val Gold = Color(0xFFFFD54F)
private val Rainbow = listOf(Color(0xFFFF5252), Color(0xFFFFB74D), Color(0xFFFFF176), Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFFB388FF))

// Animasi masuk di tab Profil cukup sekali tiap aplikasi dibuka.
object EntranceOnce {
    var played = false
}

private fun duration(code: String) = when (code.removePrefix("entrance-")) {
    "dragon-awakening", "royal-arrival", "demon-awakening", "eternal-wings" -> 4000
    "eternal-legend" -> 5000
    else -> 3000
}

@Composable
private fun animationsOn(): Boolean {
    val context = LocalContext.current
    val system = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    return system && !LiteMode.on
}

// Layar penuh saat profil dibuka. Bisa dilewati, dan tidak diputar di Mode Lite.
@Composable
fun EntranceOverlay(code: String, avatarUrl: String?, name: String, nameEffect: String?, border: String?, onDone: () -> Unit) {
    if (!animationsOn()) return
    val time = remember(code) { Animatable(0f) }
    LaunchedEffect(code) {
        time.animateTo(1f, tween(duration(code), easing = LinearEasing))
        onDone()
    }
    BackHandler { onDone() }
    val p = time.value
    Box(
        Modifier.fillMaxSize().zIndex(10f).alpha(((1f - p) / 0.12f).coerceIn(0f, 1f))
            .background(Night).clipToBounds().then(if (p < 0.88f) Modifier.pointerInput(Unit) { detectTapGestures { onDone() } } else Modifier)
    ) {
        Stage(code, p, avatarUrl, name, nameEffect, border, 100.dp)
        if (p < 0.88f) Text(
            "Lewati", color = Color.White, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp)
                .background(Color(0x66163A5F), RoundedCornerShape(20.dp)).clickable { onDone() }
                .padding(horizontal = 24.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun BoxScope.Stage(code: String, p: Float, avatarUrl: String?, name: String, nameEffect: String?, border: String?, avatar: Dp) {
    Canvas(Modifier.matchParentSize()) { entrance(code, p, avatar.toPx() / 2f) }
    val show = ((p - 0.4f) / 0.3f).coerceIn(0f, 1f)
    Box(Modifier.align(Alignment.Center).alpha(show).scale(0.6f + 0.4f * show)) {
        if (border != null) DecorAvatar(border, avatarUrl, avatar, name, BlueTheme.Panel)
        else RemoteImage(avatarUrl, Modifier.size(avatar).clip(CircleShape))
    }
    Box(Modifier.align(Alignment.Center).offset(y = avatar * 0.95f).alpha(((p - 0.6f) / 0.2f).coerceIn(0f, 1f))) {
        NameText(nameEffect, name, 20.sp)
    }
}

// Preview di Dekorasi Profil: Putar, Ulangi, Hentikan.
@Composable
fun EntrancePreview(code: String?, avatarUrl: String?, name: String, nameEffect: String?, border: String?) {
    val on = animationsOn()
    var run by remember(code) { mutableStateOf(0) }
    val time = remember(code) { Animatable(0.75f) }
    LaunchedEffect(code, run) {
        if (run <= 0 || code == null) {
            time.snapTo(0.75f)
        } else {
            time.snapTo(0f)
            time.animateTo(1f, tween(duration(code), easing = LinearEasing))
            time.snapTo(0.75f)
        }
    }
    Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp)).background(Night)) {
        Stage(code ?: "", time.value, avatarUrl, name, nameEffect, border, 64.dp)
    }
    if (code == null) Text("Pilih animasi di bawah", color = BlueTheme.Soft, fontSize = 12.sp)
    else Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        listOf("Putar", "Ulangi", "Hentikan").forEach { label ->
            Text(
                label, color = if (on) BlueTheme.Cyan else BlueTheme.Soft, fontSize = 13.sp,
                modifier = Modifier.clickable(enabled = on) {
                    // Nilai negatif menghentikan efek yang sedang berjalan.
                    if (label == "Hentikan") run = -run - 1 else run = (if (run < 0) -run else run) + 1
                }.padding(vertical = 10.dp)
            )
        }
    }
    if (!on) Text("Mode Lite: animasi tidak diputar", color = BlueTheme.Soft, fontSize = 11.sp)
}

@Composable
fun EntranceThumb(code: String) {
    Canvas(Modifier.padding(bottom = 6.dp).size(72.dp).clip(RoundedCornerShape(12.dp)).background(Night)) {
        val r = size.minDimension * 0.2f
        entrance(code, 0.55f, r)
        drawCircle(Color(0xFF163A5F), r * 0.8f)
    }
}

private fun rnd(i: Int, k: Int = 1): Float {
    val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f
    return x - floor(x)
}

private fun DrawScope.polar(angle: Float, d: Float) = Offset(center.x + cos(angle) * d, center.y + sin(angle) * d)

private fun a(v: Float) = v.coerceIn(0f, 1f)

private fun DrawScope.glow(color: Color, radius: Float, alpha: Float) {
    if (radius > 1f) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a(alpha)), Color.Transparent), center, radius), radius)
}

private fun DrawScope.ring(color: Color, radius: Float, width: Float, alpha: Float = 1f) =
    drawCircle(color.copy(alpha = a(alpha)), radius, style = Stroke(width))

private fun DrawScope.shape(color: Color, p0: Offset, p1: Offset, p2: Offset, p3: Offset = p2, p4: Offset = p3, p5: Offset = p4, p6: Offset = p5) {
    val points = listOf(p0, p1, p2, p3, p4, p5, p6)
    val path = Path()
    path.moveTo(points[0].x, points[0].y)
    points.drop(1).forEach { path.lineTo(it.x, it.y) }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.bolt(from: Offset, to: Offset, seed: Int, color: Color, width: Float) {
    var last = from
    for (i in 1..8) {
        val t = i / 8f
        val j = if (i == 8) 0f else (rnd(seed + i) - 0.5f) * size.minDimension * 0.12f
        val next = Offset(from.x + (to.x - from.x) * t + j, from.y + (to.y - from.y) * t - j)
        drawLine(color.copy(alpha = 0.3f), last, next, width * 3f, StrokeCap.Round)
        drawLine(color, last, next, width, StrokeCap.Round)
        last = next
    }
}

// Partikel memancar dari tengah.
private fun DrawScope.burst(colors: List<Color>, n: Int, p: Float, far: Float, dot: Float) {
    for (i in 0 until n) {
        val t = (p * 1.6f + rnd(i, 2)) % 1f
        drawCircle(colors[i % colors.size].copy(alpha = a(1f - t)), dot * (0.4f + rnd(i, 3)), polar(rnd(i) * TAU, far * t))
    }
}

private fun DrawScope.stars(color: Color, n: Int, p: Float, dot: Float) {
    for (i in 0 until n) {
        val blink = 0.3f + 0.7f * a(sin(p * TAU * 3 + i))
        drawCircle(color.copy(alpha = blink * a(p * 3)), dot * rnd(i, 4), Offset(rnd(i) * size.width, rnd(i, 2) * size.height))
    }
}

// Sayap energi di kiri dan kanan avatar.
private fun DrawScope.wings(r: Float, open: Float, colors: List<Color>) {
    for (side in listOf(-1f, 1f)) for (i in 0..6) {
        val spread = (-1.15f + i * 0.28f) * open
        val len = r * (3.4f - i * 0.28f) * (0.3f + 0.7f * open)
        val base = Offset(center.x + side * r * 0.6f, center.y)
        val tip = Offset(base.x + side * cos(spread) * len, base.y + sin(spread) * len)
        val c = colors[i % colors.size]
        drawLine(c.copy(alpha = 0.3f), base, tip, r * 0.32f, StrokeCap.Round)
        drawLine(c, base, tip, r * 0.09f, StrokeCap.Round)
    }
}

private fun DrawScope.entrance(code: String, p: Float, r: Float) {
    val u = r / 50f
    val far = size.maxDimension * 0.6f
    val grow = a(p * 2f)
    when (code.removePrefix("entrance-")) {
        "lightning-entrance" -> {
            val c = Color(0xFF64C8FF)
            glow(c, r * 4f, grow * 0.6f)
            val step = (p * 14).toInt()
            for (i in 0..5) bolt(polar(i * TAU / 6 + rnd(step, i), far), polar(i * TAU / 6, r * 1.2f), step * 31 + i * 9, Color(0xFFCDEBFF), 3f * u)
            ring(c, r * (1.25f + 0.08f * sin(p * TAU * 8)), 4f * u, grow)
            if (p in 0.4f..0.5f) drawRect(Color.White.copy(alpha = a((0.5f - p) * 6)))
        }
        "fire-explosion" -> {
            glow(Color(0xFFFF6D00), far * grow, 0.9f - p * 0.5f)
            burst(listOf(Color(0xFFFFEA00), Color(0xFFFF9100), Color(0xFFFF3D00)), 90, p, far, 7f * u)
            ring(Color(0xFFFFAB40), far * a((p - 0.3f) * 2), 14f * u, 1f - p)
            for (i in 0 until 16) {
                val ang = i * TAU / 16
                val h = r * (1.6f + 0.5f * sin(p * TAU * 5 + i))
                shape(Color(0xCCFF6D00), polar(ang - 0.18f, r * 1.1f), polar(ang + 0.2f, h), polar(ang + 0.18f, r * 1.1f))
            }
        }
        "ice-formation" -> {
            glow(Color(0xFF80D8FF), r * 4f, 0.5f * grow)
            for (i in 0 until 18) {
                val ang = i * TAU / 18
                val d = far - (far - r * 1.3f) * a(p * 1.8f - rnd(i) * 0.3f)
                shape(Color(0xCCB3E5FC), polar(ang, d), polar(ang + 0.09f, d + r * 0.35f), polar(ang, d + r * (0.8f + rnd(i, 2))), polar(ang - 0.09f, d + r * 0.35f))
            }
            ring(Color.White, r * 1.28f, 3f * u, a(p * 3 - 1.2f))
            stars(Color(0xFFE1F5FE), 40, p, 4f * u)
        }
        "shadow-awakening" -> {
            for (i in 0 until 28) {
                val ang = i * TAU / 28 + p * 1.5f
                val d = far * (1f - grow) + r * (0.9f + rnd(i))
                drawCircle(Color(0x665E35B1), r * (0.5f + rnd(i, 2)), polar(ang, d))
            }
            glow(Color(0xFF7C4DFF), r * 3f, p)
            ring(Color(0xFFB388FF), r * (1.3f + 1.5f * a(p - 0.5f)), 3f * u, a(1.4f - p))
        }
        "nature-awakening" -> {
            glow(Color(0xFFB2FF59), r * 4f, 0.4f * grow)
            for (i in 0 until 8) {
                var last = polar(i * TAU / 8, far)
                for (j in 1..12) {
                    val t = j / 12f
                    if (t > a(p * 1.6f)) break
                    val next = polar(i * TAU / 8 + sin(t * 6f + i) * 0.25f, far - (far - r * 1.3f) * t)
                    drawLine(Color(0xFF558B2F), last, next, (10f - 8f * t) * u, StrokeCap.Round)
                    drawCircle(if (j % 3 == 0) Color(0xFFF8BBD0) else Color(0xFF8BC34A), 6f * u, next)
                    last = next
                }
            }
            burst(listOf(Color(0xFFCCFF90), Color(0xFFFF80AB)), 30, p * 0.6f, far, 5f * u)
        }
        "galaxy-portal" -> {
            glow(Color(0xFF7E57C2), r * 4f * grow, 0.8f)
            for (i in 0 until 180) {
                val t = i / 180f
                val d = r * (0.8f + t * 3f) * a(p * 2.2f)
                val ang = (i % 3) * TAU / 3 + t * 7f + p * 6f
                drawCircle((if (i % 2 == 0) Color(0xFFB39DDB) else Color(0xFF4FC3F7)).copy(alpha = 1f - t * 0.7f), (2f + 4f * rnd(i)) * u, polar(ang, d))
            }
            stars(Color.White, 50, p, 3f * u)
        }
        "divine-reveal" -> {
            for (i in -3..3) shape(
                Gold.copy(alpha = a(0.22f * grow + 0.05f * sin(p * 20 + i))),
                Offset(center.x + i * r * 0.2f, 0f), Offset(center.x + i * r * 1.2f - r * 0.3f, size.height), Offset(center.x + i * r * 1.2f + r * 0.3f, size.height)
            )
            glow(Color.White, r * 2.5f, grow * 0.8f)
            for (i in 0 until 60) drawCircle(Gold, 4f * u * rnd(i, 3), Offset(rnd(i) * size.width, ((rnd(i, 2) + p * 0.8f) % 1f) * size.height))
        }
        "arcane-summoning" -> {
            val c = Color(0xFFEA80FC)
            glow(c, r * 3.5f, 0.5f * grow)
            listOf(1.4f, 2f, 2.6f).forEachIndexed { k, m ->
                val rad = r * m * a(p * 2.5f - k * 0.3f)
                ring(c, rad, 2f * u)
                rotate(p * 240f * if (k % 2 == 0) 1f else -1f) {
                    for (i in 0 until 6 + k * 3) {
                        val o = polar(i * TAU / (6 + k * 3), rad)
                        drawRect(Color.White, Offset(o.x - 4f * u, o.y - 4f * u), Size(8f * u, 8f * u), style = Stroke(2f * u))
                    }
                    if (k == 1) for (i in 0..5) drawLine(c, polar(i * TAU / 6, rad), polar((i + 2) * TAU / 6, rad), 2f * u)
                }
            }
        }
        "dragon-awakening" -> {
            glow(Color(0xFFFF3D00), r * 4.5f, 0.6f * grow)
            val head = p * 2.2f * TAU
            for (i in 40 downTo 0) {
                val ang = head - i * 0.11f
                val o = polar(ang, r * (2.1f + 0.4f * sin(ang * 3)))
                val w = r * 0.3f * (1f - i / 48f)
                drawCircle(if (i % 2 == 0) Color(0xFFFF6F00) else Gold, w, o)
                if (i == 0) {
                    shape(Gold, o, polar(ang + 0.3f, r * 3.1f), polar(ang + 0.1f, r * 2.4f))
                    drawCircle(Color.White, w * 0.3f, o)
                }
            }
            burst(listOf(Gold, Color(0xFFFF3D00)), 60, p, far, 5f * u)
        }
        "butterfly-arrival" -> {
            glow(Color(0xFF80DEEA), r * 3f, 0.4f * grow)
            val colors = listOf(Color(0xFF80DEEA), Color(0xFFEA80FC), Color(0xFFFFF59D))
            for (i in 0 until 14) {
                val d = far - (far - r * (1.4f + rnd(i))) * a(p * 1.7f - rnd(i, 2) * 0.4f)
                val o = polar(i * TAU / 14 + p * 2f, d)
                val flap = r * 0.28f * (0.3f + 0.7f * kotlin.math.abs(sin(p * 40 + i)))
                val c = colors[i % 3]
                shape(c, o, Offset(o.x - flap, o.y - r * 0.25f), Offset(o.x - flap * 0.7f, o.y + r * 0.18f))
                shape(c, o, Offset(o.x + flap, o.y - r * 0.25f), Offset(o.x + flap * 0.7f, o.y + r * 0.18f))
            }
        }
        "cyber-scan" -> {
            val c = Color(0xFF00E5FF)
            val y = size.height * a(p * 1.7f)
            var x = 0f
            while (x < size.width) { drawLine(c.copy(alpha = 0.12f), Offset(x, 0f), Offset(x, y), u); x += r * 0.5f }
            var h = 0f
            while (h < y) { drawLine(c.copy(alpha = 0.12f), Offset(0f, h), Offset(size.width, h), u); h += r * 0.5f }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, c.copy(alpha = 0.5f)), y - r, y), Offset(0f, y - r), Size(size.width, r))
            drawLine(c, Offset(0f, y), Offset(size.width, y), 3f * u)
            rotate(p * 180f) {
                for (i in 0..3) drawArc(c, i * 90f, 40f, false, Offset(center.x - r * 1.5f, center.y - r * 1.5f), Size(r * 3f, r * 3f), alpha = a(p * 3 - 1), style = Stroke(5f * u))
            }
        }
        "holographic-reveal" -> {
            for (i in 0 until 36) {
                val y = size.height * i / 36f
                val w = size.width * a(p * 2.4f - rnd(i))
                drawLine(Rainbow[i % 6].copy(alpha = a(0.55f - p * 0.35f)), Offset(center.x - w / 2, y), Offset(center.x + w / 2, y), 2f * u)
            }
            for (i in 0..2) {
                val sq = a(sin(p * TAU + i))
                drawOval(Rainbow[i * 2], Offset(center.x - r * 2f, center.y + r * 1.4f - i * r * 1.4f * grow), Size(r * 4f, r * (0.3f + 0.4f * sq)), style = Stroke(2f * u))
            }
            drawCircle(Brush.sweepGradient(Rainbow + Rainbow.first(), center), r * 1.3f, style = Stroke(4f * u), alpha = a(p * 3 - 1))
        }
        "digital-glitch" -> {
            val step = (p * 22).toInt()
            val power = a(1.2f - p * 1.3f)
            for (i in 0 until 26) {
                val c = listOf(Color(0xFFFF1744), Color(0xFF00E5FF), Color.White)[i % 3]
                drawRect(
                    c.copy(alpha = power * 0.7f), Offset(rnd(i, step) * size.width - r, rnd(i + 40, step) * size.height),
                    Size(r * (0.4f + 3f * rnd(i + 80, step)), r * 0.22f * rnd(i + 9, step))
                )
            }
            val j = r * 0.3f * power * (rnd(step) - 0.5f)
            drawCircle(Color(0xFFFF1744), r * 1.2f, Offset(center.x + j, center.y), style = Stroke(3f * u))
            drawCircle(Color(0xFF00E5FF), r * 1.2f, Offset(center.x - j, center.y), style = Stroke(3f * u))
        }
        "rainbow-burst" -> {
            if (p < 0.4f) for (i in 0 until 48) drawCircle(Rainbow[i % 6], 7f * u, polar(i * TAU / 48 + p * 8, far * a(1f - p * 2.5f)))
            else {
                val t = (p - 0.4f) / 0.6f
                for (i in 0..5) ring(Rainbow[i], far * a(t * 1.4f - i * 0.08f), 9f * u, 1f - t)
                burst(Rainbow, 120, t * 0.6f, far, 6f * u)
            }
        }
        "mechanical-assembly" -> {
            val t = a(p * 1.8f)
            listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEachIndexed { k, (sx, sy) ->
                val o = Offset(center.x + sx * (r * 1.5f + far * (1 - t)), center.y + sy * (r * 1.5f + far * (1 - t)))
                val c = if (k % 2 == 0) Color(0xFF90A4AE) else Color(0xFFFFB300)
                drawCircle(c, r * 0.55f, o, style = Stroke(10f * u))
                for (i in 0 until 8) {
                    val ang = i * TAU / 8 + p * 8f * sx
                    drawLine(c, Offset(o.x + cos(ang) * r * 0.55f, o.y + sin(ang) * r * 0.55f), Offset(o.x + cos(ang) * r * 0.82f, o.y + sin(ang) * r * 0.82f), 10f * u)
                }
                drawLine(c, o, polar(kotlin.math.atan2(sy, sx), r * 1.3f), 7f * u)
            }
            for (i in 0 until 12) if (p > 0.45f + i * 0.02f) drawCircle(Color.White, 4f * u, polar(i * TAU / 12, r * 1.3f))
        }
        "royal-arrival" -> {
            glow(Gold, r * 4f, 0.65f * grow)
            rotate(p * 60f) { for (i in 0 until 20) drawLine(Gold.copy(alpha = 0.3f * grow), polar(i * TAU / 20, r * 1.5f), polar(i * TAU / 20, far), 6f * u) }
            val y = center.y - r * 1.5f - size.height * 0.4f * (1f - a(p * 1.6f))
            val x = center.x
            shape(
                Gold, Offset(x - r, y), Offset(x - r * 1.15f, y - r), Offset(x - r * 0.5f, y - r * 0.5f), Offset(x, y - r * 1.3f),
                Offset(x + r * 0.5f, y - r * 0.5f), Offset(x + r * 1.15f, y - r), Offset(x + r, y)
            )
            for (i in -1..1) drawCircle(Color(0xFFE53935), 6f * u, Offset(x + i * r * 0.55f, y - r * 0.22f))
            burst(listOf(Gold, Color.White), 50, p * 0.7f, far, 4f * u)
        }
        "moonlight-arrival" -> {
            stars(Color.White, 70, p, 4f * u)
            val m = Offset(center.x + r * 1.7f, center.y - r * (1.4f + 1.6f * grow))
            drawCircle(Color(0x44BBDEFB), r * 1.2f, m)
            drawCircle(Color(0xFFFFF9C4), r * 0.75f, m)
            drawCircle(Night, r * 0.68f, Offset(m.x + r * 0.35f, m.y - r * 0.18f))
            glow(Color(0xFF90CAF9), r * 3f, 0.55f * grow)
            ring(Color(0xFFE3F2FD), r * 1.3f, 2f * u, a(p * 2 - 0.8f))
        }
        "demon-awakening" -> {
            val red = Color(0xFFD50000)
            glow(red, far * grow, 0.55f + 0.2f * sin(p * 40))
            for (i in 0 until 24) {
                val ang = i * TAU / 24
                val h = r * (1.7f + 1.3f * rnd(i, (p * 10).toInt())) * grow
                shape(if (i % 2 == 0) Color(0xCC000000) else Color(0xAAD50000), polar(ang - 0.14f, r), polar(ang, h), polar(ang + 0.14f, r))
            }
            for (s in listOf(-1f, 1f)) {
                val g = a(p * 2.2f - 0.4f)
                val path = Path()
                path.moveTo(center.x + s * r * 0.45f, center.y - r * 0.9f)
                path.quadraticTo(center.x + s * r * 2.2f * g, center.y - r * 1.4f, center.x + s * r * 1.5f, center.y - r * (1f + 1.7f * g))
                path.quadraticTo(center.x + s * r * 1.3f, center.y - r * 1.5f, center.x + s * r * 0.15f, center.y - r)
                path.close()
                drawPath(path, Color(0xFFFF1744), alpha = g)
            }
        }
        "eternal-wings" -> {
            val c = listOf(Color(0xFF80D8FF), Color.White, Color(0xFFB388FF))
            glow(c[0], r * 4f, 0.6f * grow)
            wings(r, a((p - 0.15f) * 1.8f), c)
            burst(c, 50, p * 0.6f, far, 4f * u)
            if (p in 0.6f..0.75f) glow(Color.White, far, (0.75f - p) * 5f)
        }
        "eternal-legend" -> {
            for (i in 0 until 60) {
                val t = a(p * 4f)
                if (t < 1f) drawCircle(Rainbow[i % 6], 6f * u, polar(i * TAU / 60 + t * 3, far * (1f - t)))
            }
            glow(Rainbow[(p * 18).toInt() % 6], r * 4.5f, a(p * 3 - 0.5f) * 0.6f)
            if (p in 0.2f..0.55f) {
                val step = (p * 30).toInt()
                for (i in 0..4) bolt(polar(i * TAU / 5 + rnd(step), far), polar(i * TAU / 5, r * 1.3f), step * 17 + i * 11, Color.White, 2.5f * u)
            }
            if (p > 0.3f) burst(listOf(Gold, Color(0xFFFF6D00), Color.White), 70, p, far, 5f * u)
            wings(r, a((p - 0.4f) * 3f), Rainbow)
            stars(Color.White, 50, p, 4f * u)
            for (i in 0..2) ring(Rainbow[i * 2], far * a((p - 0.65f) * 3f - i * 0.15f), 8f * u, (1f - p) * 2.5f)
        }
    }
}
