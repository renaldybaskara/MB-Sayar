# MB Sayar

**MB Sayar V1.1.26** — a lightweight Android app that measures total device
network usage (Mobile + Wi-Fi) over a period you define, using Android's
own native network accounting. No backend, no cloud, no per-app breakdown —
everything runs and stays on the device.

## What it does

You pick a start and end date/time (the period can start in the future and
can span multiple days). Once that period has ended, you tap **Calculate**
and the app queries Android's `NetworkStatsManager` for that exact window
and shows you:

- Mobile download / upload
- Wi-Fi download / upload

Calculation is always manual — the app never runs in the background and
never estimates. If the numbers near the edges of your period look a
little high, that's not a bug: Android reports usage in fixed time blocks
("buckets"), and a period boundary that falls in the middle of a bucket
gets rounded outward. The detail screen shows you the *actual* window
Android reported, next to the one you asked for, so you can judge the
difference yourself instead of taking the number on faith.

## Screens

| Screen | Purpose |
|---|---|
| **Measurement List** | All saved measurements, each showing its period and current state. Tap **+** to create one, tap the ⓘ icon to open About. |
| **Create Measurement** | Pick start date, start time, end date, end time. Save validates that the end is after the start. |
| **Measurement Detail** | Shows the period and its state. Once the period has ended, a **Calculate** button appears. After calculating: the four byte totals plus the covered-window note. Delete with confirmation. |
| **About** | App name and version (`MB Sayar V1.1.26`). |

## Measurement states

A measurement's state is never stored — it's computed on the fly from its
start time, end time, and whether it has a result yet:

```
result exists?          → CALCULATED   (terminal — no recalculating)
  no → now ≥ end time?   → READY_TO_CALCULATE
       no → now ≥ start? → ACTIVE
            no           → SCHEDULED
```

This means the list is always showing the true current state with no
background job keeping it in sync — closing the app, restarting the
device, anything — the state is just recomputed the next time it's read.

## Architecture

```
Jetpack Compose UI
        ↓
ViewModel (StateFlow)
        ↓
Repository
    ↙          ↘
Room (SQLite)   NetworkStatsManager
```

- **UI** — Jetpack Compose, four screens + a small Navigation graph
  (`ui/list`, `ui/create`, `ui/detail`, `ui/about`).
- **ViewModel** — one per screen, holds UI state as `StateFlow`. No
  Android framework dependency beyond `ViewModel` itself, so they're
  tested with fakes, not an emulator.
- **Repository** (`MeasurementRepository`) — the only place that
  orchestrates Room and `NetworkStatsManager` together. `calculate()`
  checks the period has ended, checks the Usage Access permission, runs
  both network queries, and writes the combined result in one step. If
  either query fails, **nothing** is written — a failed calculation just
  leaves the record retryable, never half-saved.
- **Room** — one table (`measurements`). Stores what you asked to
  measure and the result once it exists; it does **not** store a status
  column, because status is always derived (see above).
- **`NetworkUsageSource`** — the one class that talks to
  `NetworkStatsManager`. It queries in raw buckets and sums them itself
  (rather than using the single-aggregate API), specifically so it can
  also report the real covered window back to the UI.
- **Dependency wiring** — manual, no Hilt/Dagger. `AppContainer` builds
  the database, the network source, and the repository once in
  `MbSayarApplication.onCreate()`.

### Package layout

```
app/src/main/java/com/mbsayar/app/
  data/       Room entities/DAO, NetworkUsageSource, MeasurementRepository,
              UsagePermission
  domain/     Pure Kotlin: Measurement, UsageResult, MeasurementState,
              the stateAt() derivation function — no Android imports
  ui/         Compose screens, ViewModels, Navigation
  AppContainer.kt, MbSayarApplication.kt, MainActivity.kt
```

`domain/` has zero Android dependencies on purpose — it's the layer with
the actual business rules, and it's fully testable on plain the JVM with
no emulator.

### Code map

For anyone about to make a change, this maps each architecture concept
above to the actual file and function that implements it.

