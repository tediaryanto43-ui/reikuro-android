package id.my.reikuroanime.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch

// Client ID Web (bukan rahasia). Server mencocokkannya dengan GOOGLE_CLIENT_ID.
internal const val WEB_CLIENT_ID =
    "503987138383-k3fjucr081mbdk6tp0f4srr67hh7p8qb.apps.googleusercontent.com"

const val PRIVACY_TEXT =
    "Data yang kami simpan:\n" +
        "\u2022 Dari akun Google kamu: email, nama, dan foto profil. Dipakai untuk membuat akun dan menampilkan profilmu.\n" +
        "\u2022 Isi profil yang kamu ubah: nama, username, bio, dan foto.\n" +
        "\u2022 Aktivitasmu di aplikasi: token, progres tonton, bookmark, komentar, dan EXP.\n\n" +
        "Kata sandi Google kamu tidak pernah sampai ke kami. Data disimpan di server Reikuro Anime.\n\n" +
        "Hapus akun:\n" +
        "\u2022 Buka Pengaturan > Hapus Akun. Akun langsung dinonaktifkan dan komentarmu disembunyikan.\n" +
        "\u2022 Setelah 7 hari, akun dan datanya dihapus permanen. Jika permintaan pemulihan belum diproses, ditahan 1 hari lagi.\n" +
        "\u2022 Sebelum dihapus, kamu bisa login lagi untuk minta pemulihan. Admin yang menyetujui atau menolak.\n" +
        "\u2022 Yang tetap disimpan: alasan penghapusan, dan jumlah peringatan (jika ada) dengan email dalam bentuk tersandi (hash).\n" +
        "\u2022 Salinan cadangan server masih bisa memuat datamu untuk sementara.\n\n" +
        "Pertanyaan: admin@reikuroanime.my.id"

const val TERMS_TEXT =
    "\u2022 Reikuro Anime hanya menautkan ke konten yang tersedia di internet. Kami tidak menyimpan video.\n" +
        "\u2022 Gunakan aplikasi dengan wajar. Komentar yang spam atau tidak pantas dapat disembunyikan, dan akun dapat dinonaktifkan.\n" +
        "\u2022 Fitur, token, dan aturan dapat berubah sewaktu-waktu.\n" +
        "\u2022 Aplikasi disediakan apa adanya, tanpa jaminan.\n\n" +
        "Pertanyaan: admin@reikuroanime.my.id"

// Untuk pengguna yang sudah selesai onboarding (atau setelah Keluar).
@Composable
fun LoginScreen(onSession: (SessionResponse) -> Unit) {
    OnboardingBackground {
        LoginPage(onSession = onSession)
    }
}

@Composable
fun LoginPage(onSession: (SessionResponse) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }

    val signIn: () -> Unit = {
        error = null
        loading = true
        scope.launch {
            try {
                val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = CredentialManager.create(context).getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    onSession(AuthApi.google(idToken))
                } else {
                    error = "Gagal masuk dengan Google."
                }
            } catch (e: GetCredentialCancellationException) {
                // Dibatalkan pengguna: tidak ada pesan.
            } catch (e: NoCredentialException) {
                error = "Tidak ada akun Google di HP ini."
            } catch (e: GetCredentialException) {
                error = "Gagal masuk dengan Google."
            } catch (e: GoogleIdTokenParsingException) {
                error = "Gagal masuk dengan Google."
            } catch (e: ApiException) {
                error = e.message
            } catch (e: java.io.IOException) {
                error = "Tidak ada koneksi internet. Periksa jaringan, lalu coba lagi."
            } catch (e: Exception) {
                error = "Terjadi galat. Silakan coba lagi."
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp)
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Join the Adventure",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Masuk untuk mengakses konten eksklusif dan fitur yang dipersonalisasi.",
            color = Color(0xFFB0B0B0),
            fontSize = 17.sp,
            lineHeight = 25.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        val message = error
        if (message != null) {
            Text(
                text = message,
                color = if (message == RESTORE_SENT) BlueTheme.Cyan else Color(0xFFFF8A80),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (message != null && message.startsWith("Akun dinonaktifkan")) {
            TextButton(onClick = {
                val isi = message + "\n\nPenjelasan saya: "
                val alamat = "mailto:admin@reikuroanime.my.id?subject=" + android.net.Uri.encode("Minta aktifkan akun") +
                    "&body=" + android.net.Uri.encode(isi)
                try {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse(alamat)))
                } catch (e: android.content.ActivityNotFoundException) {
                    error = message + "\nKirim email ke admin@reikuroanime.my.id"
                }
            }) {
                Text("Minta diaktifkan", color = OnbGold, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (message != null && message.startsWith("Akun ini sudah dihapus") && message.contains("Kamu bisa meminta pemulihan")) {
            RestoreAccountButton(onSent = { error = RESTORE_SENT })
            Spacer(modifier = Modifier.height(12.dp))
        }
        // Tombol resmi dari Google (aset branding, tidak diubah).
        Image(
            painter = painterResource(R.drawable.google_signin_button),
            contentDescription = "Sign in with Google",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth()
                .aspectRatio(720f / 160f)
                .graphicsLayer { alpha = if (loading) 0.5f else 1f }
                .clickable(enabled = !loading, onClick = signIn)
        )
        if (loading) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = "Mohon tunggu...", color = Color(0xFF9E9E9E), fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Dengan melanjutkan, kamu menyetujui",
            color = Color(0xFF9E9E9E),
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Privacy Policy",
                color = OnbGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { dialog = "privacy" }
            )
            Text(text = "  \u2022  ", color = Color(0xFF9E9E9E), fontSize = 15.sp)
            Text(
                text = "Terms of Service",
                color = OnbGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { dialog = "terms" }
            )
        }
    }

    val shown = dialog
    if (shown == "privacy") {
        InfoDialog(title = "Privacy Policy", text = PRIVACY_TEXT, onClose = { dialog = null })
    } else if (shown == "terms") {
        InfoDialog(title = "Terms of Service", text = TERMS_TEXT, onClose = { dialog = null })
    }
}

@Composable
fun InfoDialog(title: String, text: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(text = "Tutup", color = OnbGold, fontWeight = FontWeight.Bold)
            }
        },
        title = { Text(text = title) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState(), overscrollEffect = rememberElasticOverscroll())
            ) {
                Text(text = text, fontSize = 15.sp, lineHeight = 22.sp)
            }
        },
        containerColor = Color(0xFF1C1C1C),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD0D0D0)
    )
}
