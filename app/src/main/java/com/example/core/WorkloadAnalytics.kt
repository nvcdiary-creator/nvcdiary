package com.example.core

import androidx.compose.ui.graphics.Color
import com.example.data.ComplaintStatusLog
import com.example.data.DashboardPeriod
import com.example.data.EmployeeWorkloadBundle
import com.example.data.UserProfile
import com.example.data.WorkEntry
import com.example.ui.components.ChartTrendPoint
import com.example.ui.components.ComparisonItem
import kotlin.math.max

data class HierarchicalRoleCounts(
  val divisionChiefs: Int,
  val branchChiefs: Int,
  val officers: Int,
)

data class RoleScopedWorkload(
  val ownBundle: EmployeeWorkloadBundle?,
  val subordinateBundles: List<EmployeeWorkloadBundle>,
)

object WorkloadAnalytics {

  fun periodBounds(period: DashboardPeriod, nowMs: Long = NepaliUtils.todayMs()): Pair<Long, Long> {
    val isYear = period == DashboardPeriod.YEAR
    val (_, yearStartMs) = NepaliUtils.last12MonthsBS(nowMs)
    val fromMs = if (isYear) yearStartMs else nowMs - max(0, period.days - 1) * NepaliUtils.DAY_MS
    return fromMs to nowMs
  }

  fun filterWorkEntries(entries: List<WorkEntry>, period: DashboardPeriod, nowMs: Long = NepaliUtils.todayMs()): List<WorkEntry> {
    val (fromMs, toMs) = periodBounds(period, nowMs)
    return entries.filter {
      val ms = NepaliUtils.isoToUtcMs(it.day)
      ms in fromMs..toMs
    }
  }

  fun filterStatusLogs(logs: List<ComplaintStatusLog>, period: DashboardPeriod, nowMs: Long = NepaliUtils.todayMs()): List<ComplaintStatusLog> {
    val (fromMs, toMs) = periodBounds(period, nowMs)
    return logs.filter { it.dayMs in fromMs..toMs }
  }

