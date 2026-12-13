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
import kotlin.math.floor
import kotlin.math.sin

// Nametag Gelar 11 sampai 15. Canvas saja, tanpa blur atau shader.
// t = waktu dalam detik. Path dibuat sekali per nametag lalu dipakai ulang.

private const val NT3_PI = 3.14159265f

private fun nt3Fract(x: Float): Float = x - floor(x)

private fun nt3Wave(t: Float, speed: Float, phase: Float): Float =
    0.5f + 0.5f * sin(t * speed + phase)

private fun nt3Hash(n: Float): Float = nt3Fract(sin(n * 12.9898f) * 43758.5453f)

internal fun nametagStyleSet3(id: Int): NametagStyle = when (id) {
    11 -> nt3Grand()
    12 -> nt3Phantom()
    13 -> nt3Overlord()
    14 -> nt3Heroic()
    else -> nt3Mythic()
}

private fun DrawScope.nt3Edge(inset: Float, radius: Float, color: Color, width: Float) {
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
private fun DrawScope.nt3Star(p: Path, cx: Float, cy: Float, r: Float, color: Color) {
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

// ---------------------------------------------------------------- 11. Grandmaster

private fun nt3Grand(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFE0E0),
        family = FontFamily.Serif,
        weight = FontWeight.Black,
        letterSpacing = 1.2.sp,
        fontSize = 14.sp,
        padH = 42.dp,
        padV = 6.dp,
        draw = { t -> nt3DrawGrand(t, p) }
    )
}

// Heksagon memanjang (runcing di kiri dan kanan).
private fun DrawScope.nt3HexPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, h / 2f)
    p.lineTo(w - inset - c, h - inset)
    p.lineTo(inset + c, h - inset)
    p.lineTo(inset, h / 2f)
    p.close()
}

// Kilat zig-zag dengan satu cabang.
private fun DrawScope.nt3Bolt(x0: Float, dir: Float, color: Color) {
    val h = size.height
    var px = x0
    var py = h * 0.06f
    val step = h * 0.22f
    for (s in 0 until 4) {
        val nx = x0 + (if (s % 2 == 0) h * 0.13f else -h * 0.13f)
        val ny = py + step
        drawLine(color = color, start = Offset(px, py), end = Offset(nx, ny), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
        if (s == 1) {
            drawLine(
                color = color.copy(alpha = color.alpha * 0.7f),
                start = Offset(nx, ny),
                end = Offset(nx + dir * h * 0.2f, ny + h * 0.15f),
                strokeWidth = h * 0.035f,
                cap = StrokeCap.Round
            )
        }
        px = nx
        py = ny
    }
}

private fun DrawScope.nt3DrawGrand(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val c = h * 0.5f
    val red = Color(0xFFE02030)
    nt3HexPath(p, 0f, c)
    drawPath(p, Color(0xFF1C0508))
    clipPath(p) {
        val x = -h + nt3Fract(t * 0.25f) * (w + h * 2f)
        drawLine(color = red.copy(alpha = 0.16f), start = Offset(x, h), end = Offset(x + h * 0.5f, 0f), strokeWidth = h * 0.3f)
    }
    // Cincin energi berdenyut keluar di kedua sisi.
    for (side in 0 until 2) {
        val cx = if (side == 0) h * 0.62f else w - h * 0.62f
        for (k in 0 until 2) {
            val f = nt3Fract(t * 0.7f + k * 0.5f + side * 0.25f)
            drawCircle(
                color = red.copy(alpha = (1f - f) * 0.8f),
                radius = h * (0.12f + 0.3f * f),
                center = Offset(cx, h / 2f),
                style = Stroke(width = h * 0.04f)
            )
        }
        drawCircle(color = Color(0xFFFF6070), radius = h * 0.07f, center = Offset(cx, h / 2f))
    }
    // Kilat merah bercabang, pindah posisi tiap putaran.
    val period = 1.1f
    val k = floor(t / period)
    val ph = nt3Fract(t / period)
    if (ph < 0.3f) {
        val flick = if (((ph * 30f).toInt() % 2) == 0) 1f else 0.55f
        val col = Color(0xFFFF8A94).copy(alpha = flick * (1f - ph / 0.3f))
        val off = nt3Hash(k) * h * 0.2f
        nt3Bolt(h * 1.05f + off, 1f, col)
        nt3Bolt(w - h * 1.05f - off, -1f, col)
    }
    nt3HexPath(p, h * 0.03f, c)
    drawPath(p, red.copy(alpha = 0.85f + 0.15f * nt3Wave(t, 2.4f, 0f)), style = Stroke(width = h * 0.06f))
}

// ---------------------------------------------------------------- 12. Phantom

private fun nt3Phantom(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE4EEF8),
        family = FontFamily.Default,
        weight = FontWeight.Light,
        letterSpacing = 2.sp,
        fontSize = 14.sp,
        padH = 24.dp,
        padV = 6.dp,
        draw = { t -> nt3DrawPhantom(t, p) }
    )
}

