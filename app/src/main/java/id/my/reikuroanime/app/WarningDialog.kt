package id.my.reikuroanime.app

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val WarnYellow = Color(0xFFFFD23F)
private val WarnRed = Color(0xFFFF3B4A)

// Memuat peringatan saat aplikasi dibuka atau dibuka kembali, lalu menampilkannya satu per satu.
@Composable
fun WarningDialog(authGate: AuthGate) {
    val activity = LocalActivity.current as? ComponentActivity
    val scope = rememberCoroutineScope()
    var queue by remember { mutableStateOf<List<UserWarning>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    val closed = remember { mutableSetOf<String>() }

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload++
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(reload) {
        if (reload == 0) return@LaunchedEffect
        try {
            val list = authGate.call { token -> WarningApi.list(token) }
            queue = list.filter { it.id !in closed }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal jaringan: dicoba lagi saat aplikasi dibuka kembali.
        }
    }

    val item = queue.firstOrNull() ?: return

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        WarningCard(kind = item.kind, reason = item.reason) {
            closed.add(item.id)
            queue = queue.filter { it.id != item.id }
            scope.launch {
                try {
                    authGate.call { token -> WarningApi.markRead(token, item.id) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Belum tertandai: muncul lagi saat aplikasi dimulai ulang.
                }
            }
        }
    }
}

@Composable
private fun WarningCard(kind: String, reason: String, onClose: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val inner = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = BlueTheme.Electric, spotColor = BlueTheme.Cyan)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(BlueTheme.Royal, BlueTheme.BgAlt, BlueTheme.Royal)))
            .border(2.dp, BlueTheme.Cyan, shape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WarningIcon()
            Text("Peringatan!", color = BlueTheme.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(BlueTheme.Cyan))
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .clip(inner)
                .background(BlueTheme.Bg)
                .border(1.dp, BlueTheme.Cyan, inner)
                .padding(14.dp)
        ) {
            Text(
                when (kind) {
                    "avatar_warning" -> "Foto profil anda diperingatkan admin! Ganti dalam 3 hari."
                    "avatar_reupload" -> "Foto yang sudah ditolak diunggah lagi! Peringatan bertambah."
                    else -> "Foto profil anda telah dihapus oleh admin!"
                },
                modifier = Modifier.fillMaxWidth(),
                color = WarnRed,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Alasan:",
                modifier = Modifier.padding(top = 12.dp),
                color = WarnYellow,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                reason,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
                color = BlueTheme.Ice,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }
        Box(
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                .fillMaxWidth()
                .bluePress(source)
                .blueGlossy()
                .clickable(interactionSource = source, indication = null, onClick = onClose)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Mengerti", color = BlueTheme.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Segitiga kuning dengan tanda seru, digambar sendiri.
@Composable
private fun WarningIcon() {
    Canvas(modifier = Modifier.size(38.dp)) {
        val w = size.width
        val h = size.height
        val triangle = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.98f, h * 0.92f)
            lineTo(w * 0.02f, h * 0.92f)
            close()
        }
        drawPath(triangle, WarnYellow)
        drawRoundRect(
            color = BlueTheme.Bg,
            topLeft = Offset(w * 0.45f, h * 0.36f),
            size = Size(w * 0.10f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
        drawCircle(BlueTheme.Bg, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.78f))
    }
}
