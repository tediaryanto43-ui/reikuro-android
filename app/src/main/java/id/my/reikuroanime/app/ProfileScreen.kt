package id.my.reikuroanime.app

import android.widget.Toast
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

private fun Modifier.pfCard(): Modifier = this
    .clip(RoundedCornerShape(16.dp))
    .background(HomeCard)
    .border(1.dp, Color(0xFF262626), RoundedCornerShape(16.dp))

@Composable
fun ProfileScreen(
    session: SessionResponse,
    authGate: AuthGate,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit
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

    Box(modifier = Modifier.fillMaxSize().background(HomeBg)) {
        when (val s = state) {
            is PfState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HomeGold)
                }
            }
            is PfState.Failure -> PfFailure(
                message = s.message,
                onRetry = { reloadKey += 1 },
                onLogout = { confirmLogout = true }
            )
            is PfState.Ready -> PfContent(
                data = s.data,
                checkingIn = checkingIn,
                loggingOut = loggingOut,
                onSoon = soon,
                onOpenSettings = onOpenSettings,
                onCheckin = doCheckin,
                onOpenDialog = { dialog = it },
                onOpenEdit = { showEdit = true },
                onLogoutClick = { confirmLogout = true }
            )
        }
        if (showEdit) {
            EditProfileScreen(
                authGate = authGate,
                onBack = { showEdit = false },
                onChanged = { reloadKey += 1 }
            )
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
            containerColor = HomeCard,
            titleContentColor = Color.White,
            textContentColor = HomeDim,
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
                    colors = ButtonDefaults.textButtonColors(contentColor = HomeGold)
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
        Text(
            text = "Gagal memuat profil: " + message,
            color = Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = HomeGold,
                contentColor = Color(0xFF1A1200)
            )
        ) { Text("Coba lagi") }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onLogout,
            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF6B6B))
        ) { Text("Keluar") }
    }
}

