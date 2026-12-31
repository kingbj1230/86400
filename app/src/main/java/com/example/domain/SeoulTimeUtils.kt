package com.example.domain

import com.example.model.DailyClockState
import com.example.model.RecordSource
import com.example.model.TimeRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object SeoulTimeUtils {
  val SEOUL_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Seoul")
  private val KOREAN_LOCALE: Locale = Locale.KOREA

  private val dateFormatLock = Any()

  fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String =
    dateStringForMillis(nowMillis)

  fun dateStringForMillis(millis: Long): String {
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = SEOUL_TIMEZONE }
      return sdf.format(Date(millis))
    }
  }

  fun dayStartMillis(dateString: String): Long {
    val parts = dateString.split("-")
    val year = parts[0].toInt()
    val month = parts[1].toInt() - 1
    val day = parts[2].toInt()
    return Calendar.getInstance(SEOUL_TIMEZONE).run {
      clear()
      set(year, month, day, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
      timeInMillis
    }
  }

  fun dayEndMillis(dateString: String): Long {
    val start = dayStartMillis(dateString)
    return Calendar.getInstance(SEOUL_TIMEZONE).run {
      timeInMillis = start
      add(Calendar.DAY_OF_MONTH, 1)
      timeInMillis
    }
  }

  fun shiftDate(dateString: String, daysDelta: Int): String {
    val cal =
      Calendar.getInstance(SEOUL_TIMEZONE).apply {
        timeInMillis = dayStartMillis(dateString)
        add(Calendar.DAY_OF_MONTH, daysDelta)
      }
    return dateStringForMillis(cal.timeInMillis)
  }

  fun lastNDays(endDateString: String, days: Int = 7): List<String> {
    return (-(days - 1)..0).map { offset -> shiftDate(endDateString, offset) }
  }

  fun dayOfMonth(dateString: String): Int {
    return dateString.split("-").getOrNull(2)?.toIntOrNull() ?: 1
  }

  fun formatKoreanFullDate(dateString: String): String {
    val millis = dayStartMillis(dateString)
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("yyyy년 M월 d일 (E)", KOREAN_LOCALE).apply {
        timeZone = SEOUL_TIMEZONE
      }
      return sdf.format(Date(millis))
    }
  }

  fun formatShortMonthDay(dateString: String): String {
    val millis = dayStartMillis(dateString)
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("M/d", KOREAN_LOCALE).apply { timeZone = SEOUL_TIMEZONE }
      return sdf.format(Date(millis))
    }
  }

  fun formatDayOfWeekShort(dateString: String): String {
    val millis = dayStartMillis(dateString)
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("E", KOREAN_LOCALE).apply { timeZone = SEOUL_TIMEZONE }
      return sdf.format(Date(millis))
    }
  }

  fun formatClockHHMMSS(millis: Long): String {
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = SEOUL_TIMEZONE }
      return sdf.format(Date(millis))
    }
  }

  fun formatTimeOfDay(millis: Long): String {
    synchronized(dateFormatLock) {
      val sdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = SEOUL_TIMEZONE }
      return sdf.format(Date(millis))
    }
  }

  fun formatTimeRange(startMillis: Long, endMillis: Long): String {
    return "${formatTimeOfDay(startMillis)} - ${formatTimeOfDay(endMillis)}"
  }

  fun millisForTimeOnDate(dateString: String, hour: Int, minute: Int, second: Int = 0): Long {
    val parts = dateString.split("-")
    val year = parts[0].toInt()
    val month = parts[1].toInt() - 1
    val day = parts[2].toInt()
    return Calendar.getInstance(SEOUL_TIMEZONE).run {
      clear()
      set(year, month, day, hour, minute, second)
      set(Calendar.MILLISECOND, 0)
      timeInMillis
    }
  }

  /**
   * Computes real-time clock & daily elapsed/remaining progress independent of smartphone usage.
   * Daily Progress (%) = Elapsed Seconds Since Midnight / 86,400 * 100
   */
  fun computeDailyClockState(nowMillis: Long = System.currentTimeMillis()): DailyClockState {
    val date = todayDateString(nowMillis)
    val startMs = dayStartMillis(date)
    val elapsedSec =
      ((nowMillis - startMs) / 1000L).coerceIn(0L, TimeLedgerCalculator.DAILY_BUDGET_SECONDS)
    val remainingSec = (TimeLedgerCalculator.DAILY_BUDGET_SECONDS - elapsedSec).coerceAtLeast(0L)
    val progressPct = (elapsedSec.toDouble() / TimeLedgerCalculator.DAILY_BUDGET_SECONDS.toDouble()) * 100.0

    return DailyClockState(
      date = date,
      formattedDateWithWeekday = formatKoreanFullDate(date),
      formattedTimeHHMMSS = formatClockHHMMSS(nowMillis),
      elapsedSecondsSinceMidnight = elapsedSec,
      remainingSecondsUntilMidnight = remainingSec,
      dailyProgressPercent = progressPct,
    )
  }

  /**
   * Splits a single interval [startTimeMillis, endTimeMillis] across Asia/Seoul midnight boundaries
   * into separate per-day TimeRecord objects.
   */
  fun splitAcrossMidnight(
    activityId: Long,
    startTimeMillis: Long,
    endTimeMillis: Long,
    source: RecordSource,
  ): List<TimeRecord> {
    if (endTimeMillis <= startTimeMillis) return emptyList()

    val result = mutableListOf<TimeRecord>()
    var cursorDate = dateStringForMillis(startTimeMillis)
    val lastCoveredDate = dateStringForMillis(endTimeMillis - 1L)

    while (true) {
      val dStart = dayStartMillis(cursorDate)
      val dEnd = dayEndMillis(cursorDate)
      val chunkStart = maxOf(startTimeMillis, dStart)
      val chunkEnd = minOf(endTimeMillis, dEnd)

      if (chunkEnd > chunkStart) {
        val durationSeconds = (chunkEnd - chunkStart) / 1000L
        if (durationSeconds > 0L) {
          result.add(
            TimeRecord(
              activityId = activityId,
              startTime = chunkStart,
              endTime = chunkEnd,
              duration = durationSeconds,
              source = source,
              date = cursorDate,
            )
          )
        }
      }

      if (cursorDate == lastCoveredDate || dEnd >= endTimeMillis) {
        break
      }
      cursorDate = shiftDate(cursorDate, 1)
    }

    return result
  }
}
