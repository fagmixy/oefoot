package com.example.data.model

import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String) {
  AR("ar"),
  EN("en"),
  FR("fr");

  companion object {
    fun fromCode(code: String?): AppLanguage = when {
      code.equals("en", ignoreCase = true) -> EN
      code.equals("fr", ignoreCase = true) -> FR
      else -> AR
    }
  }
}

enum class TvTimezoneOption(
  val zoneId: String,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  AUTO("AUTO", "تحديد تلقائي (توقيت الجهاز)", "Auto (System Timezone)", "Auto (fuseau système)"),
  CASABLANCA("Africa/Casablanca", "الدار البيضاء (UTC+1)", "Casablanca (UTC+1)", "Casablanca (UTC+1)"),
  GMT("GMT", "GMT", "GMT", "GMT"),
  GMT_PLUS_1("GMT+1", "GMT+1", "GMT+1", "GMT+1"),
  GMT_MINUS_1("GMT-1", "GMT-1", "GMT-1", "GMT-1");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }

  companion object {
    fun fromId(id: String?): TvTimezoneOption =
      entries.firstOrNull { it.zoneId.equals(id?.trim(), ignoreCase = true) } ?: CASABLANCA
  }
}

enum class NetworkTransport {
  NONE,
  WIFI,
  ETHERNET,
  CELLULAR,
  OTHER,
}

data class NetworkStatus(
  val isConnected: Boolean = false,
  val transport: NetworkTransport = NetworkTransport.NONE,
)

enum class FontScalePreset(
  val code: String,
  val scale: Float,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  MEDIUM("medium", 1.0f, "متوسط", "Medium", "Moyen"),
  LARGE("large", 1.15f, "كبير", "Large", "Grand"),
  XLARGE("xlarge", 1.28f, "كبير جداً", "Extra Large", "Très grand");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }

  companion object {
    fun fromCode(code: String?): FontScalePreset =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: MEDIUM
  }
}

enum class LeagueCategory(
  val code: String,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  ALL("all", "الكل", "All", "Tout"),
  ARAB("arab", "عربية", "Arab", "Arabes"),
  EUROPE("europe", "أوروبا", "Europe", "Europe"),
  NATIONAL("national", "منتخبات", "National", "Sélections"),
  CUPS("cups", "كؤوس وسوبر", "Cups & Super", "Coupes & Super"),
  WORLD("world", "عالمية وأخرى", "World & Other", "Monde & Autres");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }
}

enum class FontColorPreset(
  val code: String,
  val colorHex: Long,
  val lightModeHex: Long,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  WHITE("white", 0xFFF8FAFC, 0xFF0F172A, "أبيض", "White", "Blanc"),
  YELLOW("yellow", 0xFFFDE047, 0xFF854D0E, "أصفر", "Yellow", "Jaune"),
  LIGHT_BLUE("light_blue", 0xFF7DD3FC, 0xFF0369A1, "أزرق فاتح", "Light Blue", "Bleu clair"),
  PINK("pink", 0xFFF9A8D4, 0xFFBE185D, "وردي", "Pink", "Rose"),
  RED("red", 0xFFFF6B7A, 0xFFB91C1C, "أحمر", "Red", "Rouge"),
  GREEN("green", 0xFF86EFAC, 0xFF15803D, "أخضر", "Green", "Vert"),
  BLUE("blue", 0xFF93C5FD, 0xFF1D4ED8, "أزرق", "Blue", "Bleu"),
  CYAN("cyan", 0xFF67E8F9, 0xFF0E7490, "سماوي", "Cyan", "Cyan"),
  PEACH("peach", 0xFFFDBA74, 0xFFC2410C, "مشمشي", "Peach", "Pêche"),
  LAVENDER("lavender", 0xFFD8B4FE, 0xFF6D28D9, "بنفسجي فاتح", "Lavender", "Lavande");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }

  companion object {
    fun fromCode(code: String?): FontColorPreset =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: WHITE
  }
}

