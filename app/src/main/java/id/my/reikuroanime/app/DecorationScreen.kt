package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Pintu Reikuro Store, diisi oleh HomeScreen.
object StoreNav {
    var open: () -> Unit = {}
}

private val DecorTabs = listOf("border" to "Border Avatar", "name" to "Efek Nama", "entrance" to "Animasi Masuk")
private val StBg = Color(0xFF050B16)
private val StSurface = Color(0xFF071B38)
private val StCard = Color(0xFF0A2E63)
private val StLine = Color(0xFF163A5F)
private val StCyan = Color(0xFF00D9FF)
private val StIce = Color(0xFFB9E5FF)
private val StSoft = Color(0xFF9AAAC0)
private val StOff = Color(0xFF5F7391)
private val StGold = Color(0xFFF5B942)

private fun Modifier.stGlass(radius: Dp = 16.dp, fill: Color = StCard, line: Color = StLine): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape)
        .background(Brush.linearGradient(listOf(fill.copy(alpha = 0.85f), StSurface.copy(alpha = 0.85f))))
        .border(1.dp, line, shape)
}

@Composable
private fun StoreCoin(size: Dp, shine: Boolean = false) {
    var phase = 0f
    if (shine && !LiteMode.on) {
        val loop = rememberInfiniteTransition(label = "coin")
        val value by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "shine")
        phase = value
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFF59E0B))), r)
            drawCircle(Color(0xFFFFF0B8), r * 0.82f, style = Stroke(r * 0.1f))
            if (phase > 0f && phase < 0.4f) {
                drawArc(Color.White, 180f + phase * 450f, 40f, false, style = Stroke(r * 0.18f, cap = StrokeCap.Round))
            }
        }
        Text("R", color = Color(0xFF3B2200), fontSize = (size.value * 0.55f).sp, lineHeight = (size.value * 0.6f).sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun StoreButton(text: String, modifier: Modifier, primary: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .graphicsLayer { val s = if (pressed && !LiteMode.on) 0.96f else 1f; scaleX = s; scaleY = s }
            .clip(shape)
            .background(if (primary && enabled) Brush.linearGradient(listOf(StCyan, Color(0xFF087BFF))) else Brush.linearGradient(listOf(StSurface, StSurface)))
            .border(1.dp, if (enabled) StCyan.copy(alpha = 0.7f) else StLine, shape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (!enabled) StOff else if (primary) StBg else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StoreBack(onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(20.dp)) {
            val w = 2.5.dp.toPx()
            val mid = Offset(0f, size.height / 2f)
            drawLine(Color.White, mid, Offset(size.width, size.height / 2f), w, StrokeCap.Round)
            drawLine(Color.White, mid, Offset(size.width * 0.4f, size.height * 0.15f), w, StrokeCap.Round)
            drawLine(Color.White, mid, Offset(size.width * 0.4f, size.height * 0.85f), w, StrokeCap.Round)
        }
    }
}

@Composable
private fun StoreTabs(tab: String, labels: List<String>, onSelect: (String) -> Unit) {
    val index = DecorTabs.indexOfFirst { it.first == tab }
    val position by animateFloatAsState(index.toFloat(), if (LiteMode.on) snap() else tween(220), label = "storeTab")
    Row(
        Modifier.fillMaxWidth().stGlass(14.dp).padding(4.dp).drawBehind {
            val w = size.width / 3f
            val start = Offset(position * w, 0f)
            val box = Size(w, size.height)
            val corner = CornerRadius(12.dp.toPx())
            drawRoundRect(StCyan.copy(alpha = 0.2f), start, box, corner)
            drawRoundRect(StCyan, start, box, corner, style = Stroke(1.dp.toPx()))
        }
    ) {
        DecorTabs.forEachIndexed { i, pair ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onSelect(pair.first) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(labels[i], color = if (i == index) Color.White else StSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

private val Tiers = listOf("common", "epic", "legendary")

// Kartu kecil: pratinjau, nama, lalu harga atau status. Beli dan pakai lewat popup.
@Composable
private fun StoreCard(
    item: DecorationItem,
    avatarUrl: String?,
    displayName: String,
    store: Boolean,
    order: Int,
    intro: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val appear = remember { Animatable(if (intro) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            delay(order * 45L)
            appear.animateTo(1f, tween(260))
        }
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed && !LiteMode.on) 0.95f else 1f, label = "press")
    Column(
        modifier
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 18.dp.toPx()
                scaleX = press
                scaleY = press
            }
            .stGlass(14.dp, line = if (item.equipped) StCyan else StLine)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(8.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(84.dp).clipToBounds(), contentAlignment = Alignment.Center) {
            if (item.category == "border") BorderAvatar(item.code, avatarUrl, 56.dp)
            if (item.category == "name") NameText(item.code, displayName, 14.sp)
            if (item.category == "entrance") EntranceThumb(item.code)
        }
        Text(item.name, color = StIce, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Row(
            Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp))
                .background(if (item.owned) StCyan.copy(alpha = 0.14f) else StGold.copy(alpha = 0.14f))
                .height(22.dp).padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.owned) {
                Text(if (!store && item.equipped) "Dipakai" else "Di Koleksi", color = StCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            } else {
                StoreCoin(14.dp)
                Text(" " + item.price, color = StGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

// Halaman Reikuro Store dan Koleksi Saya memakai data yang sama.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DecorationScreen(authGate: AuthGate, onBack: () -> Unit, startStore: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var data by remember { mutableStateOf<DecorationList?>(null) }
    var profile by remember { mutableStateOf<EditProfile?>(null) }
    var title by remember { mutableStateOf("") }
    var publicId by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var store by remember { mutableStateOf(startStore) }
    var tab by remember { mutableStateOf("border") }
    var filter by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<DecorationItem?>(null) }
    var bought by remember { mutableStateOf<String?>(null) }

    var expanded by remember { mutableStateOf<String?>(null) }
    var intro by remember { mutableStateOf(!LiteMode.on) }
    var leaving by remember { mutableStateOf(false) }
    val page = remember { Animatable(if (LiteMode.on) 1f else 0f) }
    val sheet = remember { Animatable(0f) }
    var sheetCode by remember { mutableStateOf<String?>(null) }
    var drag by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) { page.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
    LaunchedEffect(data != null) {
        if (data != null) {
            delay(900)
            intro = false
        }
    }
    LaunchedEffect(opened) {
        if (opened != null) {
            sheetCode = opened
            drag = 0f
            if (LiteMode.on) sheet.snapTo(1f) else sheet.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        } else {
            if (LiteMode.on) sheet.snapTo(0f) else sheet.animateTo(0f, tween(220))
            sheetCode = null
        }
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun back() {
        if (opened != null) opened = null
        else if (expanded != null) expanded = null
        else if (store != startStore) store = startStore
        else if (LiteMode.on) onBack()
        else if (!leaving) {
            leaving = true
            scope.launch {
                page.animateTo(0f, tween(200))
                onBack()
            }
        }
    }

    BackHandler { back() }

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

    fun act(done: String, success: String? = null, block: suspend (String) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                authGate.call { token -> block(token) }
                if (success != null) bought = success else toast(done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
            }
            try {
                data = authGate.call { token -> DecorationApi.list(token) }
                MyDecor.refresh(authGate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
            }
            busy = false
        }
    }

    val all = data?.items ?: emptyList()
    fun worn(kind: String) = all.firstOrNull { it.category == kind && it.equipped }?.code
    val inTab = all.filter { it.category == tab && (store || it.owned) }
    val shown = inTab.filter { !store || filter.isEmpty() || (if (tab == "name") it.group else it.rarity) == filter }
    val filters = if (!store) emptyList() else when (tab) {
        "name" -> listOf("", "gradasi", "cahaya", "animasi")
        "entrance" -> listOf("", "common", "epic", "legendary")
        else -> emptyList()
    }
    val soon = { toast("Segera hadir") }

    fun use(item: DecorationItem) {
        if (!item.owned) confirm = item
        else if (!item.equipped) act("Dipasang") { DecorationApi.equip(it, item.category, item.code) }
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = page.value
                translationX = (1f - page.value) * size.width * 0.15f
            }
            .background(StBg).pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                StoreBack { back() }
                if (store) {
                    Text("Reikuro", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("Store", color = StSoft, fontSize = 14.sp, fontStyle = FontStyle.Italic, modifier = Modifier.offset(x = (-4).dp, y = (-14).dp))
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.stGlass(24.dp, line = StCyan.copy(alpha = 0.6f)).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        StoreCoin(26.dp, shine = true)
                        Text(data?.balance?.toString() ?: "-", color = StGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                        Box(Modifier.size(24.dp).clip(CircleShape).background(StGold).clickable(onClick = soon), contentAlignment = Alignment.Center) {
                            Text("+", color = StBg, fontSize = 17.sp, lineHeight = 19.sp, fontWeight = FontWeight.Black)
                        }
                    }
                } else {
                    Text("Koleksi Saya", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    StoreButton("Store", Modifier, primary = true) { store = true; filter = ""; expanded = null }
                }
            }

            if (data == null) {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (failed.isEmpty()) {
                        CircularProgressIndicator(color = StCyan)
                    } else {
                        Text(failed, color = StSoft, textAlign = TextAlign.Center)
                        TextButton(onClick = { reloadKey += 1 }) { Text("Coba lagi", color = StCyan) }
                    }
                }
            } else {
                LazyColumn(
                    overscrollEffect = rememberElasticOverscroll(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp, end = 12.dp, top = 4.dp,
                        bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        if (store) {
                            Column(Modifier.fillMaxWidth().stGlass(18.dp, line = StCyan.copy(alpha = 0.45f)).padding(12.dp)) {
                                Text("STORE RESMI", color = StCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.stGlass(10.dp, line = StCyan.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 8.dp))
                                Spacer(Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    StoreButton("+  Top Up Coin", Modifier.weight(1f), primary = true, onClick = soon)
                                    StoreButton("Koleksi Saya", Modifier.weight(1f), primary = false) { store = false; filter = ""; expanded = null }
                                }
                            }
                        } else {
                            val count = all.count { it.owned }
                            val used = all.count { it.equipped }
                            Row(Modifier.fillMaxWidth().stGlass(18.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                                    BorderAvatar(worn("border"), profile?.avatarUrl, 66.dp)
                                }
                                Column(Modifier.padding(start = 10.dp).weight(1f)) {
                                    Text("$count TOTAL ITEM", color = StCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    NameText(worn("name"), profile?.displayName ?: "", 18.sp)
                                    if (title.isNotEmpty()) TitlePlate(title, Modifier.padding(top = 4.dp), small = true)
                                    if (publicId > 0) Text("ID $publicId", color = StSoft, fontSize = 11.sp)
                                    Text(if (used == 0) "Belum ada dekorasi dipakai" else "$used dekorasi dipakai", color = StSoft, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    stickyHeader {
                        Column(Modifier.fillMaxWidth().background(StBg).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StoreTabs(tab, DecorTabs.map { (key, label) ->
                                if (store) label else (if (key == "entrance") "Animasi" else if (key == "name") "Efek" else "Border") + " " + all.count { it.category == key && it.owned }
                            }) { tab = it; filter = ""; expanded = null }
                            if (filters.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                filters.forEach { f ->
                                    Text(
                                        if (f.isEmpty()) "Semua" else f.replaceFirstChar { it.uppercase() },
                                        color = if (filter == f) Color.White else StSoft, fontSize = 12.sp,
                                        modifier = Modifier.stGlass(14.dp, line = if (filter == f) StCyan else StLine)
                                            .clickable { filter = f; expanded = null }.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (shown.isEmpty()) item {
                        Column(Modifier.fillMaxWidth().stGlass(18.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (store) "Belum ada produk" else "Belum ada dekorasi di Koleksi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (!store) {
                                Text("Dapatkan dekorasi di Reikuro Store.", color = StSoft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                                StoreButton("Jelajahi Store", Modifier, primary = true) { store = true; filter = ""; expanded = null }
                            }
                        }
                    }
                    val groups = shown.groupBy { it.rarity.lowercase() }
                        .toList().sortedBy { (tier, _) -> Tiers.indexOf(tier).let { if (it < 0) Tiers.size else it } }
                    groups.forEachIndexed { section, (tier, list) ->
                        item(key = tab + "-" + tier) {
                            val full = expanded == tier
                            Column(Modifier.fillMaxWidth().animateContentSize(if (LiteMode.on) snap() else tween(260))) {
                                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(StCyan))
                                    Text(tier.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                                    Text(list.size.toString(), color = StSoft, fontSize = 11.sp, modifier = Modifier.stGlass(8.dp).padding(horizontal = 7.dp, vertical = 2.dp))
                                    Spacer(Modifier.weight(1f))
                                    if (list.size > 3) Text(
                                        if (full) "Tutup" else "Semua >", color = StCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { expanded = if (full) null else tier }.padding(6.dp)
                                    )
                                }
                                val name = profile?.displayName ?: ""
                                if (full) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        list.chunked(3).forEach { row ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                row.forEach { item ->
                                                    StoreCard(item, profile?.avatarUrl, name, store, 0, false, Modifier.weight(1f)) { opened = item.code }
                                                }
                                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                } else {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        list.forEachIndexed { i, item ->
                                            key(item.code) {
                                                StoreCard(item, profile?.avatarUrl, name, store, section * 2 + minOf(i, 3), intro, Modifier.width(112.dp)) { opened = item.code }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        all.firstOrNull { it.code == sheetCode }?.let { item ->
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = sheet.value }.background(Color(0xB3000000)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { opened = null })
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().statusBarsPadding().padding(top = 48.dp)
                    .graphicsLayer { translationY = (1f - sheet.value) * size.height + drag }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(StSurface)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Garis pegangan: tarik ke bawah untuk menutup.
                Box(
                    Modifier.fillMaxWidth().height(32.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (drag > 80.dp.toPx()) opened = null else drag = 0f },
                            onDragCancel = { drag = 0f }
                        ) { change, amount ->
                            change.consume()
                            drag = (drag + amount).coerceAtLeast(0f)
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(44.dp).height(4.dp).clip(CircleShape).background(StOff))
                }
                Column(Modifier.fillMaxWidth().stGlass(18.dp).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val nameCode = if (item.category == "name") item.code else worn("name")
                    val borderCode = if (item.category == "border") item.code else worn("border")
                    if (item.category == "entrance") {
                        EntrancePreview(item.code, profile?.avatarUrl, profile?.displayName ?: "", nameCode, borderCode)
                    } else {
                        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                            BorderAvatar(borderCode, profile?.avatarUrl, 100.dp)
                        }
                        NameText(nameCode, profile?.displayName ?: "", 24.sp)
                        if (title.isNotEmpty()) TitlePlate(title, Modifier.padding(top = 6.dp), small = true)
                    }
                }
                Text(item.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                Text(item.rarity.uppercase(), color = StCyan, fontSize = 11.sp)
                Text(item.description, color = StSoft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                val short = !item.owned && (data?.balance ?: 0L) < item.price
                StoreButton(
                    if (short) "Coin kurang" else if (!item.owned) "Beli - " + item.price + " Coin" else if (item.equipped) "Dipakai" else "Gunakan",
                    Modifier.fillMaxWidth(), primary = !short, enabled = !busy && !item.equipped
                ) { if (short) toast("Coin belum cukup") else use(item) }
                if (item.equipped) {
                    TextButton(enabled = !busy, onClick = { act("Dilepas") { DecorationApi.equip(it, item.category, null) } }) { Text("Lepas", color = StIce) }
                }
                if (!item.owned) Text("Saldo kamu: " + (data?.balance ?: 0L) + " Coin", color = StSoft, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }

        bought?.let { name ->
            val pop = remember(name) { Animatable(if (LiteMode.on) 1f else 0.6f) }
            LaunchedEffect(name) {
                pop.animateTo(1f, spring(dampingRatio = 0.5f))
                delay(1400)
                bought = null
            }
            Column(
                Modifier.align(Alignment.Center).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .stGlass(20.dp, line = StCyan).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StoreCoin(52.dp, shine = true)
                Text("Berhasil dibeli", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                Text(name, color = StCyan, fontSize = 13.sp)
            }
        }
    }

    confirm?.let { item ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = StSurface,
            title = { Text("Beli " + item.name + "?", color = Color.White) },
            text = { Text("Harga " + item.price + " Coin.", color = StSoft) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    act("Berhasil dibeli", item.name) { DecorationApi.buy(it, item.code) }
                }) { Text("Beli", color = StCyan) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal", color = StSoft) } }
        )
    }
}
