package id.my.reikuroanime.app

import android.content.Context

// Pengaturan aplikasi yang disimpan di HP (bukan rahasia, berkas yang sama dengan onboarding).
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("reikuro_prefs", Context.MODE_PRIVATE)

    // Notifikasi Update Anime (episode baru dari anime yang di-Subscribe). Bawaan: hidup.
    fun isNewEpisodeNotifOn(): Boolean = prefs.getBoolean(KEY_NEW_EPISODE, true)

    fun setNewEpisodeNotifOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_NEW_EPISODE, on).apply()
    }


    private companion object {
        const val KEY_NEW_EPISODE = "notif_new_episode"
    }
}