enum class BorderColorPreset(
  val code: String,
  val colorHex: Long,
  val lightModeHex: Long,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  LIGHT_RED("light_red", 0xFFFF5C6C, 0xFFC8102E, "أحمر فاتح", "Light Red", "Rouge clair"),
  WHITE("white", 0xFFF8FAFC, 0xFF334155, "أبيض", "White", "Blanc"),
  YELLOW("yellow", 0xFFFACC15, 0xFFA16207, "أصفر", "Yellow", "Jaune"),
  LIGHT_BLUE("light_blue", 0xFF38BDF8, 0xFF0284C7, "أزرق فاتح", "Light Blue", "Bleu clair"),
  PINK("pink", 0xFFF472B6, 0xFFDB2777, "وردي", "Pink", "Rose"),
  RED("red", 0xFFEF4444, 0xFFB91C1C, "أحمر", "Red", "Rouge"),
  GREEN("green", 0xFF4ADE80, 0xFF16A34A, "أخضر", "Green", "Vert"),
  BLUE("blue", 0xFF60A5FA, 0xFF2563EB, "أزرق", "Blue", "Bleu"),
  CYAN("cyan", 0xFF22D3EE, 0xFF0891B2, "سماوي", "Cyan", "Cyan"),
  AMBER("amber", 0xFFFBBF24, 0xFFD97706, "كهرماني", "Amber", "Ambre"),
  SOFT_VIOLET("soft_violet", 0xFFC084FC, 0xFF7C3AED, "بنفسجي فاتح", "Soft Violet", "Violet doux");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }

  companion object {
    fun fromCode(code: String?): BorderColorPreset =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: LIGHT_RED
  }
}

