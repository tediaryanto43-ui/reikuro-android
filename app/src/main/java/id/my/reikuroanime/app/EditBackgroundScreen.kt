package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun EditBackgroundScreen(
    authGate: AuthGate,
    avatarUrl: String?,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var data by remember { mutableStateOf<BackgroundList?>(null) }
    var picked by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    BackHandler { onBack() }

    LaunchedEffect(reloadKey) {
        failed = false
        try {
            val result = authGate.call { token -> BackgroundApi.list(token) }
            data = result
            picked = result.selectedId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    val list = data
    val preview = list?.backgrounds?.firstOrNull { it.id == picked }
    val dirty = list != null && picked != list.selectedId

    fun save() {
        if (list == null || busy) return
        if (!dirty) {
            toast("Tidak ada perubahan")
            return
        }
        if (preview != null && preview.locked && !list.premium) {
            toast("Khusus Premium")
            return
        }
        busy = true
        scope.launch {
            try {
                val id = picked
                val result = authGate.call { token -> BackgroundApi.select(token, id) }
                data = result
                picked = result.selectedId
                onChanged()
                toast("Background disimpan")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(if (e is ApiException) e.message ?: "Gagal" else "Gagal menyimpan. Periksa koneksi.")
            }
            busy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlueTheme.Bg)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) { EbBackIcon() }
            Text("Edit Background", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            BackgroundView(
                item = preview,
                modifier = Modifier
                    .padding(bottom = 44.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
            )
            RemoteImage(
                url = avatarUrl,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(88.dp)
                    .clip(CircleShape)
                    .border(2.dp, BlueTheme.Cyan, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(1.dp)
                .background(BlueTheme.Deep)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (list == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (failed) {
                        Text("Gagal memuat background.", color = BlueTheme.Soft, fontSize = 14.sp)
                        TextButton(onClick = { reloadKey += 1 }) { Text("Coba lagi", color = BlueTheme.Cyan) }
                    } else {
                        CircularProgressIndicator(color = BlueTheme.Cyan)
                    }
                }
            } else {
                LazyVerticalGrid(overscrollEffect = rememberElasticOverscroll(), 
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "original") {
                        EbTile(null, "Original", picked == null, false, Modifier.padding(top = 12.dp)) {
                            picked = null
                        }
                    }
                    items(list.backgrounds, key = { it.id }) { bg ->
                        val top = if (list.backgrounds.indexOf(bg) < 2) 12.dp else 0.dp
                        EbTile(bg, bg.name, picked == bg.id, bg.locked && !list.premium, Modifier.padding(top = top)) {
                            picked = bg.id
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (dirty) BlueTheme.Electric else BlueTheme.Panel)
                .clickable { save() },
            contentAlignment = Alignment.Center
        ) {
            if (busy) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    "SIMPAN",
                    color = if (dirty) Color.White else BlueTheme.Soft,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EbTile(
    item: ProfileBackground?,
    name: String,
    selected: Boolean,
    locked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            BackgroundView(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(shape),
                play = true
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(if (selected) 2.dp else 1.dp, if (selected) BlueTheme.Cyan else BlueTheme.Deep, shape)
            )
            if (locked) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) { EbLockIcon() }
            }
        }
        Text(
            name,
            color = if (selected) BlueTheme.Cyan else Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun EbBackIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val s = 2.2.dp.toPx()
        drawLine(Color.White, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.9f, h * 0.5f), s)
        drawLine(Color.White, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.45f, h * 0.15f), s)
        drawLine(Color.White, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.45f, h * 0.85f), s)
    }
}

@Composable
private fun EbLockIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(Color.Black.copy(alpha = 0.65f))
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.35f, h * 0.24f),
            size = Size(w * 0.3f, h * 0.34f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.27f, h * 0.45f),
            size = Size(w * 0.46f, h * 0.32f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
    }
}
