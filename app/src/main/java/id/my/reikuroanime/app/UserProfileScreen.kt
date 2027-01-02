package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
data class UpAnime(val id: String, val slug: String = "", val title: String = "", val synopsis: String? = null, val posterUrl: String? = null, val totalEpisodes: Int? = null, val rating: Double? = null)

@Serializable
data class UpAnimePage(val hasMore: Boolean = false, val items: List<UpAnime> = emptyList())

@Serializable
data class UpComment(
    val id: String,
    val body: String = "",
    val isReply: Boolean = false,
    val animeTitle: String = "",
    val posterUrl: String? = null,
    val slug: String = "",
    val episodeNumber: Int? = null,
    val createdAt: String = "",
    val likeCount: Int = 0,
    val replyCount: Int = 0,
)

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

private val UpRed = Color(0xFFFF6B78)
private val UpPink = Color(0xFFFF5C9D)

// Urutan tab di layar: nama, ikon, nomor tab.
private val UpTabs = listOf(Triple("Gelar", "crown", 3), Triple("Anime", "screen", 0), Triple("Overview", "compass", 1), Triple("Komentar", "chat", 2))

private fun Modifier.upGlass(radius: Dp, line: Color = BlueTheme.Cyan.copy(alpha = 0.22f)): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape)
        .background(Brush.verticalGradient(listOf(BlueTheme.Panel.copy(alpha = 0.75f), BlueTheme.BgAlt.copy(alpha = 0.92f))))
        .border(1.dp, line, shape)
}

// Ketukan dengan efek mengecil; Mode Lite tanpa gerak.
@Composable
private fun Modifier.upPress(source: MutableInteractionSource, onClick: () -> Unit): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !LiteMode.on) 0.94f else 1f, label = "tekan")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(interactionSource = source, indication = null, onClick = onClick)
}

