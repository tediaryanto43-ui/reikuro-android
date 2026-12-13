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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Nametag Gelar 1 sampai 5. Semua digambar dengan Canvas, tanpa blur atau shader.
// t = waktu dalam detik. Cahaya dibuat dari garis berlapis dengan alpha berbeda.

private const val NT1_PI = 3.14159265f

private fun nt1Fract(x: Float): Float = x - floor(x)

private fun nt1Wave(t: Float, speed: Float, phase: Float): Float =
    0.5f + 0.5f * sin(t * speed + phase)

private fun nt1Hash(n: Float): Float = nt1Fract(sin(n * 12.9898f) * 43758.5453f)

internal fun nametagStyleSet1(id: Int): NametagStyle = when (id) {
    1 -> nt1NewViewer()
    2 -> nt1Rookie()
    3 -> nt1Initiate()
    4 -> nt1Seeker()
    else -> nt1Rising()
}

// Garis bingkai persegi panjang membulat, digambar ke dalam (inset) supaya tidak keluar batas.
private fun DrawScope.nt1Edge(inset: Float, radius: Float, color: Color, width: Float) {
    val r = radius.coerceAtMost(minOf(size.width, size.height) / 2f - inset).coerceAtLeast(0f)
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = width)
    )
}

// ---------------------------------------------------------------- 1. New Viewer

private fun nt1NewViewer(): NametagStyle = NametagStyle(
    textColor = Color(0xFFE8F0FF),
    family = FontFamily.Default,
    weight = FontWeight.Light,
    letterSpacing = 1.sp,
    fontSize = 14.sp,
    padH = 16.dp,
    padV = 6.dp,
    draw = { t -> nt1DrawNewViewer(t) }
)

private fun DrawScope.nt1DrawNewViewer(t: Float) {
    val w = size.width
    val h = size.height
    val inner = nt1Wave(t, 1.7f, 0f)
    val outer = nt1Wave(t, 0.8f, 1.8f)
    drawRoundRect(color = Color(0xFF0F131A), cornerRadius = CornerRadius(h / 2f, h / 2f))
    // Dua lapis napas cahaya dengan kecepatan berbeda.
    nt1Edge(h * 0.20f, 999f, Color(0xFFBFD8FF).copy(alpha = 0.05f + 0.09f * outer), h * 0.22f)
    nt1Edge(h * 0.10f, 999f, Color(0xFFBFD8FF).copy(alpha = 0.08f + 0.16f * inner), h * 0.16f)
    nt1Edge(h * 0.03f, 999f, Color(0xFFDCE8FF).copy(alpha = 0.55f + 0.35f * outer), h * 0.05f)
    // Tiga titik cahaya melayang pelan.
    for (i in 0 until 3) {
        val f = nt1Fract(t * 0.10f + i * 0.33f)
        val x = w * (0.22f + 0.28f * i) + sin(t * 0.6f + i * 2f) * h * 0.15f
        val y = h * (0.85f - 0.7f * f)
        drawCircle(
            color = Color.White.copy(alpha = sin(f * NT1_PI) * 0.7f),
            radius = h * 0.04f,
            center = Offset(x, y)
        )
    }
}

// ---------------------------------------------------------------- 2. Anime Rookie

private fun nt1Rookie(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFB6F5D0),
        family = FontFamily.Default,
        weight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        fontSize = 14.sp,
        padH = 16.dp,
        padV = 6.dp,
        draw = { t -> nt1DrawRookie(t, p) }
    )
}

// Segi delapan dengan sudut terpotong (bentuk tag). Path dipakai ulang tiap frame.
private fun DrawScope.nt1CutPath(p: Path, inset: Float, cut: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset + cut, inset)
    p.lineTo(w - inset - cut, inset)
    p.lineTo(w - inset, inset + cut)
    p.lineTo(w - inset, h - inset - cut)
    p.lineTo(w - inset - cut, h - inset)
    p.lineTo(inset + cut, h - inset)
    p.lineTo(inset, h - inset - cut)
    p.lineTo(inset, inset + cut)
    p.close()
}

