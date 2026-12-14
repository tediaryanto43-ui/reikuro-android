package id.my.reikuroanime.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Nametag Gelar 21 sampai 25. Canvas saja, tanpa blur atau shader.
// t = waktu dalam detik. Path dibuat sekali per nametag lalu dipakai ulang.

private const val NT5_PI = 3.14159265f

private fun nt5Fract(x: Float): Float = x - floor(x)

private fun nt5Wave(t: Float, speed: Float, phase: Float): Float =
    0.5f + 0.5f * sin(t * speed + phase)

private fun nt5Hash(n: Float): Float = nt5Fract(sin(n * 12.9898f) * 43758.5453f)

internal fun nametagStyleSet5(id: Int): NametagStyle = when (id) {
    21 -> nt5Transcend()
    22 -> nt5Monarch()
    23 -> nt5Deity()
    24 -> nt5Absolute()
    else -> nt5Sovereign()
}

private fun DrawScope.nt5Edge(inset: Float, radius: Float, color: Color, width: Float) {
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
private fun DrawScope.nt5Star(p: Path, cx: Float, cy: Float, r: Float, color: Color) {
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

// Mahkota kecil di tengah atas. fill = warna isi, line = warna garis.
private fun DrawScope.nt5Crown(p: Path, cx: Float, a: Float, fill: Color, line: Color, pulse: Float) {
    val h = size.height
    p.reset()
    p.moveTo(cx - a, h * 0.22f)
    p.lineTo(cx - a, h * 0.08f)
    p.lineTo(cx - a * 0.5f, h * 0.15f)
    p.lineTo(cx, h * 0.03f)
    p.lineTo(cx + a * 0.5f, h * 0.15f)
    p.lineTo(cx + a, h * 0.08f)
    p.lineTo(cx + a, h * 0.22f)
    p.close()
    drawPath(p, fill)
    drawPath(p, line, style = Stroke(width = h * 0.025f))
    drawCircle(color = Color.White.copy(alpha = 0.4f + 0.6f * pulse), radius = h * 0.025f, center = Offset(cx, h * 0.03f))
}

// ---------------------------------------------------------------- 21. Transcendent

private fun nt5Transcend(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE6F6FF),
        family = FontFamily.Default,
        weight = FontWeight.Light,
        letterSpacing = 2.5.sp,
        fontSize = 14.sp,
        padH = 32.dp,
        padV = 7.dp,
        draw = { t -> nt5DrawTranscend(t, p) }
    )
}

private fun DrawScope.nt5DrawTranscend(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val cyan = Color(0xFF3FE0FF)
    val r = h / 2f
    drawRoundRect(color = Color(0xFF06182A), cornerRadius = CornerRadius(r, r))
    // Tiga cincin gelombang memancar dari tengah (alpha rendah agar tulisan tetap jelas).
    clipRect(0f, 0f, w, h) {
        for (k in 0 until 3) {
            val f = nt5Fract(t * 0.3f + k / 3f)
            val rw = w * (0.08f + 0.5f * f)
            val rh = h * (0.15f + 0.7f * f)
            drawOval(
                color = cyan.copy(alpha = (1f - f) * 0.28f),
                topLeft = Offset(w / 2f - rw, h / 2f - rh),
                size = Size(rw * 2f, rh * 2f),
                style = Stroke(width = h * 0.04f)
            )
        }
    }
    // Dua garis bergelombang di dekat tepi atas dan bawah, bergeser berlawanan.
    for (side in 0 until 2) {
        val y0 = if (side == 0) h * 0.15f else h * 0.85f
        val dir = if (side == 0) 1f else -1f
        p.reset()
        val n = 28
        for (i in 0..n) {
            val x = r + (w - 2f * r) * i / n
            val y = y0 + sin(t * 2.6f * dir + i * 0.8f) * h * 0.045f
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, Color(0xFF9FF0FF).copy(alpha = 0.6f), style = Stroke(width = h * 0.03f))
    }
    // Titik dimensi melayang.
    for (i in 0 until 5) {
        val f = nt5Fract(t * (0.1f + 0.03f * i) + i * 0.2f)
        val x = r + (w - 2f * r) * nt5Hash(i + 1f)
        val y = h * (0.9f - 0.8f * f)
        drawCircle(color = Color(0xFFCFF8FF).copy(alpha = sin(f * NT5_PI) * 0.7f), radius = h * 0.025f, center = Offset(x, y))
    }
    nt5Edge(h * 0.03f, r, cyan.copy(alpha = 0.6f + 0.35f * nt5Wave(t, 2f, 0f)), h * 0.055f)
}

