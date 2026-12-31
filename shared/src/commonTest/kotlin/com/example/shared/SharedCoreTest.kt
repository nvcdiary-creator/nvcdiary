package com.example.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedCoreTest {
  @Test
  fun sharedCalendarMatchesNepaliNewYear() {
    assertEquals("2083-01-01", SharedCalendar.convertAdIsoToBs("2026-04-14")?.toIso())
    assertTrue(SharedOrg.isSuperAdmin("nvcdiary@gmail.com"))
  }

  @Test
  fun sharedRbacFiltersStrictly() {
    val b = SharedUserProfile("b1", "b", 0, 0, "Branch Chief")
    val o1 = SharedEmployeeBundle(SharedUserProfile("o1", "o", 0, 0, "O1"), emptyList(), emptyList())
    val o2 = SharedEmployeeBundle(SharedUserProfile("o2", "o", 0, 1, "O2"), emptyList(), emptyList())
    val c1 = SharedEmployeeBundle(SharedUserProfile("c1", "c", 0, 0, "Chief"), emptyList(), emptyList())
    val subs = SharedAnalytics.filterSubordinates(b, listOf(o1, o2, c1))
    assertEquals(listOf("o1"), subs.map { it.profile.userId })
  }
}
