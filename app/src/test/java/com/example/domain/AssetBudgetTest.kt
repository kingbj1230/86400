package com.example.domain

import org.junit.Assert.*
import org.junit.Test

class AssetBudgetTest {
  @Test fun monthLengthAndLeapYear() {
    val feb=AssetBudget.period(SeoulTimeUtils.dayStartMillis("2024-02-15"),true)
    assertEquals(29*86400L,feb.totalSeconds)
    assertEquals(14*86400L,feb.elapsedSeconds)
    val april=AssetBudget.period(SeoulTimeUtils.dayStartMillis("2025-04-01"),true)
    assertEquals(30*86400L,april.totalSeconds)
    assertEquals(100000L,AssetBudget.value(86400L,3000000L,april))
  }
  @Test fun periodNoDoubleDeduction() {
    val day=AssetBudget.period(SeoulTimeUtils.dayStartMillis("2026-12-31")+3600000L,false)
    assertEquals(3600L,day.elapsedSeconds);assertEquals(82800L,day.remainingSeconds)
    assertEquals(86400L,day.remainingSeconds+day.elapsedSeconds)
  }
  @Test fun koreaNewYearRollover() {
    val instant=java.time.Instant.parse("2026-12-31T15:00:00Z").toEpochMilli()
    val before=AssetBudget.period(instant-1000,true)
    val after=AssetBudget.period(instant,true)
    assertEquals(1L,before.remainingSeconds)
    assertEquals(0L,after.elapsedSeconds)
    assertEquals(31*86400L,after.remainingSeconds)
    assertEquals(3_000_000L,AssetBudget.value(after.remainingSeconds,3_000_000L,after))
    assertEquals(before.endMillis,after.startMillis)
  }
  @Test fun offlineBoundary() {
    assertNull(AssetBudget.completedGap(1000,600999,0))
    assertEquals(600L,AssetBudget.completedGap(1000,601000,0)!!.seconds)
    assertNull(AssetBudget.completedGap(1000,601000,1001))
  }
}