enum class BackgroundColorPreset(
  val code: String,
  val backgroundHex: Long,
  val surfaceHex: Long,
  val surfaceVariantHex: Long,
  val surfaceElevatedHex: Long,
  val borderHex: Long,
  val kickoffPillHex: Long,
  val isLightBackground: Boolean,
  val labelAr: String,
  val labelEn: String,
) {
  DEEP_BLACK(
    code = "deep_black",
    backgroundHex = 0xFF0A0B0E,
    surfaceHex = 0xFF14171F,
    surfaceVariantHex = 0xFF1C202B,
    surfaceElevatedHex = 0xFF232836,
    borderHex = 0xFF2F3647,
    kickoffPillHex = 0xFF252A36,
    isLightBackground = false,
    labelAr = "أسود داكن",
    labelEn = "Deep Black",
  ),
  DARK_GRAY(
    code = "dark_gray",
    backgroundHex = 0xFF1E2229,
    surfaceHex = 0xFF282D36,
    surfaceVariantHex = 0xFF323844,
    surfaceElevatedHex = 0xFF3A414F,
    borderHex = 0xFF4B5466,
    kickoffPillHex = 0xFF3B4252,
    isLightBackground = false,
    labelAr = "رمادي داكن",
    labelEn = "Dark Gray",
  ),
  MIDNIGHT_NAVY(
    code = "midnight_navy",
    backgroundHex = 0xFF0B1528,
    surfaceHex = 0xFF13223D,
    surfaceVariantHex = 0xFF1B2E52,
    surfaceElevatedHex = 0xFF223A66,
    borderHex = 0xFF324D80,
    kickoffPillHex = 0xFF1D3557,
    isLightBackground = false,
    labelAr = "كحلي ليلي",
    labelEn = "Midnight Navy",
  ),
  DARK_RED(
    code = "dark_red",
    backgroundHex = 0xFF1E0A0F,
    surfaceHex = 0xFF2D1118,
    surfaceVariantHex = 0xFF3B1720,
    surfaceElevatedHex = 0xFF4A1D29,
    borderHex = 0xFF662A39,
    kickoffPillHex = 0xFF4F1D28,
    isLightBackground = false,
    labelAr = "أحمر داكن",
    labelEn = "Dark Red",
  ),
  OCEAN_BLUE(
    code = "ocean_blue",
    backgroundHex = 0xFF0B2545,
    surfaceHex = 0xFF13345C,
    surfaceVariantHex = 0xFF1C4373,
    surfaceElevatedHex = 0xFF25528A,
    borderHex = 0xFF3869A6,
    kickoffPillHex = 0xFF1F4C80,
    isLightBackground = false,
    labelAr = "أزرق",
    labelEn = "Blue",
  ),
  EMERALD_NIGHT(
    code = "emerald_night",
    backgroundHex = 0xFF091E19,
    surfaceHex = 0xFF112E27,
    surfaceVariantHex = 0xFF183D34,
    surfaceElevatedHex = 0xFF204D42,
    borderHex = 0xFF2E6658,
    kickoffPillHex = 0xFF1E4C40,
    isLightBackground = false,
    labelAr = "أخضر داكن",
    labelEn = "Dark Green",
  ),
  ROYAL_PURPLE(
    code = "royal_purple",
    backgroundHex = 0xFF1A102B,
    surfaceHex = 0xFF26183E,
    surfaceVariantHex = 0xFF332152,
    surfaceElevatedHex = 0xFF402A66,
    borderHex = 0xFF573B85,
    kickoffPillHex = 0xFF3C265E,
    isLightBackground = false,
    labelAr = "بنفسجي ليلي",
    labelEn = "Night Purple",
  ),
  CLEAN_LIGHT(
    code = "clean_light",
    backgroundHex = 0xFFF4F6FA,
    surfaceHex = 0xFFFFFFFF,
    surfaceVariantHex = 0xFFE8ECF4,
    surfaceElevatedHex = 0xFFDCE3EE,
    borderHex = 0xFFC5CEDE,
    kickoffPillHex = 0xFF1E293B,
    isLightBackground = true,
    labelAr = "أبيض فاتح",
    labelEn = "Soft White",
  ),
  SOFT_GRAY(
    code = "soft_gray",
    backgroundHex = 0xFFE2E6EC,
    surfaceHex = 0xFFF0F2F6,
    surfaceVariantHex = 0xFFD5DBE4,
    surfaceElevatedHex = 0xFFC8D0DC,
    borderHex = 0xFFAAB4C4,
    kickoffPillHex = 0xFF334155,
    isLightBackground = true,
    labelAr = "رمادي فاتح",
    labelEn = "Light Gray",
  ),
  WARM_SAND(
    code = "warm_sand",
    backgroundHex = 0xFFF5EFE4,
    surfaceHex = 0xFFFFFCF5,
    surfaceVariantHex = 0xFFEAE1D0,
    surfaceElevatedHex = 0xFFDDD2BE,
    borderHex = 0xFFC2B59D,
    kickoffPillHex = 0xFF44403C,
    isLightBackground = true,
    labelAr = "بيج دافئ",
    labelEn = "Warm Sand",
  );

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.EN -> labelEn
    AppLanguage.FR -> when (this) {
      DEEP_BLACK -> "Noir profond"
      DARK_GRAY -> "Gris foncé"
      MIDNIGHT_NAVY -> "Bleu nuit"
      DARK_RED -> "Rouge foncé"
      OCEAN_BLUE -> "Bleu"
      EMERALD_NIGHT -> "Vert foncé"
      ROYAL_PURPLE -> "Violet nuit"
      CLEAN_LIGHT -> "Blanc doux"
      SOFT_GRAY -> "Gris clair"
      WARM_SAND -> "Sable chaud"
    }
  }

  companion object {
    fun fromCode(code: String?): BackgroundColorPreset =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: DEEP_BLACK
  }
}

enum class UiLayoutMode(
  val code: String,
  val labelAr: String,
  val labelEn: String,
  val labelFr: String,
) {
  AUTO("auto", "تلقائي (حسب الجهاز)", "Auto (Device)", "Auto (Appareil)"),
  TV("tv", "تصميم التلفاز", "TV Layout", "Mode TV"),
  PHONE("phone", "تصميم الهاتف", "Phone Layout", "Mode Téléphone");

  fun displayLabel(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> labelAr
    AppLanguage.FR -> labelFr
    AppLanguage.EN -> labelEn
  }

  /**
   * Resolves AUTO to TV on Android TV / Leanback devices and to PHONE on phones/tablets.
   * Manual TV / PHONE selections are honored directly.
   */
  fun resolveForDevice(isTvDevice: Boolean): UiLayoutMode = when (this) {
    AUTO -> if (isTvDevice) TV else PHONE
    TV -> TV
    PHONE -> PHONE
  }

  companion object {
    fun fromCode(code: String?): UiLayoutMode =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: AUTO
  }
}