// Halaman profil penuh, dipakai untuk profil sendiri dan orang lain.
@Composable
fun UserProfileDialog(authGate: AuthGate, publicId: Int, onChanged: () -> Unit = {}, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val shown = remember { MutableTransitionState(LiteMode.on).apply { targetState = true } }
        AnimatedVisibility(visibleState = shown, enter = slideInHorizontally { it } + fadeIn()) {
            UpScreen(authGate, publicId, onChanged, onClose)
        }
        HideWhilePlaying()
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
    var sending by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    var people by remember { mutableIntStateOf(-1) }
    var detail by remember { mutableStateOf<String?>(null) }
    var following by remember { mutableStateOf(false) }
    val base = "/users/" + publicId

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun copy(label: String, value: String) {
        val manager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        manager.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        toast(label + " disalin")
    }
    fun setSocial(name: String, on: Boolean) {
        if (data?.isBlocked == true) { toast("Buka blokir dulu."); return }
        if (sending) return
        sending = true
        following = name == "follow"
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
            following = false
        }
    }
    fun openDetail(slug: String) {
        if (slug.isEmpty()) toast("Detail belum tersedia") else detail = slug
    }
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

    if (people >= 0) data?.let { d ->
        FollowSheet(authGate, publicId, people, d.stats.followers, d.stats.following, onChanged = {
            reload += 1
            onChanged()
        }) { people = -1 }
    }
    detail?.let { slug ->
        Dialog(onDismissRequest = { detail = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            HideWhilePlaying()
            Box(Modifier.fillMaxSize().background(BlueTheme.Bg)) {
                AnimeDetailScreen(slug = slug, authGate = authGate, onBack = { detail = null }, onWatch = { PlayerBridge.play(slug, it) })
            }
        }
    }
    if (dialog == "inbox") InboxDialog(authGate, onClose = { dialog = "" })
    if (dialog == "chat") data?.profile?.let { ChatDialog(authGate, it.publicId, it.displayName, onClose = { dialog = "" }) }

    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Jakarta)) {
        if (dialog == "block") UpBlockDialog(onBlock = { setBlock(true) }, onClose = { dialog = "" })
        if (dialog == "report") UpReportDialog(onSend = { reason, note -> sendReport(reason, note) }, onClose = { dialog = "" })

        Box(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg)) {
            val d = data
            val intro = d?.profile
            if (!introDone && d?.isBlocked != true && intro?.entranceCode != null) {
                EntranceOverlay(intro.entranceCode, intro.avatarUrl, intro.displayName, intro.nameEffect, intro.borderCode) { introDone = true }
            }
            val listState = rememberLazyListState()
            var barHeight by remember { mutableIntStateOf(0) }
            // Tab ditampilkan ulang di bawah bilah atas saat baris aslinya sudah lewat.
            val stuck by remember {
                derivedStateOf {
                    val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "tabs" }
                    if (row != null) row.offset <= barHeight else listState.firstVisibleItemIndex > 2
                }
            }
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
                    item(key = "head") {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val play by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                            BackgroundView(p.background, Modifier.fillMaxWidth().height(300.dp), play)
                            Box(modifier = Modifier.fillMaxWidth().height(301.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), BlueTheme.Bg.copy(alpha = 0.6f), BlueTheme.Bg))))
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 130.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                val border = p.borderCode
                                if (border != null) DecorAvatar(border, p.avatarUrl, 88.dp, p.displayName, BlueTheme.Panel)
                                else RemoteImage(url = p.avatarUrl, modifier = Modifier.size(110.dp).clip(CircleShape).border(2.dp, BlueTheme.Cyan, CircleShape))
                                NameText(p.nameEffect, p.displayName, 23.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LevelPlate(p.level)
                                    if (p.developer) DeveloperPlate(buka = p.entranceCode == null || introDone)
                                    else p.titleName?.let { TitlePlate(it) }
                                }
                                Text(p.bio?.ifBlank { null } ?: "Belum ada bio", color = BlueTheme.Ice, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 28.dp))
                                if (!d.isMe) p.online?.let { on ->
                                    val warna = if (on) Color(0xFF3DE06A) else BlueTheme.Soft
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(warna))
                                        Text(if (on) "Online" else "Offline", color = warna, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                val date = upDate(p.joinedAt)
                                Text((if (date.isEmpty()) "" else "Bergabung " + date + " · ") + p.joinedDays + " hari", color = BlueTheme.Soft, fontSize = 12.sp)
                            }
                        }
                    }
                    item(key = "stats") {
                        val s = d.stats
                        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.fillMaxWidth().upGlass(20.dp).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row {
                                    UpStat("followers", s.followers.toString(), "Pengikut") { people = 0 }
                                    UpStat("following", s.following.toString(), "Mengikuti") { people = 1 }
                                    UpStat("love", s.loves.toString(), "Love")
                                }
                                Row {
                                    UpStat("episode", s.episodes.toString(), "Total Episode")
                                    UpStat("anime", s.anime.toString(), "Anime")
                                    val minutes = s.watchSeconds / 60
                                    UpStat("clock", if (minutes < 60) minutes.toString() + " Menit" else (minutes / 60).toString() + " Jam", "Durasi Nonton")
                                }
                            }
                            if (!d.isMe) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FollowButton(d.isFollowing, d.followsMe, following, !d.isBlocked, Modifier.weight(1f).height(46.dp)) { setSocial("follow", !d.isFollowing) }
                                    UpLove(d.isLoved) { setSocial("love", !d.isLoved) }
                                    UpMessage { dialog = "chat" }
                                }
                            }
                        }
                    }
                    item(key = "tabs") {
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) { UpTabBar(tab) { tab = it } }
                    }
                    if (tab == 0) {
                        items(anime, key = { "a" + it.id }) { a ->
                            UpCard(a.posterUrl, a.title, a.synopsis ?: "", { openDetail(a.slug) }) {
                                a.rating?.let { UpTag("star", it.toString()) }
                                a.totalEpisodes?.let { UpTag("episode", it.toString() + " Episode") }
                            }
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
                            UpCommentCard(p, c, introDone) { openDetail(c.slug) }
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
                        // Ruang minimum supaya posisi gulir tidak meloncat saat ganti tab.
                        Box(modifier = Modifier.fillMaxWidth().fillParentMaxHeight(0.55f).padding(16.dp), contentAlignment = Alignment.TopCenter) {
                            val more = if (tab == 0) animeMore else if (tab == 2) commentMore else false
                            val empty = (tab == 0 && anime.isEmpty()) || (tab == 2 && comments.isEmpty())
                            if (busy && (tab == 0 || tab == 2)) CircularProgressIndicator(color = BlueTheme.Cyan)
                            else if (more) Text("Muat lagi", color = BlueTheme.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { loadList() }.padding(8.dp))
                            else if (empty) Text("Belum ada data.", color = BlueTheme.Soft)
                        }
                    }
                }
            }

            val solid by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60 } }
            Column(Modifier.fillMaxWidth().onSizeChanged { if (!stuck) barHeight = it.height }) {
                Row(modifier = Modifier.fillMaxWidth().background(if (solid) BlueTheme.Bg else Color.Transparent).statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).upGlass(21.dp).clickable { onClose() }, contentAlignment = Alignment.Center) {
                        RkIcon("back", Modifier.size(22.dp), glow = true)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(if (data?.isMe == true) "My Profil" else "", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    if (data != null) Box(Modifier.size(42.dp).upGlass(21.dp).clickable { drawer = true }, contentAlignment = Alignment.Center) {
                        RkIcon("dots", Modifier.size(22.dp))
                    }
                }
                if (stuck && d != null) Box(Modifier.fillMaxWidth().background(BlueTheme.Bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    UpTabBar(tab) { tab = it }
                }
            }

            val info = data
            AnimatedVisibility(visible = drawer, enter = if (LiteMode.on) EnterTransition.None else fadeIn(), exit = if (LiteMode.on) ExitTransition.None else fadeOut()) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xB3000814)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { drawer = false })
            }
            AnimatedVisibility(
                visible = drawer,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = if (LiteMode.on) EnterTransition.None else slideInVertically { it },
                exit = if (LiteMode.on) ExitTransition.None else slideOutVertically { it }
            ) {
                if (info != null) {
                    val id = info.profile.publicId.toString()
                    val username = info.profile.username
                    var drag by remember { mutableFloatStateOf(0f) }
                    val top = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    Column(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 24.dp)
                            .graphicsLayer { translationY = drag }
                            .clip(top).background(BlueTheme.BgAlt).border(1.dp, BlueTheme.Cyan.copy(alpha = 0.35f), top)
                            .pointerInput(Unit) { detectTapGestures { } }
                            .navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(30.dp).pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = { if (drag > 80.dp.toPx()) drawer = false else drag = 0f },
                                    onDragCancel = { drag = 0f }
                                ) { change, amount ->
                                    change.consume()
                                    drag = (drag + amount).coerceAtLeast(0f)
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.width(42.dp).height(4.dp).clip(CircleShape).background(BlueTheme.Soft))
                        }
                        Column(
                            Modifier.verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val border = info.profile.borderCode
                                if (border != null) DecorAvatar(border, info.profile.avatarUrl, 40.dp, info.profile.displayName, BlueTheme.Panel)
                                else RemoteImage(url = info.profile.avatarUrl, modifier = Modifier.size(46.dp).clip(CircleShape))
                                Column {
                                    NameText(info.profile.nameEffect, info.profile.displayName, 17.sp)
                                    if (username != null) Text("@" + username, color = BlueTheme.Ice, fontSize = 13.sp)
                                    Text("ID " + id, color = BlueTheme.Soft, fontSize = 13.sp)
                                }
                            }
                            val copyName = { if (username == null) toast("Username belum diatur") else copy("Username", "@" + username) }
                            val shownName = if (username == null) "Username belum diatur" else "@" + username
                            if (info.isMe) {
                                UpMenu("copy", "Salin ID", "ID " + id) { copy("ID", id) }
                                UpMenu("idcard", "Salin Username", shownName, onClick = copyName)
                                UpMenu("chat", "Pesan Baru", "Daftar percakapan") { drawer = false; dialog = "inbox" }
                                UpMenu("edit", "Edit Profil", "Ubah nama, foto, bio, dan background") {
                                    drawer = false
                                    editing = true
                                }
                            } else {
                                UpMenu("idcard", "Salin Username", shownName, onClick = copyName)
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
                                    UpMenu("block", "Blokir Pengguna", "Hapus Ikuti dan Love kedua pihak", true) {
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
    }
}

