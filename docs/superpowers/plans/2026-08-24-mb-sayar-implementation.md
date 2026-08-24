# MB Sayar Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build MB Sayar, a single-module Android app that lets a user define a measurement period and manually calculate total device Mobile/Wi-Fi network usage for that period once it has ended, persisting everything locally in Room.

**Architecture:** Compose UI → ViewModel (StateFlow) → Repository → Room DAO, with a sibling `NetworkUsageSource` wrapping `NetworkStatsManager`. Manual dependency wiring via an `AppContainer` built in `Application.onCreate` — no DI framework. No `status` column; measurement state is a pure function of `(startTime, endTime, result)` evaluated at read time.

**Tech Stack:** Kotlin 2.3.10, Jetpack Compose (BOM 2026.08 or latest stable at implementation time — confirm exact version in Task 1), Room 2.7.x, Kotlin Coroutines, AGP 9.2.0, Gradle 9.4.1 (via wrapper), JDK 17, compileSdk/targetSdk 37, minSdk 29, build-tools 36.0.0.

**Spec:** `docs/superpowers/specs/2026-08-24-mb-sayar-design.md`

## Global Constraints

- `applicationId` = `com.mbsayar.app` (exact, PRD §1)
- `versionCode` = `1`, `versionName` = `"1.1.26"` (exact, PRD §1)
- App name resource: `MB Sayar` (exact, PRD §1)
- User-facing version string: `MB Sayar V1.1.26` — a formatted string
  (`"MB Sayar V%s"` applied to `BuildConfig.VERSION_NAME`), not the raw
  `versionName` alone (spec §1)
- minSdk = 29, targetSdk = compileSdk = 37 (spec §3.3)
- Usage Access is the ONLY permission the app requests. No
  `READ_PHONE_STATE`. Mobile queries pass `subscriberId = null` (spec §3.3)
- UI language: English only, every string in `strings.xml` (spec §3.6)
- No `status` column persisted anywhere. State is always derived at read
  time from `(startTime, endTime, result)` (spec §5, §9.1)
- CALCULATED is terminal — no recalculate UI, ever (spec §3.4)
- No cap on saved records — no search/sort/filter/pagination (spec §3.5)
- Error copy must match PRD §24 verbatim (spec §7):
  - "Measurement period has not finished yet."
  - "Usage Access permission is required."
  - "Network usage data is unavailable for this period."
  - "Unable to calculate network usage. Please try again."
  - "End time must be later than start time." (PRD §16)
- Loading copy must match PRD §17 verbatim: "Calculating network usage..."
- Every Gradle/Kotlin/library version used must be the exact version
  confirmed against the installed SDK in Task 1 — never guessed.

---

### Task 1: Project scaffold and Gradle configuration

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts` (root)
- Create: `gradle/libs.versions.toml`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` (via `gradle wrapper` task, see steps)
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `.gitignore` (Android/Gradle standard)

**Interfaces:**
- Produces: a buildable, empty Android application module `:app` with
  `applicationId = com.mbsayar.app`, `minSdk = 29`, `compileSdk = targetSdk = 37`,
  Compose enabled, Kotlin 2.3.10, that later tasks add code into.

- [ ] **Step 1: Confirm exact installed SDK components**

Run (PowerShell):
```powershell
Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\platforms"
Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools"
Test-Path "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
```
Expected (confirmed during brainstorming): `android-37.0` under platforms,
`36.0.0` under build-tools, `adb.exe` present. If the versions differ from
these, use the actual installed numbers for every step below instead of
the numbers written here — do not proceed on stale assumptions.

- [ ] **Step 2: Create `.gitignore`**

```gitignore
*.iml
.gradle/
/local.properties
/.idea/
.DS_Store
/build
/captures
.externalNativeBuildvage/
.cxx/
*.apk
*.ap_
*.dex
*.class
bin/
gen/
out/
release/
.navigation/
```

- [ ] **Step 3: Create `local.properties`**

```properties
sdk.dir=C:\\Users\\00294603\\AppData\\Local\\Android\\Sdk
```

(This file is gitignored — it is machine-specific by design.)

- [ ] **Step 4: Create `settings.gradle.kts`**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "MB Sayar"
include(":app")
```

- [ ] **Step 5: Create `gradle/libs.versions.toml`**

```toml
[versions]
agp = "9.2.0"
kotlin = "2.3.10"
coreKtx = "1.16.0"
lifecycleRuntimeKtx = "2.9.1"
activityCompose = "1.10.1"
composeBom = "2026.08.00"
room = "2.7.1"
navigationCompose = "2.9.0"
coroutines = "1.10.1"
junit = "4.13.2"
androidxTestExtJunit = "1.2.1"
espressoCore = "3.6.1"

[libraries]
core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleRuntimeKtx" }
activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
ui = { group = "androidx.compose.ui", name = "ui" }
ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
material3 = { group = "androidx.compose.material3", name = "material3" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-test-ext-junit = { group = "androidx.test.ext", name = "junit", version.ref = "androidxTestExtJunit" }
espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version = "2.3.10-2.0.5" }
```

- [ ] **Step 6: Create root `build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
```

- [ ] **Step 7: Create `app/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.mbsayar.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mbsayar.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.1.26"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ui.test.junit4)

    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)
}
```

Note: `room { schemaDirectory(...) }` requires the Room Gradle plugin. If
step 7's build fails because that block is unrecognized, remove the `room {}`
block — it is a convenience for schema export, not required for the app to
build or function. Do not add the Room Gradle plugin as a fix; that is
outside this plan's scope.

- [ ] **Step 8: Create `app/src/main/AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.PACKAGE_USAGE_STATS"
        tools:ignore="ProtectedPermissions"
        xmlns:tools="http://schemas.android.com/tools" />

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.MBSayar"
        android:name=".MbSayarApplication">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.MBSayar">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

    </application>

</manifest>
```

`PACKAGE_USAGE_STATS` is declared for documentation and lint purposes; it is
a special-access permission actually granted via the Usage Access settings
screen (`ACTION_USAGE_ACCESS_SETTINGS`), not via a runtime permission
request — Task 6 implements that flow. No `READ_PHONE_STATE` per Global
Constraints.

- [ ] **Step 9: Create minimal theme and string resources**

`app/src/main/res/values/strings.xml`:
```xml
<resources>
    <string name="app_name">MB Sayar</string>
</resources>
```

`app/src/main/res/values/themes.xml`:
```xml
<resources>
    <style name="Theme.MBSayar" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

