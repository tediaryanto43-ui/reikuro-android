package id.my.reikuroanime.app

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Menjalankan permintaan yang butuh login. Kalau server menjawab 401
// (access token 15 menit habis), sesi diperbarui satu kali dengan refresh token,
// lalu permintaan diulang satu kali.
//
// PENTING: refresh token hanya boleh dipakai SEKALI. Memakai token lama lagi
// membuat server mencabut semua sesi. Karena itu pembaruan dikunci, dan kalau
// pemanggil lain sudah memperbarui lebih dulu, token barunya langsung dipakai.
class AuthGate(
    private val store: TokenStore,
    private val getSession: () -> SessionResponse?,
    private val onRenewed: (SessionResponse) -> Unit,
    private val onExpired: () -> Unit,
) {
    private val mutex = Mutex()

    suspend fun <T> call(block: suspend (accessToken: String) -> T): T {
        val first = getSession() ?: throw ApiException("Sesi habis, silakan masuk lagi.", 401)
        try {
            return block(first.accessToken)
        } catch (e: ApiException) {
            if (e.code != 401) throw e
        }
        return block(renew(first.accessToken))
    }

    private suspend fun renew(usedAccessToken: String): String {
        return mutex.withLock {
            val current = getSession() ?: throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            if (current.accessToken != usedAccessToken) {
                // Sudah diperbarui oleh pemanggil lain: pakai token barunya.
                current.accessToken
            } else {
                try {
                    val fresh = AuthApi.refresh(current.refreshToken)
                    store.save(fresh.refreshToken)
                    onRenewed(fresh)
                    fresh.accessToken
                } catch (e: ApiException) {
                    // 401 = refresh token ditolak: sesi benar-benar habis.
                    // Galat lain (bukan 401): token dibiarkan.
                    if (e.code == 401) {
                        store.clear()
                        onExpired()
                    }
                    throw e
                }
            }
        }
    }
}