data class DataSourceConfig(
  val id: String,
  val displayName: String,
  val url: String,
  val priority: Int,
  val enabled: Boolean = true,
) {
  companion object {
    val DEFAULT_SOURCES: List<DataSourceConfig> = listOf(
      DataSourceConfig("btolat", "Btolat", "https://www.btolat.com/", 1, true),
      DataSourceConfig("jdwal", "Jdwal", "https://jdwal.co/", 2, true),
      DataSourceConfig("jdwel", "Jdwel", "https://jdwel.com/", 3, true),
      DataSourceConfig("elbotola", "ElBotola", "https://m.elbotola.com/", 4, true),
      DataSourceConfig("scores365", "365Scores", "https://www.365scores.com/", 5, true),
      DataSourceConfig("kooora", "Kooora", "https://www.kooora.com/", 6, true),
      DataSourceConfig("jadwallive", "JadwalLive", "https://jadwallive.com/", 7, true),
      DataSourceConfig("filgoal", "Filgoal", "https://www.filgoal.com", 8, true),
      DataSourceConfig("liveonsat", "LiveOnSat", "https://m.liveonsat.com", 9, true),
      DataSourceConfig("livescore", "LiveScore", "https://www.livescore.com", 10, true),
    )

    fun normalize(items: List<DataSourceConfig>): List<DataSourceConfig> {
      val defaultsById = DEFAULT_SOURCES.associateBy { it.id }
      val seen = mutableSetOf<String>()
      val ordered = mutableListOf<DataSourceConfig>()
      for (item in items.sortedBy { it.priority }) {
        val base = defaultsById[item.id] ?: continue
        if (seen.add(base.id)) {
          ordered.add(base.copy(enabled = item.enabled))
        }
      }
      for (base in DEFAULT_SOURCES) {
        if (seen.add(base.id)) {
          ordered.add(base)
        }
      }
      return ordered.mapIndexed { idx, src -> src.copy(priority = idx + 1) }
    }
  }
}

enum class MatchStatus(val sortOrder: Int) {
  LIVE(0),
  UPCOMING(1),
  FINISHED(2);

  companion object {
    fun fromRaw(raw: String?): MatchStatus =
      when (raw?.trim()?.uppercase()) {
        "LIVE", "IN_PLAY", "HT", "1H", "2H", "ET", "PEN", "BREAK" -> LIVE
        "FINISHED", "FT", "AET", "PEN_FT", "ENDED" -> FINISHED
        else -> UPCOMING
      }
  }
}

/**
 * Full 8-day rolling window in the selected timezone:
 * Yesterday (-1), Today (0), and the next 6 days (+1 .. +6),
 * ensuring Sunday and every weekday are always reachable.
 */
enum class DayBucket(val offsetDays: Int) {
  YESTERDAY(-1),
  TODAY(0),
  DAY_PLUS_1(1),
  DAY_PLUS_2(2),
  DAY_PLUS_3(3),
  DAY_PLUS_4(4),
  DAY_PLUS_5(5),
  DAY_PLUS_6(6),
}

enum class MatchesFilter {
  ALL,
  LIVE_ONLY,
}

data class LeagueEntry(
  val leagueKey: String,
  val priorityOrder: Int,
  val nameAr: String,
  val nameEn: String,
  val shortCode: String,
  val region: String,
  val countryCode: String,
  val aliases: List<String>,
  val competitionIds: Set<String> = emptySet(),
  val defaultLogoUrl: String? = null,
  val category: LeagueCategory = LeagueCategory.EUROPE,
  val expectedCountryName: String? = null,
  val hasStandings: Boolean = false,
) {
  /** Leagues with priorityOrder >= 25 only appear in Match day lists when they have active matches. */
  val hideWhenEmpty: Boolean get() = priorityOrder >= 25

  fun displayName(language: AppLanguage): String = if (language == AppLanguage.AR) nameAr else nameEn
}

/**
 * Projects a user-defined list of league keys onto the verified catalog, assigning
 * sequential priorityOrder values (1..N) so Leagues, Live, and all 8 match days
 * strictly follow the user's custom ordering.
 */
