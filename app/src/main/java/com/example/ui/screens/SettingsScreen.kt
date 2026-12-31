package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.TimeLedgerCalculator
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.AppTrackingStatus
import com.example.model.NotificationPreferences
import com.example.ui.components.CategorySegmentedSelector
import com.example.ui.components.categoryColor
import com.example.ui.components.categorySurfaceColor
import com.example.ui.components.fieldColors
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

@Composable
fun SettingsScreen(
  usageStatus: AppTrackingStatus,
  syncMessage: String?,
  appClassifications: List<AppClassificationRule>,
  notificationPrefs: NotificationPreferences,
  onOpenUsageAccessSettings: () -> Unit,
  onSyncAppUsageNow: () -> Unit,
  onDismissSyncMessage: () -> Unit,
  onClassifyApp: (packageName: String, appName: String, category: ActivityCategory?, isExcluded: Boolean) -> Unit,
  onAddManualAppRule: (packageName: String, appName: String, category: ActivityCategory) -> Unit,
  onToggleConsumptionAlert: (enabled: Boolean, thresholdMinutes: Int) -> Unit,
  onClearAllRecords: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  var showAddAppRuleDialog by remember { mutableStateOf(false) }

  val unclassifiedApps =
    remember(appClassifications) {
      appClassifications.filter { it.category == null && !it.isExcluded }
    }
  val classifiedApps =
    remember(appClassifications) {
      appClassifications.filter { it.category != null || it.isExcluded }
    }

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      containerColor = SurfaceCharcoal,
      title = { Text("모든 시간 기록 초기화", color = TextPrimary) },
      text = {
        Text(
          "저장된 모든 날짜의 시간 기록을 삭제합니다. 활동 목록과 앱 분류 규칙은 유지됩니다. 이 작업은 되돌릴 수 없습니다.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onClearAllRecords()
            showClearConfirmDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonConsume),
        ) {
          Text("모두 삭제", color = TextPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirmDialog = false }) {
          Text("취소", color = TextSecondary)
        }
      },
    )
  }

  if (showAddAppRuleDialog) {
    AddAppRuleDialog(
      onDismiss = { showAddAppRuleDialog = false },
      onConfirm = { pkg, name, cat ->
        onAddManualAppRule(pkg, name, cat)
        showAddAppRuleDialog = false
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column {
        Text(
          text = "설정 및 자동 추적",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text = "Android UsageStatsManager 연동 · DataStore · WorkManager",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }

    // Android UsageStatsManager Integration Card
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
              text = "앱 사용량 자동 추적",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            val (statusLabel, statusColor) =
              when (usageStatus) {
                AppTrackingStatus.GRANTED -> "권한 허용됨" to EmeraldInvest
                AppTrackingStatus.PERMISSION_REQUIRED -> "권한 필요" to AmberWarning
                AppTrackingStatus.UNAVAILABLE -> "사용 불가" to TextMuted
              }
            Text(
              text = statusLabel,
              style = MaterialTheme.typography.labelMedium,
              color = statusColor,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text =
              "Android UsageStatsManager와 WorkManager 백그라운드 동기화로 스마트폰 사용 시간을 자동 집계합니다. 알 수 없는 앱은 소비로 간주하지 않고 '미분류'로 유지하며, 수동 기록과 겹치는 시간대는 이중 계산하지 않습니다.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )

          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onOpenUsageAccessSettings,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, BorderHairline),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.OpenInNew,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("접근 권한 설정", color = TextPrimary, maxLines = 1)
            }

            Button(
              onClick = onSyncAppUsageNow,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = EmeraldInvest,
                  contentColor = CanvasBlack,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("사용량 동기화", maxLines = 1)
            }
          }

          if (syncMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              onClick = onDismissSyncMessage,
              shape = RoundedCornerShape(10.dp),
              color = SurfaceElevated,
              border = BorderStroke(1.dp, BorderHairline),
            ) {
              Text(
                text = syncMessage,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }
          }
        }
      }
    }

    // Optional Consumption Notification Setting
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
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "소비 시간 임계치 알림 (선택)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "오늘 소비 시간이 ${notificationPrefs.consumptionThresholdMinutes}분 이상이면 알림",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            Switch(
              checked = notificationPrefs.consumptionAlertEnabled,
              onCheckedChange = { enabled ->
                onToggleConsumptionAlert(enabled, notificationPrefs.consumptionThresholdMinutes)
              },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = CanvasBlack,
                  checkedTrackColor = EmeraldInvest,
                ),
            )
          }

          if (notificationPrefs.consumptionAlertEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(60, 120, 180, 240).forEach { mins ->
                val selected = notificationPrefs.consumptionThresholdMinutes == mins
                Surface(
                  modifier =
                    Modifier.weight(1f).heightIn(min = 38.dp).clickable {
                      onToggleConsumptionAlert(true, mins)
                    },
                  shape = RoundedCornerShape(8.dp),
                  color = if (selected) SurfaceElevated else CanvasBlack,
                  border = BorderStroke(1.dp, if (selected) EmeraldInvest else BorderHairline),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${mins / 60}시간",
                      style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                      color = if (selected) EmeraldInvest else TextSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Unclassified Apps Section
    if (unclassifiedApps.isNotEmpty()) {
      item {
        Text(
          text = "미분류 앱 (${unclassifiedApps.size}개)",
          style = MaterialTheme.typography.titleMedium,
          color = AmberWarning,
        )
      }
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SurfaceCharcoal,
          border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            unclassifiedApps.forEachIndexed { idx, app ->
              AppRuleRow(
                rule = app,
                onClassify = { cat, excluded ->
                  onClassifyApp(app.packageName, app.appName, cat, excluded)
                },
              )
              if (idx < unclassifiedApps.lastIndex) {
                HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(horizontal = 16.dp))
              }
            }
          }
        }
      }
    }

    // Known / Classified App Rules
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "앱 분류 규칙 (${classifiedApps.size}개)",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        TextButton(onClick = { showAddAppRuleDialog = true }) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            tint = EmeraldInvest,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("앱 직접 추가", color = EmeraldInvest)
        }
      }
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          classifiedApps.forEachIndexed { idx, app ->
            AppRuleRow(
              rule = app,
              onClassify = { cat, excluded ->
                onClassifyApp(app.packageName, app.appName, cat, excluded)
              },
            )
            if (idx < classifiedApps.lastIndex) {
              HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(horizontal = 16.dp))
            }
          }
        }
      }
    }

    // Fixed Financial & Timezone Rules Info
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCharcoal,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Text(
            text = "86,400 시간 자산 원장 규칙",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          RuleInfoRow("일일 시간 예산", "86,400초 (고정)")
          Spacer(modifier = Modifier.height(8.dp))
          RuleInfoRow("가상 환산 비율", "1초 = 1원 (고정)")
          Spacer(modifier = Modifier.height(8.dp))
          RuleInfoRow("활동 가치 기준", "투자 +1원/초 · 소비 -1원/초 · 유지 0원/초")
          Spacer(modifier = Modifier.height(8.dp))
          RuleInfoRow("미분류 앱 처리", "손익 미반영(미분류 유지)")
          Spacer(modifier = Modifier.height(8.dp))
          RuleInfoRow("기준 시간대 및 자정 처리", "Asia/Seoul · 자정 경계 자동 분할")
          Spacer(modifier = Modifier.height(8.dp))
          RuleInfoRow("중복 시간 방지", "동일 시간대 중복 기록 시 1회만 반영")
        }
      }
    }

    // Data Reset
    item {
      OutlinedButton(
        onClick = { showClearConfirmDialog = true },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CrimsonConsume.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Text("모든 시간 기록 초기화", color = CrimsonConsume)
      }
    }

    item { Spacer(modifier = Modifier.height(20.dp)) }
  }
}

