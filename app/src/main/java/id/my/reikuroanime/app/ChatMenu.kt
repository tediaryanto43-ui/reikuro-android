package id.my.reikuroanime.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

fun chatCopy(context: Context, text: String) {
    val board = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    board.setPrimaryClip(ClipData.newPlainText("Chat", text))
}

fun chatShare(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Teruskan"))
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BlueTheme.Panel)
            .border(1.dp, BlueTheme.Electric.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
        content = content,
    )
}

@Composable
private fun Item(text: String, color: Color = Color.White, onClick: () -> Unit) {
    Text(text, color = color, fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 13.dp))
}

@Composable
fun ChatReactions(m: ChatMessage, onReact: (String) -> Unit) {
    if (m.deleted || m.reactions.isEmpty()) return
    Row(Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState())) {
        m.reactions.forEach { (e, n) ->
            Text(e + " " + n, color = Color.White, fontSize = 12.sp,
                modifier = Modifier.padding(end = 4.dp).clip(RoundedCornerShape(50))
                    .background(if (m.myReaction == e) BlueTheme.Electric else BlueTheme.Deep)
                    .clickable { onReact(e) }.padding(horizontal = 8.dp, vertical = 3.dp))
        }
    }
}

@Composable
private fun MenuRow(text: String, icon: String, color: Color = Color.White, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(icon, color = color, fontSize = 17.sp)
    }
}

@Composable
fun ChatActionMenu(
    m: ChatMessage, mine: Boolean, emojis: List<String>, onDismiss: () -> Unit, onReact: (String) -> Unit,
    onReply: () -> Unit, onForward: () -> Unit, onCopy: () -> Unit, onSelect: () -> Unit, onReport: () -> Unit,
    onModerate: (() -> Unit)? = null, onDelete: () -> Unit,
) {
    var more by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { open = true }
    val grow by animateFloatAsState(if (open) 1f else 0f, label = "menu")
    val side = if (mine) Alignment.End else Alignment.Start
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).graphicsLayer {
                alpha = grow
                scaleX = 0.92f + 0.08f * grow
                scaleY = 0.92f + 0.08f * grow
            },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Panel {
                val list = if (more) emojis else emojis.take(6)
                list.chunked(6).forEachIndexed { index, row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        row.forEach { e ->
                            Box(Modifier.weight(1f).clip(CircleShape)
                                .background(if (m.myReaction == e) BlueTheme.Electric else Color.Transparent)
                                .clickable { onReact(e) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(e, fontSize = 22.sp)
                            }
                        }
                        if (index == 0 && !more) {
                            Text("+", color = Color.White, fontSize = 22.sp,
                                modifier = Modifier.clip(CircleShape).background(BlueTheme.Deep)
                                    .clickable { more = true }.padding(horizontal = 11.dp, vertical = 3.dp))
                        }
                    }
                }
            }
            Column(Modifier.align(side).widthIn(max = 260.dp).clip(RoundedCornerShape(18.dp))
                .background(if (mine) BlueTheme.Royal else BlueTheme.Panel).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(if (mine) "Kamu" else m.author.displayName, color = BlueTheme.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(m.body, color = Color.White, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.align(side).fillMaxWidth(0.82f)) {
                Panel {
                    MenuRow("Balas", "↩", onClick = onReply)
                    MenuRow("Teruskan", "↪", onClick = onForward)
                    MenuRow("Salin", "⧉", onClick = onCopy)
                    MenuRow("Pilih banyak", "✓", onClick = onSelect)
                    if (onModerate != null) MenuRow("Moderasi", "⚙", BlueTheme.Cyan, onModerate)
                    if (mine) MenuRow("Hapus", "🗑", Color(0xFFFF6B6B), onDelete)
                    else MenuRow("Laporkan", "⚑", Color(0xFFFF6B6B), onReport)
                }
            }
        }
    }
}

