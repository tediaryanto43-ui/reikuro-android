package id.my.reikuroanime.app

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

private val Gold = Color(0xFFFFC94D)
private val GoldDark = Color(0xFF3A2A00)
private val Green = Color(0xFF4ADE80)
private val Purple = Color(0xFFB45BD6)

@Serializable
data class ChatGiveaway(
    val id: Long = 0, val slots: Int = 0, val days: Int = 0, val claimed: Int = 0, val closed: Boolean = false,
)

@Serializable
data class ChatGiveawayMe(val days: Int = 0, val minDays: Int = 60, val active: Boolean = false)

@Serializable
data class ChatGiveawayBody(val slots: Int, val days: Int, val message: String? = null)

@Serializable
data class ChatClaimer(val publicId: Long = 0, val name: String = "Pengguna", val avatarUrl: String? = null)

@Serializable
data class ChatClaimers(val items: List<ChatClaimer> = emptyList())

@Composable
private fun GiftGlyph(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = Stroke(width = w * 0.09f)
        drawRoundRect(color, Offset(w * 0.08f, h * 0.3f), Size(w * 0.84f, h * 0.2f), CornerRadius(w * 0.05f), style = line)
        drawRect(color, Offset(w * 0.16f, h * 0.5f), Size(w * 0.68f, h * 0.42f), style = line)
        drawLine(color, Offset(w * 0.5f, h * 0.3f), Offset(w * 0.5f, h * 0.92f), w * 0.09f)
        drawCircle(color, w * 0.11f, Offset(w * 0.37f, h * 0.18f), style = line)
        drawCircle(color, w * 0.11f, Offset(w * 0.63f, h * 0.18f), style = line)
    }
}

@Composable
fun ChatGiftButton(onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        GiftGlyph(Gold, Modifier.size(24.dp))
    }
}

@Composable
private fun BigButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(CircleShape).background(if (enabled) Gold else Color(0x33FFFFFF))
            .clickable(enabled = enabled) { onClick() }.padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) GoldDark else BlueTheme.Ice, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ChatGiveawayCard(
    g: ChatGiveaway, mine: Boolean, diklaim: Boolean, busy: Boolean, onClaim: () -> Unit, onClaimers: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape).background(Color(0x40000000))
            .border(1.5.dp, Gold, shape).padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GiftGlyph(Gold, Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("GIVEAWAY PREMIUM", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("PREM untuk " + g.slots + " orang", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("" + g.days + " hari per orang", color = BlueTheme.Ice, fontSize = 11.sp)
            }
        }
        val part = if (g.slots > 0) (g.claimed.toFloat() / g.slots).coerceIn(0f, 1f) else 0f
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(Color(0x40FFFFFF))) {
            Box(Modifier.fillMaxWidth(part).fillMaxHeight().background(Gold))
        }
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("" + g.claimed + " dari " + g.slots + " diklaim, sisa " + (g.slots - g.claimed),
                color = BlueTheme.Ice, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("Lihat", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onClaimers() }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp))
        }
        val label = when {
            mine -> "GIVEAWAY-KAMU"
            diklaim -> "Sudah diklaim"
            g.claimed >= g.slots -> "Habis"
            g.closed -> "Berakhir"
            busy -> "Mengklaim..."
            else -> "Klaim Prem"
        }
        BigButton(label, label == "Klaim Prem", onClaim)
    }
}

@Composable
private fun StepButton(plus: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(Purple).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(16.dp)) {
            val t = size.width * 0.16f
            drawLine(Color.White, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), t)
            if (plus) drawLine(Color.White, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), t)
        }
    }
}

