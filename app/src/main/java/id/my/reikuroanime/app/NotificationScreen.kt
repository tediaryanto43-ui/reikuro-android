package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Waktu dari server berbentuk 2026-12-12T11:35:56.859Z (UTC).
private fun notifParseTime(iso: String): Long? {
    return try {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        format.parse(iso.take(19))?.time
    } catch (e: Exception) {
        null
    }
}

private fun notifTimeAgo(iso: String, now: Long): String {
    val millis = notifParseTime(iso) ?: return ""
    val minutes = (now - millis) / 60000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "Baru saja"
        minutes < 60L -> "$minutes menit lalu"
        hours < 24L -> "$hours jam lalu"
        else -> "$days hari lalu"
    }
}

private val NotifTabs = listOf("system" to "Sistem", "update" to "Update", "other" to "Lainnya")

private data class NotifFeed(val items: List<NotificationItem>, val hasMore: Boolean)

private data class NotifThread(val episodeId: String, val thread: List<String>)

private fun NotifUnread.of(key: String) = when (key) {
    "system" -> system
    "update" -> update
    else -> other
}

private fun NotifUnread.with(key: String, value: Int) = when (key) {
    "system" -> copy(system = value.coerceAtLeast(0))
    "update" -> copy(update = value.coerceAtLeast(0))
    else -> copy(other = value.coerceAtLeast(0))
}

