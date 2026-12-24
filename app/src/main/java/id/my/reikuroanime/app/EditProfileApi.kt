package id.my.reikuroanime.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val EDIT_PROFILE_URL = "https://api.reikuroanime.my.id"
private const val PHOTO_SIZE = 512
private const val PHOTO_MAX_BYTES = 307200

@Serializable
data class EditProfile(
    val email: String = "",
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val username: String? = null,
    val usernameNextChangeAt: String? = null,
    val bio: String? = null,
    val hideOnline: Boolean = false,
)

@Serializable
data class EditProfileEnvelope(
    val status: String = "",
    val profile: EditProfile = EditProfile(),
)

// Field null tidak dikirim. Teks kosong berarti dikosongkan.
@Serializable
data class EditProfilePatch(
    val displayName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val hideOnline: Boolean? = null,
)

@Serializable
data class EditProfileError(
    val status: String = "",
    val message: String = "",
)

object EditProfileApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun read(response: HttpResponse): EditProfile {
        val code = response.status.value
        if (code in 200..299) return response.body<EditProfileEnvelope>().profile
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        val serverMessage = try {
            response.body<EditProfileError>().message
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ""
        }
        throw ApiException(serverMessage.ifBlank { "Gagal memproses (kode $code)." }, code)
    }

    suspend fun get(accessToken: String): EditProfile {
        val response = client.get("$EDIT_PROFILE_URL/me/profile") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        return read(response)
    }

    suspend fun save(accessToken: String, changes: EditProfilePatch): EditProfile {
        val response = client.patch("$EDIT_PROFILE_URL/me/profile") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(changes)
        }
        return read(response)
    }

    suspend fun uploadAvatar(accessToken: String, jpeg: ByteArray): EditProfile {
        val response = client.put("$EDIT_PROFILE_URL/me/avatar") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Image.JPEG)
            setBody(jpeg)
        }
        return read(response)
    }

    // Potong tengah jadi persegi, kecilkan ke 512x512, simpan JPEG maks 300 KB.
    suspend fun shrinkPhoto(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val shortSide = minOf(bounds.outWidth, bounds.outHeight)
            if (shortSide <= 0) return@withContext null

            var sample = 1
            while (shortSide / (sample * 2) >= PHOTO_SIZE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val source = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return@withContext null

            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
                } ?: 1
            } catch (e: Exception) {
                1
            }
            val matrix = Matrix()
            when (orientation) {
                2 -> matrix.postScale(-1f, 1f)
                3 -> matrix.postRotate(180f)
                4 -> matrix.postScale(1f, -1f)
                5 -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
                6 -> matrix.postRotate(90f)
                7 -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
                8 -> matrix.postRotate(270f)
            }

            val side = minOf(source.width, source.height)
            val square = Bitmap.createBitmap(
                source,
                (source.width - side) / 2,
                (source.height - side) / 2,
                side,
                side,
                matrix,
                true
            )
            val result = Bitmap.createBitmap(PHOTO_SIZE, PHOTO_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawBitmap(square, null, Rect(0, 0, PHOTO_SIZE, PHOTO_SIZE), Paint(Paint.FILTER_BITMAP_FLAG))

            var quality = 90
            var bytes: ByteArray
            do {
                val output = ByteArrayOutputStream()
                result.compress(Bitmap.CompressFormat.JPEG, quality, output)
                bytes = output.toByteArray()
                quality -= 10
            } while (bytes.size > PHOTO_MAX_BYTES && quality >= 40)
            if (bytes.size <= PHOTO_MAX_BYTES) bytes else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