private fun DrawScope.nt3DrawPhantom(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val silver = Color(0xFFC4D0DC)
    val r = h * 0.35f
    drawRoundRect(color = Color(0xFF0E1218), cornerRadius = CornerRadius(r, r))
    // Kabut tipis bergeser pelan.
    clipRect(0f, 0f, w, h) {
        for (i in 0 until 4) {
            val x = w * nt3Fract(t * (0.05f + 0.02f * i) + i * 0.27f)
            val y = h * (0.3f + 0.4f * nt3Wave(t, 0.5f + 0.2f * i, i * 1.4f))
            drawCircle(color = Color(0xFFB8C8D8).copy(alpha = 0.10f), radius = h * (0.5f + 0.06f * i), center = Offset(x, y))
        }
    }
    // Jejak hantu: bingkai menyusut ke dalam lalu memudar.
    for (k in 0 until 3) {
        val f = nt3Fract(t * 0.4f + k / 3f)
        nt3Edge(h * 0.03f + f * h * 0.24f, r * (1f - f * 0.5f), silver.copy(alpha = (1f - f) * 0.4f), h * 0.04f)
    }
    // Dua garis bergelombang di dekat tepi atas dan bawah.
    for (side in 0 until 2) {
        val y0 = if (side == 0) h * 0.14f else h * 0.86f
        p.reset()
        val n = 24
        for (i in 0..n) {
            val x = r + (w - 2f * r) * i / n
            val y = y0 + sin(t * 2.2f + i * 0.7f + side * 2f) * h * 0.04f
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, silver.copy(alpha = 0.55f), style = Stroke(width = h * 0.03f))
    }
    nt3Edge(h * 0.03f, r, silver.copy(alpha = 0.45f + 0.35f * nt3Wave(t, 1.6f, 0f)), h * 0.05f)
}

// ---------------------------------------------------------------- 13. Overlord

private fun nt3Overlord(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFD0D8),
        family = FontFamily.Default,
        weight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        fontSize = 14.sp,
        padH = 36.dp,
        padV = 11.dp,
        draw = { t -> nt3DrawOverlord(t, p) }
    )
}

