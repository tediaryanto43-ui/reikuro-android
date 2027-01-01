package id.my.reikuroanime.app

import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.rememberScrollState

import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

private class HomeData(
    val featured: List<AnimeSummary>,
    val popular: List<PopularAnime>,
    val trending: List<WeekAnime>,
    val newest: List<AnimeSummary>,
    val latest: List<LatestEpisode>,
    val resume: List<WatchItem>,
)

private sealed interface HomeState {
    data object Loading : HomeState
    data class Ready(val data: HomeData) : HomeState
    data class Failure(val message: String) : HomeState
}

// Memuat semua bagian sekaligus. Continue Watching tidak wajib: kalau gagal, dianggap kosong.
private suspend fun loadHome(authGate: AuthGate): HomeData = coroutineScope {
    val popular = async { AnimeApi.getAnimeList(limit = 20) }
    val newest = async { AnimeApi.getAnimeList(limit = 10, sort = "released") }
    val latest = async { AnimeApi.getLatestEpisodes(72) }
    val popularNow = async {
        try {
            PopularApi.getPopular()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList<PopularAnime>()
        }
    }
    val resume = async {
        try {
            authGate.call { token -> AnimeApi.getContinueWatching(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList<WatchItem>()
        }
    }
    val weekTop = async {
        try {
            PopularWeekApi.get().take(10)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList<WeekAnime>()
        }
    }
    val items = popular.await().items
    val featured = items.filter { it.isFeatured }.ifEmpty { items }.take(5)
    HomeData(
        featured = featured,
        popular = popularNow.await(),
        trending = weekTop.await(),
        newest = newest.await().items,
        latest = latest.await(),
        resume = resume.await(),
    )
}

@Composable
fun HomeScreen(
    session: SessionResponse,
    authGate: AuthGate,
    unreadCount: Int,
    onOpenAnime: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(0) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showChat by rememberSaveable { mutableStateOf(false) }
    var editOpen by remember { mutableStateOf(false) }
    var showStore by rememberSaveable { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    // My Profil yang dibuka dari header Home.
    var myProfileId by remember { mutableStateOf(0) }
    if (myProfileId > 0) UserProfileDialog(authGate, myProfileId, onChanged = { reloadKey += 1 }) { myProfileId = 0 }
    var state by remember { mutableStateOf<HomeState>(HomeState.Loading) }
    var account by remember { mutableStateOf<Account?>(null) }
    var premium by remember { mutableStateOf(false) }

    // Status Premium untuk centang biru di header.
    LaunchedEffect(reloadKey) {
        try {
            premium = authGate.call { token -> AnimeApi.getAccess(token) }.premiumActive
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal dimuat: centang tidak ditampilkan.
        }
    }

    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    HomeRefresh.go = { HomeRefresh.active = true; reloadKey += 1 }
    LaunchedEffect(reloadKey) {
        if (state !is HomeState.Ready) state = HomeState.Loading
        try {
            state = HomeState.Ready(loadHome(authGate))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (state is HomeState.Ready) toastGalat(refreshCtx, pesanGalat(e))
            else state = HomeState.Failure(pesanGalat(e))
        }
        HomeRefresh.active = false
    }

    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { prefetchBackground(appContext, authGate) }

    // Border dan efek nama milik sendiri.
    LaunchedEffect(reloadKey, tab, showStore) {
        if (tab == 0 || tab == 4) MyDecor.refresh(authGate)
    }

    // Nama untuk sapaan di header. Kalau gagal dimuat, header memakai nama bawaan.
    LaunchedEffect(reloadKey, tab) {
        try {
            if (tab == 0) account = authGate.call { token -> AuthApi.me(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: sapaan tetap tampil tanpa nama asli.
        }
    }

    val soon = { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
    val haze = rememberHazeState()
    ChatEntry.authGate = authGate
    ChatEntry.open = { showChat = true }
    StoreNav.open = { showStore = true }
    ExitGuard(atHome = tab == 0 && !showChat && !showSearch && !showHistory && !showStore) {
        if (showStore) showStore = false
        else if (showChat) showChat = false
        else if (showSearch) showSearch = false
        else if (showHistory) showHistory = false
        else tab = 0
    }
    val acc = account
    val name = acc?.displayName?.takeIf { it.isNotBlank() }
        ?: acc?.email?.substringBefore("@")
        ?: "Pengguna"
    

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
    ) {
        Box(Modifier.fillMaxSize().then(if (LiteMode.on) Modifier else Modifier.hazeSource(haze)).background(HomeBg)) {
        if (showStore) {
            DecorationScreen(authGate = authGate, onBack = { showStore = false }, startStore = true)
        } else if (showChat) {
            ChatScreen(authGate = authGate, onBack = { showChat = false })
        } else if (showSearch) {
            SearchScreen(authGate = authGate, onOpenAnime = onOpenAnime, onBack = { showSearch = false })
        } else if (showHistory) {
            HistoryScreen(authGate = authGate, onOpenAnime = onOpenAnime, onBack = { showHistory = false })
        } else if (tab == 3) {
            Box(modifier = Modifier.fillMaxSize()) {
                LibraryScreen(authGate = authGate, onOpenAnime = onOpenAnime)
            }
        } else if (tab == 2) {
            ExploreScreen(onOpenAnime = onOpenAnime)
        } else if (tab == 1) {
            Box(modifier = Modifier.fillMaxSize()) {
                ScheduleScreen(onOpenAnime = onOpenAnime)
            }
        } else if (tab == 4) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ProfileScreen(
                    onEditOpen = { editOpen = it },
                    session = session,
                    authGate = authGate,
                    onLogout = onLogout,
                    onOpenSettings = onOpenSettings,
                    onOpenHistory = { showHistory = true }
                )
            }
        } else {
            HomeContent(
                state = state,
                name = name,
                premium = premium,
                avatarUrl = acc?.avatarUrl,
                unreadCount = unreadCount,
                onRetry = { reloadKey += 1 },
                onOpenAnime = onOpenAnime,
                onOpenNotifications = onOpenNotifications,
                onSoon = soon,
                onOpenSchedule = { tab = 1 },
                onOpenHistory = { showHistory = true },
                onOpenSearch = { showSearch = true },
                onOpenProfile = {
                    val id = acc?.publicId ?: 0
                    if (id > 0) myProfileId = id
                    else Toast.makeText(context, "Profil belum termuat", Toast.LENGTH_SHORT).show()
                }
            )
        }
        }
        if (!showStore && !showHistory && !showSearch && !showChat && !(tab == 4 && editOpen)) Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            HomeBottomBar(
                selected = tab,
                haze = haze,
                onSelect = { index ->
                    if (index in 0..4) tab = index else soon()
                }
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeState,
    name: String,
    premium: Boolean,
    avatarUrl: String?,
    unreadCount: Int,
    onRetry: () -> Unit,
    onOpenAnime: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onSoon: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val header: @Composable () -> Unit = {
            HomeHeader(
                name = name,
                premium = premium,
                avatarUrl = avatarUrl,
                onSearch = onOpenSearch,
                onBell = onOpenNotifications,
                unread = unreadCount,
                onOpenProfile = onOpenProfile
            )
        }
        if (state !is HomeState.Ready) {
            Box(modifier = Modifier.statusBarsPadding()) { header() }
        }
        when (state) {
            is HomeState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HomeGold)
                }
            }
            is HomeState.Failure -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.message,
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HomeGold,
                            contentColor = BlueTheme.Text
                        )
                    ) {
                        Text(stringResource(R.string.home_retry))
                    }
                }
            }
            is HomeState.Ready -> RefreshBox(refreshing = HomeRefresh.active, onRefresh = { HomeRefresh.go() }) {
                Column(modifier = Modifier.fillMaxSize()) { HomeList(state.data, header, onOpenAnime, onSoon, onOpenSchedule, onOpenHistory) }
            }
        }
    }
}

