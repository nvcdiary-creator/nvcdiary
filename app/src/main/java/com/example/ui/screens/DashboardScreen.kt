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
import com.example.data.ComplaintStatusLog
import com.example.data.DashboardPeriod
import com.example.data.DetailModalType
import com.example.data.WorkEntry
import com.example.ui.components.DarkerCard
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.PeriodPillBar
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

@Composable
fun DashboardScreen(
  roleCode: String,
  workEntries: List<WorkEntry>,
  statusLogs: List<ComplaintStatusLog>,
  selectedPeriod: DashboardPeriod,
  onPeriodChange: (DashboardPeriod) -> Unit,
  onOpenDetail: (DetailModalType) -> Unit,
  onNavigateToDaily: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val nowMs = remember { NepaliUtils.todayMs() }
  val isYear = selectedPeriod == DashboardPeriod.YEAR
  val (yearKeys, yearStartMs) = remember(nowMs) { NepaliUtils.last12MonthsBS(nowMs) }
  val fromMs = if (isYear) yearStartMs else nowMs - max(0, selectedPeriod.days - 1) * NepaliUtils.DAY_MS

  // Filter work entries for period
  val filteredWork = remember(workEntries, fromMs, nowMs) {
    workEntries.filter {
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

  val periodAdded = remember(statusLogs, fromMs) {
    statusLogs.filter { it.logType == "added" && it.dayMs >= fromMs }.sumOf { it.amount }
  }
  val periodDone = remember(statusLogs, fromMs) {
    statusLogs.filter { it.logType == "resolved" && it.dayMs >= fromMs }.sumOf { it.amount }
  }

  val allTimeTotal = remember(statusLogs) { statusLogs.filter { it.logType == "added" }.sumOf { it.amount } }
  val allTimeDone = remember(statusLogs) { statusLogs.filter { it.logType == "resolved" }.sumOf { it.amount } }
  val allTimeActive = (allTimeTotal - allTimeDone).coerceAtLeast(0L)
  val completionPct = if (allTimeTotal > 0L) ((allTimeDone.toDouble() / allTimeTotal.toDouble()) * 100.0).roundToInt() else 0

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

        Spacer(modifier = Modifier.height(14.dp))
        TrendBarChart(
          points = trendPoints,
          isDense = selectedPeriod == DashboardPeriod.MONTH,
          isYear = isYear,
          selectedIndex = selectedBarIndex,
          onSelect = { selectedBarIndex = if (selectedBarIndex == it) -1 else it },
        )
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
