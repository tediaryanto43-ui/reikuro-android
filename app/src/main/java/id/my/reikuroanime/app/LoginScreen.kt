package id.my.reikuroanime.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
private const val WEB_CLIENT_ID =
    "503987138383-k3fjucr081mbdk6tp0f4srr67hh7p8qb.apps.googleusercontent.com"

@Composable
fun LoginScreen(onSession: (SessionResponse) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Reikuro Anime", style = MaterialTheme.typography.headlineSmall)
        Text(text = "Masuk untuk melanjutkan")
        val message = error
        if (message != null) {
            Text(text = message, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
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
                    } catch (e: Exception) {
                        error = e.message ?: "Terjadi galat."
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "Mohon tunggu..." else "Lanjutkan dengan Google")
        }
    }
}
