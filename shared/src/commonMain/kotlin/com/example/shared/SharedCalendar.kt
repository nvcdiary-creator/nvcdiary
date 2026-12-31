package com.example.shared

import kotlin.math.abs

data class SharedBsDate(
  val year: Int,
  val month: Int,
  val day: Int,
) {
  fun toIso(): String {
    val y = year.toString().padStart(4, '0')
    val m = month.toString().padStart(2, '0')
    val d = day.toString().padStart(2, '0')
    return "$y-$m-$d"
  }
}

/**
 * Pure Kotlin Multiplatform Nepali Calendar engine (2080–2090 BS)
 * synchronized 1:1 with nepali-calendar-api.js for both Android & iOS.
 */
object SharedCalendar {
  const val DAY_MS: Long = 86_400_000L
  private const val NEPALI_DIGITS = "०१२३४५६७८९"

  val BS_MONTHS: Map<Int, IntArray> = mapOf(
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

  val MONTH_NAMES = listOf(
    "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
    "कार्तिक", "मंसिर", "पुष", "माघ", "फागुन", "चैत",
  )

  private data class RefPoint(val epochDay: Long, val bsYear: Int, val bsMonth: Int, val bsDay: Int)

  // Howard Hinnant civil-from-days / days-from-civil (pure math, zero java.util.Calendar)
  fun adToEpochDay(year: Int, month: Int, day: Int): Long {
    val y = year - if (month <= 2) 1 else 0
    val era = if (y >= 0) y / 400 else (y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era.toLong() * 146097L + doe.toLong() - 719468L
  }

  fun epochDayToAdIso(zInput: Long): String {
    val z = zInput + 719468L
    val era = if (z >= 0) z / 146097L else (z - 146096L) / 146097L
    val doe = (z - era * 146097L).toInt()
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era.toInt() * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = mp + if (mp < 10) 3 else -9
    val finalY = y + if (m <= 2) 1 else 0
    return "${finalY.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
  }

  private val REFERENCE_POINTS = listOf(
    RefPoint(adToEpochDay(2024, 4, 13), 2081, 1, 1),
    RefPoint(adToEpochDay(2025, 4, 14), 2082, 1, 1),
    RefPoint(adToEpochDay(2026, 4, 14), 2083, 1, 1),
    RefPoint(adToEpochDay(2027, 4, 14), 2084, 1, 1),
    RefPoint(adToEpochDay(2028, 4, 13), 2085, 1, 1),
  )

  fun np(value: Any): String {
    val raw = value.toString()
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
      if (ch in '0'..'9') sb.append(NEPALI_DIGITS[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
  }

  fun isValidBsDate(year: Int, month: Int, day: Int): Boolean {
    val months = BS_MONTHS[year] ?: return false
    if (month !in 1..12) return false
    return day in 1..months[month - 1]
  }

  fun getDaysInMonth(year: Int, month: Int): Int? {
    val months = BS_MONTHS[year] ?: return null
    if (month !in 1..12) return null
    return months[month - 1]
  }

  fun convertAdIsoToBs(adIso: String): SharedBsDate? {
    val parts = adIso.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    val epochDay = adToEpochDay(y, m, d)
    val nearest = REFERENCE_POINTS.minByOrNull { abs(epochDay - it.epochDay) } ?: return null
    val diff = (epochDay - nearest.epochDay).toInt()

    var bsYear = nearest.bsYear
    var bsMonth = nearest.bsMonth
    var bsDay = nearest.bsDay + diff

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
    return if (isValidBsDate(bsYear, bsMonth, bsDay)) SharedBsDate(bsYear, bsMonth, bsDay) else null
  }

  fun formatBsDisplay(adIso: String): String {
    val bs = convertAdIsoToBs(adIso) ?: return "—"
    return "${MONTH_NAMES[bs.month - 1]} ${np(bs.day)}, ${np(bs.year)}"
  }

  fun formatDuration(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(0L)
    val h = safe / 60L
    val m = safe % 60L
    return if (h > 0L) "${np(h)} घ. ${np(m)} मि." else "${np(m)} मि."
  }
}