@Composable
private fun RowScope.UpStat(icon: String, value: String, label: String, onClick: (() -> Unit)? = null) {
    val click = if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else Modifier
    Column(modifier = Modifier.weight(1f).then(click).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RkIcon(icon, Modifier.size(20.dp))
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
        Text(label, color = BlueTheme.Soft, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun UpLove(on: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val beat = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on && !LiteMode.on) {
            while (true) {
                beat.animateTo(1.18f, tween(180))
                beat.animateTo(1f, tween(260))
                delay(1100)
            }
        } else beat.snapTo(1f)
    }
    Box(Modifier.upPress(source, onClick).size(58.dp, 46.dp).upGlass(23.dp, if (on) UpPink else BlueTheme.Cyan.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
        RkIcon(
            if (on) "loveOn" else "love",
            Modifier.size(22.dp).graphicsLayer {
                scaleX = beat.value
                scaleY = beat.value
            },
            color = if (on) UpPink else Color.White,
            accent = if (on) Color.White else BlueTheme.Cyan
        )
    }
}

@Composable
private fun UpMessage(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fly by animateFloatAsState(if (pressed && !LiteMode.on) 1f else 0f, label = "pesan")
    Box(Modifier.upPress(source, onClick).size(58.dp, 46.dp).upGlass(23.dp, BlueTheme.Cyan.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
        RkIcon("plane", Modifier.size(22.dp).graphicsLayer {
            translationX = fly * 4.dp.toPx()
            translationY = -fly * 4.dp.toPx()
        }, glow = true)
    }
}

@Composable
private fun UpTabBar(tab: Int, onPick: (Int) -> Unit) {
    val index = UpTabs.indexOfFirst { it.third == tab }.coerceAtLeast(0)
    BoxWithConstraints(Modifier.fillMaxWidth().upGlass(26.dp).padding(4.dp)) {
        val each = maxWidth / UpTabs.size
        val x by animateDpAsState(each * index, if (LiteMode.on) snap() else tween(280, easing = FastOutSlowInEasing), label = "tab")
        Box(Modifier.offset(x = x).width(each).height(48.dp).clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(BlueTheme.Electric, Color(0xFF00B8F0)))))
        Row {
            UpTabs.forEach { (name, icon, i) ->
                val on = tab == i
                Column(
                    Modifier.width(each).height(48.dp).clip(RoundedCornerShape(22.dp)).clickable { onPick(i) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    RkIcon(icon, Modifier.size(18.dp), color = if (on) Color.White else BlueTheme.Soft, accent = if (on) Color.White else BlueTheme.Soft, glow = on && !LiteMode.on)
                    Text(name, color = if (on) Color.White else BlueTheme.Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun UpCard(poster: String?, title: String, text: String, onClick: () -> Unit, footer: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp).upPress(source, onClick).fillMaxWidth().height(140.dp).upGlass(18.dp).padding(9.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        RemoteImage(url = poster, modifier = Modifier.size(width = 84.dp, height = 122.dp).clip(RoundedCornerShape(12.dp)))
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Text(title, color = Color.White, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(text, color = BlueTheme.Soft, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(top = 3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, content = footer)
        }
    }
}

// Komentar milik pemilik profil, dengan badge episode.
@Composable
private fun UpCommentCard(p: UpInfo, c: UpComment, introDone: Boolean, onEpisode: () -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().upGlass(18.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                val border = p.borderCode
                if (border != null) DecorAvatar(border, p.avatarUrl, 38.dp, p.displayName, BlueTheme.Panel)
                else RemoteImage(url = p.avatarUrl, modifier = Modifier.size(42.dp).clip(CircleShape))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NameText(p.nameEffect, p.displayName, 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LevelPlate(p.level)
                    if (p.developer) DeveloperPlate(buka = p.entranceCode == null || introDone)
                    else p.titleName?.let { TitlePlate(it) }
                }
            }
        }
        Text(c.animeTitle, color = BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(c.body, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            c.episodeNumber?.let {
                Text(
                    "Episode " + it, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).background(Color(0xFF1677F2)).clickable(onClick = onEpisode).padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(upAgo(c.createdAt), color = BlueTheme.Soft, fontSize = 11.sp)
            if (c.isReply) Text("Balasan", color = BlueTheme.Soft, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            if (c.likeCount > 0) UpTag("loveOn", c.likeCount.toString())
            if (c.replyCount > 0) UpTag("chat", c.replyCount.toString())
        }
    }
}

private fun upAgo(iso: String): String {
    if (iso.length < 19) return ""
    val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
    format.timeZone = java.util.TimeZone.getTimeZone("UTC")
    val time = format.parse(iso.substring(0, 19))?.time ?: return ""
    val minutes = (System.currentTimeMillis() - time).coerceAtLeast(0L) / 60000
    return when {
        minutes < 1 -> "Baru saja"
        minutes < 60 -> minutes.toString() + " menit lalu"
        minutes < 1440 -> (minutes / 60).toString() + " jam lalu"
        minutes < 43200 -> (minutes / 1440).toString() + " hari lalu"
        else -> upDate(iso)
    }
}

@Composable
private fun UpTag(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (icon == "star") {
            androidx.compose.foundation.Canvas(Modifier.size(14.dp)) {
                val c = size.width / 2f
                val p = androidx.compose.ui.graphics.Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) c else c * 0.45f
                    val a = -Math.PI / 2 + i * Math.PI / 5
                    val x = c + r * kotlin.math.cos(a).toFloat()
                    val y = c + r * kotlin.math.sin(a).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, BlueTheme.Gold)
            }
        } else {
            RkIcon(icon, Modifier.size(14.dp))
        }
        Text(text, color = if (icon == "star") androidx.compose.ui.graphics.Color.White else BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UpRow(label: String, value: Int) {
    Row(modifier = Modifier.fillMaxWidth().upGlass(20.dp).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value.toString(), color = BlueTheme.Cyan, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun UpMenu(icon: String, title: String, detail: String, danger: Boolean = false, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val tint = if (danger) UpRed else BlueTheme.Cyan
    Row(
        modifier = Modifier.upPress(source, onClick).fillMaxWidth().upGlass(18.dp, tint.copy(alpha = 0.3f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            RkIcon(icon, Modifier.size(22.dp), color = if (danger) UpRed else Color.White, accent = tint)
        }
        Column {
            Text(title, color = if (danger) UpRed else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = BlueTheme.Soft, fontSize = 12.sp)
        }
    }
}

@Composable
private fun UpButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier = modifier.height(44.dp).clip(CircleShape).background(color).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun UpBlockDialog(onBlock: () -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BlueTheme.BgAlt).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Blokir pengguna ini?", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text("Ikuti dan Love kedua pihak dihapus. Ia tidak bisa membuka profil Anda.", color = BlueTheme.Soft, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpButton("Batal", BlueTheme.Panel, Modifier.weight(1f), onClose)
                UpButton("Blokir", Color(0xFFB3404A), Modifier.weight(1f), onBlock)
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
            Text("Laporkan Pengguna", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            choices.forEach { (key, label) ->
                UpButton(label, if (reason == key) BlueTheme.Electric else BlueTheme.Panel, Modifier.fillMaxWidth()) { reason = key }
            }
            Text("Catatan (boleh kosong) " + note.length + "/300", color = BlueTheme.Soft, fontSize = 12.sp)
            BasicTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = Jakarta),
                cursorBrush = SolidColor(BlueTheme.Cyan),
                modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(14.dp))
                    .background(BlueTheme.Bg).padding(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpButton("Batal", BlueTheme.Panel, Modifier.weight(1f), onClose)
                UpButton("Kirim", if (reason.isEmpty()) Color(0xFF5A6478) else BlueTheme.Electric, Modifier.weight(1f)) {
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

// Ringkasan profil yang naik dari bawah, sebelum masuk ke profil penuh.
@Composable
fun UserProfileSheet(authGate: AuthGate, publicId: Int, onClose: () -> Unit) {
    var full by remember { mutableStateOf(false) }
    if (full) {
        UserProfileDialog(authGate, publicId, onClose = onClose)
        return
    }
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<UpData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var chat by remember { mutableStateOf(false) }
    var drag by remember { mutableStateOf(0f) }
    LaunchedEffect(publicId, reload) {
        error = null
        try {
            data = authGate.call { token -> UpApi.get<UpData>(token, "/users/" + publicId + "/profile") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HideWhilePlaying()
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Jakarta)) {
            Box(
                Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                contentAlignment = Alignment.BottomCenter
            ) {
                val shown = remember { MutableTransitionState(LiteMode.on).apply { targetState = true } }
                AnimatedVisibility(visibleState = shown, enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn()) {
                    val shape = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.padding(10.dp).fillMaxWidth().graphicsLayer { translationY = drag }
                            .clip(shape).background(BlueTheme.BgAlt.copy(alpha = 0.96f))
                            .border(1.dp, BlueTheme.Cyan.copy(alpha = 0.3f), shape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .verticalScroll(rememberScrollState())
                    ) {
                        val d = data
                        if (d == null) {
                            Column(Modifier.fillMaxWidth().height(220.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                val message = error
                                if (message == null) CircularProgressIndicator(color = BlueTheme.Cyan)
                                else {
                                    Text(message, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
                                    Text("Coba lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { reload += 1 }.padding(12.dp))
                                }
                            }
                        } else {
                            val p = d.profile
                            // Geser banner ke bawah untuk menutup.
                            Box(
                                Modifier.fillMaxWidth().height(160.dp).pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = { if (drag > 80.dp.toPx()) onClose() else drag = 0f },
                                        onDragCancel = { drag = 0f }
                                    ) { change, amount ->
                                        change.consume()
                                        drag = (drag + amount).coerceAtLeast(0f)
                                    }
                                }
                            ) {
                                Box(Modifier.fillMaxWidth().height(112.dp).clip(androidx.compose.ui.graphics.RectangleShape).background(Brush.linearGradient(listOf(BlueTheme.Royal, BlueTheme.Panel)))) {
                                    BackgroundView(p.background, Modifier.fillMaxWidth().height(112.dp), true)
                                }
                                Box(Modifier.align(Alignment.BottomStart).padding(start = 14.dp)) {
                                    val ring = p.borderCode
                                    if (ring != null) DecorAvatar(ring, p.avatarUrl, 70.dp, p.displayName, BlueTheme.Panel)
                                    else Box(Modifier.size(84.dp).clip(CircleShape).background(BlueTheme.Panel).border(2.dp, BlueTheme.Cyan, CircleShape)) {
                                        RemoteImage(url = p.avatarUrl, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                    }
                                }
                            }
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                NameText(p.nameEffect, p.displayName, 20.sp)
                                Text("ID " + p.publicId, color = BlueTheme.Soft, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LevelPlate(p.level)
                                    if (p.developer) DeveloperPlate(small = true)
                                    else p.titleName?.let { TitlePlate(it) }
                                }
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BlueTheme.Bg.copy(alpha = 0.7f))
                                        .border(1.dp, BlueTheme.Deep, RoundedCornerShape(16.dp)).padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { SheetIcon("calendar", BlueTheme.Cyan, Modifier.size(16.dp)); Text("BERGABUNG SEJAK", color = BlueTheme.Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    Text(upDate(p.joinedAt).ifEmpty { "Belum tersedia" }, color = Color.White, fontSize = 14.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { SheetIcon("id", BlueTheme.Cyan, Modifier.size(16.dp)); Text("ID PENGGUNA", color = BlueTheme.Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.publicId.toString(), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clickable {
                                            val manager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            manager.setPrimaryClip(android.content.ClipData.newPlainText("ID", p.publicId.toString()))
                                            Toast.makeText(context, "ID disalin", Toast.LENGTH_SHORT).show()
                                        }.padding(6.dp)) {
                                            SheetIcon("copy", BlueTheme.Cyan, Modifier.size(16.dp))
                                            Text("Salin", color = BlueTheme.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val btn = RoundedCornerShape(14.dp)
                                    if (!d.isMe && !d.isBlocked) Box(
                                        Modifier.weight(1f).clip(btn).background(BlueTheme.Cyan).clickable { chat = true }.padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { SheetIcon("send", BlueTheme.Bg, Modifier.size(20.dp)); Text("Kirim Pesan", color = BlueTheme.Bg, fontSize = 14.sp, fontWeight = FontWeight.Bold) } }
                                    Box(
                                        Modifier.weight(1f).clip(btn).background(BlueTheme.Panel).border(1.dp, BlueTheme.Cyan.copy(alpha = 0.4f), btn)
                                            .clickable { full = true }.padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { SheetIcon("profile", BlueTheme.Cyan, Modifier.size(20.dp)); Text("Lihat Profil", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (chat) data?.profile?.let { ChatDialog(authGate, it.publicId, it.displayName, onClose = { chat = false }) }
}

// Ikon popup profil, digambar di kanvas 24 x 24.
@Composable
private fun SheetIcon(name: String, color: Color, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val u = size.width / 24f
        fun at(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * u, y * u)
        val pen = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.8f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, at(x1, y1), at(x2, y2), 1.8f * u, androidx.compose.ui.graphics.StrokeCap.Round)
        fun box(x: Float, y: Float, w: Float, h: Float) = drawRoundRect(
            color, at(x, y), androidx.compose.ui.geometry.Size(w * u, h * u),
            androidx.compose.ui.geometry.CornerRadius(3f * u), style = pen
        )
        fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float) = drawArc(
            color, start, sweep, false, at(x, y), androidx.compose.ui.geometry.Size(w * u, h * u), style = pen
        )
        fun spark(x: Float, y: Float, r: Float) {
            val p = androidx.compose.ui.graphics.Path()
            p.moveTo(x * u, (y - r) * u)
            p.quadraticTo(x * u, y * u, (x + r) * u, y * u)
            p.quadraticTo(x * u, y * u, x * u, (y + r) * u)
            p.quadraticTo(x * u, y * u, (x - r) * u, y * u)
            p.quadraticTo(x * u, y * u, x * u, (y - r) * u)
            p.close()
            drawPath(p, color)
        }
        when (name) {
            "send" -> {
                val p = androidx.compose.ui.graphics.Path()
                p.moveTo(22f * u, 3f * u)
                p.lineTo(8f * u, 9f * u)
                p.lineTo(13f * u, 12.5f * u)
                p.lineTo(16f * u, 20f * u)
                p.close()
                drawPath(p, color, style = pen)
                line(13f, 12.5f, 22f, 3f)
                line(2.5f, 15.5f, 7f, 13.5f)
                line(4.5f, 21f, 10f, 16.5f)
            }
            "profile" -> {
                arc(2f, 2f, 20f, 20f, 345f, 300f)
                drawCircle(color, 3.2f * u, at(12f, 9.5f), style = pen)
                arc(6.5f, 14.5f, 11f, 10f, 200f, 140f)
                spark(19.5f, 4.5f, 4f)
            }
            "calendar" -> {
                box(3f, 5f, 18f, 16f)
                line(3f, 10f, 21f, 10f)
                line(8f, 3f, 8f, 6.5f)
                line(16f, 3f, 16f, 6.5f)
                spark(12f, 15.5f, 3.8f)
            }
            "id" -> {
                box(2f, 4.5f, 20f, 15f)
                drawCircle(color, 2.2f * u, at(8f, 10f), style = pen)
                arc(4.5f, 14f, 7f, 5f, 180f, 180f)
                line(14f, 10f, 18.5f, 10f)
                line(14f, 14f, 17f, 14f)
            }
            "copy" -> {
                box(8f, 8f, 13f, 13f)
                line(4f, 15f, 4f, 4f)
                line(4f, 4f, 15f, 4f)
            }
        }
    }
}
