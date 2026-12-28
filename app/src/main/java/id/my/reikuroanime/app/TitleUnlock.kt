package id.my.reikuroanime.app

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import android.widget.Toast
import android.provider.Settings
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val UNLOCK_PREFS = "reikuro_prefs"
private const val UNLOCK_KEY = "gelar_terlihat"
private const val UNLOCK_CHECK_MS = 60_000L

private class NewTitle(val id: Int, val name: String)

// Dipanggil saat belum masuk, supaya akun berikutnya mulai dari catatan kosong.
fun resetTitleUnlock(context: Context) {
    context.getSharedPreferences(UNLOCK_PREFS, Context.MODE_PRIVATE).edit().remove(UNLOCK_KEY).apply()
}

// Memeriksa gelar baru tiap menit. Pemeriksaan pertama hanya mencatat, tanpa animasi.
@Composable
fun TitleUnlock(authGate: AuthGate, settingsStore: SettingsStore, canShow: Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.applicationContext.getSharedPreferences(UNLOCK_PREFS, Context.MODE_PRIVATE) }
    var pending by remember { mutableStateOf<List<NewTitle>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val data = authGate.call { token -> TitleApi.getTitles(token) }
                val unlocked = data.titles.filter { it.unlocked }
                val ids = unlocked.map { it.id.toString() }.toSet()
                val seen = prefs.getStringSet(UNLOCK_KEY, null)?.toSet()
                if (seen == null) {
                    prefs.edit().putStringSet(UNLOCK_KEY, ids).apply()
                } else {
                    // Semua gelar baru ditampilkan berurutan.
                    pending = unlocked.filter { it.id.toString() !in seen }.sortedBy { it.levelMin }.map { NewTitle(it.id, it.name) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Gagal memeriksa: dicoba lagi nanti.
            }
            delay(UNLOCK_CHECK_MS)
        }
    }

    val item = pending.firstOrNull()
    if (item != null && canShow) {
        fun selesai() {
            val lama = prefs.getStringSet(UNLOCK_KEY, null).orEmpty()
            prefs.edit().putStringSet(UNLOCK_KEY, lama + item.id.toString()).apply()
            pending = pending.filter { it.id != item.id }
        }
        key(item.id) {
            LaunchedEffect(Unit) {
                if (settingsStore.isTitleSoundOn()) {
                    playTitleSound(UNLOCK_NAMES.indexOf(item.name.trim().lowercase()).coerceAtLeast(0) / 5 + 1)
                }
            }
            UnlockOverlay(item.name, !LiteMode.on, onUse = {
                scope.launch {
                    try {
                        authGate.call { token -> TitleApi.selectTitle(token, item.id) }
                        Toast.makeText(context, "Gelar " + item.name + " dipakai", Toast.LENGTH_SHORT).show()
                        selesai()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Toast.makeText(context, pesanGalat(e), Toast.LENGTH_SHORT).show()
                    }
                }
            }, onClose = { selesai() })
        }
    }
}

// Urutan gelar, untuk menentukan tingkat keramaian animasi.
private val UNLOCK_NAMES = listOf(
    "nova", "ace", "blaze", "frost", "raven",
    "shadow", "phantom", "hunter", "striker", "vortex",
    "phoenix", "mystic", "rogue", "titan", "eclipse",
    "legend", "elite", "royal", "divine", "imperial",
    "celestial", "eternal", "supreme", "ascendant", "sovereign"
)

private val UNLOCK_DESC = listOf(
    "Bintang yang baru bersinar", "Langkah pertama sang andalan", "Semangatmu menyala", "Tenang dan tajam", "Bergerak dalam senyap", "Penguasa bayangan", "Hadir tanpa terlihat", "Pemburu episode sejati", "Serangan secepat kilat", "Pusaran yang tak terbendung", "Bangkit dari bara", "Penyimpan rahasia sihir", "Bebas menentukan jalan", "Kekuatan raksasa", "Cahaya di balik gerhana", "Namamu jadi legenda", "Barisan paling terpilih", "Berwibawa layaknya bangsawan", "Diberkati cahaya", "Kemegahan kekaisaran", "Penjelajah langit", "Bersinar abadi", "Di atas segalanya", "Terus menanjak ke puncak", "Penguasa tertinggi Reikuro"
)

