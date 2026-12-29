package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class UpInfo(
    val publicId: Int = 0,
    val displayName: String = "Pengguna",
    val username: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val level: Int = 1,
    val titleName: String? = null,
    val developer: Boolean = false,
    val background: ProfileBackground? = null,
    val joinedAt: String = "",
    val joinedDays: Int = 0,
    val online: Boolean? = null,
    val borderCode: String? = null,
    val nameEffect: String? = null,
    val entranceCode: String? = null,
)

@Serializable
data class UpStats(val followers: Int = 0, val following: Int = 0, val loves: Int = 0, val episodes: Int = 0, val anime: Int = 0, val watchSeconds: Int = 0)

@Serializable
data class UpOverview(val likes: Int = 0, val dislikes: Int = 0, val comments: Int = 0)

@Serializable
data class UpSocial(val isFollowing: Boolean = false, val isLoved: Boolean = false, val followers: Int = 0, val following: Int = 0, val loves: Int = 0)

@Serializable
data class UpData(val isMe: Boolean = false, val isFollowing: Boolean = false, val isLoved: Boolean = false, val isBlocked: Boolean = false, val followsMe: Boolean = false, val profile: UpInfo = UpInfo(), val stats: UpStats = UpStats(), val overview: UpOverview = UpOverview())

@Serializable
data class UpAnime(val id: String, val title: String = "", val synopsis: String? = null, val posterUrl: String? = null, val totalEpisodes: Int? = null, val rating: Double? = null)

@Serializable
data class UpAnimePage(val hasMore: Boolean = false, val items: List<UpAnime> = emptyList())

@Serializable
data class UpComment(val id: String, val body: String = "", val isReply: Boolean = false, val animeTitle: String = "", val posterUrl: String? = null)

@Serializable
data class UpCommentPage(val hasMore: Boolean = false, val items: List<UpComment> = emptyList())

@Serializable
data class UpReportBody(val reason: String, val note: String? = null)

private object UpApi {
    val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    suspend inline fun <reified T> get(token: String, path: String): T {
        val response = client.get("https://api.reikuroanime.my.id" + path) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 404) throw ApiException("Pengguna tidak ditemukan.", code)
        if (code !in 200..299) throw ApiException("Gagal memuat (kode " + code + ").", code)
        return response.body<T>()
    }

    suspend fun block(token: String, path: String, on: Boolean) {
        val url = "https://api.reikuroanime.my.id" + path
        val auth = "Bearer " + token
        val response = if (on) client.put(url) { header(HttpHeaders.Authorization, auth) }
            else client.delete(url) { header(HttpHeaders.Authorization, auth) }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 429) throw ApiException("Terlalu sering. Coba lagi nanti.", code)
        if (code !in 200..299) throw ApiException("Gagal menyimpan (kode " + code + ").", code)
    }

    suspend fun report(token: String, path: String, body: UpReportBody) {
        val response = client.post("https://api.reikuroanime.my.id" + path) {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 409) throw ApiException("Laporan untuk pengguna ini masih diproses.", code)
        if (code == 429) throw ApiException("Terlalu banyak laporan. Coba lagi nanti.", code)
        if (code !in 200..299) throw ApiException("Gagal mengirim (kode " + code + ").", code)
    }

    // on = true: PUT (aktifkan), false: DELETE (batalkan).
    suspend fun social(token: String, path: String, on: Boolean): UpSocial {
        val url = "https://api.reikuroanime.my.id" + path
        val auth = "Bearer " + token
        val response = if (on) client.put(url) { header(HttpHeaders.Authorization, auth) }
            else client.delete(url) { header(HttpHeaders.Authorization, auth) }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 429) throw ApiException("Terlalu sering. Coba lagi nanti.", code)
        if (code !in 200..299) throw ApiException("Gagal menyimpan (kode " + code + ").", code)
        return response.body<UpSocial>()
    }
}

private val UpYellow = Color(0xFFFFE566)

