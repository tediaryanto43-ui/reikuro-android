package id.my.reikuroanime.app

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.activity.compose.BackHandler
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.http.HttpMethod
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MsgReply(val id: String = "", val body: String = "", val mine: Boolean = false)

@Serializable
data class MsgItem(val id: String = "", val mine: Boolean = false, val body: String = "", val createdAt: String = "", val status: String = "sent", val reply: MsgReply? = null, val replyMissing: Boolean = false, val reactions: Map<String, Int> = emptyMap(), val myReaction: String? = null, val media: MsgMedia? = null)

@Serializable
data class MsgPartner(val avatarUrl: String? = null, val premium: Boolean = false, val online: Boolean? = null, val lastSeenAt: String? = null)

@Serializable
data class MsgPage(val canSend: Boolean = false, val items: List<MsgItem> = emptyList(), val partner: MsgPartner = MsgPartner(), val typing: Boolean = false, val emojis: List<String> = emptyList(), val hasMore: Boolean = false, val muted: Boolean = false, val blocked: Boolean = false)

@Serializable
data class MsgChat(val publicId: Int = 0, val displayName: String = "Pengguna", val avatarUrl: String? = null, val lastBody: String = "", val lastMine: Boolean = false, val lastAt: String = "", val unread: Int = 0)

@Serializable
data class MsgInbox(val items: List<MsgChat> = emptyList())

@Serializable
data class MsgSend(val body: String, val replyTo: String? = null, val clientId: String? = null)

@Serializable
data class MsgReact(val emoji: String?)

@Serializable
data class MsgFound(val items: List<MsgItem> = emptyList())

@Serializable
data class MsgNote(val note: String)

// Pesan yang sedang dikirim atau gagal, belum ada di server.
private data class MsgPending(val clientId: String, val body: String, val reply: MsgReply?, val createdAt: Date, val failed: Boolean = false)

private object MsgApi {
    private const val BASE = "https://api.reikuroanime.my.id"
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private fun check(code: Int) {
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 403) throw ApiException("Hanya bisa berkirim pesan jika saling mengikuti.", code)
        if (code == 404) throw ApiException("Tidak ditemukan.", code)
        if (code == 429) throw ApiException("Terlalu cepat. Tunggu sebentar.", code)
        if (code !in 200..299) throw ApiException("Gagal (kode " + code + ").", code)
    }

    private fun user(publicId: Int) = BASE + "/users/" + publicId

    suspend fun messages(token: String, publicId: Int, limit: Int): MsgPage {
        val response = client.get(user(publicId) + "/messages?limit=" + limit) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
        return response.body<MsgPage>()
    }

    suspend fun inbox(token: String, path: String = "/me/conversations"): MsgInbox {
        val response = client.get(BASE + path) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
        return response.body<MsgInbox>()
    }

    suspend fun send(token: String, publicId: Int, message: MsgSend) {
        val response = client.post(user(publicId) + "/messages") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(message)
        }
        check(response.status.value)
    }

    suspend fun action(token: String, publicId: Int, verb: HttpMethod, path: String) {
        val response = client.request(user(publicId) + path) {
            method = verb
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
    }

    suspend fun search(token: String, publicId: Int, q: String): MsgFound {
        val response = client.get(user(publicId) + "/messages/search") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            parameter("q", q)
        }
        check(response.status.value)
        return response.body<MsgFound>()
    }

    suspend fun report(token: String, publicId: Int, id: String, note: String) {
        val response = client.post(user(publicId) + "/messages/" + id + "/report") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(MsgNote(note))
        }
        if (response.status.value == 409) throw ApiException("Pesan ini sudah dilaporkan.", 409)
        check(response.status.value)
    }

    suspend fun typing(token: String, publicId: Int) {
        val response = client.post(user(publicId) + "/typing") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
    }

    suspend fun react(token: String, publicId: Int, id: String, emoji: String?) {
        val response = client.put(user(publicId) + "/messages/" + id + "/reaction") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(MsgReact(emoji))
        }
        check(response.status.value)
    }

    suspend fun remove(token: String, publicId: Int, id: String, forAll: Boolean) {
        val response = client.delete(user(publicId) + "/messages/" + id + "?for=" + (if (forAll) "all" else "me")) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
    }
}

private fun msgError(e: Exception): String = (e as? ApiException)?.message ?: "Gagal. Periksa internet."

