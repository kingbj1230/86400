package com.example.domain

import java.util.Calendar
import kotlin.math.roundToLong

data class BudgetPeriod(val startMillis:Long,val endMillis:Long,val elapsedSeconds:Long,val totalSeconds:Long) {
  val remainingSeconds get() = (totalSeconds-elapsedSeconds).coerceAtLeast(0)
  val progress get() = if(totalSeconds>0) elapsedSeconds.toDouble()/totalSeconds else 0.0
}
data class OfflineGap(val start:Long,val end:Long) {
  val seconds get() = (end-start)/1000
}
object AssetBudget {
  fun period(now:Long, monthly:Boolean):BudgetPeriod {
    val c=Calendar.getInstance(SeoulTimeUtils.SEOUL_TIMEZONE).apply {
      timeInMillis=now
      if(monthly) set(Calendar.DAY_OF_MONTH,1)
      set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
    }
    val start=c.timeInMillis
    c.add(if(monthly) Calendar.MONTH else Calendar.DAY_OF_MONTH,1)
    val end=c.timeInMillis
    return BudgetPeriod(start,end,((now-start)/1000).coerceIn(0,(end-start)/1000),(end-start)/1000)
  }
  fun value(seconds:Long,monthlyBudget:Long,month:BudgetPeriod):Long =
    if(month.totalSeconds<=0) 0 else (seconds.coerceAtLeast(0).toDouble()*monthlyBudget/month.totalSeconds).roundToLong()
  fun completedGap(start:Long,end:Long,after:Long):OfflineGap? =
    if(start>=after && end>start && end-start>=600_000L) OfflineGap(start,end) else null
}
