package com.example.domain

import com.example.model.Activity
import com.example.model.ActivityBreakdown
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.AppUsageRankingItem
import com.example.model.DailySummary
import com.example.model.InvestmentStreak
import com.example.model.MonthlyHeatmapCell
import com.example.model.RecordSource
import com.example.model.TimeRecord
import com.example.model.TimeWindow
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object TimeLedgerCalculator {
  const val DAILY_BUDGET_SECONDS: Long = 86_400L
  const val KRW_PER_SECOND: Long = 1L

  /**
   * Recalculates a DailySummary from raw TimeRecord items for the given date.
   * Ensures overlapping intervals are NEVER double-counted (manual records take priority over
   * automatic app tracking records) and total accounted seconds never exceed 86,400.
   * Unknown/unclassified app usage is tracked in unclassifiedAppTime without inflating consumption loss.
   */
  fun calculateDailySummary(
    date: String,
    records: List<TimeRecord>,
    activitiesById: Map<Long, Activity>,
    appRules: List<AppClassificationRule> = emptyList(),
  ): DailySummary {
    val dayStart = SeoulTimeUtils.dayStartMillis(date)
    val dayEnd = SeoulTimeUtils.dayEndMillis(date)

    // Prioritize MANUAL over AUTO_APP, then earlier startTime
    val prioritized =
      records
        .filter { it.date == date && it.endTime > it.startTime }
        .sortedWith(
          compareBy<TimeRecord> { if (it.source == RecordSource.MANUAL) 0 else 1 }
            .thenBy { it.startTime }
            .thenBy { it.id }
        )

    val claimedWindows = mutableListOf<TimeWindow>()
    val secondsPerActivity = mutableMapOf<Long, Long>()
    val countPerActivity = mutableMapOf<Long, Int>()

    var investSec = 0L
    var consumeSec = 0L
    var neutralSec = 0L
    var autoAppSec = 0L
    var manualSec = 0L
    var recordedUnknownSec = 0L
    val storedAppPackages=mutableSetOf<String>()

    for (record in prioritized) {
      val activity = activitiesById[record.activityId] ?: continue
      val clampedStart = maxOf(record.startTime, dayStart)
      val clampedEnd = minOf(record.endTime, dayEnd)
      if (clampedEnd <= clampedStart) continue

      val nonOverlapping = subtractWindows(TimeWindow(clampedStart, clampedEnd), claimedWindows)
      if (nonOverlapping.isEmpty()) continue

      var effectiveSeconds = 0L
      for (window in nonOverlapping) {
        val sec = (window.endTimeMillis - window.startTimeMillis) / 1000L
        if (sec > 0L) {
          effectiveSeconds += sec
          claimedWindows.add(window)
        }
      }

      if (effectiveSeconds <= 0L) continue

      // Clamp total daily accounted time to 86,400s budget
      val alreadyUsed = investSec + consumeSec + neutralSec + recordedUnknownSec
      val remainingBudget = (DAILY_BUDGET_SECONDS - alreadyUsed).coerceAtLeast(0L)
      val boundedSeconds = minOf(effectiveSeconds, remainingBudget)
      if (boundedSeconds <= 0L) continue

      val unknownAuto = record.source == RecordSource.AUTO_APP && activity.packageName != null &&
        appRules.any { it.packageName == activity.packageName && it.category == null && !it.isExcluded }
      if (unknownAuto) recordedUnknownSec += boundedSeconds else when (activity.category) {
        ActivityCategory.INVEST -> investSec += boundedSeconds
        ActivityCategory.CONSUME -> consumeSec += boundedSeconds
        ActivityCategory.NEUTRAL -> neutralSec += boundedSeconds
      }

      if (record.source == RecordSource.AUTO_APP) {
        autoAppSec += boundedSeconds
        activity.packageName?.let{storedAppPackages.add(it)}
      } else {
        manualSec += boundedSeconds
      }

      secondsPerActivity[activity.id] = (secondsPerActivity[activity.id] ?: 0L) + boundedSeconds
      countPerActivity[activity.id] = (countPerActivity[activity.id] ?: 0) + 1
    }

    // Unclassified smartphone apps (discovered by UsageStatsManager with category == null and !isExcluded)
    val unclassifiedAppSec =
      if (date == SeoulTimeUtils.todayDateString()) {
        appRules.filter { it.category == null && !it.isExcluded && it.packageName !in storedAppPackages }.sumOf { it.lastSeenSeconds }
      } else {
        0L
      }

    val profit = investSec * KRW_PER_SECOND
    val loss = consumeSec * KRW_PER_SECOND
    val netProfit = profit - loss
    val accounted = investSec + consumeSec + neutralSec
    val unclassified = (DAILY_BUDGET_SECONDS - accounted).coerceAtLeast(0L)

    val breakdowns =
      secondsPerActivity.entries
        .mapNotNull { (activityId, sec) ->
          val activity = activitiesById[activityId] ?: return@mapNotNull null
          ActivityBreakdown(
            activity = activity,
            durationSeconds = sec,
            financialImpact = sec * activity.category.ratePerSecond,
            sessionCount = countPerActivity[activityId] ?: 1,
          )
        }
        .sortedByDescending { it.durationSeconds }

    return DailySummary(
      date = date,
      investmentTime = investSec,
      consumptionTime = consumeSec,
      neutralTime = neutralSec,
      unclassifiedTime = unclassified,
      unclassifiedAppTime = unclassifiedAppSec + recordedUnknownSec,
      totalSmartphoneUsageTime = autoAppSec + unclassifiedAppSec,
      manualActivityTime = manualSec,
      profit = profit,
      loss = loss,
      netProfit = netProfit,
      activityBreakdowns = breakdowns,
    )
  }

  /**
   * Builds ranked smartphone app usage list combining classified AUTO_APP breakdowns and
   * unclassified apps from Android UsageStatsManager.
   */
  fun buildAppUsageRankings(
    summary: DailySummary,
    appRules: List<AppClassificationRule>,
  ): List<AppUsageRankingItem> {
    val items = mutableMapOf<String, AppUsageRankingItem>()

    for (breakdown in summary.activityBreakdowns) {
      val pkg = breakdown.activity.packageName ?: continue
      items[pkg] =
        AppUsageRankingItem(
          packageName = pkg,
          appName = breakdown.activity.name,
          category = appRules.firstOrNull { it.packageName == pkg }?.let { it.category } ?: if(appRules.any{it.packageName==pkg && it.category==null}) null else breakdown.activity.category,
          isExcluded = false,
          durationSeconds = breakdown.durationSeconds,
          financialImpact = breakdown.financialImpact,
        )
    }

    for (rule in appRules) {
      if (rule.lastSeenSeconds <= 0L) continue
      if (!items.containsKey(rule.packageName)) {
        val rate = rule.category?.ratePerSecond ?: 0L
        val effectiveSec = if (rule.isExcluded) 0L else rule.lastSeenSeconds
        items[rule.packageName] =
          AppUsageRankingItem(
            packageName = rule.packageName,
            appName = rule.appName,
            category = rule.category,
            isExcluded = rule.isExcluded,
            durationSeconds = rule.lastSeenSeconds,
            financialImpact = effectiveSec * rate,
          )
      }
    }

    return items.values.sortedByDescending { it.durationSeconds }
  }

  /**
   * Calculates consecutive investment activity streaks (days with investmentTime > 0).
   */
  fun calculateInvestmentStreak(
    orderedSummaries: List<DailySummary>,
    todayDate: String,
  ): InvestmentStreak {
    if (orderedSummaries.isEmpty()) return InvestmentStreak(0, 0)
    val byDate = orderedSummaries.associateBy { it.date }

    // Current streak ending at today (or yesterday if today has no investment yet)
    var currentStreak = 0
    var cursor =
      if ((byDate[todayDate]?.investmentTime ?: 0L) > 0L) {
        todayDate
      } else {
        SeoulTimeUtils.shiftDate(todayDate, -1)
      }

    while ((byDate[cursor]?.investmentTime ?: 0L) > 0L) {
      currentStreak++
      cursor = SeoulTimeUtils.shiftDate(cursor, -1)
    }

    var longest = 0
    var run = 0
    for (s in orderedSummaries.sortedBy { it.date }) {
      if (s.investmentTime > 0L) {
        run++
        if (run > longest) longest = run
      } else {
        run = 0
      }
    }

    return InvestmentStreak(currentStreakDays = currentStreak, longestStreakDays = longest)
  }

  fun buildMonthlyHeatmap(
    summaries: List<DailySummary>,
  ): List<MonthlyHeatmapCell> {
    return summaries.sortedBy { it.date }.map { s ->
      MonthlyHeatmapCell(
        date = s.date,
        dayOfMonth = SeoulTimeUtils.dayOfMonth(s.date),
        netProfit = s.netProfit,
        investmentTime = s.investmentTime,
        consumptionTime = s.consumptionTime,
      )
    }
  }

  /**
   * Subtracts a list of occupied TimeWindows from a candidate TimeWindow, returning the disjoint
   * uncovered fragments.
   */
  fun subtractWindows(candidate: TimeWindow, occupied: List<TimeWindow>): List<TimeWindow> {
    if (candidate.endTimeMillis <= candidate.startTimeMillis) return emptyList()
    var fragments = listOf(candidate)

    for (block in occupied) {
      if (block.endTimeMillis <= block.startTimeMillis) continue
      val next = mutableListOf<TimeWindow>()
      for (frag in fragments) {
        if (block.endTimeMillis <= frag.startTimeMillis || block.startTimeMillis >= frag.endTimeMillis) {
          next.add(frag)
        } else {
          if (block.startTimeMillis > frag.startTimeMillis) {
            next.add(TimeWindow(frag.startTimeMillis, block.startTimeMillis))
          }
          if (block.endTimeMillis < frag.endTimeMillis) {
            next.add(TimeWindow(block.endTimeMillis, frag.endTimeMillis))
          }
        }
      }
      fragments = next
      if (fragments.isEmpty()) break
    }
    return fragments
  }

  fun hasOverlap(
    startMillis: Long,
    endMillis: Long,
    existingRecords: List<TimeRecord>,
    ignoreRecordId: Long? = null,
    onlySource: RecordSource? = null,
  ): Boolean {
    return existingRecords.any { rec ->
      if (ignoreRecordId != null && rec.id == ignoreRecordId) return@any false
      if (onlySource != null && rec.source != onlySource) return@any false
      startMillis < rec.endTime && endMillis > rec.startTime
    }
  }

  fun formatKrw(amount: Long, showPlusSign: Boolean = true): String {
    val formatter = NumberFormat.getNumberInstance(Locale.KOREA)
    val absFormatted = formatter.format(abs(amount))
    return when {
      amount > 0L -> if (showPlusSign) "+${absFormatted}원" else "${absFormatted}원"
      amount < 0L -> "-${absFormatted}원"
      else -> "0원"
    }
  }

  fun formatSecondsComma(seconds: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.KOREA)
    return "${formatter.format(seconds)}초"
  }

  fun formatDurationKorean(seconds: Long, includeSeconds: Boolean = false): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val secs = safe % 60L

    return buildString {
      if (hours > 0L) append("${hours}시간")
      if (minutes > 0L) {
        if (isNotEmpty()) append(" ")
        append("${minutes}분")
      }
      if ((includeSeconds && secs > 0L) || (hours == 0L && minutes == 0L)) {
        if (isNotEmpty()) append(" ")
        append("${secs}초")
      }
    }
  }

  fun formatStopwatch(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
  }
}
