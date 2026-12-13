package id.my.reikuroanime.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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

// Nametag Gelar 6 sampai 10. Canvas saja, tanpa blur atau shader.
// t = waktu dalam detik. Path dibuat sekali per nametag lalu dipakai ulang.

private const val NT2_PI = 3.14159265f

private fun nt2Fract(x: Float): Float = x - floor(x)

private fun nt2Wave(t: Float, speed: Float, phase: Float): Float =
    0.5f + 0.5f * sin(t * speed + phase)

private fun nt2Hash(n: Float): Float = nt2Fract(sin(n * 12.9898f) * 43758.5453f)

internal fun nametagStyleSet2(id: Int): NametagStyle = when (id) {
    6 -> nt2Warrior()
    7 -> nt2Elite()
    8 -> nt2Hunter()
    9 -> nt2Knight()
    else -> nt2Master()
}

private fun DrawScope.nt2Edge(inset: Float, radius: Float, color: Color, width: Float) {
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
private fun DrawScope.nt2Star(p: Path, cx: Float, cy: Float, r: Float, color: Color) {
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

// ---------------------------------------------------------------- 6. Anime Warrior

private fun nt2Warrior(): NametagStyle = NametagStyle(
    textColor = Color(0xFFE6ECF2),
    family = FontFamily.Default,
    weight = FontWeight.Black,
    letterSpacing = 1.sp,
    fontSize = 14.sp,
    padH = 20.dp,
    padV = 6.dp,
    draw = { t -> nt2DrawWarrior(t) }
)

private fun DrawScope.nt2DrawWarrior(t: Float) {
    val w = size.width
    val h = size.height
    val steel = Color(0xFFB8C4D0)
    val r = h * 0.14f
    drawRoundRect(color = Color(0xFF12161B), cornerRadius = CornerRadius(r, r))
    // Lapisan baja: garis terang di atas, bayangan di bawah.
    drawLine(color = steel.copy(alpha = 0.45f), start = Offset(h * 0.35f, h * 0.12f), end = Offset(w - h * 0.35f, h * 0.12f), strokeWidth = h * 0.04f)
    drawLine(color = Color.Black.copy(alpha = 0.6f), start = Offset(h * 0.35f, h * 0.88f), end = Offset(w - h * 0.35f, h * 0.88f), strokeWidth = h * 0.05f)
    // Kilauan logam menyapu, lalu jeda.
    val ph = nt2Fract(t / 2.8f)
    if (ph < 0.6f) {
        val x = -h + (ph / 0.6f) * (w + h * 2f)
        clipRect(0f, 0f, w, h) {
            drawLine(color = Color.White.copy(alpha = 0.28f), start = Offset(x, h), end = Offset(x + h * 0.6f, 0f), strokeWidth = h * 0.2f)
            drawLine(color = Color.White.copy(alpha = 0.14f), start = Offset(x - h * 0.35f, h), end = Offset(x + h * 0.25f, 0f), strokeWidth = h * 0.08f)
        }
    }
    // Percikan api dari tepi bawah, titik asal pindah tiap putaran.
    val cyc = 1.3f
    val k = floor(t / cyc)
    val f = nt2Fract(t / cyc)
    val ox = w * (0.2f + 0.6f * nt2Hash(k))
    for (i in 0 until 6) {
        val a = -NT2_PI * (0.2f + 0.6f * (i / 5f))
        val d = f * h * 0.7f * (0.6f + 0.4f * nt2Hash(i + 1f + k))
        val x = ox + cos(a) * d
        val y = h * 0.92f + sin(a) * d + f * f * h * 0.25f
        drawCircle(color = Color(0xFFFFB347).copy(alpha = (1f - f) * 0.9f), radius = h * 0.03f, center = Offset(x, y))
    }
    nt2Edge(h * 0.03f, r, steel.copy(alpha = 0.85f + 0.15f * nt2Wave(t, 2f, 0f)), h * 0.07f)
    // Paku di empat sudut.
    val m = h * 0.2f
    for (c in 0 until 4) {
        val px = if (c % 2 == 0) m else w - m
        val py = if (c < 2) m else h - m
        drawCircle(color = steel, radius = h * 0.06f, center = Offset(px, py))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = h * 0.02f, center = Offset(px - h * 0.015f, py - h * 0.015f))
    }
}

// ---------------------------------------------------------------- 7. Elite Otaku

private fun nt2Elite(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFE08A),
        family = FontFamily.Serif,
        weight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        fontSize = 14.sp,
        padH = 30.dp,
        padV = 6.dp,
        draw = { t -> nt2DrawElite(t, p) }
    )
}

