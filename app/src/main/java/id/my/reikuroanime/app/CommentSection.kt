package id.my.reikuroanime.app

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.input.pointer.pointerInput

// Background penulis di belakang komentar. Video hanya jalan kalau kartunya terlihat.
@Composable
private fun CsCommentCard(background: ProfileBackground?, play: Boolean, content: @Composable () -> Unit) {
    if (background == null) {
        content()
        return
    }
    var visible by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .onGloballyPositioned { visible = it.boundsInWindow().height > 0f }
    ) {
        BackgroundView(background, Modifier.matchParentSize(), play && visible && !LiteMode.commentStill)
        Box(modifier = Modifier.matchParentSize().background(Color(0xA6000000)))
        Box(modifier = Modifier.padding(10.dp)) { content() }
    }
}

private val CsCard = Color(0xFF0A2E63)
private val CsSoft = Color(0xFF9AAAC0)
private val CsGold = Color(0xFF2563EB)
private val CsLine = Color(0xFF163A5F)
private val CsSheet = Color(0xFF071B38)

private const val CS_MAX_LENGTH = 1000
private const val CS_MAX_DEPTH = 7

// Ikon pesawat kertas (garis), digambar dengan Canvas.
@Composable
private fun CsSendIcon(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val p = Path()
        p.moveTo(w * 0.92f, h * 0.08f)
        p.lineTo(w * 0.08f, h * 0.44f)
        p.lineTo(w * 0.42f, h * 0.58f)
        p.lineTo(w * 0.58f, h * 0.92f)
        p.close()
        p.moveTo(w * 0.92f, h * 0.08f)
        p.lineTo(w * 0.42f, h * 0.58f)
        drawPath(path = p, color = color, style = Stroke(width = w * 0.09f))
    }
}

// Waktu relatif dari teks ISO 8601 UTC. Kosong kalau gagal dibaca.
private fun CsTimeAgo(iso: String): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        val t = fmt.parse(iso.take(19))?.time ?: return ""
        val sec = (System.currentTimeMillis() - t) / 1000L
        when {
            sec < 60L -> "baru saja"
            sec < 3600L -> (sec / 60L).toString() + " menit lalu"
            sec < 86400L -> (sec / 3600L).toString() + " jam lalu"
            sec < 2592000L -> (sec / 86400L).toString() + " hari lalu"
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(t))
        }
    } catch (e: Exception) {
        ""
    }
}

// Foto bulat; kalau tidak ada foto, huruf pertama nama.
@Composable
private fun CsAvatar(name: String, url: String?) {
    if (url.isNullOrBlank()) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(CsLine),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape)
        )
    }
}

// Ikon titik tiga vertikal digambar dengan Canvas.
@Composable
private fun CsMoreIcon() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val r = size.width * 0.09f
        val x = size.width / 2f
        drawCircle(color = CsSoft, radius = r, center = Offset(x, size.height * 0.2f))
        drawCircle(color = CsSoft, radius = r, center = Offset(x, size.height * 0.5f))
        drawCircle(color = CsSoft, radius = r, center = Offset(x, size.height * 0.8f))
    }
}

@Composable
private fun CsHeartIcon(filled: Boolean) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val p = Path()
        p.moveTo(w * 0.5f, h * 0.88f)
        p.cubicTo(w * 0.0f, h * 0.55f, w * 0.1f, h * 0.12f, w * 0.3f, h * 0.12f)
        p.cubicTo(w * 0.42f, h * 0.12f, w * 0.5f, h * 0.2f, w * 0.5f, h * 0.28f)
        p.cubicTo(w * 0.5f, h * 0.2f, w * 0.58f, h * 0.12f, w * 0.7f, h * 0.12f)
        p.cubicTo(w * 0.9f, h * 0.12f, w * 1.0f, h * 0.55f, w * 0.5f, h * 0.88f)
        p.close()
        if (filled) {
            drawPath(path = p, color = CsGold)
        } else {
            drawPath(path = p, color = CsSoft, style = Stroke(width = w * 0.09f))
        }
    }
}

