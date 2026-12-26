package id.my.reikuroanime.app

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

private val LvRed = Color(0xFFFF1F3D)
private val LvNavy = Color(0xFF0B1E8C)
private val LvBlue = Color(0xFF2F55FF)
private val LvColors = listOf(LvRed, LvBlue, Color.White)
private const val LV_TAU = (2.0 * PI).toFloat()

// Huruf keriting meniru sketsa. Tinggi 100 satuan.
private const val GLYPH_L = "M12 8 C8 15 0 14 1 7 C2 1 10 -1 14 2 C20 6 24 12 30 11 C36 10 31 1 37 1 C43 1 41 9 32 11 C30 30 36 55 28 70 C24 80 8 81 6 74 C5 66 14 62 22 66 C34 71 44 92 62 98 C72 101 82 98 81 90 C80 84 72 84 73 89"
private const val GLYPH_V = "M10 24 C6 28 1 28 1 22 C2 14 13 15 15 22 C18 36 18 60 19 76 C24 56 26 36 30 26 C33 19 36 16 38 14"
private val GLYPH_NUM = listOf(
    "M17 14 C6 14 4 32 4 46 C4 66 8 78 17 78 C27 78 30 62 30 46 C30 28 27 14 17 14 C12 14 11 20 15 22",
    "M3 27 C10 27 18 22 21 15 C22 11 24 11 22 18 C19 35 22 60 21 77 M2 78 C10 74 16 79 26 78 C34 77 36 68 30 67 C26 66 24 72 28 73",
    "M6 26 C5 12 28 10 28 26 C28 42 12 58 5 78 C14 72 22 82 30 76 C34 72 31 68 28 70",
    "M6 20 C10 10 28 12 27 27 C26 38 18 43 12 44 C24 42 30 52 29 62 C28 78 10 82 5 72 C2 66 9 63 11 68",
    "M22 12 C18 28 10 44 4 56 C12 54 22 54 32 52 M23 32 C22 46 21 62 22 78",
    "M28 14 C22 17 14 13 9 15 C8 24 8 32 6 42 C14 36 30 38 29 56 C28 78 8 82 4 72 C2 66 9 64 11 68",
    "M26 16 C12 18 4 38 5 56 C5 72 10 78 17 78 C26 78 30 68 28 58 C26 46 10 46 6 60",
    "M5 22 C3 14 9 11 12 16 C18 19 24 14 30 15 C22 34 15 54 13 78",
    "M17 44 C6 40 5 14 17 14 C29 14 28 40 17 44 C4 48 2 78 17 78 C32 78 30 48 17 44",
    "M28 30 C26 46 8 46 6 32 C5 20 10 14 18 14 C26 14 29 22 28 30 C28 48 27 70 16 78 C10 81 6 77 9 74"
)

private fun lvFrac(x: Float): Float = ((x % 1f) + 1f) % 1f

private fun lvPath(d: String): Path = PathParser().parsePathString(d).toPath()

// Titik di tepi plat (t = 0..1) dan arah keluarnya.
private fun DrawScope.rim(t: Float): Pair<Offset, Offset> {
    val w = size.width
    val h = size.height
    val r = h * 0.35f
    val d = lvFrac(t) * 2f * (w + h)
    val o = when {
        d < w -> Offset(d, 0f)
        d < w + h -> Offset(w, d - w)
        d < 2 * w + h -> Offset(w - (d - w - h), h)
        else -> Offset(0f, h - (d - 2 * w - h))
    }
    val c = Offset(o.x.coerceIn(r, w - r), o.y.coerceIn(r, h - r))
    val dx = o.x - c.x
    val dy = o.y - c.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val n = Offset(dx / len, dy / len)
    return (c + n * r) to n
}

