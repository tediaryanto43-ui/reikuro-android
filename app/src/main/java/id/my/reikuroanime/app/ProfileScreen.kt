package id.my.reikuroanime.app

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val HELP_TEXT =
    "Butuh bantuan atau ingin melaporkan masalah? Hubungi admin@reikuroanime.my.id."

private class PfData(
    val account: Account,
    val exp: ProfileExpResponse,
    val access: ProfileAccessResponse,
)

private sealed interface PfState {
    data object Loading : PfState
    data class Ready(val data: PfData) : PfState
    data class Failure(val message: String) : PfState
}

private suspend fun pfLoad(authGate: AuthGate): PfData = coroutineScope {
    val account = async { authGate.call { token -> AuthApi.me(token) } }
    val exp = async { authGate.call { token -> ProfileApi.getExp(token) } }
    val access = async { authGate.call { token -> ProfileApi.getAccess(token) } }
    PfData(account.await(), exp.await(), access.await())
}

private fun pfDate(iso: String?): String? {
    if (iso == null || iso.length < 10) return null
    val month = iso.substring(5, 7).toIntOrNull()
    val day = iso.substring(8, 10).toIntOrNull()
    if (month == null || day == null || month !in 1..12) return null
    val names = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    return "$day ${names[month - 1]} ${iso.substring(0, 4)}"
}


private data class PfBanner(val item: ProfileBackground?, val play: Boolean)
private val LocalPfBanner = androidx.compose.runtime.compositionLocalOf { PfBanner(null, false) }

private val PfNavy = Color(0xFF06101F)
private val PfBlue = Color(0xFF2F8CFF)
private val PfCyan = Color(0xFF3FE0FF)
private val PfDim = Color(0xFF9FB6D6)

