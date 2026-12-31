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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.WorkloadAnalytics
import com.example.data.DashboardPeriod
import com.example.data.EmployeeWorkloadBundle
import com.example.data.UserProfile
import com.example.ui.components.ComparisonBarList
import com.example.ui.components.DarkerCard
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.NvcTheme

@Composable
fun TeamScreen(
  callerProfile: UserProfile,
  teamBundles: List<EmployeeWorkloadBundle>,
  selectedPeriod: DashboardPeriod,
  divisionFilter: Int?,
  branchFilter: Int?,
  employeeFilter: String?,
  isRefreshing: Boolean,
  onPeriodChange: (DashboardPeriod) -> Unit,
  onDivisionFilter: (Int?) -> Unit,
  onBranchFilter: (Int?) -> Unit,
  onEmployeeFilter: (String?) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  val todayIso = remember { NepaliUtils.todayIso() }

  val scopedBundles = remember(callerProfile, teamBundles, divisionFilter, branchFilter, employeeFilter) {
    WorkloadAnalytics.filterBundlesByScope(
      caller = callerProfile,
      bundles = teamBundles,
      divisionFilter = divisionFilter,
      branchFilter = branchFilter,
      employeeId = employeeFilter,
    )
  }

  val filteredBySearch = remember(scopedBundles, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) scopedBundles
    else scopedBundles.filter {
      it.profile.displayName.contains(q, ignoreCase = true) ||
        it.profile.officerName.contains(q, ignoreCase = true) ||
        it.profile.email.contains(q, ignoreCase = true)
    }
  }

  val attentionEmployees = remember(scopedBundles, todayIso) {
    scopedBundles.filter { b ->
      b.workEntries.none { it.day == todayIso && (it.count > 0L || it.totalMinutes > 0L) }
    }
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = when (callerProfile.roleCode) {
              "c" -> "संरचना र कर्मचारी"
              "d" -> "महाशाखाका शाखा र कर्मचारी"
              else -> "शाखाका कर्मचारी र गतिविधि"
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (callerProfile.roleCode != "c") {
            Text(
              text = "${NepaliUtils.np(scopedBundles.size)} कर्मचारी",
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
        }
        if (isRefreshing) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
          IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = "रिफ्रेस")
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      PeriodPillBar(
        items = DashboardPeriod.entries,
        selected = selectedPeriod,
        label = { it.label },
        onSelect = onPeriodChange,
        testTagPrefix = "team_period",
      )

      // Breadcrumb navigation
      if (divisionFilter != null || branchFilter != null || employeeFilter != null) {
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
            Text(
              text = buildString {
                if (callerProfile.roleCode == "c") append("केन्द्र")
                divisionFilter?.let {
                  if (isNotEmpty()) append(" › ")
                  append(NvcOrg.DIVISIONS.getOrNull(it)?.name.orEmpty())
                }
                branchFilter?.let { br ->
                  val divIdx = divisionFilter ?: callerProfile.divisionIndex.toInt()
                  if (isNotEmpty()) append(" › ")
                  append(NvcOrg.DIVISIONS.getOrNull(divIdx)?.branches?.getOrNull(br).orEmpty())
                }
                employeeFilter?.let { uid ->
                  if (isNotEmpty()) append(" › ")
                  append(teamBundles.firstOrNull { it.profile.userId == uid }?.profile?.displayName.orEmpty())
                }
              },
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
              when {
                employeeFilter != null -> onEmployeeFilter(null)
                branchFilter != null -> onBranchFilter(null)
                else -> onDivisionFilter(null)
              }
            }) {
              Text("पछाडि")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Selected Employee Detail Drill-Down
      val selectedEmployee = employeeFilter?.let { uid ->
        scopedBundles.firstOrNull { it.profile.userId == uid }
      }
      if (selectedEmployee != null) {
        val empWork = WorkloadAnalytics.filterWorkEntries(selectedEmployee.workEntries, selectedPeriod)
        val empLogs = WorkloadAnalytics.filterStatusLogs(selectedEmployee.statusLogs, selectedPeriod)
        val empAdded = empLogs.filter { it.logType == "added" }.sumOf { it.amount }
        val empResolved = empLogs.filter { it.logType == "resolved" }.sumOf { it.amount }

        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = selectedEmployee.profile.displayName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "${NvcOrg.roleLabel(selectedEmployee.profile.roleCode)} • ${selectedEmployee.profile.email}",
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.textSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkerCard(
              modifier = Modifier.weight(1f),
              containerColor = NvcTheme.colors.tintIndigo,
              elevation = 0.dp,
              contentPadding = PaddingValues(12.dp),
            ) {
              Text("सम्पादित कार्य", style = MaterialTheme.typography.labelSmall, color = NvcTheme.colors.textSecondary)
              Text(
                text = NepaliUtils.np(empWork.sumOf { it.count }),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            DarkerCard(
              modifier = Modifier.weight(1f),
              containerColor = NvcTheme.colors.tintTeal,
              elevation = 0.dp,
              contentPadding = PaddingValues(12.dp),
            ) {
              Text("लागेको समय", style = MaterialTheme.typography.labelSmall, color = NvcTheme.colors.textSecondary)
              Text(
                text = NepaliUtils.formatDuration(empWork.sumOf { it.totalMinutes }),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NvcTheme.colors.accentTeal,
              )
            }
            DarkerCard(
              modifier = Modifier.weight(1f),
              containerColor = NvcTheme.colors.tintAmber,
              elevation = 0.dp,
              contentPadding = PaddingValues(12.dp),
            ) {
              Text("उजुरी", style = MaterialTheme.typography.labelSmall, color = NvcTheme.colors.textSecondary)
              Text(
                text = "${NepaliUtils.np(empResolved)}/${NepaliUtils.np(empAdded)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NvcTheme.colors.accentAmber,
              )
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "कार्य अभिलेखहरू (${selectedPeriod.label})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(8.dp))
          if (empWork.isEmpty()) {
            Text(
              text = "यस अवधिमा कुनै कार्य अभिलेख छैन।",
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              empWork.take(30).forEach { entry ->
                DarkerCard(
                  modifier = Modifier.fillMaxWidth(),
                  containerColor = NvcTheme.colors.cardElevated,
                  elevation = 0.dp,
                  contentPadding = PaddingValues(12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = entry.taskName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                      )
                      Text(
                        text = NepaliUtils.toBS(NepaliUtils.isoToUtcMs(entry.day)),
                        style = MaterialTheme.typography.labelSmall,
                        color = NvcTheme.colors.textMuted,
                      )
                    }
                    Text(
                      text = "${NepaliUtils.np(entry.count)} • ${NepaliUtils.formatDuration(entry.totalMinutes)}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  if (entry.details.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = entry.details.joinToString(" • "),
                      style = MaterialTheme.typography.bodySmall,
                      color = NvcTheme.colors.textSecondary,
                    )
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(24.dp))
        return@Column
      }

      // Division drill-down for Chief
      if (callerProfile.roleCode == "c" && divisionFilter == null) {
        val divItems = remember(teamBundles, selectedPeriod) {
          WorkloadAnalytics.divisionComparisons(teamBundles, selectedPeriod)
        }
        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "महाशाखाहरू (छनोट गरी भित्र हेर्नुहोस्)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          ComparisonBarList(
            items = divItems,
            accentColor = MaterialTheme.colorScheme.primary,
            emptyMessage = "महाशाखा डेटा उपलब्ध छैन।",
            onItemClick = { item -> onDivisionFilter(item.id.toIntOrNull()) },
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      // Branch drill-down for Division Chief or Chief with division selected
      if ((callerProfile.roleCode == "d" || (callerProfile.roleCode == "c" && divisionFilter != null)) && branchFilter == null) {
        val targetDiv = divisionFilter ?: callerProfile.divisionIndex.toInt()
        val branchItems = remember(teamBundles, targetDiv, selectedPeriod) {
          WorkloadAnalytics.branchComparisons(teamBundles, targetDiv, selectedPeriod)
        }
        DarkerCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
              text = "शाखाहरू (छनोट गरी कर्मचारी हेर्नुहोस्)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          ComparisonBarList(
            items = branchItems,
            accentColor = MaterialTheme.colorScheme.secondary,
            emptyMessage = "शाखा डेटा उपलब्ध छैन।",
            onItemClick = { item -> onBranchFilter(item.id.toIntOrNull()) },
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      // Employees Requiring Attention
      if (attentionEmployees.isNotEmpty()) {
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.tintAmber,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = NvcTheme.colors.accentAmber)
              Text(
                text = "आज प्रविष्टि नभएका कर्मचारी (${NepaliUtils.np(attentionEmployees.size)})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
            StatusBadge(
              text = "ध्यान आवश्यक",
              color = NvcTheme.colors.accentAmber,
              backgroundColor = NvcTheme.colors.cardSurface,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = attentionEmployees.take(5).joinToString(", ") { it.profile.displayName } +
              if (attentionEmployees.size > 5) " र अन्य ${NepaliUtils.np(attentionEmployees.size - 5)} जना" else "",
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.textSecondary,
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      // Searchable Employee List
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("कर्मचारीको नाम वा इमेल खोज्नुहोस्…") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = if (searchQuery.isNotEmpty()) {
          {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = null)
            }
          }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = NvcTheme.colors.cardSurface,
          unfocusedContainerColor = NvcTheme.colors.cardSurface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = NvcTheme.colors.cardBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(12.dp))

      val empItems = remember(filteredBySearch, selectedPeriod, todayIso) {
        WorkloadAnalytics.employeeComparisons(filteredBySearch, selectedPeriod, todayIso)
      }
      if (empItems.isEmpty()) {
        NepaliEmptyState(
          icon = Icons.Rounded.Groups,
          title = "कुनै कर्मचारी डेटा फेला परेन",
          subtitle = "टोली डेटा रिफ्रेस गर्नुहोस् वा खोज शब्द जाँच गर्नुहोस्।",
        )
      } else {
        ComparisonBarList(
          items = empItems,
          accentColor = NvcTheme.colors.accentTeal,
          emptyMessage = "",
          onItemClick = { item -> onEmployeeFilter(item.id) },
        )
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
