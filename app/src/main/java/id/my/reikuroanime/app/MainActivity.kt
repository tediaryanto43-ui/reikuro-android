package id.my.reikuroanime.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_MIN_MS = 1500L

sealed interface ListState {
    data object Loading : ListState
    data class Success(val data: AnimeListResponse) : ListState
    data class Failure(val message: String) : ListState
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val store = remember { TokenStore(context) }
    val onboardingStore = remember { OnboardingStore(context) }
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf<SessionResponse?>(null) }
    var checking by remember { mutableStateOf(true) }
    var openSlug by rememberSaveable { mutableStateOf<String?>(null) }

    // Memperbarui token otomatis kalau access token (15 menit) habis.
    // Sesi yang habis total mengembalikan pengguna ke halaman login.
    val authGate = remember {
        AuthGate(
            store = store,
            getSession = { session },
            onRenewed = { session = it },
            onExpired = {
                session = null
                openSlug = null
            }
        )
    }

    LaunchedEffect(Unit) {
        val started = SystemClock.elapsedRealtime()
        val saved = store.load()
        if (saved != null) {
            try {
                val fresh = AuthApi.refresh(saved)
                store.save(fresh.refreshToken)
                session = fresh
            } catch (e: ApiException) {
                // 401 = token ditolak server: hapus. Galat lain: biarkan token.
                if (e.code == 401) store.clear()
            } catch (e: Exception) {
                // Jaringan putus dan sejenisnya: token dibiarkan untuk percobaan berikutnya.
            }
        }
        val remaining = SPLASH_MIN_MS - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0) delay(remaining)
        checking = false
    }

    val current = session
    val slug = openSlug

    // Layar gelap (splash, onboarding, login, detail anime) = ikon status bar putih.
    // Layar utama (latar putih) = ikon hitam.
    val activity = LocalActivity.current
    val view = LocalView.current
    val darkScreen = checking || current == null || slug != null
    SideEffect {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkScreen
            controller.isAppearanceLightNavigationBars = !darkScreen
        }
    }

    if (checking) {
        SplashScreen()
    } else if (current == null) {
        // Pertama kali: mulai dari Welcome (0). Sudah pernah onboarding
        // (atau setelah Keluar): mulai dari Login (2), masih bisa swipe turun.
        OnboardingScreen(
            startPage = if (onboardingStore.isDone()) 2 else 0,
            onReachedLogin = { onboardingStore.markDone() },
            onSession = {
                scope.launch { store.save(it.refreshToken) }
                session = it
            }
        )
    } else if (slug != null) {
        AnimeDetailScreen(slug = slug, authGate = authGate, onBack = { openSlug = null })
    } else {
        HomeScreen(
            session = current,
            onOpenAnime = { openSlug = it },
            onLogout = {
                scope.launch { store.clear() }
                onboardingStore.markDone()
                session = null
            }
        )
    }
}

@Composable
fun HomeScreen(
    session: SessionResponse,
    onOpenAnime: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf<Account?>(null) }
    var accountError by remember { mutableStateOf<String?>(null) }
    var state by remember { mutableStateOf<ListState>(ListState.Loading) }
    var loggingOut by remember { mutableStateOf(false) }

    LaunchedEffect(session.accessToken) {
        try {
            account = AuthApi.me(session.accessToken)
        } catch (e: Exception) {
            accountError = e.message ?: e.javaClass.simpleName
        }
        state = try {
            ListState.Success(AnimeApi.getAnimeList())
        } catch (e: Exception) {
            ListState.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Reikuro Anime", style = MaterialTheme.typography.headlineSmall)
        val acc = account
        if (acc != null) {
            Text(text = "Halo, " + (acc.displayName ?: acc.email))
            Text(text = "Email: " + acc.email)
            Text(text = "Email terverifikasi: " + (if (acc.emailVerified) "ya" else "belum"))
        } else {
            val err = accountError
            Text(text = if (err != null) "Gagal memuat akun: " + err else "Memuat akun...")
        }
        Button(
            onClick = {
                loggingOut = true
                scope.launch {
                    AuthApi.logout(session.refreshToken)
                    try {
                        CredentialManager.create(context)
                            .clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                        // Abaikan: Keluar tidak boleh macet karena Credential Manager.
                    }
                    onLogout()
                }
            },
            enabled = !loggingOut
        ) {
            Text(if (loggingOut) "Keluar..." else "Keluar")
        }
        when (val s = state) {
            is ListState.Loading -> Text(text = "Memuat daftar anime...")
            is ListState.Failure -> Text(text = "Gagal: " + s.message)
            is ListState.Success -> {
                Text(text = "Total: " + s.data.total + " anime")
                LazyColumn {
                    items(s.data.items) { anime ->
                        Text(
                            text = anime.title + " (" + anime.status + ")",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAnime(anime.slug) }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
