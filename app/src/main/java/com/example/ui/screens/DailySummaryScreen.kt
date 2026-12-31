package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.model.Activity
import com.example.model.DailySummary
import com.example.model.TimeRecord
import com.example.ui.components.TimeDistributionBar
import com.example.ui.components.TimeRecordRow
import com.example.ui.components.categoryColor
import com.example.ui.components.netProfitColor
import com.example.ui.theme.BorderHairline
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

@Composable
fun DailySummaryScreen(
  selectedDate: String,
  todayDate: String,
  summary: DailySummary,
  records: List<TimeRecord>,
  activitiesById: Map<Long, Activity>,
  onBack: () -> Unit,
  onPreviousDay: () -> Unit,
  onNextDay: () -> Unit,
  onSelectToday: () -> Unit,
  onAddRecordForDate: () -> Unit,
  onEditRecord: (TimeRecord) -> Unit,
  onDeleteRecord: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val canGoNext = selectedDate < todayDate

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top bar with back & date navigation
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = "뒤로 가기",
              tint = TextPrimary,
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "일간 요약",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
        }

        if (selectedDate != todayDate) {
          TextButton(onClick = onSelectToday) {
            Text("오늘로 이동", color = EmeraldInvest)
          }
        }
      }
    }

    // Date Switcher Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onPreviousDay, modifier = Modifier.size(44.dp)) {
            Icon(
              imageVector = Icons.Outlined.ChevronLeft,
              contentDescription = "이전 날",
              tint = TextPrimary,
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = SeoulTimeUtils.formatKoreanFullDate(selectedDate),
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = if (selectedDate == todayDate) "오늘 · 일일 예산 86,400초" else "과거 기록 보존됨",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
          IconButton(
            onClick = onNextDay,
            enabled = canGoNext,
            modifier = Modifier.size(44.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = "다음 날",
              tint = if (canGoNext) TextPrimary else TextMuted.copy(alpha = 0.35f),
            )
          }
        }
      }
    }

    // Net Profit / Loss Summary Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
          Text(
            text = "순수익 / 순손실",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = TimeLedgerCalculator.formatKrw(summary.netProfit),
            style = MaterialTheme.typography.displayMedium,
            color = netProfitColor(summary.netProfit),
          )

          Spacer(modifier = Modifier.height(16.dp))
          HorizontalDivider(color = BorderHairline)
          Spacer(modifier = Modifier.height(14.dp))

          SummaryStatLine(
            label = "총 투자 시간 · 총 수익",
            duration = summary.investmentTime,
            amountText = TimeLedgerCalculator.formatKrw(summary.profit),
            amountColor = EmeraldInvest,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SummaryStatLine(
            label = "총 소비 시간 · 총 손실",
            duration = summary.consumptionTime,
            amountText =
              if (summary.loss > 0L) TimeLedgerCalculator.formatKrw(-summary.loss) else "0원",
            amountColor = CrimsonConsume,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SummaryStatLine(
            label = "총 유지 시간",
            duration = summary.neutralTime,
            amountText = "0원",
            amountColor = SlateNeutral,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SummaryStatLine(
            label = "미분류 시간",
            duration = summary.unclassifiedTime,
            amountText = "잔여 예산",
            amountColor = TextSecondary,
          )

          Spacer(modifier = Modifier.height(18.dp))
          TimeDistributionBar(summary = summary)
        }
      }
    }

    // Activity Distribution Breakdown
    item {
      Text(
        text = "활동별 시간 분포",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
    }

    if (summary.activityBreakdowns.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("이 날짜에 기록된 활동이 없습니다.", color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onAddRecordForDate) {
              Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("이 날짜에 기록 추가", color = EmeraldInvest)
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
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            val maxDuration =
              summary.activityBreakdowns.maxOfOrNull { it.durationSeconds }?.coerceAtLeast(1L) ?: 1L
            summary.activityBreakdowns.forEachIndexed { index, item ->
              val catColor = categoryColor(item.activity.category)
              val shareRatio =
                (item.durationSeconds.toFloat() / maxDuration.toFloat()).coerceIn(0.03f, 1f)
              val dailyPct =
                ((item.durationSeconds * 100.0) / TimeLedgerCalculator.DAILY_BUDGET_SECONDS)

              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.activity.name,
                      style = MaterialTheme.typography.bodyLarge,
                      color = TextPrimary,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        "${item.activity.category.koreanLabel} · ${item.sessionCount}회 · 하루의 ${String.format("%.1f", dailyPct)}%",
                      style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                      color = TextSecondary,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = TimeLedgerCalculator.formatKrw(item.financialImpact),
                      style = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle),
                      color = catColor,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = TimeLedgerCalculator.formatDurationKorean(item.durationSeconds, true),
                      style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                      color = TextMuted,
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp))
                      .background(UnclassifiedTrack)
                ) {
                  Box(
                    modifier =
                      Modifier.fillMaxWidth(shareRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(catColor)
                  )
                }
              }

              if (index < summary.activityBreakdowns.lastIndex) {
                Spacer(modifier = Modifier.height(14.dp))
              }
            }
          }
        }
      }
    }

    // Detailed Records for Selected Day
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "세부 시간 기록 (${records.size}건)",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        TextButton(onClick = onAddRecordForDate) {
          Text("+ 기록 추가", color = EmeraldInvest)
        }
      }
    }

    if (records.isNotEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            records.forEachIndexed { index, record ->
              TimeRecordRow(
                record = record,
                activity = activitiesById[record.activityId],
                onEditClick = { onEditRecord(record) },
                onDeleteClick = { onDeleteRecord(record.id) },
              )
              if (index < records.lastIndex) {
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

    item { Spacer(modifier = Modifier.height(20.dp)) }
  }
}

@Composable
private fun SummaryStatLine(
  label: String,
  duration: Long,
  amountText: String,
  amountColor: androidx.compose.ui.graphics.Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = TimeLedgerCalculator.formatDurationKorean(duration, includeSeconds = true),
        style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
        color = TextPrimary,
        fontWeight = FontWeight.Medium,
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = amountText,
        style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
        color = amountColor,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
