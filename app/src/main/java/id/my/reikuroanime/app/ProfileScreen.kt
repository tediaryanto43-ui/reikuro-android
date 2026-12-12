package id.my.reikuroanime.app

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    session: SessionResponse,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf<Account?>(null) }
    var accountError by remember { mutableStateOf<String?>(null) }
    var loggingOut by remember { mutableStateOf(false) }

    LaunchedEffect(session.accessToken) {
        try {
            account = AuthApi.me(session.accessToken)
            accountError = null
        } catch (e: Exception) {
            accountError = e.message ?: e.javaClass.simpleName
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val acc = account
        if (acc != null) {
            val name = acc.displayName?.takeIf { it.isNotBlank() } ?: acc.email
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(HomeGold),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(1).uppercase(),
                    color = Color(0xFF1A1200),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = name,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HomeCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoRow("Email", acc.email)
                InfoRow("Verifikasi", if (acc.emailVerified) "Sudah terverifikasi" else "Belum terverifikasi")
            }
        } else {
            val err = accountError
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = if (err != null) "Gagal memuat akun: " + err else "Memuat akun...",
                color = HomeDim,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = {
                loggingOut = true
                scope.launch {
                    AuthApi.logout(session.refreshToken)
                    try {
                        CredentialManager.create(context)
                            .clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                        // Abaikan: Keluar tidak boleh macet karena Credential Manager.
                    }
                    onLogout()
                }
            },
            enabled = !loggingOut,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = HomeGold,
                contentColor = Color(0xFF1A1200),
                disabledContainerColor = Color(0x66FFB300),
                disabledContentColor = Color(0xFF1A1200)
            )
        ) {
            Text(
                text = if (loggingOut) "Keluar..." else "Keluar",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            color = HomeDim,
            fontSize = 13.sp,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
