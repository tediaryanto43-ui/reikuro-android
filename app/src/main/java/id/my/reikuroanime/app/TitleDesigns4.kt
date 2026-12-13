package id.my.reikuroanime.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Nametag Gelar 16 sampai 20. Canvas saja, tanpa blur atau shader.
// t = waktu dalam detik. Path dibuat sekali per nametag lalu dipakai ulang.

private const val NT4_PI = 3.14159265f

private fun nt4Fract(x: Float): Float = x - floor(x)

private fun nt4Wave(t: Float, speed: Float, phase: Float): Float =
    0.5f + 0.5f * sin(t * speed + phase)

private fun nt4Hash(n: Float): Float = nt4Fract(sin(n * 12.9898f) * 43758.5453f)

internal fun nametagStyleSet4(id: Int): NametagStyle = when (id) {
    16 -> nt4Dragon()
    17 -> nt4Sovereign()
    18 -> nt4Eternal()
    19 -> nt4Celestial()
    else -> nt4Emperor()
}

private fun DrawScope.nt4Edge(inset: Float, radius: Float, color: Color, width: Float) {
    val r = radius.coerceAtMost(minOf(size.width, size.height) / 2f - inset).coerceAtLeast(0f)
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = width)
    )
}

// Bintang empat ujung.
private fun DrawScope.nt4Star(p: Path, cx: Float, cy: Float, r: Float, color: Color) {
    val q = r * 0.22f
    p.reset()
    p.moveTo(cx, cy - r)
    p.lineTo(cx + q, cy - q)
    p.lineTo(cx + r, cy)
    p.lineTo(cx + q, cy + q)
    p.lineTo(cx, cy + r)
    p.lineTo(cx - q, cy + q)
    p.lineTo(cx - r, cy)
    p.lineTo(cx - q, cy - q)
    p.close()
    drawPath(p, color)
}

// ---------------------------------------------------------------- 16. Dragon Slayer

private fun nt4Dragon(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFEBB8),
        family = FontFamily.Default,
        weight = FontWeight.Black,
        letterSpacing = 1.3.sp,
        fontSize = 14.sp,
        padH = 46.dp,
        padV = 6.dp,
        draw = { t -> nt4DrawDragon(t, p) }
    )
}

// Bingkai sisik: sudut atas dipotong besar, sudut bawah kecil.
private fun DrawScope.nt4BevelPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    val s = c * 0.4f
    p.reset()
    p.moveTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, inset + c)
    p.lineTo(w - inset, h - inset - s)
    p.lineTo(w - inset - s, h - inset)
    p.lineTo(inset + s, h - inset)
    p.lineTo(inset, h - inset - s)
    p.lineTo(inset, inset + c)
    p.close()
}

// Siluet kepala naga. dir = 1 menghadap kiri, dir = -1 menghadap kanan.
private fun DrawScope.nt4DragonHead(p: Path, cx: Float, cy: Float, s: Float, dir: Float, flick: Float) {
    p.reset()
    p.moveTo(cx + dir * s * 0.30f, cy - s * 0.34f)
    p.lineTo(cx + dir * s * 0.10f, cy - s * 0.16f)
    p.lineTo(cx - dir * s * 0.10f, cy - s * 0.18f)
    p.lineTo(cx - dir * s * 0.34f, cy - s * 0.04f)
    p.lineTo(cx - dir * s * 0.30f, cy + s * 0.08f)
    p.lineTo(cx - dir * s * 0.06f, cy + s * 0.10f)
    p.lineTo(cx - dir * s * 0.14f, cy + s * 0.26f)
    p.lineTo(cx + dir * s * 0.14f, cy + s * 0.20f)
    p.lineTo(cx + dir * s * 0.30f, cy + s * 0.02f)
    p.close()
    drawPath(p, Color(0xFFB8260F))
    drawPath(p, Color(0xFFFF8A3C), style = Stroke(width = s * 0.03f))
    drawCircle(color = Color(0xFFFFE066).copy(alpha = 0.6f + 0.4f * flick), radius = s * 0.04f, center = Offset(cx - dir * s * 0.02f, cy - s * 0.07f))
}

