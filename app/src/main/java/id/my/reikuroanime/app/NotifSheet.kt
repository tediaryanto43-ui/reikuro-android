package id.my.reikuroanime.app

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifSheet(
    notifOn: Boolean,
    suaraOn: Boolean,
    onNotif: (Boolean) -> Unit,
    onSuara: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var messageOn by remember { mutableStateOf(Push.isOn(context, "message")) }
    var systemOn by remember { mutableStateOf(Push.isOn(context, "system")) }
    var giveawayOn by remember { mutableStateOf(Push.isOn(context, "giveaway")) }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BlueTheme.BgAlt
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Pengaturan Notifikasi", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Konten", color = BlueTheme.Ice, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            NotifCard("Update Anime", "Episode baru, jadwal, tamat, dan anime baru. Kalau mati, titik di lonceng beranda tidak muncul.", notifOn, onNotif)
            NotifCard("Pesan", "Pesan pribadi baru. Isi pesan tidak ditampilkan.", messageOn) {
                messageOn = it
                Push.setOn(context, "message", it)
            }
            NotifCard("Sistem", "Pengumuman dan aktivitas akun.", systemOn) {
                systemOn = it
                Push.setOn(context, "system", it)
            }
            NotifCard("Giveaway", "Giveaway Premium baru di Chat Global.", giveawayOn) {
                giveawayOn = it
                Push.setOn(context, "giveaway", it)
            }
            Text("Suara", color = BlueTheme.Ice, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            NotifCard("Suara Gelar", "Bunyi saat gelar baru terbuka.", suaraOn, onSuara)
        }
    }
}

@Composable
private fun NotifCard(title: String, subtitle: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().border(1.dp, BlueTheme.Deep, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = HomeDim, fontSize = 13.sp)
        }
        Switch(
            checked = on,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = HomeGold)
        )
    }
}
