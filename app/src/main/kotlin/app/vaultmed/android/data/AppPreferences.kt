package app.vaultmed.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "vaultmed_prefs")

data class UserPrefs(
    val darkTheme: Boolean? = null,
    val largeText: Boolean = false,
    val frontendMode: FrontendMode = FrontendMode.DEFAULT,
    val biometricLockEnabled: Boolean = false,
    val medRemindersEnabled: Boolean = false,
    val blockScreenshots: Boolean = false,
    val hideWidgetDetails: Boolean = false,
    val dynamicColor: Boolean = false,
    val lastUpdateCheckMs: Long = 0L,
    val dismissedUpdateVersionCode: Int = 0,
    val hasSeenIntro: Boolean = false,
    val hasSeenOrientation: Boolean = false,
    val pendingSignupName: String = "",
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val FRONTEND_MODE = stringPreferencesKey("frontend_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val MED_REMINDERS = booleanPreferencesKey("med_reminders_enabled")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val HIDE_WIDGET_DETAILS = booleanPreferencesKey("hide_widget_details")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val DISMISSED_UPDATE_CODE = intPreferencesKey("dismissed_update_code")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
        val HAS_SEEN_ORIENTATION = booleanPreferencesKey("has_seen_orientation")
        val PENDING_SIGNUP_NAME = stringPreferencesKey("pending_signup_name")
    }

    val prefsFlow: Flow<UserPrefs> = context.vaultPrefsDataStore.data.map { prefs ->
        UserPrefs(
            darkTheme = prefs[Keys.DARK_THEME],
            largeText = prefs[Keys.LARGE_TEXT] ?: false,
            frontendMode = FrontendMode.fromKey(prefs[Keys.FRONTEND_MODE]),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            medRemindersEnabled = prefs[Keys.MED_REMINDERS] ?: false,
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            hideWidgetDetails = prefs[Keys.HIDE_WIDGET_DETAILS] ?: false,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            dismissedUpdateVersionCode = prefs[Keys.DISMISSED_UPDATE_CODE] ?: 0,
            hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: false,
            hasSeenOrientation = prefs[Keys.HAS_SEEN_ORIENTATION] ?: false,
            pendingSignupName = prefs[Keys.PENDING_SIGNUP_NAME] ?: "",
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLargeText(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.LARGE_TEXT] = enabled }
    }

    suspend fun setFrontendMode(mode: FrontendMode) {
        context.vaultPrefsDataStore.edit { it[Keys.FRONTEND_MODE] = mode.key }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setMedReminders(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.MED_REMINDERS] = enabled }
    }

    suspend fun setBlockScreenshots(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = enabled }
    }

    suspend fun setHideWidgetDetails(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.HIDE_WIDGET_DETAILS] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setLastUpdateCheckMs(epochMs: Long) {
        context.vaultPrefsDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = epochMs }
    }

    suspend fun setDismissedUpdateVersionCode(versionCode: Int) {
        context.vaultPrefsDataStore.edit { it[Keys.DISMISSED_UPDATE_CODE] = versionCode }
    }

    suspend fun setHasSeenIntro(seen: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.HAS_SEEN_INTRO] = seen }
    }

    suspend fun setHasSeenOrientation(seen: Boolean) {
        context.vaultPrefsDataStore.edit { it[Keys.HAS_SEEN_ORIENTATION] = seen }
    }

    suspend fun setPendingSignupName(name: String) {
        context.vaultPrefsDataStore.edit { it[Keys.PENDING_SIGNUP_NAME] = name.trim() }
    }
}