private fun DrawScope.nt4DrawDragon(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val c = h * 0.3f
    val fire = Color(0xFFFF5A1F)
    nt4BevelPath(p, 0f, c)
    drawPath(p, Color(0xFF1E0A04))
    val x0 = h * 1.1f
    val span = (w - h * 2.2f).coerceAtLeast(0f)
    // Api menjilat dari tepi bawah.
    clipPath(p) {
        for (i in 0 until 9) {
            val x = x0 + span * (i / 8f)
            val fl = nt4Wave(t, 5f + 0.7f * i, i * 1.7f)
            val fh = h * (0.10f + 0.16f * fl)
            val sway = sin(t * 3f + i) * h * 0.03f
            drawLine(color = fire.copy(alpha = 0.75f), start = Offset(x, h), end = Offset(x + sway, h - fh), strokeWidth = h * 0.09f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFFFFD36B).copy(alpha = 0.85f), start = Offset(x, h), end = Offset(x + sway * 0.5f, h - fh * 0.55f), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
        }
    }
    // Bara naik.
    for (i in 0 until 6) {
        val f = nt4Fract(t * (0.18f + 0.04f * (i % 3)) + i * 0.17f)
        val x = x0 + span * nt4Hash(i + 2f)
        val y = h * (0.95f - 0.9f * f)
        drawCircle(color = Color(0xFFFFB347).copy(alpha = sin(f * NT4_PI) * 0.85f), radius = h * 0.025f, center = Offset(x, y))
    }
    nt4BevelPath(p, h * 0.03f, c)
    drawPath(p, fire.copy(alpha = 0.8f + 0.2f * nt4Wave(t, 3f, 0f)), style = Stroke(width = h * 0.06f))
    // Kepala naga di kedua ujung, saling menghadap keluar.
    val flick = nt4Wave(t, 4f, 0f)
    nt4DragonHead(p, h * 0.68f, h * 0.5f, h, 1f, flick)
    nt4DragonHead(p, w - h * 0.68f, h * 0.5f, h, -1f, flick)
}

// ---------------------------------------------------------------- 17. Arcane Sovereign

private fun nt4Sovereign(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE6D6FF),
        family = FontFamily.Serif,
        weight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        fontSize = 13.sp,
        padH = 44.dp,
        padV = 6.dp,
        draw = { t -> nt4DrawSovereign(t, p) }
    )
}

// Jajar genjang (miring di kedua ujung).
private fun DrawScope.nt4SlantPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset + c, inset)
    p.lineTo(w - inset, inset)
    p.lineTo(w - inset - c, h - inset)
    p.lineTo(inset, h - inset)
    p.close()
}

// Simbol arcane: cincin, bintang segi enam berputar, titik di cincin luar berputar berlawanan.
private fun DrawScope.nt4Sigil(cx: Float, cy: Float, r: Float, ang: Float, color: Color) {
    val sw = r * 0.1f
    drawCircle(color = color.copy(alpha = 0.85f), radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
    drawCircle(color = color.copy(alpha = 0.5f), radius = r * 0.45f, center = Offset(cx, cy), style = Stroke(width = sw * 0.8f))
    for (i in 0 until 6) {
        val a1 = ang + i * NT4_PI / 3f
        val a2 = ang + (i + 2) * NT4_PI / 3f
        drawLine(
            color = color,
            start = Offset(cx + cos(a1) * r * 0.85f, cy + sin(a1) * r * 0.85f),
            end = Offset(cx + cos(a2) * r * 0.85f, cy + sin(a2) * r * 0.85f),
            strokeWidth = sw * 0.8f
        )
    }
    for (i in 0 until 3) {
        val a = -ang * 1.6f + i * 2f * NT4_PI / 3f
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = sw * 0.7f, center = Offset(cx + cos(a) * r, cy + sin(a) * r))
    }
}