| Concept | File | Key function/class |
|---|---|---|
| State derivation (SCHEDULED/ACTIVE/etc.) | `domain/MeasurementState.kt` | `stateAt(now)` |
| Domain model | `domain/Measurement.kt` | `Measurement`, `UsageResult` |
| Room table | `data/MeasurementEntity.kt`, `data/MeasurementDao.kt`, `data/AppDatabase.kt` | `MeasurementEntity`, `MeasurementDao` |
| Talks to `NetworkStatsManager` | `data/NetworkUsageSource.kt` | `querySummary()`, `sumBuckets()` (bucket-summing logic, pure/testable) |
| Usage Access permission check + Settings deep link | `data/UsagePermission.kt` | `isGranted()`, `settingsIntent()` |
| Orchestrates Room + network queries, all-or-nothing save | `data/MeasurementRepository.kt` | `calculate()`, returns a `CalculationResult` (`Success`/`PeriodNotFinished`/`PermissionMissing`/`StatsUnavailable`/`Failed`) |
| Manual dependency wiring (no Hilt/Dagger) | `AppContainer.kt`, `MbSayarApplication.kt` | built once in `MbSayarApplication.onCreate()` |
| Screen navigation graph | `ui/Navigation.kt` | `MbSayarNavHost()` |
| Measurement List screen | `ui/list/MeasurementListScreen.kt`, `ui/list/MeasurementListViewModel.kt` | exposes `repository.observeAll()` as `StateFlow` |
| Create Measurement screen | `ui/create/CreateMeasurementScreen.kt`, `ui/create/CreateMeasurementViewModel.kt` | `save()` validates end > start before calling the repository |
| Measurement Detail screen | `ui/detail/MeasurementDetailScreen.kt`, `ui/detail/MeasurementDetailViewModel.kt` | `calculate()` maps every `CalculationResult` to the exact user-facing message shown in the [Calculation flow](#calculation-flow) below |
| About screen | `ui/about/AboutScreen.kt` | static — app name + version |
| App entry point | `MainActivity.kt` | pulls the `AppContainer` off `Application` and hands it to the Compose nav host |

### Tests

| Test file | What it covers |
|---|---|
| `test/.../domain/MeasurementStateTest.kt` | All state transitions from `stateAt()` (scheduled → active → ready → calculated, plus exact-boundary cases) |
| `test/.../data/NetworkUsageSourceTest.kt` | `sumBuckets()` edge cases: empty bucket list, single bucket, multiple buckets, covered-window tracking |
| `test/.../data/MeasurementRepositoryTest.kt` | The full `calculate()` guard sequence (not-finished / no-permission / success), using fake DAO and fake network source — no Android dependency needed |
| `test/.../ui/detail/MeasurementDetailViewModelTest.kt` | Detail screen's UI state transitions, including the exact error copy shown to the user |
| `androidTest/.../data/MeasurementDaoTest.kt` | Real Room CRUD against actual SQLite — the only test that needs a device/emulator, since it exercises the real database engine |

Run unit tests with `.\gradlew.bat testDebugUnitTest` (see
["Running the automated tests"](#running-the-automated-tests-optional-for-developers)
below for the full command reference).

## Calculation flow

```
Tap Calculate
    ↓
Has the period actually ended?  → no  → "Measurement period has not finished yet."
    ↓ yes
Usage Access permission granted? → no → "Usage Access permission is required." + button to Settings
    ↓ yes
Show "Calculating network usage…"
    ↓
Query Mobile usage, query Wi-Fi usage (off the main thread)
    ↓
Both succeeded → combine, save, show results
Either failed   → save nothing → "Unable to calculate network usage. Please try again."
```

## Requirements and permissions (what the app needs when running)

- **minSdk 29** (Android 10), **target/compileSdk 37**
- The only permission the app ever requests is **Usage Access**
  (`PACKAGE_USAGE_STATS`), granted through its own Settings page — not a
  runtime permission dialog. If it's missing, the app tells you and gives
  you a button straight to the right Settings screen.
- No `READ_PHONE_STATE`, no other permission, no network access of its
  own (network *usage* is read from the OS; the app doesn't talk to the
  internet).

## Out of scope (by design)

Per-app or per-SIM breakdown, live/continuous monitoring, VPN or
packet-level inspection, scheduled/automatic calculation, notifications,
export, cloud sync, and any backend — none of these exist in MB Sayar,
and none are planned. The app measures *total device usage* for a period
you explicitly ask about, nothing more.

## Building and running the app (step by step)

This section assumes no prior Android development experience. If you
just want to try the app, follow these steps in order.

### What you need to install first

You need three things on your computer before you can build MB Sayar.
If you already have Android Studio installed, you likely have all three
already — skip to [Step 3](#step-3-open-the-project) below.

**1. A JDK (Java Development Kit), version 17 or newer**

This is the compiler toolchain the build uses. If you install Android
Studio (next step), you do not need to install this separately — Android
Studio comes with its own JDK built in.

**2. Android Studio**

This is the official tool for building Android apps, and by far the
easiest way to get everything else (the Android SDK, an emulator, etc.)
set up correctly.

- Download it from: https://developer.android.com/studio
- Run the installer and follow its setup wizard. When it asks, let it
  install the **Android SDK**, **Android SDK Platform**, and
  **Android Virtual Device** — these are checked by default, just click
  through.
- The first time you open Android Studio, its "Welcome" wizard finishes
  the SDK setup for you. Let it complete before moving on.

**3. The Android SDK components this specific app needs**

Android Studio's setup wizard usually installs a recent SDK version
automatically, but MB Sayar needs specific pieces. To check/install them:

- Open Android Studio
- Go to **More Actions → SDK Manager** (or **Tools → SDK Manager** if you
  already have a project open)
- Under the **SDK Platforms** tab, tick **Android 17.0 ("Baklava")** —
  this provides API level 37, which the app is written against
- Under the **SDK Tools** tab, tick **Android SDK Build-Tools 36**
- Click **Apply**, then **OK**, and let it download (this can take a
  few minutes depending on your internet connection)

### Step 1: Get the project onto your computer

If you were given this project as a folder or a zip file, just make sure
it's unzipped somewhere on your computer — that's it, skip to Step 2.

If you're getting it from a Git repository instead:

```bash
git clone <repository-url>
```

### Step 2: Tell the project where your Android SDK is

Every developer's computer has the Android SDK in a different folder, so
this one file is **not** included in the project and you create it
yourself, once.

1. Find your Android SDK folder. Android Studio shows you this path at
   **Settings/Preferences → Languages & Frameworks → Android SDK** — copy
   the "Android SDK Location" field. It's usually one of:
   - Windows: `C:\Users\<your-username>\AppData\Local\Android\Sdk`
   - macOS: `/Users/<your-username>/Library/Android/sdk`
   - Linux: `/home/<your-username>/Android/Sdk`
2. In the project's root folder (the same folder that contains this
   `README.md`), create a new file named exactly `local.properties`
   (no file extension) with this single line inside, using **your**
   path from step 1:

   ```properties
   sdk.dir=C:\\Users\\<your-username>\\AppData\\Local\\Android\\Sdk
   ```

   On Windows, backslashes in this file must be doubled (`\\`), as shown
   above. On macOS/Linux, use regular forward slashes:

   ```properties
   sdk.dir=/Users/<your-username>/Library/Android/sdk
   ```

3. Save the file. This step only needs doing once per computer — the
   file is intentionally excluded from version control because the path
   is different on everyone's machine.

### Quick start from here: one-click build and run

Now that Android Studio is installed and `local.properties` exists,
you don't need to do anything else below — just double-click
**`Run-MB-Sayar.bat`** in the project's root folder (the same folder as
this README). No commands to type.

It will automatically:
- find Java (from Android Studio) and the Android SDK on your computer
- build the app, producing an installable `.apk` file (its exact
  location is printed at the end)
- if a phone or emulator is connected and ready, also install and
  launch the app on it automatically

If no phone or emulator is connected, it still builds the `.apk` file
for you to install by hand later — see
["Installing without a USB cable"](#installing-without-a-usb-cable-copy-the-apk-file-to-your-phone)
below for how to get that file onto a phone. If you don't have an
emulator set up yet, continue with Steps 3-5 below first.

If something isn't set up yet (no device connected, etc.), it prints a
plain-English explanation of what's wrong and what to do next, instead
of a technical error.

> **Note:** If you type Gradle commands directly into a terminal
> (e.g. `.\gradlew.bat assembleDebug`) instead of double-clicking
> `Run-MB-Sayar.bat`, you may hit `ERROR: JAVA_HOME is not set`. That's
> because a plain terminal doesn't know where Java is — `Run-MB-Sayar.bat`
> finds it automatically, so this error can't happen when using it. To
> fix it for direct terminal use instead, see
> ["JAVA_HOME"](#if-something-goes-wrong) in the troubleshooting table
> near the bottom of this README.

If you'd rather use Android Studio's own Run button instead of the
script, or want to understand what the script is doing under the hood,
continue with the manual steps below.

### Step 3: Open the project

- Launch Android Studio
- Choose **Open** (not "New Project")
- Select the project's root folder (the one with this `README.md` in it)
- Wait for Android Studio to finish "Gradle sync" — you'll see a progress
  bar at the bottom of the window. This can take a few minutes the first
  time, since it downloads the exact library versions the project uses.
  Do not close Android Studio while this is running.

### Step 4: Build the app

You have two ways to do this. Either is fine — pick whichever is more
comfortable.

**Option A — using Android Studio's buttons (easiest, no typing)**

Once Gradle sync finishes, click the green **▶ Run** button near the top
of the window. Android Studio will build the app and ask you where to
run it (see Step 5 below for setting that up first if you haven't).

**Option B — using the command line**

Open a terminal in the project's root folder and run:

```bash
# Windows (PowerShell or Command Prompt)
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

This produces an installable app file (an "APK") at:
`app/build/outputs/apk/debug/app-debug.apk`

The same folder also contains a copy under a friendlier name,
`app/build/outputs/apk/debug/MB-Sayar-1.1.26-debug.apk` — both are the
identical file; use whichever name is more convenient.

A successful run ends with a line that says `BUILD SUCCESSFUL`. If it
instead says `BUILD FAILED`, scroll up to the first line starting with
`ERROR` or `> Task` immediately above a failure — that names the actual
problem. The most common cause is Step 2 above (SDK path) not being set
correctly.

### Step 5: Get something to run it on

You need either a virtual Android phone (an "emulator," runs on your
computer, easiest for most people) or a real Android phone.

**Using an emulator (recommended for trying the app out)**

1. In Android Studio, open **Tools → Device Manager**
2. Click **Create Device**, pick any phone (e.g. "Pixel 8"), click Next
3. Pick a system image — anything labeled **API 29** or higher works;
   **API 30 or newer is recommended** because it shows the real Usage
   Access permission screen the app needs, which older emulator images
   sometimes don't render realistically. If the image isn't downloaded
   yet, click the download icon next to it first.
4. Finish the wizard, then click the ▶ play icon next to your new device
   in the Device Manager to boot it
5. Once it's booted and showing an Android home screen, go back to your
   project and click **Run** — Android Studio installs and launches the
   app on it automatically

**Using a real Android phone instead**

1. On the phone: **Settings → About phone**, tap "Build number" 7 times
   until it says "You are now a developer"
2. Go to **Settings → Developer options**, turn on **USB debugging**
3. Connect the phone to your computer with a USB cable
4. Your phone will show a popup asking to trust this computer — allow it
5. In Android Studio, your phone should now appear in the device
   dropdown near the Run button — select it and click **Run**

### Step 6: Use the app

- On first launch, you'll see an empty list with a **+** button.
- Tap **+**, pick a start date/time and end date/time for what you want
  to measure, and save.
- Once that end time has actually passed, open the measurement and tap
  **Calculate** — Android will ask you to grant "Usage Access" the first
  time; the app gives you a button that takes you straight to the right
  Settings screen for that.
- After granting it and returning to the app, tap **Calculate** again to
  see the actual Mobile/Wi-Fi numbers.

## Installing without a USB cable (copy the APK file to your phone)

If you can't or don't want to connect your phone to this computer with a
cable, you can build the app once here, then get the resulting file onto
your phone by any means you like — email it to yourself, upload it to
Google Drive/Dropbox and download it on your phone, send it via a
messaging app, or copy it over Wi-Fi — and install it by tapping it.

### Step 1: Build the APK file

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

> **Note (Windows):** if this prints `ERROR: JAVA_HOME is not set`, see
> ["JAVA_HOME"](#if-something-goes-wrong) in the troubleshooting table
> near the bottom of this README for the one-time fix.

A successful run ends with `BUILD SUCCESSFUL`, and produces the file at:

```
app/build/outputs/apk/debug/app-debug.apk
```

The same folder also contains a copy under a friendlier name,
`app/build/outputs/apk/debug/MB-Sayar-1.1.26-debug.apk` — both are the
identical file; use whichever name is more convenient.

That single file (about 30 MB) is the entire installable app — it's
what you need to get onto your phone.

### Step 2: Get that file onto your phone

Any of these work — pick whichever is easiest for you:

- **Email it to yourself**, open the email on your phone, tap the
  attachment
- **Upload it to Google Drive, Dropbox, or similar**, then open the
  Drive/Dropbox app on your phone and download it
- **Send it via a messaging app** (Telegram, WhatsApp, etc.) that lets
  you send files, to yourself or a chat you can open on your phone
- **Copy it over Wi-Fi**: if your phone and computer are on the same
  Wi-Fi network, many phones show up as a network location you can drag
  files to from your computer's file browser
- **Plug in a USB cable just to copy the file** (this does *not* need
  Developer Options or USB debugging — just copying a file works even
  in the phone's default "charging only" USB mode): connect the cable,
  allow file access if your phone asks, then drag `app-debug.apk` from
  your computer into your phone's Downloads folder

### Step 3: Allow installing this one app

The first time you install an app this way, Android will block it and
show a warning, because it didn't come from the Play Store. This is
normal and expected for an app you built yourself — you have to approve
it once per app:

1. On your phone, open the APK file (usually by tapping it from your
   notifications, or from the Files/Downloads app)
2. Android shows a screen saying something like "For your security, your
   phone is not allowed to install unknown apps from this source"
3. Tap **Settings** on that screen
4. Turn on **Allow from this source** (the exact wording depends on your
   phone — it may be under the app you used to open the file, e.g.
   "Files", "Chrome", or "Gmail")
5. Go back — you should now see the normal install screen
6. Tap **Install**

### Step 4: Use the app

Same as everywhere else in this guide:

1. Open **MB Sayar** from your app drawer
2. Tap **+**, pick a start date/time and an end date/time already in the
   past (so you can calculate right away) — e.g. start yesterday, end an
   hour ago
3. Tap **Save Measurement**, then tap the new entry
4. Tap **Calculate** — the first time, it will tell you Usage Access
   permission is required and give you a button straight to the right
   Settings screen
5. Grant **Usage Access** to **MB Sayar** specifically, then go back
6. Tap **Calculate** again to see the real Mobile/Wi-Fi numbers

### Updating the app later

If you change the code and want to try a newer build, repeat Steps 1–3
with the new APK file. Android will let you install over the existing
app as long as the version is the same or newer — you don't need to
uninstall first.

## Building and installing on your real phone via the command line

If you have a USB cable and don't mind a one-time Developer Options
setup, this is faster than copying files by hand — it builds and
installs in a single command. Follow these steps in order. This assumes
you've already done "What you need to install first" above (JDK, Android
Studio, SDK components) and Step 2 (created `local.properties`) — those
still apply, Android Studio is only needed once to install the SDK, not
to run these commands.

### Step 1: Turn on Developer Options on your phone

1. Open **Settings → About phone** on your phone
2. Tap **Build number** 7 times in a row — you'll see a message saying
   "You are now a developer"
   - On some phones (Samsung, Xiaomi, etc.) this may be under
     **Settings → About phone → Software information** instead

### Step 2: Turn on USB debugging

1. Go to **Settings → Developer options** (now visible, usually under
   **Settings → System** or directly in the main Settings list)
2. Turn on **USB debugging**

### Step 3: Connect your phone and confirm your computer sees it

1. Plug your phone into your computer with a USB cable
2. Your phone shows a popup: **"Allow USB debugging?"** — tap **Allow**
   (tick "Always allow from this computer" so you don't repeat this
   every time)
3. Open a terminal in the project's root folder and run:

   ```bash
   # Windows
   %LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe devices

   # macOS / Linux
   ~/Library/Android/sdk/platform-tools/adb devices
   ```

   You should see your phone listed with the word `device` next to it:
   ```
   List of devices attached
   ABCD1234        device
   ```
   If it says `unauthorized` instead, check your phone's screen for the
   "Allow USB debugging?" popup and tap Allow. If nothing is listed at
   all, try a different USB cable or port, or reconnect the cable.

### Step 4: Build and install in one step

```bash
# Windows
.\gradlew.bat installDebug

# macOS / Linux
./gradlew installDebug
```

This compiles the app and installs it directly onto your connected
phone. A successful run ends with `BUILD SUCCESSFUL` and
`Installed on 1 device`.

### Step 5: Launch the app

Either find **MB Sayar** in your phone's app drawer and tap it, or
launch it from the terminal:

```bash
# Windows
%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe shell am start -n com.mbsayar.app/.MainActivity

# macOS / Linux
~/Library/Android/sdk/platform-tools/adb shell am start -n com.mbsayar.app/.MainActivity
```

### Step 6: Use the app on your phone

Same as the general usage steps above:

1. Tap **+**, pick a start date/time and an end date/time already in the
   past (so you can calculate right away instead of waiting) — e.g.
   start yesterday, end an hour ago
2. Tap **Save Measurement**, then tap the new entry to open its detail
   screen
3. Tap **Calculate** — the first time, MB Sayar will tell you Usage
   Access permission is required and give you a button that jumps
   straight to the right Settings screen
4. Grant **Usage Access** to **MB Sayar** specifically (there will be a
   list of apps — scroll to find MB Sayar), then go back to the app
5. Tap **Calculate** again — you'll now see real Mobile and Wi-Fi
   download/upload numbers for that period, measured from your phone's
   actual network history

### If your phone doesn't show up in `adb devices`

| Problem | Likely fix |
|---|---|
| Nothing listed at all | Try a different USB cable (some cables are charge-only) or a different USB port |
| Shows as `unauthorized` | Look at your phone's screen for the "Allow USB debugging?" popup — it may be waiting behind other apps; unlock your phone and check |
| Shows as `offline` | Unplug and replug the cable, or restart the `adb` server: run `adb kill-server` then `adb devices` again |
| Developer options won't appear after tapping Build number | Make sure you're tapping the *number itself*, not nearby text, and that you're signed into the phone (not on the lock screen) |

### If something goes wrong

| Problem | Likely fix |
|---|---|
| `BUILD FAILED` mentioning "SDK location not found" | Step 2 — `local.properties` is missing, or its path is wrong for your computer |
| `ERROR: JAVA_HOME is not set` (typing Gradle commands directly in a terminal) | Easiest: use `Run-MB-Sayar.bat` instead, which finds Java automatically. To fix it for direct terminal use, set `JAVA_HOME` to Android Studio's bundled Java — in PowerShell: `[System.Environment]::SetEnvironmentVariable('JAVA_HOME', 'C:\Program Files\Android\Android Studio\jbr', 'User')`, then close and reopen your terminal. If Android Studio isn't installed, install a JDK 17+ separately and point `JAVA_HOME` at it instead |
| Gradle sync never finishes / spins forever | Usually a network issue downloading dependencies the first time — check your internet connection and retry; corporate networks/proxies sometimes need extra configuration in Android Studio's proxy settings |
| Emulator won't boot | Try a different, lower API level system image, or ensure virtualization is enabled in your computer's BIOS/UEFI settings |
| "Calculate" always shows a permission error even after granting it | Make sure you granted Usage Access specifically to **MB Sayar** in Settings, not to some other app in the same list |

### Running the automated tests (optional, for developers)

These confirm the app's logic works correctly, without needing to
manually tap through the screens:

```bash
# Unit tests — no device or emulator needed, runs in seconds
.\gradlew.bat testDebugUnitTest

# Instrumented tests — needs a running emulator or connected device
.\gradlew.bat connectedDebugAndroidTest
```

### Verifying real network accuracy (optional, needs a real phone)

The automated tests above prove the app's logic is correct, but they
can't prove the *numbers* are accurate — an emulator doesn't generate
real mobile-vs-Wi-Fi traffic. To check that, on a real device:

1. Grant Usage Access when the app asks.
2. Create a short measurement period, generate some real traffic during
   it (browse, stream, download a known-size file), wait for it to end,
   then tap Calculate.
3. Compare the result against **Settings → Network & internet → Data
   usage** on the same device for the same window. They should be close;
   any difference near the edges is explained by the bucket-alignment
   note on the detail screen.
4. Toggle Wi-Fi off and mobile data on (or vice versa) and repeat — the
   inactive category should read close to zero.
