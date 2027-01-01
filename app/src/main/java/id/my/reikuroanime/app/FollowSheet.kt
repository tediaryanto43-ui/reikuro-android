package id.my.reikuroanime.app

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Penghubung halaman profil (jendela dialog) dengan pemutar di MainActivity.
object PlayerBridge {
    var request by mutableStateOf<Pair<String, String>?>(null)
    var covering by mutableStateOf(false)
    var generation by mutableIntStateOf(0)

    fun play(slug: String, episodeId: String) {
        generation += 1
        covering = true
        request = slug to episodeId
    }
}

// Dipanggil di dalam Dialog: sembunyikan sementara selama video layar penuh, isinya tetap tersimpan.
@Composable
fun HideWhilePlaying() {
    val view = LocalView.current
    val born = remember { PlayerBridge.generation }
    val hide = PlayerBridge.covering && born < PlayerBridge.generation
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.decorView?.visibility = if (hide) View.GONE else View.VISIBLE
    }
}

// Tombol Follow yang sama untuk profil dan daftar akun.
@Composable
fun FollowButton(following: Boolean, followsMe: Boolean, loading: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val back = !following && followsMe
    val target = when {
        !enabled -> Color(0xFF0A2E63).copy(alpha = 0.5f)
        following -> Color(0xFF163A5F).copy(alpha = 0.82f)
        back -> Color(0xFF00D9FF)
        else -> Color(0xFF1677F2)
    }
    val color by animateColorAsState(target, if (LiteMode.on) snap() else tween(240), label = "follow")
    val content = when {
        !enabled -> Color(0xFF7D8DA8)
        following -> Color(0xFFB9E5FF)
        back -> Color(0xFF050B16)
        else -> Color.White
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !LiteMode.on) 0.95f else 1f, label = "tekan")
    val glow = if (LiteMode.on || !enabled) Modifier else Modifier.shadow(8.dp, CircleShape, ambientColor = Color(0xFF1677F2), spotColor = Color(0xFF00D9FF))
    Box(
        modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }.then(glow).clip(CircleShape).background(Color(0xFF050B16)).background(color)
            .background(Color.White.copy(alpha = if (pressed) 0.16f else 0f))
            .border(1.dp, Color(0xFF00D9FF).copy(alpha = 0.35f), CircleShape)
            .clickable(interactionSource = source, indication = null, enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) CircularProgressIndicator(color = if (back) Color(0xFF050B16) else Color(0xFF00D9FF), strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        else Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RkIcon(if (following) "followed" else "follow", Modifier.size(16.dp), color = content, accent = content)
            Text(if (following) "Mengikuti" else if (back) "Ikuti Balik" else "Ikuti", color = content, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Serializable
data class FwUser(
    val publicId: Int,
    val displayName: String = "Pengguna",
    val username: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val borderCode: String? = null,
    val nameEffect: String? = null,
    val isFollowing: Boolean = false,
    val followsMe: Boolean = false,
    val isMe: Boolean = false,
)

@Serializable
private data class FwPage(val hasMore: Boolean = false, val items: List<FwUser> = emptyList())

@Serializable
private data class FwState(val isFollowing: Boolean = false, val followsMe: Boolean = false)

private object FwApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
    private const val BASE = "https://api.reikuroanime.my.id/users/"

    private fun check(code: Int) {
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 404) throw ApiException("Daftar tidak tersedia.", code)
        if (code == 429) throw ApiException("Terlalu sering. Coba lagi nanti.", code)
        if (code !in 200..299) throw ApiException("Gagal (kode " + code + ").", code)
    }

    suspend fun list(token: String, publicId: Int, kind: String, page: Int): FwPage {
        val response = client.get(BASE + publicId + "/" + kind + "?page=" + page) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response.status.value)
        return response.body()
    }

    suspend fun follow(token: String, publicId: Int, on: Boolean): FwState {
        val url = BASE + publicId + "/follow"
        val response = if (on) client.put(url) { header(HttpHeaders.Authorization, "Bearer " + token) }
            else client.delete(url) { header(HttpHeaders.Authorization, "Bearer " + token) }
        check(response.status.value)
        return response.body()
    }
}

