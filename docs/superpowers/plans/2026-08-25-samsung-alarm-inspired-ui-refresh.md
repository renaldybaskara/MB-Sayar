# Samsung-alarm-inspired UI Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Refresh MB Sayar’s Create, List, and Detail screens into a simple, light, Samsung-alarm-inspired experience with clear type, deliberate text alignment, direct time entry, and readable measurement states.

**Architecture:** Keep Compose navigation, ViewModels, Room data, and the calculation flow unchanged. Add one pure time-input parser for direct-entry validation, one pure list-presentation mapper for the four status states, and a shared Compose light theme. Screens consume those focused units but retain their existing navigation callbacks.

**Tech Stack:** Kotlin 2.3.10, Jetpack Compose Material 3 (BOM 2026.08.00), Android SDK 37, minSdk 29, JUnit 4, Kotlin Coroutines tests.

**Spec:** docs/superpowers/specs/2026-08-25-samsung-alarm-inspired-ui-design.md

## Global Constraints

- Preserve all existing data, navigation, repository, permission, calculation, and end-after-start validation behavior.
- Light mode only. Use Android’s bundled Roboto system typeface; add no custom font, Samsung branding, or Samsung assets.
- Use a near-white background, charcoal text, pale surfaces, one restrained blue/lilac accent, rounded components, 8dp spacing, 20–24dp outer padding, 16dp card padding, and 48dp minimum touch targets.
- Center only time selection, empty-state content, and primary-action content. Keep dates, labels, state chips, supporting copy, and data values start-aligned.
- Use these exact List labels: Inactive, On progress, Ready to calculate, and Done calculating.
- Put every visible string in app/src/main/res/values/strings.xml.
- Do not overwrite, discard, or stage unrelated pre-existing user changes. Reconcile the existing untracked WheelTimePicker.kt and DateSummaryRow.kt into the refresh.

---

### Task 1: Add direct time-entry parsing with JVM tests

**Files:**
- Create: app/src/main/java/com/mbsayar/app/ui/create/TimeOfDayInput.kt
- Create: app/src/test/java/com/mbsayar/app/ui/create/TimeOfDayInputTest.kt

**Interfaces:**
- Produces data class TimeOfDay(val hour: Int, val minute: Int) and fun parseTimeOfDay(hourText: String, minuteText: String): TimeOfDay?.
- Consumed by WheelTimePicker in Task 3. A valid value replaces the screen’s selected hour/minute; invalid input returns null and changes no selected time.

- [ ] **Step 1: Write the failing parser test**

~~~kotlin
class TimeOfDayInputTest {
    @Test fun parsesZeroPadded24HourTime() {
        assertEquals(TimeOfDay(6, 5), parseTimeOfDay("06", "05"))
    }

    @Test fun rejectsValuesOutsideA24HourClock() {
        assertNull(parseTimeOfDay("24", "00"))
        assertNull(parseTimeOfDay("10", "60"))
        assertNull(parseTimeOfDay("", "05"))
        assertNull(parseTimeOfDay("ab", "05"))
    }
}
~~~

- [ ] **Step 2: Run the focused test and verify it fails**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.create.TimeOfDayInputTest

Expected: compilation fails because TimeOfDay and parseTimeOfDay do not exist.

- [ ] **Step 3: Implement the minimal parser**

~~~kotlin
package com.mbsayar.app.ui.create

data class TimeOfDay(val hour: Int, val minute: Int)

fun parseTimeOfDay(hourText: String, minuteText: String): TimeOfDay? {
    val hour = hourText.toIntOrNull() ?: return null
    val minute = minuteText.toIntOrNull() ?: return null
    return TimeOfDay(hour, minute).takeIf { hour in 0..23 && minute in 0..59 }
}
~~~

- [ ] **Step 4: Re-run the focused test**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.create.TimeOfDayInputTest

Expected: PASS.

- [ ] **Step 5: Commit**

~~~powershell
git add app/src/main/java/com/mbsayar/app/ui/create/TimeOfDayInput.kt app/src/test/java/com/mbsayar/app/ui/create/TimeOfDayInputTest.kt
git commit -m "feat: validate direct time entry"
~~~

