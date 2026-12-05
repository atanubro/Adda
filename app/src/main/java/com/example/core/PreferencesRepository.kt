package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.connectSphereDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "connectsphere_prefs"
)

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Pearl Light"),
    DARK("Midnight Dark"),
    AMOLED("Pure AMOLED")
}

enum class WallpaperStyle(val label: String) {
    DEFAULT("Clean Surface"),
    AURORA("Aurora Topographic"),
    DUSK("Botanical Dusk"),
    MINIMAL_GRID("Orbital Minimal")
}

enum class FontScaleOption(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.9f),
    NORMAL("Standard", 1.0f),
    LARGE("Large", 1.15f),
    ACCESSIBLE_XL("Extra Large (Accessible)", 1.3f)
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.AURORA,
    val fontScale: FontScaleOption = FontScaleOption.NORMAL,
    val aiConsentEnabled: Boolean = false,
    val preferredAiLanguage: String = "English",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val screenshotProtection: Boolean = false,
    val lowDataCalls: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val notificationsMuted: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val drafts: Map<String, String> = emptyMap()
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER = stringPreferencesKey("wallpaper_style")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val AI_CONSENT = booleanPreferencesKey("ai_consent_enabled")
        val AI_LANGUAGE = stringPreferencesKey("ai_language")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
        val LOW_DATA_CALLS = booleanPreferencesKey("low_data_calls")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val NOTIFICATIONS_MUTED = booleanPreferencesKey("notifications_muted")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.connectSphereDataStore.data.map { prefs ->
        val draftMap = mutableMapOf<String, String>()
        prefs.asMap().forEach { (key, value) ->
            if (key.name.startsWith("draft_") && value is String && value.isNotBlank()) {
                draftMap[key.name.removePrefix("draft_")] = value
            }
        }
        UserPreferences(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            wallpaperStyle = WallpaperStyle.entries.firstOrNull { it.name == prefs[Keys.WALLPAPER] } ?: WallpaperStyle.AURORA,
            fontScale = FontScaleOption.entries.firstOrNull { it.name == prefs[Keys.FONT_SCALE] } ?: FontScaleOption.NORMAL,
            aiConsentEnabled = prefs[Keys.AI_CONSENT] ?: false,
            preferredAiLanguage = prefs[Keys.AI_LANGUAGE] ?: "English",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            screenshotProtection = prefs[Keys.SCREENSHOT_PROTECTION] ?: false,
            lowDataCalls = prefs[Keys.LOW_DATA_CALLS] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true,
            notificationsMuted = prefs[Keys.NOTIFICATIONS_MUTED] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            drafts = draftMap
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.connectSphereDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWallpaperStyle(style: WallpaperStyle) {
        context.connectSphereDataStore.edit { it[Keys.WALLPAPER] = style.name }
    }

    suspend fun setFontScale(scale: FontScaleOption) {
        context.connectSphereDataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }

    suspend fun setAiConsent(enabled: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.AI_CONSENT] = enabled }
    }

    suspend fun setPreferredAiLanguage(language: String) {
        context.connectSphereDataStore.edit { it[Keys.AI_LANGUAGE] = language }
    }

    suspend fun setAppLock(enabled: Boolean, pinHash: String? = null) {
        context.connectSphereDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            if (pinHash != null) {
                prefs[Keys.APP_LOCK_PIN_HASH] = pinHash
            }
        }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.SCREENSHOT_PROTECTION] = enabled }
    }

    suspend fun setLowDataCalls(enabled: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.LOW_DATA_CALLS] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setNotificationsMuted(muted: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.NOTIFICATIONS_MUTED] = muted }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.connectSphereDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun saveDraft(conversationId: String, text: String) {
        val key = stringPreferencesKey("draft_$conversationId")
        context.connectSphereDataStore.edit { prefs ->
            if (text.isBlank()) prefs.remove(key) else prefs[key] = text
        }
    }

    suspend fun clearAllLocalCache() {
        context.cacheDir.listFiles()?.forEach { file ->
            try { file.deleteRecursively() } catch (_: Exception) {}
        }
    }
}