fun applyCustomLeagueOrder(
  baseLeagues: List<LeagueEntry>,
  customOrder: List<String>,
): List<LeagueEntry> {
  if (customOrder.isEmpty()) return baseLeagues
  val byKey = baseLeagues.associateBy { it.leagueKey }
  val seen = mutableSetOf<String>()
  val ordered = mutableListOf<LeagueEntry>()
  for (key in customOrder) {
    val entry = byKey[key] ?: continue
    if (seen.add(key)) {
      ordered.add(entry)
    }
  }
  for (entry in baseLeagues.sortedBy { it.priorityOrder }) {
    if (seen.add(entry.leagueKey)) {
      ordered.add(entry)
    }
  }
  return ordered.mapIndexed { idx, entry -> entry.copy(priorityOrder = idx + 1) }
}

@JsonClass(generateAdapter = true)
data class FixtureSourceSnapshotDto(
  val homeTeamAr: String? = null,
  val homeTeamEn: String? = null,
  val awayTeamAr: String? = null,
  val awayTeamEn: String? = null,
  val homeLogoUrl: String? = null,
  val awayLogoUrl: String? = null,
  val leagueLogoUrl: String? = null,
  val countryFlagUrl: String? = null,
  val homeScore: Int? = null,
  val awayScore: Int? = null,
  val kickoffTime: String? = null,
  val status: String? = null,
  val minute: String? = null,
)

/**
 * Clean match payload DTO. Strictly excludes broadcast channels, commentators,
 * ads, and donation links. Optional source metadata powers local priority ordering
 * and ON/OFF source toggling in Settings.
 */
@JsonClass(generateAdapter = true)
data class FixtureDto(
  val id: String,
  val leagueKey: String,
  val leagueName: String? = null,
  val leagueLogoUrl: String? = null,
  val countryCode: String? = null,
  val countryFlagUrl: String? = null,
  val homeTeamAr: String,
  val homeTeamEn: String,
  val homeLogoUrl: String? = null,
  val awayTeamAr: String,
  val awayTeamEn: String,
  val awayLogoUrl: String? = null,
  val homeScore: Int? = null,
  val awayScore: Int? = null,
  val kickoffTime: String? = null,
  val kickoffEpochMillis: Long? = null,
  val date: String,
  val dayOffset: Int? = null,
  val status: String,
  val minute: String? = null,
  val sourceIds: List<String>? = null,
  val sourceSnapshots: Map<String, FixtureSourceSnapshotDto>? = null,
)