  /**
   * Separates the logged-in user's own workload from authorized subordinate employees,
   * deduplicating by userId so no employee is ever double-counted.
   *
   * Rules:
   * - केन्द्र प्रमुख (c): Own excluded from subordinates; subordinates = d, b, o across organization
   * - महाशाखा प्रमुख (d): Own separate; subordinates = b, o in own division
   * - शाखा प्रमुख (b): Own separate; subordinates = o in own branch
   * - अधिकृत (o): Own only; subordinates = empty
   */
  fun splitOwnAndSubordinates(
    caller: UserProfile,
    ownWorkEntries: List<WorkEntry>,
    ownStatusLogs: List<ComplaintStatusLog>,
    allBundles: List<EmployeeWorkloadBundle>,
  ): RoleScopedWorkload {
    val deduped = allBundles.distinctBy { it.profile.userId }
    val ownBundle = if (caller.roleCode == "c") {
      null
    } else {
      EmployeeWorkloadBundle(caller, ownWorkEntries, ownStatusLogs)
    }

    val subordinates = when (caller.roleCode) {
      "c" -> deduped.filter {
        it.profile.userId != caller.userId && it.profile.roleCode in listOf("d", "b", "o")
      }
      "d" -> deduped.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.roleCode in listOf("b", "o")
      }
      "b" -> deduped.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.branchIndex == caller.branchIndex &&
          it.profile.roleCode == "o"
      }
      else -> emptyList()
    }

    return RoleScopedWorkload(ownBundle = ownBundle, subordinateBundles = subordinates)
  }

  /**
   * Returns authorized complaint logs for the logged-in user:
   * - केन्द्र प्रमुख (c): subordinate d, b, o across organization
   * - महाशाखा प्रमुख (d): own + subordinate b, o in own division
   * - शाखा प्रमुख (b): own + subordinate o in own branch
   * - अधिकृत (o): own only
   */
  fun scopedComplaintLogs(
    caller: UserProfile,
    ownLogs: List<ComplaintStatusLog>,
    allBundles: List<EmployeeWorkloadBundle>,
  ): List<ComplaintStatusLog> {
    if (caller.roleCode == "o") return ownLogs.distinctBy { it.id }
    val split = splitOwnAndSubordinates(
      caller = caller,
      ownWorkEntries = emptyList(),
      ownStatusLogs = ownLogs,
      allBundles = allBundles,
    )
    val combined = buildList {
      if (caller.roleCode in listOf("d", "b")) {
        addAll(ownLogs)
      }
      split.subordinateBundles.forEach { addAll(it.statusLogs) }
    }
    return combined
      .distinctBy { it.id.ifBlank { "${it.userId}_${it.dayMs}_${it.logType}_${it.amount}" } }
      .sortedWith(
        compareBy<ComplaintStatusLog> { it.dayMs }
          .thenBy { it.createdAt?.seconds ?: 0L }
          .thenBy { it.id }
      )
  }

  fun complaintSummaryByBundle(
    bundles: List<EmployeeWorkloadBundle>,
    fromMs: Long,
  ): List<ComparisonItem> {
    return bundles
      .distinctBy { it.profile.userId }
      .mapNotNull { b ->
        val logs = b.statusLogs
        val periodAdded = logs.filter { it.logType == "added" && it.dayMs >= fromMs }.sumOf { it.amount }
        val periodResolved = logs.filter { it.logType == "resolved" && it.dayMs >= fromMs }.sumOf { it.amount }
        val totalAdded = logs.filter { it.logType == "added" }.sumOf { it.amount }
        val totalResolved = logs.filter { it.logType == "resolved" }.sumOf { it.amount }
        val active = (totalAdded - totalResolved).coerceAtLeast(0L)
        if (totalAdded == 0L && totalResolved == 0L) return@mapNotNull null
        val divName = NvcOrg.DIVISIONS.getOrNull(b.profile.divisionIndex.toInt())?.name.orEmpty()
        ComparisonItem(
          id = b.profile.userId,
          title = b.profile.displayName.ifBlank { b.profile.officerName.ifBlank { b.profile.email } },
          subtitle = "${NvcOrg.roleLabel(b.profile.roleCode)} • $divName",
          count = periodAdded,
          minutes = periodResolved,
          badgeText = "चालु: ${NepaliUtils.np(active)}",
        )
      }
      .sortedByDescending { it.count + it.minutes }
  }

  fun filterBundlesByScope(
    caller: UserProfile,
    bundles: List<EmployeeWorkloadBundle>,
    divisionFilter: Int?,
    branchFilter: Int?,
    employeeId: String?,
  ): List<EmployeeWorkloadBundle> {
    val deduped = bundles.distinctBy { it.profile.userId }
    val roleScoped = when (caller.roleCode) {
      "c" -> deduped.filter { it.profile.userId != caller.userId && it.profile.roleCode in listOf("d", "b", "o") }
      "d" -> deduped.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.roleCode in listOf("b", "o")
      }
      "b" -> deduped.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.branchIndex == caller.branchIndex &&
          it.profile.roleCode == "o"
      }
      else -> deduped.filter { it.profile.userId == caller.userId }
    }

    return roleScoped.filter { b ->
      val divOk = divisionFilter == null || b.profile.divisionIndex.toInt() == divisionFilter
      val branchOk = branchFilter == null || b.profile.branchIndex.toInt() == branchFilter
      val empOk = employeeId == null || b.profile.userId == employeeId
      divOk && branchOk && empOk
    }
  }

  fun countRoles(subordinates: List<EmployeeWorkloadBundle>): HierarchicalRoleCounts {
    val unique = subordinates.distinctBy { it.profile.userId }
    return HierarchicalRoleCounts(
      divisionChiefs = unique.count { it.profile.roleCode == "d" },
      branchChiefs = unique.count { it.profile.roleCode == "b" },
      officers = unique.count { it.profile.roleCode == "o" },
    )
  }

  fun buildTrendPoints(
    entries: List<WorkEntry>,
    period: DashboardPeriod,
    nowMs: Long = NepaliUtils.todayMs(),
  ): List<ChartTrendPoint> {
    val minutesByDay = entries.groupBy { it.day }.mapValues { (_, list) -> list.sumOf { it.totalMinutes } }
    val (yearKeys, yearStartMs) = NepaliUtils.last12MonthsBS(nowMs)
    return when (period) {
      DashboardPeriod.YEAR -> {
        val monthSums = yearKeys.associateWith { 0L }.toMutableMap()
        var ms = yearStartMs
        while (ms <= nowMs) {
          val mk = NepaliUtils.monthKeyBS(ms)
          monthSums[mk] = (monthSums[mk] ?: 0L) + (minutesByDay[NepaliUtils.utcMsToIso(ms)] ?: 0L)
          ms += NepaliUtils.DAY_MS
        }
        yearKeys.map { k ->
          ChartTrendPoint(
            label = k.split(" ").firstOrNull().orEmpty().replace(",", "").take(3),
            fullDate = k,
            minutes = monthSums[k] ?: 0L,
          )
        }
      }
      DashboardPeriod.MONTH -> {
        List(30) { i ->
          val ms = nowMs - (29 - i) * NepaliUtils.DAY_MS
          val iso = NepaliUtils.utcMsToIso(ms)
          ChartTrendPoint(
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
          ChartTrendPoint(
            label = NepaliUtils.weekdayShort(ms),
            fullDate = NepaliUtils.toBS(ms),
            minutes = minutesByDay[iso] ?: 0L,
          )
        }
      }
    }
  }

  fun divisionComparisons(
    subordinates: List<EmployeeWorkloadBundle>,
    period: DashboardPeriod,
  ): List<ComparisonItem> {
    val unique = subordinates.distinctBy { it.profile.userId }
    return NvcOrg.DIVISIONS.mapIndexed { divIdx, div ->
      val divBundles = unique.filter { it.profile.divisionIndex.toInt() == divIdx }
      val entries = filterWorkEntries(divBundles.flatMap { it.workEntries }, period)
      val allLogs = divBundles.flatMap { it.statusLogs }
      val pLogs = filterStatusLogs(allLogs, period)
      val pAdded = pLogs.filter { it.logType == "added" }.sumOf { it.amount }
      val pResolved = pLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
      val totalAdded = allLogs.filter { it.logType == "added" }.sumOf { it.amount }
      val totalResolved = allLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
      val divChief = divBundles.firstOrNull { it.profile.roleCode == "d" }
      val chiefInfo = divChief?.let { "प्रमुख: ${it.profile.displayName}" } ?: "महाशाखा प्रमुख: दर्ता छैन"
      ComparisonItem(
        id = divIdx.toString(),
        title = div.name,
        subtitle = "$chiefInfo • ${NepaliUtils.np(divBundles.size)} जनशक्ति",
        count = entries.sumOf { it.count },
        minutes = entries.sumOf { it.totalMinutes },
        complaintAdded = pAdded,
        complaintResolved = pResolved,
        complaintActive = (totalAdded - totalResolved).coerceAtLeast(0L),
        showComplaintStats = true,
      )
    }.sortedByDescending { it.minutes }
  }

  fun branchComparisons(
    subordinates: List<EmployeeWorkloadBundle>,
    divisionIndex: Int,
    period: DashboardPeriod,
  ): List<ComparisonItem> {
    val unique = subordinates.distinctBy { it.profile.userId }
    val div = NvcOrg.DIVISIONS.getOrElse(divisionIndex) { return emptyList() }
    return div.branches.mapIndexed { branchIdx, branchName ->
      val brBundles = unique.filter {
        it.profile.divisionIndex.toInt() == divisionIndex &&
          it.profile.branchIndex.toInt() == branchIdx
      }
      val entries = filterWorkEntries(brBundles.flatMap { it.workEntries }, period)
      val allLogs = brBundles.flatMap { it.statusLogs }
      val pLogs = filterStatusLogs(allLogs, period)
      val pAdded = pLogs.filter { it.logType == "added" }.sumOf { it.amount }
      val pResolved = pLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
      val totalAdded = allLogs.filter { it.logType == "added" }.sumOf { it.amount }
      val totalResolved = allLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
      val officersCount = brBundles.count { it.profile.roleCode == "o" }
      val branchChief = brBundles.firstOrNull { it.profile.roleCode == "b" }
      val chiefLabel = branchChief?.let { "शाखा प्रमुख: ${it.profile.displayName}" } ?: "शाखा प्रमुख: दर्ता छैन"
      ComparisonItem(
        id = branchIdx.toString(),
        title = branchName,
        subtitle = "$chiefLabel • ${NepaliUtils.np(officersCount)} अधिकृत",
        count = entries.sumOf { it.count },
        minutes = entries.sumOf { it.totalMinutes },
        complaintAdded = pAdded,
        complaintResolved = pResolved,
        complaintActive = (totalAdded - totalResolved).coerceAtLeast(0L),
        showComplaintStats = true,
      )
    }.sortedByDescending { it.minutes }
  }

  fun employeeComparisons(
    bundles: List<EmployeeWorkloadBundle>,
    period: DashboardPeriod,
    todayIso: String = NepaliUtils.todayIso(),
    roleFilter: String? = null,
  ): List<ComparisonItem> {
    return bundles
      .distinctBy { it.profile.userId }
      .filter { roleFilter == null || it.profile.roleCode == roleFilter }
      .map { b ->
        val entries = filterWorkEntries(b.workEntries, period)
        val pLogs = filterStatusLogs(b.statusLogs, period)
        val pAdded = pLogs.filter { it.logType == "added" }.sumOf { it.amount }
        val pResolved = pLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
        val totalAdded = b.statusLogs.filter { it.logType == "added" }.sumOf { it.amount }
        val totalResolved = b.statusLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
        val todayCount = b.workEntries.filter { it.day == todayIso }.sumOf { it.count }
        val divName = NvcOrg.DIVISIONS.getOrNull(b.profile.divisionIndex.toInt())?.name.orEmpty()
        ComparisonItem(
          id = b.profile.userId,
          title = b.profile.displayName.ifBlank { b.profile.officerName.ifBlank { b.profile.email } },
          subtitle = "${NvcOrg.roleLabel(b.profile.roleCode)} • $divName",
          count = entries.sumOf { it.count },
          minutes = entries.sumOf { it.totalMinutes },
          badgeText = if (todayCount == 0L) "आज शून्य" else null,
          complaintAdded = pAdded,
          complaintResolved = pResolved,
          complaintActive = (totalAdded - totalResolved).coerceAtLeast(0L),
          showComplaintStats = true,
        )
      }
      .sortedByDescending { it.minutes }
  }

  fun aggregateCategories(
    entries: List<WorkEntry>,
    palette: List<Color>,
  ): List<Pair<String, Triple<Long, Long, Color>>> {
    val map = linkedMapOf<String, Pair<Long, Long>>()
    entries.forEach { e ->
      val prev = map[e.taskName]
      map[e.taskName] = ((prev?.first ?: 0L) + e.count) to ((prev?.second ?: 0L) + e.totalMinutes)
    }
    return map.entries
      .filter { it.value.first > 0L || it.value.second > 0L }
      .sortedByDescending { it.value.second }
      .mapIndexed { idx, entry ->
        entry.key to Triple(entry.value.first, entry.value.second, palette[idx % palette.size])
      }
  }
}