// Bagian 0..1 dari animasi antara titik a dan b.
private fun part(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

private const val TAU = (2.0 * PI).toFloat()

private fun DrawScope.polar(angle: Float, r: Float): Offset = center + Offset(cos(angle) * r, sin(angle) * r)

private fun DrawScope.unlockEffects(t: Float, glow: Color, tier: Int, top: Boolean) {
    val w = size.width
    val count = 16 + 8 * tier

    // 1. Energi berkumpul ke tengah.
    val gather = part(t, 0f, 0.34f)
    if (gather > 0f && gather < 1f) {
        for (i in 0 until count) {
            val angle = i * TAU / count + gather * 1.4f
            val far = w * (0.3f + 0.3f * ((i * 7 % 5) / 5f)) * (1f - gather * gather)
            drawLine(
                glow.copy(alpha = gather),
                polar(angle, far), polar(angle - 0.06f, far + w * 0.05f * gather),
                strokeWidth = (1 + i % 3).dp.toPx(), cap = StrokeCap.Round
            )
        }
    }

    // 3. Cahaya menyebar, lalu tersisa pendar lembut.
    val spread = part(t, 0.42f, 0.8f)
    val radius = w * (0.18f + 0.62f * spread)
    val core = 0.75f * gather - 0.45f * spread
    drawCircle(
        Brush.radialGradient(listOf(glow.copy(alpha = core.coerceIn(0f, 1f)), Color.Transparent), center, radius),
        radius = radius
    )

    // Cincin gelombang: makin tinggi tingkat makin banyak.
    for (i in 0 until tier) {
        val r = part(t, 0.45f + i * 0.06f, 0.75f + i * 0.06f)
        if (r > 0f && r < 1f) {
            drawCircle(glow.copy(alpha = 1f - r), radius = w * 0.65f * r, style = Stroke(width = (3f * (1f - r) + 1f).dp.toPx()))
        }
    }

    // Kilat (tingkat 3 ke atas).
    val bolt = part(t, 0.45f, 0.68f)
    if (tier >= 3 && bolt > 0f && bolt < 1f) {
        for (i in 0 until tier + 1) {
            val angle = i * TAU / (tier + 1) + 0.4f
            val path = Path()
            val start = polar(angle, w * 0.14f)
            path.moveTo(start.x, start.y)
            for (k in 1..4) {
                val o = polar(angle + if (k % 2 == 0) -0.09f else 0.09f, w * (0.14f + 0.09f * k))
                path.lineTo(o.x, o.y)
            }
            drawPath(path, glow.copy(alpha = 0.6f * (1f - bolt)), style = Stroke(width = 5.dp.toPx()))
            drawPath(path, Color.White.copy(alpha = 1f - bolt), style = Stroke(width = 1.5.dp.toPx()))
        }
    }

    // Aura sinar berputar (tingkat 4 ke atas).
    val aura = part(t, 0.5f, 0.8f)
    if (tier >= 4 && aura > 0f) {
        val rays = if (top) 24 else 14
        for (i in 0 until rays) {
            val angle = i * TAU / rays + t * 0.6f
            val len = w * (if (i % 2 == 0) 0.55f else 0.4f) * aura
            drawLine(
                glow.copy(alpha = 0.22f * aura),
                polar(angle, w * 0.2f), polar(angle, w * 0.2f + len),
                strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round
            )
        }
    }

    // Khusus Sovereign: dua lingkar partikel emas berlawanan arah.
    if (top && aura > 0f) {
        for (i in 0 until 18) {
            val a = i * TAU / 18
            drawCircle(Color(0xFFFFE9A0).copy(alpha = aura), radius = 2.5.dp.toPx(), center = polar(a + t * 3f, w * 0.38f * aura))
            drawCircle(glow.copy(alpha = 0.8f * aura), radius = 1.5.dp.toPx(), center = polar(a - t * 4f, w * 0.46f * aura))
        }
    }

    // 4. Partikel menyebar lalu memudar.
    val burst = part(t, 0.45f, 1f)
    if (burst > 0f && burst < 1f) {
        for (i in 0 until count) {
            val angle = i * TAU / count + 0.13f * (i % 3)
            val far = w * burst * (0.3f + 0.25f * ((i * 7 % 5) / 5f))
            drawCircle(glow.copy(alpha = 1f - burst), radius = (2 + i % 3).dp.toPx(), center = polar(angle, far))
        }
    }
}

@Composable
private fun UnlockOverlay(name: String, animate: Boolean, onUse: () -> Unit, onClose: () -> Unit) {
    val lompat = rememberCoroutineScope()
    val context = LocalContext.current
    val motion = remember {
        animate && Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val time = remember(name) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(name) {
        if (motion) time.animateTo(1f, tween(2200 + 300 * (UNLOCK_NAMES.indexOf(name.trim().lowercase()).coerceAtLeast(0) / 5), easing = LinearEasing))
    }
    BackHandler(onBack = onClose)
    val t = time.value
    val glow = titleGlow(name)
    val index = UNLOCK_NAMES.indexOf(name.trim().lowercase())
    val tier = if (index < 0) 1 else index / 5 + 1
    val top = index == 24

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2030812))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        if (!LiteMode.on) Canvas(modifier = Modifier.fillMaxSize()) { unlockEffects(t, glow, tier, top) }

        Text(
            text = "SELAMAT!\nGELAR BARU TERBUKA",
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = (-110).dp).graphicsLayer { alpha = part(t, 0.62f, 0.76f) },
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        // 2. Plat terbentuk, lalu border menyala bertahap.
        val form = part(t, 0.28f, 0.48f)
        val ignite = part(t, 0.4f, 0.64f)
        TitlePlate(
            name,
            Modifier
                .graphicsLayer {
                    val s = (0.3f + 0.7f * form + sin(form * PI.toFloat()) * 0.22f) * 2.4f
                    scaleX = s
                    scaleY = s
                    alpha = form
                }
                .drawWithContent {
                    drawContent()
                    if (ignite > 0f) {
                        val outline = Path().apply {
                            addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height * 0.17f)))
                        }
                        val measure = PathMeasure()
                        measure.setPath(outline, false)
                        val half = measure.length / 2f
                        val fade = 1f - 0.6f * part(t, 0.75f, 1f)
                        for (side in 0..1) {
                            val piece = Path()
                            measure.getSegment(half * side, half * side + half * ignite, piece, true)
                            drawPath(piece, glow.copy(alpha = 0.6f * fade), style = Stroke(width = 3.dp.toPx()))
                            drawPath(piece, Color.White.copy(alpha = fade), style = Stroke(width = 1.dp.toPx()))
                        }
                    }
                }
        )

        Column(
            modifier = Modifier.offset(y = 110.dp).graphicsLayer {
                val a = part(t, 0.66f, 0.82f)
                alpha = a
                translationY = (1f - a) * 24.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(name, color = glow, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(UNLOCK_DESC.getOrElse(index) { "Gelar baru untukmu" }, color = Color(0xFFB9E5FF), fontSize = 14.sp)
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.clip(RoundedCornerShape(24.dp)).background(BlueTheme.Electric).clickable(onClick = onUse).padding(horizontal = 40.dp, vertical = 12.dp)) {
                Text("Gunakan Gelar", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text("Tutup", color = Color.White, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onClose).padding(16.dp))
        }
        if (t < 1f) {
            Text("Lewati", color = Color(0xFFB9E5FF), fontSize = 14.sp,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().clickable { lompat.launch { time.snapTo(1f) } }.padding(20.dp))
        }

        // Kilatan saat plat terbentuk (tingkat 5 lebih terang).
        val flash = part(t, 0.4f, 0.52f)
        if (flash > 0f && flash < 1f) {
            val power = if (tier == 5) 0.5f else 0.25f
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = power * sin(flash * PI.toFloat()))))
        }
    }
}