### Task 2: Establish the shared light visual system

**Files:**
- Create: app/src/main/java/com/mbsayar/app/ui/MbSayarTheme.kt
- Modify: app/src/main/java/com/mbsayar/app/MainActivity.kt
- Create: app/src/androidTest/java/com/mbsayar/app/ui/MbSayarThemeSmokeTest.kt

**Interfaces:**
- Produces @Composable fun MbSayarTheme(content: @Composable () -> Unit).
- MainActivity consumes the theme around the existing Surface and MbSayarNavHost; all screens inherit it.

- [ ] **Step 1: Write the failing theme smoke test**

~~~kotlin
@RunWith(AndroidJUnit4::class)
class MbSayarThemeSmokeTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Test fun rendersContentInTheLightTheme() {
        composeTestRule.setContent { MbSayarTheme { Text("Theme content") } }
        composeTestRule.onNodeWithText("Theme content").assertExists()
    }
}
~~~

- [ ] **Step 2: Run the instrumentation test and verify it fails**

Run: ./gradlew.bat connectedDebugAndroidTest --tests com.mbsayar.app.ui.MbSayarThemeSmokeTest

Expected: compilation fails because MbSayarTheme does not exist. If no emulator/device is connected, retain the test and use assembleDebug as the local compilation check.

- [ ] **Step 3: Implement the fixed light theme and install it**

Create a non-dynamic lightColorScheme with explicit background, surface, onSurface, primary, and error colours. Use Material 3’s default Roboto-based typography; set screen titles to 24sp Medium, picker selection to 56sp Regular, key values to 18–20sp Medium, and labels/actions to 14–16sp. Replace MainActivity’s MaterialTheme block with MbSayarTheme and set Surface’s color to MaterialTheme.colorScheme.background.

- [ ] **Step 4: Verify**

Run: ./gradlew.bat assembleDebug

Expected: BUILD SUCCESSFUL.

If a device is available, also run: ./gradlew.bat connectedDebugAndroidTest --tests com.mbsayar.app.ui.MbSayarThemeSmokeTest

Expected: PASS.

- [ ] **Step 5: Commit**

~~~powershell
git add app/src/main/java/com/mbsayar/app/ui/MbSayarTheme.kt app/src/main/java/com/mbsayar/app/MainActivity.kt app/src/androidTest/java/com/mbsayar/app/ui/MbSayarThemeSmokeTest.kt
git commit -m "feat: add MB Sayar light theme"
~~~

### Task 3: Finish the Create Measurement experience

**Files:**
- Modify: app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementScreen.kt
- Modify: app/src/main/java/com/mbsayar/app/ui/create/WheelTimePicker.kt
- Modify: app/src/main/java/com/mbsayar/app/ui/create/DateSummaryRow.kt
- Modify: app/src/main/res/values/strings.xml
- Test: app/src/test/java/com/mbsayar/app/ui/create/TimeOfDayInputTest.kt

**Interfaces:**
- Consumes parseTimeOfDay(hourText, minuteText): TimeOfDay? from Task 1.
- Keeps CreateMeasurementScreen(viewModel, onSaved) and WheelTimePicker(hour, minute, onHourChange, onMinuteChange, modifier).
- A successful manual entry calls onHourChange(parsed.hour) and onMinuteChange(parsed.minute), then returns to the wheel; invalid/incomplete entry displays an error and does not update either selected value.

- [ ] **Step 1: Extend the parser test for whitespace and one-digit input**

~~~kotlin
@Test fun trimsDirectInputAndAcceptsOneDigitFields() {
    assertEquals(TimeOfDay(6, 5), parseTimeOfDay(" 6 ", "5 "))
}
~~~

- [ ] **Step 2: Run the focused test and verify it fails**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.create.TimeOfDayInputTest

Expected: the new whitespace case fails because Task 1's parser does not trim
the fields yet.

- [ ] **Step 3: Implement the Create visual refresh and direct-entry mode**

