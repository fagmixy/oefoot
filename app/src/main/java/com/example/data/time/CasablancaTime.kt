package com.example.data.time

import com.example.data.model.AppLanguage
import com.example.data.model.TvSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class TimezoneChoice(
  val zoneId: String,
  val label: String,
  val offsetLabel: String,
  val isAuto: Boolean = false,
)

/**
 * API-24+ safe timezone utility supporting:
 * - "AUTO" (follows device system default TimeZone dynamically)
 * - Africa/Casablanca (default)
 * - GMT, GMT+1, GMT-1
 * - Every IANA timezone returned by TimeZone.getAvailableIDs()
 *
 * Always formats dates, weekdays, and clocks with the exact resolved TimeZone
 * instance so day/date shifting bugs never occur.
 */
object CasablancaTime {

  const val TIMEZONE_ID = "Africa/Casablanca"

  private val POPULAR_ZONES = listOf(
    "Africa/Casablanca",
    "GMT",
    "Europe/Paris",
    "Europe/Madrid",
    "Europe/London",
    "Europe/Berlin",
    "Europe/Rome",
    "Africa/Algiers",
    "Africa/Tunis",
    "Africa/Cairo",
    "Asia/Riyadh",
    "Asia/Qatar",
    "Asia/Dubai",
    "Asia/Kuwait",
    "Asia/Amman",
    "Asia/Baghdad",
    "Europe/Istanbul",
    "America/New_York",
    "America/Los_Angeles",
    "America/Toronto",
    "America/Sao_Paulo",
    "America/Argentina/Buenos_Aires",
  )

  fun resolveEffectiveTimezoneId(timezoneId: String = TIMEZONE_ID): String {
    val clean = timezoneId.trim()
    if (clean.isEmpty()) return TIMEZONE_ID
    if (clean.equals(TvSettings.AUTO_TIMEZONE_ID, ignoreCase = true)) {
      return TimeZone.getDefault().id
    }
    return resolveTz(clean).id
  }

  fun resolveTz(timezoneId: String = TIMEZONE_ID): TimeZone {
    val clean = timezoneId.trim()
    if (clean.equals(TvSettings.AUTO_TIMEZONE_ID, ignoreCase = true)) {
      return TimeZone.getDefault()
    }
    return when (clean.uppercase(Locale.US)) {
      "", "DEFAULT" -> TimeZone.getTimeZone(TIMEZONE_ID)
      "GMT", "UTC" -> TimeZone.getTimeZone("GMT")
      "GMT+1", "UTC+1" -> TimeZone.getTimeZone("GMT+1")
      "GMT-1", "UTC-1" -> TimeZone.getTimeZone("GMT-1")
      else -> {
        val candidate = TimeZone.getTimeZone(clean)
        // TimeZone.getTimeZone silently returns GMT for unknown IDs; validate explicitly
        if (candidate.id.equals("GMT", ignoreCase = true) && !clean.equals("GMT", ignoreCase = true) &&
          !clean.equals("UTC", ignoreCase = true) && !clean.equals("Etc/GMT", ignoreCase = true) &&
          !clean.equals("Etc/UTC", ignoreCase = true)
        ) {
          TimeZone.getTimeZone(TIMEZONE_ID)
        } else {
          candidate
        }
      }
    }
  }

  fun formatUtcOffset(timezoneId: String, nowMillis: Long = System.currentTimeMillis()): String {
    val tz = resolveTz(timezoneId)
    val offsetMs = tz.getOffset(nowMillis)
    val totalMinutes = offsetMs / 60_000
    val sign = if (totalMinutes >= 0) "+" else "-"
    val hours = abs(totalMinutes) / 60
    val minutes = abs(totalMinutes) % 60
    return if (minutes == 0) {
      "UTC$sign$hours"
    } else {
      String.format(Locale.US, "UTC%s%d:%02d", sign, hours, minutes)
    }
  }

  fun displayLabelForZone(
    timezoneId: String,
    language: AppLanguage,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    if (timezoneId.equals(TvSettings.AUTO_TIMEZONE_ID, ignoreCase = true)) {
      val sysId = TimeZone.getDefault().id
      val offset = formatUtcOffset(sysId, nowMillis)
      return when (language) {
        AppLanguage.AR -> "تلقائي ($sysId • $offset)"
        AppLanguage.FR -> "Auto ($sysId • $offset)"
        AppLanguage.EN -> "Auto ($sysId • $offset)"
      }
    }
    val offset = formatUtcOffset(timezoneId, nowMillis)
    val niceName = prettyCityName(timezoneId)
    return "$niceName ($offset)"
  }