private class FwList {
    var items by mutableStateOf<List<FwUser>>(emptyList())
    var page by mutableIntStateOf(0)
    var more by mutableStateOf(true)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

// startTab: 0 = Pengikut, 1 = Mengikuti.
@Composable
fun FollowSheet(authGate: AuthGate, publicId: Int, startTab: Int, followers: Int, following: Int, onChanged: () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(startTab) }
    var version by remember { mutableIntStateOf(0) }
    val lists = remember(version) { listOf(FwList(), FwList()) }
    val pending = remember { mutableStateListOf<Int>() }
    var open by remember { mutableIntStateOf(0) }
    var dirty by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val anim = remember { Animatable(0f) }
    var drag by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    val limit = with(LocalDensity.current) { 90.dp.toPx() }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            anim.animateTo(0f, tween(if (LiteMode.on) 150 else 220))
            onClose()
        }
    }
    fun release() {
        if (drag > limit) close() else drag = 0f
    }

    fun load(which: Int) {
        val list = lists[which]
        if (list.loading || !list.more) return
        list.loading = true
        list.error = null
        scope.launch {
            try {
                val next = list.page + 1
                val result = authGate.call { token -> FwApi.list(token, publicId, if (which == 0) "followers" else "following", next) }
                list.items = (list.items + result.items).distinctBy { it.publicId }
                list.page = next
                list.more = result.hasMore
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                list.error = (e as? ApiException)?.message ?: "Gagal memuat. Periksa internet."
            }
            list.loading = false
        }
    }

    fun toggle(user: FwUser) {
        if (user.publicId in pending) return
        pending.add(user.publicId)
        message = null
        scope.launch {
            try {
                val state = authGate.call { token -> FwApi.follow(token, user.publicId, !user.isFollowing) }
                lists.forEach { list ->
                    list.items = list.items.map { if (it.publicId == user.publicId) it.copy(isFollowing = state.isFollowing, followsMe = state.followsMe) else it }
                }
                onChanged()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = (e as? ApiException)?.message ?: "Gagal. Periksa internet."
            }
            pending.remove(user.publicId)
        }
    }

    LaunchedEffect(Unit) { anim.animateTo(1f, tween(if (LiteMode.on) 180 else 300, easing = FastOutSlowInEasing)) }
    LaunchedEffect(tab, version) { if (lists[tab].page == 0) load(tab) }

    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (drag > 0f && available.y < 0f) {
                    val used = maxOf(available.y, -drag)
                    drag += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    drag += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag <= 0f) return Velocity.Zero
                release()
                return available
            }
        }
    }

    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        HideWhilePlaying()
        BackHandler { close() }
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Jakarta)) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer { alpha = anim.value }.background(Color(0x80000814))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
                )
                val top = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.85f)
                        .graphicsLayer { translationY = (1f - anim.value) * size.height + drag }
                        .clip(top).background(Color(0xFF071B38))
                        .background(Brush.verticalGradient(listOf(Color(0x330A2E63), Color(0x00000000))))
                        .border(1.dp, BlueTheme.Cyan.copy(alpha = 0.3f), top)
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Column(
                        Modifier.fillMaxWidth().pointerInput(Unit) {
                            detectVerticalDragGestures(onDragEnd = { release() }, onDragCancel = { drag = 0f }) { change, amount ->
                                change.consume()
                                drag = (drag + amount).coerceAtLeast(0f)
                            }
                        }.padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.padding(vertical = 12.dp).size(44.dp, 4.dp).clip(CircleShape).background(BlueTheme.Soft))
                        FwTabs(tab, followers, following) { tab = it }
                        message?.let { Text(it, color = Color(0xFFFF8A8A), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    }
                    val list = lists[tab]
                    // Status gulir terpisah untuk tiap tab.
                    key(tab, version) {
                        val state = rememberLazyListState()
                        val nearEnd by remember {
                            derivedStateOf {
                                val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                last >= state.layoutInfo.totalItemsCount - 4
                            }
                        }
                        LaunchedEffect(nearEnd, list.items.size) {
                            if (nearEnd && list.page > 0 && list.error == null) load(tab)
                        }
                        LazyColumn(
                            state = state,
                            modifier = Modifier.fillMaxWidth().weight(1f).nestedScroll(nested).navigationBarsPadding(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list.items, key = { it.publicId }) { user ->
                                FwRow(user, user.publicId in pending, onOpen = { open = user.publicId }, onFollow = { toggle(user) })
                            }
                            item {
                                Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val error = list.error
                                    if (list.loading) CircularProgressIndicator(color = BlueTheme.Cyan)
                                    else if (error != null) {
                                        Text(error, color = BlueTheme.Soft, fontSize = 13.sp, textAlign = TextAlign.Center)
                                        Text("Coba lagi", color = BlueTheme.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { load(tab) }.padding(8.dp))
                                    } else if (list.items.isEmpty() && !list.more) {
                                        RkIcon("followers", Modifier.size(64.dp), color = BlueTheme.Soft, glow = !LiteMode.on)
                                        Text(if (tab == 0) "Belum ada pengikut" else "Belum mengikuti siapa pun", color = BlueTheme.Soft, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (open > 0) UserProfileDialog(authGate, open, onChanged = { dirty = true; onChanged() }) {
            open = 0
            // Muat ulang daftar bila ada perubahan dari profil yang dibuka.
            if (dirty) {
                dirty = false
                version += 1
            }
        }
    }
}

@Composable
private fun FwTabs(tab: Int, followers: Int, following: Int, onPick: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF050B16)).border(1.dp, Color(0xFF163A5F), CircleShape).padding(4.dp)) {
        val each = maxWidth / 2
        val x by animateDpAsState(each * tab, if (LiteMode.on) snap() else tween(280, easing = FastOutSlowInEasing), label = "geser")
        Box(Modifier.offset(x = x).width(each).height(40.dp).clip(CircleShape).background(Color(0xFF1677F2)))
        Row {
            listOf("Pengikut " + followers, "Mengikuti " + following).forEachIndexed { i, label ->
                Box(Modifier.width(each).height(40.dp).clip(CircleShape).clickable { onPick(i) }, contentAlignment = Alignment.Center) {
                    Text(label, color = if (tab == i) Color.White else BlueTheme.Soft, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun FwRow(user: FwUser, loading: Boolean, onOpen: () -> Unit, onFollow: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color(0xFF0A2E63).copy(alpha = 0.55f)).border(1.dp, Color(0xFF163A5F), shape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(58.dp).clickable(onClick = onOpen), contentAlignment = Alignment.Center) {
            val border = user.borderCode
            if (border != null) DecorAvatar(border, user.avatarUrl, 40.dp, user.displayName, BlueTheme.Panel)
            else RemoteImage(url = user.avatarUrl, modifier = Modifier.size(46.dp).clip(CircleShape))
        }
        Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
            NameText(user.nameEffect, user.displayName, 15.sp)
            val detail = user.bio?.ifBlank { null } ?: user.username?.let { "@" + it } ?: ("ID " + user.publicId)
            Text(detail, color = BlueTheme.Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (user.isMe) Text("Kamu", color = BlueTheme.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        else FollowButton(user.isFollowing, user.followsMe, loading, true, Modifier.width(112.dp).height(36.dp), onFollow)
    }
}
