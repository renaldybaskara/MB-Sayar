# MB Sayar — Design

**Status:** Approved by user, pending written-spec review
**Source:** `MB Sayar PRD.pdf` (18 pages, extracted in full during brainstorming)
**Path:** Architectural (new project, no existing code)

## 1. Product summary

MB Sayar is a single-module Android app that lets a user define a measurement
period (start date/time, end date/time — may start in the future, may span
multiple days) and, once that period has ended, manually trigger a
calculation of total device network usage during that exact period, split
into Mobile download/upload and Wi-Fi download/upload. There is no backend,
no per-app breakdown, and no background service — everything is local,
Room-persisted, and triggered on demand.

Application identity, taken verbatim from the PRD and not to be altered:

- `applicationId` = `com.mbsayar.app`
- `versionCode` = `1`, `versionName` = `"1.1.26"`
- App name resource: `MB Sayar`
- User-facing version string: `MB Sayar V1.1.26` (a formatted string —
  `"MB Sayar V%s"` applied to `BuildConfig.VERSION_NAME` — not the raw
  `versionName` printed alone, since the PRD's on-screen example has a `V`
  prefix that `versionName` itself does not contain)

## 2. Known platform limitation (accepted, not worked around)

`NetworkStatsManager` does not slice partial buckets. A query for an
arbitrary range returns every bucket that *overlaps* the range, so results
can extend earlier and later than the requested `[startTime, endTime)`. This
was confirmed via public documentation and developer reports (e.g. a
documented case where a query for 02:00–02:15 returns usage starting at
01:30, because that is where the underlying bucket begins). This means PRD
§8's instruction to query "exactly" the configured range is not achievable
on the platform as stated.

**Decision:** report this honestly rather than hide or design around it.
The app queries the configured range, and the detail screen additionally
shows the *actual* window Android's statistics covered (see §4, Approach 2).
If the covered window differs from the requested one, the user sees both
numbers and can judge the discrepancy themselves. §19's repeatability
requirement is unaffected — the same query against the same finished period
always returns the same bucket set. §18's "use native accounting, don't
estimate" requirement is also unaffected; this is a precision disclosure,
not an estimation.

## 3. Decisions locked with the user

1. **Bucket-alignment caveat placement:** on the Detail screen, next to the
   calculated result — not on the About screen.
2. **Build and verification:** SDK + emulator for build/UI/permission/Room
   smoke-testing; real device for PRD §19's accuracy tests (mobile-only,
   Wi-Fi-only, controlled transfer, Android Settings comparison), since an
   emulator cannot produce genuine mobile-vs-Wi-Fi traffic. The user is
   installing the Android SDK themselves; the toolchain (`sdkmanager`,
   platform, build-tools, `adb`) must be re-verified before it's relied on,
   not assumed present.
3. **minSdk = 29** (Android 10). Below API 29, device-wide mobile queries
   historically required the SIM subscriber ID (via `READ_PHONE_STATE`);
   from API 29 that ID is privileged/unavailable to normal apps, so `null`
   is passed and the platform aggregates across all subscribers. minSdk 29
   keeps this to one code path and means Usage Access is the *only*
   permission the app ever requests, matching PRD §14. `targetSdk` is
   pinned to the newest stable platform the installed SDK provides — the
   exact number is read from the SDK at implementation time, not decided
   here.
4. **CALCULATED is terminal.** No recalculation UI. Rationale: the query
   range is fixed at creation time, so re-running it cannot produce a
   *better* answer (§19 says it returns the same result), and Android ages
   out old network-statistics history — a recalculation weeks later can
   only return the same value or a worse, lossier one as buckets are
   purged. A *failed* calculation is a different case: it leaves the record
   in `READY_TO_CALCULATE` (nothing is persisted on failure) and the
   existing Calculate button is simply tapped again.
5. **No cap on saved records.** PRD §12's "~5 records" is treated as a
   scale expectation, not a hard limit — §28's acceptance criteria only
   require that multiple records can be saved. The list is a plain
   scrolling column with no search, sort, filter, or pagination.
6. **UI language: English only.** Every string lives in `strings.xml` so a
   translation is a drop-in file later, not a code change.

## 4. Query approach: report the covered window (Approach 2)

Two API options were considered:

- `querySummaryForDevice(type, subscriberId, start, end)` returns one
  pre-aggregated bucket for the whole range — simplest, but discards the
  information needed to explain any discrepancy against the requested
  range or against Android's own Data Usage screen (PRD §19).
