package id.my.reikuroanime.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ChatOnline = Color(0xFF4ADE80)

// Diisi HomeScreen supaya pita di Beranda bisa membuka chat.
object ChatEntry {
    var authGate: AuthGate? = null
    var open: () -> Unit = {}
}

private enum class ChatIcon { Back, Palette, Send, Smile, Reply, Close, Bubbles, Next }

@Composable
private fun ChatGlyph(kind: ChatIcon, color: Color, modifier: Modifier) {
    Canvas(modifier) { drawIcon(kind, color) }
}

private fun DrawScope.drawIcon(kind: ChatIcon, color: Color) {
    val w = size.width
    val h = size.height
    val line = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun path(vararg p: Float) = Path().apply {
        moveTo(w * p[0], h * p[1])
        var i = 2
        while (i < p.size) {
            lineTo(w * p[i], h * p[i + 1])
            i += 2
        }
    }
    when (kind) {
        ChatIcon.Back -> {
            drawPath(path(0.45f, 0.2f, 0.15f, 0.5f, 0.45f, 0.8f), color, style = line)
            drawPath(path(0.15f, 0.5f, 0.85f, 0.5f), color, style = line)
        }
        ChatIcon.Next -> drawPath(path(0.35f, 0.2f, 0.7f, 0.5f, 0.35f, 0.8f), color, style = line)
        ChatIcon.Close -> {
            drawPath(path(0.25f, 0.25f, 0.75f, 0.75f), color, style = line)
            drawPath(path(0.75f, 0.25f, 0.25f, 0.75f), color, style = line)
        }
        ChatIcon.Send -> drawPath(path(0.1f, 0.15f, 0.92f, 0.5f, 0.1f, 0.85f, 0.25f, 0.5f, 0.1f, 0.15f), color)
        ChatIcon.Reply -> {
            drawPath(path(0.4f, 0.2f, 0.12f, 0.45f, 0.4f, 0.7f), color, style = line)
            drawPath(path(0.12f, 0.45f, 0.65f, 0.45f, 0.85f, 0.6f, 0.88f, 0.82f), color, style = line)
        }
        ChatIcon.Smile -> {
            drawCircle(color, w * 0.42f, style = line)
            drawCircle(color, w * 0.06f, Offset(w * 0.36f, h * 0.4f))
            drawCircle(color, w * 0.06f, Offset(w * 0.64f, h * 0.4f))
            drawArc(color, 20f, 140f, false, Offset(w * 0.28f, h * 0.3f), Size(w * 0.44f, h * 0.44f), style = line)
        }
        ChatIcon.Palette -> {
            drawCircle(color, w * 0.42f, style = line)
            drawCircle(color, w * 0.07f, Offset(w * 0.35f, h * 0.35f))
            drawCircle(color, w * 0.07f, Offset(w * 0.62f, h * 0.3f))
            drawCircle(color, w * 0.07f, Offset(w * 0.3f, h * 0.6f))
            drawCircle(color, w * 0.11f, Offset(w * 0.66f, h * 0.66f))
        }
        ChatIcon.Bubbles -> {
            drawRoundRect(color.copy(alpha = 0.55f), Offset(w * 0.28f, h * 0.22f), Size(w * 0.68f, h * 0.52f), CornerRadius(w * 0.12f))
            drawRoundRect(color, Offset(w * 0.04f, h * 0.08f), Size(w * 0.68f, h * 0.56f), CornerRadius(w * 0.12f))
            drawPath(path(0.16f, 0.6f, 0.18f, 0.92f, 0.4f, 0.62f), color)
        }
    }
}

