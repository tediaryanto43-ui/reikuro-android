package id.my.reikuroanime.app

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val EXIT_WINDOW_MS = 2200L
private val Sheet = Color(0xFF0A1220)
private val Deep = Color(0xFF0A2E63)
private val Ice = Color(0xFFB9E5FF)
private val Dim = Color(0xFF9AAAC0)
private val Coral = Color(0xFFEF4444)

// atHome = false: Back hanya menjalankan onBackInside (kembali ke Home).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExitGuard(atHome: Boolean, onBackInside: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var lastBack by remember { mutableLongStateOf(0L) }
    var confirm by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<Toast?>(null) }

    LaunchedEffect(atHome) { lastBack = 0L }

    BackHandler {
        if (!atHome) {
            lastBack = 0L
            onBackInside()
        } else {
            val now = SystemClock.elapsedRealtime()
            toast?.cancel()
            if (lastBack != 0L && now - lastBack <= EXIT_WINDOW_MS) {
                lastBack = 0L
                confirm = true
            } else {
                lastBack = now
                toast = Toast.makeText(context, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).also { it.show() }
            }
        }
    }

    if (!confirm) return
    val close = {
        confirm = false
        lastBack = 0L
    }
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Sheet,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Ice.copy(alpha = 0.4f)) }
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(64.dp).background(Deep.copy(alpha = 0.55f), CircleShape)
                    .border(1.dp, Coral.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ExitIcon()
            }
            Spacer(Modifier.height(14.dp))
            Text("Keluar dari aplikasi", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("kamu yakin ingin keluar dari aplikasi", color = Dim, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = close,
                    modifier = Modifier.weight(1f).height(48.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Ice.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Ice)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        close()
                        activity?.finishAffinity()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color.White)
                ) {
                    Text("Keluar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// Mirip ikon ExitToApp bergaya Rounded: panah masuk ke kotak yang terbuka di kiri.
@Composable
private fun ExitIcon() {
    Canvas(Modifier.size(30.dp)) {
        val u = size.width / 24f
        val line = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val box = Path().apply {
            moveTo(5f * u, 8f * u)
            lineTo(5f * u, 5f * u)
            quadraticTo(5f * u, 3f * u, 7f * u, 3f * u)
            lineTo(19f * u, 3f * u)
            quadraticTo(21f * u, 3f * u, 21f * u, 5f * u)
            lineTo(21f * u, 19f * u)
            quadraticTo(21f * u, 21f * u, 19f * u, 21f * u)
            lineTo(7f * u, 21f * u)
            quadraticTo(5f * u, 21f * u, 5f * u, 19f * u)
            lineTo(5f * u, 16f * u)
        }
        val arrow = Path().apply {
            moveTo(2.5f * u, 12f * u)
            lineTo(15f * u, 12f * u)
            moveTo(11f * u, 8f * u)
            lineTo(15f * u, 12f * u)
            lineTo(11f * u, 16f * u)
        }
        drawPath(box, Coral, style = line)
        drawPath(arrow, Coral, style = line)
    }
}