private fun DrawScope.nt2DrawElite(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFC83D)
    val r = h * 0.3f
    drawRoundRect(color = Color(0xFF1A1305), cornerRadius = CornerRadius(r, r))
    nt2Edge(h * 0.14f, r * 0.7f, gold.copy(alpha = 0.25f + 0.2f * nt2Wave(t, 2.2f, 0f)), h * 0.03f)
    // Sapuan cahaya emas, jeda di antara putaran.
    val ph = nt2Fract(t / 3f)
    if (ph < 0.55f) {
        val x = -h + (ph / 0.55f) * (w + h * 2f)
        clipRect(0f, 0f, w, h) {
            drawLine(color = Color(0xFFFFF1B8).copy(alpha = 0.20f), start = Offset(x, h), end = Offset(x + h * 0.6f, 0f), strokeWidth = h * 0.22f)
        }
    }
    // Kelap-kelip di pita atas dan bawah (jauh dari tulisan).
    for (i in 0 until 7) {
        val tw = nt2Wave(t, 2.5f + 0.3f * i, i * 1.7f)
        val x = h * 1.1f + (w - h * 2.2f).coerceAtLeast(0f) * nt2Hash(i + 3f)
        val y = if (i % 2 == 0) h * 0.13f else h * 0.87f
        nt2Star(p, x, y, h * (0.03f + 0.09f * tw * tw), Color(0xFFFFF1B8).copy(alpha = 0.4f + 0.6f * tw))
    }
    nt2Edge(h * 0.03f, r, gold.copy(alpha = 0.95f), h * 0.06f)
    // Bintang besar di kedua ujung, berdenyut bergantian.
    nt2Star(p, h * 0.52f, h / 2f, h * (0.24f + 0.05f * nt2Wave(t, 3f, 0f)), gold)
    nt2Star(p, w - h * 0.52f, h / 2f, h * (0.24f + 0.05f * nt2Wave(t, 3f, NT2_PI)), gold)
}

// ---------------------------------------------------------------- 8. Shadow Hunter

private fun nt2Hunter(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFD9D2E6),
        family = FontFamily.Default,
        weight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 38.dp,
        padV = 6.dp,
        draw = { t -> nt2DrawHunter(t, p) }
    )
}

// Bingkai bergerigi di tepi atas dan bawah.
private fun DrawScope.nt2JagPath(p: Path) {
    val w = size.width
    val h = size.height
    val tooth = h * 0.16f
    val n = (w / (h * 0.4f)).toInt().coerceAtLeast(2)
    val step = w / n
    p.reset()
    p.moveTo(0f, tooth)
    for (i in 0 until n) {
        p.lineTo(step * i + step * 0.5f, 0f)
        p.lineTo(step * (i + 1), tooth)
    }
    p.lineTo(w, h - tooth)
    for (i in n - 1 downTo 0) {
        p.lineTo(step * i + step * 0.5f, h)
        p.lineTo(step * i, h - tooth)
    }
    p.close()
}

private fun DrawScope.nt2Eye(cx: Float, cy: Float, open: Float) {
    val h = size.height
    val red = Color(0xFFFF2D3D)
    drawOval(color = red.copy(alpha = 0.18f), topLeft = Offset(cx - h * 0.24f, cy - h * 0.12f * open), size = Size(h * 0.48f, h * 0.24f * open))
    drawOval(color = red, topLeft = Offset(cx - h * 0.16f, cy - h * 0.07f * open), size = Size(h * 0.32f, h * 0.14f * open))
    if (open > 0.5f) {
        drawLine(color = Color(0xFF200008), start = Offset(cx, cy - h * 0.06f), end = Offset(cx, cy + h * 0.06f), strokeWidth = h * 0.03f)
    }
}

private fun DrawScope.nt2DrawHunter(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    nt2JagPath(p)
    drawPath(p, Color(0xFF09090F))
    // Asap gelap bergulung pelan di dalam bingkai.
    clipPath(p) {
        for (i in 0 until 5) {
            val x = w * nt2Fract(t * (0.03f + 0.012f * i) + i * 0.2f)
            val y = h * (0.35f + 0.3f * nt2Wave(t, 0.6f + 0.15f * i, i * 1.3f))
            drawCircle(color = Color(0xFF3A3050).copy(alpha = 0.40f), radius = h * (0.45f + 0.08f * i), center = Offset(x, y))
        }
    }
    drawPath(p, Color(0xFF6A4A9C).copy(alpha = 0.55f + 0.3f * nt2Wave(t, 1.4f, 0f)), style = Stroke(width = h * 0.05f))
    // Dua mata merah berkedip.
    val bl = nt2Fract(t / 3.5f)
    val open = if (bl > 0.92f) 0.1f else 1f
    nt2Eye(h * 0.6f, h / 2f, open)
    nt2Eye(w - h * 0.6f, h / 2f, open)
}