private fun msgDate(iso: String): Date? = try {
    val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    input.timeZone = TimeZone.getTimeZone("UTC")
    input.parse(iso.take(19))
} catch (e: Exception) {
    null
}

private fun msgClock(date: Date?): String = if (date == null) "" else SimpleDateFormat("HH:mm", Locale.US).format(date)

private fun msgDayKey(date: Date?): String = if (date == null) "" else SimpleDateFormat("yyyyMMdd", Locale.US).format(date)

private fun msgDayLabel(date: Date?): String {
    if (date == null) return ""
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time
    return when (msgDayKey(date)) {
        msgDayKey(Date()) -> "Hari ini"
        msgDayKey(yesterday) -> "Kemarin"
        else -> SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(date)
    }
}

private fun msgStatusLine(page: MsgPage?): String? {
    if (page == null) return null
    if (page.typing) return "sedang mengetik..."
    if (page.partner.online == true) return "Online"
    val seen = page.partner.lastSeenAt?.let { msgDate(it) } ?: return if (page.partner.online == false) "Offline" else null
    return "Terakhir aktif " + msgDayLabel(seen).replace("Hari ini", "hari ini").replace("Kemarin", "kemarin") + " " + msgClock(seen)
}

// Satu kelompok: pengirim sama, hari sama, jarak kurang dari 5 menit.
private fun msgSameGroup(a: MsgItem?, b: MsgItem?): Boolean {
    if (a == null || b == null || a.mine != b.mine) return false
    val first = msgDate(a.createdAt) ?: return false
    val second = msgDate(b.createdAt) ?: return false
    return msgDayKey(first) == msgDayKey(second) && abs(second.time - first.time) < 5 * 60 * 1000
}

