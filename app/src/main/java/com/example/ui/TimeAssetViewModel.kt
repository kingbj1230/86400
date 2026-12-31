package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.TimerDataStore
import com.example.data.repository.AppSyncResult
import com.example.data.repository.TimeAssetRepository
import com.example.data.usage.AndroidUsageStatsTracker
import com.example.data.worker.UsageSyncWorker
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActiveTimerState
import com.example.model.Activity
import com.example.model.ActivityBreakdown
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.AppTrackingStatus
import com.example.model.AppUsageRankingItem
import com.example.model.DailyClockState
import com.example.model.DailySummary
import com.example.model.InvestmentStreak
import com.example.model.MonthlyHeatmapCell
import com.example.model.NotificationPreferences
import com.example.model.TimeRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyComparison(
  val todaySummary: DailySummary,
  val yesterdaySummary: DailySummary,
  val netProfitDeltaFromYesterday: Long,
  val investmentDeltaFromYesterday: Long,
  val consumptionDeltaFromYesterday: Long,
  val smartphoneUsageDeltaFromYesterday: Long,
  val sevenDayAverageNetProfit: Long,
)

data class FrequentActivityStat(
  val activity: Activity,
  val sessionCount: Int,
  val totalSeconds: Long,
  val totalImpact: Long,
)

class TimeAssetViewModel(application: Application) : AndroidViewModel(application) {
  private val database = AppDatabase.getInstance(application)
  private val dataStore = TimerDataStore(application)
  private val usageTracker = AndroidUsageStatsTracker(application)
  private val repository =
    TimeAssetRepository(
      dao = database.timeAssetDao(),
      dataStore = dataStore,
      usageTracker = usageTracker,
    )

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _clockState = MutableStateFlow(SeoulTimeUtils.computeDailyClockState(_nowMillis.value))
  val clockState: StateFlow<DailyClockState> = _clockState.asStateFlow()

  private val _todayDate = MutableStateFlow(_clockState.value.date)
  val todayDate: StateFlow<String> = _todayDate.asStateFlow()

  private val _selectedDate = MutableStateFlow(_clockState.value.date)
  val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

  private val _usageStatus = MutableStateFlow(repository.getUsageTrackingStatus())
  val usageStatus: StateFlow<AppTrackingStatus> = _usageStatus.asStateFlow()

  private val _syncMessage = MutableStateFlow<String?>(null)
  val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

