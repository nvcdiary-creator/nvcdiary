package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.WorkloadAnalytics
import com.example.data.ComplaintStatusLog
import com.example.data.DashboardPeriod
import com.example.data.EmployeeWorkloadBundle
import com.example.data.UserProfile
import com.example.data.WorkEntry
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategorySlice
import com.example.ui.components.ComparisonBarList
import com.example.ui.components.DarkerCard
import com.example.ui.components.InteractiveWorkloadBarChart
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.NvcTheme

@Composable
fun AnalyticsScreen(
  callerProfile: UserProfile,
  ownWorkEntries: List<WorkEntry>,
  ownStatusLogs: List<ComplaintStatusLog>,
  teamBundles: List<EmployeeWorkloadBundle>,
  selectedPeriod: DashboardPeriod,
  divisionFilter: Int?,
  branchFilter: Int?,
  employeeFilter: String?,
  isRefreshingTeam: Boolean,
  onPeriodChange: (DashboardPeriod) -> Unit,
  onDivisionFilter: (Int?) -> Unit,
  onBranchFilter: (Int?) -> Unit,
  onEmployeeFilter: (String?) -> Unit,
  onRefreshTeam: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isOfficer = callerProfile.roleCode == "o"
  val scopedSubordinates = remember(callerProfile, teamBundles, divisionFilter, branchFilter, employeeFilter) {
    if (isOfficer) {
      emptyList()
    } else {
      WorkloadAnalytics.filterBundlesByScope(
        caller = callerProfile,
        bundles = teamBundles,
        divisionFilter = divisionFilter,
        branchFilter = branchFilter,
        employeeId = employeeFilter,
      )
    }
  }
  val scopedBundles = remember(isOfficer, callerProfile, ownWorkEntries, ownStatusLogs, scopedSubordinates, employeeFilter) {
    if (isOfficer) {
      listOf(EmployeeWorkloadBundle(callerProfile, ownWorkEntries, ownStatusLogs))
    } else if (callerProfile.roleCode in listOf("d", "b") && employeeFilter == null) {
      scopedSubordinates
    } else {
      scopedSubordinates
    }
  }

  val allWork = remember(isOfficer, scopedBundles, ownWorkEntries, callerProfile.roleCode, employeeFilter) {
    val subWork = scopedBundles.flatMap { it.workEntries }
    when {
      isOfficer -> ownWorkEntries
      callerProfile.roleCode in listOf("d", "b") && employeeFilter == null -> ownWorkEntries + subWork
      else -> subWork
    }
  }
  val allLogs = remember(callerProfile, ownStatusLogs, scopedBundles, employeeFilter) {
    if (employeeFilter != null) {
      scopedBundles.flatMap { it.statusLogs }
    } else {
      WorkloadAnalytics.scopedComplaintLogs(callerProfile, ownStatusLogs, scopedBundles)
    }
  }

  val periodWork = remember(allWork, selectedPeriod) {
    WorkloadAnalytics.filterWorkEntries(allWork, selectedPeriod)
  }
  val periodLogs = remember(allLogs, selectedPeriod) {
    WorkloadAnalytics.filterStatusLogs(allLogs, selectedPeriod)
  }

  val totalCount = remember(periodWork) { periodWork.sumOf { it.count } }
  val totalMinutes = remember(periodWork) { periodWork.sumOf { it.totalMinutes } }
  val periodAdded = remember(periodLogs) { periodLogs.filter { it.logType == "added" }.sumOf { it.amount } }
  val periodResolved = remember(periodLogs) { periodLogs.filter { it.logType == "resolved" }.sumOf { it.amount } }

  val palette = listOf(
    NvcTheme.colors.accentIndigo,
    NvcTheme.colors.accentViolet,
    NvcTheme.colors.accentTeal,
    NvcTheme.colors.accentEmerald,
    NvcTheme.colors.accentAmber,
    NvcTheme.colors.accentRose,
    NvcTheme.colors.accentBlue,
    NvcTheme.colors.accentMagenta,
  )

  val slices = remember(periodWork, palette) {
    WorkloadAnalytics.aggregateCategories(periodWork, palette).map { (name, triple) ->
      CategorySlice(name = name, count = triple.first, minutes = triple.second, color = triple.third)
    }
  }

  val trendPoints = remember(allWork, selectedPeriod) {
    WorkloadAnalytics.buildTrendPoints(allWork, selectedPeriod)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "कार्यबोझ विश्लेषण",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = when (callerProfile.roleCode) {
              "c" -> "केन्द्रस्तरीय कार्य तथा उजुरी विश्लेषण"
              "d" -> "महाशाखास्तरीय कार्य तथा उजुरी विश्लेषण"
              "b" -> "शाखास्तरीय कार्य तथा उजुरी विश्लेषण"
              else -> "व्यक्तिगत कार्यबोझ तथा प्रवृत्ति विश्लेषण"
            },
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.textSecondary,
          )
        }
        if (!isOfficer) {
          IconButton(onClick = onRefreshTeam, enabled = !isRefreshingTeam) {
            Icon(Icons.Rounded.Refresh, contentDescription = "रिफ्रेस गर्नुहोस्")
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      PeriodPillBar(
        items = DashboardPeriod.entries,
        selected = selectedPeriod,
        label = { it.label },
        onSelect = onPeriodChange,
        testTagPrefix = "analytics_period",
      )

      // Active Drill-Down Scope Chip Bar
      if (!isOfficer && (divisionFilter != null || branchFilter != null || employeeFilter != null)) {
        Spacer(modifier = Modifier.height(10.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.tintIndigo,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val scopeText = buildString {
              divisionFilter?.let { append(NvcOrg.DIVISIONS.getOrNull(it)?.name.orEmpty()) }
              branchFilter?.let { br ->
                val divIdx = divisionFilter ?: callerProfile.divisionIndex.toInt()
                val brName = NvcOrg.DIVISIONS.getOrNull(divIdx)?.branches?.getOrNull(br).orEmpty()
                if (isNotEmpty()) append(" › ")
                append(brName)
              }
              employeeFilter?.let { uid ->
                val name = teamBundles.firstOrNull { it.profile.userId == uid }?.profile?.displayName.orEmpty()
                if (isNotEmpty()) append(" › ")
                append(name)
              }
            }
            Text(
              text = scopeText,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
              onDivisionFilter(null)
              onBranchFilter(null)
              onEmployeeFilter(null)
            }) {
              Text("सबै हेर्नुहोस्")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Top Summary Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DarkerCard(
          modifier = Modifier.weight(1f),
          containerColor = NvcTheme.colors.tintIndigo,
          contentPadding = PaddingValues(14.dp),
        ) {
          Text("कुल समय", style = MaterialTheme.typography.labelMedium, color = NvcTheme.colors.textSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = NepaliUtils.formatDuration(totalMinutes),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${NepaliUtils.np(totalCount)} सम्पादित कार्य",
            style = MaterialTheme.typography.labelSmall,
            color = NvcTheme.colors.textSecondary,
          )
        }
        DarkerCard(
          modifier = Modifier.weight(1f),
          containerColor = NvcTheme.colors.tintTeal,
          contentPadding = PaddingValues(14.dp),
        ) {
          Text("उजुरी सारांश", style = MaterialTheme.typography.labelMedium, color = NvcTheme.colors.textSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${NepaliUtils.np(periodResolved)}/${NepaliUtils.np(periodAdded)}",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = NvcTheme.colors.accentTeal,
          )
          Text(
            text = "फर्छ्यौट / थप उजुरी",
            style = MaterialTheme.typography.labelSmall,
            color = NvcTheme.colors.textSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Interactive Bar + Trend Chart
      DarkerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "समय र कार्यप्रवृत्ति",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          StatusBadge(
            text = selectedPeriod.label,
            color = MaterialTheme.colorScheme.primary,
            backgroundColor = NvcTheme.colors.tintIndigo,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "विस्तृत विवरण हेर्न बारमा ट्याप गर्नुहोस्",
          style = MaterialTheme.typography.bodySmall,
          color = NvcTheme.colors.textMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        InteractiveWorkloadBarChart(points = trendPoints)
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Category Donut Chart
      DarkerCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.PieChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
          Text(
            text = "कार्य प्रकार अनुसार वितरण",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
        CategoryDonutChart(
          slices = slices,
          centerTitle = NepaliUtils.formatDuration(totalMinutes),
          centerSubtitle = "कुल समय",
        )
      }

      // Role-specific comparisons
      if (callerProfile.roleCode == "c" && divisionFilter == null) {
        Spacer(modifier = Modifier.height(14.dp))
        val divItems = remember(scopedSubordinates, selectedPeriod) {
          WorkloadAnalytics.divisionComparisons(scopedSubordinates, selectedPeriod)
        }
        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "महाशाखा अनुसार कार्यबोझ तुलना",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          ComparisonBarList(
            items = divItems,
            accentColor = MaterialTheme.colorScheme.primary,
            emptyMessage = "महाशाखा डेटा उपलब्ध छैन।",
            onItemClick = { item -> onDivisionFilter(item.id.toIntOrNull()) },
          )
        }
      }

      if ((callerProfile.roleCode == "d" || (callerProfile.roleCode == "c" && divisionFilter != null)) && branchFilter == null) {
        Spacer(modifier = Modifier.height(14.dp))
        val targetDiv = divisionFilter ?: callerProfile.divisionIndex.toInt()
        val branchItems = remember(scopedSubordinates, targetDiv, selectedPeriod) {
          WorkloadAnalytics.branchComparisons(scopedSubordinates, targetDiv, selectedPeriod)
        }
        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
              text = "शाखा अनुसार कार्यबोझ तुलना",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          ComparisonBarList(
            items = branchItems,
            accentColor = MaterialTheme.colorScheme.secondary,
            emptyMessage = "शाखा डेटा उपलब्ध छैन।",
            onItemClick = { item -> onBranchFilter(item.id.toIntOrNull()) },
          )
        }
      }

      if (!isOfficer && employeeFilter == null) {
        Spacer(modifier = Modifier.height(14.dp))
        val empItems = remember(scopedSubordinates, selectedPeriod) {
          WorkloadAnalytics.employeeComparisons(scopedSubordinates, selectedPeriod)
        }
        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Groups, contentDescription = null, tint = NvcTheme.colors.accentTeal)
            Text(
              text = "कर्मचारी अनुसार कार्यबोझ तुलना",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          ComparisonBarList(
            items = empItems,
            accentColor = NvcTheme.colors.accentTeal,
            emptyMessage = "यस दायरामा कर्मचारी डेटा उपलब्ध छैन।",
            onItemClick = { item -> onEmployeeFilter(item.id) },
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
