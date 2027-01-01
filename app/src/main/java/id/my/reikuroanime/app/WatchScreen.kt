package id.my.reikuroanime.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.AsyncImage
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WsBg = Color(0xFF050B16)
private val WsCard = Color(0xFF0A2E63)
private val WsSoft = Color(0xFF9AAAC0)
private val WsDark = Color(0xFF111111)
private val WsLockGray = Color(0xFF64748B)
private val WsLockedBorder = Color(0xFF163A5F)
private val WsBarTrack = Color(0xFF163A5F)

private sealed interface WsPlay {
    data object Idle : WsPlay
    data object Playing : WsPlay
    data class Failed(val message: String, val canRetry: Boolean) : WsPlay
}

private sealed interface WsLoad {
    data object Loading : WsLoad
    data class Ready(val detail: AnimeDetail, val episodes: List<Episode>) : WsLoad
    data class Failed(val message: String) : WsLoad
}

// Jenis video dari bagian alamat sebelum tanda ? atau #. Hanya https, mp4, dan m3u8.
private fun wsMimeOf(url: String): String? {
    if (!url.startsWith("https://")) return null
    val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
    return when {
        path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
        path.endsWith(".mp4") -> MimeTypes.VIDEO_MP4
        else -> null
    }
}

private fun wsDate(iso: String): String {
    if (iso.length < 10) return ""
    val month = iso.substring(5, 7).toIntOrNull() ?: return ""
    val day = iso.substring(8, 10).toIntOrNull() ?: return ""
    if (month !in 1..12) return ""
    val names = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    return day.toString() + " " + names[month - 1] + " " + iso.substring(0, 4)
}

private fun wsCount(n: Long): String {
    val text = when {
        n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000L -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
    return text.replace(".0", "")
}

@Composable
private fun WsBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0x66000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.5.dp.toPx()
            drawLine(Color.White, Offset(w * 0.85f, h * 0.5f), Offset(w * 0.15f, h * 0.5f), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.2f), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun WsLock(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.14f
        drawRoundRect(color, Offset(w * 0.12f, h * 0.44f), Size(w * 0.76f, h * 0.50f), CornerRadius(w * 0.12f, w * 0.12f))
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, h * 0.06f),
            size = Size(w * 0.48f, h * 0.8f),
            style = Stroke(width = sw)
        )
    }
}

@Composable
private fun WsEpisodeBox(number: Int, current: Boolean, locked: Boolean, progress: EpisodeProgressItem?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = when {
        current -> BlueTheme.Cyan
        locked -> WsLockedBorder
        else -> BlueTheme.Cyan
    }
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(shape)
            .background(if (current) BlueTheme.Cyan else WsCard)
            .border(1.5.dp, borderColor, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            color = if (current) WsDark else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(3.dp)
        ) {
            val w = size.width
            val h = size.height
            val r = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(WsBarTrack, Offset.Zero, Size(w, h), r)
            val frac = when {
                progress == null -> 0f
                progress.completed -> 1f
                else -> {
                    val d = progress.durationSeconds ?: 0
                    if (d > 0) (progress.progressSeconds.toFloat() / d).coerceIn(0.08f, 1f) else 0.08f
                }
            }
            if (frac > 0f) drawRoundRect(BlueTheme.Cyan, Offset.Zero, Size(w * frac, h), r)
        }
        if (locked && !current) {
            WsLock(
                color = WsLockGray,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 5.dp)
                    .size(11.dp)
            )
        }
    }
}