- `querySummary(type, subscriberId, start, end)` returns the individual
  buckets covering the range. Summing their RX/TX gives the same totals,
  and tracking the earliest bucket start and latest bucket end gives the
  actual covered window — turning the §2 caveat into a stated fact instead
  of a vague disclaimer.

**Decision: `querySummary`, with the app doing the bucket summation.**
This is more code (one class, unit-tested against a fake bucket list) and
two extra persisted timestamps, but it is the only option that makes a
mismatch against Android Settings diagnosable rather than merely expected.
If, on real-device testing, bucket boundaries turn out to be clamped to the
requested range rather than extending beyond it, the covered-window fields
simply equal the requested range and the caveat naturally goes quiet — no
redesign needed, since this is a graceful degradation of Approach 2 to
Approach 1's behavior.

## 5. Data model

One Room entity. No `status` column — this is a deliberate deviation from
PRD §11's suggested entity, made necessary by a direct conflict between
§11 (persist `status`) and §20 (state is derived dynamically from the
current time, with no scheduler to keep a persisted status fresh). A stored
status would go stale the instant the clock crosses `endTime`, and keeping
it current is exactly the scheduler §20 rules out. State is therefore
always computed at read time from timestamps.

```kotlin
@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,        // epoch millis, inclusive
    val endTime: Long,          // epoch millis, exclusive
    val createdAt: Long,
    @Embedded(prefix = "result_") val result: UsageResult?  // null until calculated
)

data class UsageResult(
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val wifiRxBytes: Long,
    val wifiTxBytes: Long,
    val coveredStartTime: Long,  // earliest bucket start Android actually returned
    val coveredEndTime: Long,    // latest bucket end
    val calculatedAt: Long
)
```

`UsageResult` is grouped as a single nullable `@Embedded` object rather than
seven nullable columns, so "has a complete result" vs. "has no result" is
the only representable state — Room treats the embedded object as null when
all of its columns are null. Seven independent nullable columns would allow
nonsensical partial states (e.g. mobile bytes present but no
`calculatedAt`).

State derivation (pure function, no I/O, fully unit-testable):

```kotlin
fun Measurement.stateAt(now: Long): MeasurementState = when {
    result != null   -> CALCULATED          // terminal, checked first
    now >= endTime   -> READY_TO_CALCULATE
    now >= startTime -> ACTIVE
    else             -> SCHEDULED
}
```

This is PRD §6/§20 exactly. Design notes:

- **Instants, not wall-clock-plus-zone.** The user picks local date/time in
  the Create screen; it is converted to epoch millis using the device's
  current zone at creation time and stored as an instant.
  `NetworkStatsManager` queries in instants, so no conversion is needed at
  calculation time. Trade-off accepted: if the device's timezone changes or
  DST shifts between creation and display, the *displayed* local time is
  recomputed from the fixed instant and may render differently than what
  was typed — the instant is authoritative, not the original wall-clock
  string.
- **Half-open range**, `[startTime, endTime)`. `now >= endTime` means the
  period has finished; a period ending at 18:00 does not overlap one
  starting at 18:00.

## 6. Architecture

```
Compose UI  →  ViewModel (StateFlow)  →  Repository  →  Room DAO
                                              ↓
                                      NetworkStatsManager wrapper
```

Single Gradle module (`:app`), manually wired (an `AppContainer` built in
`Application.onCreate` constructs the database, the network source, and the
repository — no Hilt/DI framework). No repository interface: there is
exactly one implementation, and tests use Room's in-memory database rather
than a fake, so an interface has no current consumer. This was chosen over
a multi-module clean-architecture split because every feature that split
would prepare for — per-app measurement, per-SIM breakdown, export — is
explicitly out of scope per PRD §25; module boundaries drawn for a shape the
product may never take would be paid for without being used.

```
data/
  MeasurementEntity.kt, UsageResult.kt
  MeasurementDao.kt
  AppDatabase.kt
  NetworkUsageSource.kt      // wraps NetworkStatsManager, sums buckets
  MeasurementRepository.kt
domain/
  MeasurementState.kt        // enum + stateAt()
ui/
  list/     MeasurementListScreen.kt, MeasurementListViewModel.kt
  create/   CreateMeasurementScreen.kt, CreateMeasurementViewModel.kt
  detail/   MeasurementDetailScreen.kt, MeasurementDetailViewModel.kt
  about/    AboutScreen.kt
  Navigation.kt              // Compose Navigation graph, 4 routes
MainActivity.kt
MbSayarApplication.kt         // builds AppContainer
```