  val activities: StateFlow<List<Activity>> =
    repository.activities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeTimer: StateFlow<ActiveTimerState?> =
    repository.activeTimer.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val notificationPrefs: StateFlow<NotificationPreferences> =
    repository.notificationPrefs.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      NotificationPreferences(),
    )

  val appClassifications: StateFlow<List<AppClassificationRule>> =
    repository.appClassifications.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  @OptIn(ExperimentalCoroutinesApi::class)
  val todaySummary: StateFlow<DailySummary> =
    _todayDate
      .flatMapLatest { date -> repository.observeDailySummary(date) }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySummary(_todayDate.value),
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val todayRecords: StateFlow<List<TimeRecord>> =
    _todayDate
      .flatMapLatest { date -> repository.observeRecordsForDate(date) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val todayAppRankings: StateFlow<List<AppUsageRankingItem>> =
    combine(todaySummary, appClassifications) { summary, rules ->
        TimeLedgerCalculator.buildAppUsageRankings(summary, rules)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedDateSummary: StateFlow<DailySummary> =
    _selectedDate
      .flatMapLatest { date -> repository.observeDailySummary(date) }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySummary(_selectedDate.value),
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedDateRecords: StateFlow<List<TimeRecord>> =
    _selectedDate
      .flatMapLatest { date -> repository.observeRecordsForDate(date) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val weeklySummaries: StateFlow<List<DailySummary>> =
    _todayDate
      .flatMapLatest { today ->
        val dates = SeoulTimeUtils.lastNDays(today, 7)
        repository.observeSummariesForDates(dates)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val monthlySummaries: StateFlow<List<DailySummary>> =
    _todayDate
      .flatMapLatest { today ->
        val dates = SeoulTimeUtils.lastNDays(today, SeoulTimeUtils.dayOfMonth(today))
        repository.observeSummariesForDates(dates)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val monthlyHeatmap: StateFlow<List<MonthlyHeatmapCell>> =
    monthlySummaries
      .map { TimeLedgerCalculator.buildMonthlyHeatmap(it) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val investmentStreak: StateFlow<InvestmentStreak> =
    combine(monthlySummaries, _todayDate) { summaries, today ->
        TimeLedgerCalculator.calculateInvestmentStreak(summaries, today)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InvestmentStreak(0, 0))

  val dailyComparison: StateFlow<DailyComparison?> =
    combine(weeklySummaries, _todayDate) { summaries, today ->
        if (summaries.isEmpty()) return@combine null
        val todaySum = summaries.find { it.date == today } ?: emptySummary(today)
        val yesterdayDate = SeoulTimeUtils.shiftDate(today, -1)
        val yesterdaySum = summaries.find { it.date == yesterdayDate } ?: emptySummary(yesterdayDate)
        val avgNet = summaries.sumOf { it.netProfit } / summaries.size.coerceAtLeast(1)

        DailyComparison(
          todaySummary = todaySum,
          yesterdaySummary = yesterdaySum,
          netProfitDeltaFromYesterday = todaySum.netProfit - yesterdaySum.netProfit,
          investmentDeltaFromYesterday = todaySum.investmentTime - yesterdaySum.investmentTime,
          consumptionDeltaFromYesterday = todaySum.consumptionTime - yesterdaySum.consumptionTime,
          smartphoneUsageDeltaFromYesterday =
            todaySum.totalSmartphoneUsageTime - yesterdaySum.totalSmartphoneUsageTime,
          sevenDayAverageNetProfit = avgNet,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val frequentActivities: StateFlow<List<FrequentActivityStat>> =
    weeklySummaries
      .combine(activities) { summaries, _ ->
        val merged = mutableMapOf<Long, ActivityBreakdown>()
        for (day in summaries) {
          for (b in day.activityBreakdowns) {
            val prev = merged[b.activity.id]
            merged[b.activity.id] =
              if (prev == null) {
                b
              } else {
                prev.copy(
                  durationSeconds = prev.durationSeconds + b.durationSeconds,
                  financialImpact = prev.financialImpact + b.financialImpact,
                  sessionCount = prev.sessionCount + b.sessionCount,
                )
              }
          }
        }
        merged.values
          .sortedWith(
            compareByDescending<ActivityBreakdown> { it.sessionCount }
              .thenByDescending { it.durationSeconds }
          )
          .take(6)
          .map {
            FrequentActivityStat(
              activity = it.activity,
              sessionCount = it.sessionCount,
              totalSeconds = it.durationSeconds,
              totalImpact = it.financialImpact,
            )
          }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      UsageSyncWorker.schedulePeriodicSync(getApplication())
      if (repository.getUsageTrackingStatus() == AppTrackingStatus.GRANTED) {
        repository.syncDailyAppUsage(_todayDate.value)
      }
    }

    // 1-second ticker for real-time clock, daily progress, stopwatch, and Seoul midnight rollover
    viewModelScope.launch {
      while (true) {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        val nextClock = SeoulTimeUtils.computeDailyClockState(now)
        _clockState.value = nextClock

        if (nextClock.date != _todayDate.value) {
          val previousToday = _todayDate.value
          _todayDate.value = nextClock.date
          if (_selectedDate.value == previousToday) {
            _selectedDate.value = nextClock.date
          }
          if (repository.getUsageTrackingStatus() == AppTrackingStatus.GRANTED) {
            repository.syncDailyAppUsage(previousToday, SeoulTimeUtils.dayEndMillis(previousToday))
            repository.syncDailyAppUsage(nextClock.date, now)
          }
        }
        delay(1000L)
      }
    }
  }

  fun recordOfflineGap(label: String, category: ActivityCategory, start: Long, end: Long, onComplete: () -> Unit) {
    viewModelScope.launch {
      val existing = activities.value.firstOrNull { it.name == label && it.source == com.example.model.RecordSource.MANUAL && it.category == category }
      val id = existing?.id ?: repository.createActivity(label, category)
      repository.addManualDurationRecord(id, SeoulTimeUtils.dateStringForMillis(start), start, (end-start)/1000)
      onComplete()
    }
  }

  fun selectDate(date: String) {
    _selectedDate.value = date
  }

  fun shiftSelectedDate(deltaDays: Int) {
    val next = SeoulTimeUtils.shiftDate(_selectedDate.value, deltaDays)
    if (next <= _todayDate.value) {
      _selectedDate.value = next
    }
  }

  fun startTimer(activityId: Long) {
    viewModelScope.launch { repository.startTimer(activityId) }
  }

  fun stopTimer() {
    viewModelScope.launch { repository.stopTimer() }
  }

  fun cancelRunningTimer() {
    viewModelScope.launch { repository.cancelRunningTimer() }
  }

  fun addManualRecord(
    activityId: Long,
    date: String,
    startTimeMillis: Long,
    durationSeconds: Long,
  ) {
    viewModelScope.launch {
      repository.addManualDurationRecord(
        activityId = activityId,
        date = date,
        startTimeMillis = startTimeMillis,
        durationSeconds = durationSeconds,
      )
    }
  }

  fun updateRecord(
    recordId: Long,
    activityId: Long,
    startTimeMillis: Long,
    durationSeconds: Long,
  ) {
    viewModelScope.launch {
      repository.updateRecord(
        recordId = recordId,
        activityId = activityId,
        startTimeMillis = startTimeMillis,
        durationSeconds = durationSeconds,
      )
    }
  }

  fun deleteRecord(recordId: Long) {
    viewModelScope.launch { repository.deleteRecord(recordId) }
  }

  fun createActivity(name: String, category: ActivityCategory) {
    viewModelScope.launch { repository.createActivity(name, category) }
  }

  fun updateActivity(activity: Activity) {
    viewModelScope.launch { repository.updateActivity(activity) }
  }

  fun deleteActivity(activity: Activity) {
    viewModelScope.launch { repository.deleteActivity(activity) }
  }

  fun refreshUsageStatusAndSyncIfGranted() {
    val status = repository.getUsageTrackingStatus()
    _usageStatus.value = status
    if (status == AppTrackingStatus.GRANTED) {
      viewModelScope.launch { repository.syncDailyAppUsage(_todayDate.value) }
    }
  }

  fun getUsageAccessSettingsIntent(): Intent = repository.getUsageAccessSettingsIntent()

  fun syncAppUsageToday() {
    viewModelScope.launch {
      val result = repository.syncDailyAppUsage(_todayDate.value)
      _usageStatus.value = repository.getUsageTrackingStatus()
      _syncMessage.value =
        when (result) {
          AppSyncResult.PermissionRequired ->
            "사용 정보 접근 권한이 필요합니다. 설정에서 권한을 허용해 주세요."
          AppSyncResult.Unavailable ->
            "이 기기에서는 Android UsageStatsManager를 사용할 수 없습니다."
          is AppSyncResult.Synced -> {
            if (result.importedRecords == 0 && result.unclassifiedAppsFound == 0) {
              "동기화 완료: 새로 가져올 앱 사용 기록이 없습니다."
            } else {
              val durText = TimeLedgerCalculator.formatDurationKorean(result.totalSyncedSeconds)
              "동기화 완료: ${result.importedRecords}건 (${durText}) 반영 · 미분류 앱 ${result.unclassifiedAppsFound}개"
            }
          }
        }
    }
  }

  fun clearSyncMessage() {
    _syncMessage.value = null
  }

  fun classifyApp(
    packageName: String,
    appName: String,
    category: ActivityCategory?,
    isExcluded: Boolean,
  ) {
    viewModelScope.launch {
      repository.updateAppClassification(packageName, appName, category, isExcluded)
      if (_usageStatus.value == AppTrackingStatus.GRANTED) {
        repository.syncDailyAppUsage(_todayDate.value)
      }
    }
  }

  fun addManualAppRule(packageName: String, appName: String, category: ActivityCategory) {
    viewModelScope.launch { repository.addManualAppRule(packageName, appName, category) }
  }

  fun setConsumptionAlert(enabled: Boolean, thresholdMinutes: Int) {
    viewModelScope.launch { repository.setConsumptionAlert(enabled, thresholdMinutes) }
  }

  fun clearAllRecords() {
    viewModelScope.launch { repository.clearAllRecords() }
  }

  private fun emptySummary(date: String) =
    DailySummary(
      date = date,
      investmentTime = 0L,
      consumptionTime = 0L,
      neutralTime = 0L,
      unclassifiedTime = TimeLedgerCalculator.DAILY_BUDGET_SECONDS,
      profit = 0L,
      loss = 0L,
      netProfit = 0L,
    )
}
