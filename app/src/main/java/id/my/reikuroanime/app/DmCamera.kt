package id.my.reikuroanime.app

import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import kotlinx.coroutines.delay

private fun cameraOwner(context: Context): LifecycleOwner? {
    var c: Context? = context
    while (c != null) {
        if (c is LifecycleOwner) return c
        c = (c as? ContextWrapper)?.baseContext
    }
    return null
}

@Composable
private fun DmCameraChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Text(label, color = if (active) BlueTheme.Cyan else Color.White, fontSize = 14.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (active) BlueTheme.Deep else Color.Black.copy(alpha = 0.45f))
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 9.dp))
}

@Composable
fun DmCamera(photoFile: File, videoFile: File, onClose: () -> Unit, onPhoto: () -> Unit, onVideo: () -> Unit, onGallery: () -> Unit) {
    val context = LocalContext.current
    val controller = remember { LifecycleCameraController(context.applicationContext) }
    var videoMode by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    val closed = remember { booleanArrayOf(false) }

    fun fail(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    DisposableEffect(Unit) {
        val owner = cameraOwner(context)
        runCatching {
            controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            controller.videoCaptureQualitySelector = QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD))
            if (owner != null) controller.bindToLifecycle(owner)
        }.onFailure { fail("Kamera tidak bisa dibuka.") }
        onDispose {
            closed[0] = true
            runCatching { recording?.stop() }
            runCatching { controller.unbind() }
        }
    }
    LaunchedEffect(recording) {
        val r = recording ?: return@LaunchedEffect
        val start = SystemClock.elapsedRealtime()
        seconds = 0
        while (true) {
            delay(200)
            val ms = SystemClock.elapsedRealtime() - start
            seconds = (ms / 1000).toInt()
            if (ms >= 60_000) {
                r.stop()
                break
            }
        }
    }

    fun shoot() {
        if (!videoMode) {
            if (busy) return
            busy = true
            runCatching {
                photoFile.parentFile?.mkdirs()
                controller.imageCaptureFlashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                controller.takePicture(ImageCapture.OutputFileOptions.Builder(photoFile).build(), ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                            if (!closed[0]) onPhoto()
                        }

                        override fun onError(exception: ImageCaptureException) {
                            busy = false
                            fail("Gagal mengambil foto.")
                        }
                    })
            }.onFailure {
                busy = false
                fail("Kamera belum siap.")
            }
        } else if (recording != null) {
            recording?.stop()
        } else {
            runCatching {
                videoFile.parentFile?.mkdirs()
                videoFile.delete()
                val sound = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                controller.enableTorch(flash)
                recording = controller.startRecording(FileOutputOptions.Builder(videoFile).build(), AudioConfig.create(sound),
                    ContextCompat.getMainExecutor(context)) { event ->
                    if (event is VideoRecordEvent.Finalize) {
                        recording = null
                        if (!closed[0]) {
                            if (videoFile.length() > 0) onVideo() else fail("Gagal merekam video.")
                        }
                    }
                }
            }.onFailure { fail("Gagal merekam video.") }
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                PreviewView(c).also { view ->
                    view.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    view.controller = controller
                }
            })
            Row(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                DmCameraChip("Tutup") { onClose() }
                if (recording != null) Text("0:" + seconds.toString().padStart(2, '0') + " / 1:00", color = Color(0xFFFF6B6B), fontSize = 15.sp)
                DmCameraChip(if (flash) "Flash: nyala" else "Flash: mati", flash) {
                    flash = !flash
                    if (recording != null) controller.enableTorch(flash)
                }
            }
            Column(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    DmCameraChip("Galeri") { if (recording == null) onGallery() }
                    Box(modifier = Modifier.size(76.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).clickable { shoot() }.padding(10.dp)) {
                        Box(Modifier.fillMaxSize().clip(if (recording != null) RoundedCornerShape(8.dp) else CircleShape)
                            .background(if (videoMode) Color(0xFFFF5A5F) else Color.White))
                    }
                    DmCameraChip("Balik") {
                        if (recording == null) runCatching {
                            controller.cameraSelector = if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                            front = !front
                        }.onFailure { fail("Kamera lain tidak tersedia.") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DmCameraChip("Video", videoMode) {
                        if (recording == null) runCatching {
                            controller.setEnabledUseCases(CameraController.VIDEO_CAPTURE)
                            videoMode = true
                        }
                    }
                    DmCameraChip("Foto", !videoMode) {
                        if (recording == null) runCatching {
                            controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                            videoMode = false
                        }
                    }
                }
            }
        }
    }
}
