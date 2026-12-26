# Rest & Sip (বিশ্রাম ও পানি)

A clean, classic, senior-friendly Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **WorkManager**, and **optional Firebase Auth + Firestore** cloud sync.

## Features
1. **Continuous Screen-On Break Reminder**
   - Foreground Service (`ScreenBreakMonitorService`) with a dynamic `BroadcastReceiver` listening to `ACTION_SCREEN_ON`, `ACTION_SCREEN_OFF`, and `ACTION_USER_PRESENT`.
   - Tracks uninterrupted screen-on time only (resets immediately whenever the screen turns off or when the user taps **Dismiss / Took a Break**).
   - Presets: **30 min** or **1 hour**.
   - Sends a friendly notification with an inline **Dismiss / Took a Break** action button.

2. **Daily Water Intake Reminder & Tracker**
   - Big ON/OFF switch + clear visual progress ring.
   - Daily target presets: **3.0 L, 3.5 L, 4.0 L, 4.5 L, 5.0 L**.
   - Reminder intervals: **30 min, 1 hour, 2 hours** (Doze-friendly `AlarmManager`).
   - Cup size presets: **200 ml, 250 ml, 300 ml, 500 ml**.
   - Big **I Drank Water** button inside the app (with Undo last cup) and directly on the notification.
   - Automatically resets daily progress at midnight (and safely rolls over on date change).

3. **Offline-First & Optional Cloud Sync**
   - Zero login required — everything works 100% offline with Room + DataStore.
   - Optional Google Sign-In / Firebase Auth + Firestore backup cleanly abstracted behind `AuthRepository` and `RemoteSyncRepository`.
   - Basic profile (**Age** and **Weight kg**) automatically calculates a gentle daily water target and screen-break recommendation.
   - See [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md) for adding `google-services.json`.

4. **Accessible, Bilingual & Reliable**
   - Large readable typography, high contrast, generous padding, and >= 48dp touch targets.
   - 3 simple tabs: **Home**, **History**, **Settings**.
   - **Light / Dark / Follow System** themes.
   - Instant bilingual switching between **English** (`values/strings.xml`) and **Bangla / বাংলা** (`values-bn/strings.xml`) using `AppCompatDelegate.setApplicationLocales`.
   - Handles `POST_NOTIFICATIONS` (Android 13+), Battery Optimization helper, and `BOOT_COMPLETED` recovery.

## Architecture (MVVM + Clean Architecture)
```
com.restandsip.app/
├── di/AppContainer.kt                # Manual dependency container
├── domain/                           # Pure models, use cases & repository interfaces
│   ├── model/
│   ├── usecase/RecommendationCalculator.kt
│   └── repository/
├── data/                             # Offline-first Room, DataStore & optional Firebase
│   ├── local/db/                     # AppDatabase, DailyLogDao, Entities
│   ├── local/prefs/                  # UserPreferencesDataSource
│   ├── remote/                       # FirebaseAuthRepository, FirestoreSyncRepository
│   └── repository/                   # SettingsRepositoryImpl, DailyLogRepositoryImpl
├── service/                          # Foreground service, AlarmManager, Receivers, SyncWorker
└── ui/                               # Compose Material 3 screens, ViewModels, Theme
    ├── theme/
    ├── components/
    ├── navigation/
    ├── home/
    ├── history/
    └── settings/
```

## Build & Test
```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```
*(Or open `/home/antigravity/RestAndSip` directly in Android Studio.)*
