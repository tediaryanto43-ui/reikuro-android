package id.my.reikuroanime.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_MIN_MS = 1500L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Mode Lite hanya dibaca saat aplikasi dimulai (bukan saat layar diputar).
        if (savedInstanceState == null || !LiteMode.loaded) LiteMode.load(SettingsStore(this))
        PipState.supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        PipState.onArmedChanged = { updatePip() }
        PipState.enterNow = { enterPipNow() }
        Push.createChannels(this)
        if (savedInstanceState == null) Push.readIntent(intent)
        addOnPictureInPictureModeChangedListener(
            androidx.core.util.Consumer { info -> PipState.inPip = info.isInPictureInPictureMode }
        )
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.foundation.LocalOverscrollFactory provides null
                    ) {
                        AppRoot()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Push.readIntent(intent)
    }

    private fun pipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(PipState.armed)
        }
        return builder.build()
    }

    // Dipanggil saat video mulai atau berhenti diputar di layar Watch.
    private fun updatePip() {
        if (!PipState.supported) return
        try {
            setPictureInPictureParams(pipParams())
        } catch (e: Exception) {
        }
    }

    private fun enterPipNow() {
        if (!PipState.supported) return
        try {
            enterPictureInPictureMode(pipParams())
        } catch (e: Exception) {
        }
    }

    // Android 8 sampai 11: masuk PiP saat tombol Home ditekan. Android 12 ke atas memakai auto enter.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (PipState.supported && PipState.armed && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            enterPipNow()
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val store = remember { TokenStore(context) }
    val onboardingStore = remember { OnboardingStore(context) }
    val settingsStore = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf<SessionResponse?>(null) }
    var checking by remember { mutableStateOf(true) }
    // Sesi tersimpan ada, tapi server tidak bisa dihubungi.
    var offline by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    var openSlug by rememberSaveable { mutableStateOf<String?>(null) }
    var watchEpisodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var watchSlug by rememberSaveable { mutableStateOf<String?>(null) }
    var watchMini by rememberSaveable { mutableStateOf(false) }
    var showNotif by rememberSaveable { mutableStateOf(false) }
    val weekListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val newGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var unread by remember { mutableStateOf(0) }
    // Saklar Update Anime di Pengaturan: kalau mati, titik di lonceng beranda tidak tampil.
    var notifEnabled by remember { mutableStateOf(settingsStore.isNewEpisodeNotifOn()) }

    // Memperbarui token otomatis kalau access token (15 menit) habis.
    // Sesi yang habis total mengembalikan pengguna ke halaman login.
    val authGate = remember {
        AuthGate(
            store = store,
            getSession = { session },
            onRenewed = { session = it },
            onExpired = {
                Push.clear(context)
                session = null
                openSlug = null
                watchEpisodeId = null
                watchSlug = null
                watchMini = false
                showNotif = false
                showSettings = false
                unread = 0
            }
        )
    }

    LaunchedEffect(retry) {
        var gagalTerhubung = false
        val started = SystemClock.elapsedRealtime()
        val saved = store.load()
        if (saved != null) {
            try {
                val fresh = AuthApi.refresh(saved)
                store.save(fresh.refreshToken)
                session = fresh
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                // 401 = token ditolak server: hapus. Server galat/sibuk: tawarkan Coba lagi.
                if (e.code == 401) { store.clear(); Push.clear(context) }
                else if (e.code == 429 || e.code >= 500) gagalTerhubung = true
            } catch (e: Exception) {
                // Jaringan putus dan sejenisnya: token dibiarkan, tawarkan Coba lagi.
                gagalTerhubung = true
            }
        }
        val remaining = SPLASH_MIN_MS - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0) delay(remaining)
        offline = gagalTerhubung
        checking = false
    }

    // Permintaan putar dari Detail Anime yang dibuka di halaman profil.
    val play = PlayerBridge.request
    LaunchedEffect(play) {
        if (play != null) {
            watchSlug = play.first
            watchEpisodeId = play.second
            watchMini = false
            PlayerBridge.request = null
        }
    }
    SideEffect {
        if (PlayerBridge.request == null && (watchSlug == null || watchMini)) PlayerBridge.covering = false
    }

    val current = session
    val slug = openSlug
    val watchId = watchEpisodeId

    PushEffects(current != null && !checking, authGate, settingsStore)
    val pushTap = Push.tap
    LaunchedEffect(pushTap, current != null, checking) {
        if (pushTap != null && current != null && !checking) {
            openSlug = null
            if (watchSlug != null) watchMini = true
            showSettings = false
            showNotif = true
        }
    }

    // Jumlah notifikasi yang belum dibaca (titik emas di lonceng beranda).
    // Dimuat saat sudah masuk dan setiap kali kembali ke beranda. Kalau gagal: titik mati.
    // Saat layar Notifikasi terbuka, jumlahnya diatur oleh layar itu sendiri.
    val notifView = LocalView.current
    LaunchedEffect(current != null, showNotif, slug) {
        if (current == null || showNotif || slug != null) {
            return@LaunchedEffect
        }
        // Diperiksa ulang tiap 30 detik selama aplikasi terlihat.
        while (true) {
            if (notifView.windowVisibility == android.view.View.VISIBLE) {
                try {
                    unread = authGate.call { token -> NotificationApi.getNotifications(token, 1) }.unreadCount
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Diabaikan: dicoba lagi pada putaran berikutnya.
                }
            }
            delay(30000)
        }
    }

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

    // Dipakai oleh Profil dan Pengaturan: hapus token tersimpan lalu kembali ke Login.
    val doLogout: () -> Unit = {
        scope.launch { store.clear() }
        Push.clear(context)
        onboardingStore.markDone()
        watchSlug = null
        watchEpisodeId = null
        watchMini = false
        showNotif = false
        showSettings = false
        unread = 0
        session = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
    if (checking) {
        SplashScreen()
    } else if (current == null && offline) {
        NoConnectionScreen(onRetry = { checking = true; retry++ })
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
        AnimeDetailScreen(slug = slug, authGate = authGate, onBack = { openSlug = null }, onWatch = { watchSlug = slug; watchEpisodeId = it; watchMini = false })
    } else if (showNotif) {
        NotificationScreen(
            authGate = authGate,
            onBack = { showNotif = false },
            onOpenAnime = { openSlug = it },
            onUnreadChanged = { unread = it }
        )
    } else {
        // Pengaturan ditampilkan DI ATAS beranda supaya tab Profil tetap terbuka saat kembali.
        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                session = current,
                authGate = authGate,
                unreadCount = if (notifEnabled) unread else 0,
                onOpenAnime = { openSlug = it },
                onOpenNotifications = { showNotif = true },
                onOpenSettings = { showSettings = true },
                onLogout = doLogout
            )
            if (PopularWeek.open) {
                PopularWeekScreen(weekListState, onBack = { PopularWeek.open = false }, onOpen = { openSlug = it })
            }
            if (NewAnime.open) {
                NewAnimeScreen(newGridState, onOpen = { openSlug = it })
            }
            if (showSettings) {
                androidx.activity.compose.BackHandler { showSettings = false }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    SettingsScreen(
                        session = current,
                        authGate = authGate,
                        settingsStore = settingsStore,
                        onBack = { showSettings = false },
                        onLogout = doLogout,
                        onNotifChanged = { notifEnabled = it }
                    )
                }
            }
        }
    }

    // Sesi tonton: lapisan tetap di atas layar lain, supaya video tidak mati saat pindah halaman.
    val wSlug = watchSlug
    if (current != null && wSlug != null && watchId != null) {
        androidx.compose.runtime.key(wSlug, watchId) {
        WatchScreen(
            slug = wSlug,
            startEpisodeId = watchId,
            authGate = authGate,
            mini = watchMini,
            onMinimize = { watchMini = true },
            onExpand = { watchMini = false },
            onBack = { watchSlug = null; watchEpisodeId = null; watchMini = false }
        )
        }
    }

    // Animasi saat mendapat gelar baru.
    if (!checking && !offline && current == null) LaunchedEffect(Unit) { resetTitleUnlock(context) }
    if (current != null && !checking) {
        TitleUnlock(authGate, settingsStore, canShow = !PipState.inPip && (watchSlug == null || watchMini))
    }

    // Popup peringatan dari admin, di atas semua layar.
    if (current != null && !checking && !PipState.inPip) WarningDialog(authGate)
    }
}
