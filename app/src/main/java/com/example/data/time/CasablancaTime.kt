package com.example.data.time

import com.example.data.model.AppLanguage
import com.example.data.model.DayBucket
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API-24+ safe timezone utility supporting:
 * - Africa/Casablanca (default)
 * - GMT
 * - GMT+1
 * - GMT-1
 *
 * Fixes date-shift bugs by always formatting dates/weekdays with the EXACT same
 * TimeZone instance used to parse them (never falling back to device default TZ).
 * Covers the full 8-day rolling window: Yesterday (-1), Today (0), +1..+6.
 */
object CasablancaTime {

  const val TIMEZONE_ID = "Africa/Casablanca"

  private fun resolveTz(timezoneId: String = TIMEZONE_ID): TimeZone =
    when (timezoneId.trim().uppercase(Locale.US)) {
      "GMT", "UTC" -> TimeZone.getTimeZone("GMT")
      "GMT+1", "UTC+1" -> TimeZone.getTimeZone("GMT+1")
      "GMT-1", "UTC-1" -> TimeZone.getTimeZone("GMT-1")
      else -> TimeZone.getTimeZone(TIMEZONE_ID)
    }

  fun dateForOffset(
    offsetDays: Int,
    nowMillis: Long = System.currentTimeMillis(),
    timezoneId: String = TIMEZONE_ID,
  ): String {
    val tz = resolveTz(timezoneId)
    val cal = Calendar.getInstance(tz).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, offsetDays)
    }
    return dateFormatter(tz).format(cal.time)
  }

  fun windowDates(
    nowMillis: Long = System.currentTimeMillis(),
    timezoneId: String = TIMEZONE_ID,
  ): Map<DayBucket, String> =
    DayBucket.entries.associateWith { bucket -> dateForOffset(bucket.offsetDays, nowMillis, timezoneId) }

  fun resolveDayBucket(
    dateString: String,
    nowMillis: Long = System.currentTimeMillis(),
    timezoneId: String = TIMEZONE_ID,
  ): DayBucket? {
    val normalized = dateString.trim().take(10)
    return windowDates(nowMillis, timezoneId).entries.firstOrNull { it.value == normalized }?.key
  }

  fun parseKickoffEpoch(
    dateStr: String,
    time24: String,
    timezoneId: String = TIMEZONE_ID,
  ): Long {
    val cleanDate = dateStr.trim().take(10)
    val cleanTime = time24.trim().take(5).ifBlank { "00:00" }
    val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
      timeZone = resolveTz(timezoneId)
      isLenient = false
    }
    return runCatching { parser.parse("$cleanDate $cleanTime")?.time ?: 0L }.getOrDefault(0L)
  }

  fun formatEpochDate(
    epochMillis: Long,
    timezoneId: String = TIMEZONE_ID,
  ): String = dateFormatter(resolveTz(timezoneId)).format(Date(epochMillis))

  fun formatEpochTime(
    epochMillis: Long,
    use24Hour: Boolean,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    val pattern = if (use24Hour) "HH:mm" else "hh:mm"
    return SimpleDateFormat(pattern, Locale.US).apply {
      timeZone = resolveTz(timezoneId)
    }.format(Date(epochMillis))
  }

  fun formatTimeFrom24(time24: String, use24Hour: Boolean): String {
    val parts = time24.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return if (use24Hour) {
      String.format(Locale.US, "%02d:%02d", hour, minute)
    } else {
      val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
      }
      String.format(Locale.US, "%02d:%02d", displayHour, minute)
    }
  }

  /**
   * Formats a yyyy-MM-dd string as dd/MM strictly in the same timezone so
   * "Today" never shifts back to yesterday on devices west of UTC/Casablanca.
   */
  fun formatShortDateLabel(
    dateStr: String,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    val clean = dateStr.trim().take(10)
    if (clean.length != 10) return dateStr
    val tz = resolveTz(timezoneId)
    val parsed = runCatching { dateFormatter(tz).parse(clean) }.getOrNull() ?: return clean
    return SimpleDateFormat("dd/MM", Locale.US).apply {
      timeZone = tz
    }.format(parsed)
  }

  fun formatWeekdayLabel(
    dateStr: String,
    language: AppLanguage,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    val clean = dateStr.trim().take(10)
    val tz = resolveTz(timezoneId)
    val parsed = runCatching { dateFormatter(tz).parse(clean) }.getOrNull() ?: return clean
    val locale = if (language == AppLanguage.AR) Locale.forLanguageTag("ar-MA") else Locale.ENGLISH
    return SimpleDateFormat("EEEE", locale).apply {
      timeZone = tz
    }.format(parsed)
  }

  fun formatLastUpdated(
    epochMillis: Long?,
    language: AppLanguage,
    use24Hour: Boolean,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    if (epochMillis == null || epochMillis <= 0L) {
      return if (language == AppLanguage.AR) "غير محدّث بعد" else "Not synced yet"
    }
    val timePattern = if (use24Hour) "HH:mm" else "hh:mm"
    val fmt = SimpleDateFormat("dd/MM $timePattern", Locale.US).apply {
      timeZone = resolveTz(timezoneId)
    }
    return fmt.format(Date(epochMillis))
  }

  private fun dateFormatter(tz: TimeZone): SimpleDateFormat =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = tz
      isLenient = false
    }
}