private fun DrawScope.nt4DrawSovereign(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val purple = Color(0xFF8A3DFF)
    val glow = Color(0xFFD9B8FF)
    val c = h * 0.3f
    val pulse = nt4Wave(t, 2f, 0f)
    nt4SlantPath(p, 0f, c)
    drawPath(p, Color(0xFF140828))
    nt4SlantPath(p, h * 0.1f, c * 0.9f)
    drawPath(p, purple.copy(alpha = 0.08f + 0.12f * pulse), style = Stroke(width = h * 0.16f))
    // Energi mengalir: atas ke kanan, bawah ke kiri, dengan ekor.
    val seg = w * 0.035f
    val posTop = nt4Fract(t * 0.45f) * w
    val posBot = w - nt4Fract(t * 0.35f + 0.4f) * w
    for (k in 0 until 5) {
        val a = 0.95f - 0.18f * k
        val x1 = (posTop - (k + 1) * seg).coerceAtLeast(c)
        val x2 = (posTop - k * seg).coerceAtLeast(c)
        drawLine(color = glow.copy(alpha = a), start = Offset(x1, h * 0.09f), end = Offset(x2, h * 0.09f), strokeWidth = h * 0.05f)
        val y1 = (posBot + k * seg).coerceAtMost(w - c)
        val y2 = (posBot + (k + 1) * seg).coerceAtMost(w - c)
        drawLine(color = glow.copy(alpha = a), start = Offset(y1, h * 0.91f), end = Offset(y2, h * 0.91f), strokeWidth = h * 0.05f)
    }
    // Titik sihir melayang.
    val x0 = h * 1.2f
    val span = (w - h * 2.4f).coerceAtLeast(0f)
    for (i in 0 until 6) {
        val f = nt4Fract(t * (0.12f + 0.03f * i) + i * 0.17f)
        val x = x0 + span * nt4Hash(i + 11f)
        val y = h * (0.95f - 0.85f * f)
        drawCircle(color = glow.copy(alpha = sin(f * NT4_PI) * 0.8f), radius = h * 0.028f, center = Offset(x, y))
    }
    nt4SlantPath(p, h * 0.03f, c)
    drawPath(p, purple.copy(alpha = 0.95f), style = Stroke(width = h * 0.06f))
    val ang = t * 1.5f
    nt4Sigil(h * 0.85f, h / 2f, h * 0.27f, ang, glow)
    nt4Sigil(w - h * 0.85f, h / 2f, h * 0.27f, -ang, glow)
}

// ---------------------------------------------------------------- 18. Eternal Legend

private fun nt4Eternal(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFF0C8),
        family = FontFamily.Serif,
        weight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        fontSize = 14.sp,
        padH = 30.dp,
        padV = 7.dp,
        draw = { t -> nt4DrawEternal(t, p) }
    )
}

private fun DrawScope.nt4DrawEternal(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFC83D)
    val cream = Color(0xFFFFF1B8)
    drawRoundRect(color = Color(0xFF1A1305), cornerRadius = CornerRadius(h / 2f, h / 2f))
    // Cincin cahaya abadi berlapis di belakang tulisan (alpha rendah agar tulisan tetap jelas).
    for (k in 0 until 3) {
        val rw = w * (0.30f + 0.07f * k)
        val rh = h * (0.30f + 0.08f * k)
        val dir = if (k % 2 == 0) 1f else -1f
        val start = (t * (30f + 15f * k) * dir) % 360f
        drawArc(
            color = gold.copy(alpha = 0.30f - 0.05f * k),
            startAngle = start,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w / 2f - rw, h / 2f - rh),
            size = Size(rw * 2f, rh * 2f),
            style = Stroke(width = h * 0.05f, cap = StrokeCap.Round)
        )
        drawArc(
            color = gold.copy(alpha = 0.30f - 0.05f * k),
            startAngle = start + 180f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w / 2f - rw, h / 2f - rh),
            size = Size(rw * 2f, rh * 2f),
            style = Stroke(width = h * 0.05f, cap = StrokeCap.Round)
        )
    }
    nt4Edge(h * 0.13f, 999f, gold.copy(alpha = 0.20f + 0.2f * nt4Wave(t, 1.6f, 0f)), h * 0.03f)
    // Kilau emas menyusuri tepi atas (ke kanan) dan bawah (ke kiri) tanpa henti.
    val seg = w * 0.04f
    val posTop = nt4Fract(t * 0.4f) * w
    val posBot = w - nt4Fract(t * 0.4f + 0.5f) * w
    val m = h * 0.5f
    for (k in 0 until 5) {
        val a = 0.95f - 0.18f * k
        val x1 = (posTop - (k + 1) * seg).coerceIn(m, w - m)
        val x2 = (posTop - k * seg).coerceIn(m, w - m)
        drawLine(color = cream.copy(alpha = a), start = Offset(x1, h * 0.05f), end = Offset(x2, h * 0.05f), strokeWidth = h * 0.06f)
        val y1 = (posBot + k * seg).coerceIn(m, w - m)
        val y2 = (posBot + (k + 1) * seg).coerceIn(m, w - m)
        drawLine(color = cream.copy(alpha = a), start = Offset(y1, h * 0.95f), end = Offset(y2, h * 0.95f), strokeWidth = h * 0.06f)
    }
    // Bintang kecil berkedip di dekat kedua ujung.
    for (i in 0 until 6) {
        val tw = nt4Wave(t, 2.6f + 0.35f * i, i * 1.7f)
        val left = i % 2 == 0
        val x = if (left) h * (0.45f + 0.18f * (i / 2)) else w - h * (0.45f + 0.18f * (i / 2))
        val y = h * (0.3f + 0.4f * nt4Hash(i + 4f))
        nt4Star(p, x, y, h * (0.03f + 0.08f * tw * tw), cream.copy(alpha = 0.4f + 0.6f * tw))
    }
    nt4Edge(h * 0.03f, 999f, gold.copy(alpha = 0.95f), h * 0.06f)
}