// ---------------------------------------------------------------- 22. Eternal Monarch

private fun nt5Monarch(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE8B84A),
        family = FontFamily.Serif,
        weight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 42.dp,
        padV = 12.dp,
        draw = { t -> nt5DrawMonarch(t, p) }
    )
}

// Gulungan spiral di ujung. dir = 1 untuk kiri, -1 untuk kanan.
private fun DrawScope.nt5Scroll(cx: Float, cy: Float, r: Float, dir: Float, color: Color) {
    val sw = r * 0.16f
    val start = if (dir > 0f) 90f else -90f
    val sweep = if (dir > 0f) 270f else -270f
    drawArc(color = color, startAngle = start, sweepAngle = sweep, useCenter = false, topLeft = Offset(cx - r, cy - r), size = Size(r * 2f, r * 2f), style = Stroke(width = sw, cap = StrokeCap.Round))
    drawArc(color = color, startAngle = start, sweepAngle = sweep, useCenter = false, topLeft = Offset(cx - r * 0.55f, cy - r * 0.55f), size = Size(r * 1.1f, r * 1.1f), style = Stroke(width = sw, cap = StrokeCap.Round))
    drawCircle(color = color, radius = sw * 0.8f, center = Offset(cx, cy))
}

private fun DrawScope.nt5DrawMonarch(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFE8B84A)
    val cream = Color(0xFFFFE9A8)
    val r = h * 0.16f
    val pulse = nt5Wave(t, 2f, 0f)
    drawRoundRect(color = Color(0xFF060606), cornerRadius = CornerRadius(r, r))
    nt5Edge(h * 0.12f, r, gold.copy(alpha = 0.06f + 0.1f * pulse), h * 0.16f)
    val x0 = h * 1.0f
    val span = (w - h * 2f).coerceAtLeast(0f)
    // Bara emas naik.
    for (i in 0 until 6) {
        val f = nt5Fract(t * (0.14f + 0.03f * (i % 3)) + i * 0.17f)
        val x = x0 + span * nt5Hash(i + 8f)
        val y = h * (0.97f - 0.9f * f)
        drawCircle(color = Color(0xFFFFC83D).copy(alpha = sin(f * NT5_PI) * 0.85f), radius = h * 0.022f, center = Offset(x, y))
    }
    // Kilau emas menyusuri tepi bawah (ke kanan) dan tepi atas (ke kiri).
    val seg = w * 0.04f
    val posB = nt5Fract(t * 0.4f) * w
    val posT = w - nt5Fract(t * 0.4f + 0.5f) * w
    val m = h * 0.3f
    for (k in 0 until 5) {
        val a = 0.95f - 0.18f * k
        val x1 = (posB - (k + 1) * seg).coerceIn(m, w - m)
        val x2 = (posB - k * seg).coerceIn(m, w - m)
        drawLine(color = cream.copy(alpha = a), start = Offset(x1, h * 0.95f), end = Offset(x2, h * 0.95f), strokeWidth = h * 0.045f)
        val y1 = (posT + k * seg).coerceIn(m, w - m)
        val y2 = (posT + (k + 1) * seg).coerceIn(m, w - m)
        drawLine(color = cream.copy(alpha = a), start = Offset(y1, h * 0.05f), end = Offset(y2, h * 0.05f), strokeWidth = h * 0.045f)
    }
    nt5Edge(h * 0.03f, r, gold.copy(alpha = 0.95f), h * 0.05f)
    nt5Scroll(h * 0.6f, h * 0.55f, h * 0.2f, 1f, gold)
    nt5Scroll(w - h * 0.6f, h * 0.55f, h * 0.2f, -1f, gold)
    // Mahkota hitam bergaris emas di tengah atas.
    nt5Crown(p, w / 2f, h * 0.22f, Color(0xFF0C0C0C), gold, pulse)
}

