package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DlSheet = Color(0xFF071B38)
private val DlCard = Color(0xFF0A2E63)
private val DlLine = Color(0xFF163A5F)
private val DlSoft = Color(0xFF9AAAC0)
private val DlGold = Color(0xFF2563EB)

private fun dlTitle(q: Int): String = when (q) {
    1080 -> "1080p (Terbaik)"
    720 -> "720p (Bagus)"
    480 -> "480p (Standar)"
    360 -> "360p (Hemat)"
    else -> "${q}p"
}

private fun dlBadge(q: Int): String = when (q) {
    1080 -> "FHD"
    720 -> "HD"
    480 -> "SD"
    360 -> "360p"
    else -> "${q}p"
}

// Ikon unduh (panah ke bawah di atas garis), digambar dengan Canvas.
@Composable
private fun DownloadIcon(color: Color, size: Int) {
    Canvas(modifier = Modifier.size(size.dp)) {
        val s = this.size.width / 24f
        val arrow = Path().apply {
            moveTo(12f * s, 4f * s)
            lineTo(12f * s, 15f * s)
            moveTo(7f * s, 10.5f * s)
            lineTo(12f * s, 15.5f * s)
            lineTo(17f * s, 10.5f * s)
        }
        val tray = Path().apply {
            moveTo(5f * s, 20f * s)
            lineTo(19f * s, 20f * s)
        }
        val stroke = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(arrow, color, style = stroke)
        drawPath(tray, color, style = stroke)
    }
}

// Pil "Download" di bawah video. Gaya sama dengan SharePill.
@Composable
fun DownloadPill(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(DlCard)
            .clickable(enabled = enabled) { onClick() }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DownloadIcon(color = DlSoft, size = 18)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Download",
            color = DlSoft,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DownloadRow(q: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DlCard)
            .border(1.dp, DlLine, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A2A52)),
            contentAlignment = Alignment.Center
        ) {
            DownloadIcon(color = DlGold, size = 24)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = dlTitle(q),
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF163A5F))
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Text(
                text = dlBadge(q),
                color = DlSoft,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Lembar pilihan resolusi download. qualities = resolusi yang ada di episode.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadSheet(
    qualities: List<Int>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = DlSheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Text(
                text = "Download Episode",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pilih resolusi video yang ingin disimpan",
                color = DlSoft,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            if (qualities.isEmpty()) {
                Text(
                    text = "Belum ada resolusi yang bisa diunduh.",
                    color = DlSoft,
                    fontSize = 15.sp
                )
            } else {
                qualities.sortedDescending().forEach { q ->
                    DownloadRow(q = q, onClick = { onPick(q) })
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