// Halaman profil penuh, dipakai untuk profil sendiri dan orang lain.
@Composable
fun UserProfileDialog(authGate: AuthGate, publicId: Int, onChanged: () -> Unit = {}, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(visibleState = shown, enter = slideInHorizontally { it } + fadeIn()) {
            UpScreen(authGate, publicId, onChanged, onClose)
        }
    }
}

@Composable
private fun UpScreen(authGate: AuthGate, publicId: Int, onChanged: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<UpData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var anime by remember { mutableStateOf<List<UpAnime>>(emptyList()) }
    var animePage by remember { mutableIntStateOf(0) }
    var animeMore by remember { mutableStateOf(true) }
    var comments by remember { mutableStateOf<List<UpComment>>(emptyList()) }
    var commentPage by remember { mutableIntStateOf(0) }
    var commentMore by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val base = "/users/" + publicId

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val soon = { toast("Segera hadir") }
    fun copy(label: String, value: String) {
        val manager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        manager.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        toast(label + " disalin")
    }
    var sending by remember { mutableStateOf(false) }
    fun setSocial(name: String, on: Boolean) {
        if (data?.isBlocked == true) { toast("Buka blokir dulu."); return }
        if (sending) return
        sending = true
        scope.launch {
            try {
                val r = authGate.call { token -> UpApi.social(token, base + "/" + name, on) }
                data = data?.let {
                    it.copy(
                        isFollowing = r.isFollowing,
                        isLoved = r.isLoved,
                        stats = it.stats.copy(followers = r.followers, following = r.following, loves = r.loves)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast((e as? ApiException)?.message ?: "Gagal. Periksa internet.")
            }
            sending = false
        }
    }
    var dialog by remember { mutableStateOf("") }
    fun setBlock(on: Boolean) {
        if (sending) return
        sending = true
        scope.launch {
            try {
                authGate.call { token -> UpApi.block(token, base + "/block", on) }
                data = data?.let { it.copy(isBlocked = on, isFollowing = false, isLoved = false) }
                dialog = ""
                toast(if (on) "Pengguna diblokir" else "Blokir dibuka")
                reload += 1
                onChanged()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast((e as? ApiException)?.message ?: "Gagal. Periksa internet.")
            }
            sending = false
        }
    }
    fun sendReport(reason: String, note: String) {
        if (sending) return
        sending = true
        scope.launch {
            try {
                authGate.call { token -> UpApi.report(token, base + "/report", UpReportBody(reason, note.trim().ifEmpty { null })) }
                dialog = ""
                toast("Laporan terkirim")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast((e as? ApiException)?.message ?: "Gagal. Periksa internet.")
            }
            sending = false
        }
    }
    fun loadList() {
        if (busy || (tab != 0 && tab != 2)) return
        busy = true
        val which = tab
        scope.launch {
            try {
                if (which == 0) {
                    val next = animePage + 1
                    val page = authGate.call { token -> UpApi.get<UpAnimePage>(token, base + "/anime?page=" + next) }
                    anime = anime + page.items
                    animePage = next
                    animeMore = page.hasMore
                } else {
                    val next = commentPage + 1
                    val page = authGate.call { token -> UpApi.get<UpCommentPage>(token, base + "/comments?page=" + next) }
                    comments = comments + page.items
                    commentPage = next
                    commentMore = page.hasMore
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast("Gagal memuat daftar.")
            }
            busy = false
        }
    }

    BackHandler { if (drawer) drawer = false else onClose() }

    LaunchedEffect(reload) {
        error = null
        try {
            data = authGate.call { token -> UpApi.get<UpData>(token, base + "/profile") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }
    LaunchedEffect(tab, busy) {
        if ((tab == 0 && animePage == 0 && animeMore) || (tab == 2 && commentPage == 0 && commentMore)) loadList()
    }

    var introDone by remember { mutableStateOf(false) }
    if (editing) {
        Box(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg).navigationBarsPadding()) {
            EditProfileScreen(authGate = authGate, onBack = { editing = false }, onChanged = {
                reload += 1
                onChanged()
            })
        }
        return
    }

    if (dialog == "block") UpBlockDialog(onBlock = { setBlock(true) }, onClose = { dialog = "" })
    if (dialog == "inbox") InboxDialog(authGate, onClose = { dialog = "" })
    if (dialog == "chat") data?.profile?.let { ChatDialog(authGate, it.publicId, it.displayName, onClose = { dialog = "" }) }
    if (dialog == "report") UpReportDialog(onSend = { reason, note -> sendReport(reason, note) }, onClose = { dialog = "" })

    Box(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg)) {
        val d = data
        val intro = d?.profile
        if (!introDone && d?.isBlocked != true && intro?.entranceCode != null) {
            EntranceOverlay(intro.entranceCode, intro.avatarUrl, intro.displayName, intro.nameEffect, intro.borderCode) { introDone = true }
        }
        val listState = rememberLazyListState()
        if (d == null) {
            Column(modifier = Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val message = error
                if (message == null) {
                    CircularProgressIndicator(color = BlueTheme.Cyan)
                } else {
                    Text(message, color = Color.White)
                    Text("Coba lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { reload += 1 }.padding(12.dp))
                }
            }
        } else {
            val p = d.profile
            LazyColumn(overscrollEffect = rememberElasticOverscroll(), state = listState, modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val play by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                        BackgroundView(p.background, Modifier.fillMaxWidth().height(300.dp), play)
                        // Blue Gradient Overlay
                        Box(modifier = Modifier.fillMaxWidth().height(301.dp).background(Brush.verticalGradient(listOf(BlueTheme.Bg.copy(alpha = 0f), BlueTheme.Bg.copy(alpha = 0.55f), BlueTheme.Bg))))
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 130.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val border = p.borderCode
                            if (border != null) DecorAvatar(border, p.avatarUrl, 88.dp, p.displayName, BlueTheme.Panel)
                            else RemoteImage(url = p.avatarUrl, modifier = Modifier.size(110.dp).clip(CircleShape).border(2.dp, BlueTheme.Cyan, CircleShape))
                            NameText(p.nameEffect, p.displayName, 22.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                LevelPlate(p.level)
                                if (p.developer) DeveloperPlate(buka = p.entranceCode == null || introDone)
                                else p.titleName?.let { TitlePlate(it) }
                            }
                            Text(p.bio?.ifBlank { null } ?: "Belum ada bio", color = BlueTheme.Ice, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                            if (!d.isMe) p.online?.let { on ->
                                val warna = if (on) Color(0xFF22DD22) else BlueTheme.Soft
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(if (on) "Online" else "Offline", color = warna, fontSize = 14.sp)
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(warna))
                                }
                            }
                            Text(p.joinedDays.toString() + " hari sejak bergabung", color = Color.White, fontSize = 13.sp)
                            Text(upDate(p.joinedAt), color = BlueTheme.Soft, fontSize = 13.sp)
                        }
                    }
                }
                item {
                    val s = d.stats
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row {
                            UpStat(s.followers.toString(), "Pengikut")
                            UpStat(s.following.toString(), "Diikuti")
                            UpStat(s.loves.toString(), "Love")
                        }
                        Row {
                            UpStat(s.episodes.toString(), "Total Episode")
                            UpStat(s.anime.toString(), "Anime")
                            val minutes = s.watchSeconds / 60
                            UpStat(if (minutes < 60) minutes.toString() + " Menit" else (minutes / 60).toString() + " Jam", "Durasi Nonton")
                        }
                        if (!d.isMe) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UpButton(if (d.isFollowing) "MENGIKUTI" else if (d.followsMe) "IKUTI BALIK" else "IKUTI PENGGUNA", if (d.isFollowing) Color(0xFF5A6478) else Color(0xFF1F7A55), Modifier.weight(1f), null) { setSocial("follow", !d.isFollowing) }
                                UpButton("", BlueTheme.Panel, Modifier.width(60.dp), if (d.isLoved) "heartFull" else "heart") { setSocial("love", !d.isLoved) }
                                UpButton("", BlueTheme.Panel, Modifier.width(60.dp), "plane") { dialog = "chat" }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(BlueTheme.Panel).padding(4.dp)) {
                            listOf("GELAR" to 3, "ANIME" to 0, "OVERVIEW" to 1, "KOMENTAR" to 2).forEach { (name, i) ->
                                UpButton(name, if (tab == i) BlueTheme.Electric else Color.Transparent, Modifier.weight(1f), null) { tab = i }
                            }
                        }
                    }
                }
                if (tab == 0) {
                    items(anime, key = { "a" + it.id }) { a ->
                        UpCard(a.posterUrl, a.title, a.synopsis ?: "", (a.totalEpisodes?.let { it.toString() + " Eps  " } ?: "") + (a.rating?.let { "Rating " + it } ?: ""))
                    }
                } else if (tab == 3) {
                    item {
                        TitleTab(authGate, p.level, p.titleName, d.isMe) {
                            reload += 1
                            onChanged()
                        }
                    }
                } else if (tab == 2) {
                    items(comments, key = { "c" + it.id }) { c ->
                        UpCard(c.posterUrl, c.animeTitle, c.body, if (c.isReply) "Balasan" else "Komentar")
                    }
                } else {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            UpRow("Total Like Episode", d.overview.likes)
                            UpRow("Total Dislike Episode", d.overview.dislikes)
                            UpRow("Total Komentar", d.overview.comments)
                        }
                    }
                }
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        val more = if (tab == 0) animeMore else if (tab == 2) commentMore else false
                        val empty = (tab == 0 && anime.isEmpty()) || (tab == 2 && comments.isEmpty())
                        if (busy && (tab == 0 || tab == 2)) CircularProgressIndicator(color = BlueTheme.Cyan)
                        else if (more) Text("Muat lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { loadList() }.padding(8.dp))
                        else if (empty) Text("Belum ada data.", color = BlueTheme.Soft)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().drawBehind { if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60) drawRect(BlueTheme.Bg) }.statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            UpIcon("back", Color.White, Modifier.clip(CircleShape).clickable { onClose() }.padding(10.dp).size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (data?.isMe == true) "My Profil" else "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (data != null) UpIcon("dots", Color.White, Modifier.clip(CircleShape).clickable { drawer = true }.padding(10.dp).size(22.dp))
        }

        val info = data
        AnimatedVisibility(visible = drawer, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x99000814)).clickable { drawer = false })
        }
        AnimatedVisibility(visible = drawer, modifier = Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            if (info != null) {
                val id = info.profile.publicId.toString()
                val username = info.profile.username
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .background(BlueTheme.BgAlt).clickable(enabled = false) {}.navigationBarsPadding().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(BlueTheme.Soft))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val border = info.profile.borderCode
                        if (border != null) DecorAvatar(border, info.profile.avatarUrl, 40.dp, info.profile.displayName, BlueTheme.Panel)
                        else RemoteImage(url = info.profile.avatarUrl, modifier = Modifier.size(46.dp).clip(CircleShape))
                        Column {
                            NameText(info.profile.nameEffect, info.profile.displayName, 17.sp)
                            Text("ID " + id, color = BlueTheme.Soft, fontSize = 13.sp)
                        }
                    }
                    val copyName = { if (username == null) toast("Username belum diatur") else copy("Username", "@" + username) }
                    val shownName = if (username == null) "Belum diatur" else "@" + username
                    if (info.isMe) {
                        UpMenu("copy", "Salin ID", "ID " + id) { copy("ID", id) }
                        UpMenu("person", "Salin Username", shownName, onClick = copyName)
                        UpMenu("message", "Pesan Baru", "Daftar percakapan") { drawer = false; dialog = "inbox" }
                        UpMenu("edit", "Edit Profil", "Ubah nama, foto, bio, dan background") {
                            drawer = false
                            editing = true
                        }
                    } else {
                        UpMenu("person", "Salin Username", shownName, onClick = copyName)
                        UpMenu("copy", "Salin ID", "ID " + id) { copy("ID", id) }
                        UpMenu("flag", "Laporkan Pengguna", "Kirim laporan ke admin") {
                            drawer = false
                            dialog = "report"
                        }
                        if (info.isBlocked) {
                            UpMenu("block", "Buka Blokir", "Pengguna ini sedang Anda blokir") {
                                drawer = false
                                setBlock(false)
                            }
                        } else {
                            UpMenu("block", "Blokir Pengguna", "Hapus Ikuti dan Love kedua pihak", Color(0xFFFF8A8A)) {
                                drawer = false
                                dialog = "block"
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpBlockDialog(onBlock: () -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BlueTheme.BgAlt).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Blokir pengguna ini?", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Ikuti dan Love kedua pihak dihapus. Ia tidak bisa membuka profil Anda.", color = BlueTheme.Soft, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpButton("BATAL", BlueTheme.Panel, Modifier.weight(1f), null, onClose)
                UpButton("BLOKIR", Color(0xFFB3404A), Modifier.weight(1f), null, onBlock)
            }
        }
    }
}

