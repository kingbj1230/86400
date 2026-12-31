# 86,400 — Android Native Build & Real-Device Testing Guide

## 1. Environment Limitation Notice
The current cloud preview container runs a Node.js 22 runtime without the Android SDK, JDK, or an Android emulator. Because of this, native Android Gradle builds (`./gradlew assembleDebug`, `./gradlew testDebugUnitTest`) and real `UsageStatsManager` queries cannot execute inside this container.

## 2. Native Android Project Structure
- `app/src/main/AndroidManifest.xml`: Declares `PACKAGE_USAGE_STATS` (`UsageStatsManager`) and `POST_NOTIFICATIONS`.
- `app/src/main/java/com/example/model/TimeAssetModels.kt`: Domain models (`DailyClockState`, `Activity`, `TimeRecord`, `DailySummary`, `AppUsageRankingItem`, `InvestmentStreak`, `MonthlyHeatmapCell`, `NotificationPreferences`).
- `app/src/main/java/com/example/domain/SeoulTimeUtils.kt`: `Asia/Seoul` real-time `HH:MM:SS` clock, daily progress (`elapsed / 86,400 * 100`), and midnight-boundary splitting.
- `app/src/main/java/com/example/domain/TimeLedgerCalculator.kt`: Overlap-free ledger math (`MANUAL` priority over `AUTO_APP`), unknown app unclassified tracking, app rankings, streaks, and 30-day heatmap calculations.
- `app/src/main/java/com/example/data/local/`: Room database (`AppDatabase`, `TimeAssetDao`, `Entities`), and Jetpack DataStore (`TimerDataStore`).
- `app/src/main/java/com/example/data/usage/AppUsageTracker.kt`: `AndroidUsageStatsTracker` using `AppOpsManager` + `UsageStatsManager.queryEvents(...)`.
- `app/src/main/java/com/example/data/worker/UsageSyncWorker.kt`: `WorkManager` periodic worker for background usage sync and optional consumption threshold alerts.
- `app/src/main/java/com/example/ui/`: `TimeAssetViewModel`, `HomeScreen`, `ActivitiesScreen`, `DailySummaryScreen`, `StatisticsScreen`, `SettingsScreen`.

## 3. Build & Real-Device Verification Steps
1. Open the repository root in **Android Studio** (AGP 9.1.1 / Kotlin 2.4.21 / Compile SDK 36 / Min SDK 24).
2. Sync Gradle and run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. Build and install on a physical Android device (API 24+):
   ```bash
   ./gradlew installDebug
   ```
4. Grant **Usage Access** on the real device:
   - Open the app -> tap **사용 정보 접근 권한 허용하기** (or **설정 -> 접근 권한 설정**).
   - Enable **86,400** in Android's *Usage access* system screen (`Settings.ACTION_USAGE_ACCESS_SETTINGS`).
   - Return to the app to verify live `UsageStatsManager` synchronization, app rankings, and non-overlapping manual/automatic time accounting.
