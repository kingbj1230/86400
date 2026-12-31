package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.AppUsageRankingItem
import com.example.model.DailySummary
import com.example.model.InvestmentStreak
import com.example.model.MonthlyHeatmapCell
import com.example.ui.DailyComparison
import com.example.ui.FrequentActivityStat
import com.example.ui.components.categoryColor
import com.example.ui.components.categorySurfaceColor
import com.example.ui.components.netProfitColor
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CrimsonConsume
import com.example.ui.theme.EmeraldInvest
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UnclassifiedTrack
import kotlin.math.abs

@Composable
fun StatisticsScreen(
  weeklySummaries: List<DailySummary>,
  monthlyHeatmap: List<MonthlyHeatmapCell>,
  investmentStreak: InvestmentStreak,
  todayAppRankings: List<AppUsageRankingItem>,
  comparison: DailyComparison?,
  frequentActivities: List<FrequentActivityStat>,
  onOpenDailySummaryForDate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalNet7d = weeklySummaries.sumOf { it.netProfit }
  val totalInvest7d = weeklySummaries.sumOf { it.investmentTime }
  val totalConsume7d = weeklySummaries.sumOf { it.consumptionTime }
  val daysCount = weeklySummaries.size.coerceAtLeast(1)

  var focusedDate by remember(weeklySummaries) {
    mutableStateOf(weeklySummaries.lastOrNull()?.date)
  }
  val focusedSummary = weeklySummaries.find { it.date == focusedDate } ?: weeklySummaries.lastOrNull()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column {
        Text(
          text = "통계 및 분석",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text = "주간 추이 · 투자 연속 기록 · 30일 히트맵 · 앱 순위",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }

    // 7-day cumulative summary & Investment Streak
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column {
              Text(
                text = "최근 7일 누적 순수익",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = TimeLedgerCalculator.formatKrw(totalNet7d),
                style = MaterialTheme.typography.displayMedium,
                color = netProfitColor(totalNet7d),
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "투자 연속 달성",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "${investmentStreak.currentStreakDays}일",
                style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                color = EmeraldInvest,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "최장 ${investmentStreak.longestStreakDays}일",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = TextMuted,
              )
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
          HorizontalDivider(color = BorderHairline)
          Spacer(modifier = Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("일평균 투자", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = TimeLedgerCalculator.formatDurationKorean(totalInvest7d / daysCount),
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                color = EmeraldInvest,
              )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
              Text("일평균 소비", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = TimeLedgerCalculator.formatDurationKorean(totalConsume7d / daysCount),
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                color = CrimsonConsume,
              )
            }
          }
        }
      }
    }

    // Daily Net Profit/Loss Diverging Bar Chart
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
            Text(
              text = "7일 순수익 / 순손실",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "날짜 탭하여 선택",
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
            )
          }

          if (focusedSummary != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              onClick = { onOpenDailySummaryForDate(focusedSummary.date) },
              shape = RoundedCornerShape(12.dp),
              color = SurfaceElevated,
              border = BorderStroke(1.dp, BorderHairline),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = SeoulTimeUtils.formatKoreanFullDate(focusedSummary.date),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                  )
                  Text(
                    text = TimeLedgerCalculator.formatKrw(focusedSummary.netProfit),
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                    color = netProfitColor(focusedSummary.netProfit),
                    fontWeight = FontWeight.Bold,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text("상세 보기", style = MaterialTheme.typography.labelMedium, color = EmeraldInvest)
                  Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = EmeraldInvest,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          NetProfitDivergingChart(
            summaries = weeklySummaries,
            selectedDate = focusedDate,
            onSelectDate = { focusedDate = it },
          )
        }
      }
    }

    // Investment vs Consumption 7-Day Grouped Bar Chart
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
            Text(
              text = "투자 · 소비 시간 추이",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(EmeraldInvest)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("투자", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.width(10.dp))
              Box(
                modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(CrimsonConsume)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("소비", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
          InvestConsumeGroupedChart(summaries = weeklySummaries)
        }
      }
    }

    // 30-Day Monthly Usage Heatmap
    if (monthlyHeatmap.isNotEmpty()) {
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
              Text(
                text = "최근 30일 손익 히트맵",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "날짜 탭하여 요약 보기",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            MonthlyHeatmapGrid(
              cells = monthlyHeatmap,
              onSelectDate = onOpenDailySummaryForDate,
            )
          }
        }
      }
    }

    // Daily Comparison Card (Yesterday vs Today)
    if (comparison != null) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
              text = "어제 vs 오늘 비교",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(14.dp))

            ComparisonRow(
              label = "어제 대비 순수익 변화",
              valueText = TimeLedgerCalculator.formatKrw(comparison.netProfitDeltaFromYesterday),
              valueColor = netProfitColor(comparison.netProfitDeltaFromYesterday),
            )
            Spacer(modifier = Modifier.height(10.dp))
            ComparisonRow(
              label = "어제 대비 투자 시간",
              valueText = formatSignedDuration(comparison.investmentDeltaFromYesterday),
              valueColor =
                if (comparison.investmentDeltaFromYesterday >= 0L) EmeraldInvest else CrimsonConsume,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ComparisonRow(
              label = "어제 대비 소비 시간",
              valueText = formatSignedDuration(comparison.consumptionDeltaFromYesterday),
              valueColor =
                if (comparison.consumptionDeltaFromYesterday <= 0L) EmeraldInvest else CrimsonConsume,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ComparisonRow(
              label = "어제 대비 스마트폰 사용량",
              valueText = formatSignedDuration(comparison.smartphoneUsageDeltaFromYesterday),
              valueColor = TextSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ComparisonRow(
              label = "7일 평균 일일 순수익",
              valueText = TimeLedgerCalculator.formatKrw(comparison.sevenDayAverageNetProfit),
              valueColor = netProfitColor(comparison.sevenDayAverageNetProfit),
            )
          }
        }
      }
    }

    // Today's Daily App Usage Rankings
    if (todayAppRankings.isNotEmpty()) {
      item {
        Text(
          text = "오늘 앱 사용 순위",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
      }
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            todayAppRankings.take(8).forEachIndexed { idx, app ->
              val color = app.category?.let { categoryColor(it) } ?: TextSecondary
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${idx + 1}",
                  style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                  color = TextMuted,
                  modifier = Modifier.width(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = app.category?.koreanLabel ?: if (app.isExcluded) "제외" else "미분류",
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                  )
                }
                Text(
                  text = TimeLedgerCalculator.formatDurationKorean(app.durationSeconds, true),
                  style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                  color = TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              if (idx < minOf(7, todayAppRankings.lastIndex)) {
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

    // Most Frequently Used Activities
    item {
      Text(
        text = "최근 7일 최다 기록 활동",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
    }

    if (frequentActivities.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "최근 7일간 기록된 활동이 아직 없습니다.",
              style = MaterialTheme.typography.bodyMedium,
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
            frequentActivities.forEachIndexed { idx, stat ->
              val catColor = categoryColor(stat.activity.category)
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(RoundedCornerShape(9.dp))
                      .background(categorySurfaceColor(stat.activity.category)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                    color = catColor,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stat.activity.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${stat.activity.category.koreanLabel} · ${stat.sessionCount}회 기록",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = TimeLedgerCalculator.formatKrw(stat.totalImpact),
                    style = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle),
                    color = catColor,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = TimeLedgerCalculator.formatDurationKorean(stat.totalSeconds),
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                    color = TextMuted,
                  )
                }
              }
              if (idx < frequentActivities.lastIndex) {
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
private fun MonthlyHeatmapGrid(
  cells: List<MonthlyHeatmapCell>,
  onSelectDate: (String) -> Unit,
) {
  val rows = cells.chunked(6)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    rows.forEach { rowCells ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        rowCells.forEach { cell ->
          val bgColor =
            when {
              cell.netProfit >= 7200L -> EmeraldInvest.copy(alpha = 0.85f)
              cell.netProfit > 0L -> EmeraldInvest.copy(alpha = 0.42f)
              cell.netProfit <= -7200L -> CrimsonConsume.copy(alpha = 0.85f)
              cell.netProfit < 0L -> CrimsonConsume.copy(alpha = 0.42f)
              else -> UnclassifiedTrack
            }
          Box(
            modifier =
              Modifier.weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .clickable { onSelectDate(cell.date) },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${cell.dayOfMonth}",
              style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
              color = TextPrimary,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        repeat(6 - rowCells.size) { Spacer(modifier = Modifier.weight(1f)) }
      }
    }
  }
}

@Composable
private fun NetProfitDivergingChart(
  summaries: List<DailySummary>,
  selectedDate: String?,
  onSelectDate: (String) -> Unit,
) {
  if (summaries.isEmpty()) return
  val maxAbs = summaries.maxOfOrNull { abs(it.netProfit) }?.coerceAtLeast(3600L) ?: 3600L

  Column(modifier = Modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
      val midY = size.height / 2f
      val count = summaries.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())

      drawLine(
        color = BorderHairline,
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.dp.toPx(),
      )

      summaries.forEachIndexed { index, summary ->
        val centerX = slotWidth * index + slotWidth / 2f
        val ratio = (abs(summary.netProfit).toFloat() / maxAbs.toFloat()).coerceIn(0f, 1f)
        val barHeight = (ratio * (midY - 8.dp.toPx())).coerceAtLeast(
          if (summary.netProfit == 0L) 3.dp.toPx() else 6.dp.toPx()
        )
        val color =
          when {
            summary.netProfit > 0L -> EmeraldInvest
            summary.netProfit < 0L -> CrimsonConsume
            else -> TextMuted
          }
        val alpha = if (selectedDate == null || selectedDate == summary.date) 1f else 0.45f
        val topY = if (summary.netProfit >= 0L) midY - barHeight else midY

        drawRoundRect(
          color = color.copy(alpha = alpha),
          topLeft = Offset(centerX - barWidth / 2f, topY),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
      summaries.forEach { summary ->
        val isSelected = summary.date == selectedDate
        Column(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable { onSelectDate(summary.date) }
              .padding(vertical = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = SeoulTimeUtils.formatDayOfWeekShort(summary.date),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) TextPrimary else TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
          )
          Text(
            text = SeoulTimeUtils.formatShortMonthDay(summary.date),
            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
            color = if (isSelected) EmeraldInvest else TextMuted,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
private fun InvestConsumeGroupedChart(summaries: List<DailySummary>) {
  if (summaries.isEmpty()) return
  val maxSeconds =
    summaries
      .maxOfOrNull { maxOf(it.investmentTime, it.consumptionTime) }
      ?.coerceAtLeast(3600L) ?: 3600L

  Column(modifier = Modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(124.dp)) {
      val baselineY = size.height - 4.dp.toPx()
      val usableHeight = size.height - 12.dp.toPx()
      val count = summaries.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val singleBarWidth = (slotWidth * 0.24f).coerceAtMost(14.dp.toPx())
      val gap = 3.dp.toPx()

      drawLine(
        color = BorderHairline,
        start = Offset(0f, baselineY),
        end = Offset(size.width, baselineY),
        strokeWidth = 1.dp.toPx(),
      )

      summaries.forEachIndexed { index, summary ->
        val centerX = slotWidth * index + slotWidth / 2f

        val investH =
          ((summary.investmentTime.toFloat() / maxSeconds.toFloat()) * usableHeight).coerceAtLeast(
            if (summary.investmentTime > 0L) 4.dp.toPx() else 2.dp.toPx()
          )
        drawRoundRect(
          color = EmeraldInvest,
          topLeft = Offset(centerX - singleBarWidth - gap / 2f, baselineY - investH),
          size = Size(singleBarWidth, investH),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )

        val consumeH =
          ((summary.consumptionTime.toFloat() / maxSeconds.toFloat()) * usableHeight).coerceAtLeast(
            if (summary.consumptionTime > 0L) 4.dp.toPx() else 2.dp.toPx()
          )
        drawRoundRect(
          color = CrimsonConsume,
          topLeft = Offset(centerX + gap / 2f, baselineY - consumeH),
          size = Size(singleBarWidth, consumeH),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
      summaries.forEach { summary ->
        Text(
          text = SeoulTimeUtils.formatDayOfWeekShort(summary.date),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun ComparisonRow(
  label: String,
  valueText: String,
  valueColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Text(
      text = valueText,
      style = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle),
      color = valueColor,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

private fun formatSignedDuration(deltaSeconds: Long): String {
  val prefix = if (deltaSeconds > 0L) "+" else if (deltaSeconds < 0L) "-" else ""
  return "$prefix${TimeLedgerCalculator.formatDurationKorean(abs(deltaSeconds))}"
}