(A launcher icon is required for the manifest above to resolve. Use Android
Studio's default `ic_launcher` — if starting from a blank tree with no
`mipmap` resources, run **Step 10** to generate a minimal placeholder set
via the SDK's built-in default; do not hand-author icon art.)

- [ ] **Step 10: Generate minimal launcher icon set**

If `app/src/main/res/mipmap-*` directories do not exist, create
`app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` and a matching
`ic_launcher_background.xml`/`ic_launcher_foreground.xml` using a plain
solid-color adaptive icon (no external asset dependency):

`app/src/main/res/values/ic_launcher_background.xml`:
```xml
<resources>
    <color name="ic_launcher_background">#1976D2</color>
</resources>
```

`app/src/main/res/drawable/ic_launcher_foreground.xml`:
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFF" android:pathData="M40,40h28v28h-28z" />
</vector>
```

`app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

- [ ] **Step 11: Generate the Gradle wrapper**

Run:
```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" -version
```
Expected: prints a JDK 17+ version (confirmed JDK 25 during brainstorming —
compatible, since AGP 9.2's JDK requirement is a minimum of 17).

If a system `gradle` binary is not on PATH, download the wrapper bootstrap
manually is unnecessary — instead, use Android Studio to open the project
directory once (File → Open → select the project root), which generates
`gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`
automatically when it detects `gradle/wrapper/gradle-wrapper.properties`.
Create that properties file first:

`gradle/wrapper/gradle-wrapper.properties`:
```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.4.1-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

Then open the project in Android Studio once, or if a `gradle` binary
becomes available another way, run `gradle wrapper --gradle-version 9.4.1`
from the project root instead.

- [ ] **Step 12: Build the empty scaffold**

Run:
```powershell
.\gradlew.bat assembleDebug
```
Expected: `BUILD SUCCESSFUL`. This has nothing in it yet except a manifest,
a theme, and no `MainActivity` class — it is expected to fail if
`MainActivity` is referenced but not yet created. If it fails for that
reason, that is fine; Task 8 creates `MainActivity`. If it fails for any
other reason (dependency resolution, plugin version mismatch, JDK
mismatch), stop and resolve that error before continuing — do not proceed
to Task 2 on a broken toolchain.

- [ ] **Step 13: Commit**

```bash
git add settings.gradle.kts build.gradle.kts gradle/ app/build.gradle.kts app/src/main/AndroidManifest.xml app/src/main/res .gitignore gradlew gradlew.bat
git commit -m "Scaffold Gradle project for MB Sayar"
```

---

### Task 2: Measurement state derivation (pure domain logic, TDD)

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/domain/MeasurementState.kt`
- Create: `app/src/main/java/com/mbsayar/app/domain/Measurement.kt`
- Test: `app/src/test/java/com/mbsayar/app/domain/MeasurementStateTest.kt`

**Interfaces:**
- Produces: `enum class MeasurementState { SCHEDULED, ACTIVE, READY_TO_CALCULATE, CALCULATED }`,
  `data class Measurement(val startTime: Long, val endTime: Long, val result: UsageResult?)`,
  `fun Measurement.stateAt(now: Long): MeasurementState`. `UsageResult` is
  defined in Task 3 — for this task, declare a minimal placeholder type
  here: `data class UsageResult(val calculatedAt: Long)` with only the
  field `stateAt` needs; Task 3 replaces it with the full type in the same
  file location, which is safe because `stateAt` only reads `result != null`
  and never touches `UsageResult`'s other fields.

- [ ] **Step 1: Write the failing tests**

`app/src/test/java/com/mbsayar/app/domain/MeasurementStateTest.kt`:
```kotlin
package com.mbsayar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementStateTest {

    private val start = 1_000_000L
    private val end = 2_000_000L

    @Test
    fun `before start time is SCHEDULED`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.SCHEDULED, m.stateAt(now = start - 1))
    }

    @Test
    fun `at exactly start time is ACTIVE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.ACTIVE, m.stateAt(now = start))
    }

    @Test
    fun `between start and end is ACTIVE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.ACTIVE, m.stateAt(now = start + 500_000))
    }

    @Test
    fun `at exactly end time with no result is READY_TO_CALCULATE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.READY_TO_CALCULATE, m.stateAt(now = end))
    }

    @Test
    fun `after end time with no result is READY_TO_CALCULATE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.READY_TO_CALCULATE, m.stateAt(now = end + 999_999_999))
    }

    @Test
    fun `with a result is CALCULATED regardless of now`() {
        val m = Measurement(startTime = start, endTime = end, result = UsageResult(calculatedAt = end + 10))
        assertEquals(MeasurementState.CALCULATED, m.stateAt(now = start - 1))
        assertEquals(MeasurementState.CALCULATED, m.stateAt(now = end + 999_999_999))
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.domain.MeasurementStateTest"`
Expected: FAIL — `Measurement`, `MeasurementState`, `UsageResult`, and
`stateAt` do not exist yet.

- [ ] **Step 3: Write the minimal implementation**

`app/src/main/java/com/mbsayar/app/domain/MeasurementState.kt`:
```kotlin
package com.mbsayar.app.domain

enum class MeasurementState {
    SCHEDULED,
    ACTIVE,
    READY_TO_CALCULATE,
    CALCULATED
}

fun Measurement.stateAt(now: Long): MeasurementState = when {
    result != null -> MeasurementState.CALCULATED
    now >= endTime -> MeasurementState.READY_TO_CALCULATE
    now >= startTime -> MeasurementState.ACTIVE
    else -> MeasurementState.SCHEDULED
}
```

`app/src/main/java/com/mbsayar/app/domain/Measurement.kt`:
```kotlin
package com.mbsayar.app.domain

data class Measurement(
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val createdAt: Long = startTime,
    val result: UsageResult? = null
)

data class UsageResult(
    val mobileRxBytes: Long = 0,
    val mobileTxBytes: Long = 0,
    val wifiRxBytes: Long = 0,
    val wifiTxBytes: Long = 0,
    val coveredStartTime: Long = 0,
    val coveredEndTime: Long = 0,
    val calculatedAt: Long
)
```

(This already includes the full `UsageResult` shape from spec §5 — no
placeholder needed; declaring it fully now means Task 3 does not need to
redefine it.)

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.domain.MeasurementStateTest"`
Expected: PASS, 6 tests.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/domain app/src/test/java/com/mbsayar/app/domain
git commit -m "Add measurement state derivation with tests"
```

---

### Task 3: Room entity, DAO, and database

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/data/MeasurementEntity.kt`
- Create: `app/src/main/java/com/mbsayar/app/data/MeasurementDao.kt`
- Create: `app/src/main/java/com/mbsayar/app/data/AppDatabase.kt`
- Test: `app/src/androidTest/java/com/mbsayar/app/data/MeasurementDaoTest.kt`

**Interfaces:**
- Consumes: none (this is the persistence layer, no dependency on
  `domain.Measurement`/`UsageResult` — those are UI/domain-facing types;
  the entity is the storage-facing type, mapped between the two in Task 4).
- Produces: `MeasurementEntity`, `UsageResultEmbedded` (the `@Embedded`
  storage type), `MeasurementDao` with `suspend fun insert(entity: MeasurementEntity): Long`,
  `fun observeAll(): Flow<List<MeasurementEntity>>`,
  `suspend fun getById(id: Long): MeasurementEntity?`,
  `suspend fun update(entity: MeasurementEntity)`,
  `suspend fun deleteById(id: Long)`. `AppDatabase` with
  `abstract fun measurementDao(): MeasurementDao` and
  `companion object { fun build(context: Context): AppDatabase }`.

- [ ] **Step 1: Write the failing instrumented test**

`app/src/androidTest/java/com/mbsayar/app/data/MeasurementDaoTest.kt`:
```kotlin
package com.mbsayar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeasurementDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: MeasurementDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.measurementDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndRetrieveMeasurement() = runBlocking {
        val entity = MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null)
        val id = dao.insert(entity)

        val loaded = dao.getById(id)
        assertEquals(1000L, loaded?.startTime)
        assertEquals(2000L, loaded?.endTime)
        assertNull(loaded?.result)
    }

    @Test
    fun updateMeasurementWithResult() = runBlocking {
        val id = dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        val result = UsageResultEmbedded(
            mobileRxBytes = 100L, mobileTxBytes = 50L,
            wifiRxBytes = 200L, wifiTxBytes = 75L,
            coveredStartTime = 950L, coveredEndTime = 2050L,
            calculatedAt = 3000L
        )
        val updated = dao.getById(id)!!.copy(result = result)
        dao.update(updated)

        val loaded = dao.getById(id)
        assertEquals(100L, loaded?.result?.mobileRxBytes)
        assertEquals(3000L, loaded?.result?.calculatedAt)
    }

    @Test
    fun deleteRemovesMeasurement() = runBlocking {
        val id = dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        dao.deleteById(id)
        assertNull(dao.getById(id))
    }

    @Test
    fun observeAllEmitsInsertedMeasurements() = runBlocking {
        dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        dao.insert(MeasurementEntity(startTime = 3000L, endTime = 4000L, createdAt = 2500L, result = null))

        val all = dao.observeAll().first()
        assertEquals(2, all.size)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat connectedDebugAndroidTest --tests "com.mbsayar.app.data.MeasurementDaoTest"`
