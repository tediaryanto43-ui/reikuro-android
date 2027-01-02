package id.my.reikuroanime.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

private const val VB = "https://api.reikuroanime.my.id"
private val videoClient = HttpClient(OkHttp) {
    engine { config { writeTimeout(120, TimeUnit.SECONDS); readTimeout(120, TimeUnit.SECONDS) } }
}

private fun videoError(e: Exception) = (e as? ApiException)?.message ?: "Gagal. Periksa internet."

private suspend fun dmBytes(authGate: AuthGate, id: String, thumb: Boolean = false): ByteArray = authGate.call { token ->
    val response = videoClient.get(VB + "/dm/media/" + id + (if (thumb) "?thumb=1" else "")) { header(HttpHeaders.Authorization, "Bearer " + token) }
    val code = response.status.value
    if (code !in 200..299) throw ApiException(if (code == 410) "Sudah pernah dibuka." else "Media tidak tersedia.", code)
    response.body<ByteArray>()
}

@Composable
fun DmOnceToggle(on: Boolean, change: (Boolean) -> Unit) {
    Row(modifier = Modifier.clip(RoundedCornerShape(50)).background(BlueTheme.Deep).clickable { change(!on) }.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(if (on) BlueTheme.Cyan else BlueTheme.Bg), contentAlignment = Alignment.Center) {
            Text("1", color = if (on) BlueTheme.Bg else BlueTheme.Soft, fontSize = 12.sp)
        }
        Text("Sekali lihat", color = if (on) BlueTheme.Cyan else BlueTheme.Soft, fontSize = 13.sp)
    }
}