@Composable
private fun AppRuleRow(
  rule: AppClassificationRule,
  onClassify: (ActivityCategory?, Boolean) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = rule.appName,
          style = MaterialTheme.typography.bodyLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val seenSuffix =
          if (rule.lastSeenSeconds > 0L) {
            " · 오늘 ${TimeLedgerCalculator.formatDurationKorean(rule.lastSeenSeconds)}"
          } else {
            ""
          }
        Text(
          text = "${rule.packageName}$seenSuffix",
          style = MaterialTheme.typography.bodySmall,
          color = TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      val statusText =
        when {
          rule.isExcluded -> "추적 제외"
          rule.category != null -> rule.category.koreanLabel
          else -> "미분류"
        }
      val statusColor =
        when {
          rule.isExcluded -> TextMuted
          rule.category != null -> categoryColor(rule.category)
          else -> AmberWarning
        }
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelMedium,
        color = statusColor,
        fontWeight = FontWeight.SemiBold,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ActivityCategory.entries.forEach { cat ->
        val selected = !rule.isExcluded && rule.category == cat
        val catColor = categoryColor(cat)
        Surface(
          modifier =
            Modifier.weight(1f).heightIn(min = 40.dp).clickable {
              onClassify(cat, false)
            },
          shape = RoundedCornerShape(8.dp),
          color = if (selected) categorySurfaceColor(cat) else SurfaceElevated,
          border = BorderStroke(1.dp, if (selected) catColor else BorderHairline),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = cat.koreanLabel,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) catColor else TextSecondary,
              maxLines = 1,
            )
          }
        }
      }

      val excludedSelected = rule.isExcluded
      Surface(
        modifier =
          Modifier.weight(1f).heightIn(min = 40.dp).clickable {
            onClassify(null, true)
          },
        shape = RoundedCornerShape(8.dp),
        color = if (excludedSelected) SurfaceElevated else CanvasBlack,
        border = BorderStroke(1.dp, if (excludedSelected) SlateNeutral else BorderHairline),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "제외",
            style = MaterialTheme.typography.labelMedium,
            color = if (excludedSelected) TextPrimary else TextMuted,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun RuleInfoRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
      color = TextPrimary,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun AddAppRuleDialog(
  onDismiss: () -> Unit,
  onConfirm: (packageName: String, appName: String, category: ActivityCategory) -> Unit,
) {
  var appName by remember { mutableStateOf("") }
  var packageName by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(ActivityCategory.CONSUME) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCharcoal,
    title = { Text("앱 분류 규칙 추가", color = TextPrimary) },
    text = {
      Column {
        OutlinedTextField(
          value = appName,
          onValueChange = { appName = it },
          label = { Text("앱 이름 (예: 웹툰)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = fieldColors(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = packageName,
          onValueChange = { packageName = it },
          label = { Text("패키지명 (예: com.nhn.android.webtoon)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = fieldColors(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        CategorySegmentedSelector(
          selected = category,
          onSelect = { category = it },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (appName.isNotBlank() && packageName.isNotBlank()) {
            onConfirm(packageName, appName, category)
          }
        },
        enabled = appName.isNotBlank() && packageName.isNotBlank(),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = categoryColor(category),
            contentColor = CanvasBlack,
          ),
      ) {
        Text("추가")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("취소", color = TextSecondary) }
    },
  )
}
