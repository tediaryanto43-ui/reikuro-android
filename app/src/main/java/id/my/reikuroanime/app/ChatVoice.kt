package id.my.reikuroanime.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val VOICE_MAX_MS = 60_000
private const val VOICE_PAUSE_MS = 10_000L

private fun voiceClock(ms: Int): String {
    val s = ms / 1000
    return (s / 60).toString() + ":" + (s % 60).toString().padStart(2, '0')
}

private fun voiceToast(context: Context, message: String) =
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

// Satu pemutar untuk semua bubble: hanya satu suara berbunyi.
object ChatVoicePlayer {
    var authGate: AuthGate? = null
    val sources = mutableMapOf<Long, suspend (String) -> ByteArray>()
    var id by mutableLongStateOf(0L)
        private set
    var loadingId by mutableLongStateOf(0L)
        private set
    var playing by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    private var player: MediaPlayer? = null
    private var request = 0

    suspend fun toggle(context: Context, messageId: Long, from: Float = 0f) {
        if (id == messageId && player != null) {
            if (playing) pause() else resume()
            return
        }
        if (loadingId == messageId) return
        val gate = authGate ?: return
        stop()
        val mine = request
        loadingId = messageId
        try {
            val file = File(context.applicationContext.cacheDir, "voice_" + messageId + ".m4a")
            if (!file.exists()) {
                val bytes = gate.call { token -> sources[messageId]?.invoke(token) ?: ChatApi.voiceFile(token, messageId) }
                withContext(Dispatchers.IO) {
                    val part = File(file.path + ".part")
                    part.writeBytes(bytes)
                    part.renameTo(file)
                }
            }
            if (mine != request) return
            val next = MediaPlayer()
            player = next
            next.setDataSource(file.path)
            next.prepare()
            next.setOnCompletionListener {
                playing = false
                progress = 0f
                it.seekTo(0)
            }
            id = messageId
            seek(from)
            resume()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            stop()
            voiceToast(context, pesanGalat(e))
        } finally {
            if (loadingId == messageId) loadingId = 0L
        }
    }

    private fun resume() {
        val p = player ?: return
        try {
            p.start()
            p.playbackParams = PlaybackParams().setSpeed(speed)
            playing = true
        } catch (e: Exception) {
            stop()
        }
    }

    fun pause() {
        if (playing) runCatching { player?.pause() }
        playing = false
    }

    fun seek(fraction: Float) {
        val p = player ?: return
        val f = fraction.coerceIn(0f, 1f)
        runCatching { p.seekTo((f * p.duration).toInt()) }
        progress = f
    }

    fun tick() {
        val p = player ?: return
        if (p.duration > 0) progress = (p.currentPosition.toFloat() / p.duration).coerceIn(0f, 1f)
    }

    fun nextSpeed() {
        speed = if (speed == 1f) 1.5f else if (speed == 1.5f) 2f else 1f
        if (playing) resume()
    }

    fun stop() {
        request++
        runCatching { player?.release() }
        player = null
        playing = false
        progress = 0f
        id = 0L
        loadingId = 0L
    }
}

class ChatRecorder(private val context: Context) {
    var scope: CoroutineScope? = null
    var replyId: () -> Long? = { null }
    var send: (suspend (String, ByteArray, String) -> Unit)? = null
    var onSent: () -> Unit = {}
    var active by mutableStateOf(false)
        private set
    var locked by mutableStateOf(false)
        private set
    var pausable = false
    var once by mutableStateOf(false)
    var paused by mutableStateOf(false)
        private set
    private var pausedAt = 0L
    private var pausedTotal = 0L
    private fun used(): Int = ((if (paused) pausedAt else SystemClock.elapsedRealtime()) - startedAt - pausedTotal).toInt()
    fun togglePause() {
        val r = recorder ?: return
        runCatching {
            if (paused) {
                r.resume()
                pausedTotal += SystemClock.elapsedRealtime() - pausedAt
                paused = false
            } else {
                r.pause()
                pausedAt = SystemClock.elapsedRealtime()
                paused = true
            }
        }
    }
    var uploading by mutableStateOf(false)
        private set
    var elapsed by mutableIntStateOf(0)
        private set
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L
    private var lastSent = 0L
    private val samples = mutableListOf<Int>()

