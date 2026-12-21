package com.example.data.remote

import android.content.Context
import com.example.data.LeagueCatalog
import com.example.data.model.FixtureDto
import com.example.data.model.FixtureSourceSnapshotDto
import com.example.data.model.FixturesPayloadDto
import com.example.data.model.LeagueStandings
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.StandingRow
import com.example.data.model.StandingsPayloadDto
import com.example.data.time.CasablancaTime
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Fetches clean fixtures.json and standings.json from GitHub (with bundled asset fallbacks),
 * enforcing the 46-league catalog, strict Premier League club cross-check,
 * and the 8-day rolling window (-1..+6) anchored in Africa/Casablanca.
 */
class FixturesProvider(
  private val context: Context,
  private val client: OkHttpClient = defaultHttpClient(),
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val payloadAdapter = moshi.adapter(FixturesPayloadDto::class.java)
  private val standingsAdapter = moshi.adapter(StandingsPayloadDto::class.java)

  suspend fun fetchRemote(url: String): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val body = fetchHttpsText(url)
    parseAndSanitize(body, allowRelativeOffsetFallback = false)
  }

  suspend fun loadBundledFallback(): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val json = context.assets.open("fixtures.json").bufferedReader().use { it.readText() }
    parseAndSanitize(json, allowRelativeOffsetFallback = true)
  }

  suspend fun fetchRemoteStandings(url: String): Triple<List<LeagueStandings>, Long, String> =
    withContext(Dispatchers.IO) {
      val body = fetchHttpsText(url)
      val (leagues, updatedAt) = parseStandings(body)
      Triple(leagues, updatedAt, body)
    }

  suspend fun loadBundledStandingsFallback(): Triple<List<LeagueStandings>, Long, String> =
    withContext(Dispatchers.IO) {
      val json = context.assets.open("standings.json").bufferedReader().use { it.readText() }
      val (leagues, updatedAt) = parseStandings(json)
      Triple(leagues, updatedAt, json)
    }

  private fun fetchHttpsText(url: String): String {
    val cleanUrl = url.trim()
    if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
      throw IllegalArgumentException("HTTPS URL is required")
    }
    val request = Request.Builder()
      .url(cleanUrl)
      .header("Accept", "application/json")
      .header("User-Agent", "OELive-AndroidTV/1.2")
      .build()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IOException("HTTP ${response.code}")
      }
      return response.body?.string() ?: throw IOException("Empty response")
    }
  }

  internal fun parseAndSanitize(
    rawJson: String,
    allowRelativeOffsetFallback: Boolean,
  ): Pair<List<MatchItem>, Long> {
    val payload = payloadAdapter.fromJson(rawJson) ?: throw IOException("Invalid fixtures JSON")
    val nowMillis = System.currentTimeMillis()
    val validMatches = payload.matches.mapNotNull { dto ->
      sanitizeFixture(dto, nowMillis, allowRelativeOffsetFallback)
    }
    val updatedAt = if (payload.updatedAtEpochMillis > 0L) payload.updatedAtEpochMillis else nowMillis
    return validMatches to updatedAt
  }

  internal fun parseStandings(rawJson: String): Pair<List<LeagueStandings>, Long> {
    val payload = standingsAdapter.fromJson(rawJson) ?: throw IOException("Invalid standings JSON")
    val leagues = payload.leagues.mapNotNull { dto ->
      val entry = LeagueCatalog.findByKey(dto.leagueKey) ?: return@mapNotNull null
      val rows = dto.rows
        .filter { it.rank > 0 }
        .sortedBy { it.rank }
        .map { row ->
          StandingRow(
            rank = row.rank,
            teamAr = stripForbiddenTokens(row.teamAr).orEmpty(),
            teamEn = stripForbiddenTokens(row.teamEn).orEmpty(),
            teamLogoUrl = sanitizeHttpsUrl(row.teamLogoUrl),
            played = row.played.coerceAtLeast(0),
            won = row.won.coerceAtLeast(0),
            drawn = row.drawn.coerceAtLeast(0),
            lost = row.lost.coerceAtLeast(0),
            goalsFor = row.goalsFor.coerceAtLeast(0),
            goalsAgainst = row.goalsAgainst.coerceAtLeast(0),
            goalDiff = row.goalDiff,
            points = row.points.coerceAtLeast(0),
            form = row.form?.trim()?.uppercase()?.take(5)?.takeIf { it.isNotBlank() },
          )
        }
      if (rows.isEmpty()) return@mapNotNull null
      LeagueStandings(
        leagueKey = entry.leagueKey,
        season = dto.season.ifBlank { "2026/2027" },
        leagueLogoUrl = sanitizeHttpsUrl(dto.leagueLogoUrl),
        rows = rows,
      )
    }.sortedBy { LeagueCatalog.findByKey(it.leagueKey)?.priorityOrder ?: 999 }
    val updatedAt = if (payload.updatedAtEpochMillis > 0L) payload.updatedAtEpochMillis else System.currentTimeMillis()
    return leagues to updatedAt
  }

  private fun sanitizeFixture(
    dto: FixtureDto,
    nowMillis: Long,
    allowRelativeOffsetFallback: Boolean,
  ): MatchItem? {
    val compId = extract365CompetitionId(dto.leagueLogoUrl)
    val league = LeagueCatalog.resolve(dto.leagueKey, dto.leagueName, competitionId = compId) ?: return null

    val homeAr = stripForbiddenTokens(dto.homeTeamAr).orEmpty()
    val homeEn = stripForbiddenTokens(dto.homeTeamEn).orEmpty()
    val awayAr = stripForbiddenTokens(dto.awayTeamAr).orEmpty()
    val awayEn = stripForbiddenTokens(dto.awayTeamEn).orEmpty()

    if (!LeagueCatalog.isValidMatchForLeague(
        leagueKey = league.leagueKey,
        homeTeamAr = homeAr,
        homeTeamEn = homeEn,
        awayTeamAr = awayAr,
        awayTeamEn = awayEn,
        leagueLogoUrl = dto.leagueLogoUrl,
      )
    ) {
      return null
    }

    val resolvedDate = when {
      allowRelativeOffsetFallback && dto.dayOffset != null && dto.dayOffset in -1..6 ->
        CasablancaTime.dateForOffset(dto.dayOffset, nowMillis, CasablancaTime.TIMEZONE_ID)
      else -> dto.date.trim().take(10)
    }
    // Strict 8-day rolling window check in Africa/Casablanca (-1..+6)
    CasablancaTime.resolveDayBucket(resolvedDate, nowMillis, CasablancaTime.TIMEZONE_ID) ?: return null

    val kickoff24 = dto.kickoffTime?.trim()?.take(5)?.takeIf { TIME_24_REGEX.matches(it) }
      ?: dto.kickoffEpochMillis?.let { CasablancaTime.formatEpochTime(it, use24Hour = true, CasablancaTime.TIMEZONE_ID) }
      ?: "20:00"

    val epochMillis = dto.kickoffEpochMillis?.takeIf { it > 0L && !allowRelativeOffsetFallback }
      ?: CasablancaTime.parseKickoffEpoch(resolvedDate, kickoff24, CasablancaTime.TIMEZONE_ID)

    val status = MatchStatus.fromRaw(dto.status)
    val cleanMinute = if (status == MatchStatus.LIVE) {
      stripForbiddenTokens(dto.minute)?.takeIf { it.isNotBlank() }
    } else {
      null
    }

    val cleanSnaps = dto.sourceSnapshots.orEmpty().mapValues { (_, snap) ->
      FixtureSourceSnapshotDto(
        homeTeamAr = stripForbiddenTokens(snap.homeTeamAr),
        homeTeamEn = stripForbiddenTokens(snap.homeTeamEn),
        awayTeamAr = stripForbiddenTokens(snap.awayTeamAr),
        awayTeamEn = stripForbiddenTokens(snap.awayTeamEn),
        homeLogoUrl = sanitizeHttpsUrl(snap.homeLogoUrl),
        awayLogoUrl = sanitizeHttpsUrl(snap.awayLogoUrl),
        leagueLogoUrl = sanitizeHttpsUrl(snap.leagueLogoUrl),
        countryFlagUrl = sanitizeHttpsUrl(snap.countryFlagUrl),
        homeScore = snap.homeScore,
        awayScore = snap.awayScore,
        kickoffTime = snap.kickoffTime?.trim()?.take(5)?.takeIf { TIME_24_REGEX.matches(it) },
        status = snap.status,
        minute = stripForbiddenTokens(snap.minute),
      )
    }

    val cleanSourceIds = dto.sourceIds.orEmpty()
      .map { it.trim().lowercase() }
      .filter { it.isNotBlank() }
      .distinct()

    return MatchItem(
      id = dto.id.trim(),
      leagueKey = league.leagueKey,
      priorityOrder = league.priorityOrder,
      leagueLogoUrl = sanitizeHttpsUrl(dto.leagueLogoUrl),
      countryCode = dto.countryCode?.trim()?.uppercase()?.takeIf { it.length in 2..3 } ?: league.countryCode,
      countryFlagUrl = sanitizeHttpsUrl(dto.countryFlagUrl),
      homeTeamAr = homeAr,
      homeTeamEn = homeEn,
      homeLogoUrl = sanitizeHttpsUrl(dto.homeLogoUrl),
      awayTeamAr = awayAr,
      awayTeamEn = awayEn,
      awayLogoUrl = sanitizeHttpsUrl(dto.awayLogoUrl),
      homeScore = dto.homeScore,
      awayScore = dto.awayScore,
      kickoffTime24 = kickoff24,
      kickoffEpochMillis = epochMillis,
      localDateCasablanca = resolvedDate,
      status = status,
      minute = cleanMinute,
      sourceIds = cleanSourceIds,
      sourceSnapshots = cleanSnaps,
    )
  }

  private fun extract365CompetitionId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return Regex("/Competitions/(\\d+)").find(url)?.groupValues?.getOrNull(1)
  }

  private fun sanitizeHttpsUrl(url: String?): String? {
    val clean = url?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) } ?: return null
    return if (BANNED_IMAGE_HOST_REGEX.containsMatchIn(clean)) null else clean
  }

  private fun stripForbiddenTokens(value: String?): String? {
    if (value == null) return null
    return value
      .replace(FORBIDDEN_SOURCE_REGEX, "")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  companion object {
    private val TIME_24_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private val FORBIDDEN_SOURCE_REGEX =
      Regex("(?i)(jdwel|jdwal|btolat|filgoal|365scores|kooora|elbotola|jadwallive|liveonsat|livescore|oefoot|https?://\\S+|@\\S+)")
    private val BANNED_IMAGE_HOST_REGEX =
      Regex("(?i)(jdwel|jdwal|oefoot)")

    private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()
  }
}
