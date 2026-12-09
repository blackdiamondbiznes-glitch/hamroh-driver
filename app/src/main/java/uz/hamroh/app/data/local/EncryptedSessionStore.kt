package uz.hamroh.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StoredSession(
  val accessToken: String,
  val refreshToken: String,
  val userId: String,
  val expiresAtEpochSec: Long,
)

class EncryptedSessionStore(context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val json = Json { ignoreUnknownKeys = true }

  fun saveSession(session: StoredSession) {
    val payload = json.encodeToString(session)
    val encrypted = encryptOrFallback(payload)
    prefs.edit { putString(KEY_SESSION, encrypted) }
  }

  fun loadSession(): StoredSession? {
    val raw = prefs.getString(KEY_SESSION, null) ?: return null
    val decrypted = decryptOrFallback(raw) ?: return null
    return runCatching { json.decodeFromString<StoredSession>(decrypted) }.getOrNull()
  }

  fun clearSession() {
    prefs.edit { remove(KEY_SESSION) }
  }

  private fun encryptOrFallback(plainText: String): String =
    runCatching {
      val key = getOrCreateKey() ?: return@runCatching "PLAIN:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
      val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
      val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
      "GCM:$ivB64:$dataB64"
    }.getOrElse {
      "PLAIN:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

  private fun decryptOrFallback(stored: String): String? =
    runCatching {
      when {
        stored.startsWith("GCM:") -> {
          val parts = stored.split(":", limit = 3)
          if (parts.size != 3) return null
          val iv = Base64.decode(parts[1], Base64.NO_WRAP)
          val data = Base64.decode(parts[2], Base64.NO_WRAP)
          val key = getOrCreateKey() ?: return null
          val cipher = Cipher.getInstance(TRANSFORMATION)
          cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
          String(cipher.doFinal(data), Charsets.UTF_8)
        }
        stored.startsWith("PLAIN:") -> {
          val raw = Base64.decode(stored.removePrefix("PLAIN:"), Base64.NO_WRAP)
          String(raw, Charsets.UTF_8)
        }
        else -> null
      }
    }.getOrNull()

  private fun getOrCreateKey(): SecretKey? =
    runCatching {
      val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
      val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
      if (existing != null) return existing
      val spec =
        KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setKeySize(256)
          .build()
      val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
      generator.init(spec)
      generator.generateKey()
    }.getOrNull()

  companion object {
    private const val PREFS_NAME = "hamroh_secure_session"
    private const val KEY_SESSION = "session_v1"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "hamroh_session_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
  }
}