@Composable
fun NotificationScreen(
    authGate: AuthGate,
    onBack: () -> Unit,
    onOpenAnime: (String) -> Unit,
    onUnreadChanged: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf("update") }
    val feeds = remember { mutableStateMapOf<String, NotifFeed>() }
    var unread by remember { mutableStateOf(NotifUnread()) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var moreFailed by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<NotificationItem?>(null) }
    var profileId by remember { mutableStateOf<Int?>(null) }
    var myProfile by remember { mutableStateOf<Int?>(null) }
    var dm by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var chatAt by remember { mutableStateOf<Long?>(null) }
    var comments by remember { mutableStateOf<NotifThread?>(null) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun setUnread(value: NotifUnread) {
        unread = value
        onUnreadChanged(value.system + value.update + value.other)
    }

    // Halaman pertama digabung dengan yang sudah dimuat, supaya posisi gulir tidak hilang.
    suspend fun load(key: String) {
        val result = authGate.call { token -> NotificationApi.getNotifications(token, 30, key) }
        setUnread(result.unread)
        val old = feeds[key]
        val last = result.items.lastOrNull()
        val rest = if (old == null || last == null || !result.hasMore) {
            emptyList()
        } else {
            val ids = result.items.map { it.id }.toSet()
            old.items.filter { it.createdAt < last.createdAt && it.id !in ids }
        }
        val more = if (rest.isEmpty() || old == null) result.hasMore else old.hasMore
        feeds[key] = NotifFeed(result.items + rest, more)
    }

    suspend fun loadMore(key: String) {
        val feed = feeds[key] ?: return
        val last = feed.items.lastOrNull() ?: return
        if (loadingMore) return
        loadingMore = true
        moreFailed = false
        try {
            val result = authGate.call { token -> NotificationApi.getNotifications(token, 30, key, last.id) }
            val current = feeds[key] ?: feed
            val ids = current.items.map { it.id }.toSet()
            feeds[key] = NotifFeed(current.items + result.items.filter { it.id !in ids }, result.hasMore)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            moreFailed = true
        } finally {
            loadingMore = false
        }
    }

    LaunchedEffect(tab, reloadKey) {
        error = null
        moreFailed = false
        try {
            load(tab)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (feeds[tab] == null) error = pesanGalat(e) else toastGalat(context, pesanGalat(e))
        }
        refreshing = false
    }

    // Notifikasi baru muncul sendiri: cek tiap 30 detik saat aplikasi terlihat.
    LaunchedEffect(tab) {
        while (true) {
            delay(30000)
            if (view.windowVisibility == android.view.View.VISIBLE) {
                try {
                    load(tab)
                    error = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Dicoba lagi pada putaran berikutnya.
                }
            }
        }
    }

    // Jalankan aksi ke server; kalau gagal, keadaan asli dimuat ulang.
    fun act(block: suspend (String) -> Unit) {
        scope.launch {
            busy = true
            try {
                authGate.call { token -> block(token) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
                reloadKey += 1
            }
            busy = false
        }
    }

    fun markAll() {
        val key = tab
        val feed = feeds[key] ?: return
        feeds[key] = feed.copy(items = feed.items.map { if (it.readAt == null) it.copy(readAt = "read") else it })
        setUnread(unread.with(key, 0))
        act { token -> NotificationApi.markRead(token, category = key) }
    }

    fun clearAll() {
        val key = tab
        feeds[key] = NotifFeed(emptyList(), false)
        setUnread(unread.with(key, 0))
        act { token -> NotificationApi.deleteAll(token, key) }
    }

    fun remove(item: NotificationItem) {
        val key = tab
        val feed = feeds[key] ?: return
        val left = feed.items.filter { it.id != item.id }
        feeds[key] = feed.copy(items = left)
        if (item.readAt == null) setUnread(unread.with(key, unread.of(key) - 1))
        act { token ->
            NotificationApi.deleteOne(token, item.id)
            if (left.isEmpty() && feed.hasMore) reloadKey += 1
        }
    }

    fun open(item: NotificationItem) {
        val key = tab
        val feed = feeds[key]
        if (item.readAt == null && feed != null) {
            feeds[key] = feed.copy(items = feed.items.map { if (it.id == item.id) it.copy(readAt = "read") else it })
            setUnread(unread.with(key, unread.of(key) - 1))
            act { token -> NotificationApi.markRead(token, listOf(item.id)) }
        }
        val gone = "Tujuan notifikasi ini sudah tidak tersedia."
        val actor = item.actor
        val slug = item.anime?.slug
        when (item.type) {
            "announcement" -> detail = item
            "new_follower" -> if (actor != null) profileId = actor.publicId else toast(gone)
            "direct_message" -> if (actor != null) {
                dm = actor.publicId to item.body.removeSuffix(" mengirim pesan")
            } else toast(gone)
            "giveaway" -> chatAt = item.chatMessageId ?: 0L
            "chat_reply" -> chatAt = item.chatMessageId ?: 0L
            // Permintaan dan penerimaan afinitas: buka tab Afinitas di profil sendiri.
            "affinity_request", "affinity_accepted" -> scope.launch {
                try {
                    val mine = authGate.call { token -> AuthApi.me(token) }.publicId?.toString()?.toIntOrNull()
                    if (mine != null) myProfile = mine
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(pesanGalat(e))
                }
            }
            "comment_reply", "comment_like" -> {
                val thread = item.commentThread
                val number = item.episodeNumber
                if (slug == null || thread == null || number == null) toast(gone)
                else scope.launch {
                    try {
                        val episode = AnimeApi.getEpisodes(slug).firstOrNull { it.number == number }
                        if (episode == null) toast(gone) else comments = NotifThread(episode.id, thread)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        toast(pesanGalat(e))
                    }
                }
            }
            else -> if (slug != null) onOpenAnime(slug) else toast(gone)
        }
    }

    // Ketukan pada notifikasi HP: buka notifikasinya di sini.
    val pushTap = Push.tap
    LaunchedEffect(pushTap) {
        val target = pushTap ?: return@LaunchedEffect
        try {
            val result = authGate.call { token -> NotificationApi.getNotifications(token, 50, target.category) }
            tab = target.category
            val found = result.items.firstOrNull { it.id == target.id }
            if (found == null) {
                toast("Tujuan notifikasi ini sudah tidak tersedia.")
            } else {
                if (found.readAt == null && feeds[target.category] == null) {
                    act { token -> NotificationApi.markRead(token, listOf(found.id)) }
                }
                open(found)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(pesanGalat(e))
        }
        Push.tap = null
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BlueTheme.Bg)
                .navigationBarsPadding()
        ) {
            val feed = feeds[tab]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopIcon(kind = 0, enabled = true, onClick = onBack)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Notifikasi",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TopIcon(kind = 1, enabled = unread.of(tab) > 0 && !busy, onClick = { markAll() })
                TopIcon(kind = 2, enabled = !feed?.items.isNullOrEmpty() && !busy, onClick = { confirmClear = true })
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                NotifTabs.forEach { (key, label) ->
                    NotifTab(label, unread.of(key), tab == key) { tab = key }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BlueTheme.Deep))

            val err = error
            RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; reloadKey += 1 }) {
                when {
                    feed == null && err != null -> Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Gagal memuat: $err", color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { reloadKey += 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = BlueTheme.Cyan, contentColor = BlueTheme.Bg)
                        ) { Text("Coba lagi") }
                    }
                    feed == null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BlueTheme.Cyan)
                    }
                    feed.items.isEmpty() -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item { Box(modifier = Modifier.fillParentMaxSize()) { NotificationEmpty(tab) } }
                    }
                    else -> {
                        val now = remember(feed) { System.currentTimeMillis() }
                        androidx.compose.runtime.key(tab) {
                            LazyColumn(overscrollEffect = rememberElasticOverscroll(), modifier = Modifier.fillMaxSize()) {
                                items(feed.items, key = { row -> row.id }) { row ->
                                    NotificationRow(row, now, onClick = { open(row) }, onDelete = { remove(row) })
                                }
                                if (feed.hasMore) item(key = "more") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                        if (moreFailed) {
                                            TextButton(onClick = { scope.launch { loadMore(tab) } }) {
                                                Text("Gagal memuat. Coba lagi", color = BlueTheme.Cyan)
                                            }
                                        } else {
                                            CircularProgressIndicator(color = BlueTheme.Cyan, modifier = Modifier.size(22.dp))
                                            LaunchedEffect(feed.items.size) { loadMore(tab) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val thread = comments
        if (thread != null) NotifComments(authGate, thread) { comments = null }
        val chatTarget = chatAt
        if (chatTarget != null) {
            Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
                ChatScreen(authGate = authGate, onBack = { chatAt = null }, startId = chatTarget.takeIf { it > 0L })
            }
        }
    }

    profileId?.let { id -> UserProfileDialog(authGate, id, onClose = { profileId = null }) }
    myProfile?.let { id -> UserProfileDialog(authGate, id, startTab = 1, onClose = { myProfile = null }) }
    dm?.let { target -> ChatDialog(authGate, target.first, target.second, onClose = { dm = null; reloadKey += 1 }) }

    detail?.let { item ->
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = BlueTheme.BgAlt,
            titleContentColor = Color.White,
            textContentColor = BlueTheme.Ice,
            title = { Text(item.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) { Text(item.body) }
            },
            confirmButton = { TextButton(onClick = { detail = null }) { Text("Tutup", color = BlueTheme.Cyan) } }
        )
    }

    if (confirmClear) {
        val label = NotifTabs.first { it.first == tab }.second
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = BlueTheme.BgAlt,
            titleContentColor = Color.White,
            textContentColor = BlueTheme.Ice,
            title = { Text("Hapus semua di tab $label?") },
            text = { Text("Notifikasi di tab ini akan dihapus dan tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; clearAll() }) { Text("Hapus semua", color = BlueTheme.Cyan) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal", color = Color.White) }
            }
        )
    }
}

