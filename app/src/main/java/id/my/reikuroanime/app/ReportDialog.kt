package id.my.reikuroanime.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val RpCard = Color(0xFF0A2E63)
private val RpSoft = Color(0xFF9AAAC0)
private val RpGold = Color(0xFF087BFF)

private const val DMCA_EMAIL = "admin@reikuroanime.my.id"

// Satu pilihan laporan. category null = DMCA (tidak ke server, hanya membuka email).
private class RpOption(val label: String, val category: String?)

private val rpOptions = listOf(
    RpOption("Video Tidak Bisa Diputar", ReportCategory.VIDEO_ERROR),
    RpOption("Subtitle Rusak", ReportCategory.SUBTITLE_ERROR),
    RpOption("Anime Berbeda", ReportCategory.WRONG_INFO),
    RpOption("DMCA (Email)", null),
)

// Pilihan laporan komentar (server hanya menerima dua kategori ini untuk komentar).
private val rpCommentOptions = listOf(
    RpOption("Spam", ReportCategory.SPAM),
    RpOption("Tidak Pantas", ReportCategory.INAPPROPRIATE),
)

// Ikon bendera digambar sendiri dengan Canvas.
@Composable
private fun RpFlagIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(
            color = RpGold,
            start = Offset(w * 0.25f, h * 0.12f),
            end = Offset(w * 0.25f, h * 0.90f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.82f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.36f)
            lineTo(w * 0.82f, h * 0.56f)
            lineTo(w * 0.25f, h * 0.56f)
            close()
        }
        drawPath(path = flag, color = RpGold)
    }
}

@Composable
private fun RpRadio(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(2.dp, if (selected) RpGold else RpSoft, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(RpGold))
        }
    }
}

// Dialog Report Episode. onSend dipanggil dengan kategori server (bukan untuk DMCA).
// sending = true mengunci semua tombol supaya laporan tidak terkirim dua kali.
@Composable
fun ReportDialog(
    sending: Boolean,
    onCancel: () -> Unit,
    onSend: (category: String) -> Unit,
) {
    val context = LocalContext.current
    var selected by remember { mutableIntStateOf(-1) }

    AlertDialog(
        onDismissRequest = { if (!sending) onCancel() },
        containerColor = RpCard,
        titleContentColor = Color.White,
        textContentColor = RpSoft,
        icon = { RpFlagIcon(modifier = Modifier.size(40.dp)) },
        title = { Text("Report Episode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rpOptions.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                if (selected == index) RpGold else Color(0xFF163A5F),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !sending) { selected = index }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RpRadio(selected = selected == index)
                        Text(
                            text = option.label,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected >= 0 && !sending,
                onClick = {
                    val option = rpOptions[selected]
                    val category = option.category
                    if (category != null) {
                        onSend(category)
                    } else {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DMCA_EMAIL"))
                            .putExtra(Intent.EXTRA_SUBJECT, "DMCA - Reikuro Anime")
                        try {
                            context.startActivity(intent)
                            onCancel()
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                "Tidak ada aplikasi email. Kirim ke $DMCA_EMAIL",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = RpGold,
                    disabledContentColor = RpSoft
                )
            ) { Text(if (sending) "Mengirim..." else "Report", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(
                enabled = !sending,
                onClick = onCancel,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = RpSoft,
                    disabledContentColor = Color(0xFF5F7391)
                )
            ) { Text("Batal") }
        }
    )
}

// Dialog Report Komentar. onSend dipanggil dengan kategori spam atau inappropriate.
// sending = true mengunci semua tombol supaya laporan tidak terkirim dua kali.
@Composable
fun ReportCommentDialog(
    sending: Boolean,
    onCancel: () -> Unit,
    onSend: (category: String) -> Unit,
) {
    var selected by remember { mutableIntStateOf(-1) }

    AlertDialog(
        onDismissRequest = { if (!sending) onCancel() },
        containerColor = RpCard,
        titleContentColor = Color.White,
        textContentColor = RpSoft,
        icon = { RpFlagIcon(modifier = Modifier.size(40.dp)) },
        title = { Text("Report Komentar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rpCommentOptions.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                if (selected == index) RpGold else Color(0xFF163A5F),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !sending) { selected = index }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RpRadio(selected = selected == index)
                        Text(
                            text = option.label,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected >= 0 && !sending,
                onClick = {
                    val category = rpCommentOptions[selected].category
                    if (category != null) onSend(category)
                },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = RpGold,
                    disabledContentColor = RpSoft
                )
            ) { Text(if (sending) "Mengirim..." else "Report", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(
                enabled = !sending,
                onClick = onCancel,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = RpSoft,
                    disabledContentColor = Color(0xFF5F7391)
                )
            ) { Text("Batal") }
        }
    )
}
