package com.example.data.model

import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String) {
  AR("ar"),
  EN("en");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      if (code.equals("en", ignoreCase = true)) EN else AR
  }
}

enum class MatchStatus(val sortOrder: Int) {
  LIVE(0),
  UPCOMING(1),
  FINISHED(2);

  companion object {
    fun fromRaw(raw: String?): MatchStatus =
      when (raw?.trim()?.uppercase()) {
        "LIVE", "IN_PLAY", "HT", "1H", "2H", "ET", "PEN" -> LIVE
        "FINISHED", "FT", "AET", "PEN_FT", "ENDED" -> FINISHED
        else -> UPCOMING
      }
  }
}

enum class DayBucket(val offsetDays: Int) {
  YESTERDAY(-1),
  TODAY(0),
  TOMORROW(1),
  DAY_AFTER(2),
}

enum class MatchesFilter {
  ALL,
  LIVE_ONLY,
  FAVORITES_ONLY,
}

data class LeagueEntry(
  val leagueKey: String,
  val priorityOrder: Int,
  val nameAr: String,
  val nameEn: String,
  val shortCode: String,
  val region: String,
  val aliases: List<String>,
) {
  fun displayName(language: AppLanguage): String = if (language == AppLanguage.AR) nameAr else nameEn
}

/**
 * Clean match payload DTO. Strictly excludes broadcast channels, commentators,
 * ads, donation links, and third-party source identifiers.
 */
@JsonClass(generateAdapter = true)
data class FixtureDto(
  val id: String,
  val leagueKey: String,
  val leagueName: String? = null,
  val homeTeamAr: String,
  val homeTeamEn: String,
  val awayTeamAr: String,
  val awayTeamEn: String,
  val homeScore: Int? = null,
  val awayScore: Int? = null,
  val kickoffTime: String? = null,
  val kickoffEpochMillis: Long? = null,
  val date: String,
  val dayOffset: Int? = null,
  val status: String,
  val minute: String? = null,
)

@JsonClass(generateAdapter = true)
data class FixturesPayloadDto(
  val version: Int = 1,
  val timezone: String = "Africa/Casablanca",
  val updatedAtEpochMillis: Long = 0L,
  val matches: List<FixtureDto> = emptyList(),
)

data class MatchItem(
  val id: String,
  val leagueKey: String,
  val priorityOrder: Int,
  val homeTeamAr: String,
  val homeTeamEn: String,
  val awayTeamAr: String,
  val awayTeamEn: String,
  val homeScore: Int?,
  val awayScore: Int?,
  val kickoffTime24: String,
  val kickoffEpochMillis: Long,
  val localDateCasablanca: String,
  val status: MatchStatus,
  val minute: String?,
) {
  fun homeName(language: AppLanguage): String =
    if (language == AppLanguage.AR) homeTeamAr else homeTeamEn

  fun awayName(language: AppLanguage): String =
    if (language == AppLanguage.AR) awayTeamAr else awayTeamEn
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
  val fixturesUrl: String = DEFAULT_FIXTURES_URL,
  val favoriteMatchIds: Set<String> = emptySet(),
) {
  companion object {
    const val DEFAULT_FIXTURES_URL =
      "https://raw.githubusercontent.com/fagmixy/OELive/main/fixtures.json"
  }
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
  ) : UpdateState
}
