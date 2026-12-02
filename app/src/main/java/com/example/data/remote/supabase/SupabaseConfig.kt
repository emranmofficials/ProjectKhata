package com.example.data.remote.supabase

import android.content.Context
import com.example.BuildConfig

data class SupabaseConfig(
    val url: String,
    val anonKey: String,
    val isFromRuntimeOverride: Boolean
) {
    val normalizedUrl: String
        get() = url.trim().trimEnd('/')

    fun isConfigured(): Boolean {
        val cleanUrl = normalizedUrl
        val cleanKey = anonKey.trim()
        return (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) &&
            !cleanUrl.contains("YOUR_SUPABASE_URL", ignoreCase = true) &&
            cleanUrl.length > 10 &&
            cleanKey.isNotEmpty() &&
            !cleanKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)
    }

    fun maskedAnonKey(): String {
        val clean = anonKey.trim()
        return when {
            clean.isEmpty() -> ""
            clean.length <= 12 -> "••••"
            else -> "${clean.take(6)}••••${clean.takeLast(4)}"
        }
    }
}

interface SupabaseConfigProvider {
    fun getConfig(): SupabaseConfig
    fun saveRuntimeConfig(url: String, anonKey: String)
    fun clearRuntimeConfig()
    fun saveAuthSession(accessToken: String, refreshToken: String, userId: String, email: String)
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun getSupabaseUserId(): String?
    fun getSupabaseUserEmail(): String?
    fun getRemoteOrganizationId(): String?
    fun saveRemoteOrganizationId(orgId: String)
    fun clearAuthSession()
    fun getLastSyncedAt(): Long?
    fun markSyncSuccess(timestamp: Long = System.currentTimeMillis())
    fun markPendingChanges()
    fun hasPendingChanges(): Boolean
    fun saveLastSyncError(error: String?)
    fun getLastSyncError(): String?
}

/**
 * Stores Supabase runtime configuration overrides, active Supabase Auth JWT session tokens,
 * and offline-first sync metadata in private SharedPreferences.
 */
class SupabaseConfigStore(context: Context) : SupabaseConfigProvider {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getConfig(): SupabaseConfig {
        val runtimeUrl = prefs.getString(KEY_RUNTIME_URL, "").orEmpty().trim()
        val runtimeKey = prefs.getString(KEY_RUNTIME_ANON_KEY, "").orEmpty().trim()
        val buildUrl = BuildConfig.SUPABASE_URL.trim().takeUnless {
            it.equals("YOUR_SUPABASE_URL", ignoreCase = true)
        }.orEmpty()
        val buildKey = BuildConfig.SUPABASE_ANON_KEY.trim().takeUnless {
            it.equals("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)
        }.orEmpty()

        val hasOverride = runtimeUrl.isNotEmpty() && runtimeKey.isNotEmpty()
        return SupabaseConfig(
            url = if (hasOverride) runtimeUrl else buildUrl,
            anonKey = if (hasOverride) runtimeKey else buildKey,
            isFromRuntimeOverride = hasOverride
        )
    }

    override fun saveRuntimeConfig(url: String, anonKey: String) {
        prefs.edit()
            .putString(KEY_RUNTIME_URL, url.trim().trimEnd('/'))
            .putString(KEY_RUNTIME_ANON_KEY, anonKey.trim())
            .apply()
    }

    override fun clearRuntimeConfig() {
        prefs.edit()
            .remove(KEY_RUNTIME_URL)
            .remove(KEY_RUNTIME_ANON_KEY)
            .apply()
    }

    override fun saveAuthSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        email: String
    ) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email)
            .apply()
    }

    override fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)?.takeIf { it.isNotBlank() }
    override fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }
    override fun getSupabaseUserId(): String? = prefs.getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() }
    override fun getSupabaseUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)?.takeIf { it.isNotBlank() }

    /**
     * Deterministic remote organization ID scoped to the authenticated Supabase user
     * so multiple contractors can share the same Supabase project with strict RLS isolation.
     */
    override fun getRemoteOrganizationId(): String? {
        val explicit = prefs.getString(KEY_REMOTE_ORG_ID, null)?.takeIf { it.isNotBlank() }
        if (explicit != null) return explicit
        val uid = getSupabaseUserId() ?: return null
        return "org_$uid"
    }

    override fun saveRemoteOrganizationId(orgId: String) {
        prefs.edit().putString(KEY_REMOTE_ORG_ID, orgId).apply()
    }

    override fun clearAuthSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_REMOTE_ORG_ID)
            .apply()
    }

    override fun getLastSyncedAt(): Long? {
        val value = prefs.getLong(KEY_LAST_SYNCED_AT, 0L)
        return if (value > 0L) value else null
    }

    override fun markSyncSuccess(timestamp: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SYNCED_AT, timestamp)
            .putBoolean(KEY_HAS_PENDING_CHANGES, false)
            .remove(KEY_LAST_SYNC_ERROR)
            .apply()
    }

    override fun markPendingChanges() {
        prefs.edit().putBoolean(KEY_HAS_PENDING_CHANGES, true).apply()
    }

    override fun hasPendingChanges(): Boolean = prefs.getBoolean(KEY_HAS_PENDING_CHANGES, false)

    override fun saveLastSyncError(error: String?) {
        prefs.edit().apply {
            if (error.isNullOrBlank()) remove(KEY_LAST_SYNC_ERROR)
            else putString(KEY_LAST_SYNC_ERROR, error)
        }.apply()
    }

    override fun getLastSyncError(): String? = prefs.getString(KEY_LAST_SYNC_ERROR, null)

    companion object {
        private const val PREFS_NAME = "project_khata_supabase_store"
        private const val KEY_RUNTIME_URL = "supabase_runtime_url"
        private const val KEY_RUNTIME_ANON_KEY = "supabase_runtime_anon_key"
        private const val KEY_ACCESS_TOKEN = "supabase_access_token"
        private const val KEY_REFRESH_TOKEN = "supabase_refresh_token"
        private const val KEY_USER_ID = "supabase_user_id"
        private const val KEY_USER_EMAIL = "supabase_user_email"
        private const val KEY_REMOTE_ORG_ID = "supabase_remote_org_id"
        private const val KEY_LAST_SYNCED_AT = "supabase_last_synced_at"
        private const val KEY_HAS_PENDING_CHANGES = "supabase_pending_changes"
        private const val KEY_LAST_SYNC_ERROR = "supabase_last_sync_error"
    }
}
