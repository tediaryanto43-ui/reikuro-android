package id.my.reikuroanime.app

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class MsgMedia(val kind: String = "", val viewOnce: Boolean = false, val opened: Boolean = false, val durationMs: Int? = null, val wave: List<Int> = emptyList())

private class DmShot(val bytes: ByteArray, val image: Bitmap, val clientId: String = UUID.randomUUID().toString())

private const val DM_BASE = "https://api.reikuroanime.my.id"
private val dmClient = HttpClient(OkHttp)
private val dmCache = LruCache<String, Bitmap>(12)

// Kecilkan ke maks 1280 px JPEG dan luruskan sesuai EXIF.
private fun dmShrink(context: Context, uri: Uri): DmShot? = try {
    val open = { context.contentResolver.openInputStream(uri)!! }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, bounds) }
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2560) inSampleSize *= 2
    }
    val raw = open().use { BitmapFactory.decodeStream(it, null, options) }!!
    val turn = when (open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val scale = minOf(1f, 1280f / maxOf(raw.width, raw.height))
    val image = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postScale(scale, scale); postRotate(turn) }, true)
    var quality = 85
    var bytes: ByteArray
    do {
        bytes = ByteArrayOutputStream().also { image.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
        quality -= 15
    } while (bytes.size > 600_000 && quality > 20)
    DmShot(bytes, image)
} catch (e: Exception) {
    null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DmImage(authGate: AuthGate, id: String, onLongPress: () -> Unit) {
    var image by remember(id) { mutableStateOf(dmCache.get(id)) }
    var failed by remember(id) { mutableStateOf(false) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(false) }
    LaunchedEffect(id, attempt) {
        if (image != null) return@LaunchedEffect
        failed = false
        try {
            val bytes = authGate.call { token ->
                val response = dmClient.get(DM_BASE + "/dm/media/" + id) { header(HttpHeaders.Authorization, "Bearer " + token) }
                if (response.status.value !in 200..299) throw ApiException("Foto tidak tersedia.", response.status.value)
                response.body<ByteArray>()
            }
            image = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
            image?.let { dmCache.put(id, it) }
            failed = image == null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }
    val shown = image
    Box(
        modifier = Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)).background(BlueTheme.Deep)
            .combinedClickable(onClick = { if (shown != null) zoom = true else attempt += 1 }, onLongClick = onLongPress),
        contentAlignment = Alignment.Center
    ) {
        if (shown != null) {
            Image(shown.asImageBitmap(), "Foto", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(if (failed) "Gagal. Ketuk untuk ulang." else "Memuat foto...", color = BlueTheme.Ice, fontSize = 12.sp)
        }
    }
    if (zoom && shown != null) {
        Dialog(onDismissRequest = { zoom = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Image(shown.asImageBitmap(), "Foto", modifier = Modifier.fillMaxSize().background(Color.Black).clickable { zoom = false }, contentScale = ContentScale.Fit)
        }
    }
}

@Composable
fun DmAttach(authGate: AuthGate, publicId: Int, replyTo: String?, show: Boolean, onSent: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val shots = remember { mutableStateListOf<DmShot>() }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var once by remember { mutableStateOf(false) }
    var video by remember { mutableStateOf<Uri?>(null) }

    fun load(uris: List<Uri>) {
        scope.launch {
            val done = withContext(Dispatchers.IO) { uris.take(5).mapNotNull { dmShrink(context, it) } }
            error = null
            once = false
            shots.clear()
            shots.addAll(done)
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        val videos = uris.count { context.contentResolver.getType(it)?.startsWith("video") == true }
        if (videos == 0) {
            if (uris.isNotEmpty()) load(uris)
        } else if (uris.size == 1) {
            video = uris[0]
        } else {
            android.widget.Toast.makeText(context, "Pilih maksimal 5 foto atau 1 video.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val target = remember {
        val file = File(context.cacheDir, "dm/camera.jpg")
        file.parentFile?.mkdirs()
        FileProvider.getUriForFile(context, context.packageName + ".dm", file)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) load(listOf(target)) }
    val videoTarget = remember { FileProvider.getUriForFile(context, context.packageName + ".dm", File(context.cacheDir, "dm/camera.mp4")) }
    val videoRecord = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok -> if (ok) video = videoTarget }

    fun send() {
        sending = true
        error = null
        scope.launch {
            try {
                var first = true
                while (shots.isNotEmpty()) {
                    val shot = shots.first()
                    authGate.call { token ->
                        val response = dmClient.post(DM_BASE + "/users/" + publicId + "/media/photo") {
                            header(HttpHeaders.Authorization, "Bearer " + token)
                            parameter("clientId", shot.clientId)
                            parameter("w", shot.image.width)
                            parameter("h", shot.image.height)
                            if (once) parameter("once", "1")
                            if (first && replyTo != null) parameter("replyTo", replyTo)
                            contentType(ContentType.Image.JPEG)
                            setBody(shot.bytes)
                        }
                        val code = response.status.value
                        if (code !in 200..299) throw ApiException(if (code == 429) "Terlalu cepat. Tunggu sebentar." else "Gagal mengirim foto.", code)
                    }
                    first = false
                    shots.remove(shot)
                    onSent()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = (e as? ApiException)?.message ?: "Gagal. Periksa internet."
            }
            sending = false
        }
    }

    if (show) {
        DmIconButton(1) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
        Box {
            DmIconButton(2) { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = BlueTheme.Panel) {
                DropdownMenuItem(text = { Text("Foto", color = BlueTheme.Ice) }, onClick = {
                    menu = false
                    try { camera.launch(target) } catch (e: Exception) {
                        android.widget.Toast.makeText(context, "Kamera tidak bisa dibuka.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                })
                DropdownMenuItem(text = { Text("Rekam video", color = BlueTheme.Ice) }, onClick = {
                    menu = false
                    try { videoRecord.launch(videoTarget) } catch (e: Exception) {
                        android.widget.Toast.makeText(context, "Kamera tidak bisa dibuka.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                })
            }
        }
    }
    video?.let { uri -> DmVideoSend(authGate, publicId, uri, replyTo, onClose = { video = null }, onSent = onSent) }
    if (shots.isNotEmpty()) {
        Dialog(onDismissRequest = { if (!sending) shots.clear() }) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BlueTheme.BgAlt).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(shots.toList(), key = { it.clientId }) { shot ->
                        Image(shot.image.asImageBitmap(), "Pratinjau", modifier = Modifier.size(200.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                    }
                }
                if (!sending) DmOnceToggle(once) { once = it }
                error?.let { Text(it, color = Color(0xFFFF6B6B), fontSize = 13.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (!sending) Text("Batal", color = BlueTheme.Soft, modifier = Modifier.clickable { shots.clear() }.padding(8.dp))
                    Text(
                        if (sending) "Mengirim, sisa " + shots.size + " foto..." else if (error != null) "Kirim ulang" else "Kirim " + shots.size + " foto",
                        color = BlueTheme.Cyan, modifier = Modifier.clickable(enabled = !sending) { send() }.padding(8.dp)
                    )
                }
            }
        }
    }
}

// 0 emoji, 1 lampiran, 2 kamera
@Composable
fun DmIconButton(type: Int, onClick: () -> Unit) {
    Box(modifier = Modifier.size(width = 40.dp, height = 48.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val line = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
            val c = BlueTheme.Cyan
            if (type == 0) {
                drawCircle(c, w * 0.45f, style = line)
                drawCircle(c, w * 0.06f, Offset(w * 0.35f, w * 0.4f))
                drawCircle(c, w * 0.06f, Offset(w * 0.65f, w * 0.4f))
                drawArc(c, 25f, 130f, false, Offset(w * 0.27f, w * 0.27f), Size(w * 0.46f, w * 0.46f), style = line)
            } else if (type == 1) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.68f, w * 0.28f)
                    lineTo(w * 0.68f, w * 0.72f)
                    cubicTo(w * 0.68f, w * 1.0f, w * 0.26f, w * 1.0f, w * 0.26f, w * 0.72f)
                    lineTo(w * 0.26f, w * 0.22f)
                    cubicTo(w * 0.26f, w * 0.0f, w * 0.55f, w * 0.0f, w * 0.55f, w * 0.22f)
                    lineTo(w * 0.55f, w * 0.68f)
                    cubicTo(w * 0.55f, w * 0.8f, w * 0.4f, w * 0.8f, w * 0.4f, w * 0.68f)
                    lineTo(w * 0.4f, w * 0.3f)
                }
                drawPath(p, c, style = line)
            } else {
                drawRoundRect(c, Offset(w * 0.05f, w * 0.24f), Size(w * 0.9f, w * 0.64f), androidx.compose.ui.geometry.CornerRadius(w * 0.14f), style = line)
                drawCircle(c, w * 0.17f, Offset(w * 0.5f, w * 0.56f), style = line)
                drawLine(c, Offset(w * 0.33f, w * 0.13f), Offset(w * 0.67f, w * 0.13f), 1.8.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
fun DmEmojiButton(onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val all = listOf("😀", "😁", "😂", "🤣", "😊", "😍", "😘", "😎", "🤔", "😅", "😆", "😉", "😢", "😭", "😡", "😱", "😴", "🥺", "🥰", "😜", "👍", "👎", "🙏", "👏", "❤️", "💔", "🔥", "✨", "🎉", "💯")
    Box {
        DmIconButton(0) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = BlueTheme.Panel) {
            all.chunked(6).forEach { row ->
                Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                    row.forEach { e ->
                        Box(modifier = Modifier.size(42.dp).clip(CircleShape).clickable { onPick(e) }, contentAlignment = Alignment.Center) { Text(e, fontSize = 22.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun DmCloseButton(onClick: () -> Unit) {
    Box(modifier = Modifier.size(36.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(12.dp)) {
            drawLine(BlueTheme.Ice, Offset(0f, 0f), Offset(size.width, size.height), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(BlueTheme.Ice, Offset(size.width, 0f), Offset(0f, size.height), 1.8.dp.toPx(), StrokeCap.Round)
        }
    }
}

// Gambar kecil untuk kutipan foto biasa (bukan sekali lihat).
@Composable
fun DmThumb(authGate: AuthGate, id: String) {
    var image by remember(id) { mutableStateOf(dmCache.get(id)) }
    LaunchedEffect(id) {
        if (image != null) return@LaunchedEffect
        try {
            val bytes = authGate.call { token ->
                val response = dmClient.get(DM_BASE + "/dm/media/" + id) { header(HttpHeaders.Authorization, "Bearer " + token) }
                if (response.status.value !in 200..299) throw ApiException("Foto tidak tersedia.", response.status.value)
                response.body<ByteArray>()
            }
            image = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
            image?.let { dmCache.put(id, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tanpa gambar kecil, kutipan tetap tampil.
        }
    }
    image?.let { Image(it.asImageBitmap(), "Foto", modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }
}
