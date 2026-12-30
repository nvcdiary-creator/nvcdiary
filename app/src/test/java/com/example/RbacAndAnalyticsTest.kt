package com.example

import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.WorkloadAnalytics
import com.example.data.DashboardPeriod
import com.example.data.EmployeeWorkloadBundle
import com.example.data.UserProfile
import com.example.data.WorkEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RbacAndAnalyticsTest {

  private fun profile(uid: String, role: String, div: Long, branch: Long, email: String = "$uid@example.com") =
    UserProfile(
      id = uid,
      userId = uid,
      roleCode = role,
      divisionIndex = div,
      branchIndex = branch,
      officerName = uid,
      displayName = uid,
      email = email,
      profileReady = true,
    )

  private fun entry(uid: String, day: String, count: Long, minutes: Long) =
    WorkEntry(
      id = "${day}__monitor",
      userId = uid,
      day = day,
      taskKey = "monitor",
      taskName = "कार्यालय अनुगमन",
      count = count,
      hours = minutes / 60,
      minutes = minutes % 60,
      totalMinutes = minutes,
      roleScope = "o",
    )

  @Test
  fun superAdminCheckMatchesOnlyDesignatedAccount() {
    assertTrue(NvcOrg.isSuperAdmin("nvcdiary@gmail.com"))
    assertTrue(NvcOrg.isSuperAdmin("  NVCDIARY@GMAIL.COM "))
    assertFalse(NvcOrg.isSuperAdmin("officer@gmail.com"))
    assertFalse(NvcOrg.isSuperAdmin(null))
  }

  @Test
  fun hierarchicalSplitEnforcesStrictVisibilityAndNoDoubleCounting() {
    val today = NepaliUtils.todayIso()
    val chief = EmployeeWorkloadBundle(profile("c1", "c", 0, 0), listOf(entry("c1", today, 9, 300)), emptyList())
    val div0Chief = EmployeeWorkloadBundle(profile("d0", "d", 0, 0), listOf(entry("d0", today, 4, 120)), emptyList())
    val br0Chief = EmployeeWorkloadBundle(profile("b00", "b", 0, 0), listOf(entry("b00", today, 3, 90)), emptyList())
    val br1Chief = EmployeeWorkloadBundle(profile("b01", "b", 0, 1), listOf(entry("b01", today, 2, 60)), emptyList())
    val off00 = EmployeeWorkloadBundle(profile("o00", "o", 0, 0), listOf(entry("o00", today, 5, 150)), emptyList())
    val off01 = EmployeeWorkloadBundle(profile("o01", "o", 0, 1), listOf(entry("o01", today, 3, 90)), emptyList())
    val off10 = EmployeeWorkloadBundle(profile("o10", "o", 1, 0), listOf(entry("o10", today, 4, 120)), emptyList())

    // Deliberately include duplicate entry to verify deduplication
    val all = listOf(chief, div0Chief, br0Chief, br1Chief, off00, off00, off01, off10)

    // 1. Centre Chief: own excluded from subordinates; includes d, b, o across org; no duplicates
    val chiefSplit = WorkloadAnalytics.splitOwnAndSubordinates(chief.profile, chief.workEntries, emptyList(), all)
    assertNull(chiefSplit.ownBundle)
    assertEquals(setOf("d0", "b00", "b01", "o00", "o01", "o10"), chiefSplit.subordinateBundles.map { it.profile.userId }.toSet())
    assertEquals(6, chiefSplit.subordinateBundles.size)
    val counts = WorkloadAnalytics.countRoles(chiefSplit.subordinateBundles)
    assertEquals(1, counts.divisionChiefs)
    assertEquals(2, counts.branchChiefs)
    assertEquals(3, counts.officers)

    // 2. Division Chief (div 0): own separate; subordinates = b & o in div 0 only
    val divSplit = WorkloadAnalytics.splitOwnAndSubordinates(div0Chief.profile, div0Chief.workEntries, emptyList(), all)
    assertEquals("d0", divSplit.ownBundle?.profile?.userId)
    assertEquals(setOf("b00", "b01", "o00", "o01"), divSplit.subordinateBundles.map { it.profile.userId }.toSet())

    // 3. Branch Chief (div 0, branch 0): own separate; subordinates = o in div 0 branch 0 only
    val brSplit = WorkloadAnalytics.splitOwnAndSubordinates(br0Chief.profile, br0Chief.workEntries, emptyList(), all)
    assertEquals("b00", brSplit.ownBundle?.profile?.userId)
    assertEquals(listOf("o00"), brSplit.subordinateBundles.map { it.profile.userId })

    // 4. Officer: own only; no subordinates
    val offSplit = WorkloadAnalytics.splitOwnAndSubordinates(off00.profile, off00.workEntries, emptyList(), all)
    assertEquals("o00", offSplit.ownBundle?.profile?.userId)
    assertTrue(offSplit.subordinateBundles.isEmpty())
  }

  @Test
  fun divisionAndBranchComparisonsAggregateRealWorkload() {
    val today = NepaliUtils.todayIso()
    val o1 = EmployeeWorkloadBundle(profile("o1", "o", 0, 0), listOf(entry("o1", today, 2, 60)), emptyList())
    val o2 = EmployeeWorkloadBundle(profile("o2", "o", 1, 0), listOf(entry("o2", today, 5, 180)), emptyList())
    val divComps = WorkloadAnalytics.divisionComparisons(listOf(o1, o2), DashboardPeriod.TODAY)

    assertEquals("1", divComps.first().id)
    assertEquals(180L, divComps.first().minutes)
    assertEquals(5L, divComps.first().count)
  }
}