// ---------------------------------------------------------------- 23. Supreme Deity

private fun nt5Deity(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFF4DC),
        family = FontFamily.Serif,
        weight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        fontSize = 14.sp,
        padH = 38.dp,
        padV = 13.dp,
        draw = { t -> nt5DrawDeity(t, p) }
    )
}

private fun DrawScope.nt5DrawDeity(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFD866)
    val white = Color(0xFFFFFBEA)
    val r = h * 0.2f
    val pulse = nt5Wave(t, 1.8f, 0f)
    drawRoundRect(color = Color(0xFF17140C), cornerRadius = CornerRadius(r, r))
    // Sinar ilahi memancar ke samping dari kedua ujung.
    clipRect(0f, 0f, w, h) {
        for (side in 0 until 2) {
            val bx = if (side == 0) 0f else w
            val dir = if (side == 0) 1f else -1f
            for (i in 0 until 5) {
                val a = (-0.5f + i * 0.25f)
                val al = 0.08f + 0.2f * nt5Wave(t, 2f, i * 1.1f + side * 2f)
                drawLine(
                    color = white.copy(alpha = al),
                    start = Offset(bx, h * 0.55f),
                    end = Offset(bx + dir * h * 1.6f * cos(a), h * 0.55f + h * 1.6f * sin(a)),
                    strokeWidth = h * 0.05f
                )
            }
        }
    }
    // Partikel putih naik.
    val x0 = h * 0.8f
    val span = (w - h * 1.6f).coerceAtLeast(0f)
    for (i in 0 until 7) {
        val f = nt5Fract(t * (0.12f + 0.03f * (i % 3)) + i * 0.14f)
        val x = x0 + span * nt5Hash(i + 14f)
        val y = h * (0.97f - 0.8f * f)
        drawCircle(color = white.copy(alpha = sin(f * NT5_PI) * 0.8f), radius = h * 0.022f, center = Offset(x, y))
    }
    nt5Edge(h * 0.03f, r, gold.copy(alpha = 0.95f), h * 0.05f)
    nt5Edge(h * 0.1f, r * 0.7f, white.copy(alpha = 0.2f + 0.3f * pulse), h * 0.02f)
    // Halo besar di atas, dua lapis berdenyut.
    val cx = w / 2f
    drawOval(
        color = gold.copy(alpha = 0.4f + 0.5f * pulse),
        topLeft = Offset(cx - h * 0.55f, h * 0.02f),
        size = Size(h * 1.1f, h * 0.2f),
        style = Stroke(width = h * 0.04f)
    )
    drawOval(
        color = white.copy(alpha = 0.25f + 0.4f * (1f - pulse)),
        topLeft = Offset(cx - h * 0.4f, h * 0.06f),
        size = Size(h * 0.8f, h * 0.12f),
        style = Stroke(width = h * 0.025f)
    )
    nt5Star(p, cx, h * 0.12f, h * (0.05f + 0.04f * pulse), white)
}

// ---------------------------------------------------------------- 24. Absolute Being

private fun nt5Absolute(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFEDE6FF),
        family = FontFamily.Default,
        weight = FontWeight.ExtraBold,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 42.dp,
        padV = 7.dp,
        draw = { t -> nt5DrawAbsolute(t, p) }
    )
}

