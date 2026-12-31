package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.WorkloadAnalytics
import com.example.data.ComplaintStatusLog
import com.example.data.DashboardPeriod
import com.example.data.DetailModalType
import com.example.data.EmployeeWorkloadBundle
import com.example.data.UserProfile
import com.example.data.WorkEntry
import com.example.ui.components.ComparisonBarList
import com.example.ui.components.DarkerCard
import com.example.ui.components.InteractiveWorkloadBarChart
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaskIconBadge
import com.example.ui.theme.NvcTheme
import kotlin.math.max
import kotlin.math.roundToInt

private data class TaskAggregate(
  val taskName: String,
  val count: Long,
  val minutes: Long,
)

private data class TrendPoint(
  val label: String,
  val fullDate: String,
  val minutes: Long,
)

private enum class ChiefComparisonTab(val label: String) {
  DIVISIONS("महाशाखा"),
  BRANCHES("शाखा"),
  EMPLOYEES("प्रमुख / अधिकृत"),
}

private enum class DivChiefComparisonTab(val label: String) {
  BRANCHES("शाखा अनुसार"),
  BRANCH_CHIEFS("शाखा प्रमुख"),
  OFFICERS("अधिकृत"),
}

@Composable
fun DashboardScreen(
  roleCode: String,
  workEntries: List<WorkEntry>,
  statusLogs: List<ComplaintStatusLog>,
  selectedPeriod: DashboardPeriod,
  onPeriodChange: (DashboardPeriod) -> Unit,
  onOpenDetail: (DetailModalType) -> Unit,
  onNavigateToDaily: () -> Unit,
  callerProfile: UserProfile = UserProfile(roleCode = roleCode),
  teamBundles: List<EmployeeWorkloadBundle> = emptyList(),
  onNavigateToTeam: () -> Unit = {},
  onNavigateToAnalytics: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val isLeader = roleCode in listOf("b", "d", "c")
  val scoped = remember(callerProfile, workEntries, statusLogs, teamBundles) {
    WorkloadAnalytics.splitOwnAndSubordinates(
      caller = callerProfile,
      ownWorkEntries = workEntries,
      ownStatusLogs = statusLogs,
      allBundles = teamBundles,
    )
  }

  // In-dashboard hierarchical drill-down state
  var drillDivIdx by remember(roleCode) { mutableStateOf<Int?>(null) }
  var drillBranchIdx by remember(roleCode) { mutableStateOf<Int?>(null) }
  var drillEmployeeId by remember(roleCode) { mutableStateOf<String?>(null) }
  var chiefTab by remember { mutableStateOf(ChiefComparisonTab.DIVISIONS) }
  var divChiefTab by remember { mutableStateOf(DivChiefComparisonTab.BRANCHES) }

  // Subordinates filtered by current drill-down level
  val drillSubordinates = remember(scoped.subordinateBundles, drillDivIdx, drillBranchIdx, drillEmployeeId) {
    scoped.subordinateBundles.filter { b ->
      val divOk = drillDivIdx == null || b.profile.divisionIndex.toInt() == drillDivIdx
      val brOk = drillBranchIdx == null || b.profile.branchIndex.toInt() == drillBranchIdx
      val empOk = drillEmployeeId == null || b.profile.userId == drillEmployeeId
      divOk && brOk && empOk
    }
  }

  val activeWorkEntries = remember(roleCode, workEntries, drillSubordinates) {
    if (isLeader) drillSubordinates.flatMap { it.workEntries } else workEntries
  }
  val activeStatusLogs = remember(roleCode, callerProfile, statusLogs, drillSubordinates, drillEmployeeId) {
    when {
      !isLeader -> statusLogs
      drillEmployeeId != null -> drillSubordinates.flatMap { it.statusLogs }
      else -> WorkloadAnalytics.scopedComplaintLogs(callerProfile, statusLogs, drillSubordinates)
    }
  }

  val nowMs = remember { NepaliUtils.todayMs() }
  val isYear = selectedPeriod == DashboardPeriod.YEAR
  val (yearKeys, yearStartMs) = remember(nowMs) { NepaliUtils.last12MonthsBS(nowMs) }
  val fromMs = if (isYear) yearStartMs else nowMs - max(0, selectedPeriod.days - 1) * NepaliUtils.DAY_MS

  // Filter work entries for period
  val filteredWork = remember(activeWorkEntries, fromMs, nowMs) {
    activeWorkEntries.filter {
      val ms = NepaliUtils.isoToUtcMs(it.day)
      ms in fromMs..nowMs
    }
  }

  val taskRows = remember(filteredWork) {
    val map = linkedMapOf<String, TaskAggregate>()
    filteredWork.forEach { e ->
      val prev = map[e.taskName]
      map[e.taskName] = TaskAggregate(
        taskName = e.taskName,
        count = (prev?.count ?: 0L) + e.count,
        minutes = (prev?.minutes ?: 0L) + e.totalMinutes,
      )
    }
    map.values
      .filter { it.count > 0L || it.minutes > 0L }
      .sortedByDescending { it.minutes }
  }

  val totalCount = remember(taskRows) { taskRows.sumOf { it.count } }
  val totalMinutes = remember(taskRows) { taskRows.sumOf { it.minutes } }

  val periodAdded = remember(activeStatusLogs, fromMs) {
    activeStatusLogs.filter { it.logType == "added" && it.dayMs >= fromMs }.sumOf { it.amount }
  }
  val periodDone = remember(activeStatusLogs, fromMs) {
    activeStatusLogs.filter { it.logType == "resolved" && it.dayMs >= fromMs }.sumOf { it.amount }
  }

  val allTimeTotal = remember(activeStatusLogs) { activeStatusLogs.filter { it.logType == "added" }.sumOf { it.amount } }
  val allTimeDone = remember(activeStatusLogs) { activeStatusLogs.filter { it.logType == "resolved" }.sumOf { it.amount } }
  val allTimeActive = (allTimeTotal - allTimeDone).coerceAtLeast(0L)
  val completionPct = if (allTimeTotal > 0L) ((allTimeDone.toDouble() / allTimeTotal.toDouble()) * 100.0).roundToInt() else 0

  val chartTrendPoints = remember(activeWorkEntries, selectedPeriod, nowMs) {
    WorkloadAnalytics.buildTrendPoints(activeWorkEntries, selectedPeriod, nowMs)
  }

  // Minutes grouped by YYYY-MM-DD
  val minutesByDay = remember(workEntries) {
    workEntries.groupBy { it.day }.mapValues { (_, list) -> list.sumOf { it.totalMinutes } }
  }

  val trendPoints = remember(selectedPeriod, nowMs, yearKeys, yearStartMs, minutesByDay) {
    when {
      isYear -> {
        val monthSums = yearKeys.associateWith { 0L }.toMutableMap()
        var ms = yearStartMs
        while (ms <= nowMs) {
          val mk = NepaliUtils.monthKeyBS(ms)
          monthSums[mk] = (monthSums[mk] ?: 0L) + (minutesByDay[NepaliUtils.utcMsToIso(ms)] ?: 0L)
          ms += NepaliUtils.DAY_MS
        }
        yearKeys.map { k ->
          TrendPoint(
            label = k.split(" ").firstOrNull().orEmpty().replace(",", "").take(3),
            fullDate = k,
            minutes = monthSums[k] ?: 0L,
          )
        }
      }
      selectedPeriod == DashboardPeriod.MONTH -> {
        List(30) { i ->
          val ms = nowMs - (29 - i) * NepaliUtils.DAY_MS
          val iso = NepaliUtils.utcMsToIso(ms)
          TrendPoint(
            label = if ((29 - i) % 5 == 0) NepaliUtils.dayNumberBS(ms) else "",
            fullDate = NepaliUtils.toBS(ms),
            minutes = minutesByDay[iso] ?: 0L,
          )
        }
      }
      else -> {
        List(7) { i ->
          val ms = nowMs - (6 - i) * NepaliUtils.DAY_MS
          val iso = NepaliUtils.utcMsToIso(ms)
          TrendPoint(
            label = NepaliUtils.weekdayShort(ms),
            fullDate = NepaliUtils.toBS(ms),
            minutes = minutesByDay[iso] ?: 0L,
          )
        }
      }
    }
  }

  val chartColors = listOf(
    NvcTheme.colors.accentBlue,
    NvcTheme.colors.accentEmerald,
    NvcTheme.colors.accentAmber,
    NvcTheme.colors.accentViolet,
    NvcTheme.colors.accentMagenta,
    NvcTheme.colors.accentTeal,
  )

  val scrollState = rememberScrollState()
  var selectedBarIndex by remember(selectedPeriod) { mutableIntStateOf(-1) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
      // Role-Specific Executive Summary Card
      val todayIso = remember { NepaliUtils.todayIso() }
      val roleCounts = remember(drillSubordinates) { WorkloadAnalytics.countRoles(drillSubordinates) }
      val ownPeriodWork = remember(workEntries, selectedPeriod, nowMs) {
        WorkloadAnalytics.filterWorkEntries(workEntries, selectedPeriod, nowMs)
      }
      val ownPeriodCount = remember(ownPeriodWork) { ownPeriodWork.sumOf { it.count } }
      val ownPeriodMinutes = remember(ownPeriodWork) { ownPeriodWork.sumOf { it.totalMinutes } }
      val todayEntryCount = remember(activeWorkEntries, todayIso) {
        activeWorkEntries.filter { it.day == todayIso }.sumOf { it.count }
      }
      val attentionCount = remember(drillSubordinates, todayIso) {
        drillSubordinates.count { b -> b.workEntries.none { it.day == todayIso && (it.count > 0L || it.totalMinutes > 0L) } }
      }

      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.tintIndigo,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        contentPadding = PaddingValues(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when (roleCode) {
                "c" -> "केन्द्र प्रमुख • संस्थागत कार्यबोझ"
                "d" -> "महाशाखा प्रमुख • महाशाखा कार्यबोझ"
                "b" -> "शाखा प्रमुख • शाखा कार्यबोझ"
                else -> "आजको व्यक्तिगत सारांश"
              },
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = when (roleCode) {
                "c" -> "${NepaliUtils.np(roleCounts.divisionChiefs)} महाशाखा प्रमुख • ${NepaliUtils.np(roleCounts.branchChiefs)} शाखा प्रमुख • ${NepaliUtils.np(roleCounts.officers)} अधिकृत"
                "d" -> "${NepaliUtils.np(NvcOrg.DIVISIONS.getOrNull(callerProfile.divisionIndex.toInt())?.branches?.size ?: 0)} शाखा • ${NepaliUtils.np(roleCounts.branchChiefs)} शाखा प्रमुख • ${NepaliUtils.np(roleCounts.officers)} अधिकृत"
                "b" -> "${NepaliUtils.np(roleCounts.officers)} मातहत अधिकृत • आज ${NepaliUtils.np(todayEntryCount)} कार्य" +
                  if (attentionCount > 0) " • ${NepaliUtils.np(attentionCount)} प्रविष्टि बाँकी" else ""
                else -> "आज ${NepaliUtils.np(todayEntryCount)} सम्पादित कार्य"
              },
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
          if (roleCode != "c") {
            Button(
              onClick = onNavigateToDaily,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("कार्य लेख्नुहोस्", style = MaterialTheme.typography.labelMedium)
            }
          } else {
            StatusBadge(
              text = "केन्द्रस्तरीय",
              color = MaterialTheme.colorScheme.primary,
              backgroundColor = NvcTheme.colors.cardSurface,
            )
          }
        }
      }

      // Separate Own Workload Card for Division Chief (d) and Branch Chief (b)
      if (roleCode in listOf("d", "b")) {
        Spacer(modifier = Modifier.height(10.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.tintTeal,
          borderColor = NvcTheme.colors.accentTeal.copy(alpha = 0.30f),
          contentPadding = PaddingValues(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "मेरो व्यक्तिगत कार्यबोझ (${selectedPeriod.label})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "मातहत कर्मचारीको तथ्याङ्कभन्दा अलग",
                style = MaterialTheme.typography.labelSmall,
                color = NvcTheme.colors.textSecondary,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${NepaliUtils.np(ownPeriodCount)} कार्य",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NvcTheme.colors.accentTeal,
              )
              Text(
                text = NepaliUtils.formatDuration(ownPeriodMinutes),
                style = MaterialTheme.typography.labelMedium,
                color = NvcTheme.colors.textSecondary,
              )
            }
          }
        }
      }

      // In-Dashboard Hierarchical Drill-Down Breadcrumb
      if (isLeader && (drillDivIdx != null || drillBranchIdx != null || drillEmployeeId != null)) {
        Spacer(modifier = Modifier.height(10.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.cardSurface,
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = buildString {
                append(
                  when (roleCode) {
                    "c" -> "केन्द्र"
                    "d" -> "मेरो महाशाखा"
                    else -> "मेरो शाखा"
                  }
                )
                drillDivIdx?.let { d ->
                  append(" › ")
                  append(NvcOrg.DIVISIONS.getOrNull(d)?.name.orEmpty())
                }
                drillBranchIdx?.let { b ->
                  val d = drillDivIdx ?: callerProfile.divisionIndex.toInt()
                  append(" › ")
                  append(NvcOrg.DIVISIONS.getOrNull(d)?.branches?.getOrNull(b).orEmpty())
                }
                drillEmployeeId?.let { uid ->
                  val name = scoped.subordinateBundles.firstOrNull { it.profile.userId == uid }?.profile?.displayName.orEmpty()
                  append(" › ")
                  append(name)
                }
              },
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            androidx.compose.material3.TextButton(onClick = {
              when {
                drillEmployeeId != null -> drillEmployeeId = null
                drillBranchIdx != null -> drillBranchIdx = null
                else -> drillDivIdx = null
              }
            }) {
              Text("पछाडि")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Period Filter Bar
      PeriodPillBar(
        items = DashboardPeriod.entries,
        selected = selectedPeriod,
        label = { it.label },
        onSelect = onPeriodChange,
        testTagPrefix = "dashboard_period",
      )

      Spacer(modifier = Modifier.height(14.dp))

      // 4 KPI Cards — distinctly darker tinted surfaces than background
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 600.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            KpiCard(
              title = "सम्पादित कार्य",
              value = NepaliUtils.np(totalCount),
              icon = Icons.Rounded.Description,
              tint = NvcTheme.colors.tintViolet,
              accent = NvcTheme.colors.accentViolet,
              clickableHint = true,
              onClick = { onOpenDetail(DetailModalType.COUNT) },
              modifier = Modifier.weight(1f).testTag("kpi_count_card"),
            )
            KpiCard(
              title = "लागेको समय",
              value = NepaliUtils.formatDuration(totalMinutes),
              icon = Icons.Rounded.Schedule,
              tint = NvcTheme.colors.tintTeal,
              accent = NvcTheme.colors.accentTeal,
              clickableHint = true,
              onClick = { onOpenDetail(DetailModalType.TIME) },
              modifier = Modifier.weight(1f).testTag("kpi_time_card"),
            )
            KpiCard(
              title = "थप उजुरी",
              value = NepaliUtils.np(periodAdded),
              icon = Icons.Rounded.LibraryAdd,
              tint = NvcTheme.colors.tintBlue,
              accent = NvcTheme.colors.accentBlue,
              modifier = Modifier.weight(1f).testTag("kpi_added_card"),
            )
            KpiCard(
              title = "फर्छ्यौट उजुरी",
              value = NepaliUtils.np(periodDone),
              icon = Icons.Rounded.CheckCircle,
              tint = NvcTheme.colors.tintEmerald,
              accent = NvcTheme.colors.accentEmerald,
              modifier = Modifier.weight(1f).testTag("kpi_done_card"),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KpiCard(
                title = "सम्पादित कार्य",
                value = NepaliUtils.np(totalCount),
                icon = Icons.Rounded.Description,
                tint = NvcTheme.colors.tintViolet,
                accent = NvcTheme.colors.accentViolet,
                clickableHint = true,
                onClick = { onOpenDetail(DetailModalType.COUNT) },
                modifier = Modifier.weight(1f).testTag("kpi_count_card"),
              )
              KpiCard(
                title = "लागेको समय",
                value = NepaliUtils.formatDuration(totalMinutes),
                icon = Icons.Rounded.Schedule,
                tint = NvcTheme.colors.tintTeal,
                accent = NvcTheme.colors.accentTeal,
                clickableHint = true,
                onClick = { onOpenDetail(DetailModalType.TIME) },
                modifier = Modifier.weight(1f).testTag("kpi_time_card"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KpiCard(
                title = "थप उजुरी",
                value = NepaliUtils.np(periodAdded),
                icon = Icons.Rounded.LibraryAdd,
                tint = NvcTheme.colors.tintBlue,
                accent = NvcTheme.colors.accentBlue,
                modifier = Modifier.weight(1f).testTag("kpi_added_card"),
              )
              KpiCard(
                title = "फर्छ्यौट उजुरी",
                value = NepaliUtils.np(periodDone),
                icon = Icons.Rounded.CheckCircle,
                tint = NvcTheme.colors.tintEmerald,
                accent = NvcTheme.colors.accentEmerald,
                modifier = Modifier.weight(1f).testTag("kpi_done_card"),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Complaint Status Donut Panel
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface,
      ) {
        Text(
          text = "उजुरी स्थिति (सुरुदेखि)",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          val sweepDone by animateFloatAsState(
            targetValue = if (allTimeTotal > 0L) (completionPct / 100f) * 360f else 0f,
            animationSpec = tween(durationMillis = 550),
            label = "donut_sweep",
          )
          val emeraldColor = NvcTheme.colors.accentEmerald
          val amberColor = NvcTheme.colors.accentAmber
          val emptyTrack = NvcTheme.colors.cardBorder

          Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
              val strokeWidth = 18.dp.toPx()
              if (allTimeTotal == 0L) {
                drawArc(
                  color = emptyTrack,
                  startAngle = 0f,
                  sweepAngle = 360f,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
              } else {
                drawArc(
                  color = amberColor,
                  startAngle = -90f,
                  sweepAngle = 360f,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                drawArc(
                  color = emeraldColor,
                  startAngle = -90f,
                  sweepAngle = sweepDone,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "${NepaliUtils.np(completionPct)}%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "फर्छ्यौट",
                style = MaterialTheme.typography.labelSmall,
                color = NvcTheme.colors.textSecondary,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LegendItem(dotColor = NvcTheme.colors.accentBlue, label = "कुल उजुरी", value = NepaliUtils.np(allTimeTotal))
            LegendItem(dotColor = NvcTheme.colors.accentAmber, label = "चालु उजुरी", value = NepaliUtils.np(allTimeActive))
            LegendItem(dotColor = NvcTheme.colors.accentEmerald, label = "फर्छ्यौट", value = NepaliUtils.np(allTimeDone))
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Workload Trend Chart Panel
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface,
      ) {
        val trendTitle = when {
          isYear -> "पछिल्लो १२ महिनाको कार्य समय"
          selectedPeriod == DashboardPeriod.MONTH -> "पछिल्लो ३० दिनको कार्य समय"
          else -> "पछिल्लो ७ दिनको कार्य समय"
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = trendTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (selectedBarIndex in trendPoints.indices) {
            val pt = trendPoints[selectedBarIndex]
            Surface(
              shape = RoundedCornerShape(99.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
              Text(
                text = "${pt.fullDate}: ${NepaliUtils.formatDuration(pt.minutes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        InteractiveWorkloadBarChart(points = chartTrendPoints)
      }

      // Role-specific Hierarchical Comparison & Drill-Down (for Chief, Division Chief, Branch Chief)
      if (isLeader) {
        Spacer(modifier = Modifier.height(14.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.cardSurface,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = when {
                drillEmployeeId != null -> "व्यक्तिगत कार्य विवरण"
                drillBranchIdx != null -> "शाखाका अधिकृतहरू"
                drillDivIdx != null -> "महाशाखाका शाखाहरू"
                roleCode == "c" -> "संस्थागत कार्यबोझ तुलना"
                roleCode == "d" -> "महाशाखा कार्यबोझ तुलना"
                else -> "मातहत अधिकृत कार्यबोझ"
              },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            androidx.compose.material3.TextButton(onClick = onNavigateToTeam) {
              Text("पूर्ण सूची")
            }
          }

          if (drillEmployeeId != null) {
            val empBundle = scoped.subordinateBundles.firstOrNull { it.profile.userId == drillEmployeeId }
            val empWork = remember(filteredWork) { filteredWork.take(15) }
            val empLogs = empBundle?.statusLogs.orEmpty()
            val empPeriodLogs = remember(empLogs, selectedPeriod) {
              WorkloadAnalytics.filterStatusLogs(empLogs, selectedPeriod)
            }
            val empAdded = empPeriodLogs.filter { it.logType == "added" }.sumOf { it.amount }
            val empResolved = empPeriodLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
            val empTotalAdded = empLogs.filter { it.logType == "added" }.sumOf { it.amount }
            val empTotalResolved = empLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
            val empActive = (empTotalAdded - empTotalResolved).coerceAtLeast(0L)

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusBadge(
                text = "${selectedPeriod.label} थप: ${NepaliUtils.np(empAdded)}",
                color = NvcTheme.colors.accentBlue,
                backgroundColor = NvcTheme.colors.tintBlue,
              )
              StatusBadge(
                text = "${selectedPeriod.label} फर्छ्यौट: ${NepaliUtils.np(empResolved)}",
                color = NvcTheme.colors.accentEmerald,
                backgroundColor = NvcTheme.colors.tintEmerald,
              )
              StatusBadge(
                text = "चालु: ${NepaliUtils.np(empActive)}",
                color = NvcTheme.colors.accentAmber,
                backgroundColor = NvcTheme.colors.tintAmber,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (empWork.isEmpty()) {
              Text(
                text = "यस अवधिमा कुनै कार्य अभिलेख छैन।",
                style = MaterialTheme.typography.bodySmall,
                color = NvcTheme.colors.textSecondary,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                empWork.forEach { entry ->
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = NvcTheme.colors.cardElevated,
                    border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(entry.taskName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(NepaliUtils.toBS(NepaliUtils.isoToUtcMs(entry.day)), style = MaterialTheme.typography.labelSmall, color = NvcTheme.colors.textMuted)
                      }
                      Text(
                        text = "${NepaliUtils.np(entry.count)} • ${NepaliUtils.formatDuration(entry.totalMinutes)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }
          } else if (drillBranchIdx != null) {
            val officers = remember(drillSubordinates, selectedPeriod) {
              WorkloadAnalytics.employeeComparisons(drillSubordinates, selectedPeriod, roleFilter = "o")
            }
            Spacer(modifier = Modifier.height(8.dp))
            ComparisonBarList(
              items = officers,
              accentColor = NvcTheme.colors.accentTeal,
              emptyMessage = "यस शाखामा अधिकृत डेटा उपलब्ध छैन।",
              onItemClick = { drillEmployeeId = it.id },
            )
          } else if (drillDivIdx != null) {
            val activeDivIdx = drillDivIdx ?: 0
            val branches = remember(drillSubordinates, activeDivIdx, selectedPeriod) {
              WorkloadAnalytics.branchComparisons(drillSubordinates, activeDivIdx, selectedPeriod)
            }
            Spacer(modifier = Modifier.height(8.dp))
            ComparisonBarList(
              items = branches,
              accentColor = MaterialTheme.colorScheme.secondary,
              emptyMessage = "यस महाशाखामा शाखा डेटा उपलब्ध छैन।",
              onItemClick = { drillBranchIdx = it.id.toIntOrNull() },
            )
          } else if (roleCode == "c") {
            Spacer(modifier = Modifier.height(8.dp))
            PeriodPillBar(
              items = ChiefComparisonTab.entries,
              selected = chiefTab,
              label = { it.label },
              onSelect = { chiefTab = it },
              testTagPrefix = "chief_comp_tab",
            )
            Spacer(modifier = Modifier.height(10.dp))
            when (chiefTab) {
              ChiefComparisonTab.DIVISIONS -> {
                val items = remember(scoped.subordinateBundles, selectedPeriod) {
                  WorkloadAnalytics.divisionComparisons(scoped.subordinateBundles, selectedPeriod)
                }
                ComparisonBarList(
                  items = items,
                  accentColor = MaterialTheme.colorScheme.primary,
                  emptyMessage = "महाशाखा डेटा उपलब्ध छैन।",
                  onItemClick = { drillDivIdx = it.id.toIntOrNull() },
                )
              }
              ChiefComparisonTab.BRANCHES -> {
                val allBranchItems = remember(scoped.subordinateBundles, selectedPeriod) {
                  NvcOrg.DIVISIONS.indices.flatMap { dIdx ->
                    WorkloadAnalytics.branchComparisons(scoped.subordinateBundles, dIdx, selectedPeriod)
                      .map { it.copy(id = "${dIdx}:${it.id}") }
                  }.sortedByDescending { it.minutes }
                }
                ComparisonBarList(
                  items = allBranchItems,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  emptyMessage = "शाखा डेटा उपलब्ध छैन।",
                  onItemClick = { item ->
                    val parts = item.id.split(":")
                    drillDivIdx = parts.getOrNull(0)?.toIntOrNull()
                    drillBranchIdx = parts.getOrNull(1)?.toIntOrNull()
                  },
                )
              }
              ChiefComparisonTab.EMPLOYEES -> {
                val empItems = remember(scoped.subordinateBundles, selectedPeriod) {
                  WorkloadAnalytics.employeeComparisons(scoped.subordinateBundles, selectedPeriod)
                }
                ComparisonBarList(
                  items = empItems,
                  accentColor = NvcTheme.colors.accentTeal,
                  emptyMessage = "कर्मचारी डेटा उपलब्ध छैन।",
                  onItemClick = { drillEmployeeId = it.id },
                )
              }
            }
          } else if (roleCode == "d") {
            Spacer(modifier = Modifier.height(8.dp))
            PeriodPillBar(
              items = DivChiefComparisonTab.entries,
              selected = divChiefTab,
              label = { it.label },
              onSelect = { divChiefTab = it },
              testTagPrefix = "div_comp_tab",
            )
            Spacer(modifier = Modifier.height(10.dp))
            when (divChiefTab) {
              DivChiefComparisonTab.BRANCHES -> {
                val branches = remember(scoped.subordinateBundles, callerProfile.divisionIndex, selectedPeriod) {
                  WorkloadAnalytics.branchComparisons(scoped.subordinateBundles, callerProfile.divisionIndex.toInt(), selectedPeriod)
                }
                ComparisonBarList(
                  items = branches,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  emptyMessage = "शाखा डेटा उपलब्ध छैन।",
                  onItemClick = { drillBranchIdx = it.id.toIntOrNull() },
                )
              }
              DivChiefComparisonTab.BRANCH_CHIEFS -> {
                val bChiefs = remember(scoped.subordinateBundles, selectedPeriod) {
                  WorkloadAnalytics.employeeComparisons(scoped.subordinateBundles, selectedPeriod, roleFilter = "b")
                }
                ComparisonBarList(
                  items = bChiefs,
                  accentColor = MaterialTheme.colorScheme.primary,
                  emptyMessage = "शाखा प्रमुख डेटा उपलब्ध छैन।",
                  onItemClick = { drillEmployeeId = it.id },
                )
              }
              DivChiefComparisonTab.OFFICERS -> {
                val officers = remember(scoped.subordinateBundles, selectedPeriod) {
                  WorkloadAnalytics.employeeComparisons(scoped.subordinateBundles, selectedPeriod, roleFilter = "o")
                }
                ComparisonBarList(
                  items = officers,
                  accentColor = NvcTheme.colors.accentTeal,
                  emptyMessage = "अधिकृत डेटा उपलब्ध छैन।",
                  onItemClick = { drillEmployeeId = it.id },
                )
              }
            }
          } else {
            // Branch Chief (b): Subordinate Officers Comparison
            val officers = remember(scoped.subordinateBundles, selectedPeriod) {
              WorkloadAnalytics.employeeComparisons(scoped.subordinateBundles, selectedPeriod, roleFilter = "o")
            }
            Spacer(modifier = Modifier.height(8.dp))
            ComparisonBarList(
              items = officers,
              accentColor = NvcTheme.colors.accentTeal,
              emptyMessage = "यस शाखामा मातहत अधिकृतको डेटा उपलब्ध छैन।",
              onItemClick = { drillEmployeeId = it.id },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Task-wise Report Panel
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface,
      ) {
        Text(
          text = "कार्य अनुसार रिपोर्ट",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (taskRows.isEmpty()) {
          NepaliEmptyState(
            icon = Icons.Rounded.BarChart,
            title = "यस अवधिमा कुनै कार्य सेभ गरिएको छैन।",
            subtitle = if (roleCode != "c") "दैनिक कार्य ट्याबबाट आजको कार्य दर्ता सुरु गर्नुहोस्।" else "",
          )
          if (roleCode != "c") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              Button(
                onClick = onNavigateToDaily,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("empty_dashboard_daily_cta"),
              ) {
                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("दैनिक कार्य थप्नुहोस्")
              }
            }
          }
        } else {
          val maxMin = max(1L, taskRows.maxOf { it.minutes })
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            taskRows.forEachIndexed { idx, row ->
              val color = chartColors[idx % chartColors.size]
              val ratio = (row.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = row.taskName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "${NepaliUtils.np(row.count)} कार्य • ${NepaliUtils.formatDuration(row.minutes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NvcTheme.colors.textSecondary,
                  )
                }
                LinearProgressIndicator(
                  progress = { ratio },
                  color = color,
                  trackColor = NvcTheme.colors.inputSurface,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Recent Entries Preview
      val recent = remember(workEntries) { workEntries.take(5) }
      if (recent.isNotEmpty()) {
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.cardSurface,
        ) {
          Text(
            text = "भर्खरका कार्यहरू",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recent.forEach { entry ->
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = NvcTheme.colors.inputSurface,
                border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.TaskAlt,
                    contentDescription = null,
                    tint = NvcTheme.colors.accentEmerald,
                    modifier = Modifier.size(18.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.taskName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = NepaliUtils.toBS(NepaliUtils.isoToUtcMs(entry.day)),
                      style = MaterialTheme.typography.labelSmall,
                      color = NvcTheme.colors.textMuted,
                    )
                  }
                  Text(
                    text = "${NepaliUtils.np(entry.count)} • ${NepaliUtils.formatDuration(entry.totalMinutes)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  accent: Color,
  modifier: Modifier = Modifier,
  clickableHint: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  DarkerCard(
    modifier = modifier,
    containerColor = tint,
    borderColor = accent.copy(alpha = 0.34f),
    shape = RoundedCornerShape(18.dp),
    contentPadding = PaddingValues(14.dp),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      TaskIconBadge(
        icon = icon,
        accentColor = accent,
        badgeSize = 38.dp,
        iconSize = 20.dp,
      )
      if (clickableHint) {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = "विवरण हेर्नुहोस्",
          tint = accent.copy(alpha = 0.75f),
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = title,
      style = MaterialTheme.typography.labelMedium,
      color = NvcTheme.colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LegendItem(dotColor: Color, label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = NvcTheme.colors.textSecondary,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}

@Composable
private fun TrendBarChart(
  points: List<TrendPoint>,
  isDense: Boolean,
  isYear: Boolean,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
) {
  val topMinutes = remember(points) { max(1L, points.maxOfOrNull { it.minutes } ?: 1L) }
  val startColor = NvcTheme.colors.accentViolet
  val endColor = NvcTheme.colors.accentBlue
  val emptyBarColor = NvcTheme.colors.cardBorder.copy(alpha = 0.6f)
  val barHighlight = NvcTheme.colors.accentTeal

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(148.dp),
    horizontalArrangement = Arrangement.spacedBy(if (isDense) 2.dp else 5.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    points.forEachIndexed { idx, pt ->
      val isSelected = idx == selectedIndex
      val fraction = if (pt.minutes > 0L) (pt.minutes.toFloat() / topMinutes.toFloat()).coerceIn(0.06f, 1f) else 0f
      Column(
        modifier = Modifier
          .weight(1f)
          .clickable { onSelect(idx) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
      ) {
        if (!isDense && pt.minutes > 0L) {
          Text(
            text = NepaliUtils.formatHoursCompact(pt.minutes, includeUnit = !isYear),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) barHighlight else NvcTheme.colors.textMuted,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(3.dp))
        }
        Box(
          modifier = Modifier
            .fillMaxWidth(if (isDense) 0.85f else 0.72f)
            .height(92.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(if (pt.minutes > 0L) (92f * fraction).dp else 4.dp)
              .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
              .background(
                when {
                  pt.minutes <= 0L -> emptyBarColor
                  isSelected -> barHighlight
                  else -> null
                } ?: Color.Transparent
              )
              .then(
                if (pt.minutes > 0L && !isSelected) {
                  Modifier.background(Brush.verticalGradient(listOf(startColor, endColor)))
                } else {
                  Modifier
                }
              )
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = pt.label.ifEmpty { " " },
          style = MaterialTheme.typography.labelSmall,
          color = if (isSelected) MaterialTheme.colorScheme.primary else NvcTheme.colors.textSecondary,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}
