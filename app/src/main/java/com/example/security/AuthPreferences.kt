package com.example.security

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "private_vault_prefs")

enum class AutoLockOption(val timeoutMillis: Long) {
  IMMEDIATE(0L),
  SECONDS_30(30_000L),
  MINUTE_1(60_000L),
  MINUTES_5(300_000L),
  MANUAL(-1L),
}

data class VaultSettingsState(
  val isInitialized: Boolean = false,
  val fingerprintEnabled: Boolean = false,
  val autoLockOption: AutoLockOption = AutoLockOption.IMMEDIATE,
  val language: AppLanguage = AppLanguage.ENGLISH,
)

class AuthPreferences(private val context: Context) {

  private val dataStore = context.vaultPrefsDataStore
  private val secureRandom = SecureRandom()

  val settingsFlow: Flow<VaultSettingsState> =
    dataStore.data.map { prefs ->
      val langCode = prefs[KEY_LANGUAGE] ?: AppLanguage.ENGLISH.code
      val lockName = prefs[KEY_AUTO_LOCK] ?: AutoLockOption.IMMEDIATE.name
      VaultSettingsState(
        isInitialized = prefs[KEY_IS_INITIALIZED] ?: false,
        fingerprintEnabled = prefs[KEY_FINGERPRINT_ENABLED] ?: false,
        autoLockOption =
          runCatching { AutoLockOption.valueOf(lockName) }.getOrDefault(AutoLockOption.IMMEDIATE),
        language = if (langCode == AppLanguage.GUJARATI.code) AppLanguage.GUJARATI else AppLanguage.ENGLISH,
      )
    }

  suspend fun initializeVaultCredentials(
    password: String,
    pin: String,
    fingerprintEnabled: Boolean,
  ): String {
    val recoveryKey = generateRecoveryKey()
    val pwdSalt = randomSaltBase64()
    val pinSalt = randomSaltBase64()
    val recSalt = randomSaltBase64()

    val pwdHash = hashSecret(password, pwdSalt)
    val pinHash = hashSecret(pin, pinSalt)
    val recHash = hashSecret(normalizeRecoveryKey(recoveryKey), recSalt)

    dataStore.edit { prefs ->
      prefs[KEY_IS_INITIALIZED] = true
      prefs[KEY_PWD_HASH] = pwdHash
      prefs[KEY_PWD_SALT] = pwdSalt
      prefs[KEY_PIN_HASH] = pinHash
      prefs[KEY_PIN_SALT] = pinSalt
      prefs[KEY_RECOVERY_HASH] = recHash
      prefs[KEY_RECOVERY_SALT] = recSalt
      prefs[KEY_FINGERPRINT_ENABLED] = fingerprintEnabled
    }
    return recoveryKey
  }

  suspend fun verifyPassword(password: String): Boolean {
    val prefs = dataStore.data.first()
    val hash = prefs[KEY_PWD_HASH] ?: return false
    val salt = prefs[KEY_PWD_SALT] ?: return false
    return verifySecret(password, salt, hash)
  }

  suspend fun verifyPin(pin: String): Boolean {
    val prefs = dataStore.data.first()
    val hash = prefs[KEY_PIN_HASH] ?: return false
    val salt = prefs[KEY_PIN_SALT] ?: return false
    return verifySecret(pin, salt, hash)
  }

  suspend fun verifyRecoveryKey(rawInput: String): Boolean {
    val prefs = dataStore.data.first()
    val hash = prefs[KEY_RECOVERY_HASH] ?: return false
    val salt = prefs[KEY_RECOVERY_SALT] ?: return false
    return verifySecret(normalizeRecoveryKey(rawInput), salt, hash)
  }

  suspend fun updateCredentials(newPassword: String, newPin: String) {
    val pwdSalt = randomSaltBase64()
    val pinSalt = randomSaltBase64()
    val pwdHash = hashSecret(newPassword, pwdSalt)
    val pinHash = hashSecret(newPin, pinSalt)
    dataStore.edit { prefs ->
      prefs[KEY_PWD_HASH] = pwdHash
      prefs[KEY_PWD_SALT] = pwdSalt
      prefs[KEY_PIN_HASH] = pinHash
      prefs[KEY_PIN_SALT] = pinSalt
    }
  }

  suspend fun regenerateRecoveryKey(): String {
    val recoveryKey = generateRecoveryKey()
    val recSalt = randomSaltBase64()
    val recHash = hashSecret(normalizeRecoveryKey(recoveryKey), recSalt)
    dataStore.edit { prefs ->
      prefs[KEY_RECOVERY_HASH] = recHash
      prefs[KEY_RECOVERY_SALT] = recSalt
    }
    return recoveryKey
  }

  suspend fun setFingerprintEnabled(enabled: Boolean) {
    dataStore.edit { it[KEY_FINGERPRINT_ENABLED] = enabled }
  }

  suspend fun setAutoLockOption(option: AutoLockOption) {
    dataStore.edit { it[KEY_AUTO_LOCK] = option.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    dataStore.edit { it[KEY_LANGUAGE] = language.code }
  }

  fun generateRecoveryKey(): String {
    val chars = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    val groups =
      List(4) {
        buildString {
          repeat(4) {
            append(chars[secureRandom.nextInt(chars.length)])
          }
        }
      }
    return groups.joinToString("-")
  }

  private fun normalizeRecoveryKey(input: String): String =
    input.trim().uppercase().replace("-", "").replace(" ", "")

  private fun randomSaltBase64(): String {
    val salt = ByteArray(16)
    secureRandom.nextBytes(salt)
    return Base64.encodeToString(salt, Base64.NO_WRAP)
  }

  fun hashSecret(secret: String, saltBase64: String): String {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
    val derived = factory.generateSecret(spec).encoded
    return Base64.encodeToString(derived, Base64.NO_WRAP)
  }

  fun verifySecret(secret: String, saltBase64: String, expectedHashBase64: String): Boolean {
    val actual = Base64.decode(hashSecret(secret, saltBase64), Base64.NO_WRAP)
    val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
    return MessageDigest.isEqual(actual, expected)
  }

  companion object {
    private const val PBKDF2_ITERATIONS = 120_000
    private val KEY_IS_INITIALIZED = booleanPreferencesKey("is_initialized")
    private val KEY_PWD_HASH = stringPreferencesKey("pwd_hash")
    private val KEY_PWD_SALT = stringPreferencesKey("pwd_salt")
    private val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
    private val KEY_PIN_SALT = stringPreferencesKey("pin_salt")
    private val KEY_RECOVERY_HASH = stringPreferencesKey("recovery_hash")
    private val KEY_RECOVERY_SALT = stringPreferencesKey("recovery_salt")
    private val KEY_FINGERPRINT_ENABLED = booleanPreferencesKey("fingerprint_enabled")
    private val KEY_AUTO_LOCK = stringPreferencesKey("auto_lock")
    private val KEY_LANGUAGE = stringPreferencesKey("language")
  }
}