// Maksimal 3 foto penyuka kecil yang saling menumpuk.
@Composable
private fun CsLikers(likers: List<CommentLiker>) {
    Box {
        likers.take(3).forEachIndexed { i, l ->
            Box(
                modifier = Modifier
                    .padding(start = (i * 12).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(CsLine),
                contentAlignment = Alignment.Center
            ) {
                if (l.avatarUrl.isNullOrBlank()) {
                    Text(
                        text = l.displayName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    AsyncImage(
                        model = l.avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CsCommentRow(
    item: CommentItem,
    authGate: AuthGate,
    isMine: Boolean,
    repliesOpen: Boolean,
    onReply: () -> Unit,
    onToggleReplies: () -> Unit,
    onReport: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLike: () -> Unit,
    indentDepth: Int = item.depth,
    isPanelParent: Boolean = false,
    play: Boolean = true,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    if (profileOpen) UserProfileSheet(authGate, item.author.publicId ?: 0) { profileOpen = false }
    val a = item.author
    val metaParts = ArrayList<String>()
    if (a.publicId != null) metaParts.add("ID " + a.publicId)
    val ago = CsTimeAgo(item.createdAt)
    if (ago.isNotEmpty()) metaParts.add(if (item.edited) ago + " (diedit)" else ago)

    CsCommentCard(item.author.background, play && !profileOpen) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val levels = minOf(indentDepth, 4)
                for (lv in 1..levels) {
                    val x = (lv * 14 - 7).dp.toPx()
                    drawLine(
                        color = CsLine,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2f
                    )
                }
            }
            .padding(start = (minOf(indentDepth, 4) * 14).dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = (if (a.borderCode == null) Modifier.clip(CircleShape) else Modifier).clickable { profileOpen = true }) {
            val border = a.borderCode
            if (border != null) DecorAvatar(border, a.avatarUrl, 34.dp, a.displayName, CsLine)
            else CsAvatar(name = a.displayName, url = a.avatarUrl)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(modifier = Modifier.clickable { profileOpen = true }) { NameText(a.nameEffect, a.displayName, 14.sp) }
            val tid = a.titleId
            val tname = a.titleName
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LevelPlate(a.level, small = true)
                if (a.developer) {
                    DeveloperPlate(small = true)
                } else if (tid != null && tname != null) {
                    TitlePlate(tname, small = true, penuh = true)
                }
            }
            Text(
                text = metaParts.joinToString(" | "),
                color = CsSoft,
                fontSize = 11.sp
            )
            Text(
                text = item.body,
                color = Color(0xFFB9E5FF),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable { onLike() }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CsHeartIcon(item.likedByMe)
                    Text(
                        text = item.likeCount.toString(),
                        color = if (item.likedByMe) CsGold else CsSoft,
                        fontSize = 12.sp
                    )
                }
                if (item.likers.isNotEmpty()) {
                    CsLikers(item.likers)
                }
                if (!isPanelParent && item.depth < CS_MAX_DEPTH) {
                    Text(
                        text = "Reply",
                        color = CsGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onReply() }
                    )
                }
                if (!isPanelParent && item.replyCount > 0) {
                    Text(
                        text = if (repliesOpen) "Sembunyikan balasan"
                        else "Lihat " + item.replyCount + " balasan",
                        color = CsSoft,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onToggleReplies() }
                    )
                }
            }
        }
        Box {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center
            ) { CsMoreIcon() }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.background(CsCard)
            ) {
                if (!isPanelParent && item.depth < CS_MAX_DEPTH) {
                    DropdownMenuItem(
                        text = { Text("Reply", color = Color.White) },
                        onClick = {
                            menuOpen = false
                            onReply()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Laporkan", color = Color.White) },
                    onClick = {
                        menuOpen = false
                        onReport()
                    }
                )
                if (isMine) {
                    DropdownMenuItem(
                        text = { Text("Edit", color = Color.White) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = CsGold) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
    }
}

// Meratakan komentar utama + balasan yang dibuka (induk, lalu anak-anaknya).
private fun csFlatten(
    roots: List<CommentItem>,
    open: Set<String>,
    map: Map<String, List<CommentItem>>,
): List<CommentItem> {
    val out = ArrayList<CommentItem>()
    fun add(c: CommentItem, guard: Int) {
        out.add(c)
        if (guard < 20 && c.id in open) {
            map[c.id].orEmpty().forEach { add(it, guard + 1) }
        }
    }
    roots.forEach { add(it, 0) }
    return out
}

// Panel Edit Komentar dari bawah layar. Teks punya keadaan sendiri (tidak memakai kolom utama).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CsEditSheet(
    name: String,
    avatarUrl: String?,
    initialText: String,
    sending: Boolean,
    onDismiss: () -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    val sendingNow by rememberUpdatedState(sending)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { v -> v != SheetValue.Hidden || !sendingNow }
    )
    var tfv by remember {
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
    }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val canSave = tfv.text.isNotBlank() && !sending

    LaunchedEffect(Unit) {
        delay(200)
        try {
            focusRequester.requestFocus()
        } catch (e: IllegalStateException) {
            // Fokus gagal; pengguna tetap bisa mengetuk kolom.
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!sending) onDismiss() },
        sheetState = sheetState,
        containerColor = CsSheet,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit Komentar",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !sending) { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        drawLine(color = Color.White, start = Offset(0f, 0f), end = Offset(w, w), strokeWidth = 4f)
                        drawLine(color = Color.White, start = Offset(w, 0f), end = Offset(0f, w), strokeWidth = 4f)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CsAvatar(name = name, url = avatarUrl)
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = "Mengedit komentar", color = CsSoft, fontSize = 13.sp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Komentar",
                    color = if (focused) CsGold else CsSoft,
                    fontSize = 12.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CsCard)
                        .border(1.5.dp, if (focused) CsGold else CsLine, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    BasicTextField(
                        value = tfv,
                        onValueChange = { nv ->
                            if (nv.text.length <= CS_MAX_LENGTH) {
                                tfv = nv
                                onTextChange(nv.text)
                            }
                        },
                        enabled = !sending,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(CsGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = tfv.text.length.toString() + "/" + CS_MAX_LENGTH + " karakter",
                        color = CsSoft,
                        fontSize = 12.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (sending) 0.4f else 1f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, CsLine, RoundedCornerShape(24.dp))
                        .clickable(enabled = !sending) { onDismiss() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Batal", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (canSave) 1f else 0.4f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CsGold)
                        .clickable(enabled = canSave) { onSave() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Simpan", color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    text = "Perubahan akan langsung terlihat setelah disimpan",
                    color = CsSoft,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// Bagian komentar di bawah Episode List. Semua keadaan ada di sini.
@Composable
fun CommentSection(
    episodeId: String,
    authGate: AuthGate,
    onOverlay: ((@Composable () -> Unit)?) -> Unit = {},
    thread: List<String>? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestEpisode by rememberUpdatedState(episodeId)

    var items by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var loadingMore by remember { mutableStateOf(false) }
    var myUserId by remember { mutableStateOf<String?>(null) }

    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<CommentItem?>(null) }
    var sending by remember { mutableStateOf(false) }

    var openReplies by remember { mutableStateOf<Set<String>>(emptySet()) }
    var repliesMap by remember { mutableStateOf<Map<String, List<CommentItem>>>(emptyMap()) }
    var repliesLoading by remember { mutableStateOf<Set<String>>(emptySet()) }

    var reportTarget by remember { mutableStateOf<CommentItem?>(null) }
    var reporting by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CommentItem?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<CommentItem?>(null) }
    var editText by remember { mutableStateOf("") }
    var likeBusy by remember { mutableStateOf<Set<String>>(emptySet()) }
    var panelStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var panelDraft by remember { mutableStateOf("") }
    var panelClosing by remember { mutableStateOf(false) }

    // Memuat dengan token (supaya likedByMe terisi); kalau gagal, coba tanpa token.
    suspend fun fetchPage(ep: String, pg: Int): CommentPage? {
        val withToken = try {
            authGate.call { token -> CommentApi.load(ep, pg, token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return withToken ?: CommentApi.load(ep, pg)
    }

    suspend fun fetchReplies(id: String): List<CommentItem>? {
        val withToken = try {
            authGate.call { token -> CommentApi.replies(id, token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return withToken ?: CommentApi.replies(id)
    }

    // Id akun yang sedang masuk, hanya untuk menampilkan menu Hapus. Kalau gagal, dibiarkan kosong.
    LaunchedEffect(Unit) {
        try {
            val account = authGate.call { token -> AuthApi.me(token) }
            myUserId = account.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Menu Hapus tidak muncul; komentar tetap bisa dibaca dan dikirim.
        }
    }

    // Memuat ulang tiap ganti episode (atau saat "Coba lagi").
    LaunchedEffect(episodeId, reloadKey) {
        loading = true
        failed = false
        items = emptyList()
        total = 0
        page = 1
        openReplies = emptySet()
        repliesMap = emptyMap()
        repliesLoading = emptySet()
        panelStack = emptyList()
        panelDraft = ""
        panelClosing = false
        replyTo = null
        draft = ""
        editTarget = null
        val p = fetchPage(episodeId, 1)
        if (p == null) {
            failed = true
        } else {
            items = p.items
            total = p.total
            page = p.page
        }
        loading = false
    }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    suspend fun loadReplies(commentId: String) {
        val ep = episodeId
        repliesLoading = repliesLoading + commentId
        val r = fetchReplies(commentId)
        if (ep == latestEpisode) {
            if (r != null) {
                val n = r.size
                fun upd(c: CommentItem): CommentItem {
                    return if (c.id == commentId) c.copy(replyCount = n) else c
                }
                items = items.map { upd(it) }
                repliesMap = repliesMap.mapValues { e -> e.value.map { upd(it) } } + (commentId to r)
            }
            repliesLoading = repliesLoading - commentId
        }
    }

    fun toggleReplies(commentId: String) {
        if (commentId in openReplies) {
            openReplies = openReplies - commentId
        } else {
            openReplies = openReplies + commentId
            if (commentId !in repliesMap) {
                scope.launch { loadReplies(commentId) }
            }
        }
    }

    fun loadMore() {
        if (loadingMore) return
        val ep = episodeId
        val next = page + 1
        loadingMore = true
        scope.launch {
            try {
                val p = fetchPage(ep, next)
                if (p != null && ep == latestEpisode) {
                    val known = items.map { it.id }.toSet()
                    items = items + p.items.filter { it.id !in known }
                    page = p.page
                    total = p.total
                } else if (p == null) {
                    toast("Gagal memuat komentar lagi.")
                }
            } finally {
                loadingMore = false
            }
        }
    }

    fun send(parentId: String? = null) {
        val text = (if (parentId == null) draft else panelDraft).trim()
        if (text.isEmpty() || sending) return
        val ep = episodeId
        sending = true
        scope.launch {
            try {
                when (val r = authGate.call { token -> CommentApi.post(token, ep, text, parentId) }) {
                    is CommentPostResult.Done -> {
                        if (ep == latestEpisode) {
                            if (parentId == null) {
                                draft = ""
                                items = listOf(r.comment) + items
                                total = total + 1
                            } else {
                                panelDraft = ""
                                loadReplies(parentId)
                            }
                        }
                    }
                    is CommentPostResult.Failed -> toast(r.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                toast(e.message ?: "Komentar tidak bisa dikirim.")
            } catch (e: Exception) {
                toast("Komentar tidak bisa dikirim. Periksa koneksi.")
            } finally {
                sending = false
            }
        }
    }

    fun removeLocal(target: CommentItem) {
        val gone = HashSet<String>()
        fun collect(id: String) {
            if (!gone.add(id)) return
            repliesMap[id].orEmpty().forEach { collect(it.id) }
        }
        collect(target.id)
        val pid = target.parentId
        fun dec(c: CommentItem): CommentItem {
            if (c.id != pid) return c
            return c.copy(replyCount = if (c.replyCount > 0) c.replyCount - 1 else 0)
        }
        if (pid == null) {
            items = items.filter { it.id != target.id }
            total = if (total > 0) total - 1 else 0
        } else {
            items = items.map { dec(it) }
            repliesMap = repliesMap.mapValues { e ->
                e.value.filter { it.id != target.id }.map { dec(it) }
            }
        }
        openReplies = openReplies - gone
        panelStack = panelStack.filter { it !in gone }
        repliesMap = repliesMap.filterKeys { it !in gone }
        val rid = replyTo?.id
        if (rid != null && rid in gone) replyTo = null
        val eid = editTarget?.id
        if (eid != null && eid in gone) {
            editTarget = null
            editText = ""
        }
    }

    fun startEdit(c: CommentItem) {
        editTarget = c
        replyTo = null
        editText = c.body
    }

    fun cancelEdit() {
        editTarget = null
        editText = ""
    }

    fun replaceLocal(updated: CommentItem) {
        fun upd(c: CommentItem): CommentItem {
            return if (c.id == updated.id) updated.copy(replyCount = c.replyCount) else c
        }
        if (updated.parentId == null) {
            items = items.map { upd(it) }
        } else {
            repliesMap = repliesMap.mapValues { e -> e.value.map { upd(it) } }
        }
    }

    fun saveEdit() {
        val edited = editTarget ?: return
        val text = editText.trim()
        if (text.isEmpty() || sending) return
        if (text == edited.body) {
            cancelEdit()
            return
        }
        val ep = episodeId
        sending = true
        scope.launch {
            try {
                when (val r = authGate.call { token -> CommentApi.update(token, edited.id, text) }) {
                    is CommentUpdateResult.Done -> {
                        if (ep == latestEpisode) {
                            replaceLocal(r.comment)
                            editTarget = null
                            editText = ""
                        }
                    }
                    is CommentUpdateResult.Failed -> toast(r.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                toast(e.message ?: "Komentar tidak bisa diubah.")
            } catch (e: Exception) {
                toast("Komentar tidak bisa diubah. Periksa koneksi.")
            } finally {
                sending = false
            }
        }
    }

    fun patchLike(id: String, liked: Boolean, count: Int?) {
        fun upd(c: CommentItem): CommentItem {
            if (c.id != id) return c
            val n = count ?: (if (liked) c.likeCount + 1 else if (c.likeCount > 0) c.likeCount - 1 else 0)
            return c.copy(likedByMe = liked, likeCount = n)
        }
        items = items.map { upd(it) }
        repliesMap = repliesMap.mapValues { e -> e.value.map { upd(it) } }
    }

    fun toggleLike(c: CommentItem) {
        if (c.id in likeBusy) return
        val wasLiked = c.likedByMe
        val before = c.likeCount
        val ep = episodeId
        likeBusy = likeBusy + c.id
        patchLike(c.id, !wasLiked, null)
        scope.launch {
            var msg: String? = null
            try {
                val r = authGate.call { token ->
                    if (wasLiked) CommentApi.unlike(token, c.id) else CommentApi.like(token, c.id)
                }
                when (r) {
                    is CommentLikeResult.Done -> {
                        if (ep == latestEpisode) patchLike(c.id, !wasLiked, r.likeCount)
                    }
                    is CommentLikeResult.Failed -> {
                        msg = r.message
                        patchLike(c.id, wasLiked, before)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                msg = e.message ?: "Suka tidak bisa diproses."
                patchLike(c.id, wasLiked, before)
            } catch (e: Exception) {
                msg = "Suka tidak bisa diproses. Periksa koneksi."
                patchLike(c.id, wasLiked, before)
            } finally {
                likeBusy = likeBusy - c.id
            }
            if (msg != null) toast(msg)
        }
    }

        fun findComment(id: String): CommentItem? {
        val top = items.firstOrNull { it.id == id }
        if (top != null) return top
        for (l in repliesMap.values) {
            val f = l.firstOrNull { it.id == id }
            if (f != null) return f
        }
        return null
    }

    fun openPanel(c: CommentItem) {
        if (panelClosing) return
        panelDraft = ""
        panelStack = panelStack + c.id
        if (c.id !in repliesMap) {
            if (c.replyCount == 0) {
                repliesMap = repliesMap + (c.id to emptyList())
            } else {
                scope.launch { loadReplies(c.id) }
            }
        }
    }

    fun closePanel() {
        if (panelStack.isEmpty() || panelClosing) return
        panelClosing = true
        scope.launch {
            delay(260)
            panelStack = panelStack.dropLast(1)
            panelDraft = ""
            panelClosing = false
        }
    }

    // Dari notifikasi: buka utas sampai komentar yang dituju.
    var threadDone by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (thread.isNullOrEmpty() || loading || failed || threadDone) return@LaunchedEffect
        threadDone = true
        var tries = 0
        while (items.none { it.id == thread[0] } && items.size < total && tries < 20) {
            val next = try {
                fetchPage(episodeId, page + 1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } ?: break
            val known = items.map { it.id }.toSet()
            items = items + next.items.filter { it.id !in known }
            page = next.page
            total = next.total
            tries++
        }
        var stack = emptyList<String>()
        for (id in thread) {
            val found = findComment(id) ?: break
            if (id !in repliesMap) {
                try {
                    loadReplies(found.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    break
                }
            }
            stack = stack + id
        }
        if (stack.isEmpty()) toast("Komentar tidak ditemukan.") else panelStack = stack
    }

    BackHandler(enabled = panelStack.isNotEmpty()) { closePanel() }

    val panelContent: @Composable () -> Unit = {
        panelStack.forEachIndexed { idx, pid ->
            key(pid) {
                val vs = remember { MutableTransitionState(false) }
                vs.targetState = !(panelClosing && idx == panelStack.lastIndex)
                AnimatedVisibility(
                    visibleState = vs,
                    modifier = Modifier.fillMaxSize(),
                    enter = slideInHorizontally(animationSpec = tween(240), initialOffsetX = { w -> w }),
                    exit = slideOutHorizontally(animationSpec = tween(240), targetOffsetX = { w -> w })
                ) {
                    val parent = findComment(pid)
                    if (parent != null) {
                        val kids = repliesMap[pid].orEmpty()
                        val canSendP = panelDraft.isNotBlank() && !sending
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF000000))
                                .pointerInput(pid) {
                                    var acc = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { acc = 0f },
                                        onDragEnd = {
                                            if (acc > 120f && idx == panelStack.lastIndex) closePanel()
                                        },
                                        onDragCancel = { acc = 0f },
                                        onHorizontalDrag = { _, d -> acc += d }
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable { closePanel() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(20.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val p = Path()
                                        p.moveTo(w * 0.62f, h * 0.15f)
                                        p.lineTo(w * 0.28f, h * 0.5f)
                                        p.lineTo(w * 0.62f, h * 0.85f)
                                        drawPath(path = p, color = Color.White, style = Stroke(width = w * 0.12f))
                                    }
                                }
                                Text(
                                    text = "Balasan",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CsCommentRow(
                                    item = parent,
                                    isMine = myUserId != null && parent.author.id == myUserId,
                                    repliesOpen = false,
                                    onReply = { },
                                    onToggleReplies = { },
                                    onReport = { reportTarget = parent },
                                    onEdit = { startEdit(parent) },
                                    onDelete = { deleteTarget = parent },
                                    authGate = authGate,
                                    onLike = { toggleLike(parent) },
                                    indentDepth = 0,
                                    isPanelParent = true,
                                    play = idx == panelStack.lastIndex
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CsLine))
                                if (pid in repliesLoading && kids.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = CsGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    }
                                } else if (kids.isEmpty()) {
                                    Text(text = "Belum ada balasan.", color = CsSoft, fontSize = 13.sp)
                                } else {
                                    kids.forEach { c ->
                                        CsCommentRow(
                                            item = c,
                                            isMine = myUserId != null && c.author.id == myUserId,
                                            repliesOpen = false,
                                            onReply = { openPanel(c) },
                                            onToggleReplies = { openPanel(c) },
                                            onReport = { reportTarget = c },
                                            onEdit = { startEdit(c) },
                                            onDelete = { deleteTarget = c },
                                            authGate = authGate,
                                            onLike = { toggleLike(c) },
                                            indentDepth = 0,
                                            play = idx == panelStack.lastIndex
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .imePadding()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(CsCard)
                                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (panelDraft.isEmpty()) {
                                            Text(text = "Tulis balasan...", color = CsSoft, fontSize = 14.sp)
                                        }
                                        BasicTextField(
                                            value = panelDraft,
                                            onValueChange = { if (it.length <= CS_MAX_LENGTH) panelDraft = it },
                                            enabled = !sending,
                                            maxLines = 4,
                                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                            cursorBrush = SolidColor(CsGold),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .alpha(if (canSendP) 1f else 0.4f)
                                            .clip(CircleShape)
                                            .background(CsGold)
                                            .clickable(enabled = canSendP) { send(pid) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (sending) {
                                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            CsSendIcon(Color.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(episodeId) {
        onOverlay(panelContent)
        onDispose { onOverlay(null) }
    }

    val canSend = draft.isNotBlank() && !sending

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "$total Comments",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Aturan Komunitas: jaga sopan santun. Spam dan komentar tidak pantas bisa dilaporkan.",
            color = CsSoft,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )

        

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(CsCard)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (draft.isEmpty()) {
                    Text(text = "Tambahkan komentar...", color = CsSoft, fontSize = 14.sp)
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { if (it.length <= CS_MAX_LENGTH) draft = it },
                    enabled = !sending,
                    maxLines = 4,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(CsGold),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .alpha(if (canSend) 1f else 0.4f)
                    .clip(CircleShape)
                    .background(CsGold)
                    .clickable(enabled = canSend) { send() },
                contentAlignment = Alignment.Center
            ) {
                if (sending) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    CsSendIcon(Color.Black)
                }
            }
        }
        if (draft.isNotEmpty()) {
            Text(
                text = draft.length.toString() + "/" + CS_MAX_LENGTH,
                color = CsSoft,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CsGold, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        } else if (failed) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "Komentar gagal dimuat.", color = CsSoft, fontSize = 13.sp)
                Text(
                    text = "Coba lagi",
                    color = CsGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { reloadKey = reloadKey + 1 }
                )
            }
        } else if (items.isEmpty()) {
            Text(
                text = "Belum ada komentar. Jadilah yang pertama.",
                color = CsSoft,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            items.forEach { c ->
                CsCommentRow(
                    item = c,
                    isMine = myUserId != null && c.author.id == myUserId,
                    repliesOpen = false,
                    onReply = { openPanel(c) },
                    onToggleReplies = { openPanel(c) },
                    onReport = { reportTarget = c },
                    onEdit = { startEdit(c) },
                    onDelete = { deleteTarget = c },
                    authGate = authGate,
                    onLike = { toggleLike(c) },
                    play = panelStack.isEmpty()
                )
            }
            if (items.size < total) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                    if (loadingMore) {
                        CircularProgressIndicator(color = CsGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "Muat lagi",
                            color = CsGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { loadMore() }.padding(8.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    val et = editTarget
    if (et != null) {
        CsEditSheet(
            name = et.author.displayName,
            avatarUrl = et.author.avatarUrl,
            initialText = editText,
            sending = sending,
            onDismiss = { cancelEdit() },
            onTextChange = { editText = it },
            onSave = { saveEdit() }
        )
    }

    val rt = reportTarget
    if (rt != null) {
        ReportCommentDialog(
            sending = reporting,
            onCancel = { reportTarget = null },
            onSend = { category ->
                reporting = true
                scope.launch {
                    val msg = try {
                        when (val r = authGate.call { token -> ReportApi.sendComment(token, category, rt.id) }) {
                            is ReportResult.Sent -> "Laporan terkirim. Terima kasih."
                            is ReportResult.Failed -> r.message
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: ApiException) {
                        e.message ?: "Gagal mengirim laporan."
                    } catch (e: Exception) {
                        "Gagal mengirim laporan. Periksa koneksi."
                    } finally {
                        reporting = false
                    }
                    reportTarget = null
                    toast(msg)
                }
            }
        )
    }

    val dt = deleteTarget
    if (dt != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            containerColor = CsCard,
            titleContentColor = Color.White,
            textContentColor = CsSoft,
            title = { Text("Hapus komentar?") },
            text = { Text("Komentar ini dan semua balasannya akan dihapus permanen.") },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        scope.launch {
                            var msg: String? = null
                            try {
                                when (val r = authGate.call { token -> CommentApi.delete(token, dt.id) }) {
                                    is CommentDeleteResult.Done -> removeLocal(dt)
                                    is CommentDeleteResult.Failed -> msg = r.message
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: ApiException) {
                                msg = e.message ?: "Komentar tidak bisa dihapus."
                            } catch (e: Exception) {
                                msg = "Komentar tidak bisa dihapus. Periksa koneksi."
                            } finally {
                                deleting = false
                            }
                            deleteTarget = null
                            if (msg != null) toast(msg)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = CsGold,
                        disabledContentColor = CsSoft
                    )
                ) { Text(if (deleting) "Menghapus..." else "Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { deleteTarget = null },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = CsSoft,
                        disabledContentColor = Color(0xFF64748B)
                    )
                ) { Text("Batal") }
            }
        )
    }
}