// ---------------------------------------------------------------- 19. Celestial Knight

private fun nt4Celestial(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFEAF6FF),
        family = FontFamily.Default,
        weight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        fontSize = 14.sp,
        padH = 46.dp,
        padV = 6.dp,
        draw = { t -> nt4DrawCelestial(t, p) }
    )
}

// Sayap empat bulu. dir = 1 untuk sayap kiri (mengarah ke kiri), -1 untuk sayap kanan.
private fun DrawScope.nt4Wing(bx: Float, by: Float, dir: Float, t: Float) {
    val h = size.height
    for (i in 0 until 4) {
        val flap = sin(t * 1.8f + i * 0.3f) * 8f
        val a = (-36f + 24f * i + flap) * NT4_PI / 180f
        val len = h * (if (i == 0 || i == 3) 0.70f else 0.82f)
        val ex = bx - dir * cos(a) * len
        val ey = by + sin(a) * len
        drawLine(color = Color(0xFF9FD8FF).copy(alpha = 0.9f), start = Offset(bx, by), end = Offset(ex, ey), strokeWidth = h * 0.085f, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFEAF6FF), start = Offset(bx, by), end = Offset(ex, ey), strokeWidth = h * 0.03f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.nt4DrawCelestial(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val sky = Color(0xFF6EC0FF)
    val r = h * 0.28f
    drawRoundRect(color = Color(0xFF0A1830), cornerRadius = CornerRadius(r, r))
    nt4Edge(h * 0.1f, r, sky.copy(alpha = 0.07f + 0.1f * nt4Wave(t, 1.8f, 0f)), h * 0.16f)
    val x0 = h * 1.3f
    val span = (w - h * 2.6f).coerceAtLeast(0f)
    // Cahaya jatuh perlahan.
    for (i in 0 until 6) {
        val f = nt4Fract(t * (0.10f + 0.03f * (i % 3)) + i * 0.17f)
        val x = x0 + span * nt4Hash(i + 7f)
        val y = h * (0.05f + 0.9f * f)
        drawCircle(color = Color(0xFFCDEBFF).copy(alpha = sin(f * NT4_PI) * 0.7f), radius = h * 0.025f, center = Offset(x, y))
    }
    // Bintang berkelap-kelip di pita atas dan bawah.
    for (i in 0 until 6) {
        val tw = nt4Wave(t, 2.4f + 0.3f * i, i * 1.9f)
        val x = x0 + span * nt4Hash(i + 21f)
        val y = if (i % 2 == 0) h * 0.13f else h * 0.87f
        nt4Star(p, x, y, h * (0.03f + 0.08f * tw * tw), Color.White.copy(alpha = 0.4f + 0.6f * tw))
    }
    nt4Edge(h * 0.03f, r, Color(0xFFB8DCF5).copy(alpha = 0.95f), h * 0.06f)
    // Sayap besar di kedua sisi, mengepak pelan.
    clipRect(0f, 0f, w, h) {
        nt4Wing(h * 1.0f, h * 0.5f, 1f, t)
        nt4Wing(w - h * 1.0f, h * 0.5f, -1f, t)
    }
}

// ---------------------------------------------------------------- 20. Divine Emperor

private fun nt4Emperor(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFE680),
        family = FontFamily.Serif,
        weight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 42.dp,
        padV = 13.dp,
        draw = { t -> nt4DrawEmperor(t, p) }
    )
}

