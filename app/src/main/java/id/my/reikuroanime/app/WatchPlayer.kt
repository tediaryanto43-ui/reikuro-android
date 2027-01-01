package id.my.reikuroanime.app

import android.content.Context
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private val WpScrim = Color(0x73000000)
private val WpTrack = Color(0x66FFFFFF)
private val WpSoft = Color(0xFFD0D0D0)
private val WpDark = Color(0xFF111111)

private fun wpTime(ms: Long): String {
    val total = if (ms < 0L) 0L else ms / 1000L
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

@Composable
private fun WpPlayButton(playing: Boolean, boxSize: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(boxSize * 0.42f)) {
            val w = size.width
            val h = size.height
            if (playing) {
                val bar = w * 0.26f
                val corner = CornerRadius(bar * 0.2f, bar * 0.2f)
                drawRoundRect(WpDark, Offset(w * 0.08f, 0f), Size(bar, h), corner)
                drawRoundRect(WpDark, Offset(w * 0.66f, 0f), Size(bar, h), corner)
            } else {
                val p = Path()
                p.moveTo(w * 0.12f, 0f)
                p.lineTo(w, h * 0.5f)
                p.lineTo(w * 0.12f, h)
                p.close()
                drawPath(p, WpDark)
            }
        }
    }
}

@Composable
private fun WpSeekButton(forward: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val sw = 2.6.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.width / 2f - sw * 2f
            scale(scaleX = if (forward) 1f else -1f, scaleY = 1f) {
                drawArc(
                    color = Color.White,
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                val rad = (240.0 * Math.PI / 180.0).toFloat()
                val px = cx + r * cos(rad)
                val py = cy + r * sin(rad)
                val dx = -sin(rad)
                val dy = cos(rad)
                val nx = cos(rad)
                val ny = sin(rad)
                val a = sw * 2.4f
                val head = Path()
                head.moveTo(px + dx * a * 1.3f, py + dy * a * 1.3f)
                head.lineTo(px + nx * a * 0.9f, py + ny * a * 0.9f)
                head.lineTo(px - nx * a * 0.9f, py - ny * a * 0.9f)
                head.close()
                drawPath(head, Color.White)
            }
        }
        Text(text = "10", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WpFullscreenButton(fullscreen: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.4.dp.toPx()
            fun corner(sx: Float, sy: Float) {
                val outerX = if (sx > 0f) w * 0.08f else w * 0.92f
                val outerY = if (sy > 0f) h * 0.08f else h * 0.92f
                val innerX = if (sx > 0f) w * 0.40f else w * 0.60f
                val innerY = if (sy > 0f) h * 0.40f else h * 0.60f
                if (!fullscreen) {
                    drawLine(Color.White, Offset(outerX, outerY), Offset(innerX, outerY), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(outerX, outerY), Offset(outerX, innerY), sw, StrokeCap.Round)
                } else {
                    drawLine(Color.White, Offset(innerX, innerY), Offset(outerX, innerY), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(innerX, innerY), Offset(innerX, outerY), sw, StrokeCap.Round)
                }
            }
            corner(1f, 1f)
            corner(-1f, 1f)
            corner(1f, -1f)
            corner(-1f, -1f)
        }
    }
}

@Composable
private fun WpPipButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.2.dp.toPx()
            val l = w * 0.08f
            val r = w * 0.92f
            val t = h * 0.20f
            val b = h * 0.80f
            drawLine(Color.White, Offset(l, t), Offset(r, t), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(l, b), Offset(r, b), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(l, t), Offset(l, b), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(r, t), Offset(r, b), sw, StrokeCap.Round)
            drawRect(
                Color.White,
                topLeft = Offset(w * 0.50f, h * 0.50f),
                size = androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.24f)
            )
        }
    }
}