@Composable
private fun NumberRow(title: String, note: String, value: String, max: Int, onValue: (String) -> Unit) {
    val number = value.toIntOrNull() ?: 0
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().clip(shape).background(BlueTheme.Panel)
            .border(1.dp, BlueTheme.Electric.copy(alpha = 0.4f), shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Green, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(note, color = BlueTheme.Soft, fontSize = 11.sp)
        }
        StepButton(false) { onValue((number - 1).coerceIn(1, max).toString()) }
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                val digits = raw.filter { it in '0'..'9' }.take(3)
                onValue(if (digits.isEmpty()) "" else digits.toInt().coerceAtMost(max).toString())
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(BlueTheme.Cyan),
            modifier = Modifier.width(54.dp),
        )
        StepButton(true) { onValue((number + 1).coerceIn(1, max).toString()) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatGiveawaySheet(authGate: AuthGate, onDismiss: () -> Unit, onSent: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var me by remember { mutableStateOf<ChatGiveawayMe?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var slots by remember { mutableStateOf("1") }
    var days by remember { mutableStateOf("1") }
    var message by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        error = null
        try {
            me = authGate.call { token -> ChatApi.giveawayMe(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }

    val n = slots.toIntOrNull() ?: 0
    val d = days.toIntOrNull() ?: 0
    val info = me
    val reason = when {
        info == null -> null
        info.active -> "Giveaway kamu sebelumnya masih aktif."
        info.days < info.minDays -> "Sisa premium minimal " + info.minDays + " hari."
        n < 1 || d < 1 -> "Isi jumlah orang dan hari."
        n * d > info.days -> "Total hari melebihi sisa premium."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BlueTheme.BgAlt,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GiftGlyph(Gold, Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text("Bagi-bagi Prem", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Text("Kartu Giveaway muncul di Chat global. Minimal premium kamu sisa 60 hari",
                color = BlueTheme.Soft, fontSize = 13.sp)
            NumberRow("Jumlah orang", "Slot yang bisa di klaim (1-100)", slots, 100) { slots = it }
            NumberRow("Durasi prem", "Hari per orang (1-30)", days, 30) { days = it }
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BlueTheme.Panel).padding(14.dp)) {
                if (message.isEmpty()) Text("Pesan di chat (opsional)", color = BlueTheme.Soft, fontSize = 14.sp)
                BasicTextField(
                    value = message,
                    onValueChange = { if (it.length <= 200) message = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(BlueTheme.Cyan),
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val summary = if (info == null) error ?: "Memuat..."
                else "Sisa premium: " + info.days + " hari. Dipotong: " + (n * d) + " hari."
            Text(summary, color = BlueTheme.Ice, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            if (error != null) Text("Coba lagi", color = BlueTheme.Cyan, fontSize = 13.sp,
                modifier = Modifier.clickable { reload += 1 }.padding(vertical = 8.dp))
            if (reason != null) Text(reason, color = Color(0xFFFF8A80), fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            BigButton(if (busy) "Membagikan..." else "BAGIKAN GIVEAWAY", info != null && reason == null && !busy) { confirm = true }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = BlueTheme.Panel,
            title = { Text("Bagikan giveaway?", color = Color.White) },
            text = {
                Text("" + n + " orang x " + d + " hari = " + (n * d) + " hari. Sisa premium langsung dipotong.", color = BlueTheme.Ice)
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    if (!busy) {
                        busy = true
                        scope.launch {
                            try {
                                authGate.call { token -> ChatApi.giveawayCreate(token, ChatGiveawayBody(n, d, message.trim().ifEmpty { null })) }
                                onSent()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(context, pesanGalat(e), Toast.LENGTH_SHORT).show()
                                reload += 1
                            }
                            busy = false
                        }
                    }
                }) { Text("Bagikan", color = Gold) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal", color = BlueTheme.Ice) } },
        )
    }
}

@Composable
fun ChatClaimersDialog(authGate: AuthGate, id: Long, onDismiss: () -> Unit) {
    var items by remember { mutableStateOf<List<ChatClaimer>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id) {
        try {
            items = authGate.call { token -> ChatApi.claimers(token, id) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BlueTheme.Panel,
        title = { Text("Sudah klaim", color = Color.White) },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                val list = items
                if (list == null) Text(error ?: "Memuat...", color = BlueTheme.Ice)
                else if (list.isEmpty()) Text("Belum ada yang klaim.", color = BlueTheme.Ice)
                else list.forEach { c ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        RemoteImage(c.avatarUrl, Modifier.size(32.dp).clip(CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text(c.name, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup", color = Gold) } },
    )
}