Expected: FAIL to compile — `MeasurementEntity`, `MeasurementDao`,
`AppDatabase`, `UsageResultEmbedded` do not exist yet. (Requires a running
emulator or device — Task 9 sets one up if not already available; if no
device is available yet, skip running this step now and return to it once
Task 9's emulator exists, but still write the test file now.)

- [ ] **Step 3: Write the entity**

`app/src/main/java/com/mbsayar/app/data/MeasurementEntity.kt`:
```kotlin
package com.mbsayar.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val createdAt: Long,
    @Embedded(prefix = "result_") val result: UsageResultEmbedded?
)

data class UsageResultEmbedded(
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val wifiRxBytes: Long,
    val wifiTxBytes: Long,
    val coveredStartTime: Long,
    val coveredEndTime: Long,
    val calculatedAt: Long
)
```

- [ ] **Step 4: Write the DAO**

`app/src/main/java/com/mbsayar/app/data/MeasurementDao.kt`:
```kotlin
package com.mbsayar.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Insert
    suspend fun insert(entity: MeasurementEntity): Long

    @Update
    suspend fun update(entity: MeasurementEntity)

    @Query("SELECT * FROM measurements WHERE id = :id")
    suspend fun getById(id: Long): MeasurementEntity?

    @Query("SELECT * FROM measurements ORDER BY startTime DESC")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteById(id: Long)
}
```

- [ ] **Step 5: Write the database class**

`app/src/main/java/com/mbsayar/app/data/AppDatabase.kt`:
```kotlin
package com.mbsayar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MeasurementEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun build(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "mb-sayar.db")
                    .build()
                    .also { instance = it }
            }
    }
}
```

- [ ] **Step 6: Run test to verify it passes**

Run: `.\gradlew.bat connectedDebugAndroidTest --tests "com.mbsayar.app.data.MeasurementDaoTest"`
Expected: PASS, 4 tests. (Requires emulator/device — see Step 2 note.)

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/data app/src/androidTest/java/com/mbsayar/app/data
git commit -m "Add Room entity, DAO, and database for measurements"
```

---

### Task 4: NetworkUsageSource (NetworkStatsManager wrapper with bucket summation)

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/data/NetworkUsageSource.kt`
- Test: `app/src/test/java/com/mbsayar/app/data/NetworkUsageSourceTest.kt`

**Interfaces:**
- Consumes: `android.app.usage.NetworkStatsManager`,
  `android.app.usage.NetworkStats` (framework classes, mocked in the test).
- Produces: `open class NetworkUsageSource(private val statsManager: NetworkStatsManager)`
  with `open fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary`
  (synchronous — the caller in Task 5 dispatches it onto `Dispatchers.IO`,
  this class does not manage threading itself) and
  `data class BucketSummary(val rxBytes: Long, val txBytes: Long, val coveredStart: Long, val coveredEnd: Long)`.
  Also produces a small pure helper this task tests directly:
  `fun sumBuckets(buckets: List<BucketSample>, requestedStart: Long, requestedEnd: Long): BucketSummary`
  where `data class BucketSample(val rxBytes: Long, val txBytes: Long, val bucketStart: Long, val bucketEnd: Long)`
  is an internal, framework-free representation the production code maps
  `NetworkStats.Bucket` into, purely so this logic is unit-testable on the
  JVM without a device.

- [ ] **Step 1: Write the failing unit tests (against the pure summation helper)**

`app/src/test/java/com/mbsayar/app/data/NetworkUsageSourceTest.kt`:
```kotlin
package com.mbsayar.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkUsageSourceTest {

    @Test
    fun `sums rx and tx across multiple buckets`() {
        val buckets = listOf(
            BucketSample(rxBytes = 100, txBytes = 10, bucketStart = 1000, bucketEnd = 2000),
            BucketSample(rxBytes = 200, txBytes = 20, bucketStart = 2000, bucketEnd = 3000)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(300L, summary.rxBytes)
        assertEquals(30L, summary.txBytes)
    }

    @Test
    fun `covered window tracks earliest bucket start and latest bucket end`() {
        val buckets = listOf(
            BucketSample(rxBytes = 100, txBytes = 10, bucketStart = 800, bucketEnd = 2000),
            BucketSample(rxBytes = 200, txBytes = 20, bucketStart = 2000, bucketEnd = 3100)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(800L, summary.coveredStart)
        assertEquals(3100L, summary.coveredEnd)
    }

    @Test
    fun `empty bucket list falls back to requested range with zero bytes`() {
        val summary = sumBuckets(emptyList(), requestedStart = 1000, requestedEnd = 3000)
        assertEquals(0L, summary.rxBytes)
        assertEquals(0L, summary.txBytes)
        assertEquals(1000L, summary.coveredStart)
        assertEquals(3000L, summary.coveredEnd)
    }

    @Test
    fun `single bucket exactly matching requested range reports no overhang`() {
        val buckets = listOf(
            BucketSample(rxBytes = 500, txBytes = 50, bucketStart = 1000, bucketEnd = 3000)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(1000L, summary.coveredStart)
        assertEquals(3000L, summary.coveredEnd)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.data.NetworkUsageSourceTest"`
Expected: FAIL — `sumBuckets`, `BucketSample`, `BucketSummary` do not exist.

- [ ] **Step 3: Write the minimal implementation**

`app/src/main/java/com/mbsayar/app/data/NetworkUsageSource.kt`:
```kotlin
package com.mbsayar.app.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager

data class BucketSummary(
    val rxBytes: Long,
    val txBytes: Long,
    val coveredStart: Long,
    val coveredEnd: Long
)

data class BucketSample(
    val rxBytes: Long,
    val txBytes: Long,
    val bucketStart: Long,
    val bucketEnd: Long
)

fun sumBuckets(buckets: List<BucketSample>, requestedStart: Long, requestedEnd: Long): BucketSummary {
    if (buckets.isEmpty()) {
        return BucketSummary(rxBytes = 0, txBytes = 0, coveredStart = requestedStart, coveredEnd = requestedEnd)
    }
    var rx = 0L
    var tx = 0L
    var earliest = buckets[0].bucketStart
    var latest = buckets[0].bucketEnd
    for (b in buckets) {
        rx += b.rxBytes
        tx += b.txBytes
        if (b.bucketStart < earliest) earliest = b.bucketStart
        if (b.bucketEnd > latest) latest = b.bucketEnd
    }
    return BucketSummary(rxBytes = rx, txBytes = tx, coveredStart = earliest, coveredEnd = latest)
}

open class NetworkUsageSource(private val statsManager: NetworkStatsManager) {

    open fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary {
        val buckets = mutableListOf<BucketSample>()
        val stats: NetworkStats = statsManager.querySummary(networkType, null, start, end)
        try {
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                buckets.add(
                    BucketSample(
                        rxBytes = bucket.rxBytes,
                        txBytes = bucket.txBytes,
                        bucketStart = bucket.startTimeStamp,
                        bucketEnd = bucket.endTimeStamp
                    )
                )
            }
        } finally {
            stats.close()
        }
        return sumBuckets(buckets, requestedStart = start, requestedEnd = end)
    }
}
```

Note on `subscriberId`: the second argument to `querySummary` is always
`null`, per the Global Constraints (minSdk 29, no `READ_PHONE_STATE`). This
applies uniformly to both `TYPE_MOBILE` and `TYPE_WIFI` calls — the caller
in Task 5 does not pass a different value for either.

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.data.NetworkUsageSourceTest"`
Expected: PASS, 4 tests.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/data/NetworkUsageSource.kt app/src/test/java/com/mbsayar/app/data/NetworkUsageSourceTest.kt
git commit -m "Add NetworkStatsManager wrapper with bucket summation"
```

---

### Task 5: MeasurementRepository (mapping, calculation orchestration, permission check)

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/data/MeasurementRepository.kt`
- Create: `app/src/main/java/com/mbsayar/app/data/UsagePermission.kt`
- Test: `app/src/test/java/com/mbsayar/app/data/MeasurementRepositoryTest.kt`

**Interfaces:**
- Consumes: `MeasurementDao` (Task 3), `NetworkUsageSource` (Task 4),
  `domain.Measurement`/`domain.UsageResult`/`domain.MeasurementState`/`stateAt` (Task 2).
- Produces:
  ```kotlin
  sealed interface CalculationResult {
      data class Success(val result: com.mbsayar.app.domain.UsageResult) : CalculationResult
      data object PeriodNotFinished : CalculationResult
      data object PermissionMissing : CalculationResult
      data object StatsUnavailable : CalculationResult
      data object Failed : CalculationResult
  }

  class MeasurementRepository(
      private val dao: MeasurementDao,
      private val networkSource: NetworkUsageSource,
      private val hasUsageAccess: () -> Boolean,
      private val now: () -> Long = System::currentTimeMillis
  ) {
      fun observeAll(): kotlinx.coroutines.flow.Flow<List<com.mbsayar.app.domain.Measurement>>
      suspend fun create(startTime: Long, endTime: Long): Long
      suspend fun calculate(id: Long): CalculationResult
      suspend fun delete(id: Long)
  }
  ```
  `hasUsageAccess` is injected as a function rather than an Android
  `Context`/`AppOpsManager` dependency, so this class stays testable on the
  plain JVM. Task 7 (AppContainer) wires the real `AppOpsManager`-backed
  check.
- Produces (in `UsagePermission.kt`):
  ```kotlin
  object UsagePermission {
      fun isGranted(context: android.content.Context): Boolean
      fun settingsIntent(): android.content.Intent
  }
  ```

- [ ] **Step 1: Write the failing tests**

`app/src/test/java/com/mbsayar/app/data/MeasurementRepositoryTest.kt`:
```kotlin
package com.mbsayar.app.data

import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementRepositoryTest {

    private class FakeDao : MeasurementDao {
        val store = mutableMapOf<Long, MeasurementEntity>()
        var nextId = 1L
        override suspend fun insert(entity: MeasurementEntity): Long {
            val id = nextId++
            store[id] = entity.copy(id = id)
            return id
        }
        override suspend fun update(entity: MeasurementEntity) { store[entity.id] = entity }
        override suspend fun getById(id: Long): MeasurementEntity? = store[id]
        override fun observeAll() = flowOf(store.values.toList())
        override suspend fun deleteById(id: Long) { store.remove(id) }
    }

    private class FakeNetworkSource : NetworkUsageSource(statsManager = null as android.app.usage.NetworkStatsManager) {
        var mobileResult = BucketSummary(rxBytes = 100, txBytes = 10, coveredStart = 0, coveredEnd = 0)
        var wifiResult = BucketSummary(rxBytes = 200, txBytes = 20, coveredStart = 0, coveredEnd = 0)
        override fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary =
            if (networkType == android.net.ConnectivityManager.TYPE_MOBILE) mobileResult else wifiResult
    }

    @Test
    fun `calculate before end time returns PeriodNotFinished`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { true },
            now = { 1500L }
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.PeriodNotFinished)
    }

    @Test
    fun `calculate without usage access returns PermissionMissing`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { false },
            now = { 3000L }
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.PermissionMissing)
    }

    @Test
    fun `successful calculate persists combined result and returns Success`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { true },
            now = { 3000L }
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.Success)
        val stored = dao.getById(id)
        assertEquals(100L, stored?.result?.mobileRxBytes)
        assertEquals(200L, stored?.result?.wifiRxBytes)
    }
}
```

Note: `FakeNetworkSource` below extends `NetworkUsageSource` with a `null`
`NetworkStatsManager` and overrides `querySummary` so the real
`NetworkStatsManager` is never touched. This works because Task 4 already
declares `NetworkUsageSource` and `querySummary` as `open`.

```kotlin
    private class FakeNetworkSource : NetworkUsageSource(statsManager = null as android.app.usage.NetworkStatsManager) {
        var mobileResult = BucketSummary(rxBytes = 100, txBytes = 10, coveredStart = 0, coveredEnd = 0)
        var wifiResult = BucketSummary(rxBytes = 200, txBytes = 20, coveredStart = 0, coveredEnd = 0)
        override fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary =
            if (networkType == android.net.ConnectivityManager.TYPE_MOBILE) mobileResult else wifiResult
    }
```
(This corrected version replaces the earlier `FakeNetworkSource` sketch in
Step 1 above — use this one, and delete the earlier sketch's inline
`FakeNetworkSource` class since this supersedes it.)

- [ ] **Step 2: Run tests to verify they fail**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.data.MeasurementRepositoryTest"`
Expected: FAIL — `MeasurementRepository`, `CalculationResult` do not exist.

- [ ] **Step 3: Write `MeasurementRepository`**

`app/src/main/java/com/mbsayar/app/data/MeasurementRepository.kt`:
```kotlin
package com.mbsayar.app.data

import android.net.ConnectivityManager
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface CalculationResult {
    data class Success(val result: UsageResult) : CalculationResult
    data object PeriodNotFinished : CalculationResult
    data object PermissionMissing : CalculationResult
    data object StatsUnavailable : CalculationResult
    data object Failed : CalculationResult
}

class MeasurementRepository(
    private val dao: MeasurementDao,
    private val networkSource: NetworkUsageSource,
    private val hasUsageAccess: () -> Boolean,
    private val now: () -> Long = System::currentTimeMillis
) {
    fun observeAll(): Flow<List<Measurement>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun create(startTime: Long, endTime: Long): Long =
        dao.insert(MeasurementEntity(startTime = startTime, endTime = endTime, createdAt = now(), result = null))

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun calculate(id: Long): CalculationResult {
        val entity = dao.getById(id) ?: return CalculationResult.Failed
        if (now() < entity.endTime) return CalculationResult.PeriodNotFinished
        if (!hasUsageAccess()) return CalculationResult.PermissionMissing

        return try {
            val mobile = networkSource.querySummary(ConnectivityManager.TYPE_MOBILE, entity.startTime, entity.endTime)
            val wifi = networkSource.querySummary(ConnectivityManager.TYPE_WIFI, entity.startTime, entity.endTime)

            val combined = UsageResultEmbedded(
                mobileRxBytes = mobile.rxBytes,
                mobileTxBytes = mobile.txBytes,
                wifiRxBytes = wifi.rxBytes,
                wifiTxBytes = wifi.txBytes,
                coveredStartTime = minOf(mobile.coveredStart, wifi.coveredStart),
                coveredEndTime = maxOf(mobile.coveredEnd, wifi.coveredEnd),
                calculatedAt = now()
            )
            dao.update(entity.copy(result = combined))
            CalculationResult.Success(combined.toDomain())
        } catch (e: Exception) {
            CalculationResult.Failed
        }
    }
}

private fun MeasurementEntity.toDomain(): Measurement = Measurement(
    id = id,
    startTime = startTime,
    endTime = endTime,
    createdAt = createdAt,
    result = result?.toDomain()
)

private fun UsageResultEmbedded.toDomain(): UsageResult = UsageResult(
    mobileRxBytes = mobileRxBytes,
    mobileTxBytes = mobileTxBytes,
    wifiRxBytes = wifiRxBytes,
    wifiTxBytes = wifiTxBytes,
    coveredStartTime = coveredStartTime,
    coveredEndTime = coveredEndTime,
    calculatedAt = calculatedAt
)
```

Note: per spec §6 self-review finding, the Wi-Fi query throwing after the
mobile query succeeds is handled here — the `try` wraps both calls, so any
exception from either one skips the `dao.update` entirely (no partial
write) and returns `Failed`. This matches the spec exactly.

`app/src/main/java/com/mbsayar/app/data/UsagePermission.kt`:
```kotlin
package com.mbsayar.app.data

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

object UsagePermission {
    fun isGranted(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun settingsIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.data.MeasurementRepositoryTest"`
Expected: PASS, 3 tests.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/data
git commit -m "Add MeasurementRepository with calculation orchestration and usage-access check"
```

---

### Task 6: AppContainer and Application class

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/MbSayarApplication.kt`
- Create: `app/src/main/java/com/mbsayar/app/AppContainer.kt`

**Interfaces:**
- Consumes: `AppDatabase.build` (Task 3), `NetworkUsageSource` (Task 4),
  `MeasurementRepository` (Task 5), `UsagePermission.isGranted` (Task 5).
- Produces: `class AppContainer(context: Context) { val repository: MeasurementRepository }`,
  accessible via `MbSayarApplication.container` from any `Activity`/`ViewModel factory`.

- [ ] **Step 1: Write `AppContainer`**

`app/src/main/java/com/mbsayar/app/AppContainer.kt`:
```kotlin
package com.mbsayar.app

import android.app.usage.NetworkStatsManager
import android.content.Context
import com.mbsayar.app.data.AppDatabase
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.data.NetworkUsageSource
import com.mbsayar.app.data.UsagePermission

class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)
    private val statsManager = context.getSystemService(NetworkStatsManager::class.java)
    private val networkSource = NetworkUsageSource(statsManager)

    val repository = MeasurementRepository(
        dao = database.measurementDao(),
        networkSource = networkSource,
        hasUsageAccess = { UsagePermission.isGranted(context) }
    )
}
```

- [ ] **Step 2: Write `MbSayarApplication`**

`app/src/main/java/com/mbsayar/app/MbSayarApplication.kt`:
```kotlin
package com.mbsayar.app

import android.app.Application

class MbSayarApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
```

- [ ] **Step 3: Build to confirm it compiles**

Run: `.\gradlew.bat assembleDebug`
Expected: `BUILD SUCCESSFUL` (or failure only because `MainActivity`,
referenced in the manifest since Task 1 Step 8, does not exist yet — Task 8
creates it; if this is the only error, it's expected here).

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/MbSayarApplication.kt app/src/main/java/com/mbsayar/app/AppContainer.kt
git commit -m "Add AppContainer and Application class for manual dependency wiring"
```

---

### Task 7: ViewModels (List, Create, Detail)

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/ui/list/MeasurementListViewModel.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementViewModel.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModel.kt`
- Test: `app/src/test/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModelTest.kt`

**Interfaces:**
- Consumes: `MeasurementRepository` (Task 5), `Measurement`/`UsageResult`/`stateAt` (Task 2).
- Produces:
  ```kotlin
  class MeasurementListViewModel(repository: MeasurementRepository) : ViewModel() {
      val measurements: StateFlow<List<Measurement>>
  }

  class CreateMeasurementViewModel(private val repository: MeasurementRepository) : ViewModel() {
      sealed interface SaveResult { data object Success : SaveResult; data class Invalid(val message: String) : SaveResult }
      suspend fun save(startTime: Long, endTime: Long): SaveResult
  }

  sealed interface DetailUiState {
      data object Idle : DetailUiState
      data object Loading : DetailUiState
      data class Calculated(val result: UsageResult) : DetailUiState
      data class Error(val message: String) : DetailUiState
  }

  class MeasurementDetailViewModel(
      private val measurementId: Long,
      private val repository: MeasurementRepository
  ) : ViewModel() {
      val uiState: StateFlow<DetailUiState>
      val measurement: StateFlow<Measurement?>
      fun calculate()
      fun delete(onDeleted: () -> Unit)
  }
  ```

- [ ] **Step 1: Write the failing test for `MeasurementDetailViewModel`**

`app/src/test/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModelTest.kt`:
```kotlin
package com.mbsayar.app.ui.detail

import com.mbsayar.app.data.CalculationResult
import com.mbsayar.app.data.MeasurementDao
import com.mbsayar.app.data.MeasurementEntity
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.data.NetworkUsageSource
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementDetailViewModelTest {

    private class FakeDao(private var entity: MeasurementEntity) : MeasurementDao {
        override suspend fun insert(e: MeasurementEntity) = 1L
        override suspend fun update(e: MeasurementEntity) { entity = e }
        override suspend fun getById(id: Long) = entity
        override fun observeAll() = flowOf(listOf(entity))
        override suspend fun deleteById(id: Long) {}
    }

    @Test
    fun `calculate on a finished period updates state to Calculated`() = runTest {
        val entity = MeasurementEntity(id = 1, startTime = 1000, endTime = 2000, createdAt = 500, result = null)
        val repository = MeasurementRepository(
            dao = FakeDao(entity),
            networkSource = object : NetworkUsageSource(statsManager = null as android.app.usage.NetworkStatsManager) {
                override fun querySummary(networkType: Int, start: Long, end: Long) =
                    com.mbsayar.app.data.BucketSummary(rxBytes = 10, txBytes = 5, coveredStart = start, coveredEnd = end)
            },
            hasUsageAccess = { true },
            now = { 3000L }
        )
        val viewModel = MeasurementDetailViewModel(measurementId = 1, repository = repository)

        viewModel.calculate()

        assertTrue(viewModel.uiState.value is DetailUiState.Calculated)
    }

    @Test
    fun `calculate before period ends updates state to Error with exact PRD copy`() = runTest {
        val entity = MeasurementEntity(id = 1, startTime = 1000, endTime = 9_999_999_999, createdAt = 500, result = null)
        val repository = MeasurementRepository(
            dao = FakeDao(entity),
            networkSource = object : NetworkUsageSource(statsManager = null as android.app.usage.NetworkStatsManager) {},
            hasUsageAccess = { true },
            now = { 3000L }
        )
        val viewModel = MeasurementDetailViewModel(measurementId = 1, repository = repository)

        viewModel.calculate()

        val state = viewModel.uiState.value
        assertTrue(state is DetailUiState.Error)
        assertTrue((state as DetailUiState.Error).message == "Measurement period has not finished yet.")
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.ui.detail.MeasurementDetailViewModelTest"`
Expected: FAIL — `MeasurementDetailViewModel`, `DetailUiState` do not exist.

- [ ] **Step 3: Write `MeasurementDetailViewModel`**

`app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModel.kt`:
```kotlin
package com.mbsayar.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.CalculationResult
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Idle : DetailUiState
    data object Loading : DetailUiState
    data class Calculated(val result: UsageResult) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

class MeasurementDetailViewModel(
    private val measurementId: Long,
    private val repository: MeasurementRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Idle)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private val _measurement = MutableStateFlow<Measurement?>(null)
    val measurement: StateFlow<Measurement?> = _measurement.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAll().collect { list ->
                _measurement.value = list.find { it.id == measurementId }
                _measurement.value?.result?.let { _uiState.value = DetailUiState.Calculated(it) }
            }
        }
    }

    fun calculate() {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            when (val result = repository.calculate(measurementId)) {
                is CalculationResult.Success -> _uiState.value = DetailUiState.Calculated(result.result)
                is CalculationResult.PeriodNotFinished ->
                    _uiState.value = DetailUiState.Error("Measurement period has not finished yet.")
                is CalculationResult.PermissionMissing ->
                    _uiState.value = DetailUiState.Error("Usage Access permission is required.")
                is CalculationResult.StatsUnavailable ->
                    _uiState.value = DetailUiState.Error("Network usage data is unavailable for this period.")
                is CalculationResult.Failed ->
                    _uiState.value = DetailUiState.Error("Unable to calculate network usage. Please try again.")
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.delete(measurementId)
            onDeleted()
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.mbsayar.app.ui.detail.MeasurementDetailViewModelTest"`
Expected: PASS, 2 tests.

- [ ] **Step 5: Write `MeasurementListViewModel` (no new test — thin wrapper over `observeAll`)**

`app/src/main/java/com/mbsayar/app/ui/list/MeasurementListViewModel.kt`:
```kotlin
package com.mbsayar.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.domain.Measurement
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MeasurementListViewModel(repository: MeasurementRepository) : ViewModel() {
    val measurements: StateFlow<List<Measurement>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
```

- [ ] **Step 6: Write `CreateMeasurementViewModel` (no new test — validation is a one-line comparison, covered by UI-level testing in Task 9)**

`app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementViewModel.kt`:
```kotlin
package com.mbsayar.app.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.MeasurementRepository
import kotlinx.coroutines.launch

class CreateMeasurementViewModel(private val repository: MeasurementRepository) : ViewModel() {

    sealed interface SaveResult {
        data object Success : SaveResult
        data class Invalid(val message: String) : SaveResult
    }

    fun save(startTime: Long, endTime: Long, onResult: (SaveResult) -> Unit) {
        if (endTime <= startTime) {
            onResult(SaveResult.Invalid("End time must be later than start time."))
            return
        }
        viewModelScope.launch {
            repository.create(startTime, endTime)
            onResult(SaveResult.Success)
        }
    }
}
```

- [ ] **Step 7: Build to confirm everything compiles**

Run: `.\gradlew.bat assembleDebug`
Expected: `BUILD SUCCESSFUL` or failure only due to missing `MainActivity`
(Task 8).

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/mbsayar/app/ui app/src/test/java/com/mbsayar/app/ui
git commit -m "Add ViewModels for list, create, and detail screens"
```

---

### Task 8: Compose screens, navigation, and MainActivity

**Files:**
- Create: `app/src/main/java/com/mbsayar/app/MainActivity.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/Navigation.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/list/MeasurementListScreen.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementScreen.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailScreen.kt`
- Create: `app/src/main/java/com/mbsayar/app/ui/about/AboutScreen.kt`
- Modify: `app/src/main/res/values/strings.xml` — add all UI copy
- Create: `app/src/main/java/com/mbsayar/app/ui/ByteFormat.kt`

**Interfaces:**
- Consumes: all three ViewModels (Task 7), `Measurement`/`stateAt` (Task 2),
  `AppContainer` (Task 6).
- Produces: a fully navigable 4-screen app. No new testable business logic
  in this task — screens are verified via the emulator smoke test in Task 9,
  per spec §3.2 (Approach C). `ByteFormat.kt` produces one pure function:
  `fun formatBytes(context: Context, bytes: Long): String` (thin wrapper
  around `android.text.format.Formatter.formatShortFileSize`, per the
  design's 1000-based-units decision).

- [ ] **Step 1: Add all UI strings**

`app/src/main/res/values/strings.xml` (replaces the file from Task 1):
```xml
<resources>
    <string name="app_name">MB Sayar</string>
    <string name="version_display">MB Sayar V%s</string>

    <string name="list_title">MB Sayar</string>
    <string name="list_add_measurement">Add measurement</string>
    <string name="list_empty">No measurements yet. Tap + to create one.</string>

    <string name="state_scheduled">Scheduled</string>
    <string name="state_active">Active</string>
    <string name="state_ready_to_calculate">Ready to Calculate</string>
    <string name="state_calculated">Calculated</string>

    <string name="create_title">Create Measurement</string>
    <string name="create_start_date">Start Date</string>
    <string name="create_start_time">Start Time</string>
    <string name="create_end_date">End Date</string>
    <string name="create_end_time">End Time</string>
    <string name="create_save">Save Measurement</string>
    <string name="error_end_before_start">End time must be later than start time.</string>

    <string name="detail_title">Measurement Detail</string>
    <string name="detail_calculate">Calculate</string>
    <string name="detail_calculating">Calculating network usage…</string>
    <string name="detail_delete">Delete</string>
    <string name="detail_delete_confirm_title">Delete Measurement</string>
    <string name="detail_delete_confirm_message">This measurement will be permanently removed. This does not affect Android\'s own network-statistics history.</string>
    <string name="detail_mobile_download">Mobile Download</string>
    <string name="detail_mobile_upload">Mobile Upload</string>
    <string name="detail_mobile_total">Mobile Total</string>
    <string name="detail_wifi_download">Wi-Fi Download</string>
    <string name="detail_wifi_upload">Wi-Fi Upload</string>
    <string name="detail_wifi_total">Wi-Fi Total</string>
    <string name="detail_covered_window_caveat">Android reported data for %1$s → %2$s (you requested %3$s → %4$s). Values near the edges of a period may be over-counted because Android reports usage in fixed time blocks.</string>
    <string name="detail_permission_missing">Usage Access permission is required.</string>
    <string name="detail_grant_permission">Grant Permission</string>
    <string name="error_period_not_finished">Measurement period has not finished yet.</string>
    <string name="error_stats_unavailable">Network usage data is unavailable for this period.</string>
    <string name="error_calculation_failed">Unable to calculate network usage. Please try again.</string>

    <string name="about_title">About</string>
</resources>
```

- [ ] **Step 2: Write `ByteFormat.kt`**

`app/src/main/java/com/mbsayar/app/ui/ByteFormat.kt`:
```kotlin
package com.mbsayar.app.ui

import android.content.Context
import android.text.format.Formatter

fun formatBytes(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes)
```

- [ ] **Step 3: Write `MeasurementListScreen`**

`app/src/main/java/com/mbsayar/app/ui/list/MeasurementListScreen.kt`:
```kotlin
package com.mbsayar.app.ui.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import java.text.DateFormat
import java.util.Date

@Composable
fun MeasurementListScreen(
    viewModel: MeasurementListViewModel,
    onAddClick: () -> Unit,
    onMeasurementClick: (Long) -> Unit
) {
    val measurements by viewModel.measurements.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.list_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.list_add_measurement))
            }
        }
    ) { padding ->
        if (measurements.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize()) {
                Text(stringResource(R.string.list_empty), modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(measurements) { measurement ->
                    MeasurementCard(measurement, onClick = { onMeasurementClick(measurement.id) })
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun MeasurementCard(measurement: Measurement, onClick: () -> Unit) {
    val state = measurement.stateAt(System.currentTimeMillis())
    val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    Card(onClick = onClick, modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("${df.format(Date(measurement.startTime))} → ${df.format(Date(measurement.endTime))}")
            Text(stateLabel(state))
        }
    }
}

@Composable
private fun stateLabel(state: MeasurementState): String = when (state) {
    MeasurementState.SCHEDULED -> stringResource(R.string.state_scheduled)
    MeasurementState.ACTIVE -> stringResource(R.string.state_active)
    MeasurementState.READY_TO_CALCULATE -> stringResource(R.string.state_ready_to_calculate)
    MeasurementState.CALCULATED -> stringResource(R.string.state_calculated)
}
```

- [ ] **Step 4: Write `CreateMeasurementScreen`**

`app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementScreen.kt`:
```kotlin
package com.mbsayar.app.ui.create

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import java.util.Calendar

@Composable
fun CreateMeasurementScreen(
    viewModel: CreateMeasurementViewModel,
    onSaved: () -> Unit
) {
    val startDateState = rememberDatePickerState()
    val startTimeState = rememberTimePickerState()
    val endDateState = rememberDatePickerState()
    val endTimeState = rememberTimePickerState()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.create_title)) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Text(stringResource(R.string.create_start_date))
            DatePicker(state = startDateState)
            Text(stringResource(R.string.create_start_time))
            TimePicker(state = startTimeState)
            Text(stringResource(R.string.create_end_date))
            DatePicker(state = endDateState)
            Text(stringResource(R.string.create_end_time))
            TimePicker(state = endTimeState)

            errorMessage?.let { Text(it) }

            Button(onClick = {
                val start = toEpochMillis(startDateState, startTimeState)
                val end = toEpochMillis(endDateState, endTimeState)
                viewModel.save(start, end) { result ->
                    when (result) {
                        is CreateMeasurementViewModel.SaveResult.Success -> onSaved()
                        is CreateMeasurementViewModel.SaveResult.Invalid -> errorMessage = result.message
                    }
                }
            }) {
                Text(stringResource(R.string.create_save))
            }
        }
    }
}