private fun DrawScope.nt1DrawRookie(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val cut = h * 0.28f
    val green = Color(0xFF2EE58A)
    val pulse = nt1Wave(t, 2.4f, 0f)
    nt1CutPath(p, 0f, cut)
    drawPath(p, Color(0xFF0B1A12))
    // Glow hijau berdenyut (dua lapis).
    nt1CutPath(p, h * 0.10f, cut * 0.9f)
    drawPath(p, green.copy(alpha = 0.08f + 0.14f * pulse), style = Stroke(width = h * 0.20f))
    nt1CutPath(p, h * 0.17f, cut * 0.8f)
    drawPath(p, green.copy(alpha = 0.05f + 0.10f * (1f - pulse)), style = Stroke(width = h * 0.12f))
    // Percikan kecil naik dari tepi bawah.
    for (i in 0 until 4) {
        val f = nt1Fract(t * 0.45f + i * 0.25f)
        val x = w * (0.15f + 0.22f * i)
        val y = h * (0.95f - 0.8f * f)
        drawCircle(
            color = Color(0xFFB6F5D0).copy(alpha = (1f - f) * 0.8f),
            radius = h * 0.035f,
            center = Offset(x, y)
        )
    }
    // Kilau menyapu bergantian dua arah.
    val ph = nt1Fract(t / 2.4f)
    val gx = if (ph < 0.5f) -h + (ph / 0.5f) * (w + h) else w - ((ph - 0.5f) / 0.5f) * (w + h)
    nt1CutPath(p, 0f, cut)
    clipPath(p) {
        drawLine(
            color = Color.White.copy(alpha = 0.30f),
            start = Offset(gx, h),
            end = Offset(gx + h * 0.5f, 0f),
            strokeWidth = h * 0.16f
        )
    }
    nt1CutPath(p, h * 0.03f, cut)
    drawPath(p, green.copy(alpha = 0.7f + 0.3f * pulse), style = Stroke(width = h * 0.06f))
}

// ---------------------------------------------------------------- 3. Otaku Initiate

private fun nt1Initiate(): NametagStyle = NametagStyle(
    textColor = Color(0xFFCFF1FF),
    family = FontFamily.Monospace,
    weight = FontWeight.Bold,
    letterSpacing = 0.6.sp,
    fontSize = 13.sp,
    padH = 16.dp,
    padV = 6.dp,
    draw = { t -> nt1DrawInitiate(t) }
)

private fun DrawScope.nt1Corner(x: Float, y: Float, dx: Float, dy: Float, len: Float, color: Color, width: Float) {
    drawLine(color = color, start = Offset(x, y), end = Offset(x + dx * len, y), strokeWidth = width, cap = StrokeCap.Square)
    drawLine(color = color, start = Offset(x, y), end = Offset(x, y + dy * len), strokeWidth = width, cap = StrokeCap.Square)
}

