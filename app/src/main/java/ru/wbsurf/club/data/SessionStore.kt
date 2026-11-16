package ru.wbsurf.club.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.sessionStore by preferencesDataStore(name = "session")

/**
 * Токены входа. На диске лежат зашифрованными ключом из Android Keystore —
 * копия данных приложения без самого устройства их не раскроет.
 */
class SessionStore(private val context: Context) {
    private companion object {
        // Константа, а не поле: init ниже читает сессию до того, как поля класса
        // получили значения, и обычный val в этот момент ещё null
        const val KEY_ALIAS = "wbsurf_session"
    }

    private val keyRefresh = stringPreferencesKey("rt")
    private val keyAccess = stringPreferencesKey("at")

    @Volatile var accessToken: String? = null
        private set
    @Volatile var refreshToken: String? = null
        private set

    private val _loggedIn = MutableStateFlow(false)
    /** Есть ли действующая сессия — по нему приложение решает, показывать ли вход */
    val loggedIn: StateFlow<Boolean> = _loggedIn

    init {
        runBlocking {
            val prefs = context.sessionStore.data.first()
            refreshToken = prefs[keyRefresh]?.let(::decrypt)
            accessToken = prefs[keyAccess]?.let(::decrypt)
            _loggedIn.value = refreshToken != null
        }
    }

    suspend fun save(tokens: TokenPair) {
        accessToken = tokens.accessToken
        refreshToken = tokens.refreshToken
        context.sessionStore.edit {
            it[keyAccess] = encrypt(tokens.accessToken)
            it[keyRefresh] = encrypt(tokens.refreshToken)
        }
        _loggedIn.value = true
    }

    /** Синхронно — вызывается из Authenticator OkHttp, который сам в фоновом потоке */
    fun saveBlocking(tokens: TokenPair) = runBlocking { save(tokens) }

    suspend fun clear() {
        accessToken = null
        refreshToken = null
        context.sessionStore.edit { it.clear() }
        _loggedIn.value = false
    }

    fun clearBlocking() = runBlocking { clear() }

    // ─── Шифрование ──────────────────────────────────────────────────────────

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val out = cipher.iv + cipher.doFinal(plain.toByteArray())
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    /** Не расшифровалось (ключ сброшен вместе с блокировкой экрана и т. п.) — считаем, что сессии нет */
    private fun decrypt(stored: String): String? = try {
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, 12))
        String(cipher.doFinal(raw, 12, raw.size - 12))
    } catch (e: Exception) {
        android.util.Log.w("SessionStore", "не расшифровалось", e)
        null
    }
}