private fun toEpochMillis(dateState: DatePickerState, timeState: TimePickerState): Long {
    val calendar = Calendar.getInstance()
    dateState.selectedDateMillis?.let { calendar.timeInMillis = it }
    calendar.set(Calendar.HOUR_OF_DAY, timeState.hour)
    calendar.set(Calendar.MINUTE, timeState.minute)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}
```

- [ ] **Step 5: Write `MeasurementDetailScreen`**

`app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailScreen.kt`:
```kotlin
package com.mbsayar.app.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import com.mbsayar.app.data.UsagePermission
import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import com.mbsayar.app.ui.formatBytes
import java.text.DateFormat
import java.util.Date

@Composable
fun MeasurementDetailScreen(
    viewModel: MeasurementDetailViewModel,
    onDeleted: () -> Unit
) {
    val context = LocalContext.current
    val measurement by viewModel.measurement.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.detail_title)) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            measurement?.let { m ->
                Text("${df.format(Date(m.startTime))} → ${df.format(Date(m.endTime))}")

                val state = m.stateAt(System.currentTimeMillis())
                when (uiState) {
                    is DetailUiState.Loading -> CircularProgressIndicator()
                    is DetailUiState.Error -> {
                        Text((uiState as DetailUiState.Error).message)
                        if ((uiState as DetailUiState.Error).message == stringResource(R.string.detail_permission_missing) ||
                            !UsagePermission.isGranted(context)
                        ) {
                            Button(onClick = { context.startActivity(UsagePermission.settingsIntent()) }) {
                                Text(stringResource(R.string.detail_grant_permission))
                            }
                        } else if (state == MeasurementState.READY_TO_CALCULATE) {
                            Button(onClick = { viewModel.calculate() }) {
                                Text(stringResource(R.string.detail_calculate))
                            }
                        }
                    }
                    is DetailUiState.Calculated -> {
                        val result = (uiState as DetailUiState.Calculated).result
                        Text("${stringResource(R.string.detail_mobile_download)}: ${formatBytes(context, result.mobileRxBytes)}")
                        Text("${stringResource(R.string.detail_mobile_upload)}: ${formatBytes(context, result.mobileTxBytes)}")
                        Text("${stringResource(R.string.detail_wifi_download)}: ${formatBytes(context, result.wifiRxBytes)}")
                        Text("${stringResource(R.string.detail_wifi_upload)}: ${formatBytes(context, result.wifiTxBytes)}")
                        Text(
                            stringResource(
                                R.string.detail_covered_window_caveat,
                                df.format(Date(result.coveredStartTime)),
                                df.format(Date(result.coveredEndTime)),
                                df.format(Date(m.startTime)),
                                df.format(Date(m.endTime))
                            )
                        )
                    }
                    is DetailUiState.Idle -> {
                        if (state == MeasurementState.READY_TO_CALCULATE) {
                            Button(onClick = { viewModel.calculate() }) {
                                Text(stringResource(R.string.detail_calculate))
                            }
                        }
                    }
                }

                Button(onClick = { showDeleteConfirm = true }) {
                    Text(stringResource(R.string.detail_delete))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(onDeleted)
                }) { Text(stringResource(R.string.detail_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
```

Note: `"Cancel"` above is a hardcoded string, which violates the Global
Constraint that all text lives in `strings.xml`. Add
`<string name="action_cancel">Cancel</string>` to `strings.xml` in Step 1
above and use `stringResource(R.string.action_cancel)` here instead — this
is called out explicitly so it is not missed during implementation.

- [ ] **Step 6: Write `AboutScreen`**

`app/src/main/java/com/mbsayar/app/ui/about/AboutScreen.kt`:
```kotlin
package com.mbsayar.app.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.BuildConfig
import com.mbsayar.app.R

@Composable
fun AboutScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.about_title)) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Text(stringResource(R.string.app_name))
            Text(stringResource(R.string.version_display, BuildConfig.VERSION_NAME))
        }
    }
}
```

- [ ] **Step 7: Write `Navigation.kt`**

`app/src/main/java/com/mbsayar/app/ui/Navigation.kt`:
```kotlin
package com.mbsayar.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mbsayar.app.AppContainer
import com.mbsayar.app.ui.about.AboutScreen
import com.mbsayar.app.ui.create.CreateMeasurementScreen
import com.mbsayar.app.ui.create.CreateMeasurementViewModel
import com.mbsayar.app.ui.detail.MeasurementDetailScreen
import com.mbsayar.app.ui.detail.MeasurementDetailViewModel
import com.mbsayar.app.ui.list.MeasurementListScreen
import com.mbsayar.app.ui.list.MeasurementListViewModel