private fun DrawScope.nt3DrawOverlord(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val red = Color(0xFFB01830)
    val r = h * 0.16f
    val pulse = nt3Wave(t, 2f, 0f)
    drawRoundRect(color = Color(0xFF0A0506), cornerRadius = CornerRadius(r, r))
    // Aura merah gelap berdenyut di tepi.
    nt3Edge(h * 0.12f, r, red.copy(alpha = 0.08f + 0.14f * pulse), h * 0.2f)
    val x0 = h * 1.0f
    val span = (w - h * 2f).coerceAtLeast(0f)
    // Bara melayang naik.
    for (i in 0 until 7) {
        val f = nt3Fract(t * (0.15f + 0.04f * (i % 3)) + i * 0.14f)
        val x = x0 + span * nt3Hash(i + 30f)
        val y = h * (1f - 0.95f * f)
        drawCircle(
            color = Color(0xFFFF5A3C).copy(alpha = sin(f * NT3_PI) * 0.85f),
            radius = h * (0.02f + 0.012f * (i % 3)),
            center = Offset(x, y)
        )
    }
    // Retakan cahaya merah di pita bawah, menyala bergantian.
    for (i in 0 until 5) {
        val a = nt3Wave(t, 2.4f, i * 1.9f)
        val x = x0 + span * (i / 4f)
        val col = Color(0xFFFF3A4A).copy(alpha = 0.1f + 0.8f * a * a)
        drawLine(color = col, start = Offset(x, h * 0.97f), end = Offset(x + h * 0.06f, h * 0.88f), strokeWidth = h * 0.03f)
        drawLine(color = col, start = Offset(x + h * 0.06f, h * 0.88f), end = Offset(x - h * 0.02f, h * 0.8f), strokeWidth = h * 0.03f)
    }
    nt3Edge(h * 0.03f, r, red.copy(alpha = 0.9f), h * 0.05f)
    // Mahkota bergerigi kecil di tengah atas.
    val cx = w / 2f
    val a = h * 0.26f
    p.reset()
    p.moveTo(cx - a, h * 0.2f)
    p.lineTo(cx - a, h * 0.08f)
    p.lineTo(cx - a * 0.5f, h * 0.14f)
    p.lineTo(cx, h * 0.03f)
    p.lineTo(cx + a * 0.5f, h * 0.14f)
    p.lineTo(cx + a, h * 0.08f)
    p.lineTo(cx + a, h * 0.2f)
    p.close()
    drawPath(p, Color(0xFFD42A40))
    drawPath(p, Color(0xFFFF8A94).copy(alpha = 0.5f + 0.4f * pulse), style = Stroke(width = h * 0.02f))
    drawCircle(color = Color(0xFFFFE0E0).copy(alpha = 0.4f + 0.6f * pulse), radius = h * 0.025f, center = Offset(cx, h * 0.03f))
}

// ---------------------------------------------------------------- 14. Heroic Legend

private fun nt3Heroic(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFF6D8),
        family = FontFamily.Default,
        weight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        fontSize = 14.sp,
        padH = 42.dp,
        padV = 6.dp,
        draw = { t -> nt3DrawHeroic(t, p) }
    )
}

private fun DrawScope.nt3DrawHeroic(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val blue = Color(0xFF4DA3FF)
    val gold = Color(0xFFFFC83D)
    val r = h * 0.2f
    drawRoundRect(color = Color(0xFF0A1430), cornerRadius = CornerRadius(r, r))
    // Dua berkas cahaya (biru ke kanan, emas ke kiri) saling berpapasan.
    clipRect(0f, 0f, w, h) {
        val x1 = -h + nt3Fract(t * 0.4f) * (w + h * 2f)
        drawLine(color = blue.copy(alpha = 0.22f), start = Offset(x1, h), end = Offset(x1 + h * 0.6f, 0f), strokeWidth = h * 0.22f)
        val x2 = w + h - nt3Fract(t * 0.4f + 0.5f) * (w + h * 2f)
        drawLine(color = gold.copy(alpha = 0.22f), start = Offset(x2, h), end = Offset(x2 + h * 0.6f, 0f), strokeWidth = h * 0.22f)
    }
    // Sayap tiga bulu di kedua ujung, mengepak pelan.
    for (side in 0 until 2) {
        val dir = if (side == 0) 1f else -1f
        val bx = if (side == 0) h * 0.95f else w - h * 0.95f
        for (i in 0 until 3) {
            val flap = sin(t * 2.6f + i * 0.8f) * h * 0.04f
            val off = if (i == 1) 0.76f else 0.6f
            val col = if (i % 2 == 0) gold else blue
            drawLine(
                color = col.copy(alpha = 0.9f),
                start = Offset(bx, h * 0.5f),
                end = Offset(bx - dir * h * off, h * (0.2f + 0.3f * i) + flap),
                strokeWidth = h * 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
    // Kilau bintang di pita atas dan bawah.
    val span = (w - h * 3f).coerceAtLeast(0f)
    for (i in 0 until 5) {
        val tw = nt3Wave(t, 2.6f + 0.3f * i, i * 1.7f)
        val x = h * 1.5f + span * nt3Hash(i + 50f)
        val y = if (i % 2 == 0) h * 0.13f else h * 0.87f
        nt3Star(p, x, y, h * (0.03f + 0.08f * tw * tw), Color(0xFFFFF1B8).copy(alpha = 0.4f + 0.6f * tw))
    }
    nt3Edge(h * 0.03f, r, blue.copy(alpha = 0.95f), h * 0.06f)
    nt3Edge(h * 0.12f, r * 0.7f, gold.copy(alpha = 0.35f + 0.3f * nt3Wave(t, 2f, 0f)), h * 0.03f)
}

// ---------------------------------------------------------------- 15. Mythic Warrior

private fun nt3Mythic(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFFFD6F4),
        family = FontFamily.Default,
        weight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        fontSize = 14.sp,
        padH = 30.dp,
        padV = 8.dp,
        draw = { t -> nt3DrawMythic(t, p) }
    )
}

// Bentuk bersudut tajam di keempat sudut.
private fun DrawScope.nt3KitePath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset, h * 0.3f)
    p.lineTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, h * 0.3f)
    p.lineTo(w - inset, h * 0.7f)
    p.lineTo(w - inset - c, h - inset)
    p.lineTo(inset + c, h - inset)
    p.lineTo(inset, h * 0.7f)
    p.close()
}

