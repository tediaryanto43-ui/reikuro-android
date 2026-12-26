package id.my.reikuroanime.app

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream

@Serializable
data class StoredSession(
    val refreshToken: String = "",
)

private object StoredSessionSerializer : Serializer<StoredSession> {
    override val defaultValue: StoredSession = StoredSession()

    override suspend fun readFrom(input: InputStream): StoredSession {
        try {
            val text = input.readBytes().decodeToString()
            return Json.decodeFromString(StoredSession.serializer(), text)
        } catch (e: SerializationException) {
            throw CorruptionException("Data sesi tidak bisa dibaca.", e)
        }
    }

    override suspend fun writeTo(t: StoredSession, output: OutputStream) {
        val text = Json.encodeToString(StoredSession.serializer(), t)
        output.write(text.encodeToByteArray())
    }
}

class TokenStore(context: Context) {
    private val appContext = context.applicationContext

    private val dataStore: DataStore<StoredSession> by lazy { open(appContext) }

    // Satu DataStore untuk seluruh aplikasi. DataStore kedua pada file yang sama
    // (saat layar dibuat ulang) membuat token tidak terbaca dan tampil halaman Login.
    private companion object {
        private var shared: DataStore<StoredSession>? = null

        @Synchronized
        fun open(context: Context): DataStore<StoredSession> =
            shared ?: create(context).also { shared = it }

        private fun create(appContext: Context): DataStore<StoredSession> {
        AeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(appContext, "reikuro_keyset", "reikuro_keyset_prefs")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://reikuro_master_key")
            .build()
            .keysetHandle
        val aead = keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        return DataStoreFactory.create(
            serializer = AeadSerializer(aead, StoredSessionSerializer, "reikuro-session".encodeToByteArray()),
            corruptionHandler = ReplaceFileCorruptionHandler { StoredSession() },
            produceFile = { File(appContext.filesDir, "datastore/session.bin") },
        )
        }
    }

    suspend fun load(): String? = withContext(Dispatchers.IO) {
        try {
            val token = dataStore.data.first().refreshToken
            if (token.isBlank()) null else token
        } catch (e: Exception) {
            null
        }
    }

    suspend fun save(token: String) {
        withContext(Dispatchers.IO) {
            try {
                dataStore.updateData { StoredSession(token) }
            } catch (e: Exception) {
                // Gagal menyimpan hanya berarti pengguna harus masuk lagi nanti.
            }
        }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) {
            try {
                dataStore.updateData { StoredSession() }
            } catch (e: Exception) {
                // Abaikan: kalau gagal dihapus, refresh berikutnya akan ditolak server.
            }
        }
    }
}