// ---------------------------------------------------------------- 9. Arcane Knight

private fun nt2Knight(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE3E0FF),
        family = FontFamily.Serif,
        weight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        fontSize = 13.sp,
        padH = 40.dp,
        padV = 6.dp,
        draw = { t -> nt2DrawKnight(t, p) }
    )
}

// Bentuk perisai: atas rata, sisi turun, bawah meruncing pendek.
private fun DrawScope.nt2ShieldPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, inset + c)
    p.lineTo(w - inset, h * 0.62f)
    p.lineTo(w * 0.5f + h * 0.9f, h - inset)
    p.lineTo(w * 0.5f - h * 0.9f, h - inset)
    p.lineTo(inset, h * 0.62f)
    p.lineTo(inset, inset + c)
    p.close()
}

// Lingkaran sihir: cincin, 8 tanda berputar, segitiga berputar berlawanan.
private fun DrawScope.nt2Rune(cx: Float, cy: Float, r: Float, ang: Float, color: Color) {
    val sw = r * 0.12f
    drawCircle(color = color.copy(alpha = 0.8f), radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
    for (i in 0 until 8) {
        val a = ang + i * NT2_PI / 4f
        drawLine(
            color = color, start = Offset(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.62f),
            end = Offset(cx + cos(a) * r * 0.88f, cy + sin(a) * r * 0.88f), strokeWidth = sw, cap = StrokeCap.Round
        )
    }
    for (i in 0 until 3) {
        val a1 = -ang * 1.3f + i * 2f * NT2_PI / 3f
        val a2 = -ang * 1.3f + (i + 1) * 2f * NT2_PI / 3f
        drawLine(
            color = color.copy(alpha = 0.9f), start = Offset(cx + cos(a1) * r * 0.5f, cy + sin(a1) * r * 0.5f),
            end = Offset(cx + cos(a2) * r * 0.5f, cy + sin(a2) * r * 0.5f), strokeWidth = sw * 0.8f
        )
    }
}

private fun DrawScope.nt2DrawKnight(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val violet = Color(0xFF7C5CFF)
    val cyan = Color(0xFF7FE9FF)
    val c = h * 0.2f
    nt2ShieldPath(p, 0f, c)
    drawPath(p, Color(0xFF0E0A22))
    // Rune menyala bergantian di sepanjang tepi atas.
    val x0 = h * 1.25f
    val span = (w - h * 2.5f).coerceAtLeast(0f)
    for (i in 0 until 5) {
        val x = x0 + span * (i / 4f)
        val a = 0.15f + 0.85f * nt2Wave(t, 3f, i * 1.26f)
        val s = h * 0.06f
        drawLine(color = cyan.copy(alpha = a), start = Offset(x - s, h * 0.2f), end = Offset(x + s, h * 0.2f), strokeWidth = h * 0.035f, cap = StrokeCap.Round)
        drawLine(color = cyan.copy(alpha = a), start = Offset(x, h * 0.2f - s), end = Offset(x, h * 0.2f + s), strokeWidth = h * 0.035f, cap = StrokeCap.Round)
    }
    // Partikel magis naik.
    for (i in 0 until 6) {
        val f = nt2Fract(t * (0.12f + 0.03f * i) + i * 0.17f)
        val x = x0 + span * nt2Hash(i + 5f)
        val y = h * (0.95f - 0.85f * f)
        drawCircle(color = violet.copy(alpha = sin(f * NT2_PI) * 0.8f), radius = h * 0.03f, center = Offset(x, y))
    }
    nt2ShieldPath(p, h * 0.1f, c * 0.8f)
    drawPath(p, violet.copy(alpha = 0.12f + 0.15f * nt2Wave(t, 2f, 0f)), style = Stroke(width = h * 0.16f))
    nt2ShieldPath(p, h * 0.03f, c)
    drawPath(p, violet.copy(alpha = 0.95f), style = Stroke(width = h * 0.06f))
    // Dua lingkaran sihir berputar berlawanan arah.
    val ang = t * 1.6f
    nt2Rune(h * 0.62f, h * 0.48f, h * 0.27f, ang, cyan)
    nt2Rune(w - h * 0.62f, h * 0.48f, h * 0.27f, -ang, cyan)
}

// ---------------------------------------------------------------- 10. Anime Master

private fun nt2Master(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFE9A8),
        family = FontFamily.Default,
        weight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 34.dp,
        padV = 6.dp,
        draw = { t -> nt2DrawMaster(t, p) }
    )
}

