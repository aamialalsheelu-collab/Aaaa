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
import kotlinx.coroutines.flow.map

private val Context.veloraDataStore: DataStore<Preferences> by preferencesDataStore(name = "velora_prefs")

data class UserSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val deepObsidianTheme: Boolean = true,
    val confirmMaxPlay: Boolean = true,
    val defaultPlayAmount: Long = 100L,
    val rememberEmailEnabled: Boolean = true,
    val rememberedEmail: String = "",
    val localAvatarPath: String = "",
    val notifyAnnouncements: Boolean = true,
    val notifySecurity: Boolean = true,
    val notifyRewards: Boolean = true
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val DEEP_OBSIDIAN = booleanPreferencesKey("deep_obsidian_theme")
        val CONFIRM_MAX = booleanPreferencesKey("confirm_max_play")
        val DEFAULT_PLAY = longPreferencesKey("default_play_amount")
        val REMEMBER_EMAIL = booleanPreferencesKey("remember_email_enabled")
        val REMEMBERED_EMAIL = stringPreferencesKey("remembered_email")
        val LOCAL_AVATAR_PATH = stringPreferencesKey("local_avatar_path")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
        val NOTIFY_SECURITY = booleanPreferencesKey("notify_security")
        val NOTIFY_REWARDS = booleanPreferencesKey("notify_rewards")
    }

    val settings: Flow<UserSettings> = context.veloraDataStore.data.map { prefs ->
        UserSettings(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            deepObsidianTheme = prefs[Keys.DEEP_OBSIDIAN] ?: true,
            confirmMaxPlay = prefs[Keys.CONFIRM_MAX] ?: true,
            defaultPlayAmount = prefs[Keys.DEFAULT_PLAY] ?: 100L,
            rememberEmailEnabled = prefs[Keys.REMEMBER_EMAIL] ?: true,
            rememberedEmail = prefs[Keys.REMEMBERED_EMAIL] ?: "",
            localAvatarPath = prefs[Keys.LOCAL_AVATAR_PATH] ?: "",
            notifyAnnouncements = prefs[Keys.NOTIFY_ANNOUNCEMENTS] ?: true,
            notifySecurity = prefs[Keys.NOTIFY_SECURITY] ?: true,
            notifyRewards = prefs[Keys.NOTIFY_REWARDS] ?: true
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setDeepObsidianTheme(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.DEEP_OBSIDIAN] = enabled }
    }

    suspend fun setConfirmMaxPlay(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.CONFIRM_MAX] = enabled }
    }

    suspend fun setDefaultPlayAmount(amount: Long) {
        context.veloraDataStore.edit { it[Keys.DEFAULT_PLAY] = amount.coerceIn(10L, 5000L) }
    }

    suspend fun setRememberedEmail(enabled: Boolean, email: String) {
        context.veloraDataStore.edit {
            it[Keys.REMEMBER_EMAIL] = enabled
            it[Keys.REMEMBERED_EMAIL] = if (enabled) email.trim().take(120) else ""
        }
    }

    suspend fun setLocalAvatarPath(path: String) {
        context.veloraDataStore.edit { it[Keys.LOCAL_AVATAR_PATH] = path.take(400) }
    }

    suspend fun setNotifyAnnouncements(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.NOTIFY_ANNOUNCEMENTS] = enabled }
    }

    suspend fun setNotifySecurity(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.NOTIFY_SECURITY] = enabled }
    }

    suspend fun setNotifyRewards(enabled: Boolean) {
        context.veloraDataStore.edit { it[Keys.NOTIFY_REWARDS] = enabled }
    }

    suspend fun applyRemote(remote: UserSettings) {
        context.veloraDataStore.edit {
            it[Keys.SOUND] = remote.soundEnabled
            it[Keys.HAPTICS] = remote.hapticsEnabled
            it[Keys.ANIMATIONS] = remote.animationsEnabled
            it[Keys.DEEP_OBSIDIAN] = remote.deepObsidianTheme
            it[Keys.DEFAULT_PLAY] = remote.defaultPlayAmount.coerceIn(10L, 5000L)
        }
    }
}
