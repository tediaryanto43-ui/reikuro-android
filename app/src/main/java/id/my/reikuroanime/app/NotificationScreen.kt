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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val NotifUnreadBg = Color(0xFF0A2E63)
private val NotifReadBg = Color(0xFF071B38)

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

@Composable
fun NotificationScreen(
    authGate: AuthGate,
    onBack: () -> Unit,
    onOpenAnime: (String) -> Unit,
    onUnreadChanged: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<NotificationItem>>(emptyList()) }
    var unread by remember { mutableStateOf(0) }
    var reloadKey by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val toast = { message: String ->
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val setUnread = { count: Int ->
        unread = count
        onUnreadChanged(count)
    }

    BackHandler(onBack = onBack)

    var refreshing by remember { mutableStateOf(false) }
    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(reloadKey) {
        if (!refreshing) loading = true
        error = null
        try {
            val result = authGate.call { token -> NotificationApi.getNotifications(token) }
            items = result.items
            setUnread(result.unreadCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (refreshing) toastGalat(refreshCtx, pesanGalat(e)) else error = pesanGalat(e)
        }
        loading = false
        refreshing = false
    }

    val markAll = {
        if (!busy && unread > 0) {
            scope.launch {
                busy = true
                try {
                    authGate.call { token -> NotificationApi.markRead(token) }
                    items = items.map { row ->
                        if (row.readAt == null) row.copy(readAt = "read") else row
                    }
                    setUnread(0)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(pesanGalat(e))
                }
                busy = false
            }
        }
        Unit
    }

    val clearAll = {
        if (!busy) {
            scope.launch {
                busy = true
                try {
                    authGate.call { token -> NotificationApi.deleteAll(token) }
                    items = emptyList()
                    setUnread(0)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(pesanGalat(e))
                }
                busy = false
            }
        }
        Unit
    }

    val openItem = { item: NotificationItem ->
        scope.launch {
            if (item.readAt == null) {
                items = items.map { row ->
                    if (row.id == item.id) row.copy(readAt = "read") else row
                }
                setUnread((unread - 1).coerceAtLeast(0))
                try {
                    authGate.call { token -> NotificationApi.markRead(token, listOf(item.id)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Gagal menandai tidak menghalangi membuka anime.
                }
            }
            val target = item.anime
            if (target != null) onOpenAnime(target.slug)
        }
        Unit
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
            .navigationBarsPadding()
    ) {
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
            TopIcon(kind = 1, enabled = unread > 0 && !busy, onClick = markAll)
            TopIcon(kind = 2, enabled = items.isNotEmpty() && !busy, onClick = { confirmClear = true })
        }

        val err = error
        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; reloadKey += 1 }) {
when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HomeGold)
                }
            }
            err != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Gagal memuat: $err",
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { reloadKey += 1 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HomeGold,
                            contentColor = Color(0xFF1A1200)
                        )
                    ) {
                        Text("Coba lagi")
                    }
                }
            }
            items.isEmpty() -> LazyColumn(modifier = Modifier.fillMaxSize()) { item { Box(modifier = Modifier.fillParentMaxSize()) { NotificationEmpty() } } }
            else -> {
                val now = remember(items) { System.currentTimeMillis() }
                LazyColumn(overscrollEffect = rememberElasticOverscroll(), modifier = Modifier.fillMaxSize()) {
                    items(items, key = { row -> row.id }) { row ->
                        NotificationRow(item = row, now = now, onClick = { openItem(row) })
                    }
                }
            }
        }
}
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Color(0xFF1E1E1E),
            titleContentColor = Color.White,
            textContentColor = HomeDim,
            title = { Text("Bersihkan notifikasi?") },
            text = { Text("Semua notifikasi akan dihapus dan tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    clearAll()
                }) {
                    Text("Bersihkan", color = HomeGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Batal", color = Color.White)
                }
            }
        )
    }
}

// Ikon digambar sendiri: 0 = panah kembali, 1 = centang ganda, 2 = tempat sampah.
@Composable
private fun TopIcon(kind: Int, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (kind == 1) HomeGold else Color.White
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
private fun NotificationRow(item: NotificationItem, now: Long, onClick: () -> Unit) {
    val unread = item.readAt == null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (unread) NotifUnreadBg else NotifReadBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(HomeCard)
        ) {
            val poster = item.anime?.posterUrl
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.body,
                color = if (unread) Color.White else HomeDim,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = notifTimeAgo(item.createdAt, now), color = HomeDim, fontSize = 11.sp)
        }
        if (unread) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(HomeGold)
            )
        }
    }
}

@Composable
private fun NotificationEmpty() {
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
            text = "Notifikasi akan muncul di sini",
            color = HomeDim,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
