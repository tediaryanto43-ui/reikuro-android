package id.my.reikuroanime.app

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Angka dengan titik pemisah ribuan.
private fun tdNum(value: Int): String {
    val digits = value.toString()
    val sb = StringBuilder()
    for (i in digits.indices) {
        if (i > 0 && (digits.length - i) % 3 == 0) sb.append('.')
        sb.append(digits[i])
    }
    return sb.toString()
}

// Gambar gembok (gelar terkunci), digambar dengan Canvas.
@Composable
private fun TitleLock(color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.25f, h * 0.05f),
            size = Size(w * 0.5f, h * 0.8f),
            style = Stroke(width = w * 0.1f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.45f),
            size = Size(w * 0.76f, h * 0.5f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
        )
    }
}

// Panah kecil ke bawah (penanda bahwa nama gelar bisa diketuk).
@Composable
fun TitleChevron(color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.16f
        drawLine(color, Offset(w * 0.15f, h * 0.3f), Offset(w * 0.5f, h * 0.7f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.85f, h * 0.3f), Offset(w * 0.5f, h * 0.7f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

// Satu baris gelar: nama, rentang level, dan status.
@Composable
private fun TitleRow(entry: TitleEntry, enabled: Boolean, onPick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (entry.selected) BorderStroke(1.5.dp, HomeGold) else BorderStroke(1.dp, Color(0xFF262626))
    val canPick = entry.unlocked && !entry.selected && enabled
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (entry.unlocked) 1f else 0.5f)
            .clip(shape)
            .background(if (entry.selected) Color(0xFF241C06) else Color(0xFF141414))
            .border(border, shape)
            .clickable(enabled = canPick, onClick = onPick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.name,
                color = if (entry.unlocked) Color.White else HomeDim,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val range = "Level " + tdNum(entry.levelMin) + " - " + tdNum(entry.levelMax)
            Text(
                text = if (entry.unlocked) range else "Terbuka di Level " + tdNum(entry.levelMin),
                color = HomeDim,
                fontSize = 11.sp
            )
        }
        if (entry.selected) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x33FFB300))
                    .border(1.dp, Color(0x99FFB300), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(text = "SELECTED", color = HomeGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        } else if (!entry.unlocked) {
            TitleLock(HomeDim, Modifier.size(18.dp))
        }
    }
}

// Popup Pilih Gelar. onChanged dipanggil setelah gelar berhasil diganti.
@Composable
fun TitlePickerDialog(authGate: AuthGate, onClose: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<TitleListResponse?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            data = authGate.call { token -> TitleApi.getTitles(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Gagal memuat gelar."
        }
        loading = false
    }

    val pick: (Int) -> Unit = { id ->
        if (!saving) {
            saving = true
            scope.launch {
                try {
                    authGate.call { token -> TitleApi.selectTitle(token, id) }
                    onChanged()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Toast.makeText(context, e.message ?: "Gagal mengganti gelar", Toast.LENGTH_SHORT).show()
                }
                saving = false
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .clip(shape)
                .background(HomeCard)
                .border(1.dp, Color(0xFF262626), shape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Pilih Gelar", color = HomeGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            val list = data
            if (loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = HomeGold)
                }
            } else if (error != null || list == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = error ?: "Gagal memuat gelar.",
                        color = HomeDim,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = { reloadKey += 1 },
                        colors = ButtonDefaults.textButtonColors(contentColor = HomeGold)
                    ) { Text("Coba lagi") }
                }
            } else {
                val current = list.titles.firstOrNull { it.selected }
                if (current != null) {
                    val frame = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(frame)
                            .background(Brush.verticalGradient(listOf(Color(0xFF2A2108), Color(0xFF141006))))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(HomeGold, Color(0xFF7A5600), HomeGold)),
                                frame
                            )
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = current.name,
                            color = HomeGold,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list.titles, key = { it.id }) { entry ->
                        TitleRow(entry = entry, enabled = !saving, onPick = { pick(entry.id) })
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onClose,
                    colors = ButtonDefaults.textButtonColors(contentColor = HomeGold)
                ) { Text("Tutup") }
            }
        }
    }
}
