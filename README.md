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

## Requirements and permissions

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

## Running the project

### Prerequisites

- **JDK 17+** (Android Studio ships one; point `JAVA_HOME` at it if you
  don't have a separate JDK installed)
- **Android SDK** with:
  - Platform 37 (`platforms;android-37`)
  - Build-tools 36.0.0
  - Platform-tools (`adb`)
- An emulator (API 29+, API 30+ recommended for a realistic Usage Access
  UI) or a physical Android device with USB debugging enabled

### First-time setup

Create `local.properties` in the project root (this file is gitignored —
it's machine-specific and should never be committed):

```properties
sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

(On macOS/Linux: `sdk.dir=/Users/<you>/Library/Android/sdk` or
`/home/<you>/Android/Sdk`.)

### Build

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

### Run the tests

```bash
# Unit tests (no device needed) — domain logic, repository, ViewModels
.\gradlew.bat testDebugUnitTest

# Instrumented tests (needs a running emulator or device) — Room DAO
.\gradlew.bat connectedDebugAndroidTest
```

### Install and run

With an emulator or device connected (`adb devices` should list it):

```bash
.\gradlew.bat installDebug
adb shell am start -n com.mbsayar.app/.MainActivity
```

Or just open the project in Android Studio and press Run — it handles the
SDK, emulator, and install steps for you.

### Verifying real network accuracy

The unit and instrumented tests above prove the app's logic is correct,
but they can't prove the *numbers* are accurate — an emulator doesn't
generate real mobile-vs-Wi-Fi traffic. To check that, on a real device:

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

## Project docs

- [`docs/superpowers/specs/2026-08-24-mb-sayar-design.md`](docs/superpowers/specs/2026-08-24-mb-sayar-design.md) —
  the full design spec, including the reasoning behind every deviation
  from the original PRD (why state isn't persisted, why the record limit
  isn't enforced, why the bucket-alignment gap is disclosed rather than
  hidden, etc.)
- [`docs/superpowers/plans/2026-08-24-mb-sayar-implementation.md`](docs/superpowers/plans/2026-08-24-mb-sayar-implementation.md) —
  the task-by-task implementation plan the app was built from
