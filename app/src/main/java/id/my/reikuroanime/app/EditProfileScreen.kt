package id.my.reikuroanime.app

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException

// Halaman Edit Profil (versi awal): hanya mengganti Gelar.
// Nama, foto, dan bio belum ada di server, jadi belum ditampilkan.
@Composable
fun EditProfileScreen(
    authGate: AuthGate,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val animate = remember { SettingsStore(context).isNametagAnimOn() }
    var reloadKey by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var exp by remember { mutableStateOf<ProfileExpResponse?>(null) }
    var showTitles by remember { mutableStateOf(false) }

    BackHandler(enabled = !showTitles) { onBack() }

    LaunchedEffect(reloadKey) {
        loading = true
        failed = false
        try {
            exp = authGate.call { token -> ProfileApi.getExp(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val w = size.width
                    val h = size.height
                    val sw = 2.5.dp.toPx()
                    drawLine(Color.White, Offset(w * 0.85f, h * 0.5f), Offset(w * 0.15f, h * 0.5f), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.2f), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), sw, StrokeCap.Round)
                }
            }
            Text(
                text = "Edit Profil",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (loading && exp == null) {
                Box(modifier = Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HomeGold)
                }
            } else if (failed && exp == null) {
                Text(text = "Gagal memuat gelar.", color = HomeDim, fontSize = 14.sp)
                TextButton(
                    onClick = { reloadKey += 1 },
                    colors = ButtonDefaults.textButtonColors(contentColor = HomeGold)
                ) { Text("Coba lagi") }
            } else {
                val title = exp?.activeTitle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HomeCard)
                        .border(1.dp, Color(0xFF262626), RoundedCornerShape(16.dp))
                        .clickable { showTitles = true }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Gelar", color = HomeDim, fontSize = 12.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (title != null && title.name.isNotBlank()) {
                            TitleNametag(
                                titleId = title.id,
                                name = title.name,
                                animate = animate,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        } else {
                            Text(
                                text = "Pilih Gelar",
                                color = HomeGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TitleChevron(HomeGold, Modifier.size(width = 12.dp, height = 12.dp))
                    }
                }
                Text(
                    text = "Ketuk untuk memilih gelar yang sudah terbuka.",
                    color = HomeDim,
                    fontSize = 12.sp
                )
            }
        }
    }

    if (showTitles) {
        TitlePickerDialog(
            authGate = authGate,
            onClose = { showTitles = false },
            onChanged = {
                showTitles = false
                reloadKey += 1
                onChanged()
            }
        )
    }
}