// Kaca tiruan: isi tembus pandang dan garis tepi terang.
private fun Modifier.pfGlass(radius: Dp = 18.dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(Brush.verticalGradient(listOf(Color(0x333F8CFF), Color(0x141E5AB4))))
    .border(1.dp, Brush.linearGradient(listOf(Color(0x99BFE4FF), Color(0x222F8CFF), Color(0x553FE0FF))), RoundedCornerShape(radius))

private fun pfNum(v: Long): String = v.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
fun ProfileScreen(
    onEditOpen: (Boolean) -> Unit = {},
    session: SessionResponse,
    authGate: AuthGate,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var state by remember { mutableStateOf<PfState>(PfState.Loading) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var loggingOut by remember { mutableStateOf(false) }
    var checkingIn by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    LaunchedEffect(showEdit) { onEditOpen(showEdit) }

    LaunchedEffect(reloadKey) {
        state = PfState.Loading
        state = try {
            PfState.Ready(pfLoad(authGate))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PfState.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    val soon = { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }

    val doCheckin: () -> Unit = {
        if (!checkingIn) {
            checkingIn = true
            scope.launch {
                try {
                    val result = authGate.call { token -> ProfileApi.checkin(token) }
                    val msg = if (result.rewarded) "EXP +" + result.expGained else "Sudah check-in hari ini"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    try {
                        state = PfState.Ready(pfLoad(authGate))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Diabaikan: tampilan lama tetap dipakai.
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Toast.makeText(context, e.message ?: "Gagal check-in", Toast.LENGTH_SHORT).show()
                }
                checkingIn = false
            }
        }
    }

    val doLogout: () -> Unit = {
        loggingOut = true
        scope.launch {
            try {
                AuthApi.logout(session.refreshToken)
            } catch (e: Exception) {
                // Abaikan: keluar tetap dilanjutkan di HP ini.
            }
            try {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                // Abaikan: Keluar tidak boleh macet karena Credential Manager.
            }
            onLogout()
        }
    }


    var menuOpen by remember { mutableStateOf(false) }
    var showBadges by remember { mutableStateOf(false) }
    val blur by animateDpAsState(if (menuOpen) 14.dp else 0.dp, label = "pfBlur")
    BackHandler(enabled = menuOpen) { menuOpen = false }

    Box(modifier = Modifier.fillMaxSize().background(PfNavy)) {
        // Cahaya latar supaya efek kaca terlihat.
        Canvas(modifier = Modifier.fillMaxSize()) {
            listOf(Offset(0f, size.height * 0.45f) to PfBlue, Offset(size.width, size.height * 0.75f) to PfCyan).forEach { (c, col) ->
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.28f), Color.Transparent), center = c, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c)
            }
        }
        Box(modifier = if (blur > 0.dp) Modifier.fillMaxSize().blur(blur) else Modifier.fillMaxSize()) {
            when (val s = state) {
                is PfState.Loading -> CircularProgressIndicator(color = PfCyan, modifier = Modifier.align(Alignment.Center))
                is PfState.Failure -> PfFailure(s.message, onRetry = { reloadKey += 1 }, onLogout = { confirmLogout = true })
                is PfState.Ready -> androidx.compose.runtime.CompositionLocalProvider(LocalPfBanner provides PfBanner(rememberSelectedBackground(authGate, showEdit), !showEdit)) {
PfContent(
                    data = s.data,
                    checkingIn = checkingIn,
                    onSoon = soon,
                    onOpenHistory = onOpenHistory,
                    onCheckin = doCheckin,
                    onOpenDialog = { dialog = it },
                    onMenu = { menuOpen = true }
                )
}
            }
        }
        AnimatedVisibility(visible = menuOpen, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x80000814)).clickable { menuOpen = false })
        }
        AnimatedVisibility(
            visible = menuOpen,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it }
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            val solid = if (android.os.Build.VERSION.SDK_INT >= 31) 0.72f else 0.95f
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(270.dp)
                    .clip(shape)
                    .background(Color(0xFF0D2348).copy(alpha = solid))
                    .border(1.dp, Brush.verticalGradient(listOf(Color(0x99BFE4FF), Color(0x333FE0FF))), shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .padding(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Menu", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                val go: (() -> Unit) -> Unit = { action -> menuOpen = false; action() }
                PfDrawerItem("Edit Profil") { go { showEdit = true } }
                PfDrawerItem("Pengaturan") { go(onOpenSettings) }
                PfDrawerItem("Keamanan Akun") { go(soon) }
                PfDrawerItem("Favorit") { go(soon) }
                PfDrawerItem("Achievement") { go { showBadges = true } }
                PfDrawerItem(if (loggingOut) "Keluar..." else "Keluar", Color(0xFFFF7B7B)) {
                    if (!loggingOut) go { confirmLogout = true }
                }
            }
        }
        if (showEdit) {
            Box(modifier = Modifier.fillMaxSize().background(HomeBg).navigationBarsPadding()) {
                EditProfileScreen(authGate = authGate, onBack = { showEdit = false }, onChanged = { reloadKey += 1 })
            }
        }
    }

    val ready = state as? PfState.Ready
    if (showBadges && ready != null) {
        Dialog(onDismissRequest = { showBadges = false }) {
            Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(PfNavy)) {
                PfAchievements(ready.data.exp)
            }
        }
    }

    if (dialog == "help") {
        InfoDialog(title = "Pusat Bantuan", text = HELP_TEXT, onClose = { dialog = null })
    } else if (dialog == "privacy") {
        InfoDialog(title = "Kebijakan Privasi", text = PRIVACY_TEXT, onClose = { dialog = null })
    } else if (dialog == "about") {
        InfoDialog(
            title = "Tentang Reikuro Anime",
            text = "Reikuro Anime v" + version + "\n\nTemukan, tonton, dan pantau anime favoritmu dalam satu tempat.",
            onClose = { dialog = null }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = Color(0xFF0E1E38),
            titleContentColor = Color.White,
            textContentColor = PfDim,
            title = { Text("Keluar dari akun?") },
            text = { Text("Kamu perlu masuk lagi dengan Google untuk memakai aplikasi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        doLogout()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF6B6B))
                ) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmLogout = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = PfCyan)
                ) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PfFailure(message: String, onRetry: () -> Unit, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Gagal memuat profil: $message", color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = PfBlue)) { Text("Coba lagi") }
        TextButton(onClick = onLogout, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF6B6B))) { Text("Keluar") }
    }
}

@Composable
private fun PfContent(
    data: PfData,
    checkingIn: Boolean,
    onSoon: () -> Unit,
    onOpenHistory: () -> Unit,
    onCheckin: () -> Unit,
    onOpenDialog: (String) -> Unit,
    onMenu: () -> Unit
) {
    val acc = data.account
    val name = acc.displayName?.takeIf { it.isNotBlank() } ?: acc.email.substringBefore("@")
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp)) {
        PfHeader(name, acc.publicId, acc.avatarUrl, data.exp, data.access, onMenu)
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PfExpCard(data.exp)
            PfPremiumBar(data.access, onSoon)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PfMenuCard(Modifier.weight(1f), 0, "Riwayat", false, onOpenHistory)
                PfMenuCard(Modifier.weight(1f), 6, "Event", true, onSoon)
                PfMenuCard(Modifier.weight(1f), 2, if (checkingIn) "Memproses..." else "Check-In", false, onCheckin)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PfMenuCard(Modifier.weight(1f), 7, "Mini Game", true, onSoon)
                PfMenuCard(Modifier.weight(1f), 8, "Marga", true, onSoon)
                PfMenuCard(Modifier.weight(1f), 5, "Shop", true, onSoon)
            }
            PfWideRow("Pusat Bantuan") { onOpenDialog("help") }
            PfWideRow("Kebijakan Privasi") { onOpenDialog("privacy") }
            PfWideRow("Tentang Reikuro Anime") { onOpenDialog("about") }
        }
    }
}