  fun availableTimezones(
    language: AppLanguage,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TimezoneChoice> {
    val sysTz = TimeZone.getDefault()
    val autoChoice = TimezoneChoice(
      zoneId = TvSettings.AUTO_TIMEZONE_ID,
      label = when (language) {
        AppLanguage.AR -> "تحديد تلقائي (${sysTz.id})"
        AppLanguage.FR -> "Auto (${sysTz.id})"
        AppLanguage.EN -> "Auto (${sysTz.id})"
      },
      offsetLabel = formatUtcOffset(sysTz.id, nowMillis),
      isAuto = true,
    )

    val allIds = TimeZone.getAvailableIDs()
      .filter { id ->
        id.contains('/') &&
          !id.startsWith("Etc/") &&
          !id.startsWith("SystemV/") &&
          !id.startsWith("US/") &&
          !id.startsWith("Canada/") &&
          !id.startsWith("Brazil/") &&
          !id.startsWith("Mexico/") &&
          !id.startsWith("Chile/") &&
          !id.startsWith("Australia/")
      }
      .toSet()

    val popularValid = POPULAR_ZONES.filter { it == "GMT" || it in allIds }
    val popularSet = popularValid.toSet()
    val restSorted = allIds.filter { it !in popularSet }.sorted()

    val orderedIds = buildList {
      addAll(popularValid)
      addAll(restSorted)
    }

    val choices = orderedIds.map { id ->
      TimezoneChoice(
        zoneId = id,
        label = prettyCityName(id),
        offsetLabel = formatUtcOffset(id, nowMillis),
        isAuto = false,
      )
    }
    return listOf(autoChoice) + choices
  }

  private fun prettyCityName(zoneId: String): String {
    if (!zoneId.contains('/')) return zoneId
    val parts = zoneId.split('/')
    val city = parts.last().replace('_', ' ')
    val region = parts.first().replace('_', ' ')
    return "$city — $region"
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
  ): Map<com.example.data.model.DayBucket, String> =
    com.example.data.model.DayBucket.entries.associateWith { bucket ->
      dateForOffset(bucket.offsetDays, nowMillis, timezoneId)
    }

  fun resolveDayBucket(
    dateString: String,
    nowMillis: Long = System.currentTimeMillis(),
    timezoneId: String = TIMEZONE_ID,
  ): com.example.data.model.DayBucket? {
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
    val locale = when (language) {
      AppLanguage.AR -> Locale.forLanguageTag("ar-MA")
      AppLanguage.FR -> Locale.FRENCH
      AppLanguage.EN -> Locale.ENGLISH
    }
    val raw = SimpleDateFormat("EEEE", locale).apply {
      timeZone = tz
    }.format(parsed)
    return if (language == AppLanguage.FR && raw.isNotEmpty()) {
      raw.replaceFirstChar { it.titlecase(Locale.FRENCH) }
    } else {
      raw
    }
  }

  /**
   * Formats a match timestamp as "<Weekday> dd/MM - HH:mm" (e.g. "الأربعاء 23/12 - 21:00"),
   * respecting active language, selected timezone, and 12h/24h format.
   */
  fun formatFullDayDateTime(
    dateStr: String,
    kickoffEpochMillis: Long,
    kickoffTime24: String,
    language: AppLanguage,
    use24Hour: Boolean,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    val resolvedDate = if (kickoffEpochMillis > 0L) {
      formatEpochDate(kickoffEpochMillis, timezoneId)
    } else {
      dateStr.trim().take(10)
    }
    val dayName = formatWeekdayLabel(resolvedDate, language, timezoneId)
    val shortDate = formatShortDateLabel(resolvedDate, timezoneId)
    val timeText = if (kickoffEpochMillis > 0L) {
      formatEpochTime(kickoffEpochMillis, use24Hour, timezoneId)
    } else {
      formatTimeFrom24(kickoffTime24, use24Hour)
    }
    return "$dayName $shortDate - $timeText"
  }

  fun formatLastUpdated(
    epochMillis: Long?,
    language: AppLanguage,
    use24Hour: Boolean,
    timezoneId: String = TIMEZONE_ID,
  ): String {
    if (epochMillis == null || epochMillis <= 0L) {
      return when (language) {
        AppLanguage.AR -> "غير محدّث بعد"
        AppLanguage.FR -> "Pas encore synchronisé"
        AppLanguage.EN -> "Not synced yet"
      }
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
