# PlanFlow

A modern, **100% offline** productivity planner built with **Kotlin** and **Compose (Material 3 + Glassmorphism)** — designed to run on **Android**, **Windows**, **MacBook (macOS)**, and **Chromebook (ChromeOS / Linux)** with local on-device storage and no sign-in, cloud backend, or API keys required.

---

## 💻 Download for Windows, MacBook & Chromebook

Native desktop installers are built automatically by GitHub Actions (`.github/workflows/build-desktop.yml`) on real `windows-latest`, `macos`, and `ubuntu` runners and published to **GitHub Releases (`desktop-latest`)**:

| Platform | Architecture / Format | Direct Download (via GitHub Releases) |
| --- | --- | --- |
| **Windows 10 / 11** | `.msi` Installer (Recommended) | [**⬇️ Download PlanFlow-Windows-Setup.msi**](../../releases/download/desktop-latest/PlanFlow-Windows-Setup.msi) |
| **Windows 10 / 11** | `.exe` Installer | [**⬇️ Download PlanFlow-Windows-Setup.exe**](../../releases/download/desktop-latest/PlanFlow-Windows-Setup.exe) |
| **MacBook (Apple Silicon M1–M4)** | `.dmg` Disk Image (`arm64`) | [**⬇️ Download PlanFlow-MacBook-AppleSilicon.dmg**](../../releases/download/desktop-latest/PlanFlow-MacBook-AppleSilicon.dmg) |
| **MacBook (Intel)** | `.dmg` Disk Image (`x64`) | [**⬇️ Download PlanFlow-MacBook-Intel.dmg**](../../releases/download/desktop-latest/PlanFlow-MacBook-Intel.dmg) |
| **Chromebook (Intel / AMD) & Linux** | `.deb` Package (`x64`) | [**⬇️ Download PlanFlow-Chromebook-x64.deb**](../../releases/download/desktop-latest/PlanFlow-Chromebook-x64.deb) |
| **Chromebook (ARM) & Linux ARM** | `.deb` Package (`arm64`) | [**⬇️ Download PlanFlow-Chromebook-arm64.deb**](../../releases/download/desktop-latest/PlanFlow-Chromebook-arm64.deb) |

> **First-Time GitHub Setup:** Push this repository to GitHub (or open the **Actions** tab → **Build PlanFlow Desktop (Windows, MacBook & Chromebook)** → **Run workflow**) to generate and attach all native installers to the `desktop-latest` release automatically.

### How to Install & Run on Chromebook (ChromeOS)
You can run PlanFlow on a Chromebook in **two ways**:
1. **Recommended — Native Linux App (No Developer Mode Needed):**
   - Enable Linux in Chromebook **Settings → About ChromeOS → Developers → Turn on Linux development environment**.
   - Download [**PlanFlow-Chromebook-x64.deb**](../../releases/download/desktop-latest/PlanFlow-Chromebook-x64.deb) (Intel/AMD Chromebooks) or [**PlanFlow-Chromebook-arm64.deb**](../../releases/download/desktop-latest/PlanFlow-Chromebook-arm64.deb) (ARM Chromebooks, public repo builds).
   - Open the **Files** app, right-click the downloaded `.deb` file, select **Install with Linux**, and launch **PlanFlow** from your Chromebook App Launcher.
   - *(Or run directly in Chromebook Linux Terminal — automatically installs OpenJDK 17 & required libraries if missing)*: `bash desktop/run-chromebook-linux.sh` (pass `package` to build a `.deb` locally for your exact Chromebook CPU).
2. **Android App Mode on ChromeOS (`.apk`):**
   - The Android `.apk` below is optimized for ChromeOS freeform resizable windows, keyboard shortcuts (`Ctrl+1`–`5`, `Esc`), mouse/trackpad navigation, and adaptive side `NavigationRail` on wide Chromebook displays.
   - *Note:* ChromeOS blocks tapping `.apk` files directly in the Files app unless Android **ADB debugging** (via Linux settings) or Developer Mode is enabled. If your Chromebook is not in Developer/ADB mode, use the **Native Linux `.deb`** option above.

### How to Install & Run on Windows
1. Download [**PlanFlow-Windows-Setup.msi**](../../releases/download/desktop-latest/PlanFlow-Windows-Setup.msi) (or `.exe`) and double-click to install.
2. Launch **PlanFlow** from the Start Menu or Desktop shortcut.
3. *(Or run directly from source with JDK 17+)*: double-click `desktop/run-windows.bat` (pass `package` to build `.msi`/`.exe` locally).

### How to Install & Run on MacBook (macOS)
1. Download [**PlanFlow-MacBook-AppleSilicon.dmg**](../../releases/download/desktop-latest/PlanFlow-MacBook-AppleSilicon.dmg) (M1/M2/M3/M4) or [**PlanFlow-MacBook-Intel.dmg**](../../releases/download/desktop-latest/PlanFlow-MacBook-Intel.dmg) (Intel).
2. Open the `.dmg` file and drag **PlanFlow** into **Applications**.
3. If macOS Gatekeeper warns on first launch for an unsigned app, right-click **PlanFlow.app** → **Open** (or allow it in **System Settings → Privacy & Security**).
4. *(Or run directly from source with JDK 17+)*: run `./desktop/run-macos.command` (pass `package` to build a `.dmg` locally).

---

## 📲 Download & Install Android APK

| App | Version | Size | Android / ChromeOS | Direct Download |
| --- | --- | --- | --- | --- |
| **PlanFlow** | `v1.0` | ~22 MB | Android 7.0+ (API 24+) & ChromeOS | [**⬇️ Download PlanFlow-v1.0.apk**](releases/PlanFlow-v1.0.apk?raw=true) |

*(File location in repository: [`releases/PlanFlow-v1.0.apk`](releases/PlanFlow-v1.0.apk))*

### How to Install on Your Android Phone
1. Tap [**Download PlanFlow-v1.0.apk**](releases/PlanFlow-v1.0.apk?raw=true) on your Android device.
2. Open the downloaded `PlanFlow-v1.0.apk` file from your browser downloads or Files app.
3. If prompted, enable **Install unknown apps** for your browser or file manager, then tap **Install**.

---

## ✨ Features (Android, Windows, MacBook & Chromebook)

- **Day Planner**: Numbered task slots (`Slot 1`–`Slot 5+`) with instant completion checkboxes, progress tracking, daily productivity remarks, **Unfinished Previous Activities** rollover, **Previous Done Activities** history, and 1-tap automated column add/delete.
- **Week View**: Weekly productivity bar chart synced with horizontally scrollable Monday–Sunday day cards.
- **Month View**: Interactive month calendar ribbon, completion vs. pending pie chart, and task priority levels.
- **Year Analytics**: 12-month productivity trend line graph and KPI summary cards.
- **Glassmorphism & Appearance Customization**: Full frosted-glass UI across all screens, cards, charts, and dialogs. Switch between **System / Light / Dark** themes, curated Material 3 color palettes (**Indigo, Emerald, Ocean, Rose, Amber**), and bundled fonts (**Default, Plus Jakarta Sans, Outfit, Playfair Display, JetBrains Mono**).
- **Automated Local Reminders**: Configurable daily (9:00 PM), weekly (Thursday), and monthly (21st) reminders (Android system notifications on mobile; system tray & in-app banners on Windows/macOS/Chromebook).
- **Private & Offline**: All tasks, columns, and preferences are stored locally (`%APPDATA%\PlanFlow` on Windows, `~/Library/Application Support/PlanFlow` on macOS, `~/.planflow` on Chromebook Linux, on-device on Android) with zero internet required.
