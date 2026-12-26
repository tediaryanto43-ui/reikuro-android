package id.my.reikuroanime.app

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

private class NewTitle(val name: String, val seen: Set<String>)

// Dipanggil saat belum masuk, supaya akun berikutnya mulai dari catatan kosong.
fun resetTitleUnlock(context: Context) {
    context.getSharedPreferences(UNLOCK_PREFS, Context.MODE_PRIVATE).edit().remove(UNLOCK_KEY).apply()
}

// Memeriksa gelar baru tiap menit. Pemeriksaan pertama hanya mencatat, tanpa animasi.
@Composable
fun TitleUnlock(authGate: AuthGate, settingsStore: SettingsStore, canShow: Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.applicationContext.getSharedPreferences(UNLOCK_PREFS, Context.MODE_PRIVATE) }
    var pending by remember { mutableStateOf<NewTitle?>(null) }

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
                    // Kalau beberapa terbuka sekaligus, tampilkan yang tertinggi saja.
                    val top = unlocked.filter { it.id.toString() !in seen }.maxByOrNull { it.levelMin }
                    if (top != null) pending = NewTitle(top.name, seen + ids)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Gagal memeriksa: dicoba lagi nanti.
            }
            delay(UNLOCK_CHECK_MS)
        }
    }

    val item = pending
    if (item != null && canShow) {
        UnlockOverlay(item.name, settingsStore.isNametagAnimOn()) {
            prefs.edit().putStringSet(UNLOCK_KEY, item.seen).apply()
            pending = null
        }
    }
}

// Bagian 0..1 dari animasi antara titik a dan b.
private fun part(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

@Composable
private fun UnlockOverlay(name: String, animate: Boolean, onClose: () -> Unit) {
    val time = remember(name) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(name) {
        if (animate) time.animateTo(1f, tween(2200, easing = LinearEasing))
    }
    BackHandler(onBack = onClose)
    val t = time.value
    val glow = titleGlow(name)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6030812))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spread = part(t, 0.1f, 0.6f)
            val radius = size.width * (0.15f + 0.75f * spread)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = 0.55f - 0.35f * spread), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )
            val burst = part(t, 0.25f, 0.9f)
            if (burst > 0f && burst < 1f) {
                for (i in 0 until 28) {
                    val angle = (i * 2.0 * PI / 28).toFloat()
                    val far = size.width * burst * (0.28f + 0.17f * ((i * 7 % 5) / 5f))
                    drawCircle(
                        color = glow.copy(alpha = 1f - burst),
                        radius = (2 + i % 3).dp.toPx(),
                        center = center + Offset(cos(angle) * far, sin(angle) * far)
                    )
                }
            }
        }

        Text(
            text = "GELAR BARU!",
            modifier = Modifier.offset(y = (-90).dp).graphicsLayer { alpha = part(t, 0.3f, 0.5f) },
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Plat muncul dengan zoom dan sedikit membal.
        val zoom = part(t, 0f, 0.35f)
        val bounce = sin(zoom * PI.toFloat()) * 0.25f
        TitlePlate(
            name,
            Modifier.graphicsLayer {
                val s = (0.2f + 0.8f * zoom + bounce) * 2.4f
                scaleX = s
                scaleY = s
            }
        )

        Column(
            modifier = Modifier.offset(y = 100.dp).graphicsLayer { alpha = part(t, 0.5f, 0.75f) },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(name, color = glow, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("berhasil kamu dapatkan", color = Color(0xFFB9E5FF), fontSize = 14.sp)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(BlueTheme.Electric)
                .clickable(onClick = onClose)
                .padding(horizontal = 56.dp, vertical = 12.dp)
        ) {
            Text("Mantap", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        // Kilatan penutup.
        val flash = part(t, 0.75f, 1f)
        if (flash > 0f && flash < 1f) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.45f * sin(flash * PI.toFloat()))))
        }
    }
}