@Composable
private fun PfHeader(
    name: String,
    publicId: Int,
    avatarUrl: String?,
    exp: ProfileExpResponse,
    access: ProfileAccessResponse,
    onMenu: () -> Unit
) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxWidth()) {
        val banner = LocalPfBanner.current
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                BackgroundView(banner.item, Modifier.padding(bottom = 64.dp).fillMaxWidth().aspectRatio(16f / 9f), banner.play)
                Box(
                    modifier = Modifier.size(128.dp).background(PfNavy, CircleShape).border(3.dp, PfCyan, CircleShape).padding(7.dp)
                        .border(2.dp, PfBlue, CircleShape).padding(2.dp).clip(CircleShape).background(PfBlue),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(model = avatarUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text(name.take(1).uppercase(), color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (publicId > 0) {
                    PfPill(Modifier.clickable {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("ID Profil", publicId.toString()))
                        Toast.makeText(context, "ID disalin", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("ID $publicId", color = Color.White, fontSize = 12.sp)
                        PfCopyIcon(PfDim, Modifier.size(12.dp))
                    }
                }
                val title = exp.activeTitle?.name
                if (!title.isNullOrBlank()) {
                    PfPill { Text(title, color = PfCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                }
                PfPill {
                    Image(painterResource(R.drawable.token), contentDescription = null, modifier = Modifier.size(14.dp))
                    if (access.premiumActive) {
                        PfInfinity(PfCyan, Modifier.size(width = 20.dp, height = 11.dp))
                    } else {
                        Text(access.tokenBalance.toString(), color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
        Box(
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)
                .size(42.dp).pfGlass(14.dp).clickable(onClick = onMenu),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                listOf(0.2f, 0.5f, 0.8f).forEach { y ->
                    drawLine(Color.White, Offset(0f, size.height * y), Offset(size.width, size.height * y), strokeWidth = size.height * 0.11f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun PfPill(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.pfGlass(50.dp).then(modifier).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) { content() }
}

@Composable
private fun PfExpCard(exp: ProfileExpResponse) {
    val maxed = exp.isMaxLevel || exp.expToNext == null
    val toNext = exp.expToNext ?: 0L
    val span = exp.currentLevelExp + toNext
    val target = if (maxed) 1f else if (span > 0L) exp.currentLevelExp.toFloat() / span.toFloat() else 0f
    val fill = remember { Animatable(0f) }
    var shownLevel by remember { mutableStateOf(exp.level) }
    LaunchedEffect(exp.level, target) {
        // Naik level: isi sampai penuh, lalu mulai lagi dari nol.
        if (exp.level > shownLevel) {
            fill.animateTo(1f, tween(700))
            fill.snapTo(0f)
        }
        shownLevel = exp.level
        fill.animateTo(target.coerceIn(0f, 1f), tween(1100))
    }
    val shine by rememberInfiniteTransition(label = "pfShine").animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "pfShineX"
    )
    Column(modifier = Modifier.fillMaxWidth().pfGlass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (maxed) pfNum(exp.totalExp) else pfNum(exp.currentLevelExp),
                color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (maxed) " EXP" else " / " + pfNum(span),
                color = PfDim, fontSize = 15.sp, modifier = Modifier.weight(1f)
            )
            PfPill { Text("LV." + pfNum(exp.level.toLong()), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            val w = size.width * fill.value
            drawRoundRect(Color(0x55000A1E), cornerRadius = r)
            drawRoundRect(Brush.horizontalGradient(listOf(PfBlue, PfCyan)), size = Size(w, size.height), cornerRadius = r)
            clipRect(right = w) {
                val x = size.width * shine
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color(0xAAFFFFFF), Color.Transparent), startX = x - 60f, endX = x + 60f)
                )
            }
        }
        Text(
            text = if (maxed) "MAX LEVEL" else pfNum(toNext) + " EXP untuk naik level " + pfNum(exp.level + 1L),
            color = PfDim, fontSize = 12.sp
        )
    }
}

@Composable
private fun PfPremiumBar(access: ProfileAccessResponse, onSoon: () -> Unit) {
    val until = pfDate(access.premiumExpiresAt)
    Row(
        modifier = Modifier.fillMaxWidth().pfGlass().clickable(onClick = onSoon).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PfDiamond(Modifier.size(34.dp))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Premium", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            if (access.premiumActive && until != null) Text("Sampai $until", color = PfDim, fontSize = 11.sp)
        }
        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(PfBlue).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(if (access.premiumActive) "Kelola" else "Bergabung", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PfDiamond(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path()
        p.moveTo(w * 0.25f, h * 0.15f)
        p.lineTo(w * 0.75f, h * 0.15f)
        p.lineTo(w * 0.98f, h * 0.4f)
        p.lineTo(w * 0.5f, h * 0.9f)
        p.lineTo(w * 0.02f, h * 0.4f)
        p.close()
        drawPath(p, Brush.verticalGradient(listOf(Color.White, PfCyan, PfBlue)))
    }
}

@Composable
private fun PfMenuCard(modifier: Modifier, kind: Int, label: String, soon: Boolean, onClick: () -> Unit) {
    Column(
        modifier = modifier.height(90.dp).pfGlass(16.dp).clickable(onClick = onClick).padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PfMenuIcon(kind, Color.White, 26.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (soon) Text("Segera hadir", color = PfDim, fontSize = 9.sp)
    }
}

@Composable
private fun PfWideRow(title: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().pfGlass(16.dp).clickable(onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PfDrawerItem(label: String, color: Color = Color.White, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().pfGlass(14.dp).clickable(onClick = onClick).padding(16.dp)
    )
}

@Composable
private fun PfAchievements(exp: ProfileExpResponse) {
    val owned = exp.badges.takeLast(3)
    val next = exp.nextBadge
    Column(modifier = Modifier.fillMaxWidth().pfGlass().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Achievement", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Lencana level dimiliki: " + exp.badges.size, color = PfDim, fontSize = 12.sp)
        if (owned.isEmpty() && next == null) {
            Text("Belum ada lencana.", color = PfDim, fontSize = 13.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                owned.forEach { PfBadgeCard(Modifier.weight(1f), it) }
                if (next != null) PfLockedCard(Modifier.weight(1f), next, exp.level)
            }
        }
    }
}

@Composable
private fun PfCopyIcon(tint: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        val r = CornerRadius(w * 0.14f, w * 0.14f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.32f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = r,
            style = Stroke(width = sw)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = r,
            style = Stroke(width = sw)
        )
    }
}

@Composable
private fun PfBadgeCard(modifier: Modifier, badge: ProfileBadge) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0E2447))
            .border(1.dp, Color(0x663FE0FF), shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PfBadgeIcon(iconUrl = badge.iconUrl, letter = badge.name.take(1).uppercase(), locked = false)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = badge.name,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = "Level " + badge.levelRequired, color = PfCyan, fontSize = 10.sp)
    }
}

@Composable
private fun PfLockedCard(modifier: Modifier, next: ProfileNextBadge, level: Int) {
    val shape = RoundedCornerShape(12.dp)
    val fraction = if (next.levelRequired > 0) {
        (level.toFloat() / next.levelRequired.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0B172B))
            .border(1.dp, Color(0xFF1E3357), shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PfBadgeIcon(iconUrl = null, letter = "", locked = true)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = next.name,
            color = PfDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = "Level $level/" + next.levelRequired, color = PfDim, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(4.dp))
        PfBar(fraction = fraction, barHeight = 4.dp)
    }
}

@Composable
private fun PfBadgeIcon(iconUrl: String?, letter: String, locked: Boolean) {
    Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        if (!locked && !iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val tint = if (locked) Color(0xFF6A6A6A) else PfCyan
            Canvas(modifier = Modifier.fillMaxSize()) {
                pfHexagon(tint, if (locked) 0.1f else 0.25f)
            }
            if (!locked) {
                Text(text = letter, color = PfCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PfBar(fraction: Float, barHeight: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF2A2A2A))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(barHeight)
                .background(PfCyan)
        )
    }
}

private fun DrawScope.pfHexagon(color: Color, fillAlpha: Float) {
    val r = size.minDimension / 2f
    val cx = size.width / 2f
    val cy = size.height / 2f
    val path = Path()
    for (i in 0 until 6) {
        val a = PI / 3.0 * i - PI / 2.0
        val x = cx + r * 0.92f * cos(a).toFloat()
        val y = cy + r * 0.92f * sin(a).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color.copy(alpha = fillAlpha))
    drawPath(path, color, style = Stroke(width = 3f))
}

@Composable
private fun PfGear(tint: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = r * 0.38f, center = c, style = Stroke(width = r * 0.18f))
        for (i in 0 until 8) {
            val a = PI / 4.0 * i
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            drawLine(
                tint,
                Offset(c.x + r * 0.62f * ca, c.y + r * 0.62f * sa),
                Offset(c.x + r * 0.94f * ca, c.y + r * 0.94f * sa),
                strokeWidth = r * 0.24f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PfInfinity(tint: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path()
        val steps = 60
        for (i in 0..steps) {
            val t = 2.0 * PI * i / steps
            val d = 1.0 + sin(t) * sin(t)
            val x = (w / 2f + (w * 0.46f) * (cos(t) / d)).toFloat()
            val y = (h / 2f + (h * 1.2f) * (sin(t) * cos(t) / d)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, tint, style = Stroke(width = h * 0.16f, cap = StrokeCap.Round))
    }
}

@Composable
private fun PfMenuIcon(kind: Int, tint: Color, iconSize: Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        when (kind) {
            0 -> {
                drawCircle(tint, radius = w * 0.42f, style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.52f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.52f), Offset(w * 0.68f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            1 -> {
                val p = Path()
                p.moveTo(w * 0.5f, h * 0.88f)
                p.cubicTo(w * 0.05f, h * 0.55f, w * 0.1f, h * 0.1f, w * 0.5f, h * 0.32f)
                p.cubicTo(w * 0.9f, h * 0.1f, w * 0.95f, h * 0.55f, w * 0.5f, h * 0.88f)
                drawPath(p, tint, style = stroke)
            }
            2 -> {
                drawCircle(tint, radius = w * 0.42f, style = stroke)
                drawLine(tint, Offset(w * 0.3f, h * 0.52f), Offset(w * 0.45f, h * 0.66f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.45f, h * 0.66f), Offset(w * 0.7f, h * 0.36f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            3 -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.72f, h * 0.28f), strokeWidth = sw * 1.8f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.88f), Offset(w * 0.36f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            4 -> {
                val p = Path()
                p.moveTo(w * 0.5f, h * 0.08f)
                p.lineTo(w * 0.85f, h * 0.22f)
                p.lineTo(w * 0.85f, h * 0.5f)
                p.cubicTo(w * 0.85f, h * 0.75f, w * 0.65f, h * 0.9f, w * 0.5f, h * 0.95f)
                p.cubicTo(w * 0.35f, h * 0.9f, w * 0.15f, h * 0.75f, w * 0.15f, h * 0.5f)
                p.lineTo(w * 0.15f, h * 0.22f)
                p.close()
                drawPath(p, tint, style = stroke)
            }
            6 -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.7f), CornerRadius(w * 0.1f, w * 0.1f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.38f), Offset(w * 0.88f, h * 0.38f), strokeWidth = sw)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.63f))
            }
            7 -> {
                drawRoundRect(tint, Offset(w * 0.04f, h * 0.28f), Size(w * 0.92f, h * 0.48f), CornerRadius(w * 0.24f, w * 0.24f), style = stroke)
                drawLine(tint, Offset(w * 0.2f, h * 0.52f), Offset(w * 0.4f, h * 0.52f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.3f, h * 0.42f), Offset(w * 0.3f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.72f, h * 0.52f))
            }
            8 -> {
                val p = Path()
                p.moveTo(w * 0.14f, h * 0.9f)
                listOf(0.14f to 0.2f, 0.32f to 0.2f, 0.32f to 0.4f, 0.41f to 0.4f, 0.41f to 0.2f, 0.59f to 0.2f, 0.59f to 0.4f,
                    0.68f to 0.4f, 0.68f to 0.2f, 0.86f to 0.2f, 0.86f to 0.9f).forEach { (x, y) -> p.lineTo(w * x, h * y) }
                p.close()
                drawPath(p, tint, style = stroke)
            }
            else -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.2f, h * 0.36f),
                    size = Size(w * 0.6f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawArc(
                    tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.35f, h * 0.12f),
                    size = Size(w * 0.3f, h * 0.36f),
                    style = stroke
                )
            }
        }
    }
}