private const val ROUTE_LIST = "list"
private const val ROUTE_CREATE = "create"
private const val ROUTE_DETAIL = "detail/{id}"
private const val ROUTE_ABOUT = "about"

@Composable
fun MbSayarNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ROUTE_LIST) {
        composable(ROUTE_LIST) {
            MeasurementListScreen(
                viewModel = MeasurementListViewModel(container.repository),
                onAddClick = { navController.navigate(ROUTE_CREATE) },
                onMeasurementClick = { id -> navController.navigate("detail/$id") }
            )
        }
        composable(ROUTE_CREATE) {
            CreateMeasurementScreen(
                viewModel = CreateMeasurementViewModel(container.repository),
                onSaved = { navController.popBackStack() }
            )
        }
        composable(
            ROUTE_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            MeasurementDetailScreen(
                viewModel = MeasurementDetailViewModel(measurementId = id, repository = container.repository),
                onDeleted = { navController.popBackStack() }
            )
        }
        composable(ROUTE_ABOUT) {
            AboutScreen()
        }
    }
}
```

Note: this wires `ViewModel`s via direct constructor calls inside
`composable {}` rather than a `ViewModelProvider.Factory`, so a
configuration change (e.g. screen rotation) will recreate them rather than
survive it. This is an accepted simplification consistent with "manual
wiring, no DI framework" from the spec — if rotation-survival becomes a
problem during Task 9's manual testing, revisit with a minimal
`viewModel { }` factory lambda (Compose Navigation supports this natively
via `androidx.lifecycle.viewmodel.compose.viewModel` with a factory
parameter); this is noted here rather than pre-solved, since it may not be
an observed problem in practice.

- [ ] **Step 8: Write `MainActivity`**

`app/src/main/java/com/mbsayar/app/MainActivity.kt`:
```kotlin
package com.mbsayar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.mbsayar.app.ui.MbSayarNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MbSayarApplication).container
        setContent {
            MaterialTheme {
                Surface {
                    MbSayarNavHost(container)
                }
            }
        }
    }
}
```

- [ ] **Step 9: Build and run the app**

Run: `.\gradlew.bat assembleDebug`
Expected: `BUILD SUCCESSFUL`. This is the first point in the plan where the
full app should compile end-to-end with no expected failures. If it fails,
fix the actual error before continuing — do not proceed to Task 9 with a
broken build.

- [ ] **Step 10: Commit**

```bash
git add app/src/main/java/com/mbsayar/app app/src/main/res/values/strings.xml
git commit -m "Add Compose screens, navigation, and MainActivity"
```

---

### Task 9: Emulator smoke test (build/UI/permission/Room verification)

**Files:** none created — this task verifies Tasks 1–8 on a running emulator, per spec §3.2 (Approach C).

**Interfaces:** none — this is a manual verification task with commands
to run and expected observations, not code.

- [ ] **Step 1: Check for an existing AVD, create one if absent**

Run:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -list-avds
```
If empty, an AVD must be created. Since `avdmanager` is not confirmed
present in this SDK install (only `platforms`, `build-tools`,
`platform-tools`, `emulator`, `licenses` were confirmed during
brainstorming), create the AVD via Android Studio's Device Manager instead:
open Android Studio → Tools → Device Manager → Create Device → any phone
profile (e.g. Pixel 8) → select a system image for API 29+ (download one
matching minSdk 29 if none is installed; API 34 or newer recommended for a
realistic Usage Access settings UI) → Finish.

