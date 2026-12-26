package id.my.reikuroanime.app

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Keadaan Mode Lite yang sedang berlaku.
object LiteMode {
    var loaded = false
        private set

    // Hanya berubah saat aplikasi dimulai (ulang).
    var on = false
        private set

    // Komentar mode lite langsung berlaku, tetapi hanya saat Mode Lite sudah berlaku.
    var comment by mutableStateOf(false)

    val commentStill: Boolean get() = on && comment

    fun load(store: SettingsStore) {
        on = store.isLiteOn()
        comment = store.isLiteCommentOn()
        loaded = true
    }
}

private val LiteCard = Color(0xFF444444)
private val LiteCyan = Color(0xFF18E1E1)
private val LiteDim = Color(0xFF9A9A9A)

@Composable
private fun LiteSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF5FB7D9),
            checkedTrackColor = LiteCyan,
            checkedBorderColor = LiteCyan,
            uncheckedThumbColor = LiteCard,
            uncheckedTrackColor = Color(0xFF888888),
            uncheckedBorderColor = Color.White
        )
    )
}

@Composable
private fun LiteRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, icon: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp)) { icon() }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp)
            Text(subtitle, color = LiteDim, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        LiteSwitch(checked, onChange)
    }
}

@Composable
fun ModeLiteCard(store: SettingsStore, onLiteChanged: (Boolean) -> Unit) {
    var lite by remember { mutableStateOf(store.isLiteOn()) }
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(LiteCard)) {
        LiteRow(
            title = "Mode Lite",
            subtitle = "Kurangi animasi dan efek",
            checked = lite,
            onChange = {
                lite = it
                store.setLiteOn(it)
                onLiteChanged(it)
            }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(LiteCyan)) {
                val w = size.width
                val h = size.height
                val bolt = Path().apply {
                    moveTo(w * 0.72f, h * 0.12f)
                    lineTo(w * 0.22f, h * 0.53f)
                    lineTo(w * 0.47f, h * 0.53f)
                    lineTo(w * 0.28f, h * 0.88f)
                    lineTo(w * 0.80f, h * 0.45f)
                    lineTo(w * 0.55f, h * 0.45f)
                    close()
                }
                drawPath(bolt, Color(0xFFF5B042))
            }
        }
        if (lite) {
            Box(Modifier.fillMaxWidth().padding(start = 70.dp, end = 14.dp).height(1.dp).background(Color.Black))
            LiteRow(
                title = "Komentar mode lite",
                subtitle = "Tanpa animasi dan background diam",
                checked = LiteMode.comment,
                onChange = {
                    LiteMode.comment = it
                    store.setLiteCommentOn(it)
                }
            ) {}
        }
    }
}

// Popup bawah. Nanti: berlaku saat aplikasi dibuka lagi.
@Composable
fun RestartSheet(on: Boolean, onLater: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onLater)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { onLater() } },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(LiteCard)
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.width(60.dp).height(8.dp).clip(CircleShape).background(Color(0xFFBDBDBD)))
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(modifier = Modifier.size(68.dp).clip(CircleShape).background(LiteCyan)) {
                val w = size.width
                drawArc(
                    color = Color(0xFF84939D),
                    startAngle = -160f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, w * 0.24f),
                    size = Size(w * 0.52f, w * 0.52f),
                    style = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
                )
                val head = Path().apply {
                    moveTo(w * 0.15f, w * 0.30f)
                    lineTo(w * 0.42f, w * 0.44f)
                    lineTo(w * 0.15f, w * 0.63f)
                    close()
                }
                drawPath(head, Color(0xFF5FB7D9))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Restart aplikasi", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mode Lite akan " + (if (on) "aktif" else "nonaktif") +
                    " setelah aplikasi dimulai ulang. Mulai ulang sekarang untuk menerapkannya?",
                color = Color(0xFFB0B0B0),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(BorderStroke(1.5.dp, Color(0xFFBDBDBD)), CircleShape)
                        .clickable(onClick = onLater)
                        .padding(horizontal = 26.dp, vertical = 12.dp)
                ) {
                    Text("Nanti", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF40E0CC))
                        .clickable {
                            context.startActivity(
                                Intent(context, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            )
                        }
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text("Restart sekarang", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
