package com.example.data

import com.example.data.local.CacheMetaEntity
import com.example.data.local.FixtureDao
import com.example.data.local.FixtureEntity
import com.example.data.local.SettingsStore
import com.example.data.local.StandingsEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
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
    rows.mapNotNull { it.toDomainOrNull() }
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

  suspend fun refreshFromRemote(
    fixturesUrl: String = TvSettings.DEFAULT_FIXTURES_URL,
    standingsUrl: String = TvSettings.DEFAULT_STANDINGS_URL,
  ): Result<Int> {
    return runCatching {
      val (matches, timestamp) = provider.fetchRemote(fixturesUrl)
      if (matches.isEmpty()) {
        throw IllegalStateException("No matching fixtures in 8-day window")
      }
      persistMatches(
        matches = matches,
        updatedAt = timestamp,
        source = FeedSource.REMOTE,
        sourceUrl = fixturesUrl,
      )
      // Refresh standings opportunistically without breaking fixture sync if unavailable
      runCatching {
        val (standings, sTimestamp, rawJson) = provider.fetchRemoteStandings(standingsUrl)
        if (standings.isNotEmpty()) {
          fixtureDao.upsertStandings(
            StandingsEntity(
              id = 1,
              payloadJson = rawJson,
              updatedAtEpochMillis = sTimestamp,
              sourceType = FeedSource.REMOTE.name,
            ),
          )
        }
      }
      matches.size
    }
  }

  suspend fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)
  suspend fun setDarkMode(isDark: Boolean) = settingsStore.setDarkMode(isDark)
  suspend fun setUse24Hour(use24Hour: Boolean) = settingsStore.setUse24Hour(use24Hour)
  suspend fun setTimezone(option: TvTimezoneOption) = settingsStore.setTimezone(option)
  suspend fun setFontScale(preset: FontScalePreset) = settingsStore.setFontScale(preset)
  suspend fun setFontColor(preset: FontColorPreset) = settingsStore.setFontColor(preset)
  suspend fun setBorderColor(preset: BorderColorPreset) = settingsStore.setBorderColor(preset)
  suspend fun setBackgroundColor(preset: BackgroundColorPreset) = settingsStore.setBackgroundColor(preset)
  suspend fun setLayoutMode(mode: UiLayoutMode) = settingsStore.setLayoutMode(mode)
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