// Galaksi spiral dari titik-titik. dir = arah putar.
private fun DrawScope.nt5Galaxy(cx: Float, cy: Float, r: Float, ang: Float, dir: Float) {
    drawCircle(color = Color(0xFFB89CFF).copy(alpha = 0.35f), radius = r * 0.28f, center = Offset(cx, cy))
    drawCircle(color = Color(0xFFFFFFFF), radius = r * 0.09f, center = Offset(cx, cy))
    for (arm in 0 until 2) {
        for (j in 0 until 5) {
            val a = dir * ang + arm * NT5_PI + j * 0.6f
            val rad = r * (0.25f + 0.18f * j)
            val col = if (j % 2 == 0) Color(0xFFD9C8FF) else Color(0xFF7FC4FF)
            drawCircle(
                color = col.copy(alpha = 0.95f - 0.12f * j),
                radius = r * (0.075f - 0.007f * j),
                center = Offset(cx + cos(a) * rad, cy + sin(a) * rad * 0.9f)
            )
        }
    }
}

private fun DrawScope.nt5DrawAbsolute(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val violet = Color(0xFF8A5CFF)
    val r = h * 0.3f
    drawRoundRect(color = Color(0xFF05040F), cornerRadius = CornerRadius(r, r))
    // Bintang berkedip di latar, di antara kedua galaksi.
    val x0 = h * 1.3f
    val span = (w - h * 2.6f).coerceAtLeast(0f)
    for (i in 0 until 8) {
        val tw = nt5Wave(t, 2f + 0.4f * i, i * 1.7f)
        val x = x0 + span * nt5Hash(i + 40f)
        val y = h * (0.15f + 0.7f * nt5Hash(i + 60f))
        drawCircle(color = Color.White.copy(alpha = 0.2f + 0.6f * tw), radius = h * (0.015f + 0.012f * tw), center = Offset(x, y))
    }
    // Komet kecil melintas sesekali, dengan ekor.
    val ph = nt5Fract(t / 4f)
    if (ph < 0.3f) {
        val f = ph / 0.3f
        val cxm = x0 + span * f
        val cym = h * (0.2f + 0.55f * f)
        for (k in 0 until 4) {
            val back = k * h * 0.09f
            drawCircle(
                color = Color(0xFFBFD8FF).copy(alpha = (1f - k * 0.22f) * (1f - f * 0.5f)),
                radius = h * (0.035f - 0.007f * k),
                center = Offset(cxm - back, cym - back * 0.6f)
            )
        }
    }
    nt5Edge(h * 0.03f, r, violet.copy(alpha = 0.6f + 0.35f * nt5Wave(t, 1.8f, 0f)), h * 0.055f)
    // Dua galaksi berputar berlawanan arah di kedua ujung.
    val ang = t * 1.1f
    nt5Galaxy(h * 0.78f, h / 2f, h * 0.3f, ang, 1f)
    nt5Galaxy(w - h * 0.78f, h / 2f, h * 0.3f, ang, -1f)
}

// ---------------------------------------------------------------- 25. Reikuro's Sovereign

private fun nt5Sovereign(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFE680),
        family = FontFamily.Default,
        weight = FontWeight.Black,
        letterSpacing = 0.8.sp,
        fontSize = 12.sp,
        padH = 40.dp,
        padV = 10.dp,
        draw = { t -> nt5DrawSovereign(t, p) }
    )
}

// Segi delapan bersudut potong.
private fun DrawScope.nt5CutPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, inset + c)
    p.lineTo(w - inset, h - inset - c)
    p.lineTo(w - inset - c, h - inset)
    p.lineTo(inset + c, h - inset)
    p.lineTo(inset, h - inset - c)
    p.lineTo(inset, inset + c)
    p.close()
}

