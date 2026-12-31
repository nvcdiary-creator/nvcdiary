package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

data class BsDateParts(
  val year: Int,
  val month: Int,
  val day: Int,
) {
  fun toIsoString(): String = "%04d-%02d-%02d".format(Locale.US, year, month, day)
}

/**
 * Centralized Nepali Calendar utility synchronized 1:1 with nepali-calendar-api.js
 * (years 2080–2090 BS, referencePoints, daysInMonth, month names, and AD/BS conversions).
 */
object NepaliUtils {
  const val DAY_MS: Long = 86_400_000L

  private val KATHMANDU_TZ: TimeZone = TimeZone.getTimeZone("Asia/Kathmandu")
  private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

  // Exact daysInMonth table from nepali-calendar-api.js (2080–2090 BS)
  private val BS_MONTHS: LinkedHashMap<Int, IntArray> = linkedMapOf(
    2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2081 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
    2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2084 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30),
    2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 30, 30),
    2086 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2087 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 30, 30, 30, 30, 30),
    2088 to intArrayOf(30, 31, 32, 32, 30, 31, 30, 30, 29, 30, 30, 30),
    2089 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2090 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
  )

  private data class RefPoint(val adUtcMs: Long, val bsYear: Int, val bsMonth: Int, val bsDay: Int)

  // Exact referencePoints from nepali-calendar-api.js
  private val REFERENCE_POINTS: List<RefPoint> = listOf(
    RefPoint(isoToUtcMsInternal("2024-04-13"), 2081, 1, 1),
    RefPoint(isoToUtcMsInternal("2025-04-14"), 2082, 1, 1),
    RefPoint(isoToUtcMsInternal("2026-04-14"), 2083, 1, 1),
    RefPoint(isoToUtcMsInternal("2027-04-14"), 2084, 1, 1),
    RefPoint(isoToUtcMsInternal("2028-04-13"), 2085, 1, 1),
  )

  private val MONTH_NAMES = listOf(
    "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
    "कार्तिक", "मंसिर", "पुष", "माघ", "फागुन", "चैत"
  )

  private val WEEKDAYS_SHORT = listOf("आइत", "सोम", "मंगल", "बुध", "बिही", "शुक्र", "शनि")
  private val WEEKDAYS_FULL = listOf(
    "आइतबार", "सोमबार", "मंगलबार", "बुधबार", "बिहीबार", "शुक्रबार", "शनिबार"
  )

  private const val NEPALI_DIGITS = "०१२३४५६७८९"

  private fun isoToUtcMsInternal(iso: String): Long {
    val parts = iso.split("-")
    val y = parts[0].toInt()
    val m = parts[1].toInt()
    val d = parts[2].toInt()
    return Calendar.getInstance(UTC_TZ).apply {
      set(y, m - 1, d, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  /** Convert ASCII digits to Nepali Devanagari digits. */
  fun np(value: Any): String {
    val raw = value.toString()
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
      if (ch in '0'..'9') sb.append(NEPALI_DIGITS[ch - '0'])
      else sb.append(ch)
    }
    return sb.toString()
  }

  /** Return today's date string in YYYY-MM-DD inside Asia/Kathmandu timezone. */
  fun todayIso(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = KATHMANDU_TZ
    return sdf.format(Date())
  }

  /** Convert YYYY-MM-DD string into UTC midnight timestamp (ms). */
  fun isoToUtcMs(iso: String): Long {
    val parts = iso.split("-")
    if (parts.size != 3) return todayMs()
    val y = parts[0].toIntOrNull() ?: return todayMs()
    val m = parts[1].toIntOrNull() ?: return todayMs()
    val d = parts[2].toIntOrNull() ?: return todayMs()
    return Calendar.getInstance(UTC_TZ).apply {
      set(y, m - 1, d, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  /** Convert UTC midnight timestamp (ms) into YYYY-MM-DD string. */
  fun utcMsToIso(ms: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = UTC_TZ
    return sdf.format(Date(ms))
  }

  /** Today's Kathmandu date as UTC midnight millis. */
  fun todayMs(): Long = isoToUtcMs(todayIso())

  fun isValidBsDate(year: Int, month: Int, day: Int): Boolean {
    val months = BS_MONTHS[year] ?: return false
    if (month < 1 || month > 12) return false
    return day in 1..months[month - 1]
  }

  fun getDaysInMonth(year: Int, month: Int): Int? {
    val months = BS_MONTHS[year] ?: return null
    if (month < 1 || month > 12) return null
    return months[month - 1]
  }

  /**
   * Convert UTC midnight AD timestamp (ms) into BsDateParts using the nearest referencePoint
   * and exact daysInMonth table from nepali-calendar-api.js.
   * Returns null if outside supported BS range (2080–2090).
   */
  fun convertAdMsToBsParts(ms: Long): BsDateParts? {
    val nearest = REFERENCE_POINTS.minByOrNull { abs(ms - it.adUtcMs) } ?: return null
    val diffDays = ((ms - nearest.adUtcMs).toDouble() / DAY_MS.toDouble()).roundToLong()

    var bsYear = nearest.bsYear
    var bsMonth = nearest.bsMonth
    var bsDay = nearest.bsDay + diffDays.toInt()

    while (true) {
      val dim = getDaysInMonth(bsYear, bsMonth) ?: return null
      if (bsDay <= dim) break
      bsDay -= dim
      bsMonth++
      if (bsMonth > 12) {
        bsMonth = 1
        bsYear++
      }
    }

    while (bsDay < 1) {
      bsMonth--
      if (bsMonth < 1) {
        bsMonth = 12
        bsYear--
      }
      val dim = getDaysInMonth(bsYear, bsMonth) ?: return null
      bsDay += dim
    }

    return if (isValidBsDate(bsYear, bsMonth, bsDay)) BsDateParts(bsYear, bsMonth, bsDay) else null
  }

  /** Convert AD YYYY-MM-DD to BS YYYY-MM-DD, or empty string if unsupported. */
  fun convertADtoBS(adIso: String): String {
    val parts = adIso.split("-")
    if (parts.size != 3) return ""
    val y = parts[0].toIntOrNull() ?: return ""
    val m = parts[1].toIntOrNull() ?: return ""
    val d = parts[2].toIntOrNull() ?: return ""
    val ms = Calendar.getInstance(UTC_TZ).apply {
      set(y, m - 1, d, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return convertAdMsToBsParts(ms)?.toIsoString() ?: ""
  }

  /** Convert BS (year, month, day) to AD UTC midnight millis, or null if outside 2080–2090. */
  fun convertBsToAdMs(bsYear: Int, bsMonth: Int, bsDay: Int): Long? {
    if (!isValidBsDate(bsYear, bsMonth, bsDay)) return null
    val ref = REFERENCE_POINTS.first() // 2081-01-01 = 2024-04-13
    var dayOffset = 0L

    if (bsYear >= ref.bsYear) {
      for (y in ref.bsYear until bsYear) {
        val mArr = BS_MONTHS[y] ?: return null
        dayOffset += mArr.sum()
      }
    } else {
      for (y in bsYear until ref.bsYear) {
        val mArr = BS_MONTHS[y] ?: return null
        dayOffset -= mArr.sum()
      }
    }

    val targetMonths = BS_MONTHS[bsYear] ?: return null
    for (m in 1 until bsMonth) {
      dayOffset += targetMonths[m - 1]
    }
    dayOffset += (bsDay - 1)

    return ref.adUtcMs + dayOffset * DAY_MS
  }

  /** Convert BS YYYY-MM-DD to AD YYYY-MM-DD, or empty string if outside 2080–2090. */
  fun convertBStoAD(bsIso: String): String {
    val parts = bsIso.split("-")
    if (parts.size != 3) return ""
    val y = parts[0].toIntOrNull() ?: return ""
    val m = parts[1].toIntOrNull() ?: return ""
    val d = parts[2].toIntOrNull() ?: return ""
    val adMs = convertBsToAdMs(y, m, d) ?: return ""
    return utcMsToIso(adMs)
  }

  /** Convert UTC midnight timestamp (ms) into Bikram Sambat date string, e.g. "पुष १४, २०८३". */
  fun toBS(ms: Long): String {
    val bs = convertAdMsToBsParts(ms) ?: return "—"
    return "${MONTH_NAMES[bs.month - 1]} ${np(bs.day)}, ${np(bs.year)}"
  }

  /** Convert UTC midnight ms to month key, e.g. "पुष, २०८३". */
  fun monthKeyBS(ms: Long): String {
    return toBS(ms).replace(Regex(" [^ ,]+,"), ",")
  }

  /** Short day label from BS date, e.g. "१४". */
  fun dayNumberBS(ms: Long): String {
    val bs = convertAdMsToBsParts(ms) ?: return "—"
    return np(bs.day)
  }

  /** Short Nepali weekday name (आइत..शनि) from UTC ms. */
  fun weekdayShort(ms: Long): String {
    val cal = Calendar.getInstance(UTC_TZ).apply { timeInMillis = ms }
    val idx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
    return WEEKDAYS_SHORT[idx]
  }

  /** Full Nepali weekday name (आइतबार..शनिबार) from UTC ms. */
  fun weekdayFull(ms: Long): String {
    val cal = Calendar.getInstance(UTC_TZ).apply { timeInMillis = ms }
    val idx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
    return WEEKDAYS_FULL[idx]
  }

  /** Format total minutes into Nepali hours/minutes. */
  fun formatDuration(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(0L)
    val h = safe / 60L
    val m = safe % 60L
    return if (h > 0L) "${np(h)} घ. ${np(m)} मि." else "${np(m)} मि."
  }

  /** Format compact hours value for chart labels. */
  fun formatHoursCompact(totalMinutes: Long, includeUnit: Boolean): String {
    if (totalMinutes <= 0L) return ""
    val hours = ((totalMinutes / 60.0) * 10.0).roundToLong() / 10.0
    val formatted = if (hours % 1.0 == 0.0) hours.toLong().toString() else hours.toString()
    return np(formatted) + if (includeUnit) " घ." else ""
  }

  /** Returns the last 12 BS month keys (oldest to newest) and the earliest UTC ms covered. */
  fun last12MonthsBS(nowMs: Long): Pair<List<String>, Long> {
    val keys = mutableListOf<String>()
    var startMs = nowMs
    var ms = nowMs
    while (ms > nowMs - 400L * DAY_MS) {
      val k = monthKeyBS(ms)
      if (k != "—" && !keys.contains(k)) {
        if (keys.size == 12) break
        keys.add(k)
      }
      startMs = ms
      ms -= DAY_MS
    }
    return keys.reversed() to startMs
  }
}