@Composable
private fun HomeList(
    data: HomeData,
    header: @Composable () -> Unit,
    onOpenAnime: (String) -> Unit,
    onSoon: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenHistory: () -> Unit
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val empty = data.featured.isEmpty() && data.latest.isEmpty() && data.newest.isEmpty()
    if (empty) {
        Box(modifier = Modifier.statusBarsPadding()) { header() }
        Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.home_empty), color = BlueTheme.Soft, fontSize = 14.sp)
        }
        return
    }
    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scrolled by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf {
            homeListState.firstVisibleItemIndex > 0 || homeListState.firstVisibleItemScrollOffset > 0
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
    val heroPager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { data.featured.size })
    HomeBackdrop(data.featured, heroPager, homeListState)
    LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
        state = homeListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        item { HomeHero(data.featured, heroPager, onOpenAnime, header) }
        item { ChatBannerSlot() }
        if (data.resume.isNotEmpty()) {
            item { CatalogHeader(HomeCatalogSections.Resume, onOpenHistory) }
            item { ContinueRow(data.resume, onOpenAnime) }
        }
        if (data.latest.isNotEmpty()) {
            val cols = 3
            val shown = if (showAll) data.latest else data.latest.take(12)
            item { CatalogHeader(HomeCatalogSections.Update, onOpenSchedule) }
            items(shown.chunked(cols)) { rowItems ->
                NewEpisodeRow(rowItems, cols, onOpenAnime)
            }
            if (data.latest.size > 12) {
                item {
                    OutlinedButton(
                        onClick = { showAll = !showAll },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HomeGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HomeGold)
                    ) {
                        Text(stringResource(if (showAll) R.string.home_show_less else R.string.home_show_all))
                    }
                }
            }
        }
        if (data.popular.isNotEmpty()) {
            item { PopularSection(data.popular, onOpenAnime) }
        }
        if (data.trending.isNotEmpty()) {
            item { CatalogHeader(HomeCatalogSections.Week, { PopularWeek.open = true }) }
            item { TrendingRow(data.trending, onOpenAnime) }
        }
        if (data.newest.isNotEmpty()) {
            item { CatalogHeader(HomeCatalogSections.Newest, { NewAnime.show() }) }
            item { NewArrivalsGrid(data.newest, onOpenAnime) }
        }
    }
    if (scrolled) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.Black)
        )
    }
    }
}
