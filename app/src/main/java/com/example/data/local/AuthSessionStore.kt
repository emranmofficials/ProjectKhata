package com.example.data.local

import android.content.Context

/**
 * Persists active authenticated account ID and display preferences (PRD CT-M10)
 * in private SharedPreferences. Never stores passwords or credential hashes.
 */
class AuthSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getSavedAccountId(): String? = prefs.getString(KEY_ACCOUNT_ID, null)

    fun saveAccountId(accountId: String) {
        prefs.edit().putString(KEY_ACCOUNT_ID, accountId).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_ACCOUNT_ID).apply()
    }

    fun isEnglishLanguage(): Boolean = prefs.getBoolean(KEY_ENGLISH_LANG, false)
    fun saveEnglishLanguage(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENGLISH_LANG, enabled).apply()
    }

    fun isEnglishNumerals(): Boolean = prefs.getBoolean(KEY_ENGLISH_NUMS, false)
    fun saveEnglishNumerals(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENGLISH_NUMS, enabled).apply()
    }

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)
    fun saveDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "project_khata_auth_session"
        private const val KEY_ACCOUNT_ID = "active_account_id"
        private const val KEY_ENGLISH_LANG = "pref_english_lang"
        private const val KEY_ENGLISH_NUMS = "pref_english_nums"
        private const val KEY_DARK_MODE = "pref_dark_mode"
    }
}
