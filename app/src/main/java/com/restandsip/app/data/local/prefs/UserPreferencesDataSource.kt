package com.restandsip.app.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.restandsip.app.domain.model.AppLanguage
import com.restandsip.app.domain.model.AppSettings
import com.restandsip.app.domain.model.ScreenBreakPresets
import com.restandsip.app.domain.model.ThemeMode
import com.restandsip.app.domain.model.UserProfile
import com.restandsip.app.domain.model.WaterPresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rest_and_sip_preferences"
)

class UserPreferencesDataSource(private val context: Context) {

    private object Keys {
        val SCREEN_BREAK_ENABLED = booleanPreferencesKey("screen_break_enabled")
        val SCREEN_BREAK_INTERVAL_MIN = intPreferencesKey("screen_break_interval_min")

        val WATER_REMINDER_ENABLED = booleanPreferencesKey("water_reminder_enabled")
        val WATER_DAILY_TARGET_ML = intPreferencesKey("water_daily_target_ml")
        val WATER_REMINDER_INTERVAL_MIN = intPreferencesKey("water_reminder_interval_min")
        val WATER_CUP_SIZE_ML = intPreferencesKey("water_cup_size_ml")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")

        val PROFILE_UID = stringPreferencesKey("profile_uid")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_SIGNED_IN = booleanPreferencesKey("profile_signed_in")
        val PROFILE_CLOUD_BACKED = booleanPreferencesKey("profile_cloud_backed")
        val PROFILE_AGE = intPreferencesKey("profile_age")
        val PROFILE_WEIGHT_KG = intPreferencesKey("profile_weight_kg")
        val PROFILE_COMPLETED = booleanPreferencesKey("profile_completed")

        val LAST_SYNCED_EPOCH_MS = longPreferencesKey("last_synced_epoch_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun setScreenBreakEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SCREEN_BREAK_ENABLED] = enabled }
    }

    suspend fun setScreenBreakIntervalMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit { it[Keys.SCREEN_BREAK_INTERVAL_MIN] = minutes }
    }

    suspend fun setWaterReminderEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.WATER_REMINDER_ENABLED] = enabled }
    }

    suspend fun setWaterDailyTargetMl(targetMl: Int) {
        context.userPreferencesDataStore.edit { it[Keys.WATER_DAILY_TARGET_ML] = targetMl }
    }

    suspend fun setWaterReminderIntervalMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit { it[Keys.WATER_REMINDER_INTERVAL_MIN] = minutes }
    }

    suspend fun setWaterCupSizeMl(cupSizeMl: Int) {
        context.userPreferencesDataStore.edit { it[Keys.WATER_CUP_SIZE_ML] = cupSizeMl }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = themeMode.storageValue }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.userPreferencesDataStore.edit { it[Keys.LANGUAGE_TAG] = language.languageTag }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.userPreferencesDataStore.edit { prefs ->
            profile.uid?.let { prefs[Keys.PROFILE_UID] = it } ?: prefs.remove(Keys.PROFILE_UID)
            profile.displayName?.let { prefs[Keys.PROFILE_NAME] = it } ?: prefs.remove(Keys.PROFILE_NAME)
            profile.email?.let { prefs[Keys.PROFILE_EMAIL] = it } ?: prefs.remove(Keys.PROFILE_EMAIL)
            prefs[Keys.PROFILE_SIGNED_IN] = profile.isSignedIn
            prefs[Keys.PROFILE_CLOUD_BACKED] = profile.isCloudBacked
            profile.age?.let { prefs[Keys.PROFILE_AGE] = it } ?: prefs.remove(Keys.PROFILE_AGE)
            profile.weightKg?.let { prefs[Keys.PROFILE_WEIGHT_KG] = it } ?: prefs.remove(Keys.PROFILE_WEIGHT_KG)
            prefs[Keys.PROFILE_COMPLETED] = profile.profileCompleted
        }
    }

    suspend fun clearUserProfile() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.PROFILE_UID)
            prefs.remove(Keys.PROFILE_NAME)
            prefs.remove(Keys.PROFILE_EMAIL)
            prefs[Keys.PROFILE_SIGNED_IN] = false
            prefs[Keys.PROFILE_CLOUD_BACKED] = false
            prefs.remove(Keys.PROFILE_AGE)
            prefs.remove(Keys.PROFILE_WEIGHT_KG)
            prefs[Keys.PROFILE_COMPLETED] = false
        }
    }

    suspend fun setLastSyncedEpochMs(epochMs: Long) {
        context.userPreferencesDataStore.edit { it[Keys.LAST_SYNCED_EPOCH_MS] = epochMs }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val profile = UserProfile(
            uid = this[Keys.PROFILE_UID],
            displayName = this[Keys.PROFILE_NAME],
            email = this[Keys.PROFILE_EMAIL],
            isSignedIn = this[Keys.PROFILE_SIGNED_IN] ?: false,
            isCloudBacked = this[Keys.PROFILE_CLOUD_BACKED] ?: false,
            age = this[Keys.PROFILE_AGE],
            weightKg = this[Keys.PROFILE_WEIGHT_KG],
            profileCompleted = this[Keys.PROFILE_COMPLETED] ?: false
        )

        return AppSettings(
            screenBreakEnabled = this[Keys.SCREEN_BREAK_ENABLED] ?: false,
            screenBreakIntervalMinutes = this[Keys.SCREEN_BREAK_INTERVAL_MIN]
                ?: ScreenBreakPresets.DEFAULT_INTERVAL_MINUTES,
            waterReminderEnabled = this[Keys.WATER_REMINDER_ENABLED] ?: false,
            waterDailyTargetMl = this[Keys.WATER_DAILY_TARGET_ML]
                ?: WaterPresets.DEFAULT_TARGET_ML,
            waterReminderIntervalMinutes = this[Keys.WATER_REMINDER_INTERVAL_MIN]
                ?: WaterPresets.DEFAULT_INTERVAL_MINUTES,
            waterCupSizeMl = this[Keys.WATER_CUP_SIZE_ML]
                ?: WaterPresets.DEFAULT_CUP_SIZE_ML,
            themeMode = ThemeMode.fromStorage(this[Keys.THEME_MODE]),
            language = AppLanguage.fromTag(this[Keys.LANGUAGE_TAG]),
            userProfile = profile,
            lastSyncedEpochMs = this[Keys.LAST_SYNCED_EPOCH_MS]
        )
    }
}