    fun start(): Boolean {
        if (active || uploading) return false
        val wait = VOICE_PAUSE_MS - (SystemClock.elapsedRealtime() - lastSent)
        if (lastSent > 0L && wait > 0) {
            voiceToast(context, "Tunggu " + (wait / 1000 + 1) + " detik lagi.")
            return false
        }
        ChatVoicePlayer.pause()
        val target = File(context.cacheDir, "rekam_suara.m4a")
        @Suppress("DEPRECATION")
        val next = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        return try {
            next.setAudioSource(MediaRecorder.AudioSource.MIC)
            next.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            next.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            next.setAudioChannels(1)
            next.setAudioSamplingRate(44100)
            next.setAudioEncodingBitRate(48000)
            next.setOutputFile(target.path)
            next.prepare()
            next.start()
            recorder = next
            file = target
            samples.clear()
            startedAt = SystemClock.elapsedRealtime()
            paused = false
            once = false
            pausedTotal = 0L
            elapsed = 0
            locked = false
            active = true
            true
        } catch (e: Exception) {
            next.release()
            voiceToast(context, "Mikrofon tidak bisa dipakai.")
            false
        }
    }

    fun lock() {
        if (active) locked = true
    }

    fun sample() {
        if (!active) return
        if (paused) return
        elapsed = used()
        samples.add(runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0))
        if (elapsed >= VOICE_MAX_MS) finish()
    }

    private fun halt(): Boolean {
        val r = recorder ?: return false
        recorder = null
        active = false
        locked = false
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        return ok
    }

    fun cancel() {
        if (!active) return
        halt()
        file?.delete()
    }

    private fun wave(): String {
        if (samples.isEmpty()) return "0"
        val count = minOf(48, samples.size)
        val top = maxOf(1, samples.maxOrNull() ?: 1)
        return (0 until count).joinToString(",") { i ->
            val from = i * samples.size / count
            val to = maxOf(from + 1, (i + 1) * samples.size / count)
            val peak = samples.subList(from, to).maxOrNull() ?: 0
            (sqrt(peak.toFloat() / top) * 100).toInt().toString()
        }
    }

    fun finish() {
        if (!active) return
        val length = used()
        val ok = halt()
        val source = file ?: return
        val gate = ChatVoicePlayer.authGate
        val runner = scope
        if (!ok || length < 1000 || gate == null || runner == null) {
            source.delete()
            voiceToast(context, "Tahan mikrofon untuk merekam.")
            return
        }
        val bars = wave()
        val reply = replyId()
        uploading = true
        runner.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { source.readBytes() }
                gate.call { token ->
                    val own = send
                    if (own != null) own(token, bytes, bars) else ChatApi.sendVoice(token, bytes, bars, reply)
                }
                lastSent = SystemClock.elapsedRealtime()
                onSent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                voiceToast(context, pesanGalat(e))
            } finally {
                source.delete()
                uploading = false
            }
        }
    }
}

@Composable
fun rememberChatRecorder(authGate: AuthGate, replyId: () -> Long?, onSent: () -> Unit): ChatRecorder {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val rec = remember { ChatRecorder(context.applicationContext) }
    ChatVoicePlayer.authGate = authGate
    rec.scope = scope
    rec.replyId = replyId
    rec.onSent = onSent
    LaunchedEffect(ChatVoicePlayer.playing) {
        while (ChatVoicePlayer.playing) {
            ChatVoicePlayer.tick()
            if (view.windowVisibility != View.VISIBLE) ChatVoicePlayer.pause()
            delay(100)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            rec.cancel()
            ChatVoicePlayer.stop()
        }
    }
    return rec
}

private fun DrawScope.drawMic(color: Color) {
    val w = size.width
    val h = size.height
    val line = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
    drawRoundRect(color, Offset(w * 0.34f, h * 0.06f), Size(w * 0.32f, h * 0.52f), CornerRadius(w * 0.16f))
    drawArc(color, 0f, 180f, false, Offset(w * 0.2f, h * 0.18f), Size(w * 0.6f, h * 0.56f), style = line)
    drawLine(color, Offset(w * 0.5f, h * 0.74f), Offset(w * 0.5f, h * 0.92f), w * 0.09f, StrokeCap.Round)
}

private fun DrawScope.drawPlane(color: Color) {
    val w = size.width
    val h = size.height
    val p = Path()
    p.moveTo(w * 0.1f, h * 0.15f)
    p.lineTo(w * 0.92f, h * 0.5f)
    p.lineTo(w * 0.1f, h * 0.85f)
    p.lineTo(w * 0.25f, h * 0.5f)
    p.close()
    drawPath(p, color)
}