@Composable
private fun UpReportDialog(onSend: (String, String) -> Unit, onClose: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val choices = listOf(
        "photo" to "Foto tidak pantas",
        "name_bio" to "Nama atau bio tidak pantas",
        "comment" to "Komentar kasar atau spam",
        "other" to "Lainnya"
    )
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BlueTheme.BgAlt)
                .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Laporkan Pengguna", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            choices.forEach { (key, label) ->
                UpButton(label, if (reason == key) BlueTheme.Electric else BlueTheme.Panel, Modifier.fillMaxWidth(), null) { reason = key }
            }
            Text("Catatan (boleh kosong) " + note.length + "/300", color = BlueTheme.Soft, fontSize = 12.sp)
            BasicTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(BlueTheme.Cyan),
                modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(14.dp))
                    .background(BlueTheme.Bg).padding(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpButton("BATAL", BlueTheme.Panel, Modifier.weight(1f), null, onClose)
                UpButton("KIRIM", if (reason.isEmpty()) Color(0xFF5A6478) else BlueTheme.Electric, Modifier.weight(1f), null) {
                    if (reason.isNotEmpty()) onSend(reason, note)
                }
            }
        }
    }
}

private fun upDate(iso: String): String {
    if (iso.length < 10) return ""
    val months = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    val month = iso.substring(5, 7).toIntOrNull() ?: return ""
    return iso.substring(8, 10) + " " + months.getOrElse(month - 1) { "" } + " " + iso.substring(2, 4)
}