// Titik di sepanjang keliling persegi panjang (s = 0 sampai 1).
private fun nt3Perim(w: Float, h: Float, s: Float, m: Float): Offset {
    val ww = w - 2f * m
    val hh = h - 2f * m
    var d = nt3Fract(s) * 2f * (ww + hh)
    if (d < ww) return Offset(m + d, m)
    d -= ww
    if (d < hh) return Offset(m + ww, m + d)
    d -= hh
    if (d < ww) return Offset(m + ww - d, m + hh)
    d -= ww
    return Offset(m, m + hh - d)
}

private fun DrawScope.nt3DrawMythic(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val c = h * 0.35f
    val mag = Color(0xFFFF4FD8)
    val pulse = nt3Wave(t, 2.2f, 0f)
    nt3KitePath(p, 0f, c)
    drawPath(p, Color(0xFF1E0620))
    // Pola sisik di pita atas dan bawah, menyala bergantian.
    clipPath(p) {
        val cols = (w / (h * 0.4f)).toInt().coerceAtLeast(3)
        val sx = w / cols
        for (row in 0 until 2) {
            val y = if (row == 0) h * 0.1f else h * 0.9f
            val dy = if (row == 0) h * 0.1f else -h * 0.1f
            for (i in 0 until cols) {
                val a = 0.12f + 0.5f * nt3Wave(t, 3f, i * 0.9f + row * 1.7f)
                val cx = sx * (i + 0.5f)
                val col = mag.copy(alpha = a)
                drawLine(color = col, start = Offset(cx - sx * 0.4f, y), end = Offset(cx, y + dy), strokeWidth = h * 0.03f)
                drawLine(color = col, start = Offset(cx, y + dy), end = Offset(cx + sx * 0.4f, y), strokeWidth = h * 0.03f)
            }
        }
    }
    nt3KitePath(p, h * 0.09f, c * 0.85f)
    drawPath(p, mag.copy(alpha = 0.08f + 0.12f * pulse), style = Stroke(width = h * 0.16f))
    nt3KitePath(p, h * 0.03f, c)
    drawPath(p, mag.copy(alpha = 0.85f + 0.15f * pulse), style = Stroke(width = h * 0.06f))
    // Dua titik aura mengelilingi tepi, masing-masing dengan ekor.
    for (o in 0 until 2) {
        for (k in 0 until 6) {
            val q = nt3Perim(w, h, t * 0.3f + o * 0.5f - k * 0.012f, h * 0.05f)
            drawCircle(
                color = Color(0xFFFFB8F0).copy(alpha = 1f - k / 6f),
                radius = h * (0.06f - 0.006f * k),
                center = q
            )
        }
    }
    // Percikan energi berkedip di pita atas dan bawah.
    val span = (w - h * 2f).coerceAtLeast(0f)
    for (i in 0 until 3) {
        val tw = nt3Wave(t, 4f + i, i * 2.1f)
        val x = h + span * nt3Hash(i + 20f)
        val y = if (i % 2 == 0) h * 0.2f else h * 0.8f
        nt3Star(p, x, y, h * (0.03f + 0.07f * tw * tw), Color.White.copy(alpha = 0.3f + 0.7f * tw))
    }
}
