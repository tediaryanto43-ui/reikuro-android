package id.my.reikuroanime.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlinx.coroutines.CancellationException

private val ExBg = BlueTheme.Bg
private val ExCard = BlueTheme.Panel
private val ExChip = BlueTheme.Deep
private val ExAccent = BlueTheme.Cyan
private val ExGold = ExAccent
private val ExInk = Color(0xFF050B16)
private val ExText = BlueTheme.Ice
private val ExIdle = Color(0xFF5F7391)
private val ExGlass = Brush.verticalGradient(listOf(Color(0xCC0A2E63), Color(0xCC071B38)))
private val ExSoft = BlueTheme.Soft

private fun exEps(a: ExploreAnime): Int? =
    if (a.ongoing) a.latestEpisode else (a.totalEpisodes ?: a.latestEpisode)

private fun exRating(value: Double): String = String.format(Locale.US, "%.2f", value)

@Composable
fun ExploreScreen(onOpenAnime: (String) -> Unit) {
    var genres by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var year by rememberSaveable { mutableStateOf<Int?>(null) }
    var studio by rememberSaveable { mutableStateOf<String?>(null) }
    var airing by rememberSaveable { mutableStateOf<String?>(null) }
    var grid by rememberSaveable { mutableStateOf(true) }

    var filters by remember { mutableStateOf<ExploreFilters?>(null) }
    var filterReload by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<ExploreAnime>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var reload by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }

    val picked = genres.split(",").filter { it.isNotEmpty() }
    val query = ExploreQuery(picked, type, year, studio, airing)
    val active = picked.size + listOfNotNull(type, year, studio, airing).size

    fun restart() {
        page = 1
        items = emptyList()
        total = 0
        loading = true
        error = null
    }

    LaunchedEffect(filterReload) {
        try {
            filters = ExploreApi.getFilters()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            filters = null
        }
    }

    var refreshing by remember { mutableStateOf(false) }
    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(query, page, reload) {
        loading = true
        error = null
        try {
            val res = ExploreApi.getList(query, page)
            items = if (page == 1) res.items else (items + res.items).distinctBy { it.id }
            total = res.total
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (refreshing && items.isNotEmpty()) toastGalat(refreshCtx, pesanGalat(e)) else error = pesanGalat(e)
        }
        loading = false
        refreshing = false
    }

    Column(modifier = Modifier.fillMaxSize().background(ExBg).statusBarsPadding()) {
        Text(
            text = "Explore",
            color = ExText,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExFilterPill("Genre", picked.isNotEmpty()) { sheet = "Genre" }
            ExFilterPill("Tipe", type != null) { sheet = "Tipe" }
            ExFilterPill("Tahun", year != null) { sheet = "Tahun" }
            ExFilterPill("Studio", studio != null) { sheet = "Studio" }
            ExFilterPill("Status", airing != null) { sheet = "Status" }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (active > 0) "$active filter aktif" else "$total judul",
                color = ExSoft,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            if (active > 0) {
                Text(
                    text = "Reset semua",
                    color = ExGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            genres = ""
                            type = null
                            year = null
                            studio = null
                            airing = null
                            restart()
                        }
                        .padding(8.dp)
                )
            }
            ExModeButton(true, grid) { grid = true }
            ExModeButton(false, !grid) { grid = false }
        }
        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; page = 1; reload += 1; filterReload += 1 }) {
LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (grid) {
                items(items.chunked(3)) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { ExGridCard(it, Modifier.weight(1f), onOpenAnime) }
                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            } else {
                items(items) { ExListCard(it, onOpenAnime) }
            }
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading -> CircularProgressIndicator(color = ExGold)
                        error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(error ?: "", color = ExSoft, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            ExButton("Coba lagi") {
                                reload += 1
                                filterReload += 1
                            }
                        }
                        items.isEmpty() -> Text("Belum ada anime", color = ExSoft, fontSize = 14.sp)
                        items.size < total -> ExButton("Muat lagi") {
                            loading = true
                            page += 1
                        }
                    }
                }
            }
        }
}
    }

    val name = sheet
    if (name != null) {
        val f = filters
        val options: List<Pair<String, String>> = when (name) {
            "Genre" -> f?.genres?.map { it.slug to it.name }.orEmpty()
            "Tipe" -> f?.types?.map { it to it }.orEmpty()
            "Tahun" -> f?.years?.map { it.toString() to it.toString() }.orEmpty()
            "Studio" -> f?.studios?.map { it to it }.orEmpty()
            else -> listOf("ongoing" to "Ongoing", "ended" to "Tamat")
        }
        val current: List<String> = when (name) {
            "Genre" -> picked
            "Tipe" -> listOfNotNull(type)
            "Tahun" -> listOfNotNull(year?.toString())
            "Studio" -> listOfNotNull(studio)
            else -> listOfNotNull(airing)
        }
        ExSheet(
            title = name,
            options = options,
            selected = current,
            max = if (name == "Genre") 3 else 1,
            failed = name != "Status" && f == null,
            onRetry = { filterReload += 1 },
            onClose = { sheet = null },
            onApply = { result ->
                sheet = null
                if (result.toSet() != current.toSet()) {
                    when (name) {
                        "Genre" -> genres = result.joinToString(",")
                        "Tipe" -> type = result.firstOrNull()
                        "Tahun" -> year = result.firstOrNull()?.toIntOrNull()
                        "Studio" -> studio = result.firstOrNull()
                        else -> airing = result.firstOrNull()
                    }
                    restart()
                }
            }
        )
    }
}

