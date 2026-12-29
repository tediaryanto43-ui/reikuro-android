package id.my.reikuroanime.app

import android.view.View
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MsgItem(val id: String = "", val mine: Boolean = false, val body: String = "", val createdAt: String = "")

@Serializable
data class MsgPage(val canSend: Boolean = false, val items: List<MsgItem> = emptyList())

@Serializable
data class MsgChat(val publicId: Int = 0, val displayName: String = "Pengguna", val avatarUrl: String? = null, val lastBody: String = "", val lastMine: Boolean = false, val lastAt: String = "", val unread: Int = 0)

@Serializable
data class MsgInbox(val items: List<MsgChat> = emptyList())

@Serializable
data class MsgSend(val body: String)

private object MsgApi {
    private const val BASE = "https://api.reikuroanime.my.id"
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private fun check(code: Int) {
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 403) throw ApiException("Hanya bisa berkirim pesan jika saling mengikuti.", code)
        if (code == 404) throw ApiException("Pengguna tidak ditemukan.", code)
        if (code == 429) throw ApiException("Terlalu cepat. Tunggu sebentar.", code)
        if (code !in 200..299) throw ApiException("Gagal (kode " + code + ").", code)
    }

    suspend fun messages(token: String, publicId: Int): MsgPage {
        val response = client.get(BASE + "/users/" + publicId + "/messages") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
        return response.body<MsgPage>()
    }

    suspend fun inbox(token: String): MsgInbox {
        val response = client.get(BASE + "/me/conversations") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
        return response.body<MsgInbox>()
    }

    suspend fun send(token: String, publicId: Int, text: String) {
        val response = client.post(BASE + "/users/" + publicId + "/messages") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(MsgSend(text))
        }
        check(response.status.value)
    }
}

private fun msgTime(iso: String): String = try {
    val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    input.timeZone = TimeZone.getTimeZone("UTC")
    SimpleDateFormat("dd/MM HH:mm", Locale.US).format(input.parse(iso.take(19))!!)
} catch (e: Exception) {
    ""
}

@Composable
private fun MsgFrame(title: String, onClose: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(modifier = Modifier.fillMaxWidth().background(BlueTheme.Panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Kembali", color = BlueTheme.Cyan, fontSize = 14.sp, modifier = Modifier.clickable { onClose() })
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            content()
        }
    }
}

@Composable
fun ChatDialog(authGate: AuthGate, publicId: Int, name: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<MsgPage?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    MsgFrame(name, onClose) {
        val view = LocalView.current
        // Muat ulang tiap 5 detik, hanya saat layar terlihat.
        LaunchedEffect(refresh) {
            while (true) {
                if (page == null || view.windowVisibility == View.VISIBLE) {
                    try {
                        page = authGate.call { token -> MsgApi.messages(token, publicId) }
                        error = null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = (e as? ApiException)?.message ?: "Gagal. Periksa internet."
                    }
                }
                delay(5000)
            }
        }
        val items = page?.items ?: emptyList()
        val listState = rememberLazyListState()
        LaunchedEffect(items.lastOrNull()?.id) {
            if (items.isNotEmpty()) listState.scrollToItem(items.size - 1)
        }
        LazyColumn(overscrollEffect = rememberElasticOverscroll(), state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { m ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Column(modifier = Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(16.dp)).background(if (m.mine) BlueTheme.Royal else BlueTheme.Panel).padding(10.dp)) {
                        Text(m.body, color = Color.White, fontSize = 15.sp)
                        Text(msgTime(m.createdAt), color = BlueTheme.Ice, fontSize = 10.sp)
                    }
                }
            }
        }
        val note = error ?: if (page == null) "Memuat..." else if (items.isEmpty()) "Belum ada pesan." else null
        note?.let { Text(it, color = BlueTheme.Soft, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) }
        if (page?.canSend == true) {
            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(BlueTheme.Cyan),
                    maxLines = 4,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(BlueTheme.Panel).padding(14.dp)
                )
                Text("Kirim", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (text.isBlank() || sending) BlueTheme.Deep else BlueTheme.Electric)
                        .clickable(enabled = text.isNotBlank() && !sending) {
                            sending = true
                            val message = text.trim()
                            scope.launch {
                                try {
                                    authGate.call { token -> MsgApi.send(token, publicId, message) }
                                    text = ""
                                    refresh += 1
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Toast.makeText(context, (e as? ApiException)?.message ?: "Gagal. Periksa internet.", Toast.LENGTH_SHORT).show()
                                }
                                sending = false
                            }
                        }.padding(horizontal = 18.dp, vertical = 12.dp))
            }
        } else if (page != null) {
            Text("Pesan hanya bisa dikirim jika saling mengikuti.", color = BlueTheme.Ice, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().background(BlueTheme.Panel).padding(14.dp))
        }
    }
}

@Composable
fun InboxDialog(authGate: AuthGate, onClose: () -> Unit) {
    var list by remember { mutableStateOf<List<MsgChat>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<MsgChat?>(null) }

    LaunchedEffect(open) {
        if (open == null) {
            try {
                list = authGate.call { token -> MsgApi.inbox(token) }.items
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = (e as? ApiException)?.message ?: "Gagal. Periksa internet."
            }
        }
    }

    MsgFrame("Pesan", onClose) {
        val chats = list
        val note = error ?: if (chats == null) "Memuat..." else if (chats.isEmpty()) "Belum ada percakapan. Buka profil teman yang saling mengikuti, lalu tekan tombol kirim." else null
        note?.let { Text(it, color = BlueTheme.Soft, fontSize = 14.sp, modifier = Modifier.padding(16.dp)) }
        LazyColumn(overscrollEffect = rememberElasticOverscroll(), modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(chats ?: emptyList(), key = { it.publicId }) { c ->
                Row(modifier = Modifier.fillMaxWidth().clickable { open = c }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RemoteImage(url = c.avatarUrl, modifier = Modifier.size(46.dp).clip(CircleShape))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.displayName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text((if (c.lastMine) "Anda: " else "") + c.lastBody, color = BlueTheme.Soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (c.unread > 0) {
                        Text(c.unread.toString(), color = Color.White, fontSize = 12.sp, modifier = Modifier.clip(CircleShape).background(BlueTheme.Electric).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
    open?.let { c -> ChatDialog(authGate, c.publicId, c.displayName, onClose = { open = null }) }
}
