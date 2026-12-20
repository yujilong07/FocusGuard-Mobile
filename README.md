<div align="center">

# FocusGuard

**Minimalist OLED Android launcher & behavioral friction engine that helps you break impulsive app loops.**

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.02.01-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84?style=flat-square&logo=android&logoColor=black)
![Target SDK](https://img.shields.io/badge/Target%20SDK-37-3DDC84?style=flat-square&logo=android&logoColor=black)
![Room](https://img.shields.io/badge/Room-v5%20(SQLite)-00E676?style=flat-square)
![Tests](https://img.shields.io/badge/Unit%20Tests-33%20passing-00E676?style=flat-square)
![Architecture](https://img.shields.io/badge/Offline--First-GraphQL%20Sync%20%26%20Backup-1C1C1E?style=flat-square)

</div>

---

FocusGuard replaces your Android home screen with a distraction-free OLED interface and intercepts restricted apps **regardless of how they are opened** — from the launcher, Recents, notifications, or deep links. Instead of acting like a rigid parental lock, it introduces calibrated friction: a tamper-resistant pause before opening, a 24-hour cooldown on relaxing rules, constructive app replacements, batched notification digests, offline-first backup & restore, and automated background sync with a Spring Boot backend.

> **Note:** The app supports both Ukrainian (`uk`) and English (`en`) localizations.

---

## Preview & UI Demo

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/launcher-navigation.gif" width="210" alt="OLED Launcher & Letter Index" /><br />
      <sub><b>OLED Launcher & Letter Index</b><br />Battery arc clock, live today stats, quick access & tactile A–Z scrub bar</sub>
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

## New Features & Enhancements

1. **GraphQL Spring Boot Sync (`AccessSyncWorker` & `GraphQLClient`):**
   - Background synchronization of local access event logs using WorkManager and network constraints.
2. **JSON Configuration Backup & Restore (`BackupRepository`):**
   - Export and import all rules, hidden apps, and event history to/from JSON.
3. **Battery Optimization / Doze Mode Exemption (`BatteryOptimizationHelper`):**
   - Guided exemption requests (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) ensuring Accessibility and AlarmManager remain alive in the background.
4. **In-App Update Flow (`AppUpdateManager` & `UpdateDialog`):**
   - Automated version check against remote release endpoints with modal update prompts and changelogs.
5. **Advanced Analytics & Custom Charts (`AnalyticsScreen` & `UsageBarChart`):**
   - Detailed visual usage breakdowns and success rate metrics.
6. **Bilingual Localization (Ukrainian & English):**
   - Full string resource sets for both `uk` and `en`.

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