private fun DrawScope.flow(p: Float): Brush {
    val len = size.width * 1.2f
    val x = lvFrac(p * 6f) * len
    return Brush.linearGradient(
        listOf(LvRed, LvNavy, Color.White, LvRed),
        start = Offset(x, 0f),
        end = Offset(x + len, size.height * 0.6f),
        tileMode = TileMode.Repeated
    )
}

private fun DrawScope.bolt(k: Int, fade: Float, reach: Float) {
    val (from, n) = rim(k * 0.618f)
    val side = Offset(-n.y, n.x)
    val color = LvColors[k % 3]
    val step = reach / 3f
    val a = from + n * step + side * (step * 0.7f)
    val b = from + n * (step * 2f) - side * (step * 0.6f)
    val end = from + n * reach + side * (step * 0.4f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        lineTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(end.x, end.y)
        val c = a + n * step + side * step
        moveTo(a.x, a.y)
        lineTo(c.x, c.y)
    }
    drawPath(path, color.copy(alpha = 0.6f * fade), style = Stroke(width = 3.dp.toPx()))
    drawPath(path, Color.White.copy(alpha = fade), style = Stroke(width = 1.dp.toPx()))
}

// Semua efek di luar badan plat.
private fun DrawScope.levelAura(p: Float, small: Boolean) {
    val w = size.width
    val h = size.height
    val r = h * 0.35f
    val reach = if (small) 4.dp.toPx() else 9.dp.toPx()
    val pulse = 0.5f + 0.5f * sin(p * 12f * LV_TAU)
    val phase = (p * 6f).toInt()

    for (i in 1..3) {
        val g = reach * 0.18f * i * (0.8f + 0.4f * pulse)
        drawRoundRect(
            color = LvColors[(phase + i) % 3].copy(alpha = 0.34f / i),
            topLeft = Offset(-g, -g),
            size = Size(w + 2 * g, h + 2 * g),
            cornerRadius = CornerRadius(r + g)
        )
    }
    if (small) {
        for (i in 0 until 5) {
            val t = lvFrac(p * 6f + i * 0.2f)
            val (o, n) = rim(i * 0.618f)
            drawCircle(LvColors[i % 3].copy(alpha = 1f - t), radius = 1.dp.toPx(), center = o + n * (reach * t))
        }
        return
    }

    for (i in 0 until 2) {
        val t = lvFrac(p * 6f + i * 0.5f)
        val g = reach * t
        drawRoundRect(
            color = LvColors[(phase + i) % 3].copy(alpha = 0.7f * (1f - t)),
            topLeft = Offset(-g, -g),
            size = Size(w + 2 * g, h + 2 * g),
            cornerRadius = CornerRadius(r + g),
            style = Stroke(width = 1.dp.toPx())
        )
    }

    // Pancaran cahaya dari seluruh sisi.
    for (i in 0 until 26) {
        val (o, n) = rim(i / 26f)
        val len = reach * (0.35f + 0.65f * (0.5f + 0.5f * sin((p * 9f + i * 0.29f) * LV_TAU)))
        drawLine(LvColors[(i + phase) % 3].copy(alpha = 0.5f), o, o + n * len, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }

    // Percikan api dengan ekor.
    for (i in 0 until 16) {
        val t = lvFrac(p * 7f + i * 0.137f)
        val (o, n) = rim(i * 0.618f)
        val far = o + n * (reach * 1.3f * t)
        drawLine(LvColors[i % 3].copy(alpha = 1f - t), far - n * (reach * 0.25f * t), far, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }

    // Bintang berkedip.
    for (i in 0 until 8) {
        val a = 0.5f + 0.5f * sin((p * 12f + i * 0.37f) * LV_TAU)
        val (o, n) = rim(i / 8f + 0.04f)
        val c = o + n * (reach * (0.8f + 0.3f * a))
        val d = 3.dp.toPx() * a
        val color = LvColors[(i + 2) % 3].copy(alpha = a)
        drawLine(color, c - Offset(d, 0f), c + Offset(d, 0f), strokeWidth = 1.dp.toPx())
        drawLine(color, c - Offset(0f, d), c + Offset(0f, d), strokeWidth = 1.dp.toPx())
    }

    // Partikel energi mengelilingi plat.
    for (i in 0 until 6) {
        val (o, n) = rim(p * 3f + i / 6f)
        drawCircle(LvColors[i % 3], radius = 1.5.dp.toPx(), center = o + n * (reach * 0.45f))
    }

    // Petir: 2 kali per detik, bergantian sisi.
    val k = (p * 12f).toInt()
    val t = lvFrac(p * 12f)
    if (t < 0.35f) {
        val fade = 1f - t / 0.35f
        bolt(k, fade, reach * 1.3f)
        bolt(k + 5, fade * 0.7f, reach)
        if (k % 3 == 0) {
            val cx = if (k % 2 == 0) r * 0.3f else w - r * 0.3f
            val cy = if (k % 4 < 2) r * 0.3f else h - r * 0.3f
            val corner = Offset(cx, cy)
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f * fade), Color.Transparent), corner, reach),
                radius = reach,
                center = corner
            )
        }
    }
}