@Composable
private fun MsgBackIcon(onClick: () -> Unit) {
    Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val stroke = 2.2.dp.toPx()
            drawLine(BlueTheme.Ice, Offset(w * 0.1f, w * 0.5f), Offset(w * 0.9f, w * 0.5f), stroke, StrokeCap.Round)
            drawLine(BlueTheme.Ice, Offset(w * 0.1f, w * 0.5f), Offset(w * 0.45f, w * 0.15f), stroke, StrokeCap.Round)
            drawLine(BlueTheme.Ice, Offset(w * 0.1f, w * 0.5f), Offset(w * 0.45f, w * 0.85f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun MsgPremiumBadge() {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val stroke = 2.dp.toPx()
        drawCircle(BlueTheme.Electric)
        drawLine(Color.White, Offset(w * 0.27f, w * 0.52f), Offset(w * 0.44f, w * 0.68f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.44f, w * 0.68f), Offset(w * 0.74f, w * 0.35f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun MsgMenuIcon(type: Int) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val t = 1.8.dp.toPx()
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(BlueTheme.Cyan, Offset(w * x1, w * y1), Offset(w * x2, w * y2), t, StrokeCap.Round)
        fun ring(x: Float, y: Float, r: Float) = drawCircle(BlueTheme.Cyan, w * r, Offset(w * x, w * y), style = Stroke(t))
        when (type) {
            0 -> { ring(0.5f, 0.3f, 0.2f); line(0.15f, 0.9f, 0.3f, 0.65f); line(0.3f, 0.65f, 0.7f, 0.65f); line(0.7f, 0.65f, 0.85f, 0.9f) }
            1 -> { ring(0.42f, 0.42f, 0.3f); line(0.65f, 0.65f, 0.9f, 0.9f) }
            2 -> { line(0.25f, 0.7f, 0.35f, 0.25f); line(0.35f, 0.25f, 0.65f, 0.25f); line(0.65f, 0.25f, 0.75f, 0.7f); line(0.15f, 0.7f, 0.85f, 0.7f); line(0.1f, 0.1f, 0.9f, 0.9f) }
            3 -> { ring(0.5f, 0.5f, 0.42f); line(0.2f, 0.2f, 0.8f, 0.8f) }
            4 -> { line(0.2f, 0.1f, 0.2f, 0.9f); line(0.2f, 0.15f, 0.85f, 0.3f); line(0.85f, 0.3f, 0.2f, 0.55f) }
            else -> { line(0.15f, 0.25f, 0.85f, 0.25f); line(0.4f, 0.1f, 0.6f, 0.1f); line(0.25f, 0.25f, 0.32f, 0.9f); line(0.32f, 0.9f, 0.68f, 0.9f); line(0.68f, 0.9f, 0.75f, 0.25f) }
        }
    }
}

@Composable
private fun MsgMenu(muted: Boolean, blocked: Boolean, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val w = size.width
                val r = 2.dp.toPx()
                drawCircle(BlueTheme.Ice, r, Offset(w * 0.5f, w * 0.15f))
                drawCircle(BlueTheme.Ice, r, Offset(w * 0.5f, w * 0.5f))
                drawCircle(BlueTheme.Ice, r, Offset(w * 0.5f, w * 0.85f))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = BlueTheme.Panel) {
            val labels = listOf(
                "Lihat profil", "Cari pesan", if (muted) "Bunyikan" else "Bisukan",
                if (blocked) "Buka blokir" else "Blokir", "Laporkan", "Hapus percakapan"
            )
            labels.forEachIndexed { i, label ->
                DropdownMenuItem(
                    text = { Text(label, color = BlueTheme.Ice, fontSize = 14.sp) },
                    leadingIcon = { MsgMenuIcon(i) },
                    onClick = {
                        open = false
                        onPick(i)
                    }
                )
            }
        }
    }
}

@Composable
private fun MsgSearch(authGate: AuthGate, publicId: Int, onPick: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<MsgItem>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        found = null
        error = null
        if (query.isBlank()) return@LaunchedEffect
        delay(600)
        try {
            found = authGate.call { token -> MsgApi.search(token, publicId, query.trim()) }.items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = msgError(e)
        }
    }
    MsgSheet(onClose) {
        BasicTextField(
            value = query,
            onValueChange = { if (it.length <= 50) query = it },
            singleLine = true,
            textStyle = TextStyle(color = BlueTheme.Ice, fontSize = 15.sp),
            cursorBrush = SolidColor(BlueTheme.Cyan),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(BlueTheme.Bg).padding(horizontal = 16.dp, vertical = 13.dp),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) Text("Cari pesan", color = BlueTheme.Soft, fontSize = 15.sp)
                    field()
                }
            }
        )
        val list = found
        val note = error ?: if (query.isBlank()) null else if (list == null) "Mencari..." else if (list.isEmpty()) "Tidak ditemukan." else null
        note?.let { Text(it, color = BlueTheme.Soft, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
            items(list ?: emptyList(), key = { it.id }) { m ->
                val date = msgDate(m.createdAt)
                MsgAction((if (m.mine) "Anda: " else "") + m.body + "\n" + msgDayLabel(date) + " " + msgClock(date)) { onPick(m.id) }
            }
        }
    }
}

@Composable
private fun MsgSendButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(if (enabled) BlueTheme.Electric else BlueTheme.Deep).clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val plane = Path().apply {
                moveTo(w * 0.08f, w * 0.12f)
                lineTo(w * 0.96f, w * 0.5f)
                lineTo(w * 0.08f, w * 0.88f)
                lineTo(w * 0.24f, w * 0.5f)
                close()
            }
            drawPath(plane, Color.White)
            drawLine(BlueTheme.Electric, Offset(w * 0.24f, w * 0.5f), Offset(w * 0.55f, w * 0.5f), 1.6.dp.toPx(), StrokeCap.Round)
        }
    }
}

