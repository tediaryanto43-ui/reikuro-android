package id.my.reikuroanime.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
fun ChatActionMenu(
    m: ChatMessage, mine: Boolean, emojis: List<String>, onDismiss: () -> Unit, onReact: (String) -> Unit,
    onReply: () -> Unit, onForward: () -> Unit, onCopy: () -> Unit, onSelect: () -> Unit, onReport: () -> Unit,
) {
    var more by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel {
                val list = if (more) emojis else emojis.take(6)
                list.chunked(6).forEachIndexed { index, row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        row.forEach { e ->
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(50))
                                .background(if (m.myReaction == e) BlueTheme.Electric else Color.Transparent)
                                .clickable { onReact(e) }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(e, fontSize = 22.sp)
                            }
                        }
                        if (index == 0 && !more) {
                            Text("+", color = Color.White, fontSize = 24.sp,
                                modifier = Modifier.clickable { more = true }.padding(10.dp))
                        }
                    }
                }
            }
            Panel {
                Text(m.author.displayName, color = BlueTheme.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 18.dp, top = 10.dp))
                Text(m.body, color = Color.White, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 10.dp))
            }
            Panel {
                Item("Balas", onClick = onReply)
                Item("Teruskan", onClick = onForward)
                Item("Salin", onClick = onCopy)
                Item("Pilih banyak", onClick = onSelect)
                if (!mine) Item("Laporkan", Color(0xFFFF6B6B), onReport)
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
fun ChatSelectBar(count: Int, onCopy: () -> Unit, onForward: () -> Unit, onCancel: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(BlueTheme.Royal).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(count.toString() + " dipilih", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        listOf("Salin" to onCopy, "Teruskan" to onForward, "Batal" to onCancel).forEach { (label, action) ->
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