@Composable
fun LevelPlate(level: Any?, modifier: Modifier = Modifier, small: Boolean = false) {
    val digits = (level?.toString() ?: "1").filter { it.isDigit() }.ifEmpty { "1" }
    val letters = remember { lvPath(GLYPH_L) to lvPath(GLYPH_V) }
    val numbers = remember(digits) { digits.map { lvPath(GLYPH_NUM[it.digitToInt()]) } }

    val units = 102f + 36f * digits.length
    val high = if (small) 22f else 26f
    val textWide = units * high * 0.82f / 100f
    val wide = maxOf(if (small) 52f else 64f, textWide + high * 0.8f)

    val context = LocalContext.current
    val motion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f && !LiteMode.on
    }
    var visible by remember { mutableStateOf(false) }
    val time: State<Float> = if (visible && motion) {
        rememberInfiniteTransition(label = "level").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
            label = "faseLevel"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val room = if (small) 6.dp else 8.dp

    Box(
        modifier = modifier
            .padding(horizontal = room, vertical = if (small) 4.dp else 10.dp)
            .onGloballyPositioned { visible = it.boundsInWindow().height > 0f }
            .width(wide.dp)
            .height(high.dp)
            .semantics { contentDescription = "Lv " + digits }
            .drawBehind {
                val p = time.value
                val w = size.width
                val h = size.height
                val corner = CornerRadius(h * 0.35f)

                if (!LiteMode.on) levelAura(p, false)
                drawRoundRect(brush = flow(p), cornerRadius = corner)

                // Kilau melintas.
                val s = lvFrac(p * 5f)
                val x = h + (w - 2 * h) * s
                if (!LiteMode.on) drawLine(
                    Color.White.copy(alpha = 0.35f * sin(s * PI.toFloat())),
                    Offset(x - h * 0.25f, h), Offset(x + h * 0.25f, 0f),
                    strokeWidth = h * 0.22f
                )
                drawRoundRect(brush = flow(p + 0.08f), cornerRadius = corner, style = Stroke(width = 2.dp.toPx()))

                // Tulisan di tengah, dengan tepi gelap supaya terbaca.
                val k = h * 0.82f / 100f
                val halo = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val ink = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                translate((w - units * k) / 2f, h * 0.09f) {
                    scale(k, k, pivot = Offset.Zero) {
                        for (pass in listOf(halo to Color(0xB3000000), ink to Color.White)) {
                            drawPath(letters.first, pass.second, style = pass.first)
                            translate(44f, 0f) { drawPath(letters.second, pass.second, style = pass.first) }
                            numbers.forEachIndexed { i, path ->
                                translate(102f + 36f * i, 0f) { drawPath(path, pass.second, style = pass.first) }
                            }
                        }
                    }
                }
            }
    )
}