// Papan gulungan: keempat sudut melengkung ke dalam (cekung).
private fun DrawScope.nt2ScrollPath(p: Path, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(c, 0f)
    p.lineTo(w - c, 0f)
    p.arcTo(Rect(w - c, -c, w + c, c), 180f, -90f, false)
    p.lineTo(w, h - c)
    p.arcTo(Rect(w - c, h - c, w + c, h + c), 270f, -90f, false)
    p.lineTo(c, h)
    p.arcTo(Rect(-c, h - c, c, h + c), 0f, -90f, false)
    p.lineTo(0f, c)
    p.arcTo(Rect(-c, -c, c, c), 90f, -90f, false)
    p.close()
}

// Permata bulat dengan dua busur cahaya yang berputar.
private fun DrawScope.nt2Medallion(cx: Float, cy: Float, r: Float, ang: Float, pulse: Float) {
    val gold = Color(0xFFFFC83D)
    drawCircle(color = Color(0xFF2A1250), radius = r, center = Offset(cx, cy))
    drawCircle(color = Color(0xFFB57CFF).copy(alpha = 0.35f + 0.4f * pulse), radius = r * 0.45f, center = Offset(cx, cy))
    drawCircle(color = gold, radius = r, center = Offset(cx, cy), style = Stroke(width = r * 0.14f))
    val tl = Offset(cx - r * 1.25f, cy - r * 1.25f)
    val sz = Size(r * 2.5f, r * 2.5f)
    drawArc(color = Color(0xFFFFF1B8), startAngle = ang, sweepAngle = 70f, useCenter = false, topLeft = tl, size = sz, style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
    drawArc(color = Color(0xFFD9A8FF), startAngle = ang + 180f, sweepAngle = 50f, useCenter = false, topLeft = tl, size = sz, style = Stroke(width = r * 0.12f, cap = StrokeCap.Round))
}

private fun DrawScope.nt2DrawMaster(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFC83D)
    val purple = Color(0xFF9D5CFF)
    val c = h * 0.28f
    val pulse = nt2Wave(t, 2.2f, 0f)
    nt2ScrollPath(p, c)
    drawPath(p, Color(0xFF160A28))
    // Aura ungu berdenyut di dalam tepi.
    clipPath(p) {
        drawRect(color = purple.copy(alpha = 0.06f + 0.08f * pulse), topLeft = Offset(0f, h * 0.55f), size = Size(w, h * 0.45f))
    }
    // Partikel emas naik di antara kedua permata.
    val x0 = h * 1.15f
    val span = (w - h * 2.3f).coerceAtLeast(0f)
    for (i in 0 until 6) {
        val f = nt2Fract(t * (0.14f + 0.03f * i) + i * 0.16f)
        val x = x0 + span * nt2Hash(i + 9f)
        val y = h * (0.95f - 0.85f * f)
        drawCircle(color = gold.copy(alpha = sin(f * NT2_PI) * 0.85f), radius = h * 0.03f, center = Offset(x, y))
    }
    // Kilau emas menyusuri tepi atas (kanan) dan bawah (kiri).
    val len = (w - c * 2f).coerceAtLeast(1f)
    val pt = c + nt2Fract(t * 0.35f) * len
    val pb = c + (1f - nt2Fract(t * 0.35f + 0.5f)) * len
    for (k in 0 until 5) {
        val a = 0.95f - 0.18f * k
        val d = k * h * 0.12f
        drawLine(color = Color(0xFFFFF1B8).copy(alpha = a), start = Offset((pt - d - h * 0.1f).coerceAtLeast(c), h * 0.05f), end = Offset((pt - d).coerceAtLeast(c), h * 0.05f), strokeWidth = h * 0.05f)
        drawLine(color = purple.copy(alpha = a), start = Offset((pb + d).coerceAtMost(w - c), h * 0.95f), end = Offset((pb + d + h * 0.1f).coerceAtMost(w - c), h * 0.95f), strokeWidth = h * 0.05f)
    }
    nt2ScrollPath(p, c)
    drawPath(p, purple.copy(alpha = 0.25f + 0.25f * pulse), style = Stroke(width = h * 0.14f))
    drawPath(p, gold, style = Stroke(width = h * 0.05f))
    // Dua permata dengan cahaya berputar berlawanan arah.
    val ang = (t * 150f) % 360f
    nt2Medallion(h * 0.62f, h / 2f, h * 0.25f, ang, pulse)
    nt2Medallion(w - h * 0.62f, h / 2f, h * 0.25f, 360f - ang, 1f - pulse)
}
