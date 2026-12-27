package id.my.reikuroanime.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException

// Dekorasi milik sendiri, dipakai Beranda dan Edit Profil.
object MyDecor {
    var border by mutableStateOf<String?>(null)
        private set
    var name by mutableStateOf<String?>(null)
        private set

    var entrance by mutableStateOf<String?>(null)
        private set

    suspend fun refresh(authGate: AuthGate) {
        try {
            val items = authGate.call { token -> DecorationApi.list(token) }.items
            border = items.firstOrNull { it.category == "border" && it.equipped }?.code
            name = items.firstOrNull { it.category == "name" && it.equipped }?.code
            entrance = items.firstOrNull { it.category == "entrance" && it.equipped }?.code
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            border = null
            name = null
            entrance = null
        }
    }
}

// Avatar berborder. Kalau tidak ada foto, tampil huruf pertama nama.
@Composable
fun DecorAvatar(code: String, url: String?, avatarSize: Dp, name: String, fill: Color) {
    Box(Modifier.size(avatarSize * 1.36f), contentAlignment = Alignment.Center) {
        Box(Modifier.size(avatarSize).background(fill, CircleShape))
        BorderAvatar(code, url, avatarSize)
        if (url.isNullOrBlank()) {
            Text(name.take(1).uppercase(), color = Color.White, fontSize = (avatarSize.value * 0.4f).sp, fontWeight = FontWeight.Bold)
        }
    }
}
