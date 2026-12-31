package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActiveTimerState
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.DailySummary
import com.example.model.RecordSource
import com.example.model.TimeRecord
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.CrimsonConsume
import com.example.ui.theme.CrimsonConsumeSurface
import com.example.ui.theme.EmeraldInvest
import com.example.ui.theme.EmeraldInvestSurface
import com.example.ui.theme.SlateNeutral
import com.example.ui.theme.SlateNeutralSurface
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UnclassifiedTrack
import java.util.Calendar

fun categoryColor(category: ActivityCategory): Color =
  when (category) {
    ActivityCategory.INVEST -> EmeraldInvest
    ActivityCategory.CONSUME -> CrimsonConsume
    ActivityCategory.NEUTRAL -> SlateNeutral
  }

fun categorySurfaceColor(category: ActivityCategory): Color =
  when (category) {
    ActivityCategory.INVEST -> EmeraldInvestSurface
    ActivityCategory.CONSUME -> CrimsonConsumeSurface
    ActivityCategory.NEUTRAL -> SlateNeutralSurface
  }

fun netProfitColor(amount: Long): Color =
  when {
    amount > 0L -> EmeraldInvest
    amount < 0L -> CrimsonConsume
    else -> SlateNeutral
  }

@Composable
fun TimeDistributionBar(
  summary: DailySummary,
  modifier: Modifier = Modifier,
) {
  val total = TimeLedgerCalculator.DAILY_BUDGET_SECONDS.toFloat()
  val investRatio = (summary.investmentTime / total).coerceIn(0f, 1f)
  val consumeRatio = (summary.consumptionTime / total).coerceIn(0f, 1f)
  val neutralRatio = (summary.neutralTime / total).coerceIn(0f, 1f)
  val unclassifiedRatio = (1f - investRatio - consumeRatio - neutralRatio).coerceIn(0f, 1f)

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(12.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(UnclassifiedTrack)
    ) {
      if (investRatio > 0.002f) {
        Box(
          modifier =
            Modifier.weight(investRatio.coerceAtLeast(0.005f))
              .fillMaxHeight()
              .background(EmeraldInvest)
        )
      }
      if (consumeRatio > 0.002f) {
        Box(
          modifier =
            Modifier.weight(consumeRatio.coerceAtLeast(0.005f))
              .fillMaxHeight()
              .background(CrimsonConsume)
        )
      }
      if (neutralRatio > 0.002f) {
        Box(
          modifier =
            Modifier.weight(neutralRatio.coerceAtLeast(0.005f))
              .fillMaxHeight()
              .background(SlateNeutral)
        )
      }
      if (unclassifiedRatio > 0.002f) {
        Box(
          modifier =
            Modifier.weight(unclassifiedRatio.coerceAtLeast(0.005f))
              .fillMaxHeight()
              .background(UnclassifiedTrack)
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Unboxed metadata legend (no pill wrappers)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DistributionLegendItem(
        color = EmeraldInvest,
        label = "투자",
        seconds = summary.investmentTime,
      )
      DistributionLegendItem(
        color = CrimsonConsume,
        label = "소비",
        seconds = summary.consumptionTime,
      )
      DistributionLegendItem(
        color = SlateNeutral,
        label = "유지",
        seconds = summary.neutralTime,
      )
      DistributionLegendItem(
        color = TextMuted,
        label = "미분류",
        seconds = summary.unclassifiedTime,
      )
    }
  }
}

@Composable
private fun DistributionLegendItem(
  color: Color,
  label: String,
  seconds: Long,
) {
  val pct = ((seconds * 100.0) / TimeLedgerCalculator.DAILY_BUDGET_SECONDS).toInt()
  Column(horizontalAlignment = Alignment.Start) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color)
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = "${pct}%",
      style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
      color = TextPrimary,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun ActiveTimerBanner(
  activeTimer: ActiveTimerState,
  activity: Activity?,
  nowMillis: Long,
  onStopClick: () -> Unit,
  onCancelClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val elapsedSeconds = ((nowMillis - activeTimer.startTimeMillis) / 1000L).coerceAtLeast(0L)
  val category = activity?.category ?: ActivityCategory.NEUTRAL
  val accentColor = categoryColor(category)
  val liveImpact = elapsedSeconds * category.ratePerSecond

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = SurfaceElevated,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "진행 중",
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = " · ${category.koreanLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = activity?.name ?: "알 수 없는 활동",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = TimeLedgerCalculator.formatStopwatch(elapsedSeconds),
            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = TimeLedgerCalculator.formatKrw(liveImpact),
            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
            color = accentColor,
          )
        }
      }

      IconButton(
        onClick = onCancelClick,
        modifier = Modifier.size(44.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = "타이머 취소",
          tint = TextMuted,
        )
      }

      Spacer(modifier = Modifier.width(4.dp))

      Button(
        onClick = onStopClick,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = CanvasBlack,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(48.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Stop,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "정지",
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun TimeRecordRow(
  record: TimeRecord,
  activity: Activity?,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val category = activity?.category ?: ActivityCategory.NEUTRAL
  val accentColor = categoryColor(category)
  val impact = record.duration * category.ratePerSecond

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 60.dp)
        .clickable(onClick = onEditClick)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(categorySurfaceColor(category)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = category.koreanLabel.take(1),
        style = MaterialTheme.typography.labelLarge,
        color = accentColor,
        fontWeight = FontWeight.Bold,
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = activity?.name ?: "삭제된 활동",
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      val sourceSuffix =
        if (record.source == RecordSource.AUTO_APP) " · 앱 자동" else ""
      Text(
        text =
          "${category.koreanLabel} · ${SeoulTimeUtils.formatTimeRange(record.startTime, record.endTime)}$sourceSuffix",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = TimeLedgerCalculator.formatKrw(impact),
        style = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle),
        color = accentColor,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
      Text(
        text = TimeLedgerCalculator.formatDurationKorean(record.duration, includeSeconds = true),
        style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
        color = TextMuted,
        maxLines = 1,
      )
    }

    IconButton(
      onClick = onDeleteClick,
      modifier = Modifier.size(44.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.DeleteOutline,
        contentDescription = "기록 삭제",
        tint = TextMuted,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun CategorySegmentedSelector(
  selected: ActivityCategory,
  onSelect: (ActivityCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(CanvasBlack)
        .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    ActivityCategory.entries.forEach { category ->
      val isSelected = selected == category
      val color = categoryColor(category)
      Box(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) categorySurfaceColor(category) else Color.Transparent)
            .clickable { onSelect(category) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = category.koreanLabel,
          style = MaterialTheme.typography.labelLarge,
          color = if (isSelected) color else TextSecondary,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          maxLines = 1,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordActivityBottomSheet(
  activities: List<Activity>,
  targetDate: String,
  initialActivityId: Long? = null,
  initialManualMode: Boolean = false,
  existingRecordsForDate: List<TimeRecord>,
  onDismiss: () -> Unit,
  onStartTimer: (Long) -> Unit,
  onSaveManualDuration: (activityId: Long, startTimeMillis: Long, durationSeconds: Long) -> Unit,
  onOpenAddActivity: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var isManualMode by remember { mutableStateOf(initialManualMode) }
  var selectedCategoryFilter by remember { mutableStateOf<ActivityCategory?>(null) }
  var selectedActivityId by remember(activities, initialActivityId) {
    mutableStateOf(initialActivityId ?: activities.firstOrNull()?.id)
  }

  // Default start time: current KST time or 09:00 if past date
  val initialCal = remember(targetDate) {
    Calendar.getInstance(SeoulTimeUtils.SEOUL_TIMEZONE).apply {
      val today = SeoulTimeUtils.todayDateString()
      if (targetDate != today) {
        timeInMillis = SeoulTimeUtils.millisForTimeOnDate(targetDate, 9, 0)
      }
    }
  }
  var startHourText by remember {
    mutableStateOf(initialCal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0'))
  }
  var startMinuteText by remember {
    mutableStateOf(initialCal.get(Calendar.MINUTE).toString().padStart(2, '0'))
  }
  var hoursText by remember { mutableStateOf("1") }
  var minutesText by remember { mutableStateOf("0") }
  var secondsText by remember { mutableStateOf("0") }

  val filteredActivities =
    remember(activities, selectedCategoryFilter) {
      if (selectedCategoryFilter == null) activities
      else activities.filter { it.category == selectedCategoryFilter }
    }

  val selectedActivity = activities.find { it.id == selectedActivityId }

  val parsedDurationSeconds = remember(hoursText, minutesText, secondsText) {
    val h = hoursText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val m = minutesText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val s = secondsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    (h * 3600L) + (m * 60L) + s
  }

  val parsedStartMillis = remember(targetDate, startHourText, startMinuteText) {
    val h = (startHourText.toIntOrNull() ?: 0).coerceIn(0, 23)
    val m = (startMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
    SeoulTimeUtils.millisForTimeOnDate(targetDate, h, m, 0)
  }

  val hasOverlap =
    remember(parsedStartMillis, parsedDurationSeconds, existingRecordsForDate) {
      parsedDurationSeconds > 0L &&
        TimeLedgerCalculator.hasOverlap(
          startMillis = parsedStartMillis,
          endMillis = parsedStartMillis + parsedDurationSeconds * 1000L,
          existingRecords = existingRecordsForDate,
        )
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceCharcoal,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "활동 기록하기",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        TextButton(onClick = onOpenAddActivity) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("새 활동 추가")
        }
      }

      Text(
        text = "대상 날짜 · ${SeoulTimeUtils.formatKoreanFullDate(targetDate)}",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Mode Toggle: Timer vs Manual Duration
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CanvasBlack)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(false to "타이머 시작", true to "직접 시간 입력").forEach { (manual, label) ->
          val active = isManualMode == manual
          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) SurfaceElevated else Color.Transparent)
                .clickable { isManualMode = manual },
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

      Spacer(modifier = Modifier.height(16.dp))

      // Category Filter Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val filters = listOf<Pair<ActivityCategory?, String>>(
          null to "전체",
          ActivityCategory.INVEST to "투자",
          ActivityCategory.CONSUME to "소비",
          ActivityCategory.NEUTRAL to "유지",
        )
        filters.forEach { (cat, label) ->
          val active = selectedCategoryFilter == cat
          Surface(
            modifier = Modifier.weight(1f).heightIn(min = 40.dp).clickable {
              selectedCategoryFilter = cat
            },
            shape = RoundedCornerShape(10.dp),
            color = if (active) SurfaceSubtle else CanvasBlack,
            border = BorderStroke(1.dp, if (active) TextMuted else BorderHairline),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Activity Selection Grid
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        filteredActivities.forEach { act ->
          val isSelected = act.id == selectedActivityId
          val catColor = categoryColor(act.category)
          Surface(
            modifier = Modifier.heightIn(min = 44.dp).clickable { selectedActivityId = act.id },
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) categorySurfaceColor(act.category) else SurfaceElevated,
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) catColor else BorderHairline,
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.size(8.dp).clip(CircleShape).background(catColor)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = act.name,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) TextPrimary else TextSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }

      if (isManualMode) {
        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = BorderHairline)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "시작 시각 (Asia/Seoul)",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = startHourText,
            onValueChange = { if (it.length <= 2) startHourText = it.filter { c -> c.isDigit() } },
            label = { Text("시 (0-23)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            colors = fieldColors(),
          )
          Text(":", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
          OutlinedTextField(
            value = startMinuteText,
            onValueChange = { if (it.length <= 2) startMinuteText = it.filter { c -> c.isDigit() } },
            label = { Text("분 (0-59)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            colors = fieldColors(),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "소요 시간",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Quick preset buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            "15분" to Triple("0", "15", "0"),
            "30분" to Triple("0", "30", "0"),
            "1시간" to Triple("1", "0", "0"),
            "2시간" to Triple("2", "0", "0"),
          ).forEach { (label, preset) ->
            OutlinedButton(
              onClick = {
                hoursText = preset.first
                minutesText = preset.second
                secondsText = preset.third
              },
              modifier = Modifier.weight(1f).height(44.dp),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, BorderHairline),
              contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
            ) {
              Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = hoursText,
            onValueChange = { if (it.length <= 2) hoursText = it.filter { c -> c.isDigit() } },
            label = { Text("시간") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            colors = fieldColors(),
          )
          OutlinedTextField(
            value = minutesText,
            onValueChange = { if (it.length <= 2) minutesText = it.filter { c -> c.isDigit() } },
            label = { Text("분") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            colors = fieldColors(),
          )
          OutlinedTextField(
            value = secondsText,
            onValueChange = { if (it.length <= 2) secondsText = it.filter { c -> c.isDigit() } },
            label = { Text("초") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            colors = fieldColors(),
          )
        }

        if (selectedActivity != null && parsedDurationSeconds > 0L) {
          Spacer(modifier = Modifier.height(14.dp))
          val previewImpact = parsedDurationSeconds * selectedActivity.category.ratePerSecond
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderHairline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "예상 손익 환산",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
                Text(
                  text = "${TimeLedgerCalculator.formatSecondsComma(parsedDurationSeconds)} (${selectedActivity.category.koreanLabel})",
                  style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                  color = TextMuted,
                )
              }
              Text(
                text = TimeLedgerCalculator.formatKrw(previewImpact),
                style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                color = categoryColor(selectedActivity.category),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        if (hasOverlap) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "안내: 기존 기록과 겹치는 시간대가 포함되어 있습니다. 일간 요약에서는 중복 계산되지 않도록 자동 차감됩니다.",
            style = MaterialTheme.typography.bodySmall,
            color = AmberWarning,
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      val canSubmit =
        selectedActivity != null && (!isManualMode || parsedDurationSeconds > 0L)
      val ctaColor = selectedActivity?.let { categoryColor(it.category) } ?: EmeraldInvest

      Button(
        onClick = {
          val act = selectedActivity ?: return@Button
          if (isManualMode) {
            onSaveManualDuration(act.id, parsedStartMillis, parsedDurationSeconds)
          } else {
            onStartTimer(act.id)
          }
          onDismiss()
        },
        enabled = canSubmit,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = ctaColor,
            contentColor = CanvasBlack,
          ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        if (!isManualMode) {
          Icon(
            imageVector = Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${selectedActivity?.name ?: "활동"} 타이머 시작",
            style = MaterialTheme.typography.labelLarge,
          )
        } else {
          Text(
            text = "기록 저장하기",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRecordBottomSheet(
  record: TimeRecord,
  activities: List<Activity>,
  onDismiss: () -> Unit,
  onSave: (activityId: Long, startTimeMillis: Long, durationSeconds: Long) -> Unit,
  onDelete: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedActivityId by remember { mutableStateOf(record.activityId) }

  val initialCal = remember(record.id) {
    Calendar.getInstance(SeoulTimeUtils.SEOUL_TIMEZONE).apply { timeInMillis = record.startTime }
  }
  var startHourText by remember {
    mutableStateOf(initialCal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0'))
  }
  var startMinuteText by remember {
    mutableStateOf(initialCal.get(Calendar.MINUTE).toString().padStart(2, '0'))
  }

  val initH = (record.duration / 3600L).toInt()
  val initM = ((record.duration % 3600L) / 60L).toInt()
  val initS = (record.duration % 60L).toInt()

  var hoursText by remember { mutableStateOf(initH.toString()) }
  var minutesText by remember { mutableStateOf(initM.toString()) }
  var secondsText by remember { mutableStateOf(initS.toString()) }

  val parsedDurationSeconds = remember(hoursText, minutesText, secondsText) {
    val h = hoursText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val m = minutesText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val s = secondsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    (h * 3600L) + (m * 60L) + s
  }

  val parsedStartMillis = remember(record.date, startHourText, startMinuteText) {
    val h = (startHourText.toIntOrNull() ?: 0).coerceIn(0, 23)
    val m = (startMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
    SeoulTimeUtils.millisForTimeOnDate(record.date, h, m, 0)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceCharcoal,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "기록 수정", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        TextButton(
          onClick = {
            onDelete()
            onDismiss()
          }
        ) {
          Text("삭제", color = CrimsonConsume)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Text("활동 선택", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Spacer(modifier = Modifier.height(8.dp))

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        activities.chunked(3).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowItems.forEach { act ->
              val isSelected = act.id == selectedActivityId
              val color = categoryColor(act.category)
              Surface(
                modifier =
                  Modifier.weight(1f).heightIn(min = 44.dp).clickable {
                    selectedActivityId = act.id
                  },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) categorySurfaceColor(act.category) else SurfaceElevated,
                border = BorderStroke(1.dp, if (isSelected) color else BorderHairline),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                  Text(
                    text = act.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Text("시작 시각", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = startHourText,
          onValueChange = { if (it.length <= 2) startHourText = it.filter { c -> c.isDigit() } },
          label = { Text("시") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          colors = fieldColors(),
        )
        Text(":", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
        OutlinedTextField(
          value = startMinuteText,
          onValueChange = { if (it.length <= 2) startMinuteText = it.filter { c -> c.isDigit() } },
          label = { Text("분") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          colors = fieldColors(),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text("소요 시간", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = hoursText,
          onValueChange = { if (it.length <= 2) hoursText = it.filter { c -> c.isDigit() } },
          label = { Text("시간") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          colors = fieldColors(),
        )
        OutlinedTextField(
          value = minutesText,
          onValueChange = { if (it.length <= 2) minutesText = it.filter { c -> c.isDigit() } },
          label = { Text("분") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          colors = fieldColors(),
        )
        OutlinedTextField(
          value = secondsText,
          onValueChange = { if (it.length <= 2) secondsText = it.filter { c -> c.isDigit() } },
          label = { Text("초") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          colors = fieldColors(),
        )
      }

      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = {
          onSave(selectedActivityId, parsedStartMillis, parsedDurationSeconds)
          onDismiss()
        },
        enabled = parsedDurationSeconds > 0L,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = EmeraldInvest,
            contentColor = CanvasBlack,
          ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Text("수정 완료", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun AddOrEditActivityDialog(
  existingActivity: Activity? = null,
  onDismiss: () -> Unit,
  onConfirm: (name: String, category: ActivityCategory) -> Unit,
) {
  var name by remember { mutableStateOf(existingActivity?.name ?: "") }
  var category by remember {
    mutableStateOf(existingActivity?.category ?: ActivityCategory.INVEST)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCharcoal,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = {
      Text(
        text = if (existingActivity == null) "새 활동 추가" else "활동 수정",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("활동 이름 (예: 독서, 알고리즘)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = fieldColors(),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "활동 분류 (1초당 가치)",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        CategorySegmentedSelector(
          selected = category,
          onSelect = { category = it },
        )
        Spacer(modifier = Modifier.height(8.dp))
        val rateDesc =
          when (category) {
            ActivityCategory.INVEST -> "투자 활동은 초당 +1원의 가상 수익이 누적됩니다."
            ActivityCategory.CONSUME -> "소비 활동은 초당 -1원의 가상 손실이 누적됩니다."
            ActivityCategory.NEUTRAL -> "유지 활동은 손익 변동 없이(0원/초) 시간 예산에만 반영됩니다."
          }
        Text(
          text = rateDesc,
          style = MaterialTheme.typography.bodySmall,
          color = categoryColor(category),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isNotBlank()) {
            onConfirm(name.trim(), category)
            onDismiss()
          }
        },
        enabled = name.isNotBlank(),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = categoryColor(category),
            contentColor = CanvasBlack,
          ),
      ) {
        Text(if (existingActivity == null) "추가" else "저장")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("취소", color = TextSecondary) }
    },
  )
}

@Composable
fun fieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldInvest,
    unfocusedBorderColor = BorderHairline,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = EmeraldInvest,
    unfocusedLabelColor = TextSecondary,
    cursorColor = EmeraldInvest,
  )
