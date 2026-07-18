# DisplayToggle Extreme

Turn your Android device's screen ON/OFF while keeping it awake, using **Shizuku** privileges. Supports **foldable / dual-screen devices** with a whitelist feature. Works as a **Tasker plugin**.

Based on the `SurfaceControl.setDisplayPowerMode` reflection technique extracted from [scrcpy](https://github.com/Genymobile/scrcpy).

## Features

- **Screen toggle** — display off while the device stays running (WiFi, music, background tasks uninterrupted)
- **Foldable whitelist** — skip certain display IDs when turning the screen off (e.g. keep the Z Flip 4 cover screen on while the main screen turns off)
- **Tasker plugin** — native Tasker plugin protocol, configure ON/OFF mode and whitelist directly in Tasker actions
- **Shizuku-powered** — no root required, uses Shizuku for system-level privileges
- **Standalone DEX** — also works directly via ADB shell or root environment

## Download

Grab the latest `DisplayToggleExtreme.apk` from the [Releases](../../releases) page, or build it yourself.

## Building

**Option 1: Manual script (offline, recommended)**

```bash
bash build-app.sh
# Output: build/apk/DisplayToggleExtreme.apk
```

**Option 2: Gradle**

```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

Requirements: Android SDK (path configured in `build-app.sh`'s `SDK` variable), Java 17.

## Usage

### 1. Install Shizuku

Install [Shizuku](https://shizuku.rikka.app/) and start it (requires root or ADB).

### 2. Install the app

```bash
adb install -r build/apk/DisplayToggleExtreme.apk
```

Or copy the APK to your device and install.

### 3. Grant permission

Open the app → tap **Grant** — it will open the Shizuku app where you can grant permission.

### 4. Use with Tasker

1. Open Tasker, create a new task
2. Add action → Plugin → DisplayToggle Extreme
3. Choose mode:
   - **Screen OFF** — turns the display off
   - **Screen ON** — turns the display on
4. Optionally enter a **whitelist** of display IDs to skip (see below)
5. Save and set up a trigger

### Whitelist reference

In the Tasker configuration, enter display IDs to **skip**, comma-separated:

| Input | Effect |
|-------|--------|
| *(empty)* | Toggle ALL displays |
| `1` | Skip display 1 (e.g. Z Flip cover screen) |
| `0,2` | Skip displays 0 and 2 |
| `1,3,5` | Skip multiple secondary displays |

> **Tip**: The main display is usually `0`, the cover/secondary display is usually `1`. Run `adb shell dumpsys display` to list physical displays on your device.

### Standalone DEX usage

No Tasker or Shizuku required — works directly via ADB or root:

```bash
# Turn all screens OFF
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 0

# Turn all screens ON
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 2

# Turn screens OFF, skip display 1 (keep cover screen on)
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 0 1

# Root users: replace "adb shell" with "su -c"
su -c CLASSPATH=/path/DisplayToggle.dex app_process / DisplayToggle 0
```

## Project structure

```
DisplayToggleExtreme/
├── DisplayToggle.java      # Standalone DEX source (with whitelist support)
├── DisplayToggle.dex       # Pre-built DEX (ready to use)
├── build-app.sh            # Offline build script
├── app/
│   ├── build.gradle.kts    # Gradle configuration
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── aidl/           # Shizuku UserService AIDL interface
│       └── java/com/displaytoggle/extreme/
│           ├── DisplayToggleService.java    # Shizuku service (reflects SurfaceControl)
│           ├── MainActivity.java            # Main screen (grant + test)
│           ├── EditActivity.java            # Tasker config screen
│           └── TaskerPluginReceiver.java    # Tasker FireReceiver
└── libs/                   # Shizuku API JARs (extracted from AARs)
```

## How it works

1. The app runs `DisplayToggleService` inside the **Shizuku** process via UserService
2. The service uses Java reflection to call `android.view.SurfaceControl.setDisplayPowerMode(IBinder, int)`
3. On Android 14+, it uses `com.android.server.display.DisplayControl` to enumerate all physical displays
4. It iterates over all displays, skipping any whose ID is in the whitelist
5. Tasker communicates with the app via the standard plugin protocol (`FIRE_SETTING` / `EDIT_SETTING`)

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

## Credits

- [scrcpy](https://github.com/Genymobile/scrcpy) — original screen toggle technique
- [Shizuku](https://shizuku.rikka.app/) — system-level privilege solution
- [Extinguish](https://github.com/moatzah/extinguish) — similar app, reference for this project