@Composable
private fun NotifTab(label: String, count: Int, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = if (active) BlueTheme.Cyan else BlueTheme.Soft,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
            )
            if (count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.clip(CircleShape).background(BlueTheme.Cyan).padding(horizontal = 6.dp)) {
                    Text(if (count > 99) "99+" else count.toString(), color = BlueTheme.Bg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Box(modifier = Modifier.width(36.dp).height(3.dp).clip(CircleShape).background(if (active) BlueTheme.Cyan else Color.Transparent))
    }
}

// Lembar komentar langsung: tidak membuka pemutar, jadi tidak memakai token.
@Composable
private fun NotifComments(authGate: AuthGate, target: NotifThread, onClose: () -> Unit) {
    var overlay by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TopIcon(kind = 0, enabled = true, onClick = onClose)
                Text("Komentar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                CommentSection(
                    episodeId = target.episodeId,
                    authGate = authGate,
                    onOverlay = { overlay = it },
                    thread = target.thread,
                )
            }
        }
        overlay?.invoke()
    }
}

// Ikon digambar sendiri: 0 = panah kembali, 1 = centang ganda, 2 = tempat sampah.
@Composable
private fun TopIcon(kind: Int, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (kind == 1) BlueTheme.Cyan else Color.White
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.2f.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path()
            when (kind) {
                0 -> {
                    p.moveTo(w * 0.88f, h * 0.5f)
                    p.lineTo(w * 0.14f, h * 0.5f)
                    p.moveTo(w * 0.46f, h * 0.18f)
                    p.lineTo(w * 0.14f, h * 0.5f)
                    p.lineTo(w * 0.46f, h * 0.82f)
                }
                1 -> {
                    p.moveTo(w * 0.04f, h * 0.55f)
                    p.lineTo(w * 0.27f, h * 0.78f)
                    p.lineTo(w * 0.66f, h * 0.26f)
                    p.moveTo(w * 0.52f, h * 0.7f)
                    p.lineTo(w * 0.6f, h * 0.78f)
                    p.lineTo(w * 0.97f, h * 0.26f)
                }
                else -> {
                    p.moveTo(w * 0.16f, h * 0.26f)
                    p.lineTo(w * 0.84f, h * 0.26f)
                    p.moveTo(w * 0.4f, h * 0.26f)
                    p.lineTo(w * 0.4f, h * 0.12f)
                    p.lineTo(w * 0.6f, h * 0.12f)
                    p.lineTo(w * 0.6f, h * 0.26f)
                    p.moveTo(w * 0.26f, h * 0.26f)
                    p.lineTo(w * 0.31f, h * 0.88f)
                    p.lineTo(w * 0.69f, h * 0.88f)
                    p.lineTo(w * 0.74f, h * 0.26f)
                    p.moveTo(w * 0.43f, h * 0.42f)
                    p.lineTo(w * 0.43f, h * 0.72f)
                    p.moveTo(w * 0.57f, h * 0.42f)
                    p.lineTo(w * 0.57f, h * 0.72f)
                }
            }
            drawPath(p, tint, style = stroke)
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, now: Long, onClick: () -> Unit, onDelete: () -> Unit) {
    val unread = item.readAt == null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (unread) BlueTheme.Panel else BlueTheme.BgAlt)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val poster = item.anime?.posterUrl
        val avatar = item.actor?.avatarUrl
        if (item.category == "update" && poster != null) {
            AsyncImage(
                model = poster,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(44.dp).height(60.dp).clip(RoundedCornerShape(8.dp)).background(BlueTheme.Deep)
            )
        } else {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(BlueTheme.Deep), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(22.dp)) { notifGlyph(item.type, BlueTheme.Cyan) }
                if (avatar != null) {
                    AsyncImage(model = avatar, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Ikon jenis tetap tampil walau ada foto pengguna.
                if (avatar != null) {
                    Canvas(modifier = Modifier.size(13.dp)) { notifGlyph(item.type, BlueTheme.Cyan) }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(item.title, color = if (unread) Color.White else BlueTheme.Ice, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(item.body, color = if (unread) BlueTheme.Ice else BlueTheme.Soft, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(notifTimeAgo(item.createdAt, now), color = BlueTheme.Soft, fontSize = 11.sp)
        }
        if (unread) Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(BlueTheme.Cyan))
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                drawLine(BlueTheme.Soft, Offset(0f, 0f), Offset(size.width, size.height), 2.dp.toPx(), StrokeCap.Round)
                drawLine(BlueTheme.Soft, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

// Ikon per jenis, digambar sendiri.
private fun DrawScope.notifGlyph(type: String, tint: Color) {
    val w = size.width
    val h = size.height
    val t = w * 0.09f
    val line = Stroke(width = t, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun seg(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(tint, Offset(w * x1, h * y1), Offset(w * x2, h * y2), t, StrokeCap.Round)
    fun ring(x: Float, y: Float, r: Float) = drawCircle(tint, w * r, Offset(w * x, h * y), style = line)
    fun shape(vararg points: Float, closed: Boolean = true) {
        val p = Path()
        p.moveTo(w * points[0], h * points[1])
        for (i in 2 until points.size step 2) p.lineTo(w * points[i], h * points[i + 1])
        if (closed) p.close()
        drawPath(p, tint, style = line)
    }
    fun bubble() {
        drawRoundRect(tint, Offset(w * 0.08f, h * 0.14f), Size(w * 0.84f, h * 0.56f), CornerRadius(w * 0.16f), style = line)
        seg(0.3f, 0.7f, 0.24f, 0.9f)
        seg(0.24f, 0.9f, 0.5f, 0.7f)
    }
    when (type) {
        "announcement" -> {
            shape(0.1f, 0.4f, 0.35f, 0.4f, 0.85f, 0.15f, 0.85f, 0.8f, 0.35f, 0.58f, 0.1f, 0.58f)
            seg(0.25f, 0.62f, 0.33f, 0.9f)
        }
        "direct_message" -> {
            bubble()
            seg(0.28f, 0.34f, 0.72f, 0.34f)
            seg(0.28f, 0.52f, 0.56f, 0.52f)
        }
        "comment_reply" -> bubble()
        "chat_reply" -> {
            bubble()
            shape(0.5f, 0.28f, 0.34f, 0.42f, 0.5f, 0.56f, closed = false)
            seg(0.34f, 0.42f, 0.68f, 0.42f)
        }
        "comment_like" -> shape(0.5f, 0.86f, 0.1f, 0.45f, 0.12f, 0.25f, 0.3f, 0.16f, 0.5f, 0.32f, 0.7f, 0.16f, 0.88f, 0.25f, 0.9f, 0.45f)
        "new_follower" -> {
            ring(0.38f, 0.28f, 0.18f)
            shape(0.08f, 0.88f, 0.18f, 0.62f, 0.38f, 0.55f, 0.58f, 0.62f, 0.68f, 0.88f, closed = false)
            seg(0.8f, 0.28f, 0.8f, 0.56f)
            seg(0.66f, 0.42f, 0.94f, 0.42f)
        }
        "affinity_request", "affinity_accepted" -> {
            ring(0.36f, 0.5f, 0.26f)
            ring(0.64f, 0.5f, 0.26f)
        }
        "schedule_changed" -> {
            ring(0.5f, 0.5f, 0.4f)
            seg(0.5f, 0.26f, 0.5f, 0.5f)
            seg(0.5f, 0.5f, 0.68f, 0.6f)
        }
        else -> shape(0.22f, 0.14f, 0.86f, 0.5f, 0.22f, 0.86f)
    }
}

@Composable
private fun NotificationEmpty(tab: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.notif_empty),
            contentDescription = null,
            modifier = Modifier.size(280.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (tab) {
                "system" -> "Belum ada pemberitahuan sistem."
                "update" -> "Belum ada update anime terbaru."
                else -> "Belum ada aktivitas baru."
            },
            color = BlueTheme.Soft,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