@Composable
private fun WsPlayerArea(
    play: WsPlay,
    busy: Boolean,
    player: ExoPlayer,
    title: String,
    subtitle: String,
    onToggleFullscreen: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    hasNext: Boolean,
    onNext: () -> Unit,
    hasPrev: Boolean,
    onPrev: () -> Unit,
    autoNext: Boolean,
    onAutoNextChange: (Boolean) -> Unit,
    qualityLabel: String? = null,
    onQualityClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(Color.Black)) {
        when (play) {
            WsPlay.Playing -> WatchPlayer(
                player = player,
                title = title,
                subtitle = subtitle,
                fullscreen = false,
                onToggleFullscreen = onToggleFullscreen,
                hasNext = hasNext,
                onNext = onNext,
                hasPrev = hasPrev,
                onPrev = onPrev,
                autoNext = autoNext,
                onAutoNextChange = onAutoNextChange,
                qualityLabel = qualityLabel,
                onQualityClick = onQualityClick,
                modifier = Modifier.fillMaxSize()
            )
            is WsPlay.Failed -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = play.message, color = Color.White, fontSize = 14.sp)
                if (play.canRetry) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueTheme.Cyan)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(text = "Coba lagi", color = WsDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            WsPlay.Idle -> {
                if (!busy) {
                    Text(
                        text = "Pilih episode untuk memutar.",
                        color = WsSoft,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        if (busy) {
            CircularProgressIndicator(
                color = BlueTheme.Cyan,
                modifier = Modifier.align(Alignment.Center).size(36.dp)
            )
        }
    }
}

@Composable
private fun WsInfo(detail: AnimeDetail, episode: Episode?, expanded: Boolean, onToggle: () -> Unit, onReport: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(
                model = detail.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(CircleShape).background(WsCard)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = detail.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (episode != null) {
                    val date = wsDate(episode.publishedAt)
                    Text(
                        text = "Episode " + episode.number + "  -  " + wsCount(episode.viewCount) + " tonton" +
                            (if (date.isNotEmpty()) "  -  $date" else ""),
                        color = WsSoft,
                        fontSize = 13.sp
                    )
                }
            }
            if (episode != null) {
                Text(
                    text = "Report",
                    color = BlueTheme.Cyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, BlueTheme.Cyan, RoundedCornerShape(10.dp))
                        .clickable(onClick = onReport)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        val synopsis = detail.synopsis
        if (!synopsis.isNullOrBlank()) {
            Text(
                text = synopsis,
                color = WsSoft,
                fontSize = 14.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (synopsis.length > 160) {
                Text(
                    text = if (expanded) "Sembunyikan" else "Selengkapnya",
                    color = BlueTheme.Cyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onToggle)
                )
            }
        }
    }
}

@Composable
private fun WsEpisodes(
    episodes: List<Episode>,
    currentId: String,
    access: AccessResponse?,
    unlocked: Set<String>?,
    progress: Map<String, EpisodeProgressItem>,
    onPick: (Episode) -> Unit
) {
    val listState = rememberLazyListState()
    val index = episodes.indexOfFirst { it.id == currentId }
    LaunchedEffect(index) {
        if (index >= 0) listState.animateScrollToItem(index)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Episode List", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (access != null) {
                if (access.premiumActive) {
                    Text(text = "Premium", color = BlueTheme.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(
                            painter = painterResource(R.drawable.token),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = access.tokenBalance.toString(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(episodes, key = { it.id }) { ep ->
                val open = access?.premiumActive == true || (unlocked != null && ep.id in unlocked)
                val knownLocked = access != null && unlocked != null && !open
                WsEpisodeBox(
                    number = ep.number,
                    current = ep.id == currentId,
                    locked = knownLocked,
                    progress = progress[ep.id],
                    onClick = { onPick(ep) }
                )
            }
        }
    }
}

@Composable
private fun WsDialogButton(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, BlueTheme.Cyan, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = BlueTheme.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(text = "Coming soon", color = WsSoft, fontSize = 12.sp)
    }
}

// Halaman Watch: pemutar, info episode, Episode List, konfirmasi token, dan layar penuh.
@Composable
fun WatchScreen(slug: String, startEpisodeId: String, authGate: AuthGate, mini: Boolean, onMinimize: () -> Unit, onExpand: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    var load by remember(slug) { mutableStateOf<WsLoad>(WsLoad.Loading) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var access by remember { mutableStateOf<AccessResponse?>(null) }
    var unlocked by remember { mutableStateOf<Set<String>?>(null) }
    var currentId by remember { mutableStateOf(startEpisodeId) }
    var progressMap by remember { mutableStateOf<Map<String, EpisodeProgressItem>>(emptyMap()) }
    LaunchedEffect(slug, currentId) {
        try {
            val items = authGate.call { token -> AnimeApi.getProgress(slug, token) }
            progressMap = items.associateBy { it.episodeId }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: garis progres tidak tampil.
        }
    }
    var play by remember { mutableStateOf<WsPlay>(WsPlay.Idle) }
    var qualityList by remember { mutableStateOf<List<Int>>(emptyList()) }
    var hasAutoQ by remember { mutableStateOf(false) }
    var selectedQ by remember { mutableStateOf<Int?>(null) }
    var qualityText by remember { mutableStateOf<String?>(null) }
    var showQuality by remember { mutableStateOf(false) }
    var showDownload by remember { mutableStateOf(false) }
    var dlBusy by remember { mutableStateOf(false) }
    var shareBusy by remember { mutableStateOf(false) }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { _ -> }
    var sources by remember { mutableStateOf<List<QualitySource>>(emptyList()) }
    var sourceIdx by remember { mutableStateOf(0) }
    var qBusy by remember { mutableStateOf(false) }
    var srcRefreshed by remember { mutableStateOf(false) }
    var errTick by remember { mutableStateOf(0) }
    var lastErrCode by remember { mutableStateOf(0) }
    var playedH by remember { mutableStateOf(0) }
    // Tulisan kualitas: pada Auto memakai resolusi terdekat dari tinggi video yang diputar.
    val shownQuality: String? = when {
        qualityText == null -> null
        selectedQ != null -> qualityText
        playedH <= 0 || qualityList.isEmpty() -> "Auto"
        else -> qualityLabel(qualityList.minByOrNull { kotlin.math.abs(it - playedH) })
    }
    var busy by remember { mutableStateOf(false) }
    var confirmEp by remember { mutableStateOf<Episode?>(null) }
    var noTokens by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var autoNext by remember { mutableStateOf(true) }
    var ended by remember { mutableStateOf(false) }

    var reactionLikes by remember { mutableIntStateOf(0) }
    var reactionDislikes by remember { mutableIntStateOf(0) }
    var reactionMine by remember { mutableStateOf<String?>(null) }
    var reactionReady by remember { mutableStateOf(false) }
    var reactionBusy by remember { mutableStateOf(false) }

    // Memuat jumlah suka/tidak suka dan pilihan saya tiap ganti episode.
    LaunchedEffect(currentId) {
        reactionReady = false
        reactionLikes = 0
        reactionDislikes = 0
        reactionMine = null
        val id = currentId
        val st = try {
            authGate.call { token -> ReactionApi.load(token, id) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (st != null && currentId == id) {
            reactionLikes = st.likes
            reactionDislikes = st.dislikes
            reactionMine = st.mine
            reactionReady = true
        }
    }

    // Ketuk Suka/Tidak suka: angka berubah langsung, kembali seperti semula kalau gagal.
    fun shareEpisode(animeTitle: String, number: String) {
        if (shareBusy) return
        shareBusy = true
        val id = currentId
        scope.launch {
            val link = ShareApi.getShareInfo()
            val label = if (number.isEmpty()) animeTitle else animeTitle + " Episode " + number
            val text = if (link == null) {
                "Nonton " + label + " di Reikuro Anime"
            } else {
                "Nonton " + label + " di Reikuro Anime\n" + link
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            try {
                context.startActivity(Intent.createChooser(send, "Bagikan"))
            } catch (e: Exception) {
                Toast.makeText(context, "Tidak bisa membuka menu bagikan.", Toast.LENGTH_SHORT).show()
                shareBusy = false
                return@launch
            }
            shareBusy = false
            try {
                authGate.call { token -> ShareApi.recordShare(token, id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }
    }

    fun pickReaction(kind: String) {
        if (!reactionReady || reactionBusy) return
        val id = currentId
        val oldL = reactionLikes
        val oldD = reactionDislikes
        val oldMine = reactionMine
        val clearing = oldMine == kind
        var newL = oldL
        var newD = oldD
        if (oldMine == ReactionType.LIKE) newL -= 1
        if (oldMine == ReactionType.DISLIKE) newD -= 1
        if (!clearing) {
            if (kind == ReactionType.LIKE) newL += 1 else newD += 1
        }
        reactionLikes = maxOf(newL, 0)
        reactionDislikes = maxOf(newD, 0)
        reactionMine = if (clearing) null else kind
        reactionBusy = true
        scope.launch {
            val msg: String? = try {
                val r = authGate.call { token ->
                    if (clearing) ReactionApi.clear(token, id) else ReactionApi.set(token, id, kind)
                }
                if (r is ReactionResult.Failed) r.message else null
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                pesanGalat(e)
            } catch (e: Exception) {
                "Gagal menyimpan pilihan. Periksa koneksi."
            }
            if (msg != null) {
                if (currentId == id) {
                    reactionLikes = oldL
                    reactionDislikes = oldD
                    reactionMine = oldMine
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            reactionBusy = false
        }
    }

    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                PipState.arm(isPlaying)
            }

            override fun onPlaybackStateChanged(state: Int) {
                ended = state == Player.STATE_ENDED
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                playedH = videoSize.height
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                lastErrCode = error.errorCode
                errTick++
            }
        }
        player.addListener(listener)
        val owner = activity as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            player.removeListener(listener)
            PipState.arm(false)
            player.release()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            val w = activity?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun setFullscreen(on: Boolean) {
        val act = activity
        if (act != null) {
            val controller = WindowCompat.getInsetsController(act.window, view)
            if (on) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        fullscreen = on
    }

    // Memutar satu sumber dari daftar. false kalau alamatnya tidak ada atau bukan https.
    // HLS pilihan manual: tinggi video dibatasi. Selain itu batas dilepas.
    fun playSource(list: List<QualitySource>, index: Int, positionMs: Long, autoPlay: Boolean): Boolean {
        val src = list.getOrNull(index) ?: return false
        if (!src.url.startsWith("https://")) return false
        val mime = if (src.kind == "hls") MimeTypes.APPLICATION_M3U8 else MimeTypes.VIDEO_MP4
        val builder = player.trackSelectionParameters.buildUpon()
        val maxH = src.maxHeight
        if (src.kind == "hls" && maxH != null) {
            builder.setMaxVideoSize(Int.MAX_VALUE, maxH)
        } else {
            builder.clearVideoSizeConstraints()
        }
        player.trackSelectionParameters = builder.build()
        val item = MediaItem.Builder().setUri(src.url).setMimeType(mime).build()
        player.setMediaItem(item, positionMs)
        player.prepare()
        player.playWhenReady = autoPlay
        return true
    }

    // Ganti kualitas: posisi dan status play/pause dipertahankan. Tidak memanggil PlayApi.play.
    fun startDownload(q: Int, animeTitle: String, number: String) {
        val epId = currentId ?: return
        if (dlBusy) return
        if (ReikuroDownloadService.running) {
            Toast.makeText(context, "Masih ada unduhan yang berjalan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        dlBusy = true
        scope.launch {
            try {
                val r = authGate.call { token -> QualityApi.source(token, epId, q) }
                if (r is QualitySourceResult.Success) {
                    val mp4 = r.data.sources.firstOrNull { it.kind == "mp4" && it.url.isNotBlank() }
                    if (mp4 == null) {
                        Toast.makeText(context, "Resolusi ini tidak bisa diunduh.", Toast.LENGTH_SHORT).show()
                    } else {
                        val name = if (number.isEmpty()) animeTitle else animeTitle + " - Episode " + number
                        val file = name + " - " + q + "p"
                        val label = name + " (" + q + "p)"
                        if (ReikuroDownloadService.start(context, mp4.url, file, label)) {
                            Toast.makeText(context, "Download dimulai. Lihat notifikasi.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Tidak bisa memulai unduhan.", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else if (r is QualitySourceResult.NotUnlocked) {
                    Toast.makeText(context, r.message, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Resolusi ini tidak tersedia.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memulai unduhan. Coba lagi.", Toast.LENGTH_SHORT).show()
            } finally {
                dlBusy = false
            }
        }
    }

    suspend fun changeQuality(q: Int?) {
        val epId = currentId ?: return
        if (qBusy || play !is WsPlay.Playing) return
        if (q == selectedQ) return
        val pos = player.currentPosition
        val wasPlaying = player.playWhenReady
        qBusy = true
        try {
            val r = authGate.call { token -> QualityApi.source(token, epId, q) }
            if (r is QualitySourceResult.Success && r.data.sources.isNotEmpty()) {
                if (playSource(r.data.sources, 0, pos, wasPlaying)) {
                    sources = r.data.sources
                    sourceIdx = 0
                    selectedQ = q
                    qualityText = qualityLabel(q)
                    srcRefreshed = false
                } else {
                    android.widget.Toast.makeText(context, "Kualitas ini tidak dapat diputar.", android.widget.Toast.LENGTH_SHORT).show()
                }
            } else if (r is QualitySourceResult.NotUnlocked) {
                android.widget.Toast.makeText(context, r.message, android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(context, "Kualitas ini tidak tersedia.", android.widget.Toast.LENGTH_SHORT).show()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Gagal mengganti kualitas. Coba lagi.", android.widget.Toast.LENGTH_SHORT).show()
        } finally {
            qBusy = false
        }
    }

    // Galat pemutar: segarkan sumber sekali (alamat kedaluwarsa), lalu coba sumber berikutnya.
    LaunchedEffect(errTick) {
        if (errTick == 0) return@LaunchedEffect
        if (play !is WsPlay.Playing) return@LaunchedEffect
        if (sources.isEmpty()) return@LaunchedEffect
        val pos = player.currentPosition
        val epId = currentId
        val badStatus = lastErrCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        if (badStatus && !srcRefreshed && epId != null) {
            srcRefreshed = true
            var refreshed = false
            try {
                val r = authGate.call { token -> QualityApi.source(token, epId, selectedQ) }
                if (r is QualitySourceResult.Success && r.data.sources.isNotEmpty()) {
                    if (playSource(r.data.sources, 0, pos, true)) {
                        sources = r.data.sources
                        sourceIdx = 0
                        refreshed = true
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                refreshed = false
            }
            if (refreshed) return@LaunchedEffect
        }
        val next = sourceIdx + 1
        if (next < sources.size && playSource(sources, next, pos, true)) {
            sourceIdx = next
            return@LaunchedEffect
        }
        player.stop()
        play = WsPlay.Failed("Video sedang tidak dapat diputar. Silakan coba beberapa saat lagi.", true)
    }

    // Memutar satu episode. Episode terkunci meminta konfirmasi dulu (confirmed = false).
    suspend fun requestPlay(ep: Episode, confirmed: Boolean) {
        if (busy) return
        val acc = access
        val un = unlocked
        val premium = acc?.premiumActive == true
        val isOpen = premium || (un != null && ep.id in un)
        if (!isOpen && !confirmed) {
            if (acc != null && acc.tokenBalance <= 0) {
                noTokens = true
            } else {
                confirmEp = ep
            }
            return
        }
        busy = true
        try {
            when (val result = authGate.call { token -> PlayApi.play(token, ep.id) }) {
                is PlayResult.Success -> {
                    val data = result.data
                    val prev = access
                    if (prev != null) access = prev.copy(tokenBalance = data.tokenBalance)
                    if (data.access == "token_spent") unlocked = (unlocked ?: emptySet()) + ep.id
                    currentId = ep.id
                    val fallbackUrl = data.servers.firstOrNull { it.embedUrl.isNotBlank() }?.embedUrl
                    qualityList = data.qualities
                    hasAutoQ = false
                    selectedQ = null
                    qualityText = null
                    sources = emptyList()
                    sourceIdx = 0
                    srcRefreshed = false
                    playedH = 0
                    var started = false
                    if (data.qualities.isNotEmpty()) {
                        try {
                            val q = authGate.call { token -> QualityApi.qualities(token, ep.id) }
                            val r = authGate.call { token -> QualityApi.source(token, ep.id, null) }
                            if (q.qualities.isNotEmpty() && r is QualitySourceResult.Success && r.data.sources.isNotEmpty()) {
                                if (playSource(r.data.sources, 0, 0L, true)) {
                                    started = true
                                    qualityList = q.qualities
                                    hasAutoQ = q.hasAuto
                                    sources = r.data.sources
                                    selectedQ = r.data.resolutionText.toIntOrNull()
                                    qualityText = qualityLabel(selectedQ)
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            started = false
                        }
                    }
                    if (started) {
                        play = WsPlay.Playing
                    } else {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearVideoSizeConstraints().build()
                        val mime = if (fallbackUrl == null) null else wsMimeOf(fallbackUrl)
                        if (fallbackUrl == null) {
                            play = WsPlay.Failed("Video belum tersedia.", true)
                        } else if (mime == null) {
                            play = WsPlay.Failed("Alamat video tidak didukung.", false)
                        } else {
                            val item = MediaItem.Builder().setUri(fallbackUrl).setMimeType(mime).build()
                            player.setMediaItem(item)
                            player.prepare()
                            player.playWhenReady = true
                            play = WsPlay.Playing
                        }
                    }
                }
                is PlayResult.NoTokens -> {
                    noTokens = true
                }
                is PlayResult.Unavailable -> {
                    currentId = ep.id
                    player.stop()
                    play = WsPlay.Failed(result.message, true)
                }
                is PlayResult.NotFound -> {
                    currentId = ep.id
                    player.stop()
                    play = WsPlay.Failed(result.message, false)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            play = WsPlay.Failed(pesanGalat(e), true)
        } finally {
            busy = false
        }
    }

    suspend fun saveProgressNow() {
        val dur = player.duration
        if (dur == C.TIME_UNSET || dur <= 0L) return
        val posSec = (player.currentPosition / 1000L).toInt()
        val durSec = (dur / 1000L).toInt().coerceAtLeast(1)
        if (posSec <= 0) return
        try {
            authGate.call { token -> PlayApi.saveProgress(token, currentId, posSec, durSec) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: progres hanya pelengkap.
        }
    }

    LaunchedEffect(slug, reloadKey) {
        load = WsLoad.Loading
        val ready: WsLoad.Ready
        try {
            val detail = AnimeApi.getAnime(slug)
            val episodes = AnimeApi.getEpisodes(slug).sortedBy { it.number }
            ready = WsLoad.Ready(detail, episodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            load = WsLoad.Failed(pesanGalat(e))
            return@LaunchedEffect
        }
        load = ready
        try {
            access = authGate.call { token -> AnimeApi.getAccess(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: saldo token tidak tampil.
        }
        try {
            unlocked = authGate.call { token -> AnimeApi.getUnlocks(slug, token) }.toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Diabaikan: status kunci tidak diketahui.
        }
        val first = ready.episodes.firstOrNull { it.id == startEpisodeId }
        if (first != null) {
            requestPlay(first, false)
        } else {
            play = WsPlay.Failed("Episode tidak ditemukan.", false)
        }
    }

    LaunchedEffect(currentId, playing, play) {
        if (play !is WsPlay.Playing) return@LaunchedEffect
        if (!playing) {
            saveProgressNow()
            return@LaunchedEffect
        }
        while (true) {
            delay(15_000)
            saveProgressNow()
        }
    }

    LaunchedEffect(fullscreen, play) {
        if (fullscreen && play !is WsPlay.Playing) setFullscreen(false)
    }

    val nextEpisode: Episode? = run {
        val ld = load
        if (ld is WsLoad.Ready) {
            val cur = ld.episodes.firstOrNull { it.id == currentId }
            if (cur == null) null else ld.episodes.firstOrNull { it.number > cur.number }
        } else {
            null
        }
    }

    val prevEpisode: Episode? = run {
        val ld = load
        if (ld is WsLoad.Ready) {
            val cur = ld.episodes.firstOrNull { it.id == currentId }
            if (cur == null) null else ld.episodes.filter { it.number < cur.number }.maxByOrNull { it.number }
        } else {
            null
        }
    }

    LaunchedEffect(ended) {
        if (!ended) return@LaunchedEffect
        saveProgressNow()
        val nx = nextEpisode
        if (autoNext && nx != null && play is WsPlay.Playing) {
            requestPlay(nx, false)
        }
    }

    var lockedScreen by remember { mutableStateOf(false) }
    var commentOverlay by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val showMini = mini && !PipState.inPip
    BackHandler(enabled = !mini) {
        if (lockedScreen) {
            Toast.makeText(context, "Layar terkunci", Toast.LENGTH_SHORT).show()
        } else if (fullscreen) {
            setFullscreen(false)
        } else if (playing) {
            onMinimize()
        } else {
            onBack()
        }
    }

    if (showMini) {
        MiniPlayer(player = player, playing = playing, onExpand = onExpand, onClose = onBack)
    }
    if (!showMini) Box(modifier = Modifier.fillMaxSize().background(if (fullscreen) Color.Black else WsBg).pointerInput(Unit) { detectTapGestures { } }) {
        when (val l = load) {
            is WsLoad.Loading -> {
                Text(text = "Memuat...", color = WsSoft, modifier = Modifier.align(Alignment.Center))
                WsBackButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp)
                )
            }
            is WsLoad.Failed -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = l.message, color = Color.White, fontSize = 15.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(BlueTheme.Cyan)
                            .clickable { reloadKey++ }
                            .padding(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text(text = "Coba lagi", color = WsDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                WsBackButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp)
                )
            }
            is WsLoad.Ready -> {
                if (showQuality) {
                    QualitySheet(
                        qualities = qualityList,
                        hasAuto = hasAutoQ,
                        selected = selectedQ,
                        onSelect = { q ->
                            showQuality = false
                            scope.launch { changeQuality(q) }
                        },
                        onDismiss = { showQuality = false }
                    )
                }
                val episode = l.episodes.firstOrNull { it.id == currentId }
                if (showDownload) {
                    DownloadSheet(
                        qualities = qualityList,
                        onPick = { q ->
                            showDownload = false
                            startDownload(q, l.detail.title, episode?.number?.toString() ?: "")
                        },
                        onDismiss = { showDownload = false }
                    )
                }
                val subtitle = if (episode != null) "Episode " + episode.number else ""
                if ((fullscreen || PipState.inPip) && play is WsPlay.Playing) {
                    WatchPlayer(
                        player = player,
                        title = l.detail.title,
                        subtitle = subtitle,
                        fullscreen = true,
                        onToggleFullscreen = { setFullscreen(false) },
                        onLockChange = { lockedScreen = it },
                        hasNext = nextEpisode != null,
                        onNext = {
                            val nx = nextEpisode
                            if (nx != null) scope.launch { requestPlay(nx, false) }
                        },
                        hasPrev = prevEpisode != null,
                        onPrev = {
                            val pv = prevEpisode
                            if (pv != null) scope.launch { requestPlay(pv, false) }
                        },
                        autoNext = autoNext,
                        onAutoNextChange = { autoNext = it },
                        qualityLabel = shownQuality,
                        onQualityClick = { showQuality = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        WsPlayerArea(
                            play = play,
                            busy = busy,
                            player = player,
                            title = l.detail.title,
                            subtitle = subtitle,
                            onToggleFullscreen = { setFullscreen(true) },
                            onRetry = {
                                val ep = l.episodes.firstOrNull { it.id == currentId }
                                if (ep != null) scope.launch { requestPlay(ep, true) }
                            },
                            onBack = onBack,
                            hasNext = nextEpisode != null,
                            onNext = {
                                val nx = nextEpisode
                                if (nx != null) scope.launch { requestPlay(nx, false) }
                            },
                            hasPrev = prevEpisode != null,
                            onPrev = {
                                val pv = prevEpisode
                                if (pv != null) scope.launch { requestPlay(pv, false) }
                            },
                            autoNext = autoNext,
                            onAutoNextChange = { autoNext = it },
                            qualityLabel = shownQuality,
                            onQualityClick = { showQuality = true },
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding()
                                .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                                .navigationBarsPadding()
                        ) {
                            ReactionBar(
                                likes = reactionLikes,
                                dislikes = reactionDislikes,
                                mine = reactionMine,
                                enabled = reactionReady && !reactionBusy,
                                onLike = { pickReaction(ReactionType.LIKE) },
                                onDislike = { pickReaction(ReactionType.DISLIKE) },
                                trailing = {
                                    Row {
                                        if (shownQuality != null) {
                                            QualityPill(label = shownQuality ?: "", enabled = !qBusy, onClick = { showQuality = true })
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        if (EpisodeDownloader.isSupported() && qualityList.isNotEmpty()) {
                                            DownloadPill(
                                                enabled = !dlBusy,
                                                onClick = { showDownload = true }
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        SharePill(
                                            enabled = !shareBusy,
                                            onClick = { shareEpisode(l.detail.title, episode?.number?.toString() ?: "") }
                                        )
                                    }
                                }
                            )
                            WsInfo(
                                detail = l.detail,
                                episode = episode,
                                expanded = expanded,
                                onToggle = { expanded = !expanded },
                                onReport = { showReport = true }
                            )
                            WsEpisodes(
                                episodes = l.episodes,
                                currentId = currentId,
                                access = access,
                                unlocked = unlocked,
                                progress = progressMap,
                                onPick = { ep ->
                                    if (!(ep.id == currentId && play is WsPlay.Playing)) {
                                        scope.launch { requestPlay(ep, false) }
                                    }
                                }
                            )
                            CommentSection(
                                episodeId = currentId,
                                authGate = authGate,
                                onOverlay = { commentOverlay = it }
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                        commentOverlay?.invoke()
                        }
                    }
                }
            }
        }
    }

    val ce = confirmEp
    if (ce != null) {
        AlertDialog(
            onDismissRequest = { confirmEp = null },
            containerColor = WsCard,
            titleContentColor = Color.White,
            textContentColor = WsSoft,
            title = { Text("Buka episode ini?") },
            text = {
                Text(
                    "Episode " + ce.number + " akan dibuka permanen dengan 1 token. Saldo kamu: " +
                        (access?.tokenBalance ?: 0) + " token."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEp = null
                        scope.launch { requestPlay(ce, true) }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = BlueTheme.Cyan)
                ) { Text("Buka") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmEp = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = WsSoft)
                ) { Text("Batal") }
            }
        )
    }

    if (showReport) {
        ReportDialog(
            sending = reporting,
            onCancel = { showReport = false },
            onSend = { category ->
                reporting = true
                val episodeId = currentId
                scope.launch {
                    val msg = try {
                        when (val r = authGate.call { token -> ReportApi.send(token, category, episodeId) }) {
                            is ReportResult.Sent -> "Laporan terkirim. Terima kasih."
                            is ReportResult.Failed -> r.message
                        }
                    } catch (e: ApiException) {
                        pesanGalat(e)
                    } catch (e: Exception) {
                        "Gagal mengirim laporan. Periksa koneksi."
                    }
                    reporting = false
                    showReport = false
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (noTokens) {
        AlertDialog(
            onDismissRequest = { noTokens = false },
            containerColor = WsCard,
            titleContentColor = Color.White,
            textContentColor = WsSoft,
            title = { Text("Token habis") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Token kamu tidak cukup untuk membuka episode ini.")
                    WsDialogButton("Beli Premium") {
                        Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                    }
                    WsDialogButton("Tonton Iklan") {
                        Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { noTokens = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = BlueTheme.Cyan)
                ) { Text("Tutup") }
            }
        )
    }
}