@Composable
private fun WpSeekBar(
    fraction: Float,
    active: Boolean,
    onStart: (Float) -> Unit,
    onMove: (Float) -> Unit,
    onEnd: (Boolean) -> Unit,
    onTap: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { o -> onTap((o.x / size.width).coerceIn(0f, 1f)) })
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> onStart((o.x / size.width).coerceIn(0f, 1f)) },
                    onDragEnd = { onEnd(true) },
                    onDragCancel = { onEnd(false) },
                    onHorizontalDrag = { change, _ ->
                        onMove((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val h = 4.dp.toPx()
            val w = size.width
            val round = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(WpTrack, Offset(0f, cy - h / 2f), Size(w, h), round)
            val x = w * fraction.coerceIn(0f, 1f)
            drawRoundRect(BlueTheme.Cyan, Offset(0f, cy - h / 2f), Size(x, h), round)
            drawCircle(BlueTheme.Cyan, if (active) 9.dp.toPx() else 7.dp.toPx(), Offset(x, cy))
        }
    }
}

// Pemutar episode: permukaan video, kontrol, dan bilah progres.
// player dibuat dan dilepas oleh pemanggil (WatchScreen).
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun WpChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) BlueTheme.Cyan else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun wpSpeedLabel(speed: Float): String {
    val t = String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')
    return t + "x"
}

@Composable
private fun WpNextButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val tri = Path()
            tri.moveTo(w * 0.12f, h * 0.15f)
            tri.lineTo(w * 0.72f, h * 0.5f)
            tri.lineTo(w * 0.12f, h * 0.85f)
            tri.close()
            drawPath(tri, Color.White)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.80f, h * 0.15f),
                size = Size(w * 0.10f, h * 0.70f),
                cornerRadius = CornerRadius(w * 0.04f)
            )
        }
    }
}

@Composable
private fun WpPrevButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val tri = Path()
            tri.moveTo(w * 0.88f, h * 0.15f)
            tri.lineTo(w * 0.28f, h * 0.5f)
            tri.lineTo(w * 0.88f, h * 0.85f)
            tri.close()
            drawPath(tri, Color.White)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.10f, h * 0.15f),
                size = Size(w * 0.10f, h * 0.70f),
                cornerRadius = CornerRadius(w * 0.04f)
            )
        }
    }
}

@Composable
private fun WpLockButton(locked: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0x66000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val sw = w * 0.09f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.20f, h * 0.46f),
                size = Size(w * 0.60f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.08f)
            )
            val top = if (locked) h * 0.10f else 0f
            val legEnd = if (locked) h * 0.48f else h * 0.30f
            drawArc(
                color = Color.White,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.32f, top),
                size = Size(w * 0.36f, h * 0.36f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            drawLine(Color.White, Offset(w * 0.32f, top + h * 0.18f), Offset(w * 0.32f, h * 0.48f), strokeWidth = sw)
            drawLine(Color.White, Offset(w * 0.68f, top + h * 0.18f), Offset(w * 0.68f, legEnd), strokeWidth = sw)
        }
    }
}

