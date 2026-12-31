package com.example.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import com.example.model.ActivityCategory
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.domain.AssetBudget
import com.example.domain.OfflineGap
import com.example.model.AppTrackingStatus
import com.example.model.TimeWindow
import com.example.model.UsageStatsAppEntry

interface AppUsageTracker {
  fun getTrackingStatus(): AppTrackingStatus

  fun openUsageAccessSettingsIntent(): Intent

  suspend fun queryForegroundUsage(startMillis: Long, endMillis: Long): List<UsageStatsAppEntry>
  fun suggestedCategory(packageName: String): ActivityCategory? = null
}

class AndroidUsageStatsTracker(private val context: Context) : AppUsageTracker {

  override fun getTrackingStatus(): AppTrackingStatus {
    val usageStatsManager =
      context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        ?: return AppTrackingStatus.UNAVAILABLE

    val appOps =
      context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
        ?: return AppTrackingStatus.UNAVAILABLE

    @Suppress("DEPRECATION")
    val mode =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      } else {
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      }

    val granted =
      if (mode == AppOpsManager.MODE_DEFAULT) {
        context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        mode == AppOpsManager.MODE_ALLOWED
      }

    // Touch usageStatsManager reference cleanly
    usageStatsManager.toString()

    return if (granted) AppTrackingStatus.GRANTED else AppTrackingStatus.PERMISSION_REQUIRED
  }

  override fun openUsageAccessSettingsIntent(): Intent {
    return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      data = Uri.fromParts("package", context.packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  override suspend fun queryForegroundUsage(
    startMillis: Long,
    endMillis: Long,
  ): List<UsageStatsAppEntry> {
    if (getTrackingStatus() != AppTrackingStatus.GRANTED) return emptyList()
    if (endMillis <= startMillis) return emptyList()

    val usageStatsManager =
      context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        ?: return emptyList()

    val events = usageStatsManager.queryEvents(startMillis, endMillis)
    val event = UsageEvents.Event()

    val activeStartByPackage = mutableMapOf<String, Long>()
    val windowsByPackage = mutableMapOf<String, MutableList<TimeWindow>>()

    while (events.hasNextEvent()) {
      events.getNextEvent(event)
      if (Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE) {
        for ((name, start) in activeStartByPackage) {
          val end = event.timeStamp.coerceAtMost(endMillis)
          if (end - start >= 1000L) windowsByPackage.getOrPut(name) { mutableListOf() }.add(TimeWindow(start, end))
        }
        activeStartByPackage.clear()
        continue
      }
      val pkg = event.packageName ?: continue


      @Suppress("DEPRECATION")
      val isForeground =
        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
          event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
      @Suppress("DEPRECATION")
      val isBackground =
        event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
          event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND ||
          event.eventType == UsageEvents.Event.ACTIVITY_STOPPED

      if (isForeground) {
        val nextStart=event.timeStamp.coerceIn(startMillis,endMillis)
        for ((prev, start) in activeStartByPackage.toMap()) {
          if(prev != pkg) {
            activeStartByPackage.remove(prev)
            if(nextStart - start >= 1000L) windowsByPackage.getOrPut(prev){mutableListOf()}.add(TimeWindow(start,nextStart))
          }
        }
        if(pkg != context.packageName) activeStartByPackage.putIfAbsent(pkg, nextStart)
      } else if (isBackground) {
        val openStart = activeStartByPackage.remove(pkg)
        if (openStart != null && event.timeStamp > openStart) {
          val clampedEnd = event.timeStamp.coerceAtMost(endMillis)
          if (clampedEnd - openStart >= 1000L) {
            windowsByPackage
              .getOrPut(pkg) { mutableListOf() }
              .add(TimeWindow(openStart, clampedEnd))
          }
        }
      }
    }

    // Close any foreground session still active at endMillis
    for ((pkg, openStart) in activeStartByPackage) {
      if (endMillis - openStart >= 1000L) {
        windowsByPackage.getOrPut(pkg) { mutableListOf() }.add(TimeWindow(openStart, endMillis))
      }
    }

    val pm = context.packageManager
    return windowsByPackage.entries
      .mapNotNull { (pkg, sessions) ->
        val totalSec = sessions.sumOf { (it.endTimeMillis - it.startTimeMillis) / 1000L }
        if (totalSec <= 0L) return@mapNotNull null

        val label = resolveAppLabel(pm, pkg)
        UsageStatsAppEntry(
          packageName = pkg,
          appLabel = label,
          totalForegroundSeconds = totalSec,
          firstTimeStamp = sessions.minOf { it.startTimeMillis },
          lastTimeStamp = sessions.maxOf { it.endTimeMillis },
          sessions = sessions,
        )
      }
      .sortedByDescending { it.totalForegroundSeconds }
  }

  override fun suggestedCategory(packageName: String): ActivityCategory? {
    if (Build.VERSION.SDK_INT < 26) return null
    return runCatching {
      when(context.packageManager.getApplicationInfo(packageName,0).category) {
        ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_SOCIAL -> ActivityCategory.CONSUME
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> ActivityCategory.INVEST
        ApplicationInfo.CATEGORY_MAPS -> ActivityCategory.NEUTRAL
        else -> null
      }
    }.getOrNull()
  }

  // System-observed screen-off to screen-on/engagement intervals. Never infer inactivity from app pause.
  fun latestOfflineGap(after: Long, now: Long): OfflineGap? {
    if (Build.VERSION.SDK_INT < 28 || getTrackingStatus() != AppTrackingStatus.GRANTED) return null
    val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
    return runCatching {
      val events = manager.queryEvents(maxOf(after, now - 48 * 60 * 60 * 1000L), now)
      val event = UsageEvents.Event()
      var off: Long? = null
      var latest: OfflineGap? = null
      while (events.hasNextEvent()) {
        events.getNextEvent(event)
        when (event.eventType) {
          UsageEvents.Event.SCREEN_NON_INTERACTIVE -> if (off == null) off = event.timeStamp
          UsageEvents.Event.SCREEN_INTERACTIVE -> {
            off?.let { start -> AssetBudget.completedGap(start, event.timeStamp, after)?.let { latest = it } }
            off = null
          }
        }
      }
      latest
    }.getOrNull()
  }

  private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
    return runCatching {
        val appInfo = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(appInfo).toString()
      }
      .getOrDefault(packageName.substringAfterLast('.'))
  }
}
