package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val DecorTabs = listOf("border" to "Border Avatar", "name" to "Efek Nama", "entrance" to "Animasi Masuk")
private val DecorGold = Color(0xFFFFD54F)

@Composable
fun DecorationScreen(authGate: AuthGate, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var data by remember { mutableStateOf<DecorationList?>(null) }
    var profile by remember { mutableStateOf<EditProfile?>(null) }
    var title by remember { mutableStateOf("") }
    var publicId by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("border") }
    var filter by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(mapOf<String, String>()) }
    var confirm by remember { mutableStateOf<DecorationItem?>(null) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    BackHandler { onBack() }

    LaunchedEffect(reloadKey) {
        failed = ""
        try {
            data = authGate.call { token -> DecorationApi.list(token) }
            profile = authGate.call { token -> EditProfileApi.get(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = pesanGalat(e)
        }
        // Gelar dan ID hanya pelengkap preview.
        try {
            title = authGate.call { token -> TitleApi.getTitles(token) }.titles.firstOrNull { it.selected }?.name ?: ""
            publicId = authGate.call { token -> DecorationApi.publicId(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
        }
    }

    fun act(done: String, block: suspend (String) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                authGate.call { token -> block(token) }
                toast(done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
            }
            try {
                data = authGate.call { token -> DecorationApi.list(token) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
            }
            busy = false
        }
    }

    val inTab = data?.items?.filter { it.category == tab } ?: emptyList()
    val shown = inTab.filter { filter.isEmpty() || (if (tab == "name") it.group else it.rarity) == filter }
    val selected = inTab.firstOrNull { it.code == picked[tab] } ?: inTab.firstOrNull { it.equipped }
    val filters = when (tab) {
        "name" -> listOf("", "gradasi", "cahaya", "animasi")
        "entrance" -> listOf("", "common", "epic", "legendary")
        else -> emptyList()
    }

    Column(Modifier.fillMaxSize().background(BlueTheme.Bg).pointerInput(Unit) { detectTapGestures { } }) {
        Row(
            Modifier.fillMaxWidth().background(BlueTheme.BgAlt).statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Kembali", color = BlueTheme.Cyan) }
            Text("Dekorasi Profil", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                data?.let { "" + it.balance + " Coin" } ?: "- Coin",
                color = DecorGold, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.blueSolid(12.dp, BlueTheme.Panel).padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        if (data == null) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (failed.isEmpty()) {
                    CircularProgressIndicator(color = BlueTheme.Cyan)
                } else {
                    Text(failed, color = BlueTheme.Soft, textAlign = TextAlign.Center)
                    TextButton(onClick = { reloadKey += 1 }) { Text("Coba lagi", color = BlueTheme.Cyan) }
                }
            }
        } else {
            LazyVerticalGrid(overscrollEffect = rememberElasticOverscroll(), 
                columns = GridCells.Fixed(if (tab == "border") 3 else 2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().blueSolid().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        fun dipakai(kind: String) = picked[kind] ?: data?.items?.firstOrNull { it.category == kind && it.equipped }?.code
                        if (tab == "entrance") {
                            EntrancePreview(dipakai("entrance"), profile?.avatarUrl, profile?.displayName ?: "", dipakai("name"), dipakai("border"))
                        } else {
                        BorderAvatar(picked["border"] ?: data?.items?.firstOrNull { it.category == "border" && it.equipped }?.code, profile?.avatarUrl, 88.dp)
                        Spacer(Modifier.height(8.dp))
                        NameText(picked["name"] ?: data?.items?.firstOrNull { it.category == "name" && it.equipped }?.code, profile?.displayName ?: "", 24.sp)
                        if (title.isNotEmpty()) TitlePlate(title, Modifier.padding(top = 6.dp), small = true)
                        if (publicId > 0) Text("ID $publicId", color = BlueTheme.Soft, fontSize = 12.sp)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth()) {
                        DecorTabs.forEach { (key, label) ->
                            Column(Modifier.weight(1f).clickable { tab = key; filter = "" }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = if (tab == key) BlueTheme.Cyan else BlueTheme.Soft, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(vertical = 10.dp))
                                Box(Modifier.fillMaxWidth().height(2.dp).background(if (tab == key) BlueTheme.Electric else BlueTheme.Deep))
                            }
                        }
                    }
                }
                if (filters.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filters.forEach { f ->
                            Text(
                                if (f.isEmpty()) "Semua" else f.replaceFirstChar { it.uppercase() },
                                color = Color.White, fontSize = 12.sp,
                                modifier = Modifier.blueSolid(14.dp, if (filter == f) BlueTheme.Royal else BlueTheme.BgAlt)
                                    .clickable { filter = f }.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Belum ada item", color = BlueTheme.Soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
                items(shown, key = { it.code }) { item ->
                    Column(
                        Modifier.blueSolid(14.dp, if (selected?.code == item.code) BlueTheme.Panel else BlueTheme.BgAlt)
                            .clickable { picked = picked + (tab to item.code) }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (tab == "border") BorderAvatar(item.code, profile?.avatarUrl, 52.dp)
                        if (tab == "entrance") EntranceThumb(item.code)
                        if (tab == "name") {
                            NameText(item.code, profile?.displayName ?: "", 17.sp)
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(item.name, color = Color.White, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, minLines = 2, maxLines = 2)
                        Text(item.description, color = BlueTheme.Soft, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, minLines = 2, maxLines = 2)
                        Text(item.rarity.uppercase(), color = BlueTheme.Ice, fontSize = 10.sp, lineHeight = 13.sp)
                        Text(
                            if (item.equipped) "Dipasang" else if (item.owned) "Dimiliki" else "" + item.price + " Coin",
                            color = if (item.owned) BlueTheme.Cyan else DecorGold, fontSize = 12.sp, lineHeight = 16.sp
                        )
                    }
                }
            }

            selected?.let { item ->
                Row(
                    Modifier.fillMaxWidth().background(BlueTheme.BgAlt).navigationBarsPadding().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (item.equipped) {
                        TextButton(enabled = !busy, onClick = { act("Dilepas") { DecorationApi.equip(it, item.category, null) } }) { Text("LEPAS", color = BlueTheme.Ice) }
                    }
                    Text(
                        if (!item.owned) "BELI" else if (item.equipped) "DIPAKAI" else "GUNAKAN",
                        color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.blueGlossy().clickable(enabled = !busy && !item.equipped) {
                            if (item.owned) act("Dipasang") { DecorationApi.equip(it, item.category, item.code) }
                            else confirm = item
                        }.padding(horizontal = 22.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    confirm?.let { item ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = BlueTheme.BgAlt,
            title = { Text("Beli " + item.name + "?", color = Color.White) },
            text = { Text("Harga " + item.price + " Coin.", color = BlueTheme.Soft) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    act("Berhasil dibeli") { DecorationApi.buy(it, item.code) }
                }) { Text("Beli", color = BlueTheme.Cyan) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal", color = BlueTheme.Soft) } }
        )
    }
}
