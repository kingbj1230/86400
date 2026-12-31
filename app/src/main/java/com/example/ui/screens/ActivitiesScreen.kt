package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActiveTimerState
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.DailySummary
import com.example.model.TimeRecord
import com.example.ui.components.ActiveTimerBanner
import com.example.ui.components.TimeRecordRow
import com.example.ui.components.categoryColor
import com.example.ui.components.categorySurfaceColor
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.CrimsonConsume
import com.example.ui.theme.EmeraldInvest
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ActivitiesScreen(
  activities: List<Activity>,
  todayDate: String,
  todaySummary: DailySummary,
  todayRecords: List<TimeRecord>,
  activeTimer: ActiveTimerState?,
  nowMillis: Long,
  onStartTimer: (Long) -> Unit,
  onStopTimer: () -> Unit,
  onCancelTimer: () -> Unit,
  onOpenManualEntryForActivity: (Activity) -> Unit,
  onOpenAddActivity: () -> Unit,
  onEditActivity: (Activity) -> Unit,
  onDeleteActivity: (Activity) -> Unit,
  onEditRecord: (TimeRecord) -> Unit,
  onDeleteRecord: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = 활동 목록, 1 = 오늘의 기록
  var selectedCategoryFilter by remember { mutableStateOf<ActivityCategory?>(null) }
  var pendingDeleteActivity by remember { mutableStateOf<Activity?>(null) }

  val filteredActivities =
    remember(activities, selectedCategoryFilter) {
      if (selectedCategoryFilter == null) activities
      else activities.filter { it.category == selectedCategoryFilter }
    }

  val activitiesById = remember(activities) { activities.associateBy { it.id } }
  val breakdownByActivity =
    remember(todaySummary) { todaySummary.activityBreakdowns.associateBy { it.activity.id } }

  if (pendingDeleteActivity != null) {
    val target = pendingDeleteActivity!!
    AlertDialog(
      onDismissRequest = { pendingDeleteActivity = null },
      containerColor = SurfaceCharcoal,
      title = { Text("활동 삭제", color = TextPrimary) },
      text = {
        Text(
          "'${target.name}' 활동을 삭제하시겠습니까? 이 활동으로 저장된 과거 시간 기록도 함께 삭제됩니다.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteActivity(target)
            pendingDeleteActivity = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonConsume),
        ) {
          Text("삭제", color = TextPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteActivity = null }) {
          Text("취소", color = TextSecondary)
        }
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "활동 관리",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "한 번에 하나의 활동 타이머만 실행됩니다",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        Button(
          onClick = onOpenAddActivity,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = EmeraldInvest,
              contentColor = CanvasBlack,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(44.dp),
          contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("새 활동", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
      }
    }

    if (activeTimer != null) {
      item {
        ActiveTimerBanner(
          activeTimer = activeTimer,
          activity = activitiesById[activeTimer.activityId],
          nowMillis = nowMillis,
          onStopClick = onStopTimer,
          onCancelClick = onCancelTimer,
        )
      }
    }

    // Sub-tab switcher: 활동 목록 | 오늘의 기록
    item {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCharcoal)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(0 to "활동 목록 (${activities.size})", 1 to "오늘의 기록 (${todayRecords.size})").forEach {
          (idx, label) ->
          val active = selectedSubTab == idx
          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) SurfaceSubtle else Color.Transparent)
                .clickable { selectedSubTab = idx },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = if (active) TextPrimary else TextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }

    if (selectedSubTab == 0) {
      // Category Filter
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf<Pair<ActivityCategory?, String>>(
            null to "전체",
            ActivityCategory.INVEST to "투자 (+1원)",
            ActivityCategory.CONSUME to "소비 (-1원)",
            ActivityCategory.NEUTRAL to "유지 (0원)",
          ).forEach { (cat, label) ->
            val selected = selectedCategoryFilter == cat
            val catColor = cat?.let { categoryColor(it) } ?: TextPrimary
            Surface(
              modifier =
                Modifier.weight(1f).heightIn(min = 40.dp).clickable {
                  selectedCategoryFilter = cat
                },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) SurfaceElevated else SurfaceCharcoal,
              border = BorderStroke(1.dp, if (selected) catColor else BorderHairline),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) catColor else TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Activity List
      items(filteredActivities, key = { it.id }) { activity ->
        val isRunning = activeTimer?.activityId == activity.id
        val todayStats = breakdownByActivity[activity.id]
        val catColor = categoryColor(activity.category)

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCharcoal,
          border =
            BorderStroke(
              width = if (isRunning) 1.5.dp else 1.dp,
              color = if (isRunning) catColor else BorderHairline,
            ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(categorySurfaceColor(activity.category)),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = activity.category.koreanLabel.take(1),
                  style = MaterialTheme.typography.titleMedium,
                  color = catColor,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activity.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val todayText =
                  if (todayStats != null) {
                    "오늘 ${TimeLedgerCalculator.formatDurationKorean(todayStats.durationSeconds)} · ${TimeLedgerCalculator.formatKrw(todayStats.financialImpact)}"
                  } else {
                    "${activity.category.koreanLabel} · 초당 ${if (activity.category.ratePerSecond > 0) "+1원" else if (activity.category.ratePerSecond < 0) "-1원" else "0원"}"
                  }
                Text(
                  text = todayText,
                  style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                  color = if (todayStats != null) catColor else TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              IconButton(
                onClick = { onEditActivity(activity) },
                modifier = Modifier.size(44.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = "활동 수정",
                  tint = TextMuted,
                  modifier = Modifier.size(18.dp),
                )
              }
              if (!activity.isDefault) {
                IconButton(
                  onClick = { pendingDeleteActivity = activity },
                  modifier = Modifier.size(44.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "활동 삭제",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  if (isRunning) onStopTimer() else onStartTimer(activity.id)
                },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) CrimsonConsume else catColor,
                    contentColor = CanvasBlack,
                  ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(44.dp),
              ) {
                Icon(
                  imageVector = if (isRunning) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (isRunning) "타이머 정지" else "타이머 시작",
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                )
              }

              OutlinedButton(
                onClick = { onOpenManualEntryForActivity(activity) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.weight(1f).height(44.dp),
              ) {
                Text(
                  text = "직접 입력",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimary,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    } else {
      // Today's Records Sub-tab
      item {
        Text(
          text = SeoulTimeUtils.formatKoreanFullDate(todayDate),
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
      }

      if (todayRecords.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCharcoal,
            border = BorderStroke(1.dp, BorderHairline),
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("오늘 기록된 세션이 없습니다.", color = TextSecondary)
            }
          }
        }
      } else {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCharcoal,
            border = BorderStroke(1.dp, BorderHairline),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              todayRecords.forEachIndexed { idx, record ->
                TimeRecordRow(
                  record = record,
                  activity = activitiesById[record.activityId],
                  onEditClick = { onEditRecord(record) },
                  onDeleteClick = { onDeleteRecord(record.id) },
                )
                if (idx < todayRecords.lastIndex) {
                  HorizontalDivider(
                    color = BorderHairline,
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}