@Composable
private fun PfContent(
    data: PfData,
    checkingIn: Boolean,
    loggingOut: Boolean,
    onSoon: () -> Unit,
    onOpenSettings: () -> Unit,
    onCheckin: () -> Unit,
    onOpenDialog: (String) -> Unit,
    onLogoutClick: () -> Unit,
    onOpenEdit: () -> Unit
) {
    val acc = data.account
    val name = acc.displayName?.takeIf { it.isNotBlank() } ?: acc.email.substringBefore("@")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        PfBanner(name = name, publicId = acc.publicId, premium = data.access.premiumActive, avatarUrl = acc.avatarUrl, onSettings = onOpenSettings)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PfIdentity(exp = data.exp, access = data.access)
            PfPremiumCard(access = data.access, onSoon = onSoon)
            PfAchievements(exp = data.exp, onSoon = onSoon)
            PfMenuGrid(checkingIn = checkingIn, onSoon = onSoon, onCheckin = onCheckin, onEdit = onOpenEdit)
            PfInfoRow(kind = 0, title = "Pusat Bantuan", onClick = { onOpenDialog("help") })
            PfInfoRow(kind = 1, title = "Kebijakan Privasi", onClick = { onOpenDialog("privacy") })
            PfInfoRow(kind = 2, title = "Tentang Reikuro Anime", onClick = { onOpenDialog("about") })
            Button(
                onClick = onLogoutClick,
                enabled = !loggingOut,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFB3261E)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2B0E0E),
                    contentColor = Color(0xFFFF6B6B),
                    disabledContainerColor = Color(0xFF2B0E0E),
                    disabledContentColor = Color(0x99FF6B6B)
                )
            ) {
                Text(text = if (loggingOut) "Keluar..." else "Keluar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PfBanner(
    name: String,
    publicId: Int,
    premium: Boolean,
    avatarUrl: String?,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxWidth().height(206.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF4A3500), Color(0xFF1A1405), Color(0xFF0C0C0C))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x66000000))
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center
        ) {
            PfGear(Color.White, Modifier.size(22.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp)
                .size(88.dp)
                .border(3.dp, HomeGold, CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(HomeGold),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = name.take(1).uppercase(),
                    color = Color(0xFF1A1200),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 118.dp, end = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = name,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (premium) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x33FFB300))
                            .border(1.dp, Color(0x99FFB300), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(text = "PREMIUM", color = HomeGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (publicId > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("ID Profil", publicId.toString()))
                            Toast.makeText(context, "ID disalin", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "ID " + publicId, color = HomeDim, fontSize = 13.sp)
                    PfCopyIcon(HomeDim, Modifier.size(14.dp))
                }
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

// Saklar Animasi Nametag; diperbarui otomatis saat nilainya diubah di Pengaturan.
@Composable
private fun pfNametagAnim(): Boolean {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    var on by remember { mutableStateOf(store.isNametagAnimOn()) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val prefs = context.getSharedPreferences("reikuro_prefs", android.content.Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            on = store.isNametagAnimOn()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        on = store.isNametagAnimOn()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return on
}

@Composable
private fun PfIdentity(exp: ProfileExpResponse, access: ProfileAccessResponse) {
    val animate = pfNametagAnim()
    val title = exp.activeTitle
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title != null && title.name.isNotBlank()) {
            Row {
                TitleNametag(
                    titleId = title.id,
                    name = title.name,
                    animate = animate,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LevelLabel(level = exp.level)
            PfChip {
                Image(
                    painter = painterResource(R.drawable.token),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                if (access.premiumActive) {
                    PfInfinity(HomeGold, Modifier.size(width = 22.dp, height = 12.dp))
                } else {
                    Text(
                        text = access.tokenBalance.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        ExpLabel(exp = exp)
    }
}

@Composable
private fun PfPremiumCard(access: ProfileAccessResponse, onSoon: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val until = pfDate(access.premiumExpiresAt)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF3A2C00), Color(0xFF14110A))))
            .border(1.dp, Color(0x80FFB300), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PfCrown(Modifier.size(32.dp))
            Column {
                Text(
                    text = if (access.premiumActive) "PREMIUM MEMBER" else "Belum Premium",
                    color = HomeGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (access.premiumActive) {
                        if (until != null) "Active - berlaku sampai $until" else "Active"
                    } else {
                        "Akun gratis memakai token untuk membuka episode"
                    },
                    color = HomeDim,
                    fontSize = 12.sp
                )
            }
        }
        Text(
            text = "Buka semua episode tanpa memakai token.",
            color = Color.White,
            fontSize = 13.sp
        )
        Button(
            onClick = onSoon,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HomeGold,
                contentColor = Color(0xFF1A1200)
            )
        ) {
            Text(
                text = if (access.premiumActive) "Kelola Premium" else "Lihat Premium",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PfAchievements(exp: ProfileExpResponse, onSoon: () -> Unit) {
    val owned = exp.badges.takeLast(3)
    val next = exp.nextBadge
    val filler = 4 - owned.size - (if (next != null) 1 else 0)
    Column(
        modifier = Modifier.fillMaxWidth().pfCard().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Achievement", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x33FFB300))
                    .clickable(onClick = onSoon)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(text = "Lihat Semua", color = HomeGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(text = "Lencana level dimiliki: " + exp.badges.size, color = HomeDim, fontSize = 12.sp)
        if (owned.isEmpty() && next == null) {
            Text(text = "Belum ada lencana.", color = HomeDim, fontSize = 13.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                owned.forEach { badge ->
                    PfBadgeCard(Modifier.weight(1f), badge)
                }
                if (next != null) {
                    PfLockedCard(Modifier.weight(1f), next, exp.level)
                }
                repeat(filler) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PfBadgeCard(modifier: Modifier, badge: ProfileBadge) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF241C05))
            .border(1.dp, Color(0x66FFB300), shape)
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
        Text(text = "Level " + badge.levelRequired, color = HomeGold, fontSize = 10.sp)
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
            .background(Color(0xFF181818))
            .border(1.dp, Color(0xFF2E2E2E), shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PfBadgeIcon(iconUrl = null, letter = "", locked = true)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = next.name,
            color = HomeDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = "Level $level/" + next.levelRequired, color = HomeDim, fontSize = 10.sp)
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
            val tint = if (locked) Color(0xFF6A6A6A) else HomeGold
            Canvas(modifier = Modifier.fillMaxSize()) {
                pfHexagon(tint, if (locked) 0.1f else 0.25f)
            }
            if (!locked) {
                Text(text = letter, color = HomeGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PfMenuGrid(checkingIn: Boolean, onSoon: () -> Unit, onCheckin: () -> Unit, onEdit: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PfMenuCard(Modifier.weight(1f), 0, "Riwayat Tonton", onSoon)
            PfMenuCard(Modifier.weight(1f), 1, "Favorit", onSoon)
            PfMenuCard(Modifier.weight(1f), 2, if (checkingIn) "Memproses..." else "Check-in Harian", onCheckin)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PfMenuCard(Modifier.weight(1f), 3, "Edit Profil", onEdit)
            PfMenuCard(Modifier.weight(1f), 4, "Keamanan Akun", onSoon)
            PfMenuCard(Modifier.weight(1f), 5, "Shop", onSoon)
        }
    }
}

@Composable
private fun PfMenuCard(modifier: Modifier, kind: Int, label: String, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .height(84.dp)
            .pfCard()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PfMenuIcon(kind, HomeGold, 26.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PfInfoRow(kind: Int, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pfCard()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (kind == 1) {
                PfMenuIcon(4, HomeGold, 22.dp)
            } else {
                Box(
                    modifier = Modifier.size(22.dp).border(1.5.dp, HomeGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (kind == 0) "?" else "i",
                        color = HomeGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = title, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Canvas(modifier = Modifier.size(10.dp, 14.dp)) {
            val w = size.width
            val h = size.height
            drawLine(HomeDim, Offset(w * 0.2f, h * 0.1f), Offset(w * 0.8f, h * 0.5f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            drawLine(HomeDim, Offset(w * 0.8f, h * 0.5f), Offset(w * 0.2f, h * 0.9f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun PfChip(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF1F1F1F))
            .border(1.dp, Color(0xFF333333), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        content()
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
                .background(HomeGold)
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
private fun PfCrown(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path()
        p.moveTo(w * 0.1f, h * 0.8f)
        p.lineTo(w * 0.06f, h * 0.3f)
        p.lineTo(w * 0.3f, h * 0.55f)
        p.lineTo(w * 0.5f, h * 0.18f)
        p.lineTo(w * 0.7f, h * 0.55f)
        p.lineTo(w * 0.94f, h * 0.3f)
        p.lineTo(w * 0.9f, h * 0.8f)
        p.close()
        drawPath(p, HomeGold)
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
