package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.Activity
import com.example.model.TimeRecord
import com.example.ui.TimeAssetViewModel
import com.example.ui.components.AddOrEditActivityDialog
import com.example.ui.components.EditRecordBottomSheet
import com.example.ui.components.RecordActivityBottomSheet
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.DailySummaryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.EmeraldInvest
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TimeAssetTheme

enum class MainTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  HOME("홈", Icons.Filled.Home, Icons.Outlined.Home),
  ACTIVITIES("활동", Icons.Filled.ListAlt, Icons.Outlined.ListAlt),
  STATISTICS("통계", Icons.Filled.BarChart, Icons.Outlined.BarChart),
  SETTINGS("설정", Icons.Filled.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      TimeAssetTheme {
        com.example.ui.TimeAssetMvp()
      }
    }
  }
}

@Composable
fun TimeAssetApp(viewModel: TimeAssetViewModel = viewModel()) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshUsageStatusAndSyncIfGranted()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val clockState by viewModel.clockState.collectAsStateWithLifecycle()
  val todayDate by viewModel.todayDate.collectAsStateWithLifecycle()
  val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
  val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
  val activities by viewModel.activities.collectAsStateWithLifecycle()
  val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()
  val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
  val todayRecords by viewModel.todayRecords.collectAsStateWithLifecycle()
  val todayAppRankings by viewModel.todayAppRankings.collectAsStateWithLifecycle()
  val selectedDateSummary by viewModel.selectedDateSummary.collectAsStateWithLifecycle()
  val selectedDateRecords by viewModel.selectedDateRecords.collectAsStateWithLifecycle()
  val weeklySummaries by viewModel.weeklySummaries.collectAsStateWithLifecycle()
  val monthlyHeatmap by viewModel.monthlyHeatmap.collectAsStateWithLifecycle()
  val investmentStreak by viewModel.investmentStreak.collectAsStateWithLifecycle()
  val dailyComparison by viewModel.dailyComparison.collectAsStateWithLifecycle()
  val frequentActivities by viewModel.frequentActivities.collectAsStateWithLifecycle()
  val usageStatus by viewModel.usageStatus.collectAsStateWithLifecycle()
  val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
  val appClassifications by viewModel.appClassifications.collectAsStateWithLifecycle()
  val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()

  val activitiesById = remember(activities) { activities.associateBy { it.id } }

  var currentTab by remember { mutableStateOf(MainTab.HOME) }
  var showingDailySummary by remember { mutableStateOf(false) }

  // Sheet & Dialog States
  var showRecordSheet by remember { mutableStateOf(false) }
  var recordSheetTargetDate by remember { mutableStateOf<String?>(null) }
  var recordSheetInitialActivityId by remember { mutableStateOf<Long?>(null) }
  var recordSheetInitialManualMode by remember { mutableStateOf(false) }

  var editingRecord by remember { mutableStateOf<TimeRecord?>(null) }
  var showAddActivityDialog by remember { mutableStateOf(false) }
  var editingActivity by remember { mutableStateOf<Activity?>(null) }

  Scaffold(
    modifier = Modifier.fillMaxSize().background(CanvasBlack),
    containerColor = CanvasBlack,
    bottomBar = {
      if (!showingDailySummary) {
        Box(modifier = Modifier.fillMaxWidth().background(SurfaceCharcoal)) {
          HorizontalDivider(color = BorderHairline)
          NavigationBar(
            containerColor = SurfaceCharcoal,
            contentColor = TextPrimary,
            tonalElevation = 0.dp,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldInvest,
                    selectedTextColor = EmeraldInvest,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                    indicatorColor = EmeraldInvest.copy(alpha = 0.14f),
                  ),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
        if (showingDailySummary) {
          DailySummaryScreen(
            selectedDate = selectedDate,
            todayDate = todayDate,
            summary = selectedDateSummary,
            records = selectedDateRecords,
            activitiesById = activitiesById,
            onBack = { showingDailySummary = false },
            onPreviousDay = { viewModel.shiftSelectedDate(-1) },
            onNextDay = { viewModel.shiftSelectedDate(1) },
            onSelectToday = { viewModel.selectDate(todayDate) },
            onAddRecordForDate = {
              recordSheetTargetDate = selectedDate
              recordSheetInitialActivityId = null
              recordSheetInitialManualMode = true
              showRecordSheet = true
            },
            onEditRecord = { editingRecord = it },
            onDeleteRecord = { viewModel.deleteRecord(it) },
          )
        } else {
          when (currentTab) {
            MainTab.HOME ->
              HomeScreen(
                clockState = clockState,
                summary = todaySummary,
                records = todayRecords,
                activitiesById = activitiesById,
                appRankings = todayAppRankings,
                usageStatus = usageStatus,
                activeTimer = activeTimer,
                nowMillis = nowMillis,
                onStopTimer = { viewModel.stopTimer() },
                onCancelTimer = { viewModel.cancelRunningTimer() },
                onOpenRecordSheet = {
                  recordSheetTargetDate = todayDate
                  recordSheetInitialActivityId = null
                  recordSheetInitialManualMode = false
                  showRecordSheet = true
                },
                onOpenDailySummary = {
                  viewModel.selectDate(todayDate)
                  showingDailySummary = true
                },
                onOpenUsageAccessSettings = {
                  runCatching {
                    context.startActivity(viewModel.getUsageAccessSettingsIntent())
                  }
                },
                onSyncUsageNow = { viewModel.syncAppUsageToday() },
                onClassifyApp = { pkg, name, cat, excluded ->
                  viewModel.classifyApp(pkg, name, cat, excluded)
                },
                onEditRecord = { editingRecord = it },
                onDeleteRecord = { viewModel.deleteRecord(it) },
              )

            MainTab.ACTIVITIES ->
              ActivitiesScreen(
                activities = activities,
                todayDate = todayDate,
                todaySummary = todaySummary,
                todayRecords = todayRecords,
                activeTimer = activeTimer,
                nowMillis = nowMillis,
                onStartTimer = { viewModel.startTimer(it) },
                onStopTimer = { viewModel.stopTimer() },
                onCancelTimer = { viewModel.cancelRunningTimer() },
                onOpenManualEntryForActivity = { activity ->
                  recordSheetTargetDate = todayDate
                  recordSheetInitialActivityId = activity.id
                  recordSheetInitialManualMode = true
                  showRecordSheet = true
                },
                onOpenAddActivity = {
                  editingActivity = null
                  showAddActivityDialog = true
                },
                onEditActivity = {
                  editingActivity = it
                  showAddActivityDialog = true
                },
                onDeleteActivity = { viewModel.deleteActivity(it) },
                onEditRecord = { editingRecord = it },
                onDeleteRecord = { viewModel.deleteRecord(it) },
              )

            MainTab.STATISTICS ->
              StatisticsScreen(
                weeklySummaries = weeklySummaries,
                monthlyHeatmap = monthlyHeatmap,
                investmentStreak = investmentStreak,
                todayAppRankings = todayAppRankings,
                comparison = dailyComparison,
                frequentActivities = frequentActivities,
                onOpenDailySummaryForDate = { date ->
                  viewModel.selectDate(date)
                  showingDailySummary = true
                },
              )

            MainTab.SETTINGS ->
              SettingsScreen(
                usageStatus = usageStatus,
                syncMessage = syncMessage,
                appClassifications = appClassifications,
                notificationPrefs = notificationPrefs,
                onOpenUsageAccessSettings = {
                  runCatching {
                    context.startActivity(viewModel.getUsageAccessSettingsIntent())
                  }
                },
                onSyncAppUsageNow = { viewModel.syncAppUsageToday() },
                onDismissSyncMessage = { viewModel.clearSyncMessage() },
                onClassifyApp = { pkg, name, cat, excluded ->
                  viewModel.classifyApp(pkg, name, cat, excluded)
                },
                onAddManualAppRule = { pkg, name, cat ->
                  viewModel.addManualAppRule(pkg, name, cat)
                },
                onToggleConsumptionAlert = { enabled, mins ->
                  viewModel.setConsumptionAlert(enabled, mins)
                },
                onClearAllRecords = { viewModel.clearAllRecords() },
              )
          }
        }
      }
    }
  }

  if (showRecordSheet) {
    val targetDate = recordSheetTargetDate ?: todayDate
    val recordsForTarget = if (targetDate == todayDate) todayRecords else selectedDateRecords
    RecordActivityBottomSheet(
      activities = activities,
      targetDate = targetDate,
      initialActivityId = recordSheetInitialActivityId,
      initialManualMode = recordSheetInitialManualMode,
      existingRecordsForDate = recordsForTarget,
      onDismiss = { showRecordSheet = false },
      onStartTimer = { activityId -> viewModel.startTimer(activityId) },
      onSaveManualDuration = { activityId, startMillis, durationSec ->
        viewModel.addManualRecord(
          activityId = activityId,
          date = targetDate,
          startTimeMillis = startMillis,
          durationSeconds = durationSec,
        )
      },
      onOpenAddActivity = {
        editingActivity = null
        showAddActivityDialog = true
      },
    )
  }

  if (editingRecord != null) {
    val rec = editingRecord!!
    EditRecordBottomSheet(
      record = rec,
      activities = activities,
      onDismiss = { editingRecord = null },
      onSave = { activityId, startMillis, durationSec ->
        viewModel.updateRecord(
          recordId = rec.id,
          activityId = activityId,
          startTimeMillis = startMillis,
          durationSeconds = durationSec,
        )
      },
      onDelete = { viewModel.deleteRecord(rec.id) },
    )
  }

  if (showAddActivityDialog) {
    AddOrEditActivityDialog(
      existingActivity = editingActivity,
      onDismiss = {
        showAddActivityDialog = false
        editingActivity = null
      },
      onConfirm = { name, category ->
        val current = editingActivity
        if (current == null) {
          viewModel.createActivity(name, category)
        } else {
          viewModel.updateActivity(current.copy(name = name, category = category))
        }
      },
    )
  }
}
