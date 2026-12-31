package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ActiveTimerState
import com.example.model.NotificationPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.timeAssetDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "time_asset_86400_datastore")

class TimerDataStore(private val context: Context) {

  val activeTimerFlow: Flow<ActiveTimerState?> =
    context.timeAssetDataStore.data.map { prefs ->
      val activityId = prefs[KEY_ACTIVITY_ID] ?: -1L
      val startTime = prefs[KEY_START_TIME] ?: -1L
      if (activityId > 0L && startTime > 0L) {
        ActiveTimerState(activityId = activityId, startTimeMillis = startTime)
      } else {
        null
      }
    }

  val notificationPrefsFlow: Flow<NotificationPreferences> =
    context.timeAssetDataStore.data.map { prefs ->
      NotificationPreferences(
        consumptionAlertEnabled = prefs[KEY_CONSUMPTION_ALERT_ENABLED] ?: false,
        consumptionThresholdMinutes = prefs[KEY_CONSUMPTION_THRESHOLD_MIN] ?: 120,
      )
    }

  val lastAutoSyncMillisFlow: Flow<Long> =
    context.timeAssetDataStore.data.map { prefs -> prefs[KEY_LAST_AUTO_SYNC] ?: 0L }

  suspend fun getActiveTimer(): ActiveTimerState? = activeTimerFlow.first()

  suspend fun saveActiveTimer(state: ActiveTimerState) {
    context.timeAssetDataStore.edit { prefs ->
      prefs[KEY_ACTIVITY_ID] = state.activityId
      prefs[KEY_START_TIME] = state.startTimeMillis
    }
  }

  suspend fun clearActiveTimer() {
    context.timeAssetDataStore.edit { prefs ->
      prefs.remove(KEY_ACTIVITY_ID)
      prefs.remove(KEY_START_TIME)
    }
  }

  suspend fun setLastAutoSyncMillis(millis: Long) {
    context.timeAssetDataStore.edit { prefs -> prefs[KEY_LAST_AUTO_SYNC] = millis }
  }

  suspend fun setConsumptionAlert(enabled: Boolean, thresholdMinutes: Int) {
    context.timeAssetDataStore.edit { prefs ->
      prefs[KEY_CONSUMPTION_ALERT_ENABLED] = enabled
      prefs[KEY_CONSUMPTION_THRESHOLD_MIN] = thresholdMinutes.coerceIn(15, 720)
    }
  }

  companion object {
    private val KEY_ACTIVITY_ID = longPreferencesKey("active_timer_activity_id")
    private val KEY_START_TIME = longPreferencesKey("active_timer_start_time_ms")
    private val KEY_LAST_AUTO_SYNC = longPreferencesKey("last_auto_sync_ms")
    private val KEY_CONSUMPTION_ALERT_ENABLED =
      booleanPreferencesKey("consumption_alert_enabled")
    private val KEY_CONSUMPTION_THRESHOLD_MIN =
      intPreferencesKey("consumption_threshold_minutes")
  }
}
