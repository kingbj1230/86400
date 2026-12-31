package com.example.data.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.TimerDataStore
import com.example.data.repository.AppSyncResult
import com.example.data.repository.TimeAssetRepository
import com.example.data.usage.AndroidUsageStatsTracker
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class UsageSyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val db = AppDatabase.getInstance(applicationContext)
    val dataStore = TimerDataStore(applicationContext)
    val tracker = AndroidUsageStatsTracker(applicationContext)
    val repository = TimeAssetRepository(db.timeAssetDao(), dataStore, tracker)

    repository.ensureSeeded()

    val today = SeoulTimeUtils.todayDateString()
    val result = repository.syncDailyAppUsage(today)

    if (result is AppSyncResult.Synced) {
      val notifPrefs = dataStore.notificationPrefsFlow.first()
      if (notifPrefs.consumptionAlertEnabled) {
        val summary = repository.observeDailySummary(today).first()
        val thresholdSec = notifPrefs.consumptionThresholdMinutes * 60L
        if (summary.consumptionTime >= thresholdSec) {
          postConsumptionThresholdNotification(
            consumptionSeconds = summary.consumptionTime,
            lossAmount = summary.loss,
          )
        }
      }
    }

    return Result.success()
  }

  private fun postConsumptionThresholdNotification(
    consumptionSeconds: Long,
    lossAmount: Long,
  ) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
          applicationContext,
          Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val nm =
      applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          "소비 시간 알림",
          NotificationManager.IMPORTANCE_DEFAULT,
        )
      nm.createNotificationChannel(channel)
    }

    val durationText = TimeLedgerCalculator.formatDurationKorean(consumptionSeconds)
    val lossText = TimeLedgerCalculator.formatKrw(-lossAmount)

    val notification =
      NotificationCompat.Builder(applicationContext, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("86,400 · 소비 시간 임계치 도달")
        .setContentText("오늘 소비 활동이 $durationText ($lossText)에 도달했습니다.")
        .setAutoCancel(true)
        .build()

    nm.notify(NOTIFICATION_ID, notification)
  }

  companion object {
    private const val WORK_NAME = "time_asset_usage_sync_periodic"
    private const val CHANNEL_ID = "consumption_alerts"
    private const val NOTIFICATION_ID = 86401

    fun schedulePeriodicSync(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<UsageSyncWorker>(15, TimeUnit.MINUTES).build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }
  }
}
