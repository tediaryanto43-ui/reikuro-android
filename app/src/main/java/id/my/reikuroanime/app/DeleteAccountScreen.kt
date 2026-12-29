package id.my.reikuroanime.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val DELETE_BASE_URL = "https://api.reikuroanime.my.id"
const val RESTORE_SENT = "Permintaan pemulihan dikirim. Tunggu persetujuan admin, lalu masuk lagi."

private val DangerRed = Color(0xFFDC3545)
private val DangerOff = Color(0xFF4A1C22)
private val WarnOrange = Color(0xFFFF9800)

@Serializable
private data class DeleteAccountBody(val idToken: String, val reason: String, val note: String)

@Serializable
private data class RestoreAccountBody(val idToken: String)

private object DeleteAccountApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun check(response: HttpResponse) {
        if (response.status.isSuccess()) return
        val message = try {
            response.body<ErrorResponse>().message
        } catch (e: Exception) {
            ""
        }
        throw ApiException(
            message.ifBlank { "Galat server (" + response.status.value + ")" },
            response.status.value
        )
    }

    suspend fun delete(accessToken: String, body: DeleteAccountBody) {
        check(client.post(DELETE_BASE_URL + "/me/delete-account") {
            header(HttpHeaders.Authorization, "Bearer " + accessToken)
            contentType(ContentType.Application.Json)
            setBody(body)
        })
    }

    suspend fun restore(idToken: String) {
        check(client.post(DELETE_BASE_URL + "/auth/restore-account") {
            contentType(ContentType.Application.Json)
            setBody(RestoreAccountBody(idToken))
        })
    }
}

// Memilih akun Google sekali lagi sebagai bukti pemilik.
private suspend fun pickGoogleIdToken(context: Context): String {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build())
        .build()
    val credential = CredentialManager.create(context).getCredential(context, request).credential
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }
    throw ApiException("Verifikasi Google gagal. Coba lagi.")
}

