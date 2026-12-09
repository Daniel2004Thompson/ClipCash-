package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.supabaseAuthStore: DataStore<Preferences> by preferencesDataStore(
    name = "clipcash_supabase_auth"
)

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String = "",
    val username: String = "",
    val nationality: String = "",
    val phoneNumber: String = ""
)

data class PendingAuthVerification(
    val stageName: String,
    val pendingEmail: String,
    val signUpUsesOtpFallback: Boolean = false
)

class SupabaseSessionStore(private val context: Context) {
    private val appContext = context.applicationContext
    private val fastPrefs by lazy {
        appContext.getSharedPreferences(FAST_BOOT_PREFS, Context.MODE_PRIVATE)
    }

    private val keyAccessToken = stringPreferencesKey("access_token")
    private val keyRefreshToken = stringPreferencesKey("refresh_token")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyEmail = stringPreferencesKey("email")
    private val keyFullName = stringPreferencesKey("full_name")
    private val keyUsername = stringPreferencesKey("username")
    private val keyNationality = stringPreferencesKey("nationality")
    private val keyPhoneNumber = stringPreferencesKey("phone_number")

    private val keyPendingStage = stringPreferencesKey("pending_auth_stage")
    private val keyPendingEmail = stringPreferencesKey("pending_auth_email")
    private val keyPendingOtpFallback = booleanPreferencesKey("pending_auth_otp_fallback")
    private val keyPendingSavedAtMs = longPreferencesKey("pending_auth_saved_at_ms")

    fun hasFastCachedSession(): Boolean = fastPrefs.getBoolean(KEY_FAST_SIGNED_IN, false)

    private fun setFastCachedSession(signedIn: Boolean) {
        if (fastPrefs.getBoolean(KEY_FAST_SIGNED_IN, !signedIn) != signedIn) {
            fastPrefs.edit().putBoolean(KEY_FAST_SIGNED_IN, signedIn).apply()
        }
    }

    val sessionFlow: Flow<SupabaseSession?> = context.supabaseAuthStore.data.map { prefs ->
        val token = prefs[keyAccessToken]
        val uid = prefs[keyUserId]
        if (token.isNullOrBlank() || uid.isNullOrBlank()) {
            setFastCachedSession(false)
            null
        } else {
            setFastCachedSession(true)
            SupabaseSession(
                accessToken = token,
                refreshToken = prefs[keyRefreshToken].orEmpty(),
                userId = uid,
                email = prefs[keyEmail].orEmpty(),
                fullName = prefs[keyFullName].orEmpty(),
                username = prefs[keyUsername].orEmpty(),
                nationality = prefs[keyNationality].orEmpty(),
                phoneNumber = prefs[keyPhoneNumber].orEmpty()
            )
        }
    }

    suspend fun getSession(): SupabaseSession? = sessionFlow.first()

    suspend fun saveSession(session: SupabaseSession) {
        setFastCachedSession(true)
        context.supabaseAuthStore.edit { prefs ->
            prefs[keyAccessToken] = session.accessToken
            prefs[keyRefreshToken] = session.refreshToken
            prefs[keyUserId] = session.userId
            prefs[keyEmail] = session.email
            prefs[keyFullName] = session.fullName
            prefs[keyUsername] = session.username
            prefs[keyNationality] = session.nationality
            prefs[keyPhoneNumber] = session.phoneNumber
            prefs.remove(keyPendingStage)
            prefs.remove(keyPendingEmail)
            prefs.remove(keyPendingOtpFallback)
            prefs.remove(keyPendingSavedAtMs)
        }
    }

    suspend fun savePendingVerification(
        stageName: String,
        pendingEmail: String,
        signUpUsesOtpFallback: Boolean
    ) {
        context.supabaseAuthStore.edit { prefs ->
            prefs[keyPendingStage] = stageName
            prefs[keyPendingEmail] = pendingEmail
            prefs[keyPendingOtpFallback] = signUpUsesOtpFallback
            prefs[keyPendingSavedAtMs] = System.currentTimeMillis()
        }
    }

    suspend fun getPendingVerification(): PendingAuthVerification? {
        val prefs = context.supabaseAuthStore.data.first()
        val stage = prefs[keyPendingStage].orEmpty()
        val email = prefs[keyPendingEmail].orEmpty()
        val savedAt = prefs[keyPendingSavedAtMs] ?: 0L
        if (stage.isBlank() || email.isBlank()) return null
        if (savedAt > 0L && System.currentTimeMillis() - savedAt > PENDING_AUTH_TTL_MS) {
            clearPendingVerification()
            return null
        }
        return PendingAuthVerification(
            stageName = stage,
            pendingEmail = email,
            signUpUsesOtpFallback = prefs[keyPendingOtpFallback] == true
        )
    }

    suspend fun clearPendingVerification() {
        context.supabaseAuthStore.edit { prefs ->
            prefs.remove(keyPendingStage)
            prefs.remove(keyPendingEmail)
            prefs.remove(keyPendingOtpFallback)
            prefs.remove(keyPendingSavedAtMs)
        }
    }

    suspend fun clearSession() {
        setFastCachedSession(false)
        context.supabaseAuthStore.edit { it.clear() }
    }

    private companion object {
        const val PENDING_AUTH_TTL_MS = 30 * 60_000L
        const val FAST_BOOT_PREFS = "clipcash_fast_boot"
        const val KEY_FAST_SIGNED_IN = "signed_in"
    }
}