// Portal dimensi: tiga cincin busur berputar bergantian arah, inti berdenyut.
private fun DrawScope.nt5Portal(cx: Float, cy: Float, r: Float, ang: Float, pulse: Float) {
    val gold = Color(0xFFFFC83D)
    val purple = Color(0xFFB57CFF)
    drawCircle(color = Color(0xFF1C0A38), radius = r, center = Offset(cx, cy))
    drawCircle(color = purple.copy(alpha = 0.3f + 0.4f * pulse), radius = r * 0.35f, center = Offset(cx, cy))
    for (k in 0 until 3) {
        val rr = r * (0.5f + 0.25f * k)
        val dir = if (k % 2 == 0) 1f else -1f
        val col = if (k % 2 == 0) gold else purple
        val start = ang * dir * (1f + 0.3f * k)
        drawArc(color = col, startAngle = start, sweepAngle = 110f, useCenter = false, topLeft = Offset(cx - rr, cy - rr), size = Size(rr * 2f, rr * 2f), style = Stroke(width = r * 0.1f, cap = StrokeCap.Round))
        drawArc(color = col.copy(alpha = 0.6f), startAngle = start + 180f, sweepAngle = 70f, useCenter = false, topLeft = Offset(cx - rr, cy - rr), size = Size(rr * 2f, rr * 2f), style = Stroke(width = r * 0.08f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.nt5DrawSovereign(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFC83D)
    val purple = Color(0xFF9D5CFF)
    val c = h * 0.3f
    val pulse = nt5Wave(t, 2.2f, 0f)
    nt5CutPath(p, 0f, c)
    drawPath(p, Color(0xFF120820))
    // Aura emas-ungu berdenyut berlapis di dalam tepi.
    nt5CutPath(p, h * 0.1f, c * 0.85f)
    drawPath(p, purple.copy(alpha = 0.08f + 0.14f * pulse), style = Stroke(width = h * 0.18f))
    nt5CutPath(p, h * 0.17f, c * 0.7f)
    drawPath(p, gold.copy(alpha = 0.05f + 0.1f * (1f - pulse)), style = Stroke(width = h * 0.1f))
    val x0 = h * 1.45f
    val span = (w - h * 2.9f).coerceAtLeast(0f)
    // Retakan dimensi di pita atas dan bawah, menyala bergantian.
    for (i in 0 until 4) {
        val a = nt5Wave(t, 2.6f, i * 1.6f)
        val col = (if (i % 2 == 0) gold else Color(0xFFD9B8FF)).copy(alpha = 0.1f + 0.85f * a * a)
        val x = x0 + span * (i / 3f)
        val top = i % 2 == 0
        val y1 = if (top) h * 0.03f else h * 0.97f
        val y2 = if (top) h * 0.12f else h * 0.88f
        val y3 = if (top) h * 0.2f else h * 0.8f
        drawLine(color = col, start = Offset(x, y1), end = Offset(x + h * 0.06f, y2), strokeWidth = h * 0.03f, cap = StrokeCap.Round)
        drawLine(color = col, start = Offset(x + h * 0.06f, y2), end = Offset(x - h * 0.03f, y3), strokeWidth = h * 0.03f, cap = StrokeCap.Round)
    }
    // Bintang berkedip dan partikel emas naik.
    for (i in 0 until 3) {
        val tw = nt5Wave(t, 3f + i, i * 2.3f)
        val x = x0 + span * nt5Hash(i + 70f)
        val y = if (i % 2 == 0) h * 0.15f else h * 0.85f
        nt5Star(p, x, y, h * (0.03f + 0.08f * tw * tw), Color(0xFFFFF1B8).copy(alpha = 0.4f + 0.6f * tw))
    }
    for (i in 0 until 4) {
        val f = nt5Fract(t * (0.13f + 0.03f * i) + i * 0.25f)
        val x = x0 + span * nt5Hash(i + 90f)
        val y = h * (0.95f - 0.85f * f)
        drawCircle(color = gold.copy(alpha = sin(f * NT5_PI) * 0.85f), radius = h * 0.022f, center = Offset(x, y))
    }
    // Bingkai ganda: emas di luar, ungu di dalam.
    nt5CutPath(p, h * 0.03f, c)
    drawPath(p, gold.copy(alpha = 0.95f), style = Stroke(width = h * 0.055f))
    nt5CutPath(p, h * 0.1f, c * 0.85f)
    drawPath(p, purple.copy(alpha = 0.55f + 0.3f * pulse), style = Stroke(width = h * 0.03f))
    // Dua portal dimensi di kedua ujung.
    val ang = (t * 90f) % 360f
    nt5Portal(h * 0.78f, h / 2f, h * 0.26f, ang, pulse)
    nt5Portal(w - h * 0.78f, h / 2f, h * 0.26f, -ang, 1f - pulse)
}
