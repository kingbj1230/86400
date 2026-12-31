package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Smartphone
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActiveTimerState
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.AppTrackingStatus
import com.example.model.AppUsageRankingItem
import com.example.model.DailyClockState
import com.example.model.DailySummary
import com.example.model.TimeRecord
import com.example.ui.components.ActiveTimerBanner
import com.example.ui.components.TimeDistributionBar
import com.example.ui.components.TimeRecordRow
import com.example.ui.components.categoryColor
import com.example.ui.components.categorySurfaceColor
import com.example.ui.components.netProfitColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.CrimsonConsume
import com.example.ui.theme.EmeraldInvest
import com.example.ui.theme.SlateNeutral
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UnclassifiedTrack
import java.util.Locale

@Composable
fun HomeScreen(
  clockState: DailyClockState,
  summary: DailySummary,
  records: List<TimeRecord>,
  activitiesById: Map<Long, Activity>,
  appRankings: List<AppUsageRankingItem>,
  usageStatus: AppTrackingStatus,
  activeTimer: ActiveTimerState?,
  nowMillis: Long,
  onStopTimer: () -> Unit,
  onCancelTimer: () -> Unit,
  onOpenRecordSheet: () -> Unit,
  onOpenDailySummary: () -> Unit,
  onOpenUsageAccessSettings: () -> Unit,
  onSyncUsageNow: () -> Unit,
  onClassifyApp: (packageName: String, appName: String, category: ActivityCategory?, isExcluded: Boolean) -> Unit,
  onEditRecord: (TimeRecord) -> Unit,
  onDeleteRecord: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val netColor = netProfitColor(summary.netProfit)
  val netStatusLabel =
    when {
      summary.netProfit > 0L -> "오늘의 가상 순수익"
      summary.netProfit < 0L -> "오늘의 가상 순손실"
      else -> "오늘의 가상 손익"
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. App logo & date (Asia/Seoul)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "86,400",
            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = clockState.formattedDateWithWeekday,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }

        Surface(
          onClick = onOpenDailySummary,
          shape = RoundedCornerShape(10.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = TextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "일간 요약",
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // 2. Real-time Clock (HH:MM:SS) & 3. Daily Progress Indicator & 4. Remaining Time Until Midnight
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column {
              Text(
                text = "현재 시각 (Asia/Seoul)",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = clockState.formattedTimeHHMMSS,
                style = MaterialTheme.typography.displayMedium.merge(TabularNumberStyle),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "오늘 경과율",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = String.format(Locale.US, "%.2f%%", clockState.dailyProgressPercent),
                style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle),
                color = EmeraldInvest,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Daily Progress Bar (independent of smartphone usage time)
          val progressFraction =
            (clockState.dailyProgressPercent / 100.0).toFloat().coerceIn(0f, 1f)
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(UnclassifiedTrack)
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(progressFraction.coerceAtLeast(0.004f))
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(5.dp))
                  .background(EmeraldInvest)
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Elapsed & Remaining Time Until Midnight
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "자정 이후 경과",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
              Text(
                text =
                  "${TimeLedgerCalculator.formatDurationKorean(clockState.elapsedSecondsSinceMidnight, true)} (${TimeLedgerCalculator.formatSecondsComma(clockState.elapsedSecondsSinceMidnight)})",
                style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                color = TextSecondary,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "자정까지 남은 시간",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
              Text(
                text =
                  "${TimeLedgerCalculator.formatStopwatch(clockState.remainingSecondsUntilMidnight)} (${TimeLedgerCalculator.formatSecondsComma(clockState.remainingSecondsUntilMidnight)})",
                style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }

    // Active Running Manual Timer (for offline activities)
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

    // 5. Today's Virtual Net Profit / Loss
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "일일 시간 예산 · 86,400초",
              style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
              color = TextSecondary,
            )
            Text(
              text = "1초 = 1원",
              style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
              color = TextMuted,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = netStatusLabel,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = TimeLedgerCalculator.formatKrw(summary.netProfit),
            style = MaterialTheme.typography.displayLarge,
            color = netColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Spacer(modifier = Modifier.height(16.dp))
          HorizontalDivider(color = BorderHairline)
          Spacer(modifier = Modifier.height(12.dp))

          Row(modifier = Modifier.fillMaxWidth()) {
            LedgerMiniMetric(
              label = "투자 수익",
              value = TimeLedgerCalculator.formatKrw(summary.profit),
              valueColor = EmeraldInvest,
              modifier = Modifier.weight(1f),
            )
            LedgerMiniMetric(
              label = "소비 손실",
              value =
                if (summary.loss > 0L) TimeLedgerCalculator.formatKrw(-summary.loss) else "0원",
              valueColor = CrimsonConsume,
              modifier = Modifier.weight(1f),
            )
            LedgerMiniMetric(
              label = "미분류 예산",
              value = TimeLedgerCalculator.formatSecondsComma(summary.unclassifiedTime),
              valueColor = TextPrimary,
              modifier = Modifier.weight(1f),
              alignEnd = true,
            )
          }
        }
      }
    }

    // 6. Total Smartphone Usage Time (Android UsageStatsManager)
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Smartphone,
                contentDescription = null,
                tint = EmeraldInvest,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "오늘 스마트폰 총 사용 시간",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
            }
            if (usageStatus == AppTrackingStatus.GRANTED) {
              IconButton(onClick = onSyncUsageNow, modifier = Modifier.size(40.dp)) {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = "사용량 새로고침",
                  tint = TextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          if (usageStatus == AppTrackingStatus.GRANTED) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = TimeLedgerCalculator.formatDurationKorean(summary.totalSmartphoneUsageTime, true),
              style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle),
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                "UsageStatsManager 자동 수집 · 미분류 앱 ${TimeLedgerCalculator.formatDurationKorean(summary.unclassifiedAppTime)} 포함",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                "실제 스마트폰 앱 사용 시간을 자동으로 가져오려면 Android '사용 정보 접근 권한(PACKAGE_USAGE_STATS)' 허용이 필요합니다.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onOpenUsageAccessSettings,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, BorderHairline),
              modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.OpenInNew,
                contentDescription = null,
                tint = EmeraldInvest,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("사용 정보 접근 권한 허용하기", color = TextPrimary)
            }
          }
        }
      }
    }

    // 7. Investment vs Consumption Time (+ Neutral, Unclassified, Distribution Bar & Offline Manual CTA)
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Text(
            text = "투자 vs 소비 시간",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          TimeDistributionBar(summary = summary)
          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TimeBreakdownTile(
              title = "투자 시간",
              durationSeconds = summary.investmentTime,
              amountText = TimeLedgerCalculator.formatKrw(summary.profit),
              accentColor = EmeraldInvest,
              modifier = Modifier.weight(1f),
            )
            TimeBreakdownTile(
              title = "소비 시간",
              durationSeconds = summary.consumptionTime,
              amountText =
                if (summary.loss > 0L) TimeLedgerCalculator.formatKrw(-summary.loss) else "0원",
              accentColor = CrimsonConsume,
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TimeBreakdownTile(
              title = "유지 시간",
              durationSeconds = summary.neutralTime,
              amountText = "0원",
              accentColor = SlateNeutral,
              modifier = Modifier.weight(1f),
            )
            TimeBreakdownTile(
              title = "미분류 앱 · 미분류",
              durationSeconds = summary.unclassifiedAppTime,
              amountText = "손익 미반영",
              accentColor = AmberWarning,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = onOpenRecordSheet,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldInvest,
                contentColor = CanvasBlack,
              ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "오프라인 활동 기록하기 (독서·운동·종이 공부)",
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // 8. Most Frequently Used Applications (with instant reclassification!)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "자주 사용한 앱 순위",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = "분류 터치로 즉시 변경",
          style = MaterialTheme.typography.bodySmall,
          color = TextMuted,
        )
      }
    }

    if (appRankings.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text =
                if (usageStatus == AppTrackingStatus.GRANTED) {
                  "오늘 수집된 앱 사용 기록이 아직 없습니다."
                } else {
                  "사용 정보 접근 권한을 허용하면 앱별 사용 순위가 표시됩니다."
                },
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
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
            val topApps = appRankings.take(6)
            topApps.forEachIndexed { idx, app ->
              AppRankingQuickRow(
                rank = idx + 1,
                item = app,
                onSelectCategory = { cat ->
                  onClassifyApp(app.packageName, app.appName, cat, false)
                },
              )
              if (idx < topApps.lastIndex) {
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

    // 9. Recent Activity Records
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "최근 활동 기록",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = "총 ${records.size}건",
          style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
          color = TextSecondary,
        )
      }
    }

    if (records.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "오늘 기록된 활동 내역이 없습니다",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "종이책 독서, 운동 같은 오프라인 활동을 기록하거나 앱 사용량을 동기화해 보세요.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onOpenRecordSheet) {
              Text("지금 활동 기록하기", color = EmeraldInvest)
            }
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
            val recent = records.take(15)
            recent.forEachIndexed { index, record ->
              TimeRecordRow(
                record = record,
                activity = activitiesById[record.activityId],
                onEditClick = { onEditRecord(record) },
                onDeleteClick = { onDeleteRecord(record.id) },
              )
              if (index < recent.lastIndex) {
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

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun AppRankingQuickRow(
  rank: Int,
  item: AppUsageRankingItem,
  onSelectCategory: (ActivityCategory) -> Unit,
) {
  val catColor = item.category?.let { categoryColor(it) } ?: AmberWarning
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "$rank",
        style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
        color = TextMuted,
        modifier = Modifier.width(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.appName,
          style = MaterialTheme.typography.bodyLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val catText =
          when {
            item.isExcluded -> "추적 제외"
            item.category != null -> item.category.koreanLabel
            else -> "미분류 (손익 미반영)"
          }
        Text(
          text = "$catText · ${TimeLedgerCalculator.formatDurationKorean(item.durationSeconds, true)}",
          style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
          color = catColor,
        )
      }
      Text(
        text =
          if (item.category == null || item.isExcluded) "0원"
          else TimeLedgerCalculator.formatKrw(item.financialImpact),
        style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
        color = catColor,
        fontWeight = FontWeight.SemiBold,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ActivityCategory.entries.forEach { cat ->
        val selected = !item.isExcluded && item.category == cat
        val btnColor = categoryColor(cat)
        Surface(
          modifier =
            Modifier.weight(1f).heightIn(min = 36.dp).clickable { onSelectCategory(cat) },
          shape = RoundedCornerShape(8.dp),
          color = if (selected) categorySurfaceColor(cat) else SurfaceElevated,
          border = BorderStroke(1.dp, if (selected) btnColor else BorderHairline),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = cat.koreanLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (selected) btnColor else TextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LedgerMiniMetric(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
  alignEnd: Boolean = false,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
      color = valueColor,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun TimeBreakdownTile(
  title: String,
  durationSeconds: Long,
  amountText: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = SurfaceElevated,
    border = BorderStroke(1.dp, BorderHairline),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = TimeLedgerCalculator.formatDurationKorean(durationSeconds),
        style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "${TimeLedgerCalculator.formatSecondsComma(durationSeconds)} · $amountText",
        style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
