package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

// Plus Jakarta Sans (satu file variabel di res/font).
val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

// Satu keluarga ikon profil: garis membulat dengan sedikit isian.
@Composable
fun RkIcon(kind: String, modifier: Modifier, color: Color = Color.White, accent: Color = BlueTheme.Cyan, glow: Boolean = false) {
    Canvas(modifier) {
        if (glow) rkDraw(kind, accent.copy(alpha = 0.25f), accent.copy(alpha = 0.25f), size.width * 0.2f)
        rkDraw(kind, color, accent, size.width * 0.085f)
    }
}

private fun DrawScope.rkDraw(kind: String, main: Color, accent: Color, t: Float) {
    val w = size.width
    val h = size.height
    val line = Stroke(width = t, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun at(x: Float, y: Float) = Offset(w * x, h * y)
    fun seg(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = main) = drawLine(c, at(x1, y1), at(x2, y2), t, StrokeCap.Round)
    fun ring(x: Float, y: Float, r: Float, c: Color = main) = drawCircle(c, w * r, at(x, y), style = line)
    fun dot(x: Float, y: Float, r: Float, c: Color = accent) = drawCircle(c, w * r, at(x, y))
    fun box(x: Float, y: Float, bw: Float, bh: Float, c: Color = main) =
        drawRoundRect(c, at(x, y), Size(w * bw, h * bh), CornerRadius(w * 0.1f), style = line)
    fun poly(c: Color, close: Boolean, fill: Boolean, vararg p: Float) {
        val path = Path()
        path.moveTo(w * p[0], h * p[1])
        for (i in 2 until p.size step 2) path.lineTo(w * p[i], h * p[i + 1])
        if (close) path.close()
        if (fill) drawPath(path, c) else drawPath(path, c, style = line)
    }
    fun arc(x: Float, y: Float, r: Float, start: Float, sweep: Float, c: Color = main) =
        drawArc(c, start, sweep, false, Offset(w * (x - r), h * (y - r)), Size(w * r * 2, h * r * 2), style = line)
    fun person(x: Float, c: Color = main) {
        ring(x, 0.3f, 0.16f, c)
        arc(x, 0.9f, 0.29f, 180f, 180f, c)
    }
    fun heart(fill: Boolean) {
        val path = Path()
        path.moveTo(w * 0.5f, h * 0.86f)
        path.cubicTo(w * 0.05f, h * 0.58f, w * 0.02f, h * 0.18f, w * 0.29f, h * 0.16f)
        path.cubicTo(w * 0.4f, h * 0.15f, w * 0.47f, h * 0.22f, w * 0.5f, h * 0.32f)
        path.cubicTo(w * 0.53f, h * 0.22f, w * 0.6f, h * 0.15f, w * 0.71f, h * 0.16f)
        path.cubicTo(w * 0.98f, h * 0.18f, w * 0.95f, h * 0.58f, w * 0.5f, h * 0.86f)
        path.close()
        if (fill) drawPath(path, main)
        drawPath(path, main, style = line)
        arc(0.31f, 0.38f, 0.12f, 180f, 80f, accent)
    }
    when (kind) {
        "back" -> {
            seg(0.16f, 0.5f, 0.86f, 0.5f)
            poly(main, false, false, 0.46f, 0.2f, 0.16f, 0.5f, 0.46f, 0.8f)
            seg(0.6f, 0.68f, 0.84f, 0.68f, accent)
        }
        "dots" -> for (x in floatArrayOf(0.14f, 0.5f, 0.86f)) {
            dot(x, 0.5f, 0.13f, accent.copy(alpha = 0.35f))
            dot(x, 0.5f, 0.075f, main)
        }
        "followers" -> {
            person(0.36f)
            arc(0.66f, 0.3f, 0.14f, -80f, 160f, accent)
            arc(0.68f, 0.9f, 0.27f, 270f, 90f, accent)
        }
        "following", "follow" -> {
            person(0.38f)
            seg(0.8f, 0.26f, 0.8f, 0.56f, accent)
            seg(0.65f, 0.41f, 0.95f, 0.41f, accent)
        }
        "followed" -> {
            person(0.38f)
            poly(accent, false, false, 0.64f, 0.42f, 0.75f, 0.53f, 0.95f, 0.31f)
        }
        "love" -> {
            heart(false)
            seg(0.88f, 0.04f, 0.88f, 0.18f, accent)
            seg(0.81f, 0.11f, 0.95f, 0.11f, accent)
        }
        "loveOn" -> heart(true)
        "episode" -> {
            box(0.08f, 0.24f, 0.84f, 0.62f)
            seg(0.34f, 0.08f, 0.5f, 0.24f, accent)
            seg(0.66f, 0.08f, 0.5f, 0.24f, accent)
            poly(accent, true, true, 0.42f, 0.4f, 0.66f, 0.55f, 0.42f, 0.7f)
        }
        "anime" -> {
            box(0.16f, 0.1f, 0.68f, 0.8f)
            seg(0.34f, 0.1f, 0.34f, 0.9f)
            poly(accent, true, true, 0.59f, 0.3f, 0.63f, 0.43f, 0.76f, 0.46f, 0.64f, 0.52f, 0.66f, 0.66f, 0.57f, 0.56f, 0.46f, 0.62f, 0.51f, 0.49f, 0.43f, 0.4f, 0.55f, 0.42f)
        }
        "clock" -> {
            ring(0.5f, 0.5f, 0.4f, main.copy(alpha = main.alpha * 0.35f))
            arc(0.5f, 0.5f, 0.4f, -90f, 270f, accent)
            poly(main, false, false, 0.5f, 0.28f, 0.5f, 0.52f, 0.66f, 0.62f)
        }
        "plane" -> {
            poly(main, true, false, 0.93f, 0.08f, 0.06f, 0.42f, 0.4f, 0.6f, 0.58f, 0.92f)
            seg(0.93f, 0.08f, 0.4f, 0.6f, accent)
            seg(0.08f, 0.74f, 0.2f, 0.68f, accent)
            seg(0.16f, 0.9f, 0.32f, 0.8f, accent)
        }
        "crown" -> {
            poly(main, true, false, 0.08f, 0.24f, 0.32f, 0.46f, 0.5f, 0.14f, 0.68f, 0.46f, 0.92f, 0.24f, 0.82f, 0.72f, 0.18f, 0.72f)
            seg(0.2f, 0.88f, 0.8f, 0.88f, accent)
            dot(0.5f, 0.54f, 0.07f)
        }
        "screen" -> {
            box(0.06f, 0.16f, 0.88f, 0.58f)
            poly(accent, true, true, 0.41f, 0.31f, 0.65f, 0.45f, 0.41f, 0.59f)
            seg(0.3f, 0.9f, 0.7f, 0.9f)
        }
        "afinitas" -> {
            seg(0.5f, 0.5f, 0.5f, 0.16f, accent)
            seg(0.5f, 0.5f, 0.84f, 0.5f, accent)
            seg(0.5f, 0.5f, 0.5f, 0.84f, accent)
            seg(0.5f, 0.5f, 0.16f, 0.5f, accent)
            dot(0.5f, 0.5f, 0.15f, main)
            dot(0.5f, 0.14f, 0.1f, main)
            dot(0.86f, 0.5f, 0.1f, main)
            dot(0.5f, 0.86f, 0.1f, main)
            dot(0.14f, 0.5f, 0.1f, main)
        }
        "compass" -> {
            ring(0.5f, 0.5f, 0.41f)
            poly(accent, true, true, 0.68f, 0.32f, 0.57f, 0.57f, 0.32f, 0.68f, 0.43f, 0.43f)
        }
        "chat" -> {
            poly(main, true, false, 0.1f, 0.16f, 0.9f, 0.16f, 0.9f, 0.7f, 0.44f, 0.7f, 0.2f, 0.9f, 0.22f, 0.7f, 0.1f, 0.7f)
            for (x in floatArrayOf(0.31f, 0.5f, 0.69f)) dot(x, 0.43f, 0.055f)
        }
        "idcard" -> {
            box(0.06f, 0.18f, 0.88f, 0.64f)
            dot(0.31f, 0.41f, 0.09f)
            arc(0.31f, 0.69f, 0.13f, 180f, 180f, accent)
            seg(0.56f, 0.4f, 0.8f, 0.4f)
            seg(0.56f, 0.6f, 0.74f, 0.6f)
        }
        "copy" -> {
            box(0.34f, 0.3f, 0.56f, 0.62f)
            poly(accent, false, false, 0.12f, 0.68f, 0.12f, 0.1f, 0.66f, 0.1f)
            seg(0.48f, 0.5f, 0.76f, 0.5f)
            seg(0.48f, 0.7f, 0.68f, 0.7f)
        }
        "flag" -> {
            seg(0.18f, 0.08f, 0.18f, 0.92f)
            poly(main, true, false, 0.18f, 0.12f, 0.86f, 0.12f, 0.69f, 0.34f, 0.86f, 0.56f, 0.18f, 0.56f)
            seg(0.46f, 0.23f, 0.46f, 0.36f, accent)
            dot(0.46f, 0.46f, 0.045f)
        }
        "edit" -> {
            poly(main, true, false, 0.12f, 0.88f, 0.18f, 0.66f, 0.68f, 0.14f, 0.86f, 0.32f, 0.34f, 0.82f)
            seg(0.54f, 0.88f, 0.9f, 0.88f, accent)
        }
        "star" -> poly(accent, true, true, 0.5f, 0.06f, 0.62f, 0.36f, 0.95f, 0.39f, 0.7f, 0.6f, 0.78f, 0.93f, 0.5f, 0.75f, 0.22f, 0.93f, 0.3f, 0.6f, 0.05f, 0.39f, 0.38f, 0.36f)
        else -> {
            ring(0.5f, 0.5f, 0.41f)
            seg(0.21f, 0.21f, 0.79f, 0.79f)
        }
    }
}
