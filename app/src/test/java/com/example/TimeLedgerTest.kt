package com.example

import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.DailySummary
import com.example.model.RecordSource
import com.example.model.TimeRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeLedgerTest {

  private val math = Activity(id = 1L, name = "수학 공부", category = ActivityCategory.INVEST)
  private val coding = Activity(id = 2L, name = "코딩", category = ActivityCategory.INVEST)
  private val sns = Activity(id = 3L, name = "SNS", category = ActivityCategory.CONSUME)
  private val sleep = Activity(id = 4L, name = "수면", category = ActivityCategory.NEUTRAL)
  private val activityMap = listOf(math, coding, sns, sleep).associateBy { it.id }

  @Test
  fun `daily clock and progress formula computes exact elapsed and remaining seconds`() {
    val date = "2026-12-11"
    val noonMillis = SeoulTimeUtils.millisForTimeOnDate(date, 12, 0, 0)
    val clock = SeoulTimeUtils.computeDailyClockState(noonMillis)

    assertEquals(date, clock.date)
    assertEquals("12:00:00", clock.formattedTimeHHMMSS)
    assertEquals(43_200L, clock.elapsedSecondsSinceMidnight)
    assertEquals(43_200L, clock.remainingSecondsUntilMidnight)
    assertEquals(50.0, clock.dailyProgressPercent, 0.0001)
  }

  @Test
  fun `unknown apps stay unclassified and do not count as consumption loss`() {
    val date = SeoulTimeUtils.todayDateString()
    val rules =
      listOf(
        AppClassificationRule(
          packageName = "com.unknown.reader",
          appName = "Unknown Reader",
          category = null,
          isExcluded = false,
          lastSeenSeconds = 1_800L,
        )
      )

    val summary = TimeLedgerCalculator.calculateDailySummary(date, emptyList(), activityMap, rules)
    assertEquals(0L, summary.consumptionTime)
    assertEquals(0L, summary.loss)
    assertEquals(1_800L, summary.unclassifiedAppTime)
    assertEquals(1_800L, summary.totalSmartphoneUsageTime)
  }

  @Test
  fun `investment streak counts consecutive days with investment time`() {
    val d1 = "2026-12-09"
    val d2 = "2026-12-10"
    val d3 = "2026-12-11"
    val summaries =
      listOf(
        DailySummary(d1, 3600L, 0L, 0L, 82800L, profit = 3600L, loss = 0L, netProfit = 3600L),
        DailySummary(d2, 1800L, 0L, 0L, 84600L, profit = 1800L, loss = 0L, netProfit = 1800L),
        DailySummary(d3, 7200L, 0L, 0L, 79200L, profit = 7200L, loss = 0L, netProfit = 7200L),
      )

    val streak = TimeLedgerCalculator.calculateInvestmentStreak(summaries, d3)
    assertEquals(3, streak.currentStreakDays)
    assertEquals(3, streak.longestStreakDays)
  }

  @Test
  fun `midnight crossing in Asia Seoul splits cleanly into separate daily records`() {
    val day1 = "2026-12-11"
    val day2 = "2026-12-12"
    val startMs = SeoulTimeUtils.millisForTimeOnDate(day1, 23, 0, 0)
    val endMs = SeoulTimeUtils.millisForTimeOnDate(day2, 1, 30, 0)

    val split =
      SeoulTimeUtils.splitAcrossMidnight(
        activityId = coding.id,
        startTimeMillis = startMs,
        endTimeMillis = endMs,
        source = RecordSource.MANUAL,
      )

    assertEquals(2, split.size)
    assertEquals(day1, split[0].date)
    assertEquals(3_600L, split[0].duration)
    assertEquals(day2, split[1].date)
    assertEquals(5_400L, split[1].duration)
  }

  @Test
  fun `overlapping records are never double counted and manual takes priority over auto app`() {
    val date = "2026-12-11"
    val start10 = SeoulTimeUtils.millisForTimeOnDate(date, 10, 0, 0)
    val end11 = SeoulTimeUtils.millisForTimeOnDate(date, 11, 0, 0)
    val start1030 = SeoulTimeUtils.millisForTimeOnDate(date, 10, 30, 0)
    val end1130 = SeoulTimeUtils.millisForTimeOnDate(date, 11, 30, 0)

    val records =
      listOf(
        TimeRecord(1L, coding.id, start10, end11, 3_600L, RecordSource.MANUAL, date),
        TimeRecord(2L, sns.id, start1030, end1130, 3_600L, RecordSource.AUTO_APP, date),
      )

    val summary = TimeLedgerCalculator.calculateDailySummary(date, records, activityMap)
    assertEquals(3_600L, summary.investmentTime)
    assertEquals(1_800L, summary.consumptionTime)
    assertEquals(1_800L, summary.netProfit)
    assertEquals(86_400L - 5_400L, summary.unclassifiedTime)
  }
}
