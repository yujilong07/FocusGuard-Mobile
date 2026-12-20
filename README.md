<div align="center">

# FocusGuard

**Minimalist OLED Android launcher & behavioral friction engine designed to help users break impulsive app usage loops.**

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.02.01-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84?style=flat-square&logo=android&logoColor=black)
![Target SDK](https://img.shields.io/badge/Target%20SDK-37-3DDC84?style=flat-square&logo=android&logoColor=black)
![Room](https://img.shields.io/badge/Room-v5%20(SQLite)-00E676?style=flat-square)
![Tests](https://img.shields.io/badge/Unit%20Tests-33%20passing-00E676?style=flat-square)
![Architecture](https://img.shields.io/badge/Offline--First-GraphQL%20%26%20Backup-1C1C1E?style=flat-square)

</div>

---

FocusGuard replaces your Android home screen with a distraction-free OLED interface and intercepts restricted apps **regardless of how they are opened** — from the launcher, Recents, notifications, or deep links. Instead of acting like a rigid parental lock, it introduces calibrated behavioral friction: a tamper-resistant pause before opening, a 24-hour cooldown on relaxing rules, constructive app replacements, batched notification digests, offline-first backup & restore, and automated background sync with a Spring Boot backend.

> **Note:** The app supports both Ukrainian (`uk`) and English (`en`) localizations.

---

## Preview & UI Demo

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/launcher-navigation.gif" width="210" alt="OLED Launcher & Letter Index" /><br />
      <sub><b>OLED Launcher & Letter Index</b><br />Battery arc clock, live today stats, quick access & tactile A–Z/А–Я scrub bar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/delay-interception.gif" width="210" alt="Monotonic Delay Interception" /><br />
      <sub><b>Mindful Waiting Screen</b><br />Monotonic countdown; Back, Home, or screen-off logs a voluntary refusal</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/block-and-replacement.gif" width="210" alt="Block Screen & Replacement" /><br />
      <sub><b>Block & Replacement CTA</b><br />Access windows, daily limits, and one-tap redirection to a healthy alternative</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/rules-asymmetry-digest.gif" width="240" alt="Analytics, Backup & Update" /><br />
      <sub><b>Analytics, Backup & Updates</b><br />Advanced usage charts, JSON configuration backup, and in-app updates</sub>
    </td>
  </tr>
</table>

---

## Core Philosophy

FocusGuard is designed around behavioral friction rather than hard lockouts (inspired by research on friction-based interventions such as *Grüning et al., PNAS 2023*):

- **Effortless Refusal:** Leaving the waiting screen via *Back*, *Home*, app switching, or turning the screen off immediately ends the attempt and records a voluntary refusal (`DECLINED_ON_DELAY`).
- **24-Hour Settings Asymmetry:** Rules are set in calm moments. Making a rule **stricter** applies immediately; **weakening or deleting** a rule enters a 24-hour pending queue (`pending_rule_changes`) so impulse decisions cannot bypass past commitments.
- **Constructive Redirection:** When an app is blocked (by mode, schedule window, or daily limit), FocusGuard surfaces a pre-selected replacement app (e.g., Notes or an e-reader) instead of a dead end.
- **Zero Guilt, Pure Numbers:** Today's metrics and the 7-day report present factual counts, refusal ratios, and usage trends without moralizing prompts.
- **100% Offline-First with Optional Cloud Sync:** All rules, usage calculations, and access events live locally in Room. Optional background synchronization with a Spring Boot backend via GraphQL API (`AccessSyncWorker`) and JSON backup/restore.

---

## Detailed Feature Breakdown

### 1. 3-Page OLED Launcher (`HorizontalPager`)
- **Home Page (`HomeScreen`):** Custom `Canvas` clock encircled by a live battery arc (turns `#00E676` while charging, `#FF453A` at ≤ 15%), quick dialer/camera corners, and three tappable daily metric cards (*Screen Time*, *Refusals / Attempts*, *Streak Days*) with vertical digit-roll transitions.
- **Quick Access (`QuickAccessScreen`):** Pinned apps and recent launches in uniform typography — intentionally free of usage-frequency sorting or visual badges that draw attention.
- **All Apps (`AppListScreen` + `LetterIndexBar`):** Instant search, dimmed lock markers on restricted packages, long-press context sheet (pin, configure rule, hide from launcher, app info, uninstall), and a custom `pointerInput` vertical letter index with haptic ticks (`TextHandleMove`) and a floating letter bubble.

### 2. Universal Interception (`FocusAccessibilityService`)
- **Beyond Launcher-Only Enforcement:** Intercepts restricted apps opened from Recents, notifications, share sheets, or external links.
- **Zero Polling Loop:** Event-driven on `AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED`. Keyboards (`InputMethodManager`) and SystemUI overlays are ignored, and `PackageManager.getActivityInfo` results are cached in memory to filter out non-activity popups.
- **Live Foreground Limit Watcher:** Only while an app with a `dailyLimitMinutes` rule is actively in the foreground does a lightweight coroutine re-evaluate `UsageStatsManager` every 30s — firing a once-per-day notification in `REMINDER` mode or revoking the session and intercepting in `DELAY`/`BLOCKED` modes.

### 3. Flexible Rules Engine (`RuleEvaluator` & `RuleStrictness`)
Each app can be configured independently with:
- **Mode:**
  - `DELAY` — Countdown pause (`1m`, `2m`, or `3m 20s`) before opening.
  - `BLOCKED` — Blocked completely, or open *only* inside a configured access window.
  - `REMINDER` — Opens freely, then delivers a notification once the daily limit is reached.
- **Access Window (`TimeWindow`):** Allowed hours (`HH:mm–HH:mm`), including cross-midnight ranges such as `22:00–01:00`.
- **Daily Limit:** `15m`, `30m`, `1h`, or `2h` tracked via `UsageStatsManager`.
- **Replacement App:** Custom picker excluding apps that are already restricted.

### 4. Notification Digest (`DigestListenerService` + `DigestScheduler`)
- Selected apps have their clearable notifications silently intercepted and archived in Room (`digest_notifications`), while ongoing notifications (calls, music players, navigation) remain untouched.
- Delivered as a single grouped `InboxStyle` summary at chosen hours (default `09:00`, `13:00`, `19:00`) using battery-friendly `AlarmManager.setWindow` (±10 min) with `BOOT_COMPLETED` rescheduling and a *"Deliver now"* action.

### 5. Weekly Report, Advanced Analytics & Audit Journal
- Custom `Canvas` 7-day bar chart with tap-to-inspect daily totals, week-over-week percentage delta, delay refusal rate bar, and per-app attempt/refusal/usage breakdown.
- **Advanced Analytics Screen (`AnalyticsScreen`):** Dedicated deep-dive analytics with custom usage histograms (`UsageBarChart`) and success rate calculations.
- Append-only `AccessEvent` log (`ATTEMPTED`, `DECLINED_ON_DELAY`, `DECLINED_ON_BLOCK`, `OPENED`, `REPLACEMENT_OPENED`, `LIMIT_REACHED`) with client-generated UUIDs and an `isSent` sync marker.

### 6. New System Integrations: Sync, Backup, Battery & Updates
- **GraphQL Spring Boot Sync (`AccessSyncWorker` & `GraphQLClient`):** Background synchronization of local access event logs using WorkManager and network constraints.
- **JSON Configuration Backup & Restore (`BackupRepository`):** Export and import all rules, hidden apps, and event history to/from JSON.
- **Battery Optimization Exemption (`BatteryOptimizationHelper`):** Guided exemption requests (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) ensuring Accessibility and AlarmManager remain alive in the background.
- **In-App Update Flow (`AppUpdateManager` & `UpdateDialog`):** Automated version check against remote release endpoints with modal update prompts and changelogs.
- **Guided Permissions Onboarding (`PermissionsScreen`):** Dedicated setup flow for Home Role, Accessibility Service, Usage Access, Notification Listener, Battery Optimization, and `POST_NOTIFICATIONS`, with automatic `ON_RESUME` status refresh and clear guidance for Android 13+ **Restricted Settings** when sideloaded.

---

## Architecture & Engineering Highlights

```mermaid
flowchart LR
    subgraph UI["UI Layer (Jetpack Compose)"]
        Pager["MainPagerScreen\n(Home / Quick / Apps)"]
        Intercept["DelayScreen / BlockScreen"]
        Manage["Settings / Rules / Digest / Report / Analytics / Permissions"]
    end

    subgraph VM["Presentation"]
        LVM["LauncherViewModel\n(StateFlow + Interception State)"]
    end

    subgraph Sys["System Services & Receivers"]
        A11y["FocusAccessibilityService\n(TYPE_WINDOW_STATE_CHANGED)"]
        Notif["DigestListenerService\n(NotificationListenerService)"]
        Alarm["DigestScheduler\n(AlarmManager + BootReceiver)"]
        Worker["AccessSyncWorker\n(WorkManager GraphQL Sync)"]
    end

    subgraph Domain["Pure Kotlin Domain (Unit Tested)"]
        Eval["RuleEvaluator\n& TimeWindow"]
        Strict["RuleStrictness\n(1440-min Simulation)"]
        Math["UsageMath\n& StatsMath"]
    end

    subgraph Data["Data Layer"]
        Ctrl["AccessController\n& AccessSessions"]
        Repo["AppRepository\n& StatsRepository"]
        Usage["UsageRepository\n(UsageEvents)"]
        Backup["BackupRepository\n(JSON Export/Import)"]
        DB[("Room DB v5\n(6 Entities)")]
        Prefs[("AppPrefs\n(SharedPreferences)")]
    end

    UI <--> LVM
    LVM --> Ctrl
    LVM --> Repo
    A11y --> Ctrl
    A11y --> LVM
    Ctrl --> Eval
    Ctrl --> Usage
    Ctrl --> Repo
    Repo --> Strict
    Repo --> DB
    Repo --> Prefs
    Notif --> Repo
    Alarm --> Repo
    Worker --> DB
    Backup --> DB
    Usage --> Math
```

### Interesting Technical Details

1. **Tamper-Resistant Monotonic Timer + Rotation Safety**
   `DelayScreen` calculates remaining time from `SystemClock.elapsedRealtime()` stored inside `LauncherViewModel.Interception`. Changing the device's system clock does not shorten the countdown. Leaving the screen triggers refusal via `LifecycleEventEffect(Lifecycle.Event.ON_STOP)`, while `MainActivity` guards with `!isChangingConfigurations` so rotating the phone does not cancel the wait.

2. **Minute-by-Minute Strictness Proof (`0..1439`)**
   Comparing two rules with overlapping or cross-midnight windows (`22:00–01:00`) using raw string comparisons is error-prone. `RuleStrictness.isStricterOrEqual` simulates friction levels (`OPEN < DELAY < BLOCK`) across every single minute of a 24-hour day. If *any* minute becomes easier to access—or a daily limit is raised/removed—the change is classified as a relaxation and delayed by 24 hours.

3. **Interval-Clipped Screen Time (`UsageMath`)**
   Instead of trusting coarse pre-aggregated `UsageStats` buckets (which often drift across midnight boundaries on OEMs), `UsageRepository` queries raw `UsageEvents` (`RESUMED`, `PAUSED`, `SCREEN_NON_INTERACTIVE`, `DEVICE_SHUTDOWN`) over 14 days in a single call and reconstructs exact foreground intervals clipped to `[dayStart, dayEnd)`, excluding FocusGuard itself and `com.android.systemui`.

4. **Anti-Flicker Launcher Lifecycle**
   `MainActivity` uses `launchMode="singleTask"`, `excludeFromRecents="true"`, and `resumeWhilePausing="true"` so the launcher cannot be swiped away from Recents and returns immediately without a black transition frame. A `resetToken` wrapped around `key(resetToken)` cleanly resets the UI back to the clock page on external returns, while `expectReturn()` preserves state when bouncing back from system settings screens. Custom `Modifier.appear` skips entrance fades when composed off-screen and snaps to `1f` on `ON_STOP` to prevent half-animated transparent screens.

5. **Zero-Wipe Room Migrations (`v1 → v5`)**
   Database schemas are exported to `app/schemas/`. Upgrading to `v5` removes deprecated columns from `rules` via a full SQLite-safe table rebuild (`CREATE rules_new` → `INSERT SELECT` → `DROP` → `ALTER RENAME`) alongside new `pending_rule_changes` and `digest_notifications` tables, with `fallbackToDestructiveMigrationFrom(1)` ensuring real user data from `v2+` is never silently wiped.

---

## Tech Stack

| Layer | Choice |
|---|---|
| **Language** | Kotlin `2.2.10` |
| **UI** | Jetpack Compose (`BOM 2026.02.01`), Material 3, Custom `Canvas` charts |
| **State & Concurrency** | `StateFlow`, `SharedFlow`, Kotlin Coroutines, WorkManager |
| **Local Storage** | Room `2.8.5` (KSP, exported schemas v5), JSON Backup |
| **Backend & Sync** | Spring Boot, GraphQL API, OkHttp / HttpURLConnection |
| **System APIs** | `AccessibilityService`, `UsageStatsManager`, `NotificationListenerService`, `RoleManager`, `AlarmManager` |
| **Build** | AGP `9.4.0`, Gradle Kotlin DSL, `compileSdk 37` / `minSdk 26` / `targetSdk 37` |
| **Testing** | JUnit 4 (33 pure-Kotlin domain & scheduler unit tests) |

---

## Permissions & Privacy

| Permission | Purpose | Scope / Guarantee |
|---|---|---|
| `ROLE_HOME` | Replace default system launcher | Standard Android home intent filter |
| `BIND_ACCESSIBILITY_SERVICE` | Detect restricted app launches globally | `canRetrieveWindowContent="false"` — reads only package & class names |
| `PACKAGE_USAGE_STATS` | Screen time, daily limits, 7-day chart | Queried locally; never leaves the device |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Collect selected notifications for digest | Ignores ongoing/non-clearable notifications |
| `POST_NOTIFICATIONS` | Daily limit alerts & scheduled digests | Requested at runtime on Android 13+ |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`| Prevent Doze mode from killing services | Keeps alarm scheduling & enforcement alive |

> **Sideloading on Android 13+:** If installed outside Google Play, Android blocks Accessibility and Notification Listener toggles until you enable **Allow restricted settings** in *Settings → Apps → FocusGuard → ⋮*.

---

## Getting Started

### Build & Install
```bash
git clone https://github.com/yujilong07/FocusGuard-Mobile.git
cd FocusGuard-Mobile
git checkout MVP
./gradlew app:assembleDebug
```

### Run Unit Tests
The core decision, strictness, screen-time math, statistics, and digest scheduling logic is decoupled from Android and covered by **33 unit tests**:
```bash
./gradlew app:testDebugUnitTest
```
Covered test suites:
- `TimeWindowTest` — standard & cross-midnight windows, validation, formatting
- `RuleEvaluatorTest` — mode evaluation, outside-window blocks, daily limits
- `RuleStrictnessTest` — 24h asymmetry checks across modes, delays, windows, limits, and replacements
- `UsageMathTest` — event pairing, screen-off closure, multi-activity deduplication, interval clipping
- `StatsMathTest` — refusal share math and streak day calculation
- `DigestSchedulerTest` — next-delivery calculation across day rollovers

---

## Project Structure

```text
app/src/main/java/com/example/focusguardmobile/
├── MainActivity.kt                  # Single-task launcher host, intent routing & Compose navigation
├── Screen.kt                        # Full-screen destinations
├── data/
│   ├── AppPrefs.kt                  # Reactive SharedPreferences flows
│   ├── AppRepository.kt             # Installed apps with TTL caching, rules, journal
│   ├── StatsRepository.kt           # Combines Room events & UsageStats into live UI models
│   ├── usage/UsageRepository.kt     # UsageEvents queries & permission check
│   ├── backup/BackupRepository.kt   # JSON configuration export & import
│   ├── network/GraphQLClient.kt     # GraphQL synchronization client
│   ├── sync/AccessSyncWorker.kt     # WorkManager background sync worker
│   └── local/                       # Room v5 database, converters, DAOs, entities, migrations
├── domain/                          # Pure Kotlin business logic (no Android dependencies)
│   ├── RuleEvaluator.kt
│   ├── RuleStrictness.kt
│   ├── StatsMath.kt
│   ├── TimeWindow.kt
│   └── UsageMath.kt
├── enforcement/
│   ├── AccessController.kt          # Shared rule evaluator + journal logger
│   ├── AccessSessions.kt            # In-memory foreground unlock session
│   ├── AppLauncher.kt               # Safe package launch helper
│   └── FocusAccessibilityService.kt # Window-change interception & foreground limit watcher
├── digest/
│   ├── DigestListenerService.kt     # Notification interception & filtering
│   └── DigestScheduler.kt           # AlarmManager window scheduling & BootReceiver
├── update/AppUpdateManager.kt       # In-app update checking
├── permissions/
│   ├── BatteryOptimizationHelper.kt # Doze mode exemption helper
│   └── PermissionChecker.kt         # Vendor-isolated special permission checks & intents
└── ui/
    ├── components/                  # ClockBatteryRing, LetterIndexBar, UsageBarChart, UpdateDialog
    ├── screens/                     # Home, Settings, Rules, Analytics, Digest, HiddenApps, Permissions
    ├── theme/                       # OLED black palette & typography
    └── viewmodel/LauncherViewModel.kt
```