// Jam = mengirim, 1 centang = terkirim, 2 centang = diterima, 2 centang cyan = dibaca, tanda seru = gagal.
@Composable
private fun MsgStatusIcon(status: String) {
    Canvas(modifier = Modifier.width(18.dp).height(12.dp)) {
        val u = size.height
        val stroke = 1.5.dp.toPx()
        when (status) {
            "sending" -> {
                val c = Offset(u * 0.75f, u * 0.5f)
                drawCircle(BlueTheme.Ice, u * 0.45f, c, style = Stroke(stroke))
                drawLine(BlueTheme.Ice, c, Offset(c.x, u * 0.24f), stroke, StrokeCap.Round)
                drawLine(BlueTheme.Ice, c, Offset(c.x + u * 0.2f, c.y), stroke, StrokeCap.Round)
            }
            "failed" -> {
                drawCircle(Color(0xFFFF6B6B), u * 0.5f, Offset(u * 0.75f, u * 0.5f))
                drawLine(Color.White, Offset(u * 0.75f, u * 0.22f), Offset(u * 0.75f, u * 0.56f), stroke, StrokeCap.Round)
                drawCircle(Color.White, stroke * 0.6f, Offset(u * 0.75f, u * 0.78f))
            }
            else -> {
                val color = if (status == "read") BlueTheme.Cyan else BlueTheme.Ice
                drawLine(color, Offset(u * 0.05f, u * 0.55f), Offset(u * 0.38f, u * 0.86f), stroke, StrokeCap.Round)
                drawLine(color, Offset(u * 0.38f, u * 0.86f), Offset(u * 0.95f, u * 0.18f), stroke, StrokeCap.Round)
                if (status != "sent") {
                    drawLine(color, Offset(u * 0.72f, u * 0.75f), Offset(u * 0.84f, u * 0.86f), stroke, StrokeCap.Round)
                    drawLine(color, Offset(u * 0.84f, u * 0.86f), Offset(u * 1.42f, u * 0.18f), stroke, StrokeCap.Round)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MsgBubble(
    authGate: AuthGate,
    m: MsgItem,
    partnerName: String,
    joinsPrevious: Boolean,
    joinsNext: Boolean,
    highlighted: Boolean,
    canReply: Boolean,
    onReply: () -> Unit,
    onLongPress: () -> Unit,
    onQuote: (String) -> Unit,
    onReaction: (String) -> Unit,
    onRetry: () -> Unit,
    quotedMedia: MsgMedia? = null
) {
    val big = 18.dp
    val small = 5.dp
    val shape = if (m.mine) {
        RoundedCornerShape(topStart = big, topEnd = if (joinsPrevious) small else big, bottomEnd = if (joinsNext) small else big, bottomStart = big)
    } else {
        RoundedCornerShape(topStart = if (joinsPrevious) small else big, topEnd = big, bottomEnd = big, bottomStart = if (joinsNext) small else big)
    }
    val fill = if (m.mine) {
        Modifier.background(Brush.linearGradient(listOf(BlueTheme.Electric, BlueTheme.Royal)))
    } else {
        Modifier.background(BlueTheme.Panel)
    }
    // Geser ke kanan untuk membalas.
    var drag by remember(m.id) { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val trigger = with(density) { 56.dp.toPx() }
    val maximum = with(density) { 80.dp.toPx() }
    val reply by rememberUpdatedState(onReply)
    val swipe = if (canReply) {
        Modifier.pointerInput(m.id) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (drag >= trigger) reply()
                    drag = 0f
                },
                onDragCancel = { drag = 0f }
            ) { change, amount ->
                change.consume()
                drag = (drag + amount).coerceIn(0f, maximum)
            }
        }
    } else {
        Modifier
    }
    Column(
        modifier = Modifier.fillMaxWidth().then(swipe).offset { IntOffset(drag.roundToInt(), 0) },
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 280.dp).clip(shape).then(fill)
                .then(if (highlighted) Modifier.border(2.dp, BlueTheme.Cyan, shape) else Modifier)
                .combinedClickable(onClick = { if (m.status == "failed") onRetry() }, onLongClick = onLongPress)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (m.reply != null || m.replyMissing) {
                val quoted = m.reply
                Row(
                    modifier = Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.22f))
                        .drawBehind { drawRect(BlueTheme.Cyan, size = Size(4.dp.toPx(), size.height)) }
                        .then(if (quoted != null) Modifier.clickable { onQuote(quoted.id) } else Modifier)
                        .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (quoted == null) {
                        Text("Pesan tidak tersedia", color = BlueTheme.Soft, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                    } else {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(if (quoted.mine) "Anda" else partnerName, color = BlueTheme.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(quoted.body, color = BlueTheme.Ice, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (quotedMedia?.kind == "photo" && !quotedMedia.viewOnce) DmThumb(authGate, quoted.id)
                    }
                }
            }
            val short = m.media == null && m.body.length <= 24 && !m.body.contains('\n')
            val time: @Composable (Modifier) -> Unit = { mod ->
                Row(modifier = mod, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(msgClock(msgDate(m.createdAt)), color = BlueTheme.Ice, fontSize = 10.sp)
                    if (m.mine) MsgStatusIcon(m.status)
                }
            }
            if (m.media != null && m.media.viewOnce) {
                DmOnce(authGate, m.id, m.media, m.mine, onLongPress)
            } else if (m.media?.kind == "video") {
                DmVideo(authGate, m.id, m.media, onLongPress)
            } else if (m.media?.kind == "photo") {
                DmImage(authGate, m.id, onLongPress)
            } else if (m.media?.kind == "voice") {
                DmVoice(authGate, m.id, m.media)
            } else if (short) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(m.body, color = if (m.mine) Color.White else BlueTheme.Ice, fontSize = 15.sp)
                    time(Modifier)
                }
            } else {
                Text(m.body, color = if (m.mine) Color.White else BlueTheme.Ice, fontSize = 15.sp)
            }
            if (!short) time(Modifier.align(Alignment.End))
        }
        if (m.status == "failed") {
            Text("Gagal terkirim. Ketuk untuk kirim ulang.", color = Color(0xFFFF6B6B), fontSize = 11.sp, modifier = Modifier.clickable { onRetry() }.padding(top = 2.dp))
        }
        if (m.reactions.isNotEmpty()) {
            Row(modifier = Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                m.reactions.forEach { (emoji, count) ->
                    Text(
                        emoji + " " + count, color = BlueTheme.Ice, fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (m.myReaction == emoji) BlueTheme.Royal else BlueTheme.Deep)
                            .clickable { onReaction(emoji) }.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MsgSheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BlueTheme.BgAlt)
                .border(1.dp, BlueTheme.Deep, RoundedCornerShape(20.dp)).padding(12.dp),
            content = content
        )
    }
}

@Composable
private fun MsgAction(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        label, color = if (danger) Color(0xFFFF6B6B) else BlueTheme.Ice, fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 13.dp)
    )
}

