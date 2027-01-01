package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val QsCard = Color(0xFF0A2E63)
private val QsSheet = Color(0xFF071B38)
private val QsSoft = Color(0xFF9AAAC0)
private val QsLine = Color(0xFF163A5F)

// Tulisan resolusi: null = "Auto", selain itu misalnya "480p".
fun qualityLabel(resolution: Int?): String {
    return if (resolution == null) "Auto" else "${resolution}p"
}

private fun qualityTitle(resolution: Int): String {
    return when (resolution) {
        360 -> "360P (Hemat)"
        480 -> "480P (Standar)"
        720 -> "720P (Bagus)"
        1080 -> "1080P (Terbaik)"
        else -> "${resolution}P"
    }
}

private fun qualityNote(resolution: Int): String {
    return when (resolution) {
        360 -> "Memiliki kualitas rendah, kecepatan streaming cepat dan ukuran video yang lebih ekonomis"
        480 -> "Memiliki kualitas sedang dan kecepatan streaming lumayan cepat"
        720 -> "Memiliki kualitas lumayan dan kecepatan streaming mungkin memerlukan internet yang layak"
        1080 -> "Kualitas tertinggi, memerlukan internet yang cepat"
        else -> ""
    }
}

// Pil "480p Quality" di bawah video. Ditaruh di baris yang sama dengan pil Suka/Tidak suka.
@Composable
fun QualityPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(QsCard)
            .clickable(enabled = enabled) { onClick() }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label Quality",
            color = QsSoft,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// Centang emas (digambar dengan Canvas).
@Composable
private fun QualityCheck() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val s = size.width / 24f
        val path = Path().apply {
            moveTo(4f * s, 12.5f * s)
            lineTo(9.5f * s, 18f * s)
            lineTo(20f * s, 6.5f * s)
        }
        drawPath(
            path,
            BlueTheme.Cyan,
            style = Stroke(width = 2.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun QualityRow(
    title: String,
    note: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) BlueTheme.Cyan else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = note, color = QsSoft, fontSize = 13.sp)
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(12.dp))
            QualityCheck()
        }
    }
}

// Lembar "Pilihan Kualitas Video". selected: null = Auto.
// Hanya resolusi yang tersedia yang tampil; Auto hanya kalau hasAuto.
// Tidak menampilkan nama server, jenis sumber, atau URL.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySheet(
    qualities: List<Int>,
    hasAuto: Boolean,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = QsSheet,
    ) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())) {
            Text(
                text = "Pilihan Kualitas Video",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(QsLine))
            if (hasAuto) {
                QualityRow(
                    title = "Auto",
                    note = "Menyesuaikan kualitas dengan kecepatan internet kamu",
                    selected = selected == null,
                    onClick = { onSelect(null) }
                )
            }
            for (r in qualities.sorted()) {
                QualityRow(
                    title = qualityTitle(r),
                    note = qualityNote(r),
                    selected = selected == r,
                    onClick = { onSelect(r) }
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