@Composable
private fun RowScope.UpStat(value: String, label: String) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = UpYellow, fontSize = 18.sp)
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun UpButton(text: String, color: Color, modifier: Modifier, icon: String?, onClick: () -> Unit) {
    Box(modifier = modifier.height(40.dp).clip(RoundedCornerShape(50)).background(color).clickable { onClick() }, contentAlignment = Alignment.Center) {
        if (icon != null) UpIcon(icon, if (icon == "heartFull") Color(0xFFFF5C9D) else Color.White, Modifier.size(20.dp))
        else Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun UpMenu(icon: String, title: String, detail: String, color: Color = Color.White, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BlueTheme.Panel.copy(alpha = 0.55f))
            .border(1.dp, BlueTheme.Deep, RoundedCornerShape(16.dp)).clickable { onClick() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(BlueTheme.Deep), contentAlignment = Alignment.Center) {
            UpIcon(icon, BlueTheme.Cyan, Modifier.size(20.dp))
        }
        Column {
            Text(title, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = BlueTheme.Soft, fontSize = 12.sp)
        }
    }
}

@Composable
private fun UpIcon(kind: String, color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = w * 0.1f
        val line = Stroke(width = t, cap = StrokeCap.Round)
        fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(w * x1, h * y1), Offset(w * x2, h * y2), t, StrokeCap.Round)
        fun ring(x: Float, y: Float, radius: Float) = drawCircle(color, w * radius, Offset(w * x, h * y), style = line)
        fun box(x: Float, y: Float, bw: Float, bh: Float) = drawRect(color, Offset(w * x, h * y), Size(w * bw, h * bh), style = line)
        fun shape(vararg p: Float) {
            val path = Path()
            path.moveTo(w * p[0], h * p[1])
            var i = 2
            while (i < p.size) {
                path.lineTo(w * p[i], h * p[i + 1])
                i += 2
            }
            path.close()
            drawPath(path, color, style = line)
        }
        when (kind) {
            "back" -> {
                seg(0.1f, 0.5f, 0.9f, 0.5f)
                seg(0.1f, 0.5f, 0.45f, 0.15f)
                seg(0.1f, 0.5f, 0.45f, 0.85f)
            }
            "dots" -> listOf(0.15f, 0.5f, 0.85f).forEach { drawCircle(color, w * 0.11f, Offset(w * it, h * 0.5f)) }
            "heart" -> shape(0.5f, 0.88f, 0.1f, 0.48f, 0.1f, 0.25f, 0.3f, 0.12f, 0.5f, 0.3f, 0.7f, 0.12f, 0.9f, 0.25f, 0.9f, 0.48f)
            "heartFull" -> {
                val full = Path()
                full.moveTo(w * 0.5f, h * 0.88f)
                full.lineTo(w * 0.1f, h * 0.48f)
                full.lineTo(w * 0.1f, h * 0.25f)
                full.lineTo(w * 0.3f, h * 0.12f)
                full.lineTo(w * 0.5f, h * 0.3f)
                full.lineTo(w * 0.7f, h * 0.12f)
                full.lineTo(w * 0.9f, h * 0.25f)
                full.lineTo(w * 0.9f, h * 0.48f)
                full.close()
                drawPath(full, color)
            }
            "plane" -> {
                shape(0.95f, 0.08f, 0.05f, 0.42f, 0.4f, 0.6f, 0.58f, 0.92f)
                seg(0.95f, 0.08f, 0.4f, 0.6f)
            }
            "copy" -> {
                box(0.35f, 0.3f, 0.5f, 0.6f)
                seg(0.15f, 0.1f, 0.65f, 0.1f)
                seg(0.15f, 0.1f, 0.15f, 0.68f)
            }
            "person" -> {
                ring(0.5f, 0.3f, 0.18f)
                shape(0.18f, 0.9f, 0.25f, 0.65f, 0.4f, 0.57f, 0.6f, 0.57f, 0.75f, 0.65f, 0.82f, 0.9f)
            }
            "message" -> shape(0.1f, 0.18f, 0.9f, 0.18f, 0.9f, 0.7f, 0.42f, 0.7f, 0.2f, 0.9f, 0.2f, 0.7f, 0.1f, 0.7f)
            "edit" -> shape(0.12f, 0.88f, 0.18f, 0.66f, 0.68f, 0.14f, 0.86f, 0.32f, 0.34f, 0.82f)
            "flag" -> {
                seg(0.2f, 0.1f, 0.2f, 0.92f)
                shape(0.2f, 0.14f, 0.85f, 0.14f, 0.68f, 0.34f, 0.85f, 0.54f, 0.2f, 0.54f)
            }
            else -> {
                ring(0.5f, 0.5f, 0.4f)
                seg(0.22f, 0.22f, 0.78f, 0.78f)
            }
        }
    }
}

@Composable
private fun UpRow(label: String, value: Int) {
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(BlueTheme.BgAlt).border(1.dp, BlueTheme.Deep, RoundedCornerShape(50)).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value.toString(), color = UpYellow, fontSize = 15.sp)
    }
}

@Composable
private fun UpCard(poster: String?, title: String, text: String, footer: String) {
    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BlueTheme.BgAlt).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RemoteImage(url = poster, modifier = Modifier.size(width = 72.dp, height = 100.dp).clip(RoundedCornerShape(10.dp)))
        Column(modifier = Modifier.weight(1f).height(100.dp)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text, color = BlueTheme.Soft, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(footer, color = BlueTheme.Cyan, fontSize = 13.sp)
        }
    }
}