// null = dibatalkan pengguna, tidak perlu pesan.
private fun errorText(e: Exception): String? = when (e) {
    is GetCredentialCancellationException -> null
    is NoCredentialException -> "Tidak ada akun Google di HP ini."
    is GetCredentialException -> "Verifikasi Google gagal. Coba lagi."
    is ApiException -> e.message
    is java.io.IOException -> "Tidak ada koneksi internet. Periksa jaringan, lalu coba lagi."
    else -> "Terjadi galat. Silakan coba lagi."
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteAccountScreen(authGate: AuthGate, onBack: () -> Unit, onDeleted: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reason by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var step by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val reasons = listOf(
        "unused" to "Tidak dipakai lagi",
        "notifications" to "Terlalu banyak notifikasi",
        "other_account" to "Pindah ke akun lain",
        "privacy" to "Alasan privasi",
        "other" to "Lainnya"
    )
    val required = reason == "other"
    val valid = reason.isNotEmpty() && (!required || note.isNotBlank())

    suspend fun finish() {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Abaikan: sesi aplikasi tetap dihapus.
        }
        onDeleted()
    }

    fun delete() {
        error = null
        busy = true
        scope.launch {
            try {
                val idToken = pickGoogleIdToken(context)
                val body = DeleteAccountBody(idToken, reason, note.trim())
                authGate.call { token -> DeleteAccountApi.delete(token, body) }
                Toast.makeText(context, "Akun dihapus.", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is ApiException && e.code == 409) {
                    Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    error = errorText(e)
                }
            } finally {
                busy = false
            }
        }
    }

    BackHandler { if (!busy) onBack() }

    Column(modifier = Modifier.fillMaxSize().background(HomeBg)) {
        SettingsTopBar(title = "Hapus Akun", onBack = { if (!busy) onBack() })
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Akun dinonaktifkan, lalu dihapus permanen setelah 7 hari.",
                color = BlueTheme.Ice, fontSize = 15.sp, lineHeight = 22.sp
            )
            Text("ALASAN", color = HomeDim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                reasons.forEach { (code, label) ->
                    val on = reason == code
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (on) BlueTheme.Electric else BlueTheme.BgAlt)
                            .border(1.dp, if (on) BlueTheme.Cyan else BlueTheme.Deep, RoundedCornerShape(50))
                            .clickable(enabled = !busy) { reason = code }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(label, color = Color.White, fontSize = 15.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "CATATAN " + if (required) "(wajib)" else "(opsional)",
                    color = HomeDim, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("${note.length}/500", color = HomeDim, fontSize = 14.sp)
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(500) },
                enabled = !busy,
                placeholder = { Text("Ceritakan singkat alasannya", color = HomeDim) },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = BlueTheme.Electric,
                    unfocusedBorderColor = BlueTheme.Deep,
                    cursorColor = BlueTheme.Cyan
                ),
                modifier = Modifier.fillMaxWidth().height(130.dp)
            )
            val message = error
            if (message != null) {
                Text(message, color = Color(0xFFFF8A80), fontSize = 14.sp)
            }
            Button(
                onClick = { step = 1 },
                enabled = valid && !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DangerRed,
                    contentColor = Color.White,
                    disabledContainerColor = DangerOff,
                    disabledContentColor = Color(0xFFBFA5A8)
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (busy) "Menghapus..." else "Hapus Akun Saya", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Box(modifier = Modifier.height(24.dp))
        }
    }

    if (step > 0) {
        DeleteSheet(
            step = step,
            onCancel = { step = 0 },
            onNext = {
                if (step < 3) {
                    step += 1
                } else {
                    step = 0
                    delete()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteSheet(step: Int, onCancel: () -> Unit, onNext: () -> Unit) {
    val title = when (step) {
        1 -> "Hapus Akun?"
        2 -> "Data Kamu Akan Hilang"
        else -> "Konfirmasi Terakhir"
    }
    val text = when (step) {
        1 -> "Akun ini akan dinonaktifkan, lalu dihapus permanen setelah 7 hari. Yakin mau lanjut?"
        2 -> "EXP, level, riwayat, bookmark, komentar, chat, Coin, dan dekorasi hilang permanen setelah 7 hari, walau kamu daftar lagi dengan email yang sama."
        else -> "Semua perangkat akan keluar. Data disimpan 7 hari; selama itu kamu bisa minta pemulihan lewat login, menunggu persetujuan admin."
    }
    val button = when (step) {
        1 -> "Lanjutkan"
        2 -> "Saya Mengerti"
        else -> "Ya, Hapus Akun"
    }
    val accent = if (step == 1) WarnOrange else DangerRed

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BlueTheme.BgAlt
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DeleteIcon(warning = step == 1, color = accent)
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(text, color = BlueTheme.Ice, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 1..3) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (i <= step) DangerRed else BlueTheme.Deep)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(containerColor = BlueTheme.Deep, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Batal", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(button, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
            }
        }
    }
}

// Ikon digambar Canvas: segitiga peringatan atau tempat sampah.
@Composable
private fun DeleteIcon(warning: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(56.dp)) {
        val w = size.width
        val h = size.height
        if (warning) {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.96f, h * 0.9f)
                lineTo(w * 0.04f, h * 0.9f)
                close()
            }
            drawPath(path, color)
            drawLine(Color.Black, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), w * 0.09f, StrokeCap.Round)
            drawCircle(Color.Black, w * 0.05f, Offset(w * 0.5f, h * 0.76f))
        } else {
            val body = Path().apply {
                moveTo(w * 0.24f, h * 0.28f)
                lineTo(w * 0.28f, h * 0.92f)
                lineTo(w * 0.72f, h * 0.92f)
                lineTo(w * 0.76f, h * 0.28f)
            }
            drawPath(body, color, style = Stroke(width = w * 0.09f))
            drawLine(color, Offset(w * 0.12f, h * 0.26f), Offset(w * 0.88f, h * 0.26f), w * 0.09f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.38f, h * 0.11f), Offset(w * 0.62f, h * 0.11f), w * 0.09f, StrokeCap.Round)
        }
    }
}

// Tombol di layar login untuk akun yang sudah dihapus dan masih bisa dipulihkan.
@Composable
fun RestoreAccountButton(onSent: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    TextButton(
        enabled = !busy,
        onClick = {
            error = null
            busy = true
            scope.launch {
                try {
                    DeleteAccountApi.restore(pickGoogleIdToken(context))
                    onSent()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = errorText(e)
                } finally {
                    busy = false
                }
            }
        }
    ) {
        Text(if (busy) "Mengirim..." else "Minta Pemulihan", color = OnbGold, fontWeight = FontWeight.Bold)
    }
    val message = error
    if (message != null) {
        Text(message, color = Color(0xFFFF8A80), fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}
