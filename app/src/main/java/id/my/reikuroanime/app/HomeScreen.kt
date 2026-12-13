package id.my.reikuroanime.app

import android.widget.Toast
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
    val popular: List<AnimeSummary>,
    val trending: List<AnimeSummary>,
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
    val newest = async { AnimeApi.getAnimeList(limit = 12, sort = "newest") }
    val latest = async { AnimeApi.getLatestEpisodes(12) }
    val resume = async {
        try {
            authGate.call { token -> AnimeApi.getContinueWatching(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList<WatchItem>()
        }
    }
    val items = popular.await().items
    val featured = items.filter { it.isFeatured }.ifEmpty { items }.take(5)
    HomeData(
        featured = featured,
        popular = items.take(10),
        trending = items.take(5),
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
    var reloadKey by remember { mutableStateOf(0) }
    var state by remember { mutableStateOf<HomeState>(HomeState.Loading) }
    var account by remember { mutableStateOf<Account?>(null) }

    LaunchedEffect(reloadKey) {
        state = HomeState.Loading
        state = try {
            HomeState.Ready(loadHome(authGate))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HomeState.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    // Nama untuk sapaan di header. Kalau gagal dimuat, header memakai nama bawaan.
    LaunchedEffect(session.accessToken) {
        try {
            account = AuthApi.me(session.accessToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: sapaan tetap tampil tanpa nama asli.
        }
    }

    val soon = { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
    val acc = account
    val name = acc?.displayName?.takeIf { it.isNotBlank() }
        ?: acc?.email?.substringBefore("@")
        ?: "Pengguna"
    val verified = acc?.emailVerified == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
    ) {
        if (tab == 4) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 104.dp)
            ) {
                ProfileScreen(
                    session = session,
                    authGate = authGate,
                    onLogout = onLogout,
                    onOpenSettings = onOpenSettings
                )
            }
        } else {
            HomeContent(
                state = state,
                name = name,
                verified = verified,
                unreadCount = unreadCount,
                onRetry = { reloadKey += 1 },
                onOpenAnime = onOpenAnime,
                onOpenNotifications = onOpenNotifications,
                onSoon = soon
            )
        }
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            HomeBottomBar(
                selected = tab,
                onSelect = { index ->
                    if (index == 0 || index == 4) tab = index else soon()
                }
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeState,
    name: String,
    verified: Boolean,
    unreadCount: Int,
    onRetry: () -> Unit,
    onOpenAnime: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onSoon: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HomeHeader(
            name = name,
            verified = verified,
            avatarUrl = null,
            onSearch = onSoon,
            onBell = onOpenNotifications,
            bellDot = unreadCount > 0
        )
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
                        text = "Gagal memuat: " + state.message,
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HomeGold,
                            contentColor = Color(0xFF1A1200)
                        )
                    ) {
                        Text("Coba lagi")
                    }
                }
            }
            is HomeState.Ready -> HomeList(state.data, onOpenAnime, onSoon)
        }
    }
}

@Composable
private fun HomeList(
    data: HomeData,
    onOpenAnime: (String) -> Unit,
    onSoon: () -> Unit
) {
    val empty = data.featured.isEmpty() && data.latest.isEmpty() && data.newest.isEmpty()
    if (empty) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "Belum ada anime.", color = Color(0xFF9A9A9A), fontSize = 14.sp)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp)
    ) {
        if (data.featured.isNotEmpty()) {
            item { FeaturedBanner(data.featured, onOpenAnime) }
        }
        if (data.resume.isNotEmpty()) {
            item { SectionTitle("Continue Watching") }
            item { ContinueRow(data.resume, onOpenAnime) }
        }
        if (data.latest.isNotEmpty()) {
            item { SectionTitle("New Episode", onSoon) }
            item { NewEpisodeGrid(data.latest, onOpenAnime) }
        }
        if (data.popular.isNotEmpty()) {
            item { SectionTitle("Popular Now", onSoon) }
            item { PopularRow(data.popular, onOpenAnime) }
        }
        if (data.trending.isNotEmpty()) {
            item { SectionTitle("Trending This Week", onSoon) }
            item { TrendingRow(data.trending, onOpenAnime) }
        }
        if (data.newest.isNotEmpty()) {
            item { SectionTitle("New Arrivals", onSoon) }
            item { NewArrivalsGrid(data.newest, onOpenAnime) }
        }
    }
}
