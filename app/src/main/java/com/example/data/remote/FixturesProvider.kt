package com.example.data.remote

import android.content.Context
import com.fagmixy.oefoot.BuildConfig
import com.example.data.LeagueCatalog
import com.example.data.model.FixtureDto
import com.example.data.model.FixtureSourceSnapshotDto
import com.example.data.model.FixturesPayloadDto
import com.example.data.model.LeagueStandings
import com.example.data.model.LeagueStandingsDto
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.StandingRow
import com.example.data.model.StandingRowDto
import com.example.data.model.StandingsPayloadDto
import com.example.data.time.CasablancaTime
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fetches live verified fixtures and standings directly from 365Scores API first
 * (with strict competitionId + countryName validation), falling back to GitHub raw JSON
 * (cache-busted with ?t=<epoch> and Cache-Control: no-cache) and bundled assets.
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

  suspend fun fetchLive365Scores(
    startDateIso: String,
    endDateIso: String,
  ): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val startParam = isoToDmy(startDateIso)
    val endParam = isoToDmy(endDateIso)
    val nowMillis = System.currentTimeMillis()

    val (arBody, enBody) = coroutineScope {
      val arDef = async {
        fetchHttpsText(
          url = build365GamesUrl(langId = 27, startDmy = startParam, endDmy = endParam),
          addCacheBuster = true,
        )
      }
      val enDef = async {
        runCatching {
          fetchHttpsText(
            url = build365GamesUrl(langId = 1, startDmy = startParam, endDmy = endParam),
            addCacheBuster = true,
          )
        }.getOrNull()
      }
      arDef.await() to enDef.await()
    }

    val enIndex = enBody?.let { parse365EnglishGameIndex(it) }.orEmpty()
    val matches = parse365GamesPayload(arBody, enIndex, nowMillis)
    matches to nowMillis
  }

  suspend fun fetchLive365ScoresStandings(
    leagueKeys: List<String> = LeagueCatalog.standingsEligibleLeagues.map { it.leagueKey },
  ): Triple<List<LeagueStandings>, Long, String> = withContext(Dispatchers.IO) {
    val nowMillis = System.currentTimeMillis()
    val targetEntries = leagueKeys.mapNotNull { LeagueCatalog.findByKey(it) }
      .filter { it.hasStandings && it.competitionIds.isNotEmpty() }

    val semaphore = Semaphore(4)
    val fetchedLeagues = coroutineScope {
      targetEntries.map { entry ->
        async {
          semaphore.withPermit {
            runCatching {
              fetchSingle365Standing(entry.leagueKey, entry.competitionIds.first())
            }.getOrNull()
          }
        }
      }.awaitAll().filterNotNull()
    }.sortedBy { LeagueCatalog.findByKey(it.leagueKey)?.priorityOrder ?: 999 }

    val payloadDto = StandingsPayloadDto(
      version = 2,
      timezone = CasablancaTime.TIMEZONE_ID,
      updatedAtEpochMillis = nowMillis,
      leagues = fetchedLeagues.map { st ->
        LeagueStandingsDto(
          leagueKey = st.leagueKey,
          season = st.season,
          leagueLogoUrl = st.leagueLogoUrl,
          rows = st.rows.map { r ->
            StandingRowDto(
              rank = r.rank,
              teamAr = r.teamAr,
              teamEn = r.teamEn,
              teamLogoUrl = r.teamLogoUrl,
              played = r.played,
              won = r.won,
              drawn = r.drawn,
              lost = r.lost,
              goalsFor = r.goalsFor,
              goalsAgainst = r.goalsAgainst,
              goalDiff = r.goalDiff,
              points = r.points,
              form = r.form,
              groupName = r.groupName,
            )
          },
        )
      },
    )
    Triple(fetchedLeagues, nowMillis, standingsAdapter.toJson(payloadDto))
  }

  private fun fetchSingle365Standing(leagueKey: String, competitionId: String): LeagueStandings? {
    val entry = LeagueCatalog.findByKey(leagueKey) ?: return null
    val arUrl = "https://webws.365scores.com/web/standings/?appTypeId=5&langId=27&timezoneName=Africa/Casablanca&userCountryId=21&competitions=$competitionId"
    val enUrl = "https://webws.365scores.com/web/standings/?appTypeId=5&langId=1&timezoneName=Africa/Casablanca&userCountryId=21&competitions=$competitionId"

    val arBody = fetchHttpsText(arUrl, addCacheBuster = true)
    val arJson = JSONObject(arBody)
    val countries = buildNameMap(arJson.optJSONArray("countries"))
    val competitions = arJson.optJSONArray("competitions")
    var leagueLogoUrl: String? = null
    if (competitions != null && competitions.length() > 0) {
      val cObj = competitions.optJSONObject(0)
      if (cObj != null) {
        val cid = cObj.optInt("id", -1).toString()
        val countryName = countries[cObj.optInt("countryId", -1)]
        if (cid != competitionId || !LeagueCatalog.matchesExpectedCountry(entry, countryName)) {
          return null
        }
        val imgVer = cObj.optInt("imageVersion", 1)
        leagueLogoUrl = "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco,dpr_2,d_Competitions:default1.png/v$imgVer/Competitions/$cid"
      }
    }

    val enNameByCompetitorId = runCatching {
      val enJson = JSONObject(fetchHttpsText(enUrl, addCacheBuster = true))
      val map = mutableMapOf<Int, String>()
      val stArr = enJson.optJSONArray("standings") ?: return@runCatching map
      for (i in 0 until stArr.length()) {
        val stObj = stArr.optJSONObject(i) ?: continue
        val rowsArr = stObj.optJSONArray("rows") ?: continue
        for (j in 0 until rowsArr.length()) {
          val comp = rowsArr.optJSONObject(j)?.optJSONObject("competitor") ?: continue
          val id = comp.optInt("id", -1)
          val name = comp.optString("name", "").trim()
          if (id > 0 && name.isNotEmpty()) map[id] = name
        }
      }
      map
    }.getOrDefault(emptyMap())

    val standingsArr = arJson.optJSONArray("standings") ?: return null
    if (standingsArr.length() == 0) return null

    // Prefer main/overall standing tables; retain group headers when multiple groups exist
    val groupObjects = mutableListOf<JSONObject>()
    for (i in 0 until standingsArr.length()) {
      val obj = standingsArr.optJSONObject(i) ?: continue
      if (obj.optInt("competitionId", -1).toString() == competitionId) {
        val rows = obj.optJSONArray("rows")
        if (rows != null && rows.length() > 0) {
          groupObjects.add(obj)
        }
      }
    }
    if (groupObjects.isEmpty()) return null

    val hasMultipleGroups = groupObjects.size > 1
    val parsedRows = mutableListOf<StandingRow>()
    for (gObj in groupObjects) {
      val groupDisplayName = if (hasMultipleGroups) {
        gObj.optString("displayName", "").trim().ifBlank {
          gObj.optString("name", "").trim().takeIf { it.isNotBlank() }
        }
      } else {
        null
      }
      val rowsArr = gObj.optJSONArray("rows") ?: continue
      val groupNamesMap = buildGroupNameMap(gObj.optJSONArray("groups"))
      for (j in 0 until rowsArr.length()) {
        val rowObj = rowsArr.optJSONObject(j) ?: continue
        val compObj = rowObj.optJSONObject("competitor") ?: continue
        val compId = compObj.optInt("id", -1)
        val teamAr = stripForbiddenTokens(compObj.optString("name", "")).orEmpty()
        val teamEn = stripForbiddenTokens(enNameByCompetitorId[compId]).orEmpty().ifBlank { teamAr }
        val imgVer = compObj.optInt("imageVersion", 1)
        val teamLogo = if (compId > 0) {
          "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v$imgVer/Competitors/$compId"
        } else {
          null
        }
        val rowGroupNum = rowObj.optInt("groupNum", -1)
        val resolvedGroupName = groupNamesMap[rowGroupNum] ?: groupDisplayName
        val pos = rowObj.optInt("position", j + 1)
        val played = rowObj.optInt("gamePlayed", 0).coerceAtLeast(0)
        val won = rowObj.optInt("gamesWon", 0).coerceAtLeast(0)
        val drawn = rowObj.optInt("gamesEven", 0).coerceAtLeast(0)
        val lost = rowObj.optInt("gamesLost", 0).coerceAtLeast(0)
        val gf = rowObj.optInt("for", 0).coerceAtLeast(0)
        val ga = rowObj.optInt("against", 0).coerceAtLeast(0)
        val gd = if (rowObj.has("ratio") && !rowObj.isNull("ratio")) rowObj.optInt("ratio") else (gf - ga)
        val pts = rowObj.optInt("points", 0).coerceAtLeast(0)
        val form = parse365Form(rowObj.optJSONArray("recentForm"))

        parsedRows.add(
          StandingRow(
            rank = pos.coerceAtLeast(1),
            teamAr = teamAr.ifBlank { teamEn },
            teamEn = teamEn.ifBlank { teamAr },
            teamLogoUrl = sanitizeHttpsUrl(teamLogo),
            played = played,
            won = won,
            drawn = drawn,
            lost = lost,
            goalsFor = gf,
            goalsAgainst = ga,
            goalDiff = gd,
            points = pts,
            form = form,
            groupName = resolvedGroupName,
          ),
        )
      }
      // If standings array holds Overall + Home/Away duplicates (non-grouped), stop after first main table
      if (hasMultipleGroups && parsedRows.size >= 32 && groupNamesMap.isEmpty()) {
        val secondName = gObj.optString("name", "").lowercase(Locale.US)
        if ("home" in secondName || "away" in secondName || "ذهاب" in secondName || "إياب" in secondName) {
          break
        }
      }
    }

    if (parsedRows.isEmpty()) return null
    val seasonNum = standingsArr.optJSONObject(0)?.optInt("seasonNum", 0) ?: 0
    val seasonLabel = if (seasonNum > 0) "$seasonNum/${seasonNum + 1}" else "2026/2027"
    return LeagueStandings(
      leagueKey = entry.leagueKey,
      season = seasonLabel,
      leagueLogoUrl = sanitizeHttpsUrl(leagueLogoUrl),
      rows = parsedRows,
    )
  }

  private fun parse365GamesPayload(
    arJsonRaw: String,
    enIndex: Map<String, EnglishGameInfo>,
    nowMillis: Long,
  ): List<MatchItem> {
    val root = JSONObject(arJsonRaw)
    val countries = buildNameMap(root.optJSONArray("countries"))
    val competitions = mutableMapOf<Int, CompetitionMeta>()
    val compArr = root.optJSONArray("competitions")
    if (compArr != null) {
      for (i in 0 until compArr.length()) {
        val cObj = compArr.optJSONObject(i) ?: continue
        val cid = cObj.optInt("id", -1)
        if (cid <= 0) continue
        competitions[cid] = CompetitionMeta(
          id = cid.toString(),
          name = cObj.optString("name", ""),
          countryName = countries[cObj.optInt("countryId", -1)],
          imageVersion = cObj.optInt("imageVersion", 1),
        )
      }
    }

    val gamesArr = root.optJSONArray("games") ?: return emptyList()
    val windowDates = CasablancaTime.windowDates(nowMillis, CasablancaTime.TIMEZONE_ID).values.toSet()
    val results = mutableListOf<MatchItem>()

    for (i in 0 until gamesArr.length()) {
      val g = gamesArr.optJSONObject(i) ?: continue
      val gameId = g.opt("id")?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: continue
      val compIdInt = g.optInt("competitionId", -1)
      val compMeta = competitions[compIdInt] ?: continue

      val league = LeagueCatalog.resolve(
        leagueKey = null,
        rawLeagueName = compMeta.name,
        competitionId = compMeta.id,
        countryName = compMeta.countryName,
      ) ?: continue

      val homeObj = g.optJSONObject("homeCompetitor") ?: continue
      val awayObj = g.optJSONObject("awayCompetitor") ?: continue

      val homeAr = stripForbiddenTokens(homeObj.optString("name", "")).orEmpty()
      val awayAr = stripForbiddenTokens(awayObj.optString("name", "")).orEmpty()
      val enInfo = enIndex[gameId]
      val homeEn = stripForbiddenTokens(enInfo?.homeName).orEmpty().ifBlank { homeAr }
      val awayEn = stripForbiddenTokens(enInfo?.awayName).orEmpty().ifBlank { awayAr }

      val leagueLogoUrl =
        "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco,dpr_2,d_Competitions:default1.png/v${compMeta.imageVersion}/Competitions/${compMeta.id}"

      if (!LeagueCatalog.isValidMatchForLeague(
          leagueKey = league.leagueKey,
          homeTeamAr = homeAr,
          homeTeamEn = homeEn,
          awayTeamAr = awayAr,
          awayTeamEn = awayEn,
          leagueLogoUrl = leagueLogoUrl,
          countryName = compMeta.countryName,
        )
      ) {
        continue
      }

      val epochMillis = parseIso8601ToEpochMillis(g.optString("startTime", ""))
      if (epochMillis <= 0L) continue

      val localDate = CasablancaTime.formatEpochDate(epochMillis, CasablancaTime.TIMEZONE_ID)
      if (localDate !in windowDates) continue
      val kickoff24 = CasablancaTime.formatEpochTime(epochMillis, use24Hour = true, CasablancaTime.TIMEZONE_ID)

      val statusGroup = g.optInt("statusGroup", 2)
      val shortText = g.optString("shortStatusText", "").trim().uppercase(Locale.US)
      val rawStatus = when {
        statusGroup == 4 || shortText in FINISHED_TEXTS -> MatchStatus.FINISHED
        statusGroup == 3 -> MatchStatus.LIVE
        else -> MatchStatus.UPCOMING
      }

      val rawHomeScore = homeObj.optInt("score", -1)
      val rawAwayScore = awayObj.optInt("score", -1)
      val homeScore = if (rawStatus == MatchStatus.UPCOMING || rawHomeScore < 0) null else rawHomeScore
      val awayScore = if (rawStatus == MatchStatus.UPCOMING || rawAwayScore < 0) null else rawAwayScore

      val minuteStr = if (rawStatus == MatchStatus.LIVE) {
        val gtd = g.optString("gameTimeDisplay", "").trim()
        val gt = g.optDouble("gameTime", -1.0)
        when {
          gtd.isNotEmpty() -> stripForbiddenTokens(gtd)
          gt >= 0.0 -> "${gt.toInt()}'"
          shortText.isNotEmpty() -> shortText
          else -> null
        }
      } else {
        null
      }

      val homeId = homeObj.optInt("id", -1)
      val awayId = awayObj.optInt("id", -1)
      val homeVer = homeObj.optInt("imageVersion", 1)
      val awayVer = awayObj.optInt("imageVersion", 1)
      val homeLogo = if (homeId > 0) {
        "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v$homeVer/Competitors/$homeId"
      } else null
      val awayLogo = if (awayId > 0) {
        "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v$awayVer/Competitors/$awayId"
      } else null

      val item = MatchItem(
        id = "365_$gameId",
        leagueKey = league.leagueKey,
        priorityOrder = league.priorityOrder,
        leagueLogoUrl = sanitizeHttpsUrl(leagueLogoUrl),
        countryCode = league.countryCode,
        countryFlagUrl = null,
        homeTeamAr = homeAr.ifBlank { homeEn },
        homeTeamEn = homeEn.ifBlank { homeAr },
        homeLogoUrl = sanitizeHttpsUrl(homeLogo),
        awayTeamAr = awayAr.ifBlank { awayEn },
        awayTeamEn = awayEn.ifBlank { awayAr },
        awayLogoUrl = sanitizeHttpsUrl(awayLogo),
        homeScore = homeScore,
        awayScore = awayScore,
        kickoffTime24 = kickoff24,
        kickoffEpochMillis = epochMillis,
        localDateCasablanca = localDate,
        status = rawStatus,
        minute = minuteStr,
        sourceIds = listOf("scores365"),
        sourceSnapshots = mapOf(
          "scores365" to FixtureSourceSnapshotDto(
            homeTeamAr = homeAr.ifBlank { homeEn },
            homeTeamEn = homeEn.ifBlank { homeAr },
            awayTeamAr = awayAr.ifBlank { awayEn },
            awayTeamEn = awayEn.ifBlank { awayAr },
            homeLogoUrl = sanitizeHttpsUrl(homeLogo),
            awayLogoUrl = sanitizeHttpsUrl(awayLogo),
            leagueLogoUrl = sanitizeHttpsUrl(leagueLogoUrl),
            homeScore = homeScore,
            awayScore = awayScore,
            kickoffTime = kickoff24,
            status = rawStatus.name,
            minute = minuteStr,
          ),
        ),
      ).withStaleLiveExpired(nowMillis)

      results.add(item)
    }

    return results.distinctBy { it.id }
  }

  private fun parse365EnglishGameIndex(rawJson: String): Map<String, EnglishGameInfo> {
    return runCatching {
      val gamesArr = JSONObject(rawJson).optJSONArray("games") ?: return emptyMap()
      buildMap {
        for (i in 0 until gamesArr.length()) {
          val g = gamesArr.optJSONObject(i) ?: continue
          val id = g.opt("id")?.toString()?.trim() ?: continue
          val h = g.optJSONObject("homeCompetitor")?.optString("name", "").orEmpty()
          val a = g.optJSONObject("awayCompetitor")?.optString("name", "").orEmpty()
          if (h.isNotBlank() || a.isNotBlank()) {
            put(id, EnglishGameInfo(h, a))
          }
        }
      }
    }.getOrDefault(emptyMap())
  }

  suspend fun fetchRemote(url: String): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val body = fetchHttpsText(url, addCacheBuster = true)
    parseAndSanitize(body, allowRelativeOffsetFallback = false)
  }

  suspend fun loadBundledFallback(): Pair<List<MatchItem>, Long> = withContext(Dispatchers.IO) {
    val json = context.assets.open("fixtures.json").bufferedReader().use { it.readText() }
    parseAndSanitize(json, allowRelativeOffsetFallback = true)
  }

  suspend fun fetchRemoteStandings(url: String): Triple<List<LeagueStandings>, Long, String> =
    withContext(Dispatchers.IO) {
      val body = fetchHttpsText(url, addCacheBuster = true)
      val (leagues, updatedAt) = parseStandings(body)
      Triple(leagues, updatedAt, body)
    }

  suspend fun loadBundledStandingsFallback(): Triple<List<LeagueStandings>, Long, String> =
    withContext(Dispatchers.IO) {
      val json = context.assets.open("standings.json").bufferedReader().use { it.readText() }
      val (leagues, updatedAt) = parseStandings(json)
      Triple(leagues, updatedAt, json)
    }

  private fun fetchHttpsText(url: String, addCacheBuster: Boolean = true): String {
    val cleanBase = url.trim()
    if (!cleanBase.startsWith("https://", ignoreCase = true)) {
      throw IllegalArgumentException("HTTPS URL is required")
    }
    val finalUrl = if (addCacheBuster) {
      val sep = if (cleanBase.contains("?")) "&" else "?"
      "$cleanBase${sep}t=${System.currentTimeMillis()}"
    } else {
      cleanBase
    }
    val request = Request.Builder()
      .url(finalUrl)
      .cacheControl(CacheControl.FORCE_NETWORK)
      .header("Accept", "application/json")
      .header("Cache-Control", "no-cache, no-store, must-revalidate")
      .header("Pragma", "no-cache")
      .header("User-Agent", "OEFoot-Android/${BuildConfig.VERSION_NAME}")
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
            form = row.form?.trim()?.uppercase(Locale.US)?.take(5)?.takeIf { it.isNotBlank() },
            groupName = stripForbiddenTokens(row.groupName)?.takeIf { it.isNotBlank() },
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
    val compId = LeagueCatalog.extract365CompetitionId(dto.leagueLogoUrl)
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
      .map { it.trim().lowercase(Locale.US) }
      .filter { it.isNotBlank() }
      .distinct()

    return MatchItem(
      id = dto.id.trim(),
      leagueKey = league.leagueKey,
      priorityOrder = league.priorityOrder,
      leagueLogoUrl = sanitizeHttpsUrl(dto.leagueLogoUrl),
      countryCode = dto.countryCode?.trim()?.uppercase(Locale.US)?.takeIf { it.length in 2..3 } ?: league.countryCode,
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
    ).withStaleLiveExpired(nowMillis)
  }

  private fun build365GamesUrl(langId: Int, startDmy: String, endDmy: String): String =
    "https://webws.365scores.com/web/games/allscores/?appTypeId=5&langId=$langId&timezoneName=Africa/Casablanca&userCountryId=21&startDate=$startDmy&endDate=$endDmy&sports=1"

  private fun buildNameMap(array: JSONArray?): Map<Int, String> {
    if (array == null) return emptyMap()
    return buildMap {
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val id = obj.optInt("id", -1)
        val name = obj.optString("name", "").trim()
        if (id > 0 && name.isNotEmpty()) put(id, name)
      }
    }
  }

  private fun buildGroupNameMap(array: JSONArray?): Map<Int, String> {
    if (array == null) return emptyMap()
    return buildMap {
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val num = obj.optInt("num", -1)
        val name = obj.optString("name", "").trim()
        if (num > 0 && name.isNotEmpty()) put(num, name)
      }
    }
  }

  private fun parse365Form(array: JSONArray?): String? {
    if (array == null || array.length() == 0) return null
    val chars = buildString {
      val start = (array.length() - 5).coerceAtLeast(0)
      for (i in start until array.length()) {
        when (array.optInt(i, -99)) {
          1 -> append('W')
          0 -> append('D')
          -1 -> append('L')
        }
      }
    }
    return chars.takeIf { it.isNotEmpty() }
  }

  private fun isoToDmy(iso: String): String {
    val parts = iso.trim().take(10).split("-")
    if (parts.size != 3) return iso
    return "${parts[2]}/${parts[1]}/${parts[0]}"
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

  private data class CompetitionMeta(
    val id: String,
    val name: String,
    val countryName: String?,
    val imageVersion: Int,
  )

  private data class EnglishGameInfo(
    val homeName: String,
    val awayName: String,
  )

  companion object {
    private val TIME_24_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private val ISO_REGEX = Regex("""^(\d{4}-\d{2}-\d{2})T(\d{2}:\d{2}:\d{2})(?:\.\d+)?(Z|[+-]\d{2}:\d{2})?$""")
    private val FINISHED_TEXTS = setOf("FT", "ENDED", "AET", "PEN", "FINAL", "AFTER PEN.", "AFTER EXTRA TIME")
    private val FORBIDDEN_SOURCE_REGEX =
      Regex("(?i)(jdwel|jdwal|btolat|filgoal|365scores|kooora|elbotola|jadwallive|liveonsat|livescore|oefoot|https?://\\S+|@\\S+)")
    private val BANNED_IMAGE_HOST_REGEX =
      Regex("(?i)(jdwel|jdwal|oefoot)")

    /** API-24+ safe ISO-8601 timestamp parser returning exact UTC epoch millis. */
    internal fun parseIso8601ToEpochMillis(raw: String?): Long {
      if (raw.isNullOrBlank()) return 0L
      val match = ISO_REGEX.matchEntire(raw.trim()) ?: return 0L
      val datePart = match.groupValues[1]
      val timePart = match.groupValues[2]
      val tzPart = match.groupValues[3]
      val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
      }
      val baseUtc = runCatching { parser.parse("$datePart $timePart")?.time ?: 0L }.getOrDefault(0L)
      if (baseUtc <= 0L) return 0L
      if (tzPart.isEmpty() || tzPart == "Z") return baseUtc
      val sign = if (tzPart[0] == '+') 1L else -1L
      val offsetHours = tzPart.substring(1, 3).toLongOrNull() ?: 0L
      val offsetMins = tzPart.substring(4, 6).toLongOrNull() ?: 0L
      val offsetMs = sign * ((offsetHours * 60L) + offsetMins) * 60L * 1000L
      return baseUtc - offsetMs
    }

    private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .cache(null)
      .build()
  }
}
