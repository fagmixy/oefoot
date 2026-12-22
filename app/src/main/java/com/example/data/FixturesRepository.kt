package com.example.data

import com.example.data.local.CacheMetaEntity
import com.example.data.local.FixtureDao
import com.example.data.local.FixtureEntity
import com.example.data.local.SettingsStore
import com.example.data.local.StandingsEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.DayBucket
import com.example.data.model.FeedSource
import com.example.data.model.FixtureSourceSnapshotDto
import com.example.data.model.FontColorPreset
import com.example.data.model.FontScalePreset
import com.example.data.model.LeagueStandings
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.TvSettings
import com.example.data.model.TvTimezoneOption
import com.example.data.model.UiLayoutMode
import com.example.data.remote.FixturesProvider
import com.example.data.time.CasablancaTime
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class FixturesRepository(
  private val fixtureDao: FixtureDao,
  private val provider: FixturesProvider,
  private val settingsStore: SettingsStore,
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val snapshotMapAdapter = moshi.adapter<Map<String, FixtureSourceSnapshotDto>>(
    Types.newParameterizedType(
      Map::class.java,
      String::class.java,
      FixtureSourceSnapshotDto::class.java,
    ),
  )

  val settingsFlow: Flow<TvSettings> = settingsStore.settingsFlow

  val fixturesFlow: Flow<List<MatchItem>> = fixtureDao.observeAllFixtures().map { rows ->
    val now = System.currentTimeMillis()
    rows.mapNotNull { it.toDomainOrNull()?.withStaleLiveExpired(now) }
  }

  val standingsFlow: Flow<List<LeagueStandings>> = fixtureDao.observeStandings().map { entity ->
    if (entity == null || entity.payloadJson.isBlank()) {
      emptyList()
    } else {
      runCatching { provider.parseStandings(entity.payloadJson).first }.getOrDefault(emptyList())
    }
  }

  val cacheMetaFlow: Flow<Pair<Long?, FeedSource>> = fixtureDao.observeMeta().map { meta ->
    val source = when (meta?.sourceType) {
      FeedSource.REMOTE.name -> FeedSource.REMOTE
      FeedSource.BUNDLED_SAMPLE.name -> FeedSource.BUNDLED_SAMPLE
      else -> FeedSource.CACHE
    }
    meta?.lastUpdatedEpochMillis to source
  }

  suspend fun ensureSeeded() {
    val validDates = CasablancaTime.windowDates().values.toList()
    val freshCount = fixtureDao.countInWindow(validDates)
    if (freshCount == 0) {
      runCatching {
        val (matches, timestamp) = provider.loadBundledFallback()
        persistMatches(
          matches = matches,
          updatedAt = timestamp,
          source = FeedSource.BUNDLED_SAMPLE,
          sourceUrl = "bundled://fixtures.json",
        )
      }
    }
    if (fixtureDao.countStandings() == 0) {
      runCatching {
        val (_, timestamp, rawJson) = provider.loadBundledStandingsFallback()
        fixtureDao.upsertStandings(
          StandingsEntity(
            id = 1,
            payloadJson = rawJson,
            updatedAtEpochMillis = timestamp,
            sourceType = FeedSource.BUNDLED_SAMPLE.name,
          ),
        )
      }
    }
  }

  /**
   * Full 8-day refresh priority:
   * 1) Direct live 365Scores API (strict competitionId + countryName verified)
   * 2) GitHub raw fixtures.json with cache-busting
   */
  suspend fun refreshFromRemote(
    fixturesUrl: String = TvSettings.DEFAULT_FIXTURES_URL,
    standingsUrl: String = TvSettings.DEFAULT_STANDINGS_URL,
  ): Result<Int> {
    return runCatching {
      val windowDates = CasablancaTime.windowDates(timezoneId = CasablancaTime.TIMEZONE_ID)
      val startIso = windowDates[DayBucket.YESTERDAY] ?: CasablancaTime.dateForOffset(-1)
      val endIso = windowDates[DayBucket.DAY_PLUS_6] ?: CasablancaTime.dateForOffset(6)

      val directResult = runCatching { provider.fetchLive365Scores(startIso, endIso) }.getOrNull()
      val (matches, timestamp, sourceUrl) = if (directResult != null && directResult.first.isNotEmpty()) {
        Triple(directResult.first, directResult.second, "live://365scores")
      } else {
        val (ghMatches, ghTs) = provider.fetchRemote(fixturesUrl)
        Triple(ghMatches, ghTs, fixturesUrl)
      }

      if (matches.isEmpty()) {
        throw IllegalStateException("No matching fixtures in 8-day window")
      }
      persistMatches(
        matches = matches,
        updatedAt = timestamp,
        source = FeedSource.REMOTE,
        sourceUrl = sourceUrl,
      )

      // Opportunistically refresh standings directly from 365Scores first, then GitHub fallback
      refreshStandingsOnly(standingsUrl)
      matches.size
    }
  }

  /**
   * Lightweight 60-second foreground sync for Yesterday..Tomorrow (-1..+1) so live scores,
   * kickoffs, and ended matches update immediately without stale LIVE entries sticking.
   */
  suspend fun refreshLiveTodayOnly(): Result<Int> {
    return runCatching {
      val startIso = CasablancaTime.dateForOffset(-1, timezoneId = CasablancaTime.TIMEZONE_ID)
      val endIso = CasablancaTime.dateForOffset(1, timezoneId = CasablancaTime.TIMEZONE_ID)
      val targetDates = setOf(
        startIso,
        CasablancaTime.dateForOffset(0, timezoneId = CasablancaTime.TIMEZONE_ID),
        endIso,
      )
      val (freshWindow, timestamp) = provider.fetchLive365Scores(startIso, endIso)
      if (freshWindow.isEmpty()) return@runCatching 0

      val existing = fixtureDao.observeAllFixtures().first().mapNotNull { it.toDomainOrNull() }
      val preservedFuture = existing.filter { it.localDateCasablanca !in targetDates }
      val merged = (preservedFuture + freshWindow).distinctBy { it.id }

      persistMatches(
        matches = merged,
        updatedAt = timestamp,
        source = FeedSource.REMOTE,
        sourceUrl = "live://365scores-60s",
      )
      freshWindow.size
    }
  }

  suspend fun refreshStandingsOnly(
    standingsUrl: String = TvSettings.DEFAULT_STANDINGS_URL,
  ): Result<Int> {
    return runCatching {
      val direct = runCatching { provider.fetchLive365ScoresStandings() }.getOrNull()
      val (standings, sTimestamp, rawJson) = if (direct != null && direct.first.isNotEmpty()) {
        direct
      } else {
        provider.fetchRemoteStandings(standingsUrl)
      }
      if (standings.isEmpty()) {
        throw IllegalStateException("Empty standings response")
      }
      fixtureDao.upsertStandings(
        StandingsEntity(
          id = 1,
          payloadJson = rawJson,
          updatedAtEpochMillis = sTimestamp,
          sourceType = FeedSource.REMOTE.name,
        ),
      )
      standings.size
    }
  }

  suspend fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)
  suspend fun setDarkMode(isDark: Boolean) = settingsStore.setDarkMode(isDark)
  suspend fun setUse24Hour(use24Hour: Boolean) = settingsStore.setUse24Hour(use24Hour)
  suspend fun setTimezone(option: TvTimezoneOption) = settingsStore.setTimezone(option)
  suspend fun setTimezoneId(zoneId: String) = settingsStore.setTimezoneId(zoneId)
  suspend fun setFontScale(preset: FontScalePreset) = settingsStore.setFontScale(preset)
  suspend fun setFontSizePercent(percent: Int) = settingsStore.setFontSizePercent(percent)
  suspend fun setFontColor(preset: FontColorPreset) = settingsStore.setFontColor(preset)
  suspend fun setBorderColor(preset: BorderColorPreset) = settingsStore.setBorderColor(preset)
  suspend fun setBackgroundColor(preset: BackgroundColorPreset) = settingsStore.setBackgroundColor(preset)
  suspend fun setLayoutMode(mode: UiLayoutMode) = settingsStore.setLayoutMode(mode)
  suspend fun moveLeague(leagueKey: String, delta: Int, baseOrderedKeys: List<String>) =
    settingsStore.moveLeague(leagueKey, delta, baseOrderedKeys)
  suspend fun moveLeagueToTop(leagueKey: String, baseOrderedKeys: List<String>) =
    settingsStore.moveLeagueToTop(leagueKey, baseOrderedKeys)
  suspend fun resetLeagueOrder() = settingsStore.resetLeagueOrder()
  suspend fun saveCustomLeagueOrder(orderedKeys: List<String>) =
    settingsStore.saveCustomLeagueOrder(orderedKeys)
  suspend fun moveSource(sourceId: String, delta: Int) = settingsStore.moveSource(sourceId, delta)
  suspend fun toggleSourceEnabled(sourceId: String) = settingsStore.toggleSourceEnabled(sourceId)
  suspend fun toggleFavorite(matchId: String) = settingsStore.toggleFavorite(matchId)

  private suspend fun persistMatches(
    matches: List<MatchItem>,
    updatedAt: Long,
    source: FeedSource,
    sourceUrl: String,
  ) {
    val entities = matches.map { it.toEntity() }
    val meta = CacheMetaEntity(
      id = 1,
      lastUpdatedEpochMillis = updatedAt,
      sourceType = source.name,
      sourceUrl = sourceUrl,
      matchCount = entities.size,
    )
    fixtureDao.replaceAllFixtures(entities, meta)
  }

  private fun MatchItem.toEntity(): FixtureEntity = FixtureEntity(
    id = id,
    leagueKey = leagueKey,
    priorityOrder = priorityOrder,
    leagueLogoUrl = leagueLogoUrl,
    countryCode = countryCode,
    countryFlagUrl = countryFlagUrl,
    homeTeamAr = homeTeamAr,
    homeTeamEn = homeTeamEn,
    homeLogoUrl = homeLogoUrl,
    awayTeamAr = awayTeamAr,
    awayTeamEn = awayTeamEn,
    awayLogoUrl = awayLogoUrl,
    homeScore = homeScore,
    awayScore = awayScore,
    kickoffTime24 = kickoffTime24,
    kickoffEpochMillis = kickoffEpochMillis,
    localDateCasablanca = localDateCasablanca,
    statusRaw = status.name,
    minute = minute,
    sourceIdsRaw = sourceIds.takeIf { it.isNotEmpty() }?.joinToString(","),
    sourceSnapshotsJson = sourceSnapshots.takeIf { it.isNotEmpty() }?.let { snapshotMapAdapter.toJson(it) },
  )

  private fun FixtureEntity.toDomainOrNull(): MatchItem? {
    val league = LeagueCatalog.findByKey(leagueKey) ?: return null
    val parsedIds = sourceIdsRaw?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
    val parsedSnaps = sourceSnapshotsJson?.takeIf { it.isNotBlank() }?.let { raw ->
      runCatching { snapshotMapAdapter.fromJson(raw) }.getOrNull()
    }.orEmpty()
    return MatchItem(
      id = id,
      leagueKey = league.leagueKey,
      priorityOrder = league.priorityOrder,
      leagueLogoUrl = leagueLogoUrl,
      countryCode = countryCode ?: league.countryCode,
      countryFlagUrl = countryFlagUrl,
      homeTeamAr = homeTeamAr,
      homeTeamEn = homeTeamEn,
      homeLogoUrl = homeLogoUrl,
      awayTeamAr = awayTeamAr,
      awayTeamEn = awayTeamEn,
      awayLogoUrl = awayLogoUrl,
      homeScore = homeScore,
      awayScore = awayScore,
      kickoffTime24 = kickoffTime24,
      kickoffEpochMillis = kickoffEpochMillis,
      localDateCasablanca = localDateCasablanca,
      status = MatchStatus.fromRaw(statusRaw),
      minute = minute,
      sourceIds = parsedIds,
      sourceSnapshots = parsedSnaps,
    )
  }
}