First change parseTimeOfDay to trim each field before toIntOrNull. Then keep the three-row center-snapping hour/minute wheel. Its selected row is centered, 56sp Regular and high contrast; adjacent values are muted. Add a 48dp tap target on the selected time that shows two numeric OutlinedTextFields, labelled Hour and Minute, with KeyboardType.Number and an explicit Done action. Use parseTimeOfDay on Done. Add resource-backed error text, content descriptions, and the visible strings Edit time, Enter time, Hour, Minute, and Invalid time. Keep Start and End as rounded cards with 24dp outer page padding, 16dp internal padding, a 24sp Medium start-aligned heading, centered picker, and start-aligned date row. Clear the end-before-start error whenever a date or time changes. Keep the date picker as a rounded ModalBottomSheet with Cancel and Done actions, a 48dp row, start-aligned date, and end-aligned calendar affordance. Make Save measurement the only full-width rounded primary bottom action.

- [ ] **Step 4: Run focused verification**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.create.TimeOfDayInputTest; ./gradlew.bat assembleDebug

Expected: test PASS and BUILD SUCCESSFUL.

- [ ] **Step 5: Smoke-check Create on an emulator/device**

Verify the wheel stays centered; manual 06:05 commits; 24:00 and 10:60 do not; the date sheet exposes Cancel/Done; Save remains easy to reach; an end-before-start period still reports the existing validation copy.

- [ ] **Step 6: Commit**

~~~powershell
git add app/src/main/java/com/mbsayar/app/ui/create/CreateMeasurementScreen.kt app/src/main/java/com/mbsayar/app/ui/create/WheelTimePicker.kt app/src/main/java/com/mbsayar/app/ui/create/DateSummaryRow.kt app/src/main/java/com/mbsayar/app/ui/create/TimeOfDayInput.kt app/src/test/java/com/mbsayar/app/ui/create/TimeOfDayInputTest.kt app/src/main/res/values/strings.xml
git commit -m "feat: improve measurement time selection"
~~~

### Task 4: Redesign List cards and map all four statuses

**Files:**
- Create: app/src/main/java/com/mbsayar/app/ui/list/MeasurementStatusPresentation.kt
- Create: app/src/test/java/com/mbsayar/app/ui/list/MeasurementStatusPresentationTest.kt
- Modify: app/src/main/java/com/mbsayar/app/ui/list/MeasurementListScreen.kt
- Modify: app/src/main/res/values/strings.xml

**Interfaces:**
- Produces enum class MeasurementStatusPresentation with INACTIVE, ON_PROGRESS, READY_TO_CALCULATE, and DONE_CALCULATING, plus fun MeasurementState.toPresentation(): MeasurementStatusPresentation.
- The List consumes the enum to select resource text and chip treatment. Domain MeasurementState remains unchanged.

- [ ] **Step 1: Write the failing state-presentation test**

~~~kotlin
@Test fun mapsEveryDerivedStateToItsListPresentation() {
    assertEquals(INACTIVE, SCHEDULED.toPresentation())
    assertEquals(ON_PROGRESS, ACTIVE.toPresentation())
    assertEquals(READY_TO_CALCULATE, READY_TO_CALCULATE.toPresentation())
    assertEquals(DONE_CALCULATING, CALCULATED.toPresentation())
}
~~~

- [ ] **Step 2: Run the focused test and verify it fails**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.list.MeasurementStatusPresentationTest

Expected: compilation fails because the enum and extension do not exist.

- [ ] **Step 3: Implement the mapper and List layout**

Implement the four-case exhaustive when mapping. Update strings to exactly Inactive, On progress, Ready to calculate, and Done calculating. Add a 24sp Measurements heading, roomy rounded cards, and a centered empty state with a helpful message and primary add action. Give each card a start-aligned 18–20sp Medium time range and a compact status chip. Use a low-contrast tone for inactive/on-progress/done and the accent tone for ready-to-calculate. Preserve existing card click, About, and add callbacks.

- [ ] **Step 4: Verify**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.list.MeasurementStatusPresentationTest; ./gradlew.bat assembleDebug

Expected: test PASS and BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