@Composable
private fun ExFilterPill(label: String, active: Boolean, onClick: () -> Unit) {
    val spec = tween<Color>(if (LiteMode.on) 0 else 200)
    val color by animateColorAsState(if (active) ExInk else ExText, spec, label = "pillInk")
    val fill by animateColorAsState(if (active) ExAccent else Color.Transparent, spec, label = "pillFill")
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .bluePress(src)
            .shadow(if (active && !LiteMode.on) 6.dp else 0.dp, CircleShape, ambientColor = ExAccent, spotColor = ExAccent)
            .clip(CircleShape)
            .background(ExGlass)
            .background(fill)
            .border(1.dp, if (active) ExAccent else BlueTheme.Deep, CircleShape)
            .clickable(src, LocalIndication.current, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Canvas(modifier = Modifier.size(width = 9.dp, height = 5.dp)) {
            val w = 1.5.dp.toPx()
            drawLine(color, Offset(0f, 0f), Offset(size.width / 2f, size.height), w)
            drawLine(color, Offset(size.width / 2f, size.height), Offset(size.width, 0f), w)
        }
    }
}

@Composable
private fun ExModeButton(isGrid: Boolean, selected: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(if (selected) ExAccent else ExIdle, tween(if (LiteMode.on) 0 else 200), label = "mode")
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .bluePress(src)
            .clip(CircleShape)
            .background(if (selected) ExChip else Color.Transparent)
            .clickable(src, LocalIndication.current, onClick = onClick)
            .padding(9.dp)
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val u = size.width / 18f
            val r = CornerRadius(u, u)
            if (isGrid) {
                for (x in 0..1) for (y in 0..1) {
                    drawRoundRect(color, Offset(x * 10f * u, y * 10f * u), Size(8f * u, 8f * u), r)
                }
            } else {
                for (y in 0..2) {
                    drawRoundRect(color, Offset(0f, y * 7f * u), Size(18f * u, 4f * u), r)
                }
            }
        }
    }
}

@Composable
private fun ExButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .bluePress(src)
            .clip(CircleShape)
            .background(ExAccent)
            .clickable(src, LocalIndication.current, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = ExInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ExBadge(text: String, background: Color, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
private fun ExStarText(rating: Double) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(11.dp)) {
            val path = androidx.compose.ui.graphics.Path()
            val r = size.width / 2f
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) r else r * 0.42f
                val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
                val x = r + (rad * Math.cos(ang)).toFloat()
                val y = r + (rad * Math.sin(ang)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, BlueTheme.Gold)
        }
        Spacer(modifier = Modifier.width(3.dp))
        Text(exRating(rating), color = androidx.compose.ui.graphics.Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ExGridCard(anime: ExploreAnime, modifier: Modifier, onOpen: (String) -> Unit) {
    val eps = exEps(anime)
    val src = remember { MutableInteractionSource() }
    Column(modifier = modifier.bluePress(src).clickable(src, LocalIndication.current) { onOpen(anime.slug) }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(ExCard)
                .border(1.dp, BlueTheme.Deep, RoundedCornerShape(14.dp))
        ) {
            RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, Color(0xCC000000))
                        )
                    )
            )
            if (!anime.ongoing) {
                ExBadge("END", BlueTheme.Success, ExInk, Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            val rating = anime.rating
            if (rating != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x99000000))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) { ExStarText(rating) }
            }
            if (eps != null) {
                Text(
                    "$eps Eps",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                )
            }
        }
        Text(
            anime.title,
            color = ExText,
            fontSize = 13.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun ExListCard(anime: ExploreAnime, onOpen: (String) -> Unit) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bluePress(src)
            .clip(RoundedCornerShape(14.dp))
            .background(ExGlass)
            .border(1.dp, BlueTheme.Deep, RoundedCornerShape(14.dp))
            .clickable(src, LocalIndication.current) { onOpen(anime.slug) }
    ) {
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ExChip)
        ) {
            RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                anime.title,
                color = ExText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                anime.type?.let { ExBadge(it, ExChip, ExGold) }
                if (!anime.ongoing) Text("END", color = ExSoft, fontSize = 12.sp)
                anime.rating?.let { ExStarText(it) }
            }
            val synopsis = anime.synopsis
            if (!synopsis.isNullOrBlank()) {
                Text(
                    synopsis,
                    color = ExSoft,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            exEps(anime)?.let {
                Text("Episode $it", color = ExGold, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExSheet(
    title: String,
    options: List<Pair<String, String>>,
    selected: List<String>,
    max: Int,
    failed: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onApply: (List<String>) -> Unit,
) {
    var picked by remember { mutableStateOf(selected) }
    var search by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BlueTheme.BgAlt
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${options.size} pilihan", color = ExSoft, fontSize = 12.sp)
                }
                Text(
                    "Tutup",
                    color = ExGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onClose).padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            BasicTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(ExGold),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(ExGlass)
                            .border(1.dp, if (focused) ExAccent else BlueTheme.Deep, CircleShape)
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        if (search.isEmpty()) {
                            Text("Cari " + title.lowercase(), color = ExSoft, fontSize = 14.sp)
                        }
                        inner()
                    }
                }
            )
            if (max > 1) {
                Text(
                    "Pilih hingga $max, ${picked.size} dipilih",
                    color = ExSoft,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                    .padding(vertical = 12.dp)
            ) {
                if (failed) {
                    Text("Filter belum termuat.", color = ExSoft, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    ExButton("Coba lagi", onClick = onRetry)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.filter { it.second.contains(search, ignoreCase = true) }.forEach { option ->
                        val on = option.first in picked
                        Text(
                            option.second,
                            color = if (on) ExInk else Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (on) ExAccent else ExChip)
                                .clickable {
                                    picked = when {
                                        on -> picked - option.first
                                        max == 1 -> listOf(option.first)
                                        picked.size < max -> picked + option.first
                                        else -> picked
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            ExButton("Terapkan", Modifier.fillMaxWidth()) { onApply(picked) }
        }
    }
}
