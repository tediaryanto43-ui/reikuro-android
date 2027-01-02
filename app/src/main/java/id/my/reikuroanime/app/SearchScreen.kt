package id.my.reikuroanime.app

import androidx.compose.foundation.border
import androidx.compose.ui.focus.onFocusChanged
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val SBg = BlueTheme.Bg
private val SCard = BlueTheme.Panel
private val SGold = BlueTheme.Cyan
private val SSoft = BlueTheme.Soft

@Composable
fun SearchScreen(authGate: AuthGate, onOpenAnime: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("search_history", Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var anime by remember { mutableStateOf<List<AnimeSummary>?>(null) }
    var users by remember { mutableStateOf<List<UserResult>?>(null) }
    var total by remember { mutableIntStateOf(0) }
    var profileFor by remember { mutableStateOf<Int?>(null) }
    profileFor?.let { id -> UserProfileSheet(authGate, id) { profileFor = null } }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var past by remember { mutableStateOf(prefs.getString("h0", "").orEmpty().split("\n").filter { it.isNotBlank() }) }

    BackHandler(onBack = onBack)

    fun save(list: List<String>) {
        past = list
        prefs.edit().putString("h$tab", list.joinToString("\n")).apply()
    }

    fun clearResult() {
        job?.cancel()
        anime = null
        users = null
        loading = false
        message = null
    }

    fun search() {
        val q = text.trim()
        clearResult()
        if (q.length < 2) {
            message = "Ketik minimal 2 huruf."
            return
        }
        focus.clearFocus()
        save((listOf(q) + past.filter { it != q }).take(10))
        val current = tab
        loading = true
        job = scope.launch {
            try {
                if (current == 0) {
                    val result = AnimeApi.searchAnime(q)
                    total = result.total
                    anime = result.items
                } else {
                    users = authGate.call { token -> AnimeApi.searchUsers(token, q) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = pesanGalat(e)
            }
            loading = false
        }
    }

    fun pick(index: Int) {
        clearResult()
        tab = index
        text = ""
        past = prefs.getString("h$index", "").orEmpty().split("\n").filter { it.isNotBlank() }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(SBg).statusBarsPadding().navigationBarsPadding().imePadding()
    ) {
        var focused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(44.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(22.dp)) {
                    val w = 2.5.dp.toPx()
                    val mid = Offset(0f, size.height / 2)
                    drawLine(Color.White, mid, Offset(size.width, mid.y), w, StrokeCap.Round)
                    drawLine(Color.White, mid, Offset(size.width * 0.4f, size.height * 0.2f), w, StrokeCap.Round)
                    drawLine(Color.White, mid, Offset(size.width * 0.4f, size.height * 0.8f), w, StrokeCap.Round)
                }
            }
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xCC0A2E63)).border(1.dp, if (focused) SGold else BlueTheme.Deep, RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(if (tab == 0) "Cari Anime..." else "Cari ID atau nama...", color = SSoft, fontSize = 15.sp)
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it.take(50) },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(SGold),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { search() }),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(SGold).clickable { search() }.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Cari", color = SBg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp).clip(CircleShape).background(SCard).padding(4.dp)
        ) {
            listOf("Anime", "Pengguna").forEachIndexed { index, label ->
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(if (tab == index) SGold else Color.Transparent).clickable { pick(index) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (tab == index) SBg else SSoft, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val animeList = anime
            val userList = users
            val note = message
            if (loading) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SGold) } }
            } else if (note != null) {
                item { Text(note, color = SSoft, fontSize = 14.sp) }
            } else if (tab == 0 && animeList != null) {
                item { Text("Hasil pencarian: $total judul", color = SSoft, fontSize = 13.sp) }
                items(animeList) { a -> AnimeResult(a) { onOpenAnime(a.slug) } }
                if (animeList.isEmpty()) item { Text("Anime tidak ditemukan.", color = Color.White, fontSize = 14.sp) }
            } else if (tab == 1 && userList != null) {
                items(userList) { u -> UserRow(u) { profileFor = u.publicId.toInt() } }
                if (userList.isEmpty()) item { Text("Pengguna tidak ditemukan.", color = Color.White, fontSize = 14.sp) }
            } else {
                if (tab == 1) item { Text("Cari teman lewat ID atau nama", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                if (past.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Riwayat pencarian", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Hapus semua", color = SSoft, fontSize = 13.sp, modifier = Modifier.clickable { save(emptyList()) })
                        }
                    }
                    items(past) { old ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SCard).border(1.dp, BlueTheme.Deep, RoundedCornerShape(10.dp)).clickable { text = old; search() }.padding(start = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(old, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Box(Modifier.size(40.dp).clickable { save(past - old) }, contentAlignment = Alignment.Center) {
                                Canvas(Modifier.size(10.dp)) {
                                    val w = 2.dp.toPx()
                                    drawLine(SSoft, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
                                    drawLine(SSoft, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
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
private fun AnimeResult(a: AnimeSummary, onClick: () -> Unit) {
    val status = a.status.replaceFirstChar { it.uppercase() }
    val tone = when (a.status.lowercase()) { "ongoing" -> BlueTheme.Cyan; "completed" -> BlueTheme.Success; else -> SSoft }
    val info = listOfNotNull(a.releaseYear?.toString(), a.totalEpisodes?.let { "$it Eps" }).joinToString("  |  ")
    Row(
        Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)).background(SCard).border(1.dp, BlueTheme.Deep, RoundedCornerShape(12.dp)).clickable(onClick = onClick)
    ) {
        RemoteImage(a.posterUrl, Modifier.width(90.dp).fillMaxHeight())
        Column(Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(a.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row {
                Text(status, color = tone, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (info.isNotEmpty()) Text("  |  $info", color = SSoft, fontSize = 12.sp, maxLines = 1)
            }
            Text(a.genres.take(3).joinToString(", ") { it.name }, color = SSoft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            a.rating?.let { RatingBadge(it, pad = 0.dp) }
        }
    }
}

@Composable
private fun UserRow(u: UserResult, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SCard).border(1.dp, BlueTheme.Deep, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(BlueTheme.Deep)) {
            if (u.avatarUrl != null) RemoteImage(u.avatarUrl, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.displayName ?: "Pengguna", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("ID ${u.publicId}", color = SSoft, fontSize = 13.sp)
        }
        LevelPlate(u.level, small = true)
    }
}
