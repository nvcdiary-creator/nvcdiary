package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

object NepaliUtils {
  const val DAY_MS: Long = 86_400_000L

  private val KATHMANDU_TZ: TimeZone = TimeZone.getTimeZone("Asia/Kathmandu")
  private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

  // Bikram Sambat month lengths matching original utils.js
  private val BS_MONTHS: LinkedHashMap<Int, IntArray> = linkedMapOf(
    2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2084 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30),
    2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 30, 30),
  )

  private val MONTH_NAMES = listOf(
    "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
    "कात्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत"
  )

  private val WEEKDAYS_SHORT = listOf("आइत", "सोम", "मंगल", "बुध", "बिही", "शुक्र", "शनि")
  private val WEEKDAYS_FULL = listOf(
    "आइतबार", "सोमबार", "मंगलबार", "बुधबार", "बिहीबार", "शुक्रबार", "शनिबार"
  )

  // 1 Baisakh 2082 = 2025-04-14 UTC
  private val BS_START_UTC_MS: Long = Calendar.getInstance(UTC_TZ).apply {
    set(2025, Calendar.APRIL, 14, 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  private const val NEPALI_DIGITS = "०१२३४५६७८९"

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

  /** Today's Kathmandu date as UTC midnight millis (exact match to utils.js todayMs()). */
  fun todayMs(): Long = isoToUtcMs(todayIso())

  /** Convert UTC midnight timestamp (ms) into Bikram Sambat date string, e.g. "पुस १४, २०८३". */
  fun toBS(ms: Long): String {
    var days = ((ms - BS_START_UTC_MS).toDouble() / DAY_MS.toDouble()).roundToLong()
    if (days < 0) return "—"
    for ((year, monthLengths) in BS_MONTHS) {
      for (m in monthLengths.indices) {
        if (days < monthLengths[m]) {
          return "${MONTH_NAMES[m]} ${np(days + 1)}, ${np(year)}"
        }
        days -= monthLengths[m]
      }
    }
    return "—"
  }

  /** Convert UTC midnight ms to month key, e.g. "पुस, २०८३". */
  fun monthKeyBS(ms: Long): String {
    return toBS(ms).replace(Regex(" [^ ,]+,"), ",")
  }

  /** Short day label from BS date, e.g. "१४". */
  fun dayNumberBS(ms: Long): String {
    val parts = toBS(ms).split(" ")
    return if (parts.size >= 2) parts[1].replace(",", "") else "—"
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

  /** Format total minutes into Nepali hours/minutes, matching original dashboard.js. */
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
      if (!keys.contains(k)) {
        if (keys.size == 12) break
        keys.add(k)
      }
      startMs = ms
      ms -= DAY_MS
    }
    return keys.reversed() to startMs
  }
}
