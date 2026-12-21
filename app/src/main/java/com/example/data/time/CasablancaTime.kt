package com.example.data.time

import com.example.data.model.AppLanguage
import com.example.data.model.DayBucket
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API-24+ safe timezone utility pinned to Africa/Casablanca.
 * Guarantees full 7-day rolling window (Yesterday -1, Today 0, +1..+5)
 * and 24-hour HH:mm formatting without AM/PM by default.
 */
object CasablancaTime {

  const val TIMEZONE_ID = "Africa/Casablanca"
  private val casablancaTz: TimeZone get() = TimeZone.getTimeZone(TIMEZONE_ID)

  fun dateForOffset(offsetDays: Int, nowMillis: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance(casablancaTz).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, offsetDays)
    }
    return dateFormatter().format(cal.time)
  }

  fun windowDates(nowMillis: Long = System.currentTimeMillis()): Map<DayBucket, String> =
    DayBucket.entries.associateWith { bucket -> dateForOffset(bucket.offsetDays, nowMillis) }

  fun resolveDayBucket(
    dateString: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): DayBucket? {
    val normalized = dateString.trim().take(10)
    return windowDates(nowMillis).entries.firstOrNull { it.value == normalized }?.key
  }

  fun parseKickoffEpoch(dateStr: String, time24: String): Long {
    val cleanDate = dateStr.trim().take(10)
    val cleanTime = time24.trim().take(5).ifBlank { "00:00" }
    val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
      timeZone = casablancaTz
      isLenient = false
    }
    return runCatching { parser.parse("$cleanDate $cleanTime")?.time ?: 0L }.getOrDefault(0L)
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

  fun formatEpochTime(epochMillis: Long, use24Hour: Boolean): String {
    val pattern = if (use24Hour) "HH:mm" else "hh:mm"
    return SimpleDateFormat(pattern, Locale.US).apply {
      timeZone = casablancaTz
    }.format(Date(epochMillis))
  }

  fun formatShortDateLabel(dateStr: String): String {
    val parsed = runCatching { dateFormatter().parse(dateStr.take(10)) }.getOrNull() ?: return dateStr
    return SimpleDateFormat("dd/MM", Locale.US).format(parsed)
  }

  fun formatWeekdayLabel(dateStr: String, language: AppLanguage): String {
    val parsed = runCatching { dateFormatter().parse(dateStr.take(10)) }.getOrNull() ?: return dateStr
    val locale = if (language == AppLanguage.AR) Locale.forLanguageTag("ar-MA") else Locale.ENGLISH
    return SimpleDateFormat("EEE", locale).apply {
      timeZone = casablancaTz
    }.format(parsed)
  }

  fun formatLastUpdated(
    epochMillis: Long?,
    language: AppLanguage,
    use24Hour: Boolean,
  ): String {
    if (epochMillis == null || epochMillis <= 0L) {
      return if (language == AppLanguage.AR) "غير محدّث بعد" else "Not synced yet"
    }
    val timePattern = if (use24Hour) "HH:mm" else "hh:mm"
    val fmt = SimpleDateFormat("dd/MM $timePattern", Locale.US).apply {
      timeZone = casablancaTz
    }
    return fmt.format(Date(epochMillis))
  }

  private fun dateFormatter(): SimpleDateFormat =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = casablancaTz
    }
}
