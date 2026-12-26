package com.restandsip.app.domain.model

enum class ThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class AppLanguage(val languageTag: String) {
    ENGLISH("en"),
    BANGLA("bn");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            if (tag != null && tag.startsWith("bn")) BANGLA else ENGLISH
    }
}

/**
 * Available preset intervals for continuous screen-on eye breaks.
 */
object ScreenBreakPresets {
    val INTERVAL_MINUTES = listOf(30, 60)
    const val DEFAULT_INTERVAL_MINUTES = 30
}

/**
 * Available preset options for daily water target, reminder interval, and cup size.
 */
object WaterPresets {
    val TARGET_ML_OPTIONS = listOf(3000, 3500, 4000, 4500, 5000)
    val INTERVAL_MINUTES_OPTIONS = listOf(30, 60, 120)
    val CUP_SIZE_ML_OPTIONS = listOf(200, 250, 300, 500)

    const val DEFAULT_TARGET_ML = 3000
    const val DEFAULT_INTERVAL_MINUTES = 60
    const val DEFAULT_CUP_SIZE_ML = 250
}

data class UserProfile(
    val uid: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val isSignedIn: Boolean = false,
    val isCloudBacked: Boolean = false,
    val age: Int? = null,
    val weightKg: Int? = null,
    val profileCompleted: Boolean = false
)

data class AppSettings(
    // Feature A: Continuous Screen-On Break Reminder
    val screenBreakEnabled: Boolean = false,
    val screenBreakIntervalMinutes: Int = ScreenBreakPresets.DEFAULT_INTERVAL_MINUTES,

    // Feature B: Daily Water Intake Reminder & Tracker
    val waterReminderEnabled: Boolean = false,
    val waterDailyTargetMl: Int = WaterPresets.DEFAULT_TARGET_ML,
    val waterReminderIntervalMinutes: Int = WaterPresets.DEFAULT_INTERVAL_MINUTES,
    val waterCupSizeMl: Int = WaterPresets.DEFAULT_CUP_SIZE_ML,

    // Appearance & Language
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,

    // Optional profile / sync metadata
    val userProfile: UserProfile = UserProfile(),
    val lastSyncedEpochMs: Long? = null
)