// Layar penuh. secure = tidak bisa di-screenshot.
@Composable
private fun DmViewer(file: File, video: Boolean, secure: Boolean, onClose: () -> Unit) {
    val policy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, securePolicy = policy)) {
        Column(modifier = Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
            Text("Tutup", color = BlueTheme.Cyan, modifier = Modifier.clickable { onClose() }.padding(8.dp))
            if (video) {
                var player by remember { mutableStateOf<VideoView?>(null) }
                var playing by remember { mutableStateOf(true) }
                var progress by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(player) {
                    while (true) {
                        player?.let { if (it.duration > 0) progress = it.currentPosition.toFloat() / it.duration }
                        delay(200)
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AndroidView(factory = { c ->
                        VideoView(c).apply {
                            setVideoPath(file.path)
                            setOnPreparedListener { start() }
                            setOnCompletionListener { playing = false }
                            player = this
                        }
                    })
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = BlueTheme.Cyan)
                Text(if (playing) "Jeda" else "Putar", color = Color.White, modifier = Modifier.clickable {
                    if (playing) player?.pause() else player?.start()
                    playing = !playing
                }.padding(12.dp))
            } else if (file.name.endsWith(".m4a")) {
                DmOnceAudio(file)
            } else {
                val image = remember(file) { BitmapFactory.decodeFile(file.path) }
                image?.let { Image(it.asImageBitmap(), "Foto", modifier = Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmCard(image: Bitmap?, label: String, onClick: () -> Unit, onLongPress: () -> Unit) {
    Box(
        modifier = Modifier.size(width = 220.dp, height = if (image != null) 220.dp else 64.dp).clip(RoundedCornerShape(12.dp))
            .background(BlueTheme.Deep).combinedClickable(onClick = onClick, onLongClick = onLongPress),
        contentAlignment = Alignment.Center
    ) {
        image?.let { Image(it.asImageBitmap(), "Video", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

// Unduh ke file sementara, tampilkan, lalu hapus saat ditutup.
@Composable
private fun rememberDmOpener(authGate: AuthGate, id: String, video: Boolean, secure: Boolean, voice: Boolean = false, onOpened: () -> Unit): Pair<String?, () -> Unit> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<File?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    file?.let { f -> DmViewer(f, video, secure) { f.delete(); file = null } }
    return note to {
        if (note != "Memuat...") {
            note = "Memuat..."
            scope.launch {
                try {
                    val bytes = dmBytes(authGate, id)
                    val target = File(context.cacheDir, "dm/view_" + id + (if (video) ".mp4" else if (voice) ".m4a" else ".jpg"))
                    withContext(Dispatchers.IO) { target.parentFile?.mkdirs(); target.writeBytes(bytes) }
                    file = target
                    note = null
                    onOpened()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    note = videoError(e)
                }
            }
        }
    }
}

@Composable
fun DmVideo(authGate: AuthGate, id: String, media: MsgMedia, onLongPress: () -> Unit) {
    var thumb by remember(id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(id) {
        try {
            val bytes = dmBytes(authGate, id, true)
            thumb = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tanpa gambar kecil, video tetap bisa diputar.
        }
    }
    val (note, open) = rememberDmOpener(authGate, id, true, false) {}
    val seconds = (media.durationMs ?: 0) / 1000
    DmCard(thumb, note ?: ("Putar video " + seconds / 60 + ":" + (seconds % 60).toString().padStart(2, '0')), open, onLongPress)
}

@Composable
fun DmOnce(authGate: AuthGate, id: String, media: MsgMedia, mine: Boolean, onLongPress: () -> Unit) {
    var opened by remember(id) { mutableStateOf(false) }
    val video = media.kind == "video"
    val (note, open) = rememberDmOpener(authGate, id, video, true, voice) { opened = true }
    val voice = media.kind == "voice"
    val name = if (video) "Video" else if (voice) "Pesan suara" else "Foto"
    val done = opened || media.opened
    val label = note ?: if (done) name + (if (voice) " sudah didengar" else " sudah dilihat") else name
    DmOncePill(label, done, { if (!done && !mine) open() }, onLongPress)
}

private suspend fun dmCompress(context: Context, uri: Uri, target: File) = withContext(Dispatchers.Main) {
    suspendCancellableCoroutine<Unit> { wait ->
        val settings = VideoEncoderSettings.Builder().setBitrate(1_500_000).build()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(DefaultEncoderFactory.Builder(context).setRequestedVideoEncoderSettings(settings).build())
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    wait.resume(Unit)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    wait.resumeWithException(ApiException("Video tidak bisa diproses.", 0))
                }
            })
            .build()
        val item = EditedMediaItem.Builder(MediaItem.fromUri(uri))
            .setEffects(Effects(emptyList(), listOf(Presentation.createForShortSide(480))))
            .build()
        transformer.start(item, target.path)
        wait.invokeOnCancellation { transformer.cancel() }
    }
}

// Durasi (ms) dan gambar kecil.
private fun dmProbe(context: Context, uri: Uri): Pair<Long, Bitmap?> {
    val reader = MediaMetadataRetriever()
    return try {
        reader.setDataSource(context, uri)
        val ms = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val frame = reader.getFrameAtTime(0)?.let {
            val scale = minOf(1f, 480f / maxOf(it.width, it.height))
            Bitmap.createScaledBitmap(it, (it.width * scale).toInt(), (it.height * scale).toInt(), true)
        }
        ms to frame
    } catch (e: Exception) {
        0L to null
    } finally {
        reader.release()
    }
}

@Composable
fun DmVideoSend(authGate: AuthGate, publicId: Int, uri: Uri, replyTo: String?, onClose: () -> Unit, onSent: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember(uri) { mutableStateOf<Pair<Long, Bitmap?>?>(null) }
    var once by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val clientId = remember(uri) { UUID.randomUUID().toString() }
    LaunchedEffect(uri) { info = withContext(Dispatchers.IO) { dmProbe(context, uri) } }
    val ms = info?.first ?: 0L
    val frame = info?.second
    val problem = if (info == null) "Memuat..." else if (ms <= 0 || frame == null) "Video tidak bisa dibaca." else if (ms > 60_900) "Video maksimal 60 detik." else null

    fun send(picture: Bitmap) {
        busy = true
        scope.launch {
            val target = File(context.cacheDir, "dm/kirim.mp4")
            try {
                status = "Mengompres video..."
                target.parentFile?.mkdirs()
                target.delete()
                dmCompress(context, uri, target)
                val small = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, 60, it) }.toByteArray()
                val data = withContext(Dispatchers.IO) { small + target.readBytes() }
                if (data.size - small.size > 15_000_000) throw ApiException("Video terlalu besar.", 0)
                status = "Mengunggah..."
                authGate.call { token ->
                    val response = videoClient.post(VB + "/users/" + publicId + "/media/video") {
                        header(HttpHeaders.Authorization, "Bearer " + token)
                        parameter("thumbBytes", small.size)
                        parameter("clientId", clientId)
                        parameter("w", picture.width)
                        parameter("h", picture.height)
                        if (once) parameter("once", "1")
                        if (replyTo != null) parameter("replyTo", replyTo)
                        contentType(ContentType.Application.OctetStream)
                        setBody(data)
                    }
                    val code = response.status.value
                    if (code !in 200..299) throw ApiException(if (code == 429) "Batas kirim tercapai. Coba lagi nanti." else "Gagal mengirim video.", code)
                }
                onSent()
                onClose()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = videoError(e)
            } finally {
                target.delete()
                busy = false
            }
        }
    }

    Dialog(onDismissRequest = { if (!busy) onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(BlueTheme.Bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            frame?.let { Image(it.asImageBitmap(), "Pratinjau", modifier = Modifier.size(width = 300.dp, height = 440.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit) }
            Text(problem ?: status ?: ("Durasi " + ms / 1000 + " detik"), color = BlueTheme.Ice, fontSize = 13.sp)
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BlueTheme.Cyan)
            if (!busy) DmOnceToggle(once) { once = it }
            if (!busy) Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("Batal", color = BlueTheme.Soft, modifier = Modifier.clickable { onClose() }.padding(8.dp))
                if (problem == null && frame != null) Text("Kirim video", color = BlueTheme.Cyan, modifier = Modifier.clickable { send(frame) }.padding(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmOncePill(label: String, done: Boolean, onClick: () -> Unit, onLongPress: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = onClick, onLongClick = onLongPress).padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val color = if (done) BlueTheme.Soft else BlueTheme.Cyan
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                drawCircle(color, size.width * 0.45f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), pathEffect = dash))
            }
            Text("1", color = color, fontSize = 12.sp)
        }
        Text(label, color = Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun DmOnceAudio(file: File) {
    val player = remember(file) {
        runCatching { android.media.MediaPlayer().apply { setDataSource(file.path); prepare(); start() } }.getOrNull()
    }
    var playing by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }
    DisposableEffect(player) { onDispose { player?.release() } }
    LaunchedEffect(player) {
        while (player != null) {
            runCatching {
                playing = player.isPlaying
                if (playing && player.duration > 0) progress = player.currentPosition.toFloat() / player.duration
            }
            delay(200)
        }
    }
    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = BlueTheme.Cyan)
        Text(if (player == null) "Suara tidak bisa diputar." else if (playing) "Jeda" else "Putar", color = Color.White,
            modifier = Modifier.clickable { runCatching { if (player?.isPlaying == true) player.pause() else player?.start() } }.padding(16.dp))
    }
}
