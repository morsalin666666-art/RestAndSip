# Firebase & Google Sign-In Setup Guide (Optional Cloud Sync)

Rest & Sip is designed **100% offline-first**. It compiles, runs, tracks water intake, monitors continuous screen-on breaks, stores history in Room, and even calculates age/weight recommendations **without** adding Firebase credentials.

When you are ready to enable **optional Google Sign-In & automatic Firestore cloud backup**, follow these steps — no Kotlin code changes are required!

## 1. Create a Firebase Project
1. Go to the [Firebase Console](https://console.firebase.google.com/).
2. Click **Add project** and follow the prompts.

## 2. Register Your Android App
1. Click the Android icon (**Add app**).
2. Enter the exact package name:
   ```
   com.restandsip.app
   ```
3. Add your debug (and later release) **SHA-1 signing certificate fingerprint** (required for Google Sign-In).
   You can print your local debug SHA-1 with:
   ```bash
   ./gradlew signingReport
   ```
   *(Or run `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`.)*

## 3. Add `google-services.json`
1. Download `google-services.json` from Firebase Console.
2. Place it directly inside the `app/` module directory:
   ```
   RestAndSip/
   └── app/
       ├── build.gradle.kts
       └── google-services.json   <-- place it here
   ```
3. Rebuild the project. `app/build.gradle.kts` automatically detects `app/google-services.json`, applies the `com.google.gms.google-services` Gradle plugin, and sets `BuildConfig.FIREBASE_CONFIGURED = true`.

## 4. Enable Authentication & Cloud Firestore
1. In Firebase Console, open **Build → Authentication → Sign-in method**.
2. Enable **Google** sign-in and select a support email.
3. Re-download `google-services.json` into `app/` if you enabled Google Sign-In after the initial download (this ensures `default_web_client_id` is generated automatically).
4. Open **Build → Firestore Database → Create database** (choose production mode and a nearby region).

## 5. Firestore Security Rules
Set these rules under **Firestore Database → Rules** so each signed-in user can only read and write their own data:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;

      match /daily_logs/{dateKey} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
  }
}
```

## 6. How Offline-First Sync Works
- Every water log and screen break is saved immediately to **Room** (`isSynced = false`).
- `SyncWorker` (WorkManager) runs with a `NetworkType.CONNECTED` constraint whenever logs change and periodically every 6 hours.
- Unsynced records are batched and pushed to `users/{uid}/daily_logs/{dateKey}`, then marked `isSynced = true`.
- Recent remote logs (last 90 days) are pulled and merged conflict-safely by comparing `updatedAtEpochMs`, never overwriting newer unsynced local edits.