@Composable
fun WatchPlayer(
    player: ExoPlayer,
    title: String,
    subtitle: String,
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    hasNext: Boolean = false,
    onNext: () -> Unit = {},
    hasPrev: Boolean = false,
    onPrev: () -> Unit = {},
    onLockChange: (Boolean) -> Unit = {},
    autoNext: Boolean = false,
    onAutoNextChange: (Boolean) -> Unit = {},
    qualityLabel: String? = null,
    onQualityClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var buffering by remember { mutableStateOf(player.playbackState == Player.STATE_BUFFERING) }
    var failed by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var speed by remember { mutableStateOf(player.playbackParameters.speed) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) failed = false
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition
            val d = player.duration
            durationMs = if (d == C.TIME_UNSET || d < 0L) 0L else d
            delay(500)
        }
    }

    LaunchedEffect(showControls, isPlaying, tick, dragFraction) {
        if (showControls && isPlaying && dragFraction == null) {
            delay(3500)
            showControls = false
        }
    }

    val seekBy: (Long) -> Unit = { delta ->
        val limit = if (durationMs > 0L) durationMs else Long.MAX_VALUE
        player.seekTo((player.currentPosition + delta).coerceIn(0L, limit))
        tick++
    }
    val togglePlay: () -> Unit = {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
            player.play()
        }
        tick++
    }

    var skipSide by remember { mutableIntStateOf(0) }
    var skipTotal by remember { mutableIntStateOf(0) }
    var skipStamp by remember { mutableIntStateOf(0) }
    val doSkip: (Int) -> Unit = { side ->
        if (side == skipSide && skipTotal > 0) {
            skipTotal += 10
        } else {
            skipSide = side
            skipTotal = 10
        }
        skipStamp++
        seekBy(side * 10_000L)
    }
    LaunchedEffect(skipStamp) {
        if (skipStamp > 0) {
            delay(800)
            skipTotal = 0
        }
    }

    val df = dragFraction
    val fraction = df ?: if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shownPosition = if (df != null && durationMs > 0L) (df * durationMs.toFloat()).toLong() else positionMs
    val sidePad = if (fullscreen) 28.dp else 14.dp

    val ctx = LocalContext.current
    val act = LocalActivity.current
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var locked by remember { mutableStateOf(false) }
    var lockHintOn by remember { mutableStateOf(false) }
    var lockHintStamp by remember { mutableIntStateOf(0) }
    var gaugeKind by remember { mutableIntStateOf(0) }
    var gaugePercent by remember { mutableIntStateOf(0) }
    var gaugeStamp by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableStateOf(0.5f) }
    var volAccum by remember { mutableStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose {
            val w = act?.window
            if (w != null) {
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
            onLockChange(false)
        }
    }
    LaunchedEffect(locked) { onLockChange(locked) }
    LaunchedEffect(gaugeStamp) {
        if (gaugeStamp > 0) {
            delay(1000)
            gaugeKind = 0
        }
    }
    LaunchedEffect(lockHintStamp) {
        if (lockHintStamp > 0) {
            delay(2500)
            lockHintOn = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { o ->
                        if (locked) {
                            lockHintOn = true
                            lockHintStamp++
                        } else if (skipTotal > 0) {
                            doSkip(if (o.x < size.width / 2f) -1 else 1)
                        } else {
                            showControls = !showControls
                        }
                    },
                    onDoubleTap = { o -> if (!locked) doSkip(if (o.x < size.width / 2f) -1 else 1) }
                )
            }
            .pointerInput(fullscreen, locked) {
                if (fullscreen && !locked) {
                    var kind = 0
                    detectVerticalDragGestures(
                        onDragStart = { o ->
                            val third = size.width / 3f
                            kind = if (o.x < third) 1 else if (o.x > third * 2f) 2 else 0
                            if (kind == 1) {
                                val cur = act?.window?.attributes?.screenBrightness ?: -1f
                                brightness = if (cur >= 0f) {
                                    cur
                                } else {
                                    android.provider.Settings.System.getInt(
                                        ctx.contentResolver,
                                        android.provider.Settings.System.SCREEN_BRIGHTNESS,
                                        128
                                    ) / 255f
                                }
                            }
                            if (kind == 2) volAccum = 0f
                        },
                        onDragEnd = { kind = 0 },
                        onDragCancel = { kind = 0 },
                        onVerticalDrag = { change, dy ->
                            if (kind != 0) {
                                change.consume()
                                val delta = -dy / size.height.toFloat()
                                if (kind == 1) {
                                    brightness = (brightness + delta).coerceIn(0.02f, 1f)
                                    val w = act?.window
                                    if (w != null) {
                                        val lp = w.attributes
                                        lp.screenBrightness = brightness
                                        w.attributes = lp
                                    }
                                    gaugePercent = (brightness * 100f).roundToInt()
                                } else {
                                    val maxV = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    volAccum += delta * maxV * 1.5f
                                    val steps = volAccum.toInt()
                                    if (steps != 0) {
                                        volAccum -= steps
                                        val curV = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, (curV + steps).coerceIn(0, maxV), 0)
                                    }
                                    val nowV = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    gaugePercent = if (maxV > 0) (nowV * 100f / maxV).roundToInt() else 0
                                }
                                gaugeKind = kind
                                gaugeStamp++
                            }
                        }
                    )
                }
            }
    ) {
        ContentFrame(
            player = player,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )

        if (skipTotal > 0) {
            Box(
                modifier = Modifier
                    .align(if (skipSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = if (fullscreen) 72.dp else 32.dp)
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (if (skipSide < 0) "-" else "+") + skipTotal + " detik",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (gaugeKind != 0 && fullscreen) {
            Column(
                modifier = Modifier
                    .align(if (gaugeKind == 1) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x99000000))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (gaugeKind == 1) "Cerah" else "Volume",
                    color = Color.White,
                    fontSize = 11.sp
                )
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(90.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x55FFFFFF)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((90 * gaugePercent / 100).dp)
                            .background(BlueTheme.Cyan)
                    )
                }
                Text(
                    text = gaugePercent.toString() + "%",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (locked && lockHintOn) {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = sidePad, top = 16.dp)) {
                WpLockButton(locked = true) {
                    locked = false
                    lockHintOn = false
                    showControls = true
                    tick++
                }
            }
        }

        if (buffering && !failed) {
            CircularProgressIndicator(
                color = BlueTheme.Cyan,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            )
        }

        if (failed) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "Video tidak bisa diputar.", color = Color.White, fontSize = 14.sp)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BlueTheme.Cyan)
                        .clickable {
                            failed = false
                            player.prepare()
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Coba lagi",
                        color = WpDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (showControls && !failed && !PipState.inPip) {
            Box(modifier = Modifier.fillMaxSize().background(WpScrim))

            if (fullscreen) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = sidePad, top = 16.dp)) {
                    WpLockButton(locked = false) {
                        locked = true
                        showControls = false
                    }
                }
            }

            if (fullscreen) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = sidePad, vertical = 16.dp)
                        .padding(end = 64.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = subtitle, color = WpSoft, fontSize = 13.sp)
                }
            }

            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 44.dp else 18.dp)
            ) {
                if (hasPrev) {
                    WpPrevButton {
                        tick++
                        onPrev()
                    }
                } else {
                    Box(modifier = Modifier.size(48.dp))
                }
                WpSeekButton(forward = false) { seekBy(-10_000L) }
                WpPlayButton(playing = isPlaying, boxSize = if (fullscreen) 64.dp else 56.dp) { togglePlay() }
                WpSeekButton(forward = true) { seekBy(10_000L) }
                if (hasNext) {
                    WpNextButton {
                        tick++
                        onNext()
                    }
                } else {
                    Box(modifier = Modifier.size(48.dp))
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = sidePad)
                    .padding(bottom = if (fullscreen) 10.dp else 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = wpTime(shownPosition) + " / " + wpTime(durationMs),
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasNext) {
                            WpChip(label = "Autonext", active = autoNext) {
                                tick++
                                onAutoNextChange(!autoNext)
                            }
                        }
                        if (qualityLabel != null) {
                            WpChip(label = qualityLabel, active = false) {
                                tick++
                                onQualityClick()
                            }
                        }
                        WpChip(label = wpSpeedLabel(speed), active = false) {
                            val steps = listOf(1f, 1.25f, 1.5f, 2f, 0.5f, 0.75f)
                            val i = steps.indexOfFirst { kotlin.math.abs(it - speed) < 0.01f }
                            val nextSpeed = steps[(i + 1) % steps.size]
                            player.setPlaybackSpeed(nextSpeed)
                            speed = nextSpeed
                            tick++
                        }
                        if (PipState.supported) {
                            WpPipButton {
                                tick++
                                PipState.enter()
                            }
                        }
                        WpFullscreenButton(fullscreen = fullscreen) {
                            tick++
                            onToggleFullscreen()
                        }
                    }
                }
                WpSeekBar(
                    fraction = fraction,
                    active = df != null,
                    onStart = { dragFraction = it },
                    onMove = { dragFraction = it },
                    onEnd = { commit ->
                        val f = dragFraction
                        if (commit && f != null && durationMs > 0L) {
                            player.seekTo((f * durationMs.toFloat()).toLong())
                        }
                        dragFraction = null
                        tick++
                    },
                    onTap = { f ->
                        if (durationMs > 0L) player.seekTo((f * durationMs.toFloat()).toLong())
                        tick++
                    }
                )
            }
        }
    }
}