// Tahan = rekam, lepas = kirim, geser kiri = batal, geser atas = kunci.
@Composable
fun ChatMicButton(rec: ChatRecorder) {
    val context = LocalContext.current
    val view = LocalView.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        voiceToast(context, if (ok) "Tahan mikrofon untuk merekam." else "Izin mikrofon diperlukan untuk pesan suara.")
    }
    BackHandler(enabled = rec.active) { rec.cancel() }
    DisposableEffect(Unit) { onDispose { rec.cancel() } }
    LaunchedEffect(rec.active) {
        while (rec.active) {
            rec.sample()
            if (view.windowVisibility != View.VISIBLE) rec.cancel()
            delay(100)
        }
    }
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .background(if (rec.uploading) BlueTheme.Deep else BlueTheme.Electric)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    if (rec.locked) {
                        if (waitForUpOrCancellation() != null) rec.finish()
                        return@awaitEachGesture
                    }
                    if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        ask.launch(Manifest.permission.RECORD_AUDIO)
                        return@awaitEachGesture
                    }
                    if (!rec.start()) return@awaitEachGesture
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        if (change.position.x - down.position.x < -90.dp.toPx()) {
                            rec.cancel()
                            break
                        }
                        if (change.position.y - down.position.y < -80.dp.toPx()) {
                            rec.lock()
                            break
                        }
                    }
                    if (rec.active && !rec.locked) rec.finish()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) { if (rec.locked) drawPlane(Color.White) else drawMic(Color.White) }
    }
}

// Menutupi kolom ketik selama merekam (kolomnya tetap ada agar keyboard tidak bergeser).
@Composable
fun ChatRecordOverlay(rec: ChatRecorder, modifier: Modifier) {
    if (!rec.active) return
    Row(
        modifier.clip(RoundedCornerShape(26.dp)).background(BlueTheme.Panel)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5A5F)))
        Spacer(Modifier.width(8.dp))
        Text(voiceClock(rec.elapsed), color = Color.White, fontSize = 15.sp)
        Spacer(Modifier.weight(1f))
        if (rec.locked) {
            if (rec.pausable) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (rec.once) BlueTheme.Cyan else BlueTheme.Deep)
                    .clickable { rec.once = !rec.once }, contentAlignment = Alignment.Center) {
                    Text("1", color = if (rec.once) BlueTheme.Bg else BlueTheme.Soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(if (rec.paused) "Lanjut" else "Jeda", color = BlueTheme.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { rec.togglePause() }.padding(8.dp))
            }
            Text("Hapus", color = Color(0xFFFF8A8E), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { rec.cancel() }.padding(8.dp))
        } else {
            Text("Geser kiri: batal, atas: kunci", color = BlueTheme.Soft, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
fun ChatVoiceBubble(messageId: Long, voice: ChatVoiceInfo) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = ChatVoicePlayer.id == messageId
    val playing = current && ChatVoicePlayer.playing
    val progress = if (current) ChatVoicePlayer.progress else 0f
    val loading = ChatVoicePlayer.loadingId == messageId
    fun jump(fraction: Float) {
        if (ChatVoicePlayer.id == messageId) ChatVoicePlayer.seek(fraction)
        else if (ChatVoicePlayer.loadingId != messageId) scope.launch { ChatVoicePlayer.toggle(context, messageId, fraction) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(BlueTheme.Bg.copy(alpha = 0.55f))
                .clickable { scope.launch { ChatVoicePlayer.toggle(context, messageId) } },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp)) {
                val w = size.width
                val h = size.height
                if (loading) {
                    drawArc(Color.White, 0f, 270f, false, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
                } else if (playing) {
                    drawRect(Color.White, Offset(w * 0.18f, h * 0.12f), Size(w * 0.22f, h * 0.76f))
                    drawRect(Color.White, Offset(w * 0.6f, h * 0.12f), Size(w * 0.22f, h * 0.76f))
                } else {
                    val p = Path()
                    p.moveTo(w * 0.22f, h * 0.08f)
                    p.lineTo(w * 0.92f, h * 0.5f)
                    p.lineTo(w * 0.22f, h * 0.92f)
                    p.close()
                    drawPath(p, Color.White)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Canvas(
            Modifier.weight(1f).height(30.dp)
                .pointerInput(messageId) { detectTapGestures { at -> jump(at.x / size.width) } }
                .pointerInput(messageId) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        jump(change.position.x / size.width)
                    }
                },
        ) {
            val bars = voice.wave.ifEmpty { List(32) { 20 } }
            val step = size.width / bars.size
            bars.forEachIndexed { i, v ->
                val x = step * i + step / 2
                val half = size.height * (0.08f + 0.4f * v / 100f)
                val on = (i + 0.5f) / bars.size <= progress
                drawLine(if (on) BlueTheme.Cyan else Color.White.copy(alpha = 0.45f),
                    Offset(x, size.height / 2 - half), Offset(x, size.height / 2 + half), step * 0.55f, StrokeCap.Round)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val shown = if (progress > 0f) (progress * voice.durationMs).toInt() else voice.durationMs
            Text(voiceClock(shown), color = Color.White, fontSize = 11.sp)
            val speed = ChatVoicePlayer.speed
            Text(if (speed == 1.5f) "1,5x" else speed.toInt().toString() + "x", color = Color.White, fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).background(BlueTheme.Bg.copy(alpha = 0.55f))
                    .clickable { ChatVoicePlayer.nextSpeed() }.padding(horizontal = 8.dp, vertical = 3.dp))
        }
    }
}