@Composable
fun ChatReactionSheet(
    m: ChatMessage, emojis: List<String>, load: suspend () -> List<ChatReactor>,
    onReact: (String) -> Unit, onDismiss: () -> Unit,
) {
    var people by remember { mutableStateOf<List<ChatReactor>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(m.reactions, m.myReaction) {
        try {
            people = load()
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }
    @Composable
    fun chip(text: String, active: Boolean, onClick: () -> Unit) {
        Text(text, color = Color.White, fontSize = 15.sp,
            modifier = Modifier.padding(end = 8.dp).clip(CircleShape)
                .background(if (active) BlueTheme.Electric else BlueTheme.Deep)
                .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(BlueTheme.Panel).clickable {}.padding(18.dp)) {
                Text(m.reactions.values.sum().toString() + " reaksi", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.padding(vertical = 12.dp).horizontalScroll(rememberScrollState())) {
                    chip("☺+", adding) { adding = !adding }
                    m.reactions.forEach { (e, n) -> chip(e + " " + n, filter == e) { filter = if (filter == e) null else e } }
                }
                if (adding) Row(Modifier.padding(bottom = 10.dp).horizontalScroll(rememberScrollState())) {
                    emojis.forEach { e -> chip(e, m.myReaction == e) { adding = false; if (m.myReaction != e) onReact(e) } }
                }
                Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    val list = people
                    if (list == null) Text(error ?: "Memuat...", color = BlueTheme.Soft)
                    else list.filter { filter == null || it.emoji == filter }.forEach { p ->
                        Row(Modifier.fillMaxWidth().clickable(enabled = p.mine) { onReact(p.emoji) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RemoteImage(p.avatarUrl, Modifier.size(38.dp).clip(CircleShape))
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(if (p.mine) "Anda" else p.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                if (p.mine) Text("Ketuk untuk menghapus", color = BlueTheme.Soft, fontSize = 12.sp)
                            }
                            Text(p.emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatReportDialog(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Laporkan pesan", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(18.dp))
            listOf("Kata kasar", "Spam", "Pelecehan atau SARA", "Konten tidak pantas", "Lainnya")
                .forEach { reason -> Item(reason) { onSend(reason) } }
            Item("Batal", BlueTheme.Soft, onDismiss)
        }
    }
}

@Composable
fun ChatSelectBar(count: Int, onCopy: () -> Unit, onForward: () -> Unit, onCancel: () -> Unit, onDelete: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(BlueTheme.Royal).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(count.toString() + " dipilih", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        listOfNotNull("Salin" to onCopy, "Teruskan" to onForward, onDelete?.let { "Hapus" to it }, "Batal" to onCancel).forEach { (label, action) ->
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { action() }.padding(horizontal = 10.dp, vertical = 12.dp))
        }
    }
}

@Composable
fun ChatPinBar(m: ChatMessage, onClick: () -> Unit) {
    Text("📌 " + m.author.displayName + ": " + if (m.deleted) "Pesan dihapus moderator" else m.body,
        color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().background(BlueTheme.Panel).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp))
}

// Moderasi Developer. Izin tetap dicek server.
class ChatModStep(
    val title: String, val hint: String = "", val min: Int = 0, val max: Int = 0,
    val timeout: Boolean = false, val run: (String, Int) -> Unit,
)

@Serializable
data class ChatSanctionRow(val kind: String = "", val until_at: String? = null, val reason: String? = null,
    val created_at: String = "", val lifted_at: String? = null)

@Serializable
data class ChatLogRow(val action: String = "", val reason: String? = null, val evidence: String? = null, val created_at: String = "")

@Serializable
data class ChatHistory(val sanctions: List<ChatSanctionRow> = emptyList(), val logs: List<ChatLogRow> = emptyList())

private const val REASON = "Alasan (minimal 3 huruf)"

fun chatDeleteStep(ids: List<Long>, send: (String, JsonObject) -> Unit) =
    ChatModStep("Hapus " + ids.size + " pesan?", REASON, 3, 200) { text, _ ->
        send("delete", buildJsonObject {
            putJsonArray("ids") { ids.take(100).forEach { add(JsonPrimitive(it)) } }
            put("reason", text)
        })
    }

fun chatAnnounceStep(send: (String, JsonObject) -> Unit) =
    ChatModStep("Kirim pengumuman", "Isi pengumuman", 1, 500) { text, _ ->
        send("announce", buildJsonObject { put("body", text) })
    }

fun chatLiftStep(publicId: Long, kind: String, send: (String, JsonObject) -> Unit) =
    ChatModStep(if (kind == "ban") "Buka ban pengguna ini?" else "Buka mute/timeout pengguna ini?") { _, _ ->
        send("lift", buildJsonObject { put("publicId", publicId); put("kind", kind) })
    }

@Composable
fun ChatModMenu(
    m: ChatMessage, pinned: Boolean, onDismiss: () -> Unit, send: (String, JsonObject) -> Unit,
    onStep: (ChatModStep) -> Unit, onHistory: (Long) -> Unit,
) {
    val who = m.author.publicId
    val name = m.author.displayName
    fun sanction(title: String, kind: String, timeout: Boolean) =
        onStep(ChatModStep(title + " " + name + "?", REASON, 3, 200, timeout) { text, minutes ->
            send("sanction", buildJsonObject {
                put("publicId", who); put("kind", kind); put("reason", text)
                if (timeout) put("minutes", minutes)
            })
        })
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Moderasi: " + name, color = BlueTheme.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(18.dp))
            if (pinned) Item("Lepas pin") { onStep(ChatModStep("Lepas pin pesan ini?") { _, _ -> send("unpin", buildJsonObject {}) }) }
            else Item("Pin pesan") {
                onStep(ChatModStep("Pin pesan ini?", REASON, 3, 200) { text, _ ->
                    send("pin", buildJsonObject { put("messageId", m.id); put("reason", text) })
                })
            }
            Item("Hapus pesan") { onStep(chatDeleteStep(listOf(m.id), send)) }
            Item("Hapus semua pesan pengguna") {
                onStep(ChatModStep("Hapus semua pesan " + name + "?", REASON, 3, 200) { text, _ ->
                    send("delete-user", buildJsonObject { put("publicId", who); put("reason", text) })
                })
            }
            if (!m.author.developer) {
                Item("Mute") { sanction("Mute", "mute", false) }
                Item("Timeout") { sanction("Timeout", "mute", true) }
                Item("Ban dari chat", Color(0xFFFF6B6B)) { sanction("Ban", "ban", false) }
            }
            Item("Riwayat dan buka sanksi") { onHistory(who) }
        }
    }
}

@Composable
fun ChatInputDialog(step: ChatModStep, onDismiss: () -> Unit) {
    var text by remember(step) { mutableStateOf("") }
    var minutes by remember(step) { mutableIntStateOf(10) }
    val ready = text.trim().length >= step.min
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(step.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (step.timeout) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("10 mnt" to 10, "1 jam" to 60, "24 jam" to 1440, "7 hari" to 10080).forEach { (label, value) ->
                        Text(label, color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(50))
                                .background(if (minutes == value) BlueTheme.Electric else BlueTheme.Deep)
                                .clickable { minutes = value }.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                if (step.max > 0) {
                    Text(step.hint, color = BlueTheme.Soft, fontSize = 12.sp)
                    BasicTextField(
                        value = text, onValueChange = { if (it.length <= step.max) text = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(BlueTheme.Cyan),
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(BlueTheme.Deep).padding(12.dp),
                    )
                }
                Row(Modifier.align(Alignment.End)) {
                    Text("Batal", color = BlueTheme.Soft, modifier = Modifier.clickable { onDismiss() }.padding(10.dp))
                    Text("Lanjut", color = if (ready) BlueTheme.Cyan else BlueTheme.Soft.copy(alpha = 0.4f), fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(enabled = ready) { onDismiss(); step.run(text.trim(), minutes) }.padding(10.dp))
                }
            }
        }
    }
}

private fun chatDate(iso: String): String = try {
    val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    input.timeZone = TimeZone.getTimeZone("UTC")
    SimpleDateFormat("dd/MM HH:mm", Locale.US).format(input.parse(iso.take(19))!!)
} catch (e: Exception) {
    ""
}

@Composable
fun ChatHistoryDialog(load: suspend () -> ChatHistory, onLift: (String) -> Unit, onDismiss: () -> Unit) {
    var data by remember { mutableStateOf<ChatHistory?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            data = load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Riwayat pelanggaran", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                val h = data
                if (h == null) Text(error ?: "Memuat...", color = BlueTheme.Soft)
                else {
                    if (h.sanctions.isEmpty() && h.logs.isEmpty()) Text("Belum ada riwayat.", color = BlueTheme.Soft)
                    h.sanctions.forEach { s ->
                        val state = if (s.lifted_at != null) "dibuka" else s.until_at?.let { "sampai " + chatDate(it) } ?: "tanpa batas"
                        Text(chatDate(s.created_at) + " · " + s.kind + " (" + state + ")\n" + (s.reason ?: "-"), color = BlueTheme.Ice, fontSize = 13.sp)
                    }
                    h.logs.forEach { l ->
                        Text(chatDate(l.created_at) + " · " + l.action + " · " + (l.reason ?: "-") +
                            (l.evidence?.let { "\n“" + it.take(100) + "”" } ?: ""), color = BlueTheme.Soft, fontSize = 12.sp)
                    }
                }
            }
            Item("Buka mute / timeout") { onLift("mute") }
            Item("Buka ban") { onLift("ban") }
            Item("Tutup", BlueTheme.Soft, onDismiss)
        }
    }
}
