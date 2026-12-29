package id.my.reikuroanime.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val Hitam = Color(0xFF02040A)
private val Biru = Color(0xFF087BFF)
private val Sian = Color(0xFF00E5FF)
private val Platina = Color(0xFFE5ECF5)

private fun a(v: Float) = v.coerceIn(0f, 1f)

// Plat eksklusif developer. Hak akses ditentukan server (field developer).
@Composable
fun DeveloperPlate(modifier: Modifier = Modifier, small: Boolean = false, buka: Boolean = false) {
    val lite = LiteMode.on
    var terlihat by remember { mutableStateOf(true) }
    var t by remember { mutableFloatStateOf(0f) }
    var sudah by rememberSaveable { mutableStateOf(false) }
    var lewati by remember { mutableStateOf(false) }
    val intro = remember { Animatable(1f) }
    val teks = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val badan = remember { Path() }

    // Frame hanya berjalan saat terlihat; Compose menghentikannya di background.
    LaunchedEffect(terlihat, lite) {
        if (terlihat && !lite) {
            var awal = withFrameNanos { it }
            while (true) {
                withFrameNanos {
                    t += (it - awal) / 1_000_000_000f
                    awal = it
                }
            }
        }
    }
    LaunchedEffect(buka, lewati) {
        if (lewati) {
            intro.snapTo(1f)
        } else if (buka && !lite && !small && !sudah) {
            intro.snapTo(0f)
            intro.animateTo(1f, tween(4000, easing = LinearEasing))
            sudah = true
        }
    }

    val ukuran = if (small) Modifier.size(104.dp, 30.dp) else Modifier.size(150.dp, 46.dp)
    val sentuh = if (intro.value < 1f) Modifier.clickable { lewati = true; sudah = true } else Modifier
    Canvas(
        modifier.padding(vertical = if (small) 0.dp else 10.dp).then(ukuran).then(sentuh).onGloballyPositioned { terlihat = it.boundsInWindow().height > 0f }
    ) {
        val w = size.width
        val h = size.height
        val p = intro.value
        val muncul = a(p / 0.3f)
        val zoom = 0.4f + 0.6f * muncul + 0.12f * sin(muncul * PI.toFloat())
        val ornamen = a((p - 0.2f) / 0.3f)
        val kristal = a((p - 0.45f) / 0.15f)
        val tulis = a((p - 0.6f) / 0.25f)
        val denyut = 0.5f + 0.5f * sin(t * 2.2f)

        badan.reset()
        badan.moveTo(h * 0.45f, h * 0.12f)
        badan.lineTo(w - h * 0.45f, h * 0.12f)
        badan.lineTo(w, h * 0.5f)
        badan.lineTo(w - h * 0.45f, h * 0.94f)
        badan.lineTo(h * 0.45f, h * 0.94f)
        badan.lineTo(0f, h * 0.5f)
        badan.close()

        scale(zoom, center) {
            // Aura energi bergerak
            if (!lite) runCatching {
                val pusat = Offset(w * (0.5f + 0.25f * sin(t * 1.3f)), h * 0.5f)
                drawOval(
                    Brush.radialGradient(listOf(Biru.copy(alpha = a((0.45f + 0.25f * denyut) * muncul)), Color.Transparent), pusat, w * 0.65f),
                    Offset(-w * 0.15f, -h * 0.5f), Size(w * 1.3f, h * 2f)
                )
                // Gelombang energi
                for (i in 0..1) {
                    val g = (t * 0.45f + i * 0.5f) % 1f
                    drawRoundRect(
                        Sian.copy(alpha = a((1f - g) * 0.35f)), Offset(-g * h * 0.4f, -g * h * 0.3f),
                        Size(w + g * h * 0.8f, h + g * h * 0.6f), CornerRadius(h * 0.5f), style = Stroke(1.dp.toPx())
                    )
                }
            }
            // Sayap ornamen
            for (arah in listOf(-1f, 1f)) {
                val x = if (arah < 0) h * 0.3f else w - h * 0.3f
                for (i in 0..2) {
                    val sayap = Path()
                    sayap.moveTo(x, h * (0.3f + i * 0.18f))
                    sayap.lineTo(x + arah * h * (0.75f - i * 0.14f) * ornamen, h * (0.02f + i * 0.24f))
                    sayap.lineTo(x, h * (0.52f + i * 0.16f))
                    sayap.close()
                    drawPath(sayap, Brush.verticalGradient(listOf(Platina, Biru, Hitam)), alpha = ornamen)
                }
            }
            // Badan metalik 3D
            drawPath(badan, Brush.verticalGradient(listOf(Color(0xFF24344F), Hitam, Color(0xFF0A2E63))), alpha = muncul)
            if (!lite) clipPath(badan) {
                // Holografik
                val geser = (t * 0.25f % 1f) * w * 2f - w
                drawRect(
                    Brush.linearGradient(listOf(Color.Transparent, Color(0x333DFFEA), Color(0x33087BFF), Color(0x26B46BFF), Color.Transparent), Offset(geser, 0f), Offset(geser + w, h))
                )
                // Kilap metalik
                val x = (t % 2.8f) / 1.2f * w * 1.4f - w * 0.2f
                drawLine(Color.White.copy(alpha = 0.35f), Offset(x, 0f), Offset(x - h * 0.6f, h), h * 0.22f)
            }
            // Bingkai berlapis
            drawPath(badan, Brush.linearGradient(listOf(Platina, Biru, Sian, Platina)), alpha = muncul, style = Stroke(2.4.dp.toPx()))
            drawPath(
                badan, Color.White.copy(alpha = muncul),
                style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.12f, w * 0.5f), -t * w * 0.6f))
            )
            // Mahkota
            val mahkota = Path()
            mahkota.moveTo(w * 0.39f, h * 0.14f)
            mahkota.lineTo(w * 0.37f, -h * 0.2f)
            mahkota.lineTo(w * 0.45f, -h * 0.02f)
            mahkota.lineTo(w * 0.5f, -h * 0.34f)
            mahkota.lineTo(w * 0.55f, -h * 0.02f)
            mahkota.lineTo(w * 0.63f, -h * 0.2f)
            mahkota.lineTo(w * 0.61f, h * 0.14f)
            mahkota.close()
            drawPath(mahkota, Brush.verticalGradient(listOf(Platina, Biru), -h * 0.34f, h * 0.14f), alpha = ornamen)
            // Kristal
            val k = Offset(w * 0.5f, h * 0.06f)
            drawCircle(Brush.radialGradient(listOf(Sian.copy(alpha = a(kristal * (0.5f + 0.5f * denyut))), Color.Transparent), k, h * 0.42f), h * 0.42f, k)
            val permata = Path()
            permata.moveTo(k.x, k.y - h * 0.18f)
            permata.lineTo(k.x + h * 0.12f, k.y)
            permata.lineTo(k.x, k.y + h * 0.18f)
            permata.lineTo(k.x - h * 0.12f, k.y)
            permata.close()
            drawPath(permata, Brush.linearGradient(listOf(Color.White, Sian, Biru)), alpha = kristal)

            // Tulisan digambar setelah efek latar agar tetap tajam
            clipRect(right = w * (0.1f + 0.9f * tulis), top = -h, bottom = h * 2f) {
                drawIntoCanvas {
                    teks.typeface = Typeface.DEFAULT_BOLD
                    teks.textSize = h * 0.34f
                    teks.letterSpacing = 0.08f
                    teks.color = android.graphics.Color.WHITE
                    teks.setShadowLayer(h * (0.1f + 0.14f * denyut), 0f, 0f, 0xFF00E5FF.toInt())
                    if (tulis > 0f) it.nativeCanvas.drawText("DEVELOPER", w * 0.5f, h * 0.6f, teks)
                    teks.textSize = h * 0.17f
                    teks.color = 0xFFB9E5FF.toInt()
                    teks.clearShadowLayer()
                    if (tulis > 0f) it.nativeCanvas.drawText("REIKURO ANIME", w * 0.5f, h * 0.83f, teks)
                }
            }

            if (!lite) runCatching {
                // Petir
                val langkah = (t * 9f).toLong()
                val acak = java.util.Random(langkah)
                if (langkah % 3L != 0L || p < 1f) {
                    for (n in 0..1) {
                        var x = acak.nextFloat() * w * 0.7f
                        val y = if (n == 0) h * 0.1f else h * 0.96f
                        val petir = Path()
                        petir.moveTo(x, y)
                        repeat(5) {
                            x += w * 0.06f
                            petir.lineTo(x, y + (acak.nextFloat() - 0.5f) * h * 0.32f)
                        }
                        drawPath(petir, Sian.copy(alpha = a(0.35f * ornamen)), style = Stroke(3.dp.toPx()))
                        drawPath(petir, Color.White.copy(alpha = ornamen), style = Stroke(0.8.dp.toPx()))
                    }
                }
                // Partikel naik lalu hilang, dan kilau di ornamen
                for (i in 0 until if (small) 5 else 14) {
                    val f = (t * (0.25f + i % 4 * 0.08f) + i * 0.137f) % 1f
                    val x = w * ((i * 0.618f) % 1f)
                    drawCircle((if (i % 3 == 0) Platina else Sian).copy(alpha = a((1f - f) * muncul)), (0.6f + i % 3 * 0.4f).dp.toPx(), Offset(x, h * (1f - f * 1.4f)))
                }
                for (i in 0..3) {
                    val c = Offset(if (i % 2 == 0) h * 0.12f else w - h * 0.12f, if (i < 2) h * 0.2f else h * 0.8f)
                    val r = h * 0.12f * a(sin(t * 3f + i * 1.7f)) * ornamen
                    drawLine(Color.White, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.dp.toPx())
                    drawLine(Color.White, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.dp.toPx())
                }
            }
        }
        // Cahaya awal dan ledakan penutup
        if (p < 1f) {
            val awal = a(1f - p / 0.22f)
            val akhir = if (p > 0.82f) sin((p - 0.82f) / 0.18f * PI.toFloat()) else 0f
            val terang = a(maxOf(awal, akhir * 0.8f))
            if (terang > 0f) {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = terang), Sian.copy(alpha = terang * 0.4f), Color.Transparent), center, w * 0.7f), w * 0.7f, center)
            }
        }
    }
}
