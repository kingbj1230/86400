package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AssetBudget
import com.example.domain.OfflineGap
import com.example.domain.SeoulTimeUtils
import com.example.domain.TimeLedgerCalculator
import com.example.data.usage.AndroidUsageStatsTracker
import com.example.model.ActivityCategory
import com.example.model.AppTrackingStatus
import com.example.model.AppUsageRankingItem
import com.example.model.DailySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

private fun money(n:Long) = NumberFormat.getIntegerInstance(Locale.KOREA).format(n) + "원"
private fun duration(n:Long)=TimeLedgerCalculator.formatDurationKorean(n.coerceAtLeast(0),true)

@Composable
fun TimeAssetMvp(vm:TimeAssetViewModel = viewModel()) {
  val context=LocalContext.current
  val prefs=remember { context.getSharedPreferences("time_asset_mvp",0) }
  var budget by remember { mutableLongStateOf(prefs.getLong("monthly_budget",0L)) }
  var step by remember { mutableIntStateOf(if(budget>0) 3 else 0) }
  var input by remember { mutableStateOf(if(budget>0) budget.toString() else "3000000") }
  var monthly by remember { mutableStateOf(prefs.getBoolean("monthly_mode",true)) }
  var checkinEnabled by remember { mutableStateOf(prefs.getBoolean("checkin",true)) }
  var gap by remember { mutableStateOf<OfflineGap?>(null) }
  var checkinBusy by remember { mutableStateOf(false) }
  var checkedThrough by remember { mutableLongStateOf(prefs.getLong("checked_through",System.currentTimeMillis())) }
  var resumeCount by remember { mutableIntStateOf(0) }
  val lifecycle=LocalLifecycleOwner.current.lifecycle
  val tracker=remember { AndroidUsageStatsTracker(context) }
  DisposableEffect(lifecycle) {
    val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) {
      vm.refreshUsageStatusAndSyncIfGranted(); resumeCount++
    } }
    lifecycle.addObserver(observer); onDispose { lifecycle.removeObserver(observer) }
  }
  val now by vm.nowMillis.collectAsStateWithLifecycle()
  val clock by vm.clockState.collectAsStateWithLifecycle()
  val today by vm.todaySummary.collectAsStateWithLifecycle()
  val month by vm.monthlySummaries.collectAsStateWithLifecycle()
  val rankings by vm.todayAppRankings.collectAsStateWithLifecycle()
  val records by vm.todayRecords.collectAsStateWithLifecycle()
  val activities by vm.activities.collectAsStateWithLifecycle()
  val usageStatus by vm.usageStatus.collectAsStateWithLifecycle()
  var selectedApp by remember { mutableStateOf<AppUsageRankingItem?>(null) }
  var page by remember { mutableIntStateOf(0) }
  var removeRecord by remember { mutableStateOf<Long?>(null) }
  var showManual by remember { mutableStateOf(false) }
  var manualMinutes by remember { mutableStateOf("30") }
  var manualLabel by remember { mutableStateOf("공부") }
  val quickActivities=listOf("공부" to ActivityCategory.INVEST,"업무" to ActivityCategory.INVEST,"운동" to ActivityCategory.INVEST,"식사" to ActivityCategory.NEUTRAL,"휴식" to ActivityCategory.NEUTRAL,"수면" to ActivityCategory.NEUTRAL,"사람들과 시간" to ActivityCategory.NEUTRAL,"기타" to ActivityCategory.NEUTRAL)


  LaunchedEffect(resumeCount,step,checkinEnabled,usageStatus) {
    if(step==3 && checkinEnabled && usageStatus==AppTrackingStatus.GRANTED && gap==null) {
      val found=withContext(Dispatchers.IO){tracker.latestOfflineGap(checkedThrough,System.currentTimeMillis())}
      if(found!=null) gap=found
    }
  }
  fun finishGap(end:Long) {
    checkedThrough=end
    prefs.edit().putLong("checked_through",end).apply()
    gap=null;checkinBusy=false
  }
  fun finishOnboarding() {
    val n=input.toLongOrNull()?.takeIf { it in 1..1_000_000_000L } ?: return
    budget=n
    checkedThrough=System.currentTimeMillis()
    prefs.edit().putLong("monthly_budget",n).putLong("checked_through",checkedThrough).apply()
    step=3
  }
  Scaffold(bottomBar={
    if(step==3) NavigationBar {
      listOf("홈","기록","통계","설정").forEachIndexed { index,label ->
        NavigationBarItem(selected=page==index,onClick={page=index},icon={Text(listOf("⌂","≡","▥","⚙")[index],style=MaterialTheme.typography.titleLarge)},label={Text(label)})
      }
    }
  }) { padding ->
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
      Text("86,400",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
      if(step<3) {
        Text("시작하기  •  ${step+1} / 3",style=MaterialTheme.typography.labelLarge)
        when(step) {
          0 -> { Text("당신의 하루에는\n86,400초가 있습니다.",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
            Text("누구에게나 같은 시간이 주어지지만, 그 시간을 어떻게 쓸지는 당신이 결정합니다.")
            Text("시간을 평가하는 것이 아니라, 내가 중요하게 여기는 일에 시간을 배분하는 연습이에요.")
          }
          1 -> { Text("한 달의 시간에\n얼마의 가치를 둘까요?",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            Text("실제 급여나 사람의 가치를 측정하는 금액이 아닌, 시간 사용을 느껴보기 위한 나만의 가상 기준입니다.")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
              listOf(1_000_000,3_000_000,5_000_000).forEach { n -> FilterChip(selected=input==n.toString(),onClick={input=n.toString()},label={Text("${n/10000}만원")}) }
            }
            OutlinedTextField(input,{input=it.filter(Char::isDigit).take(10)},label={Text("월간 가상 가치 (원)")},singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
          }
          2 -> { Text("나를 위한 시간 사용",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            Text("공부, 일, 운동, 휴식, 관계 모두 소중한 시간입니다. 자동 앱 분류는 제안일 뿐 언제든 수정할 수 있어요.")
            Text("휴대폰 사용 기록은 Android 사용 정보 접근을 직접 허용해야 가져옵니다. 기록은 이 기기에만 저장됩니다. 허용하지 않아도 사용할 수 있어요.")
            Text("화면을 10분 이상 끄면 다음에 앱을 열었을 때 확인 가능한 최근 구간을 묻습니다. 건너뛰어도 괜찮아요.")
          }
        }
        Button(onClick={if(step==2)finishOnboarding() else step++},enabled=step!=1 || (input.toLongOrNull() ?: 0) in 1..1_000_000_000L,modifier=Modifier.fillMaxWidth()){Text(if(step==2)"내 시간 자산 시작" else "다음")}
        if(step>0)TextButton(onClick={step--}){Text("이전")}
      } else {
        val monthPeriod=AssetBudget.period(now,true)
        val period=AssetBudget.period(now,monthly)
        val selected=if(monthly) month else listOf(today)
        val invested=selected.sumOf{it.investmentTime}
        val spent=selected.sumOf{it.consumptionTime}
        val neutral=selected.sumOf{it.neutralTime}
        val unknown=(period.elapsedSeconds-invested-spent-neutral).coerceAtLeast(0)
        when(page) {
          0 -> {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              FilterChip(monthly,{monthly=true;prefs.edit().putBoolean("monthly_mode",true).apply()},{Text("이번 달")})
              FilterChip(!monthly,{monthly=false;prefs.edit().putBoolean("monthly_mode",false).apply()},{Text("오늘")})
            }
            Card(shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth()) {
              Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text("남은 시간 자산",style=MaterialTheme.typography.titleMedium)
                Text(money(AssetBudget.value(period.remainingSeconds,budget,monthPeriod)),style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                LinearProgressIndicator(progress={period.progress.toFloat()},modifier=Modifier.fillMaxWidth())
                Text("경과 %.1f%%  ·  남은 %s".format(Locale.KOREA,period.progress*100,duration(period.remainingSeconds)),style=MaterialTheme.typography.bodySmall)
                Text("현재 시각  ${clock.formattedTimeHHMMSS}",style=MaterialTheme.typography.titleMedium)
                Text("가상 시간 가치 • 실제 수익이나 손실이 아닙니다.",style=MaterialTheme.typography.bodySmall)
              }
            }
            Text("시간의 쓰임",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
            AssetRow("투자",invested,budget,monthPeriod)
            AssetRow("소비",spent,budget,monthPeriod)
            AssetRow("휴식·일상",neutral,budget,monthPeriod)
            AssetRow("기타 (미기록)",unknown,budget,monthPeriod)
            Text("지난 시간에는 이미 사용한 시간도 포함됩니다. 기록은 남은 시간에서 다시 차감하지 않아요.",style=MaterialTheme.typography.bodySmall)
            PermissionCard(usageStatus,{context.startActivity(vm.getUsageAccessSettingsIntent())},{vm.syncAppUsageToday()})
          }
          1 -> {
            Text("오늘 사용한 앱",style=MaterialTheme.typography.titleLarge)
            PermissionCard(usageStatus,{context.startActivity(vm.getUsageAccessSettingsIntent())},{vm.syncAppUsageToday()})
            if(usageStatus==AppTrackingStatus.GRANTED){
              if(rankings.isEmpty())Text("아직 확인된 앱 사용 기록이 없습니다.")
              rankings.take(25).forEach{app ->
                OutlinedCard(onClick={selectedApp=app},modifier=Modifier.fillMaxWidth()){
                  Row(Modifier.fillMaxWidth().padding(14.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){Text(app.appName,fontWeight=FontWeight.SemiBold);Text(if(app.isExcluded)"제외" else app.category?.koreanLabel ?: "미분류",style=MaterialTheme.typography.labelMedium)}
                    Text(duration(app.durationSeconds))
                  }
                }
              }
            }
            Text("오늘 직접 기록",style=MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick={showManual=true},modifier=Modifier.fillMaxWidth()){Text("+ 직접 시간 기록")}
            val manual=records.filter{it.source==com.example.model.RecordSource.MANUAL}
            if(manual.isEmpty())Text("아직 직접 기록한 시간이 없어요.")
            manual.forEach{ r ->
              Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Text(activities.firstOrNull{it.id==r.activityId}?.name ?: "활동");Text("${SeoulTimeUtils.formatTimeOfDay(r.startTime)} · ${duration(r.duration)}")}
                TextButton(onClick={removeRecord=r.id}){Text("삭제")}
              }
            }
          }
          2 -> {
            Text("이번 달 돌아보기",style=MaterialTheme.typography.titleLarge)
            Text("평가가 아니라 관찰이에요. 어떤 날도 실패한 날은 아닙니다.")
            month.asReversed().forEach { d ->
              Card(modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                  Text(SeoulTimeUtils.formatShortMonthDay(d.date),fontWeight=FontWeight.Bold)
                  Text("투자 ${duration(d.investmentTime)} · 소비 ${duration(d.consumptionTime)}")
                  Text("휴식·일상 ${duration(d.neutralTime)}",style=MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
          3 -> {
            Text("나의 시간 가치",style=MaterialTheme.typography.titleLarge)
            Text("현재 기준  ${money(budget)} / 월")
            OutlinedTextField(input,{input=it.filter(Char::isDigit).take(10)},label={Text("가상 월간 가치 (원)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
            Button(onClick={input.toLongOrNull()?.takeIf{it in 1..1_000_000_000L}?.let{budget=it;prefs.edit().putLong("monthly_budget",it).apply()}},enabled=(input.toLongOrNull()?:0) in 1..1_000_000_000L){Text("기준 저장")}
            Text("금액 기준만 바뀌며 기록된 시간은 바뀌지 않습니다.",style=MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("10분 이상 화면 끈 시간 묻기");Text("앱에 다시 들어올 때, 가능한 구간만",style=MaterialTheme.typography.bodySmall)};Switch(checkinEnabled,{checkinEnabled=it;prefs.edit().putBoolean("checkin",it).apply();if(!it)gap=null})}
            PermissionCard(usageStatus,{context.startActivity(vm.getUsageAccessSettingsIntent())},{vm.syncAppUsageToday()})
            Text("외부 서비스나 계정 없이 이 기기에서만 작동합니다. 권한이 없거나 OS가 기록을 제공하지 않을 경우 자동 기록은 표시하지 않습니다.")
          }
        }
      }
    }
  }
  removeRecord?.let { id ->
    AlertDialog(onDismissRequest={removeRecord=null},title={Text("이 기록을 삭제할까요?")},text={Text("삭제한 기록은 기타 시간으로 돌아갑니다.")},confirmButton={TextButton(onClick={vm.deleteRecord(id);removeRecord=null}){Text("삭제")}},dismissButton={TextButton(onClick={removeRecord=null}){Text("취소")}})
  }
  if(showManual) AlertDialog(onDismissRequest={showManual=false},title={Text("직접 시간 기록")},text={
    Column(Modifier.verticalScroll(rememberScrollState())) {
      Text("지금부터 얼마나 이전의 시간인가요?")
      OutlinedTextField(manualMinutes,{manualMinutes=it.filter(Char::isDigit).take(4)},label={Text("방금 보낸 시간 (분)")},keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
      quickActivities.forEach{(label,_)->FilterChip(manualLabel==label,{manualLabel=label},{Text(label)})}
    }
  },confirmButton={TextButton(enabled=(manualMinutes.toLongOrNull()?:0) in 1..1440L,onClick={
    val end=System.currentTimeMillis(); val minutes=manualMinutes.toLongOrNull() ?: 0
    val cat=quickActivities.first{it.first==manualLabel}.second
    vm.recordOfflineGap(manualLabel,cat,end-minutes*60000,end){};showManual=false
  }){Text("저장")}},dismissButton={TextButton(onClick={showManual=false}){Text("취소")}})
  selectedApp?.let { app ->
    AlertDialog(onDismissRequest={selectedApp=null},title={Text(app.appName)},text={
      Column { Text("자동 분류 제안을 바꿀 수 있어요."); ActivityCategory.entries.forEach{cat -> TextButton(onClick={vm.classifyApp(app.packageName,app.appName,cat,false);selectedApp=null}){Text(cat.koreanLabel)} }
        TextButton(onClick={vm.classifyApp(app.packageName,app.appName,null,false);selectedApp=null}){Text("미분류")}
      }
    },confirmButton={TextButton(onClick={selectedApp=null}){Text("닫기")}})
  }
  gap?.let { g ->
    AlertDialog(onDismissRequest={if(!checkinBusy) finishGap(g.end)},title={Text("지난 ${duration(g.seconds)} 동안 무엇을 했나요?")},text={
      Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("${SeoulTimeUtils.formatTimeOfDay(g.start)} ~ ${SeoulTimeUtils.formatTimeOfDay(g.end)} · 화면 꺼진 시간")
        quickActivities.forEach { (label,cat) ->
          OutlinedButton(onClick={checkinBusy=true;vm.recordOfflineGap(label,cat,g.start,g.end){finishGap(g.end)}},enabled=!checkinBusy,modifier=Modifier.fillMaxWidth()){Text(label)}
        }
      }
    },confirmButton={TextButton(onClick={finishGap(g.end)},enabled=!checkinBusy){Text("건너뛰기")}})
  }
}
@Composable private fun AssetRow(label:String,seconds:Long,budget:Long,period:com.example.domain.BudgetPeriod) {
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
    Column{Text(label,fontWeight=FontWeight.SemiBold);Text(duration(seconds),style=MaterialTheme.typography.bodySmall)}
    Text(money(AssetBudget.value(seconds,budget,period)))
  }
  HorizontalDivider()
}
@Composable private fun PermissionCard(status:AppTrackingStatus,onGrant:()->Unit,onRefresh:()->Unit){
  OutlinedCard(modifier=Modifier.fillMaxWidth()){
    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
      when(status){
        AppTrackingStatus.GRANTED->{Text("자동 사용 기록 연결됨");TextButton(onClick=onRefresh){Text("사용 기록 새로고침")}}
        AppTrackingStatus.PERMISSION_REQUIRED->{Text("자동 사용 기록 (선택)");Text("Android 사용 정보 접근 권한을 허용하면 앱 사용과 화면 꺼진 시간을 확인합니다.",style=MaterialTheme.typography.bodySmall);Button(onClick=onGrant){Text("사용 정보 접근 설정")}}
        AppTrackingStatus.UNAVAILABLE->Text("이 기기에서 자동 사용 기록을 사용할 수 없습니다.")
      }
    }
  }
}