@JsonClass(generateAdapter = true)
data class FixturesPayloadDto(
  val version: Int = 3,
  val timezone: String = "Africa/Casablanca",
  val updatedAtEpochMillis: Long = 0L,
  val matches: List<FixtureDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StandingRowDto(
  val rank: Int,
  val teamAr: String,
  val teamEn: String,
  val teamLogoUrl: String? = null,
  val played: Int = 0,
  val won: Int = 0,
  val drawn: Int = 0,
  val lost: Int = 0,
  val goalsFor: Int = 0,
  val goalsAgainst: Int = 0,
  val goalDiff: Int = 0,
  val points: Int = 0,
  val form: String? = null,
  val groupName: String? = null,
)

@JsonClass(generateAdapter = true)
data class LeagueStandingsDto(
  val leagueKey: String,
  val season: String = "2026/2027",
  val leagueLogoUrl: String? = null,
  val rows: List<StandingRowDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StandingsPayloadDto(
  val version: Int = 1,
  val timezone: String = "Africa/Casablanca",
  val updatedAtEpochMillis: Long = 0L,
  val leagues: List<LeagueStandingsDto> = emptyList(),
)

data class StandingRow(
  val rank: Int,
  val teamAr: String,
  val teamEn: String,
  val teamLogoUrl: String?,
  val played: Int,
  val won: Int,
  val drawn: Int,
  val lost: Int,
  val goalsFor: Int,
  val goalsAgainst: Int,
  val goalDiff: Int,
  val points: Int,
  val form: String?,
  val groupName: String? = null,
) {
  fun teamName(language: AppLanguage): String =
    if (language == AppLanguage.AR) teamAr.ifBlank { teamEn } else teamEn.ifBlank { teamAr }
}

data class LeagueStandings(
  val leagueKey: String,
  val season: String,
  val leagueLogoUrl: String?,
  val rows: List<StandingRow>,
)

data class MatchItem(
  val id: String,
  val leagueKey: String,
  val priorityOrder: Int,
  val leagueLogoUrl: String?,
  val countryCode: String?,
  val countryFlagUrl: String?,
  val homeTeamAr: String,
  val homeTeamEn: String,
  val homeLogoUrl: String?,
  val awayTeamAr: String,
  val awayTeamEn: String,
  val awayLogoUrl: String?,
  val homeScore: Int?,
  val awayScore: Int?,
  val kickoffTime24: String,
  val kickoffEpochMillis: Long,
  val localDateCasablanca: String,
  val status: MatchStatus,
  val minute: String?,
  val sourceIds: List<String> = emptyList(),
  val sourceSnapshots: Map<String, FixtureSourceSnapshotDto> = emptyMap(),
) {
  /** Always prefer full team name in active language; fall back to the other language if blank. */
  fun homeName(language: AppLanguage): String =
    if (language == AppLanguage.AR) homeTeamAr.ifBlank { homeTeamEn } else homeTeamEn.ifBlank { homeTeamAr }

  fun awayName(language: AppLanguage): String =
    if (language == AppLanguage.AR) awayTeamAr.ifBlank { awayTeamEn } else awayTeamEn.ifBlank { awayTeamAr }

  fun resolvedFlagUrl(defaultCountryCode: String): String? {
    if (!countryFlagUrl.isNullOrBlank()) return countryFlagUrl
    val code = (countryCode ?: defaultCountryCode).trim().lowercase()
    return if (code.length == 2 && code.all { it in 'a'..'z' }) {
      "https://flagcdn.com/w80/$code.png"
    } else {
      null
    }
  }

  /**
   * Resolves match fields dynamically according to the user's enabled data sources
   * and priority order (1..10). Source #1 wins on conflicts; remaining enabled sources
   * fill any missing crest, flag, score, minute, or team name fields.
   */
  fun resolveForSources(orderedSources: List<DataSourceConfig>): MatchItem? {
    val enabledOrdered = orderedSources.filter { it.enabled }.sortedBy { it.priority }
    if (sourceIds.isEmpty() && sourceSnapshots.isEmpty()) return this
    if (enabledOrdered.isEmpty()) return null

    val contributingIds = (sourceIds + sourceSnapshots.keys).toSet()
    val matchedEnabled = enabledOrdered.filter { it.id in contributingIds }
    if (matchedEnabled.isEmpty()) return null

    if (sourceSnapshots.isEmpty()) return this

    val orderedSnaps = matchedEnabled.mapNotNull { sourceSnapshots[it.id] }
    if (orderedSnaps.isEmpty()) return this

    fun pickStr(primary: String?, getter: (FixtureSourceSnapshotDto) -> String?): String? =
      orderedSnaps.firstNotNullOfOrNull { s -> getter(s)?.takeIf { it.isNotBlank() } } ?: primary

    fun pickInt(primary: Int?, getter: (FixtureSourceSnapshotDto) -> Int?): Int? =
      orderedSnaps.firstNotNullOfOrNull { s -> getter(s) } ?: primary

    val statusRaw = pickStr(status.name) { it.status }
    val resolvedStatus = MatchStatus.fromRaw(statusRaw)

    return copy(
      homeTeamAr = pickStr(homeTeamAr) { it.homeTeamAr }.orEmpty(),
      homeTeamEn = pickStr(homeTeamEn) { it.homeTeamEn }.orEmpty(),
      awayTeamAr = pickStr(awayTeamAr) { it.awayTeamAr }.orEmpty(),
      awayTeamEn = pickStr(awayTeamEn) { it.awayTeamEn }.orEmpty(),
      homeLogoUrl = pickStr(homeLogoUrl) { it.homeLogoUrl },
      awayLogoUrl = pickStr(awayLogoUrl) { it.awayLogoUrl },
      leagueLogoUrl = pickStr(leagueLogoUrl) { it.leagueLogoUrl },
      countryFlagUrl = pickStr(countryFlagUrl) { it.countryFlagUrl },
      homeScore = pickInt(homeScore) { it.homeScore },
      awayScore = pickInt(awayScore) { it.awayScore },
      kickoffTime24 = pickStr(kickoffTime24) { it.kickoffTime } ?: kickoffTime24,
      status = resolvedStatus,
      minute = if (resolvedStatus == MatchStatus.LIVE) pickStr(minute) { it.minute } else null,
    )
  }

  /**
   * Automatically downgrades any LIVE match whose kickoff was more than 165 minutes ago
   * to FINISHED so completed games never linger inside the Live tab.
   */
  fun withStaleLiveExpired(nowMillis: Long = System.currentTimeMillis()): MatchItem {
    if (status == MatchStatus.LIVE && kickoffEpochMillis > 0L && (nowMillis - kickoffEpochMillis) > STALE_LIVE_MAX_MS) {
      return copy(status = MatchStatus.FINISHED, minute = null)
    }
    return this
  }

  companion object {
    const val STALE_LIVE_MAX_MS: Long = 165L * 60L * 1000L
  }
}

data class LeagueMatchGroup(
  val league: LeagueEntry,
  val matches: List<MatchItem>,
)

enum class FeedSource {
  REMOTE,
  CACHE,
  BUNDLED_SAMPLE,
}

data class TvSettings(
  val language: AppLanguage = AppLanguage.AR,
  val isDarkMode: Boolean = true,
  val use24HourFormat: Boolean = true,
  val timezoneId: String = "Africa/Casablanca",
  val fontScalePreset: FontScalePreset = FontScalePreset.MEDIUM,
  val fontSizePercent: Int = DEFAULT_FONT_SIZE_PERCENT,
  val fontColorPreset: FontColorPreset = FontColorPreset.WHITE,
  val borderColorPreset: BorderColorPreset = BorderColorPreset.LIGHT_RED,
  val backgroundColorPreset: BackgroundColorPreset = BackgroundColorPreset.DEEP_BLACK,
  val layoutMode: UiLayoutMode = UiLayoutMode.AUTO,
  val customLeagueOrder: List<String> = emptyList(),
  val sourceConfigs: List<DataSourceConfig> = DataSourceConfig.DEFAULT_SOURCES,
  val fixturesUrl: String = DEFAULT_FIXTURES_URL,
  val standingsUrl: String = DEFAULT_STANDINGS_URL,
) {
  val effectiveFontScale: Float
    get() = fontScaleFromPercent(fontSizePercent)

  companion object {
    const val AUTO_TIMEZONE_ID = "AUTO"
    const val DEFAULT_FONT_SIZE_PERCENT = 34
    const val DEFAULT_FIXTURES_URL =
      "https://raw.githubusercontent.com/fagmixy/oefoot/main/fixtures.json"
    const val DEFAULT_STANDINGS_URL =
      "https://raw.githubusercontent.com/fagmixy/oefoot/main/standings.json"

    /**
     * Maps slider value 1..100 comfortably to font scale 0.70..1.60:
     * 1% -> 0.70x, 34% -> 1.00x (default), 100% -> 1.60x.
     */
    fun fontScaleFromPercent(percent: Int): Float =
      0.70f + ((percent.coerceIn(1, 100) - 1) / 99f) * 0.90f
  }
}

enum class SignatureStatus {
  MATCH,
  MISMATCH,
  UNKNOWN,
}

sealed interface UpdateState {
  data object Idle : UpdateState
  data object Checking : UpdateState
  data class UpToDate(val currentVersion: String) : UpdateState
  data class UpdateAvailable(
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
    val installedFingerprint: String? = null,
    val expectedFingerprint: String? = null,
    val signatureStatus: SignatureStatus = SignatureStatus.UNKNOWN,
  ) : UpdateState
  data class Downloading(
    val latestVersion: String,
    val progressPercent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : UpdateState
  data class ReadyToInstall(
    val latestVersion: String,
    val apkPath: String,
    val archiveVersionName: String,
    val archiveVersionCode: Long,
    val fileSizeBytes: Long,
  ) : UpdateState
  data class PermissionRequired(
    val latestVersion: String,
    val apkPath: String,
  ) : UpdateState
  data class Error(
    val message: String,
    val isSignatureMismatch: Boolean = false,
    val isPackageMismatch: Boolean = false,
    val installedFingerprint: String? = null,
    val archiveFingerprint: String? = null,
    val installedPackageName: String? = null,
    val archivePackageName: String? = null,
  ) : UpdateState
}
