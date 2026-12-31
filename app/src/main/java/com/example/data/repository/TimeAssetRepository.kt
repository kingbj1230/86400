package com.example.data.repository

import android.content.Intent
import com.example.data.local.ActivityEntity
import com.example.data.local.AppClassificationEntity
import com.example.data.local.AppDatabase
import com.example.data.local.TimeAssetDao
import com.example.data.local.TimerDataStore
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.usage.AppUsageTracker
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActiveTimerState
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.AppTrackingStatus
import com.example.model.DailySummary
import com.example.model.NotificationPreferences
import com.example.model.RecordSource
import com.example.model.TimeRecord
import com.example.model.TimeWindow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

sealed interface AppSyncResult {
  data object PermissionRequired : AppSyncResult

  data object Unavailable : AppSyncResult

  data class Synced(
    val importedRecords: Int,
    val totalSyncedSeconds: Long,
    val unclassifiedAppsFound: Int,
  ) : AppSyncResult
}

class TimeAssetRepository(
  private val dao: TimeAssetDao,
  private val dataStore: TimerDataStore,
  private val usageTracker: AppUsageTracker,
) {
  val activeTimer: Flow<ActiveTimerState?> = dataStore.activeTimerFlow

  val notificationPrefs: Flow<NotificationPreferences> = dataStore.notificationPrefsFlow

  val lastAutoSyncMillis: Flow<Long> = dataStore.lastAutoSyncMillisFlow

  val activities: Flow<List<Activity>> =
    dao.observeAllActivities().map { list -> list.map { it.toDomain() } }

  val allRecords: Flow<List<TimeRecord>> =
    dao.observeAllRecords().map { list -> list.map { it.toDomain() } }

  val appClassifications: Flow<List<AppClassificationRule>> =
    dao.observeAppClassifications().map { list -> list.map { it.toDomain() } }

  suspend fun ensureSeeded() {
    if (dao.getActivityCount() == 0) {
      dao.insertActivities(AppDatabase.DEFAULT_ACTIVITIES)
    }
    dao.insertAppClassificationsIgnore(AppDatabase.DEFAULT_KNOWN_APP_RULES)
  }

  fun observeRecordsForDate(date: String): Flow<List<TimeRecord>> =
    dao.observeRecordsForDate(date).map { list -> list.map { it.toDomain() } }

  fun observeDailySummary(date: String): Flow<DailySummary> {
    return combine(
      observeRecordsForDate(date),
      activities,
      appClassifications,
    ) { records, activityList, rules ->
      val activityMap = activityList.associateBy { it.id }
      TimeLedgerCalculator.calculateDailySummary(
        date = date,
        records = records,
        activitiesById = activityMap,
        appRules = rules,
      )
    }
  }

  fun observeSummariesForDates(dates: List<String>): Flow<List<DailySummary>> {
    return combine(
      dao.observeRecordsForDates(dates).map { list -> list.map { it.toDomain() } },
      activities,
      appClassifications,
    ) { records, activityList, rules ->
      val activityMap = activityList.associateBy { it.id }
      val recordsByDate = records.groupBy { it.date }
      dates.map { date ->
        TimeLedgerCalculator.calculateDailySummary(
          date = date,
          records = recordsByDate[date].orEmpty(),
          activitiesById = activityMap,
          appRules = rules,
        )
      }
    }
  }

  // Activity Management
  suspend fun createActivity(name: String, category: ActivityCategory): Long {
    val trimmed = name.trim()
    require(trimmed.isNotEmpty())
    return dao.insertActivity(
      ActivityEntity(
        name = trimmed,
        category = category,
        source = RecordSource.MANUAL,
        isDefault = false,
      )
    )
  }

  suspend fun updateActivity(activity: Activity) {
    dao.updateActivity(activity.toEntity())
  }

  suspend fun deleteActivity(activity: Activity) {
    val active = dataStore.getActiveTimer()
    if (active?.activityId == activity.id) {
      dataStore.clearActiveTimer()
    }
    dao.deleteActivity(activity.toEntity())
  }

  // Timer Management (Single timer at a time, persisted in Jetpack DataStore)
  suspend fun startTimer(activityId: Long, nowMillis: Long = System.currentTimeMillis()) {
    val existing = dataStore.getActiveTimer()
    if (existing != null) {
      if (existing.activityId == activityId) return
      stopTimer(nowMillis)
    }
    dataStore.saveActiveTimer(ActiveTimerState(activityId = activityId, startTimeMillis = nowMillis))
  }

  suspend fun stopTimer(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val active = dataStore.getActiveTimer() ?: return false
    dataStore.clearActiveTimer()

    val endMillis = maxOf(nowMillis, active.startTimeMillis)
    val elapsedSeconds = (endMillis - active.startTimeMillis) / 1000L
    if (elapsedSeconds < 1L) return false

    saveSplitRecords(
      activityId = active.activityId,
      startTimeMillis = active.startTimeMillis,
      endTimeMillis = endMillis,
      source = RecordSource.MANUAL,
    )
    return true
  }

  suspend fun cancelRunningTimer() {
    dataStore.clearActiveTimer()
  }

  // Manual Time Record Entry, Edit & Delete
  suspend fun addManualDurationRecord(
    activityId: Long,
    date: String,
    startTimeMillis: Long,
    durationSeconds: Long,
  ) {
    if (durationSeconds <= 0L) return
    val endTimeMillis = startTimeMillis + durationSeconds * 1000L
    saveSplitRecords(
      activityId = activityId,
      startTimeMillis = startTimeMillis,
      endTimeMillis = endTimeMillis,
      source = RecordSource.MANUAL,
    )
  }

  suspend fun updateRecord(
    recordId: Long,
    activityId: Long,
    startTimeMillis: Long,
    durationSeconds: Long,
  ) {
    val existing = dao.getRecordById(recordId) ?: return
    if (durationSeconds <= 0L) return
    val endTimeMillis = startTimeMillis + durationSeconds * 1000L

    val splitChunks =
      SeoulTimeUtils.splitAcrossMidnight(
        activityId = activityId,
        startTimeMillis = startTimeMillis,
        endTimeMillis = endTimeMillis,
        source = existing.source,
      )

    if (splitChunks.size == 1 && splitChunks.first().date == existing.date) {
      val single = splitChunks.first().copy(id = existing.id)
      dao.updateRecord(single.toEntity())
    } else {
      dao.deleteRecordById(recordId)
      dao.insertRecords(splitChunks.map { it.toEntity() })
    }
  }

  suspend fun deleteRecord(recordId: Long) {
    dao.deleteRecordById(recordId)
  }

  suspend fun clearAllRecords() {
    dao.clearAllTimeRecords()
  }

  suspend fun setConsumptionAlert(enabled: Boolean, thresholdMinutes: Int) {
    dataStore.setConsumptionAlert(enabled, thresholdMinutes)
  }

  private suspend fun saveSplitRecords(
    activityId: Long,
    startTimeMillis: Long,
    endTimeMillis: Long,
    source: RecordSource,
  ) {
    val split =
      SeoulTimeUtils.splitAcrossMidnight(
        activityId = activityId,
        startTimeMillis = startTimeMillis,
        endTimeMillis = endTimeMillis,
        source = source,
      )
    if (split.isNotEmpty()) {
      dao.insertRecords(split.map { it.toEntity() })
    }
  }

  // Android UsageStatsManager Modular Integration
  fun getUsageTrackingStatus(): AppTrackingStatus = usageTracker.getTrackingStatus()

  fun getUsageAccessSettingsIntent(): Intent = usageTracker.openUsageAccessSettingsIntent()

  suspend fun updateAppClassification(
    packageName: String,
    appName: String,
    category: ActivityCategory?,
    isExcluded: Boolean,
  ) {
    val existing = dao.getAppClassification(packageName)
    dao.upsertAppClassification(
      AppClassificationEntity(
        packageName = packageName,
        appName = appName,
        category = category,
        isExcluded = isExcluded,
        lastSeenSeconds = existing?.lastSeenSeconds ?: 0L,
      )
    )

    if (category != null && !isExcluded) {
      ensureAutoActivityForApp(packageName, appName, category)
    }
  }

  suspend fun addManualAppRule(
    packageName: String,
    appName: String,
    category: ActivityCategory,
  ) {
    updateAppClassification(
      packageName = packageName.trim(),
      appName = appName.trim(),
      category = category,
      isExcluded = false,
    )
  }

  private suspend fun ensureAutoActivityForApp(
    packageName: String,
    appName: String,
    category: ActivityCategory,
  ): Long {
    val existing = dao.getActivityByPackageName(packageName)
    return if (existing != null) {
      if (existing.category != category || existing.name != appName) {
        dao.updateActivity(existing.copy(name = appName, category = category))
      }
      existing.id
    } else {
      dao.insertActivity(
        ActivityEntity(
          name = appName,
          category = category,
          source = RecordSource.AUTO_APP,
          packageName = packageName,
          isDefault = false,
        )
      )
    }
  }

  suspend fun syncDailyAppUsage(
    date: String = SeoulTimeUtils.todayDateString(),
    nowMillis: Long = System.currentTimeMillis(),
  ): AppSyncResult {
    return when (usageTracker.getTrackingStatus()) {
      AppTrackingStatus.PERMISSION_REQUIRED -> AppSyncResult.PermissionRequired
      AppTrackingStatus.UNAVAILABLE -> AppSyncResult.Unavailable
      AppTrackingStatus.GRANTED -> {
        val dayStart = SeoulTimeUtils.dayStartMillis(date)
        val dayEnd = minOf(SeoulTimeUtils.dayEndMillis(date), nowMillis)
        if (dayEnd <= dayStart) {
          return AppSyncResult.Synced(0, 0L, 0)
        }

        val entries = usageTracker.queryForegroundUsage(dayStart, dayEnd)
        val existingRules = dao.getAppClassificationsOnce().associateBy { it.packageName }.toMutableMap()

        if (date == SeoulTimeUtils.todayDateString(nowMillis)) {
          val currentPackages = entries.map { it.packageName }.toSet()
          for ((pkg, rule) in existingRules.toMap()) {
            if (pkg !in currentPackages && rule.lastSeenSeconds != 0L) {
              val cleared = rule.copy(lastSeenSeconds=0)
              dao.upsertAppClassification(cleared)
              existingRules[pkg]=cleared
            }
          }
        }
        var unclassifiedCount = 0
        for (entry in entries) {
          val known = existingRules[entry.packageName]
          if (known == null) {
            // App-provided category is only a suggestion; unknown apps remain unclassified.
            val suggested = usageTracker.suggestedCategory(entry.packageName)
            if (suggested == null) unclassifiedCount++
            val newRule =
              AppClassificationEntity(
                packageName = entry.packageName,
                appName = entry.appLabel,
                category = suggested,
                isExcluded = false,
                lastSeenSeconds = entry.totalForegroundSeconds,
              )
            dao.upsertAppClassification(newRule)
            existingRules[entry.packageName] = newRule
          } else {
            val updated =
              known.copy(
                appName = entry.appLabel,
                lastSeenSeconds = entry.totalForegroundSeconds,
              )
            dao.upsertAppClassification(updated)
            existingRules[entry.packageName] = updated
            if (known.category == null && !known.isExcluded) {
              unclassifiedCount++
            }
          }
        }

        // Prevent double-counting against manual records on the same day
        val manualWindows =
          dao
            .getRecordsForDateOnce(date)
            .filter { it.source == RecordSource.MANUAL }
            .map { TimeWindow(it.startTime, it.endTime) }
            .toMutableList()

        // Replace previous AUTO_APP records for this date cleanly
        dao.deleteAutoAppRecordsForDate(date)

        val recordsToInsert = mutableListOf<TimeRecord>()
        var totalSyncedSec = 0L

        for (entry in entries) {
          val rule = existingRules[entry.packageName] ?: continue
          val category = rule.category ?: ActivityCategory.NEUTRAL // Keep actual time; unknown never counts as consumption.
          if (rule.isExcluded) continue

          val activityId = ensureAutoActivityForApp(entry.packageName, entry.appLabel, category)
          for (session in entry.sessions) {
            val nonOverlapping = TimeLedgerCalculator.subtractWindows(session, manualWindows)
            for (frag in nonOverlapping) {
              val sec = (frag.endTimeMillis - frag.startTimeMillis) / 1000L
              if (sec >= 1L) {
                recordsToInsert.add(
                  TimeRecord(
                    activityId = activityId,
                    startTime = frag.startTimeMillis,
                    endTime = frag.endTimeMillis,
                    duration = sec,
                    source = RecordSource.AUTO_APP,
                    date = date,
                  )
                )
                manualWindows.add(frag)
                totalSyncedSec += sec
              }
            }
          }
        }

        if (recordsToInsert.isNotEmpty()) {
          dao.insertRecords(recordsToInsert.map { it.toEntity() })
        }
        dataStore.setLastAutoSyncMillis(nowMillis)

        AppSyncResult.Synced(
          importedRecords = recordsToInsert.size,
          totalSyncedSeconds = totalSyncedSec,
          unclassifiedAppsFound = unclassifiedCount,
        )
      }
    }
  }
}
