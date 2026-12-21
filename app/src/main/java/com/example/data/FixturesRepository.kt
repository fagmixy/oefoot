package com.example.data

import com.example.data.local.CacheMetaEntity
import com.example.data.local.FixtureDao
import com.example.data.local.FixtureEntity
import com.example.data.local.SettingsStore
import com.example.data.model.AppLanguage
import com.example.data.model.FeedSource
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.TvSettings
import com.example.data.remote.FixturesProvider
import com.example.data.time.CasablancaTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FixturesRepository(
  private val fixtureDao: FixtureDao,
  private val provider: FixturesProvider,
  private val settingsStore: SettingsStore,
) {

  val settingsFlow: Flow<TvSettings> = settingsStore.settingsFlow

  val fixturesFlow: Flow<List<MatchItem>> = fixtureDao.observeAllFixtures().map { rows ->
    rows.mapNotNull { it.toDomainOrNull() }
  }

  val cacheMetaFlow: Flow<Pair<Long?, FeedSource>> = fixtureDao.observeMeta().map { meta ->
    val source = when (meta?.sourceType) {
      FeedSource.REMOTE.name -> FeedSource.REMOTE
      FeedSource.BUNDLED_SAMPLE.name -> FeedSource.BUNDLED_SAMPLE
      else -> FeedSource.CACHE
    }
    meta?.lastUpdatedEpochMillis to source
  }

  /**
   * Ensures the database contains fixtures inside the REAL current 7-day Africa/Casablanca window.
   * Refreshes from bundled snapshot when empty or stale.
   */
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
  }

  suspend fun refreshFromRemote(url: String = TvSettings.DEFAULT_FIXTURES_URL): Result<Int> {
    return runCatching {
      val (matches, timestamp) = provider.fetchRemote(url)
      if (matches.isEmpty()) {
        throw IllegalStateException("No matching fixtures in 7-day window")
      }
      persistMatches(
        matches = matches,
        updatedAt = timestamp,
        source = FeedSource.REMOTE,
        sourceUrl = url,
      )
      matches.size
    }
  }

  suspend fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)
  suspend fun setDarkMode(isDark: Boolean) = settingsStore.setDarkMode(isDark)
  suspend fun setUse24Hour(use24Hour: Boolean) = settingsStore.setUse24Hour(use24Hour)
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
  )

  private fun FixtureEntity.toDomainOrNull(): MatchItem? {
    val league = LeagueCatalog.findByKey(leagueKey) ?: return null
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
    )
  }
}