private fun DrawScope.nt1DrawInitiate(t: Float) {
    val w = size.width
    val h = size.height
    val blue = Color(0xFF3FA2FF)
    val ice = Color(0xFFBDEBFF)
    val r = h * 0.20f
    drawRoundRect(color = Color(0xFF08142A), cornerRadius = CornerRadius(r, r))
    // Bingkai ganda.
    nt1Edge(h * 0.03f, r, blue.copy(alpha = 0.9f), h * 0.06f)
    nt1Edge(h * 0.15f, r * 0.7f, blue.copy(alpha = 0.40f + 0.25f * nt1Wave(t, 3f, 0f)), h * 0.035f)
    // Siku sudut berkedip bergantian.
    val a1 = 0.35f + 0.65f * nt1Wave(t, 4f, 0f)
    val a2 = 0.35f + 0.65f * nt1Wave(t, 4f, NT1_PI)
    val len = h * 0.32f
    val m = h * 0.03f
    val sw = h * 0.09f
    nt1Corner(m, m, 1f, 1f, len, ice.copy(alpha = a1), sw)
    nt1Corner(w - m, h - m, -1f, -1f, len, ice.copy(alpha = a1), sw)
    nt1Corner(w - m, m, -1f, 1f, len, ice.copy(alpha = a2), sw)
    nt1Corner(m, h - m, 1f, -1f, len, ice.copy(alpha = a2), sw)
    // Arus mengalir di tepi atas (ke kanan) dan bawah (ke kiri), dengan ekor.
    val seg = w * 0.04f
    val posTop = nt1Fract(t * 0.5f) * w
    val posBot = w - nt1Fract(t * 0.4f + 0.3f) * w
    for (k in 0 until 4) {
        val a = 0.9f - 0.2f * k
        val x1 = (posTop - (k + 1) * seg).coerceAtLeast(0f)
        val x2 = (posTop - k * seg).coerceAtLeast(0f)
        drawLine(color = ice.copy(alpha = a), start = Offset(x1, h * 0.15f), end = Offset(x2, h * 0.15f), strokeWidth = h * 0.05f)
        val y1 = (posBot + k * seg).coerceAtMost(w)
        val y2 = (posBot + (k + 1) * seg).coerceAtMost(w)
        drawLine(color = ice.copy(alpha = a), start = Offset(y1, h * 0.85f), end = Offset(y2, h * 0.85f), strokeWidth = h * 0.05f)
    }
    // Petir mini zig-zag, pindah posisi tiap putaran, hanya di sisi kiri atau kanan teks.
    val period = 1.5f
    val k = floor(t / period)
    val ph = nt1Fract(t / period)
    if (ph < 0.3f) {
        val left = (k.toInt() % 2 == 0)
        val x0 = if (left) h * 0.35f + nt1Hash(k) * h * 0.25f else w - h * 0.35f - nt1Hash(k) * h * 0.25f
        val flick = if (((ph * 30f).toInt() % 2) == 0) 1f else 0.5f
        val col = ice.copy(alpha = flick * (1f - ph / 0.3f))
        var px = x0
        var py = h * 0.08f
        val step = h * 0.21f
        for (s in 0 until 4) {
            val nx = x0 + (if (s % 2 == 0) h * 0.14f else -h * 0.14f)
            val ny = py + step
            drawLine(color = col, start = Offset(px, py), end = Offset(nx, ny), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
            px = nx
            py = ny
        }
    }
}

// ---------------------------------------------------------------- 4. Anime Seeker

private fun nt1Seeker(): NametagStyle = NametagStyle(
    textColor = Color(0xFFDDFFF8),
    family = FontFamily.Serif,
    weight = FontWeight.Medium,
    letterSpacing = 1.5.sp,
    fontSize = 13.sp,
    padH = 30.dp,
    padV = 6.dp,
    draw = { t -> nt1DrawSeeker(t) }
)

private fun DrawScope.nt1DrawSeeker(t: Float) {
    val w = size.width
    val h = size.height
    val teal = Color(0xFF28D6C0)
    drawRoundRect(color = Color(0xFF071A1C), cornerRadius = CornerRadius(h / 2f, h / 2f))
    nt1Edge(h * 0.03f, 999f, teal.copy(alpha = 0.85f), h * 0.06f)
    // 12 partikel naik dengan ukuran dan kecepatan berbeda.
    val span = (w - h * 1.3f).coerceAtLeast(0f)
    for (i in 0 until 12) {
        val speed = 0.10f + 0.05f * (i % 4)
        val f = nt1Fract(t * speed + i * 0.083f)
        val x = h * 1.05f + span * nt1Hash(i + 1f)
        val y = h * (1.05f - 1.1f * f)
        val rad = h * (0.025f + 0.015f * (i % 3))
        drawCircle(
            color = Color(0xFFBFFFF2).copy(alpha = sin(f * NT1_PI) * 0.75f),
            radius = rad,
            center = Offset(x, y)
        )
    }
    // Lensa pencari di ujung kiri dengan sinar pindai berputar.
    val cx = h * 0.52f
    val cy = h * 0.5f
    val lr = h * 0.26f
    drawCircle(color = Color(0xFF0B2A2C), radius = lr, center = Offset(cx, cy))
    val ang = (t * 140f) % 360f
    drawArc(
        color = teal.copy(alpha = 0.40f),
        startAngle = ang,
        sweepAngle = 70f,
        useCenter = true,
        topLeft = Offset(cx - lr, cy - lr),
        size = Size(lr * 2f, lr * 2f)
    )
    val lead = (ang + 70f) * NT1_PI / 180f
    drawLine(
        color = teal.copy(alpha = 0.95f),
        start = Offset(cx, cy),
        end = Offset(cx + lr * cos(lead), cy + lr * sin(lead)),
        strokeWidth = h * 0.035f,
        cap = StrokeCap.Round
    )
    drawCircle(color = teal, radius = lr, center = Offset(cx, cy), style = Stroke(width = h * 0.05f))
    drawLine(
        color = teal,
        start = Offset(cx + lr * 0.72f, cy + lr * 0.72f),
        end = Offset(cx + lr * 1.25f, cy + lr * 1.25f),
        strokeWidth = h * 0.07f,
        cap = StrokeCap.Round
    )
    // Titik terang berkedip di lensa.
    drawCircle(
        color = Color.White.copy(alpha = 0.3f + 0.7f * nt1Wave(t, 5f, 0f)),
        radius = h * 0.035f,
        center = Offset(cx - lr * 0.4f, cy - lr * 0.4f)
    )
}

// ---------------------------------------------------------------- 5. Rising Otaku

private fun nt1Rising(): NametagStyle {
    val p = Path()
    return NametagStyle(
        textColor = Color(0xFFE2F1FF),
        family = FontFamily.Default,
        weight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        fontSize = 14.sp,
        padH = 22.dp,
        padV = 6.dp,
        draw = { t -> nt1DrawRising(t, p) }
    )
}

// Bentuk panah menyamping (runcing di kedua ujung). Path dipakai ulang tiap frame.
private fun DrawScope.nt1ArrowPath(p: Path, inset: Float, c: Float) {
    val w = size.width
    val h = size.height
    p.reset()
    p.moveTo(inset, h / 2f)
    p.lineTo(inset + c, inset)
    p.lineTo(w - inset - c, inset)
    p.lineTo(w - inset, h / 2f)
    p.lineTo(w - inset - c, h - inset)
    p.lineTo(inset + c, h - inset)
    p.close()
}

private fun DrawScope.nt1DrawRising(t: Float, p: Path) {
    val w = size.width
    val h = size.height
    val c = h * 0.45f
    val blue = Color(0xFF3D9BFF)
    val pulse = nt1Wave(t, 2.2f, 0f)
    nt1ArrowPath(p, 0f, c)
    drawPath(p, Color(0xFF081A38))
    clipPath(p) {
        // Dua berkas cahaya miring dengan kecepatan dan lebar berbeda.
        for (b in 0 until 2) {
            val speed = if (b == 0) 0.55f else 0.33f
            val x = -h * 1.2f + nt1Fract(t * speed + b * 0.5f) * (w + h * 2.4f)
            drawLine(
                color = Color(0xFF7CC4FF).copy(alpha = 0.22f),
                start = Offset(x, h),
                end = Offset(x + h * 0.7f, 0f),
                strokeWidth = h * (0.25f - 0.08f * b)
            )
        }
        // Garis-garis tipis naik di dekat kedua ujung panah.
        for (i in 0 until 3) {
            val f = nt1Fract(t * 0.8f + i * 0.33f)
            val ys = h * (1.1f - 1.2f * f)
            val col = Color(0xFFBDE0FF).copy(alpha = sin(f * NT1_PI) * 0.7f)
            val xl = c * 0.7f + i * h * 0.12f
            drawLine(color = col, start = Offset(xl, ys), end = Offset(xl, ys + h * 0.22f), strokeWidth = h * 0.04f)
            val xr = w - xl
            drawLine(color = col, start = Offset(xr, ys), end = Offset(xr, ys + h * 0.22f), strokeWidth = h * 0.04f)
        }
    }
    // Glow tepi berdenyut, lalu garis bingkai.
    nt1ArrowPath(p, h * 0.08f, c)
    drawPath(p, blue.copy(alpha = 0.08f + 0.12f * pulse), style = Stroke(width = h * 0.14f))
    nt1ArrowPath(p, h * 0.03f, c)
    drawPath(p, blue.copy(alpha = 0.85f + 0.15f * pulse), style = Stroke(width = h * 0.06f))
    // Kilat tipis di ujung kanan panah.
    val ph = nt1Fract(t * 0.7f)
    if (ph < 0.18f) {
        val a = 1f - ph / 0.18f
        val fx = w - c * 0.55f
        val fy = h / 2f
        val col = Color.White.copy(alpha = a)
        drawLine(color = col, start = Offset(fx - h * 0.18f, fy), end = Offset(fx + h * 0.18f, fy), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
        drawLine(color = col, start = Offset(fx, fy - h * 0.18f), end = Offset(fx, fy + h * 0.18f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
    }
}
