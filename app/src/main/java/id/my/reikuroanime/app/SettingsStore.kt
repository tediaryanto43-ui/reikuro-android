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

    // Animasi Nametag Gelar. Bawaan: hidup. Kalau mati, nametag tampil diam.
    fun isNametagAnimOn(): Boolean = prefs.getBoolean(KEY_NAMETAG_ANIM, true)

    fun setNametagAnimOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_NAMETAG_ANIM, on).apply()
    }

    private companion object {
        const val KEY_NEW_EPISODE = "notif_new_episode"
        const val KEY_NAMETAG_ANIM = "nametag_anim"
    }
}