@Composable
private fun MsgForward(authGate: AuthGate, onPick: (MsgChat) -> Unit, onClose: () -> Unit) {
    var list by remember { mutableStateOf<List<MsgChat>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            list = authGate.call { token -> MsgApi.inbox(token, "/me/message-friends") }.items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = msgError(e)
        }
    }
    MsgSheet(onClose) {
        Text("Teruskan ke", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
        val friends = list
        val note = error ?: if (friends == null) "Memuat..." else if (friends.isEmpty()) "Belum ada teman yang saling mengikuti." else null
        note?.let { Text(it, color = BlueTheme.Soft, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
            items(friends ?: emptyList(), key = { it.publicId }) { f ->
                Row(modifier = Modifier.fillMaxWidth().clickable { onPick(f) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RemoteImage(url = f.avatarUrl, modifier = Modifier.size(40.dp).clip(CircleShape))
                    Text(f.displayName, color = BlueTheme.Ice, fontSize = 15.sp)
                }
            }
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
    var refresh by remember { mutableIntStateOf(0) }
    var limit by remember { mutableIntStateOf(50) }
    var showProfile by remember { mutableStateOf(false) }
    var replying by remember { mutableStateOf<MsgReply?>(null) }
    var selected by remember { mutableStateOf<MsgItem?>(null) }
    var forwarding by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Pair<MsgItem, Boolean>?>(null) }
    var jumpTo by remember { mutableStateOf<String?>(null) }
    var highlight by remember { mutableStateOf<String?>(null) }
    var lastTyping by remember { mutableStateOf(0L) }
    var searching by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(0) }
    var reporting by remember { mutableStateOf<MsgItem?>(null) }
    val pending = remember { mutableStateListOf<MsgPending>() }
    val rec = rememberDmRecorder(authGate, publicId, replying?.id) {
        replying = null
        refresh += 1
    }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    // Menjalankan aksi ke server lalu memuat ulang.
    fun act(block: suspend (String) -> Unit) {
        scope.launch {
            try {
                authGate.call { token -> block(token) }
                refresh += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(msgError(e))
            }
        }
    }

    fun deliver(item: MsgPending) {
        scope.launch {
            try {
                authGate.call { token -> MsgApi.send(token, publicId, MsgSend(item.body, item.reply?.id, item.clientId)) }
                try {
                    page = authGate.call { token -> MsgApi.messages(token, publicId, limit) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Terkirim; daftar akan diperbarui pada muat ulang berikutnya.
                }
                pending.removeAll { it.clientId == item.clientId }
                refresh += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val index = pending.indexOfFirst { it.clientId == item.clientId }
                if (index >= 0) pending[index] = pending[index].copy(failed = true)
                toast(msgError(e))
            }
        }
    }

    fun retry(clientId: String) {
        val index = pending.indexOfFirst { it.clientId == clientId }
        if (index < 0 || !pending[index].failed) return
        val item = pending[index].copy(failed = false)
        pending[index] = item
        deliver(item)
    }

    fun react(m: MsgItem, emoji: String) {
        val value = if (m.myReaction == emoji) null else emoji
        act { token -> MsgApi.react(token, publicId, m.id, value) }
    }

    fun startReply(m: MsgItem) {
        replying = MsgReply(m.id, m.body, m.mine)
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(modifier = Modifier.fillMaxWidth().background(BlueTheme.BgAlt).padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MsgBackIcon(onClose)
                RemoteImage(url = page?.partner?.avatarUrl, modifier = Modifier.size(40.dp).clip(CircleShape))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(name, color = BlueTheme.Ice, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (page?.partner?.premium == true) MsgPremiumBadge()
                    }
                    msgStatusLine(page)?.let { Text(it, color = if (page?.typing == true) BlueTheme.Cyan else BlueTheme.Soft, fontSize = 12.sp, maxLines = 1) }
                }
                MsgMenu(muted = page?.muted == true, blocked = page?.blocked == true) { pick ->
                    when (pick) {
                        0 -> showProfile = true
                        1 -> searching = true
                        2 -> {
                            val verb = if (page?.muted == true) HttpMethod.Delete else HttpMethod.Put
                            act { token -> MsgApi.action(token, publicId, verb, "/mute") }
                        }
                        3 -> if (page?.blocked == true) act { token -> MsgApi.action(token, publicId, HttpMethod.Delete, "/block") } else confirm = 3
                        4 -> toast("Tekan lama pesan yang ingin dilaporkan.")
                        else -> confirm = 5
                    }
                }
            }
            val view = LocalView.current
            // Muat ulang tiap 3 detik, hanya saat layar terlihat.
            LaunchedEffect(refresh, limit) {
                while (true) {
                    if (page == null || view.windowVisibility == View.VISIBLE) {
                        try {
                            page = authGate.call { token -> MsgApi.messages(token, publicId, limit) }
                            error = null
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = msgError(e)
                        }
                    }
                    delay(3000)
                }
            }
            val server = page?.items ?: emptyList()
            val items = server + pending.map {
                val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(it.createdAt)
                MsgItem(id = it.clientId, mine = true, body = it.body, createdAt = iso, status = if (it.failed) "failed" else "sending", reply = it.reply)
            }
            val hasOlder = page?.hasMore == true
            val head = if (hasOlder) 1 else 0
            val listState = rememberLazyListState()
            var firstLoad by remember { mutableStateOf(true) }
            LaunchedEffect(items.lastOrNull()?.id) {
                if (items.isEmpty()) return@LaunchedEffect
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                // Jangan tarik ke bawah kalau pengguna sedang membaca pesan lama.
                if (firstLoad || items.last().mine || lastVisible >= items.size + head - 4) {
                    listState.scrollToItem(items.size - 1 + head)
                }
                firstLoad = false
            }
            LaunchedEffect(jumpTo, server.size) {
                val target = jumpTo ?: return@LaunchedEffect
                val index = server.indexOfFirst { it.id == target }
                if (index >= 0) {
                    jumpTo = null
                    listState.animateScrollToItem(index + head)
                    highlight = target
                } else if (hasOlder) {
                    limit = 300
                } else {
                    jumpTo = null
                    toast("Pesan asli tidak ditemukan.")
                }
            }
            LaunchedEffect(highlight) {
                if (highlight != null) {
                    delay(1500)
                    highlight = null
                }
            }
            // Pemberitahuan sistem, bukan pesan pengguna.
            Text(
                "Pesan & media, di obrolan ini akan terhapus permanen setelah 4 hari.",
                color = BlueTheme.Soft,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp)).background(BlueTheme.Deep)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            LazyColumn(overscrollEffect = rememberElasticOverscroll(), state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                if (hasOlder) {
                    item(key = "older") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("Muat pesan lama", color = BlueTheme.Cyan, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(BlueTheme.Deep).clickable { limit = (limit + 50).coerceAtMost(300) }.padding(horizontal = 14.dp, vertical = 7.dp))
                        }
                    }
                }
                itemsIndexed(items, key = { _, m -> m.id }) { index, m ->
                    val previous = items.getOrNull(index - 1)
                    val next = items.getOrNull(index + 1)
                    val date = msgDate(m.createdAt)
                    val newDay = previous == null || msgDayKey(msgDate(previous.createdAt)) != msgDayKey(date)
                    val joinsPrevious = msgSameGroup(previous, m)
                    val local = m.status == "sending" || m.status == "failed"
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (newDay) {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(msgDayLabel(date), color = BlueTheme.Ice, fontSize = 11.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(BlueTheme.Deep).padding(horizontal = 12.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(if (joinsPrevious) 2.dp else 8.dp))
                        MsgBubble(
                            authGate = authGate,
                            m = m,
                            partnerName = name,
                            joinsPrevious = joinsPrevious,
                            joinsNext = msgSameGroup(m, next),
                            highlighted = highlight == m.id,
                            canReply = !local && page?.canSend == true,
                            onReply = { startReply(m) },
                            onLongPress = { if (!local) selected = m },
                            onQuote = { jumpTo = it },
                            onReaction = { if (page?.canSend == true) react(m, it) },
                            onRetry = { retry(m.id) },
                            quotedMedia = items.find { it.id == m.reply?.id }?.media
                        )
                    }
                }
            }
            val note = error ?: if (page == null) "Memuat..." else if (items.isEmpty()) "Belum ada pesan." else null
            note?.let { Text(it, color = BlueTheme.Soft, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) }
            if (page?.canSend == true) {
                var emojiOpen by remember { mutableStateOf(false) }
                val focus = remember { FocusRequester() }
                val focusManager = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                BackHandler(enabled = emojiOpen) { emojiOpen = false }
                replying?.let { r ->
                    val media = items.find { it.id == r.id }?.media
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 66.dp, top = 6.dp).clip(RoundedCornerShape(14.dp))
                        .background(BlueTheme.BgAlt).drawBehind { drawRect(BlueTheme.Cyan, size = Size(4.dp.toPx(), size.height)) }
                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (r.mine) "Anda" else name, color = BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(r.body, color = BlueTheme.Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (media?.kind == "photo" && !media.viewOnce) DmThumb(authGate, r.id)
                        DmCloseButton { replying = null }
                    }
                }
                Box {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(BlueTheme.BgAlt.copy(alpha = 0.92f))
                            .border(1.dp, BlueTheme.Deep, RoundedCornerShape(24.dp)).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        DmEmojiToggle(emojiOpen) {
                            if (emojiOpen) {
                                emojiOpen = false
                                focus.requestFocus()
                                keyboard?.show()
                            } else {
                                keyboard?.hide()
                                focusManager.clearFocus()
                                emojiOpen = true
                            }
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = {
                                if (it.length <= 500) {
                                    val changed = it != text
                                    text = it
                                    val now = System.currentTimeMillis()
                                    if (changed && it.isNotBlank() && now - lastTyping > 3000) {
                                        lastTyping = now
                                        scope.launch {
                                            try {
                                                authGate.call { token -> MsgApi.typing(token, publicId) }
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                // Status mengetik boleh gagal tanpa pemberitahuan.
                                            }
                                        }
                                    }
                                }
                            },
                            textStyle = TextStyle(color = BlueTheme.Ice, fontSize = 15.sp),
                            cursorBrush = SolidColor(BlueTheme.Cyan),
                            maxLines = 5,
                            modifier = Modifier.weight(1f).focusRequester(focus).onFocusChanged { if (it.isFocused) emojiOpen = false }.padding(horizontal = 4.dp, vertical = 13.dp),
                            decorationBox = { field ->
                                Box {
                                    if (text.isEmpty()) Text("Ketik pesan...", color = BlueTheme.Soft, fontSize = 15.sp, maxLines = 1)
                                    field()
                                }
                            }
                        )
                        DmAttach(authGate, publicId, replying?.id, text.isBlank()) {
                            replying = null
                            refresh += 1
                        }
                    }
                    if (text.isBlank()) ChatMicButton(rec) else MsgSendButton(enabled = true) {
                        val item = MsgPending(UUID.randomUUID().toString(), text.trim(), replying, Date())
                        text = ""
                        replying = null
                        lastTyping = 0L
                        pending.add(item)
                        deliver(item)
                    }
                }
                    ChatRecordOverlay(rec, Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(start = 10.dp, end = 66.dp).height(48.dp))
                }
                if (emojiOpen) DmEmojiPanel(
                    onPick = { e -> if (text.length + e.length <= 500) text += e },
                    onDelete = { text = dmDropLast(text) }
                )
            } else if (page != null) {
                Text("Pesan hanya bisa dikirim jika saling mengikuti.", color = BlueTheme.Ice, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().background(BlueTheme.Panel).padding(14.dp))
            }
        }
    }

    selected?.let { m ->
        MsgSheet(onClose = { selected = null }) {
            val canSend = page?.canSend == true
            if (canSend) {
                (page?.emojis ?: emptyList()).chunked(6).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { emoji ->
                            Box(
                                modifier = Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                    .background(if (m.myReaction == emoji) BlueTheme.Royal else Color.Transparent)
                                    .clickable {
                                        selected = null
                                        react(m, emoji)
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text(emoji, fontSize = 22.sp) }
                        }
                    }
                }
                MsgAction("Balas") {
                    selected = null
                    startReply(m)
                }
            }
            if (m.media == null) {
            MsgAction("Salin") {
                selected = null
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Pesan", m.body))
                toast("Pesan disalin.")
            }
            MsgAction("Teruskan") {
                selected = null
                forwarding = m.body
            }
            }
            if (!m.mine) {
                MsgAction("Laporkan", danger = true) {
                    selected = null
                    reporting = m
                }
            }
            MsgAction("Hapus untuk saya", danger = true) {
                selected = null
                deleting = m to false
            }
            if (m.mine) {
                MsgAction("Hapus untuk semua", danger = true) {
                    selected = null
                    deleting = m to true
                }
            }
        }
    }

    if (searching) {
        MsgSearch(authGate, publicId, onPick = {
            searching = false
            jumpTo = it
        }, onClose = { searching = false })
    }

    if (confirm != 0) {
        val block = confirm == 3
        MsgSheet(onClose = { confirm = 0 }) {
            Text(
                if (block) "Blokir " + name + "? Saling mengikuti akan dihapus." else "Hapus percakapan ini hanya untuk Anda?",
                color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(12.dp)
            )
            MsgAction(if (block) "Blokir" else "Hapus", danger = true) {
                confirm = 0
                act { token ->
                    if (block) {
                        MsgApi.action(token, publicId, HttpMethod.Put, "/block")
                    } else {
                        MsgApi.action(token, publicId, HttpMethod.Delete, "/messages")
                        onClose()
                    }
                }
            }
            MsgAction("Batal") { confirm = 0 }
        }
    }

    reporting?.let { m ->
        MsgSheet(onClose = { reporting = null }) {
            Text("Laporkan pesan ini? Salinannya disimpan 30 hari untuk diperiksa.", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
            listOf("Kasar atau pelecehan", "Spam atau penipuan", "Konten tidak pantas").forEach { reason ->
                MsgAction(reason) {
                    reporting = null
                    act { token ->
                        MsgApi.report(token, publicId, m.id, reason)
                        toast("Laporan terkirim.")
                    }
                }
            }
            MsgAction("Batal") { reporting = null }
        }
    }

    deleting?.let { (m, forAll) ->
        MsgSheet(onClose = { deleting = null }) {
            Text(if (forAll) "Hapus pesan ini untuk semua?" else "Hapus pesan ini untuk Anda?", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
            MsgAction("Hapus", danger = true) {
                deleting = null
                if (replying?.id == m.id) replying = null
                act { token -> MsgApi.remove(token, publicId, m.id, forAll) }
            }
            MsgAction("Batal") { deleting = null }
        }
    }

    forwarding?.let { body ->
        MsgForward(authGate, onClose = { forwarding = null }, onPick = { friend ->
            forwarding = null
            val clientId = UUID.randomUUID().toString()
            act { token ->
                MsgApi.send(token, friend.publicId, MsgSend(body, clientId = clientId))
                toast("Diteruskan ke " + friend.displayName)
            }
        })
    }

    if (showProfile) UserProfileDialog(authGate, publicId, onClose = { showProfile = false })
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
