package id.my.reikuroanime.app

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

private val LvNavyTop = Color(0xF00A2E63)
private val LvNavyBottom = Color(0xF0071B38)
private val LvCyan = Color(0xFF00D9FF)
private val LvIce = Color(0xFFB9E5FF)

// Irama kilau: tiap 5 detik, bergerak 1,6 detik lalu diam.
private const val LvCycleMs = 5000L
private const val LvMoveMs = 1600

// Plat level: satu desain untuk semua level.
@Composable
fun LevelPlate(level: Any?, modifier: Modifier = Modifier, small: Boolean = false) {
    val digits = (level?.toString() ?: "1").filter { it.isDigit() }.ifEmpty { "1" }

    // Ukuran huruf dihitung dari dp supaya tidak keluar dari plat saat font HP diperbesar.
    val textSize = with(LocalDensity.current) { (if (small) 12.dp else 13.dp).toSp() }
    val label = buildAnnotatedString {
        withStyle(SpanStyle(color = LvCyan)) { append("Lv. ") }
        append(digits)
    }

    // Diam saat Mode Lite atau animasi HP dimatikan.
    val context = LocalContext.current
    val systemOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val animate = systemOn && !LiteMode.on
    val progress = remember { Animatable(0f) }

    LaunchedEffect(animate) {
        progress.snapTo(0f)
        if (!animate) return@LaunchedEffect
        while (true) {
            // Mengikuti jam HP supaya semua plat berkilau serentak.
            delay(LvCycleMs - SystemClock.uptimeMillis() % LvCycleMs)
            progress.animateTo(1f, tween(LvMoveMs, easing = LinearEasing))
            progress.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .padding(horizontal = if (small) 6.dp else 8.dp, vertical = if (small) 4.dp else 10.dp)
            .height(if (small) 22.dp else 26.dp)
            .widthIn(min = if (small) 48.dp else 56.dp)
            .clearAndSetSemantics { contentDescription = "Lv " + digits }
            .drawWithCache {
                val radius = (if (small) 7.dp else 8.dp).toPx()
                val line = 1.dp.toPx()
                val shape = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
                }
                val measure = PathMeasure().apply { setPath(shape, false) }
                val segment = Path()
                val body = Brush.verticalGradient(listOf(LvNavyTop, LvNavyBottom))
                val glass = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                    endY = size.height * 0.5f
                )

                onDrawBehind {
                    val p = progress.value
                    // 0 di awal dan akhir, penuh di tengah, jadi muncul dan hilang halus.
                    val fade = sin(p * PI).toFloat().coerceAtLeast(0f)

                    // Cahaya lembut di luar border.
                    for (i in 1..3) {
                        val g = i * line
                        drawRoundRect(
                            color = LvCyan.copy(alpha = 0.16f / i),
                            topLeft = Offset(-g, -g),
                            size = Size(size.width + 2 * g, size.height + 2 * g),
                            cornerRadius = CornerRadius(radius + g),
                            style = Stroke(width = line)
                        )
                    }

                    // Badan navy.
                    drawRoundRect(brush = body, cornerRadius = CornerRadius(radius))

                    // Sedikit efek kaca di setengah bagian atas.
                    drawRoundRect(
                        brush = glass,
                        size = Size(size.width, size.height * 0.5f),
                        cornerRadius = CornerRadius(radius)
                    )

                    // Shimmer tipis dari kiri ke kanan, di bawah angka.
                    if (p > 0f) {
                        val band = size.height * 0.8f
                        val x = -band * 2 + (size.width + band * 4) * p
                        clipPath(shape) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(Color.Transparent, LvIce.copy(alpha = 0.18f), Color.Transparent),
                                    start = Offset(x - band, 0f),
                                    end = Offset(x + band, size.height * 0.6f)
                                )
                            )
                        }
                    }

                    // Border tipis.
                    drawRoundRect(
                        color = LvCyan.copy(alpha = 0.55f),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = line)
                    )

                    if (p > 0f) {
                        // Pantulan cyan berjalan satu putaran mengikuti border.
                        val total = measure.length
                        val start = total * p
                        val end = start + total * 0.22f
                        segment.reset()
                        measure.getSegment(start, minOf(end, total), segment, true)
                        if (end > total) measure.getSegment(0f, end - total, segment, true)
                        drawPath(
                            path = segment,
                            color = LvIce.copy(alpha = 0.75f * fade),
                            style = Stroke(width = line * 1.4f, cap = StrokeCap.Round)
                        )
                    }

                    // Satu kilau kecil di pojok kanan atas.
                    val t = (p - 0.45f) / 0.55f
                    if (t > 0f && t < 1f) {
                        val a = sin(t * PI).toFloat() * 0.8f
                        val c = Offset(size.width - radius, size.height * 0.2f)
                        val r = 3.dp.toPx()
                        val color = Color.White.copy(alpha = a)
                        drawLine(color, Offset(c.x - r, c.y), Offset(c.x + r, c.y), line, StrokeCap.Round)
                        drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y + r), line, StrokeCap.Round)
                    }
                }
            }
            .padding(horizontal = if (small) 8.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                color = Color.White,
                fontSize = textSize,
                lineHeight = textSize,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            )
        )
    }
}