private fun DrawScope.nt4DrawEmperor(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFD34D)
    val white = Color(0xFFFFF8E0)
    val r = h * 0.14f
    val pulse = nt4Wave(t, 2f, 0f)
    val cx = w / 2f
    drawRoundRect(color = Color(0xFF1A1508), cornerRadius = CornerRadius(r, r))
    nt4Edge(h * 0.1f, r, gold.copy(alpha = 0.06f + 0.12f * pulse), h * 0.14f)
    // Sinar tipis memancar ke atas dari mahkota (hanya di pita atas).
    clipRect(0f, 0f, w, h * 0.3f) {
        for (i in 0 until 7) {
            val a = -NT4_PI * (0.1f + 0.8f * i / 6f)
            val al = 0.15f + 0.4f * nt4Wave(t, 2.5f, i * 0.9f)
            drawLine(
                color = white.copy(alpha = al),
                start = Offset(cx, h * 0.2f),
                end = Offset(cx + cos(a) * h * 0.7f, h * 0.2f + sin(a) * h * 0.7f),
                strokeWidth = h * 0.025f
            )
        }
    }
    // Jubah garis di kedua sisi, berpendar bergantian.
    for (side in 0 until 2) {
        for (i in 0 until 3) {
            val x = if (side == 0) h * (0.25f + 0.13f * i) else w - h * (0.25f + 0.13f * i)
            val a = 0.1f + 0.6f * nt4Wave(t, 3f, i * 1.2f + side * 3f)
            drawLine(color = gold.copy(alpha = a), start = Offset(x, h * 0.32f), end = Offset(x, h * 0.72f), strokeWidth = h * 0.035f, cap = StrokeCap.Round)
        }
    }
    // Cahaya suci naik di sisi kiri dan kanan.
    for (i in 0 until 6) {
        val f = nt4Fract(t * (0.14f + 0.03f * (i % 3)) + i * 0.17f)
        val x = if (i % 2 == 0) h * (0.3f + 0.5f * nt4Hash(i + 3f)) else w - h * (0.3f + 0.5f * nt4Hash(i + 3f))
        val y = h * (0.95f - 0.6f * f)
        drawCircle(color = white.copy(alpha = sin(f * NT4_PI) * 0.8f), radius = h * 0.022f, center = Offset(x, y))
    }
    nt4Edge(h * 0.03f, r, gold.copy(alpha = 0.95f), h * 0.05f)
    nt4Edge(h * 0.09f, r * 0.7f, white.copy(alpha = 0.3f + 0.3f * pulse), h * 0.02f)
    // Mahkota besar di tengah atas.
    val a = h * 0.3f
    p.reset()
    p.moveTo(cx - a, h * 0.25f)
    p.lineTo(cx - a, h * 0.08f)
    p.lineTo(cx - a * 0.5f, h * 0.16f)
    p.lineTo(cx, h * 0.03f)
    p.lineTo(cx + a * 0.5f, h * 0.16f)
    p.lineTo(cx + a, h * 0.08f)
    p.lineTo(cx + a, h * 0.25f)
    p.close()
    drawPath(p, gold)
    drawPath(p, white.copy(alpha = 0.5f + 0.4f * pulse), style = Stroke(width = h * 0.02f))
    drawCircle(color = white, radius = h * 0.025f, center = Offset(cx - a, h * 0.08f))
    drawCircle(color = white, radius = h * 0.025f, center = Offset(cx + a, h * 0.08f))
    drawCircle(color = Color.White.copy(alpha = 0.5f + 0.5f * pulse), radius = h * 0.03f, center = Offset(cx, h * 0.03f))
}
