package com.example.data.security

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "fintrack_session")

object PasswordSecurity {
  private const val ITERATIONS = 65536
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16

  fun generateSalt(): String {
    val salt = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(salt)
    return Base64.encodeToString(salt, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, saltBase64: String): String {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val hash = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return Base64.encodeToString(hash, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
    val computed = Base64.decode(hashPassword(password, saltBase64), Base64.NO_WRAP)
    val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
    return MessageDigest.isEqual(computed, expected)
  }
}

class SessionManager(private val context: Context) {

  private object Keys {
    val SESSION_TOKEN = stringPreferencesKey("session_token")
    val USER_ID = longPreferencesKey("session_user_id")
    val SESSION_SECRET = stringPreferencesKey("session_hmac_secret")
    val DARK_THEME_PREF = stringPreferencesKey("theme_mode")
  }

  private suspend fun getOrCreateSigningSecret(): String {
    val prefs = context.sessionDataStore.data.first()
    val existing = prefs[Keys.SESSION_SECRET]
    if (!existing.isNullOrBlank()) return existing
    val randomBytes = ByteArray(32)
    SecureRandom().nextBytes(randomBytes)
    val generated = Base64.encodeToString(randomBytes, Base64.NO_WRAP)
    context.sessionDataStore.edit { it[Keys.SESSION_SECRET] = generated }
    return generated
  }

  private fun signPayload(payload: String, secretBase64: String): String {
    val keyBytes = Base64.decode(secretBase64, Base64.NO_WRAP)
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
    val sig = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(sig, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  suspend fun createSession(userId: Long, ttlDays: Long = 30L): String {
    val secret = getOrCreateSigningSecret()
    val issuedAt = System.currentTimeMillis()
    val expiresAt = issuedAt + ttlDays * 24L * 60L * 60L * 1000L
    val payload = "$userId.$issuedAt.$expiresAt"
    val signature = signPayload(payload, secret)
    val token = "$payload.$signature"
    context.sessionDataStore.edit { prefs ->
      prefs[Keys.SESSION_TOKEN] = token
      prefs[Keys.USER_ID] = userId
    }
    return token
  }

  suspend fun validateActiveUserId(): Long? {
    val prefs = context.sessionDataStore.data.first()
    val token = prefs[Keys.SESSION_TOKEN] ?: return null
    val secret = prefs[Keys.SESSION_SECRET] ?: return null
    val parts = token.split(".")
    if (parts.size != 4) return null
    val userId = parts[0].toLongOrNull() ?: return null
    val expiresAt = parts[2].toLongOrNull() ?: return null
    if (System.currentTimeMillis() > expiresAt) {
      clearSession()
      return null
    }
    val payload = "${parts[0]}.${parts[1]}.${parts[2]}"
    val expectedSig = signPayload(payload, secret)
    if (!MessageDigest.isEqual(parts[3].toByteArray(), expectedSig.toByteArray())) {
      clearSession()
      return null
    }
    return userId
  }

  fun observeSessionUserId(): Flow<Long?> =
    context.sessionDataStore.data.map { prefs ->
      val token = prefs[Keys.SESSION_TOKEN]
      val uid = prefs[Keys.USER_ID]
      if (token.isNullOrBlank() || uid == null) null else uid
    }

  suspend fun clearSession() {
    context.sessionDataStore.edit { prefs ->
      prefs.remove(Keys.SESSION_TOKEN)
      prefs.remove(Keys.USER_ID)
    }
  }
}