// Pita "Global chat" di Beranda.
@Composable
fun ChatBannerSlot() {
    val authGate = ChatEntry.authGate ?: return
    val view = LocalView.current
    var summary by remember { mutableStateOf<ChatSummary?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            if (summary == null || view.windowVisibility == View.VISIBLE) {
                try {
                    summary = authGate.call { token -> ChatApi.summary(token) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Gagal dimuat: pita tetap tampil tanpa pesan terakhir.
                }
            }
            delay(15000)
        }
    }
    val last = summary?.last
    val garis = BlueTheme.Electric.copy(alpha = 0.35f)
    Box(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp).clickable { ChatEntry.open() }) {
        Row(
            Modifier.padding(top = 21.dp).fillMaxWidth().clip(RoundedCornerShape(50))
                .background(BlueTheme.BgAlt).border(1.dp, garis, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                val bingkai = last?.decoBorder
                if (last != null && bingkai != null) {
                    DecorAvatar(bingkai, last.avatarUrl, 26.dp, last.name, BlueTheme.BgAlt)
                } else {
                    RemoteImage(last?.avatarUrl, Modifier.size(26.dp).clip(CircleShape))
                }
            }
            Spacer(Modifier.width(6.dp))
            if (last != null) {
                Box(Modifier.widthIn(max = 115.dp)) {
                    val efek = last.decoName
                    if (efek != null) {
                        NameText(efek, last.name, 12.sp)
                    } else {
                        Text(last.name, color = BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(":", color = BlueTheme.Cyan, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
            }
            Text(last?.body ?: "Ayo mulai obrolan", color = Color.White, fontSize = 12.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(4.dp))
            ChatGlyph(ChatIcon.Next, BlueTheme.Electric, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        // Tab menutupi 1 dp garis kotak supaya keduanya menyatu.
        Row(
            Modifier.padding(start = 26.dp).height(22.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(BlueTheme.BgAlt)
                .drawBehind {
                    val r = 10.dp.toPx()
                    val s = 0.5.dp.toPx()
                    val tepi = Path().apply {
                        moveTo(s, size.height)
                        lineTo(s, r)
                        quadraticTo(s, s, r, s)
                        lineTo(size.width - r, s)
                        quadraticTo(size.width - s, s, size.width - s, r)
                        lineTo(size.width - s, size.height)
                    }
                    drawPath(tepi, garis, style = Stroke(1.dp.toPx()))
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChatGlyph(ChatIcon.Bubbles, BlueTheme.Electric, Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text("Global chat", color = BlueTheme.Electric, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            summary?.let {
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (it.online > 0) ChatOnline else BlueTheme.Soft))
                Spacer(Modifier.width(3.dp))
                Text(it.online.toString() + " online", color = if (it.online > 0) ChatOnline else BlueTheme.Soft, fontSize = 10.sp)
            }
        }
    }
}

internal fun chatTime(iso: String): String = try {
    val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    input.timeZone = TimeZone.getTimeZone("UTC")
    val date: Date = input.parse(iso.take(19))!!
    SimpleDateFormat("HH:mm", Locale.US).format(date)
} catch (e: Exception) {
    ""
}

private val CHAT_EMOJI = listOf(
    "😀", "😂", "🤣", "😊", "😍", "😘", "😎", "🤔",
    "😅", "😭", "😢", "😡", "😮", "😴", "🤯", "🥺",
    "👍", "👎", "👏", "🙏", "💪", "👀", "🤝", "✌️",
    "❤️", "💔", "🔥", "✨", "🎉", "💯", "⭐", "🌸",
)

@Composable
fun ChatScreen(authGate: AuthGate, onBack: () -> Unit, startId: Long? = null) {
    val context = LocalContext.current
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var myId by remember { mutableStateOf<String?>(null) }
    var online by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var loadingOld by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sanction by remember { mutableStateOf<ChatSanction?>(null) }
    var replyTo by remember { mutableStateOf<ChatMessage?>(null) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf<ChatMessage?>(null) }
    var emojis by remember { mutableStateOf<List<String>>(emptyList()) }
    var menuFor by remember { mutableStateOf<ChatMessage?>(null) }
    var reportFor by remember { mutableStateOf<ChatMessage?>(null) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var developer by remember { mutableStateOf(false) }
    var modFor by remember { mutableStateOf<ChatMessage?>(null) }
    var step by remember { mutableStateOf<ChatModStep?>(null) }
    var historyId by remember { mutableStateOf<Long?>(null) }
    var reactFor by remember { mutableStateOf<ChatMessage?>(null) }
    var profileFor by remember { mutableStateOf<Int?>(null) }
    var freshId by remember { mutableLongStateOf(0L) }
    var giftOpen by remember { mutableStateOf(false) }
    var claiming by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var claimersFor by remember { mutableStateOf<Long?>(null) }
    val rec = rememberChatRecorder(authGate, { replyTo?.id }) { replyTo = null }
    LaunchedEffect(messages) {
        val playingId = ChatVoicePlayer.id
        if (playingId != 0L && messages.none { it.id == playingId && !it.deleted }) ChatVoicePlayer.stop()
    }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun handle(event: ChatEvent) {
        val m = event.message
        when (event.type) {
            "online" -> online = event.count
            "new" -> if (m != null && messages.none { it.id == m.id }) {
                freshId = m.id
                messages = (messages + m).sortedBy { it.id }
            }
            "update" -> if (m != null) {
                messages = messages.map { if (it.id == m.id) m.copy(myReaction = it.myReaction, myClaim = it.myClaim) else it }
                if (pinned?.id == m.id) pinned = m
            }
            "pin" -> scope.launch {
                try {
                    pinned = authGate.call { token -> ChatApi.page(token, null) }.pinned
                } catch (x: CancellationException) {
                    throw x
                } catch (x: Exception) {
                    // Pin diperbarui saat tersambung lagi.
                }
            }
            "remove" -> {
                messages = messages.filter { it.id !in event.ids }.map {
                    if (it.reply?.id in event.ids) it.copy(reply = ChatReply(null, null, "Pesan sudah tidak tersedia")) else it
                }
                selected = selected.filter { it !in event.ids }.toSet()
                if (pinned?.id in event.ids) pinned = null
            }
        }
    }

    fun jump(id: Long) {
        val index = messages.asReversed().indexOfFirst { it.id == id }
        if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
        else toast("Gulir ke atas untuk memuat pesan itu.")
    }

    fun react(m: ChatMessage, e: String) {
        val next = if (m.myReaction == e) null else e
        scope.launch {
            try {
                authGate.call { token -> ChatApi.react(token, m.id, next) }
                messages = messages.map { if (it.id == m.id) it.copy(myReaction = next) else it }
            } catch (x: CancellationException) {
                throw x
            } catch (x: Exception) {
                toast(pesanGalat(x))
            }
        }
    }

    fun claim(m: ChatMessage) {
        val g = m.giveaway ?: return
        if (g.id in claiming) return
        claiming = claiming + g.id
        scope.launch {
            try {
                authGate.call { token -> ChatApi.claim(token, g.id) }
                messages = messages.map { if (it.id == m.id) it.copy(myClaim = true) else it }
                toast("Premium " + g.days + " hari masuk ke akunmu")
            } catch (x: CancellationException) {
                throw x
            } catch (x: Exception) {
                toast(pesanGalat(x))
            }
            claiming = claiming - g.id
        }
    }

    fun picked(): String = messages.filter { it.id in selected && !it.deleted }
        .joinToString("\n") { it.author.displayName + ": " + it.body }

    BackHandler { if (selected.isNotEmpty()) selected = emptySet() else if (emoji) emoji = false else onBack() }

    val send: (String, kotlinx.serialization.json.JsonObject) -> Unit = { action, body ->
        scope.launch {
            try {
                authGate.call { token -> ChatApi.mod(token, action, body) }
                selected = emptySet()
                toast("Berhasil")
            } catch (x: CancellationException) {
                throw x
            } catch (x: Exception) {
                toast(pesanGalat(x))
            }
        }
    }

    modFor?.let { m ->
        ChatModMenu(
            m = m, pinned = pinned?.id == m.id, onDismiss = { modFor = null }, send = send,
            onStep = { modFor = null; step = it },
            onHistory = { modFor = null; historyId = it },
        )
    }
    step?.let { s -> ChatInputDialog(s) { step = null } }
    historyId?.let { who ->
        ChatHistoryDialog(
            load = { authGate.call { token -> ChatApi.history(token, who) } },
            onLift = { kind -> historyId = null; step = chatLiftStep(who, kind, send) },
            onDismiss = { historyId = null },
        )
    }

    profileFor?.let { id -> UserProfileSheet(authGate, id) { profileFor = null } }

    reactFor?.let { target ->
        val m = messages.firstOrNull { it.id == target.id }
        if (m != null && !m.deleted) {
            ChatReactionSheet(
                m = m, emojis = emojis,
                load = { authGate.call { token -> ChatApi.reactors(token, m.id) } },
                onReact = { e -> react(m, e) },
                onDismiss = { reactFor = null },
            )
        }
    }

    menuFor?.let { target ->
        val m = messages.firstOrNull { it.id == target.id } ?: target
        ChatActionMenu(
            m = m, mine = m.author.publicId.toString() == myId, emojis = emojis,
            onDismiss = { menuFor = null },
            onReact = { e -> menuFor = null; react(m, e) },
            onReply = { menuFor = null; replyTo = m },
            onForward = { menuFor = null; chatShare(context, m.body) },
            onCopy = { menuFor = null; chatCopy(context, m.body); toast("Pesan disalin") },
            onSelect = { menuFor = null; selected = setOf(m.id) },
            onReport = { menuFor = null; reportFor = m },
            onDelete = {
                menuFor = null
                step = ChatModStep("Hapus pesan ini?") { _, _ ->
                    scope.launch {
                        try {
                            authGate.call { token -> ChatApi.remove(token, m.id) }
                            toast("Pesan dihapus")
                        } catch (x: CancellationException) {
                            throw x
                        } catch (x: Exception) {
                            toast(pesanGalat(x))
                        }
                    }
                }
            },
            onModerate = if (developer) { { menuFor = null; modFor = m } } else null,
        )
    }

    if (giftOpen) {
        ChatGiveawaySheet(authGate, onDismiss = { giftOpen = false }, onSent = { giftOpen = false; toast("Giveaway dibagikan") })
    }
    claimersFor?.let { id -> ChatClaimersDialog(authGate, id) { claimersFor = null } }

    reportFor?.let { target ->
        ChatReportDialog(onDismiss = { reportFor = null }) { reason ->
            reportFor = null
            scope.launch {
                try {
                    authGate.call { token -> ChatApi.report(token, target.id, reason) }
                    toast("Laporan terkirim")
                } catch (x: CancellationException) {
                    throw x
                } catch (x: Exception) {
                    toast(pesanGalat(x))
                }
            }
        }
    }

    // Sambungan real-time hanya saat layar terlihat; tersambung ulang otomatis.
    LaunchedEffect(Unit) {
        while (true) {
            if (view.windowVisibility == View.VISIBLE) {
                coroutineScope {
                    val job = launch {
                        try {
                            if (myId == null) myId = authGate.call { token -> AuthApi.me(token) }.publicId?.toString()
                            var used = ""
                            val page = authGate.call { token ->
                                used = token
                                ChatApi.page(token, null)
                            }
                            val first = page.items.firstOrNull()?.id
                            val older = if (first != null && messages.any { it.id >= first }) messages.filter { it.id < first } else emptyList()
                            if (older.isEmpty()) hasMore = page.hasMore
                            messages = older + page.items
                            online = page.online
                            pinned = page.pinned
                            emojis = page.emojis
                            sanction = page.me.sanction
                            developer = page.me.developer
                            loaded = true
                            error = null
                            ChatApi.listen(used) { handle(it) }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = pesanGalat(e)
                        }
                    }
                    while (job.isActive && view.windowVisibility == View.VISIBLE) delay(1000)
                    job.cancel()
                }
            }
            delay(3000)
        }
    }

    // Dari notifikasi: cari pesan yang dituju lalu gulir ke sana.
    var jumped by remember { mutableStateOf(false) }
    LaunchedEffect(loaded) {
        val target = startId ?: return@LaunchedEffect
        if (!loaded || jumped) return@LaunchedEffect
        jumped = true
        var tries = 0
        while (messages.none { it.id == target } && hasMore && tries < 10) {
            val oldest = messages.firstOrNull()?.id ?: break
            try {
                val page = authGate.call { token -> ChatApi.page(token, oldest) }
                messages = page.items.filter { old -> messages.none { it.id == old.id } } + messages
                hasMore = page.hasMore
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                break
            }
            tries++
        }
        delay(300)
        if (messages.any { it.id == target }) jump(target) else toast("Pesan sudah tidak tersedia.")
    }

    val shown = messages.asReversed()
    val newest = messages.lastOrNull()
    LaunchedEffect(newest?.id) {
        if (newest != null && (listState.firstVisibleItemIndex <= 2 || newest.author.publicId.toString() == myId)) {
            listState.scrollToItem(0)
        }
    }

    // Muat riwayat lama saat mendekati pesan paling atas.
    val nearTop by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearTop, hasMore, messages.size) {
        val oldest = messages.firstOrNull()?.id
        if (nearTop && hasMore && !loadingOld && oldest != null) {
            loadingOld = true
            scope.launch {
                try {
                    val page = authGate.call { token -> ChatApi.page(token, oldest) }
                    messages = page.items.filter { old -> messages.none { it.id == old.id } } + messages
                    hasMore = page.hasMore
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    delay(3000)
                }
                loadingOld = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BlueTheme.BgAlt, BlueTheme.Bg)))
            .statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().background(BlueTheme.BgAlt).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(BlueTheme.Deep).clickable { onBack() }, contentAlignment = Alignment.Center) {
                ChatGlyph(ChatIcon.Back, Color.White, Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Chat global", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (error == null) ChatOnline else BlueTheme.Soft))
                    Text(if (error == null) " " + online + " " else " Menyambung...", color = Color.White, fontSize = 13.sp)
                    if (error == null) Text("Online", color = ChatOnline, fontSize = 13.sp)
                }
            }
            if (developer) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(BlueTheme.Deep).clickable { step = chatAnnounceStep(send) }, contentAlignment = Alignment.Center) {
                    Text("📢", fontSize = 18.sp)
                }
                Spacer(Modifier.width(8.dp))
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(BlueTheme.Electric).clickable { toast("Coming soon") }, contentAlignment = Alignment.Center) {
                ChatGlyph(ChatIcon.Palette, Color.White, Modifier.size(24.dp))
            }
        }

        if (selected.isNotEmpty()) {
            ChatSelectBar(
                count = selected.size,
                onCopy = { chatCopy(context, picked()); toast("Pesan disalin"); selected = emptySet() },
                onForward = { chatShare(context, picked()); selected = emptySet() },
                onCancel = { selected = emptySet() },
                onDelete = if (developer) { { step = chatDeleteStep(selected.toList(), send) } } else null,
            )
        }
        pinned?.let { p -> ChatPinBar(p) { jump(p.id) } }

        Box(
            Modifier.weight(1f).fillMaxWidth().drawBehind {
                val step = 44.dp.toPx()
                val grid = Color.White.copy(alpha = 0.035f)
                var x = step
                while (x < size.width) {
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height))
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(grid, Offset(0f, y), Offset(size.width, y))
                    y += step
                }
            },
        ) {
            LazyColumn(
                overscrollEffect = rememberElasticOverscroll(),
                state = listState,
                reverseLayout = true,
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom),
            ) {
                itemsIndexed(shown, key = { _, it -> it.id }) { index, m ->
                    val older = shown.getOrNull(index + 1)
                    ChatBubble(
                        m = m,
                        mine = m.author.publicId.toString() == myId,
                        grouped = older != null && !older.deleted && older.kind == m.kind &&
                            older.author.publicId == m.author.publicId,
                        pinned = pinned?.id == m.id,
                        fresh = m.id == freshId,
                        selected = m.id in selected,
                        modifier = Modifier.animateItem(),
                        onReply = { replyTo = m },
                        onQuote = { id -> jump(id) },
                        onLong = { if (selected.isEmpty()) menuFor = m },
                        onTap = {
                            if (selected.isNotEmpty() && !m.deleted) {
                                selected = if (m.id in selected) selected - m.id else selected + m.id
                            }
                        },
                        onReactions = { reactFor = m },
                        onProfile = {
                            if (selected.isNotEmpty()) {
                                if (!m.deleted) selected = if (m.id in selected) selected - m.id else selected + m.id
                            } else if (m.author.publicId > 0) profileFor = m.author.publicId.toInt()
                        },
                        claiming = m.giveaway?.let { it.id in claiming } == true,
                        onClaim = { claim(m) },
                        onClaimers = { claimersFor = m.giveaway?.id },
                    )
                }
            }
            if (messages.isEmpty()) {
                Text(error ?: if (loaded) "Belum ada pesan. Sapa yang lain!" else "Memuat...",
                    color = BlueTheme.Soft, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            }
        }

        replyTo?.let { r ->
            Row(Modifier.fillMaxWidth().background(BlueTheme.Panel).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Membalas " + r.author.displayName, color = BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(r.body, color = BlueTheme.Ice, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(36.dp).clickable { replyTo = null }, contentAlignment = Alignment.Center) {
                    ChatGlyph(ChatIcon.Close, Color.White, Modifier.size(16.dp))
                }
            }
        }

        val block = sanction
        if (block != null) {
            Text(if (block.kind == "ban") "Kamu diblokir dari Chat Global." else "Kamu sedang dibisukan.",
                color = BlueTheme.Ice, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().background(BlueTheme.Panel).padding(16.dp))
        } else {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(BlueTheme.Panel)
                        .border(1.dp, BlueTheme.Electric.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                        .padding(start = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChatGiftButton {
                        emoji = false
                        focus.clearFocus()
                        giftOpen = true
                    }
                    Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                        if (text.isEmpty()) Text("ketik.....", color = BlueTheme.Soft, fontSize = 15.sp)
                        BasicTextField(
                            value = text,
                            onValueChange = { if (it.length <= 500) text = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(BlueTheme.Cyan),
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        Modifier.size(40.dp).clickable {
                            emoji = !emoji
                            if (emoji) focus.clearFocus()
                        },
                        contentAlignment = Alignment.Center,
                    ) { ChatGlyph(ChatIcon.Smile, BlueTheme.Cyan, Modifier.size(24.dp)) }
                }
                ChatRecordOverlay(rec, Modifier.matchParentSize())
                }
                Spacer(Modifier.width(8.dp))
                if (text.isBlank() && !sending) ChatMicButton(rec) else {
                val ready = text.isNotBlank() && !sending
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(if (ready) BlueTheme.Electric else BlueTheme.Deep)
                        .clickable(enabled = ready) {
                            sending = true
                            val body = text.trim()
                            val target = replyTo?.id
                            scope.launch {
                                try {
                                    authGate.call { token -> ChatApi.send(token, body, target) }
                                    text = ""
                                    replyTo = null
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    toast(pesanGalat(e))
                                }
                                sending = false
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { ChatGlyph(ChatIcon.Send, Color.White, Modifier.size(22.dp)) }
                }
            }
            if (emoji) {
                Column(Modifier.fillMaxWidth().background(BlueTheme.BgAlt).padding(6.dp)) {
                    CHAT_EMOJI.chunked(8).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { e ->
                                Box(Modifier.weight(1f).clickable { if (text.length + e.length <= 500) text += e }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(e, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
