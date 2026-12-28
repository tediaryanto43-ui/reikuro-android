package id.my.reikuroanime.app

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Video diunduh sekali ke cache, dipakai untuk pemutar dan thumbnail.
// Pilihan background terakhir, supaya halaman tidak mulai dari kosong.
private var lastSelected: ProfileBackground? = null

internal suspend fun prefetchBackground(context: Context, authGate: AuthGate) {
    try {
        val list = authGate.call { token -> BackgroundApi.list(token) }
        val item = list.backgrounds.firstOrNull { it.id == list.selectedId && (!it.locked || list.premium) }
        lastSelected = item
        if (item != null && item.kind == "video") {
            BackgroundCache.file(context, item)?.let { BackgroundCache.frame(it) }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        // Gagal: dimuat lagi saat halaman dibuka.
    }
}

private object BackgroundCache {
    val frames = ConcurrentHashMap<String, Bitmap>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun file(context: Context, item: ProfileBackground): File? =
        locks.getOrPut(item.id) { Mutex() }.withLock {
            withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.cacheDir, "backgrounds").apply { mkdirs() }
                    val target = File(dir, "${item.id}.mp4")
                    if (target.length() > 0L) return@withContext target
                    val part = File(dir, "${item.id}.part")
                    val connection = URL(item.url).openConnection() as HttpURLConnection
                    try {
                        connection.connectTimeout = 15000
                        connection.readTimeout = 30000
                        if (connection.responseCode != 200) return@withContext null
                        connection.inputStream.use { input ->
                            part.outputStream().use { output -> input.copyTo(output) }
                        }
                    } finally {
                        connection.disconnect()
                    }
                    if (part.renameTo(target)) target else null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
        }

    suspend fun frame(file: File): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.path)
            frames[file.name] ?: retriever.getFrameAtTime(0)?.let { Bitmap.createScaledBitmap(it, 320, 180, true) }?.also { frames[file.name] = it }
        } catch (e: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
            }
        }
    }
}

// item null = Original. play false = video hanya gambar diam.
@Composable
internal fun BackgroundView(item: ProfileBackground?, modifier: Modifier = Modifier, play: Boolean = true) {
    Box(
        modifier = if (item != null) modifier.background(BlueTheme.Bg) else modifier.background(
            Brush.linearGradient(listOf(BlueTheme.Royal, BlueTheme.Panel, BlueTheme.Bg))
        )
    ) {
        if (item != null) {
            key(item.id) {
                when {
                    item.kind != "video" -> RemoteImage(item.url, Modifier.fillMaxSize())
                    else -> {
                        BackgroundThumb(item)
                        if (play) BackgroundVideo(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundThumb(item: ProfileBackground) {
    val context = LocalContext.current
    val frame by produceState<Bitmap?>(BackgroundCache.frames[item.id + ".mp4"], item.id) {
        value = BackgroundCache.file(context, item)?.let { BackgroundCache.frame(it) }
    }
    val image = frame
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun BackgroundVideo(item: ProfileBackground) {
    val context = LocalContext.current
    val file by produceState<File?>(null, item.id) {
        value = BackgroundCache.file(context, item)
    }
    val source = file ?: return
    val player = remember(source) {
        ExoPlayer.Builder(context).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(Uri.fromFile(source)))
            prepare()
            playWhenReady = true
        }
    }
    val owner = context as? LifecycleOwner
    DisposableEffect(player, owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
            if (event == Lifecycle.Event.ON_START) player.play()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            player.release()
        }
    }
    ContentFrame(
        player = player,
        modifier = Modifier.fillMaxSize(),
        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
        contentScale = ContentScale.Crop,
        shutter = {}
    )
}

// null berarti Original (juga kalau Premium habis atau gagal memuat).
@Composable
internal fun rememberSelectedBackground(authGate: AuthGate, refresh: Any? = null): ProfileBackground? {
    val item by produceState<ProfileBackground?>(lastSelected, refresh) {
        try {
            val list = authGate.call { token -> BackgroundApi.list(token) }
            value = list.backgrounds.firstOrNull { it.id == list.selectedId && (!it.locked || list.premium) }
            lastSelected = value
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal memuat: tampilan sebelumnya tetap dipakai.
        }
    }
    return item
}
