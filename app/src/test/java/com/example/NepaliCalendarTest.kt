package com.example

import com.example.core.NepaliUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NepaliCalendarTest {

  @Test
  fun adToBsMatchesNepaliCalendarApiReferencePoints() {
    // Reference points from nepali-calendar-api.js
    assertEquals("2081-01-01", NepaliUtils.convertADtoBS("2024-04-13"))
    assertEquals("2082-01-01", NepaliUtils.convertADtoBS("2025-04-14"))
    assertEquals("2083-01-01", NepaliUtils.convertADtoBS("2026-04-14"))
    assertEquals("2084-01-01", NepaliUtils.convertADtoBS("2027-04-14"))
    assertEquals("2085-01-01", NepaliUtils.convertADtoBS("2028-04-13"))
  }

  @Test
  fun bsToAdRoundTripsAcrossYearAndLeapYears() {
    val samples = listOf(
      "2023-04-14", // 2080-01-01 (historical within 2080-2090)
      "2024-02-29", // Gregorian leap day
      "2024-04-13", // 2081-01-01
      "2026-12-30", // 2083 Poush 15
      "2028-02-29", // Gregorian leap day
      "2030-06-15", // Future date in 2087
    )
    samples.forEach { ad ->
      val bs = NepaliUtils.convertADtoBS(ad)
      assertTrue("Expected valid BS for $ad", bs.isNotEmpty())
      assertEquals("Round trip failed for $ad -> $bs", ad, NepaliUtils.convertBStoAD(bs))
    }
  }

  @Test
  fun monthEndAndYearTransitionAndUnsupportedRangeWorkCorrectly() {
    // Last day of 2081 Chaitra (31 days) -> 2082-01-01
    val chaitraEndAd = NepaliUtils.convertBStoAD("2081-12-31")
    assertEquals("2025-04-13", chaitraEndAd)
    assertEquals("2081-12-31", NepaliUtils.convertADtoBS("2025-04-13"))
    assertEquals("2082-01-01", NepaliUtils.convertADtoBS("2025-04-14"))

    // Validation & unsupported range handling
    assertTrue(NepaliUtils.isValidBsDate(2081, 12, 31))
    assertFalse(NepaliUtils.isValidBsDate(2082, 12, 31)) // 2082 Chaitra has 30 days
    assertEquals("", NepaliUtils.convertADtoBS("2020-01-01")) // Outside 2080-2090
    assertEquals("—", NepaliUtils.toBS(NepaliUtils.isoToUtcMs("2020-01-01")))
  }
}
