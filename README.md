# PlanFlow — Android Productivity Planner & AI Coach

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Tech](https://img.shields.io/badge/Built%20with-Kotlin%20%26%20Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Design-Material%203-blue)
![License](https://img.shields.io/badge/License-MIT-green)

**PlanFlow** is a fast, privacy-friendly Android productivity planner built with **Kotlin** and **Jetpack Compose (Material 3)**. Organize your daily slots, review weekly and monthly charts, track yearly trends, get personalized coaching from **AI Coach**, and customize themes, accent colors, and fonts to match your style.

---

## Download & Install on Your Android Device

You can download and install PlanFlow directly onto your Android phone without building from source:

- **Direct APK Download (Ready to Install):**
  [Download PlanFlow APK (`releases/PlanFlow-debug.apk`)](releases/PlanFlow-debug.apk?raw=true)
- **Signed Release Builds (When tagged/released via GitHub Actions):**
  Check the [**GitHub Releases**](../../releases) page for versioned release-signed APKs.

### How to Install on Android (Sideloading)

1. Tap the **Download PlanFlow APK** link above on your Android phone (or transfer the downloaded `.apk` file to your device).
2. Open the downloaded `.apk` file from your browser notifications or **Files** app.
3. If Android asks, tap **Settings -> Allow from this source** for your browser or file manager, then tap **Install** and open **PlanFlow**.

> **Note on Updates:** If you switch between the initial `PlanFlow-debug.apk` and a release-key-signed APK from **GitHub Releases**, uninstall the debug version first so Android allows the new signature.

---

## Key Features

- **Day Planner:** Numbered daily task slots with instant 1-tap completion checkboxes, live progress bar & productivity remarks, automatic slot addition (`Slot 6`, `Slot 7`, ...), column deletion (while keeping completed history), **Previous Done Activities**, and **Unfinished Previous Activities** rollover.
- **Week Planner:** Interactive Monday–Sunday bar chart paired with swipeable daily schedule columns so you can plan and check off tasks across the entire week.
- **Month Planner:** Monthly productivity pie chart, interactive calendar date ribbon, task creation with priority tags, and completion filters.
- **Year Analytics:** 12-month productivity line chart, annual KPIs (average productivity, best month, completed tasks, active months), and monthly breakdown bars.
- **AI Coach:** Built-in productivity assistant powered by **Firebase AI Logic (Gemini)** with App Check protection, aware of your real tasks and progress, plus one-tap retry on transient network spikes.
- **Automated Reminders:** Optional scheduled notifications for your **9:00 PM Daily Review**, **Every Thursday Weekly Check-in**, and **Monthly 21st Milestone**, with instant test-notification triggers in Settings.
- **Customize Appearance:** Live appearance preview in **Settings** with:
  - **Theme Mode:** System, Light, Dark
  - **Color Palette:** Indigo, Emerald, Ocean, Rose, Amber, plus Android 12+ Wallpaper (Material You) dynamic colors
  - **Font Style:** Default, Plus Jakarta Sans, Outfit, Playfair Display, and JetBrains Mono

---

## Privacy & Architecture

- **100% Local Task Storage:** All planner columns, daily/weekly/monthly tasks, completion history, notifications toggles, and theme preferences are stored directly on your device (`SharedPreferences` + JSON) with zero account login required.
- **AI Coach Backend:** Uses **Firebase AI Logic** (`Firebase.ai`) secured with **Firebase App Check** (`RecaptchaAppCheckProviderFactory` for release builds), so no Gemini API key needs to be embedded in client source code.

---

## Maintainer Setup: Release Signing via GitHub Secrets

To publish production release-signed APKs automatically through [`.github/workflows/release.yml`](.github/workflows/release.yml):

1. **Create an Android Upload Keystore** (if you don't already have one; keep the `.jks` file private and never commit it):
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. **Base64-encode the keystore:**
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
   *(On macOS use `base64 -i my-upload-key.jks | tr -d '\n'`.)*
3. **Add GitHub Repository Secrets** under **Settings -> Secrets and variables -> Actions**:
   - `KEYSTORE_BASE64`: The single-line base64 string from Step 2
   - `STORE_PASSWORD`: Your keystore password
   - `KEY_PASSWORD`: Your `upload` key password
4. **Publish a Signed Release:**
   - Push a version tag like `git tag v1.0.0 && git push origin v1.0.0`, **or**
   - Open the **Actions** tab -> **Build & Release APK** -> **Run workflow** and enter a tag such as `v1.0.0`.

The workflow runs the unit test suite, builds `assembleRelease` using your secrets, and attaches the signed `PlanFlow-release.apk` directly to the new GitHub Release.

---

## Firebase & AI Coach Configuration (For Forks)

This repository includes `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (`recaptcha_site_key`) so visitors installing the APK or building the project get working **AI Coach** support immediately.

If you fork PlanFlow and want to connect it to your own Firebase project:

1. Create a Firebase project in the [Firebase Console](https://console.firebase.google.com/) and register an Android app with your `applicationId` (`com.aistudio.planner.vxkj` or your own ID).
2. Enable **Firebase AI Logic** (Gemini Developer API) and **Firebase App Check** (reCAPTCHA / Debug provider).
3. Replace `app/google-services.json` with your downloaded config and set your `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml`.

---

## Building Locally & Running Tests

Requirements: **JDK 17**, **Android SDK (API 36)**, and **Gradle 9.3.1** (defined in `gradle/wrapper/gradle-wrapper.properties`).

```bash
# Restore debug signing keystore if needed
base64 --decode debug.keystore.base64 > debug.keystore

# Run JVM unit tests
gradle :app:testDebugUnitTest --tests com.example.ExampleUnitTest

# Build Debug APK
gradle :app:assembleDebug

# Build Signed Release APK (with keystore environment variables set)
KEYSTORE_PATH=/path/to/my-upload-key.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
gradle :app:assembleRelease
```

---

## License

PlanFlow is open-source software licensed under the [MIT License](LICENSE).