~~~powershell
git add app/src/main/java/com/mbsayar/app/ui/list/MeasurementStatusPresentation.kt app/src/test/java/com/mbsayar/app/ui/list/MeasurementStatusPresentationTest.kt app/src/main/java/com/mbsayar/app/ui/list/MeasurementListScreen.kt app/src/main/res/values/strings.xml
git commit -m "feat: clarify measurement list states"
~~~

### Task 5: Simplify Detail calculation and results

**Files:**
- Modify: app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailScreen.kt
- Modify: app/src/main/res/values/strings.xml
- Test: app/src/test/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModelTest.kt

**Interfaces:**
- Retains MeasurementDetailScreen(viewModel, onDeleted), DetailUiState, calculation behavior, Settings deep link, and delete callback.
- Consumes only existing Measurement, UsageResult, stateAt, and formatBytes APIs; no repository/ViewModel behavior changes.

- [ ] **Step 1: Add the calculated-terminal-state regression test**

Create an entity with a non-null UsageResult, construct MeasurementDetailViewModel with its existing fake repository, then assert uiState.value is DetailUiState.Calculated. This protects the no-recalculate behavior before a layout-only change.

- [ ] **Step 2: Run the focused ViewModel suite for baseline behavior**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.detail.MeasurementDetailViewModelTest

Expected: PASS, including the new calculated-state regression.

- [ ] **Step 3: Recompose Detail without changing behavior**

Make the range/status summary a rounded start-aligned card. For Idle and retryable errors when READY_TO_CALCULATE, show one full-width filled Calculate action. For Loading, retain the existing spinner/message and expose no second Calculate action. For Calculated, render separate Mobile and Wi-Fi cards: a key total followed by start-aligned Download and Upload rows. Keep the covered-window explanation in a quieter supporting surface. Preserve the permission Settings action. Place Delete after all primary content as a visibly separated outlined/text destructive action and retain the confirmation dialog. Add resource strings only for new headings and labels.

- [ ] **Step 4: Verify**

Run: ./gradlew.bat testDebugUnitTest --tests com.mbsayar.app.ui.detail.MeasurementDetailViewModelTest; ./gradlew.bat assembleDebug

Expected: test PASS and BUILD SUCCESSFUL.

- [ ] **Step 5: Smoke-check Detail on an emulator/device**

Verify scheduled/on-progress records have no Calculate action; ready records have exactly one; permission-missing records retain the Settings action; calculated records contain both result cards and no Calculate action; Delete still asks for confirmation.

- [ ] **Step 6: Commit**

~~~powershell
git add app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailScreen.kt app/src/main/java/com/mbsayar/app/ui/detail/MeasurementDetailViewModelTest.kt app/src/main/res/values/strings.xml
git commit -m "feat: simplify measurement results"
~~~

### Task 6: Verify the finished application and UX consistency

**Files:**
- Modify only a file named in Tasks 1–5 if a verification failure exposes a defect.

**Interfaces:**
- Verifies the finished UI preserves existing behavior and the approved visual system.

- [ ] **Step 1: Run all JVM tests**

Run: ./gradlew.bat testDebugUnitTest

Expected: PASS for domain, repository, network source, direct-entry, list-presentation, and detail tests.

- [ ] **Step 2: Build the debug APK**

Run: ./gradlew.bat assembleDebug

Expected: BUILD SUCCESSFUL and an APK under app/build/outputs/apk/debug/.

- [ ] **Step 3: Run instrumentation tests when a device/emulator is connected**

Run: ./gradlew.bat connectedDebugAndroidTest

Expected: PASS, including MbSayarThemeSmokeTest. If no device is connected, state that this test could not run and retain JVM/build evidence.

- [ ] **Step 4: Inspect the final screens**

Confirm light-only theme, Roboto type scale, centered selected picker time, start-aligned information text, 48dp controls, direct/wheel time selection, date Cancel/Done, all four List chips, and the ready/loading/calculated Detail states.

- [ ] **Step 5: Commit remediation only if there were fixes**

~~~powershell
git add <only-files-corrected-during-verification>
git commit -m "fix: polish measurement UI"
~~~

Do not create an empty commit. Do not stage unrelated pre-existing files.
