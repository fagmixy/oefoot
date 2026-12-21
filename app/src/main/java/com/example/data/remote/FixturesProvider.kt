package com.example.data.remote

import android.content.Context
import com.example.data.LeagueCatalog
import com.example.data.model.FixtureDto
import com.example.data.model.FixturesPayloadDto
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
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
 * Fetches clean fixtures.json from GitHub and filters strictly to the
 * 32 supported leagues and the 7-day Africa/Casablanca rolling window (-1..+5).
 */
class FixturesProvider(
  private val context: Context,
  private val client: OkHttpClient = defaultHttpClient(),
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val payloadAdapter = moshi.adapter(FixturesPayloadDto::class.java)

  suspend fun fetchRemote(url: String): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val cleanUrl = url.trim()
    if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
      throw IllegalArgumentException("HTTPS URL is required")
    }
    val request = Request.Builder()
      .url(cleanUrl)
      .header("Accept", "application/json")
      .header("User-Agent", "OELive-AndroidTV/1.0")
      .build()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IOException("HTTP ${response.code}")
      }
      val body = response.body?.string() ?: throw IOException("Empty response")
      parseAndSanitize(body, allowRelativeOffsetFallback = false)
    }
  }

  suspend fun loadBundledFallback(): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val json = context.assets.open("fixtures.json").bufferedReader().use { it.readText() }
    parseAndSanitize(json, allowRelativeOffsetFallback = true)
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

  private fun sanitizeFixture(
    dto: FixtureDto,
    nowMillis: Long,
    allowRelativeOffsetFallback: Boolean,
  ): MatchItem? {
    val league = LeagueCatalog.resolve(dto.leagueKey, dto.leagueName) ?: return null
    val resolvedDate = when {
      allowRelativeOffsetFallback && dto.dayOffset != null && dto.dayOffset in -1..5 ->
        CasablancaTime.dateForOffset(dto.dayOffset, nowMillis)
      else -> dto.date.trim().take(10)
    }
    // Strict 7-day rolling window check in Africa/Casablanca (-1..+5)
    CasablancaTime.resolveDayBucket(resolvedDate, nowMillis) ?: return null

    val kickoff24 = dto.kickoffTime?.trim()?.take(5)?.takeIf { TIME_24_REGEX.matches(it) }
      ?: dto.kickoffEpochMillis?.let { CasablancaTime.formatEpochTime(it, use24Hour = true) }
      ?: "20:00"

    val epochMillis = dto.kickoffEpochMillis?.takeIf { it > 0L && !allowRelativeOffsetFallback }
      ?: CasablancaTime.parseKickoffEpoch(resolvedDate, kickoff24)

    val status = MatchStatus.fromRaw(dto.status)
    val cleanMinute = if (status == MatchStatus.LIVE) {
      stripForbiddenTokens(dto.minute)?.takeIf { it.isNotBlank() }
    } else {
      null
    }

    return MatchItem(
      id = dto.id.trim(),
      leagueKey = league.leagueKey,
      priorityOrder = league.priorityOrder,
      leagueLogoUrl = sanitizeHttpsUrl(dto.leagueLogoUrl),
      countryCode = dto.countryCode?.trim()?.uppercase()?.takeIf { it.length in 2..3 } ?: league.countryCode,
      countryFlagUrl = sanitizeHttpsUrl(dto.countryFlagUrl),
      homeTeamAr = stripForbiddenTokens(dto.homeTeamAr).orEmpty(),
      homeTeamEn = stripForbiddenTokens(dto.homeTeamEn).orEmpty(),
      homeLogoUrl = sanitizeHttpsUrl(dto.homeLogoUrl),
      awayTeamAr = stripForbiddenTokens(dto.awayTeamAr).orEmpty(),
      awayTeamEn = stripForbiddenTokens(dto.awayTeamEn).orEmpty(),
      awayLogoUrl = sanitizeHttpsUrl(dto.awayLogoUrl),
      homeScore = dto.homeScore,
      awayScore = dto.awayScore,
      kickoffTime24 = kickoff24,
      kickoffEpochMillis = epochMillis,
      localDateCasablanca = resolvedDate,
      status = status,
      minute = cleanMinute,
    )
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
      Regex("(?i)(jdwel|jdwal|btolat|filgoal|365scores|oefoot|https?://\\S+|@\\S+)")
    private val BANNED_IMAGE_HOST_REGEX =
      Regex("(?i)(jdwel|jdwal|oefoot)")

    private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()
  }
}
