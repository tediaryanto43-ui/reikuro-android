package id.my.reikuroanime.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_MIN_MS = 1500L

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

    // Semua layar sekarang gelap (splash, onboarding, login, beranda, detail anime),
    // jadi ikon status bar dan navigation bar selalu putih.
    val activity = LocalActivity.current
    val view = LocalView.current
    SideEffect {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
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
            authGate = authGate,
            onOpenAnime = { openSlug = it },
            onLogout = {
                scope.launch { store.clear() }
                onboardingStore.markDone()
                session = null
            }
        )
    }
}
