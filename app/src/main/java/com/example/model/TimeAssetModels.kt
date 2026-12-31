package com.example.model

enum class ActivityCategory(
  val koreanLabel: String,
  val ratePerSecond: Long,
) {
  INVEST("투자", 1L),
  CONSUME("소비", -1L),
  NEUTRAL("유지", 0L),
}

enum class RecordSource(val koreanLabel: String) {
  MANUAL("직접 기록"),
  AUTO_APP("앱 자동 추적"),
}

data class Activity(
  val id: Long = 0L,
  val name: String,
  val category: ActivityCategory,
  val source: RecordSource = RecordSource.MANUAL,
  val packageName: String? = null,
  val isDefault: Boolean = false,
)

data class TimeRecord(
  val id: Long = 0L,
  val activityId: Long,
  val startTime: Long,
  val endTime: Long,
  val duration: Long,
  val source: RecordSource,
  val date: String,
)

data class ActivityBreakdown(
  val activity: Activity,
  val durationSeconds: Long,
  val financialImpact: Long,
  val sessionCount: Int,
)

data class DailyClockState(
  val date: String,
  val formattedDateWithWeekday: String,
  val formattedTimeHHMMSS: String,
  val elapsedSecondsSinceMidnight: Long,
  val remainingSecondsUntilMidnight: Long,
  val dailyProgressPercent: Double,
)

data class DailySummary(
  val date: String,
  val investmentTime: Long,
  val consumptionTime: Long,
  val neutralTime: Long,
  val unclassifiedTime: Long,
  val unclassifiedAppTime: Long = 0L,
  val totalSmartphoneUsageTime: Long = 0L,
  val manualActivityTime: Long = 0L,
  val profit: Long,
  val loss: Long,
  val netProfit: Long,
  val activityBreakdowns: List<ActivityBreakdown> = emptyList(),
)

data class ActiveTimerState(
  val activityId: Long,
  val startTimeMillis: Long,
)

data class UsageStatsAppEntry(
  val packageName: String,
  val appLabel: String,
  val totalForegroundSeconds: Long,
  val firstTimeStamp: Long,
  val lastTimeStamp: Long,
  val sessions: List<TimeWindow>,
)

data class TimeWindow(
  val startTimeMillis: Long,
  val endTimeMillis: Long,
)

enum class AppTrackingStatus {
  GRANTED,
  PERMISSION_REQUIRED,
  UNAVAILABLE,
}

data class AppClassificationRule(
  val packageName: String,
  val appName: String,
  val category: ActivityCategory?, // null means unclassified (or excluded when isExcluded = true)
  val isExcluded: Boolean = false,
  val lastSeenSeconds: Long = 0L,
)

data class AppUsageRankingItem(
  val packageName: String,
  val appName: String,
  val category: ActivityCategory?,
  val isExcluded: Boolean,
  val durationSeconds: Long,
  val financialImpact: Long,
)

data class InvestmentStreak(
  val currentStreakDays: Int,
  val longestStreakDays: Int,
)

data class MonthlyHeatmapCell(
  val date: String,
  val dayOfMonth: Int,
  val netProfit: Long,
  val investmentTime: Long,
  val consumptionTime: Long,
)

data class NotificationPreferences(
  val consumptionAlertEnabled: Boolean = false,
  val consumptionThresholdMinutes: Int = 120,
)