`NetworkUsageSource` is the sole class that touches `NetworkStatsManager`:

```kotlin
class NetworkUsageSource(private val statsManager: NetworkStatsManager) {
    suspend fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary
}

data class BucketSummary(
    val rxBytes: Long,
    val txBytes: Long,
    val coveredStart: Long,  // falls back to requested `start` if no buckets returned
    val coveredEnd: Long
)
```

Called on `Dispatchers.IO` (the query blocks), once for `TYPE_MOBILE` and
once for `TYPE_WIFI`, per calculation. `MeasurementRepository.calculate(id)`
runs both sequentially and does not catch exceptions from either call — if
the mobile query succeeds and the Wi-Fi query then throws, the exception
propagates uncaught out of `calculate(id)`, no partial `UsageResult` is ever
constructed, and no Room write is attempted. The caller (§7) maps any such
exception to `CalculationResult.Failed`. Only when both queries return
successfully is a `UsageResult` combined and persisted, in a single Room
transaction — so a calculation either fully succeeds and is fully persisted,
or nothing is written at all.

## 7. Calculation flow and error handling

Follows PRD §7 exactly: tap Calculate → validate → loading → query → store
→ display.

```kotlin
sealed interface CalculationResult {
    data class Success(val result: UsageResult) : CalculationResult
    data object PeriodNotFinished : CalculationResult
    data object PermissionMissing : CalculationResult
    data object StatsUnavailable : CalculationResult
    data object Failed : CalculationResult
}
```

Mapped to PRD §24's exact copy:

| Case | Message |
|---|---|
| `PeriodNotFinished` | "Measurement period has not finished yet." |
| `PermissionMissing` | "Usage Access permission is required." |
| `StatsUnavailable` | "Network usage data is unavailable for this period." |
| `Failed` | "Unable to calculate network usage. Please try again." |

The detail screen holds one `StateFlow<UiState>` with four cases:

- `Idle` — Calculate button visible (state is `READY_TO_CALCULATE`)
- `Loading` — PRD §17's exact copy, "Calculating network usage..." with a
  spinner; the button is disabled so a second tap cannot start a concurrent
  query
- `Calculated` — the four byte totals plus the covered-window caveat from
  §2/§4
- `Error(message)` — the message from the table above, button re-enabled
  for retry

Usage Access is checked via `AppOpsManager` *before* querying, not by
catching an exception — `NetworkStatsManager` silently returns empty/zero
data without the permission rather than throwing, so an unchecked query
would misreport as "zero usage" instead of surfacing `PermissionMissing`.
Missing permission routes to `Settings.ACTION_USAGE_ACCESS_SETTINGS`, per
PRD §9/§14.

Per decision #4 in §3, any failure leaves the record in
`READY_TO_CALCULATE` — nothing is written to Room unless the full
calculation (both network types) succeeds — so retry is always safe.

## 8. Screens

Four screens, four Compose Navigation routes, matching PRD §15:

- **List** — app name, scrolling column of measurement cards (period +
  derived state badge + result summary if `CALCULATED`), FAB to add, tap to
  open detail. No cap, no search/sort/filter (decision #5).
- **Create** — four pickers (start date, start time, end date, end time)
  via Compose Material3 `DatePicker`/`TimePicker`, "Save Measurement"
  button, inline validation for PRD §16 ("End time must be later than
  start time.").
- **Detail** — start/end date-time, derived state, Calculate button when
  `READY_TO_CALCULATE` (with the `Loading`/`Error` states from §7), results
  plus covered-window caveat when `CALCULATED`, Delete with a confirmation
  dialog per PRD §13.
- **About** — app name and the `MB Sayar V1.1.26` version string (§1).

## 9. Explicit deviations from the PRD (summary)

1. No `status` column persisted (§11 vs. §20 conflict — resolved in favor
   of §20's dynamic derivation).
2. PRD §12's "~5 records" is not enforced as a limit.
3. §8's "queries exactly" is honored as "queries the configured range and
   reports what was actually covered," since exact-range querying is not
   achievable on the platform (§2).

## 10. Out of scope (unchanged from PRD §25)

Per-app measurement, per-SIM measurement, live/packet-level monitoring,
VPN-based monitoring, automatic/scheduled calculation, WorkManager,
notifications, export, cloud sync, multi-device sync, authentication,
backend, iOS/web, Google Play publishing.
