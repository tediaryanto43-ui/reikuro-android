package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import io.ktor.client.request.get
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
    val background: ProfileBackground? = null,
    val joinedAt: String = "",
    val joinedDays: Int = 0,
)

@Serializable
data class UpStats(val followers: Int = 0, val following: Int = 0, val loves: Int = 0, val episodes: Int = 0, val anime: Int = 0, val watchSeconds: Int = 0)

@Serializable
data class UpOverview(val likes: Int = 0, val dislikes: Int = 0, val comments: Int = 0)

@Serializable
data class UpData(val isMe: Boolean = false, val profile: UpInfo = UpInfo(), val stats: UpStats = UpStats(), val overview: UpOverview = UpOverview())

@Serializable
data class UpAnime(val id: String, val title: String = "", val synopsis: String? = null, val posterUrl: String? = null, val totalEpisodes: Int? = null, val rating: Double? = null)

@Serializable
data class UpAnimePage(val hasMore: Boolean = false, val items: List<UpAnime> = emptyList())

@Serializable
data class UpComment(val id: String, val body: String = "", val isReply: Boolean = false, val animeTitle: String = "", val posterUrl: String? = null)

@Serializable
data class UpCommentPage(val hasMore: Boolean = false, val items: List<UpComment> = emptyList())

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
        if (code !in 200..299) throw ApiException("Gagal memuat (kode " + code + ").", code)
        return response.body<T>()
    }
}

private val UpYellow = Color(0xFFFFE566)

// Halaman profil penuh, dipakai untuk profil sendiri dan orang lain.
@Composable
fun UserProfileDialog(authGate: AuthGate, publicId: Int, onChanged: () -> Unit = {}, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
            error = e.message ?: "Gagal memuat profil."
        }
    }
    LaunchedEffect(tab, busy) {
        if ((tab == 0 && animePage == 0 && animeMore) || (tab == 2 && commentPage == 0 && commentMore)) loadList()
    }

    if (editing) {
        Box(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg)) {
            EditProfileScreen(authGate = authGate, onBack = { editing = false }, onChanged = {
                reload += 1
                onChanged()
            })
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg)) {
        val d = data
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
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val play by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                        BackgroundView(p.background, Modifier.fillMaxWidth().height(300.dp), play)
                        // Blue Gradient Overlay
                        Box(modifier = Modifier.fillMaxWidth().height(301.dp).background(Brush.verticalGradient(listOf(BlueTheme.Royal.copy(alpha = 0.25f), BlueTheme.Panel.copy(alpha = 0.55f), BlueTheme.Bg))))
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 130.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RemoteImage(url = p.avatarUrl, modifier = Modifier.size(110.dp).clip(CircleShape).border(2.dp, BlueTheme.Cyan, CircleShape))
                            Text(p.displayName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Lv " + p.level, color = Color.White, fontSize = 14.sp)
                                p.titleName?.let { Text(it.uppercase(), color = BlueTheme.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                            }
                            Text(p.bio?.ifBlank { null } ?: "Belum ada bio", color = BlueTheme.Ice, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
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
                                UpButton("IKUTI PENGGUNA", Color(0xFF1F7A55), Modifier.weight(1f), soon)
                                UpButton("\u2665", BlueTheme.Panel, Modifier.width(60.dp), soon)
                                UpButton("\u27A4", BlueTheme.Panel, Modifier.width(60.dp), soon)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(BlueTheme.Panel).padding(4.dp)) {
                            listOf("ANIME", "OVERVIEW", "KOMENTAR").forEachIndexed { i, name ->
                                UpButton(name, if (tab == i) BlueTheme.Electric else Color.Transparent, Modifier.weight(1f)) { tab = i }
                            }
                        }
                    }
                }
                if (tab == 0) {
                    items(anime, key = { "a" + it.id }) { a ->
                        UpCard(a.posterUrl, a.title, a.synopsis ?: "", (a.totalEpisodes?.let { it.toString() + " Eps  " } ?: "") + (a.rating?.let { "\u2605 " + it } ?: ""))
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
                        if (busy && tab != 1) CircularProgressIndicator(color = BlueTheme.Cyan)
                        else if (more) Text("Muat lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { loadList() }.padding(8.dp))
                        else if (empty) Text("Belum ada data.", color = BlueTheme.Soft)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("\u2190", color = Color.White, fontSize = 24.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
            Text(if (data?.isMe == true) "My Profil" else "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (data != null) Text("\u2022\u2022\u2022", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickable { drawer = true }.padding(8.dp))
        }

        val info = data
        AnimatedVisibility(visible = drawer, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x99000814)).clickable { drawer = false })
        }
        AnimatedVisibility(visible = drawer, modifier = Modifier.align(Alignment.CenterEnd), enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) {
            if (info != null) {
                val id = info.profile.publicId.toString()
                val username = info.profile.username
                Column(modifier = Modifier.width(260.dp).fillMaxHeight().background(BlueTheme.BgAlt).clickable(enabled = false) {}.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val copyName = { if (username == null) toast("Username belum diatur") else copy("Username", "@" + username) }
                    if (info.isMe) {
                        UpMenu("ID " + id + "  (salin)") { copy("ID", id) }
                        UpMenu("@" + (username ?: "-") + "  (salin)", copyName)
                        UpMenu("Pesan Baru", soon)
                        UpMenu("Edit Profil") {
                            drawer = false
                            editing = true
                        }
                    } else {
                        UpMenu("Salin Username", copyName)
                        UpMenu("Salin ID") { copy("ID", id) }
                        UpMenu("Laporkan Pengguna", soon)
                        UpMenu("Blokir Pengguna", soon)
                    }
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
private fun UpButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier = modifier.height(40.dp).clip(RoundedCornerShape(50)).background(color).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun UpMenu(text: String, onClick: () -> Unit) {
    Text(text, color = Color.White, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 14.dp))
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