- [ ] **Step 2: Start the emulator**

Run:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd <avd_name_from_step_1>
```
Expected: emulator window opens and boots to the home screen.

- [ ] **Step 3: Confirm `adb` sees the device**

Run:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
```
Expected: one device listed with state `device` (not `offline`).

- [ ] **Step 4: Install and launch the app**

Run:
```powershell
.\gradlew.bat installDebug
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am start -n com.mbsayar.app/.MainActivity
```
Expected: app launches on the emulator without crashing, showing the empty
measurement list (per Task 8 Step 3's empty state).

- [ ] **Step 5: Manual flow verification (Create → Detail → Calculate → Delete)**

On the emulator: tap the add button, pick a start date/time in the past and
an end date/time also in the past (so the period is immediately
`READY_TO_CALCULATE`), tap Save. Confirm the new measurement appears in the
list with the "Ready to Calculate" label. Tap it to open Detail. Confirm
the Calculate button is visible. Tap Calculate — if a Usage Access
permission prompt/redirect appears, follow it via Settings, return, and
tap Calculate again. Confirm the loading state ("Calculating network
usage…") appears briefly, then the result screen shows four byte values
(likely all zero or near-zero on an emulator — that is expected, since
emulators do not generate real mobile traffic) and the covered-window
caveat text. Tap Delete, confirm the confirmation dialog appears, confirm
deletion, and confirm the app returns to the list with the measurement
removed.

Record the actual outcome of each sub-step here as it's performed — if any
step deviates (crash, wrong text, missing button), that is a bug to fix
before this task is considered complete, not a note to defer.

- [ ] **Step 6: Confirm Room persistence survives process death**

Run:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am force-stop com.mbsayar.app
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am start -n com.mbsayar.app/.MainActivity
```
Expected: any measurement created in Step 5 and not yet deleted still
appears in the list (PRD §22, App Restart Test — approximated here via
force-stop rather than a full device restart, per spec §3.2's emulator
scope).

- [ ] **Step 7: Run the full unit test suite**

Run: `.\gradlew.bat testDebugUnitTest`
Expected: all tests from Tasks 2, 4, 5, 7 pass — no regressions.

- [ ] **Step 8: Run the instrumented test suite**

Run: `.\gradlew.bat connectedDebugAndroidTest`
Expected: `MeasurementDaoTest` (Task 3) passes on the running emulator.

- [ ] **Step 9: Record results — no commit**

This task produces no file changes, so there is nothing to commit. If
Step 5 or Step 6 surfaced a bug, fix it as an amendment to the relevant
earlier task (with its own test, its own commit), then re-run this task's
steps from Step 4.

---

### Task 10: Real-device accuracy verification (PRD §19)

**Files:** none created — this task requires the user's physical Android phone (minSdk 29+), which the emulator cannot substitute for, per spec §3.2.

**Interfaces:** none — manual verification task.

- [ ] **Step 1: Install on the physical device**

With the phone connected via USB (USB debugging enabled) or via a signed
APK transferred manually:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
.\gradlew.bat installDebug
```
Expected: device listed, app installs successfully.

- [ ] **Step 2: Grant Usage Access**

Launch the app, create a measurement whose period has already ended, open
its detail screen, tap Calculate, follow the permission prompt to Settings,
grant Usage Access for MB Sayar, return to the app, tap Calculate again.
Expected: a result is returned (not `PermissionMissing`).

- [ ] **Step 3: Repeatability test (PRD §19)**

Create a measurement for a period that has already fully elapsed. Tap
Calculate. Record the four byte values. Do not delete the record — CALCULATED
is terminal, so recalculation isn't possible on the same record; instead,
create a second measurement with the identical start/end timestamps and
calculate it too. Expected: both measurements report the same four byte
values (within Android's own internal consistency — exact equality
expected, since both queries hit the same finished, non-overlapping-future
period).

- [ ] **Step 4: Mobile-only test (PRD §19)**

Disable Wi-Fi, enable mobile data. Create a measurement starting now,
ending a few minutes later. Generate network traffic (browse, load an app).
Wait for the period to end. Calculate. Expected: Mobile totals > 0, Wi-Fi
totals ≈ 0.

- [ ] **Step 5: Wi-Fi-only test (PRD §19)**

Disable mobile data, connect to Wi-Fi. Repeat Step 4's measurement pattern.
Expected: Wi-Fi totals > 0, Mobile totals ≈ 0.

- [ ] **Step 6: Controlled transfer test (PRD §19)**

Create a measurement window, download a known-size file (e.g. 100 MB) during
it, wait for the period to end, calculate. Expected: the relevant RX value
increases by roughly the file size or more (HTTP/TLS/TCP overhead is
expected to inflate it somewhat, per spec). Repeat for upload with a
known-size file, expecting the TX value to increase similarly.

- [ ] **Step 7: Android Settings comparison (PRD §19)**

For one of the completed measurements above, open Android Settings → Network
& internet → Data usage (path may vary by Android version/OEM skin) and
compare its reported usage for the same time window against MB Sayar's
result. Expected: reasonably consistent, with any discrepancy explained by
the covered-window caveat shown on MB Sayar's detail screen (spec §2, §4).

- [ ] **Step 8: Record outcomes**

Document the actual observed values and any discrepancies from Steps 3–7.
This task has no code changes and no commit. If any test reveals a genuine
bug (not merely the expected bucket-alignment overhang), that is grounds to
return to the relevant task, fix it with a test, and re-run from Task 9
Step 7 (unit tests) forward before re-attempting this task.

---

## Post-plan cleanup (not a task — a note)

`_prd_extract.txt` in the repository root is a temporary artifact from
brainstorming, not part of the app. Delete it or move it into `docs/`
before considering this plan fully wrapped up — this was flagged during
brainstorming and deferred to end-of-work per the user's earlier
instruction; it is not itself a plan task because it has no test cycle and
no reviewer gate.
