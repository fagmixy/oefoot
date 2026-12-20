package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FixturesRepository
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.DayBucket
import com.example.data.model.FeedSource
import com.example.data.model.LeagueMatchGroup
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.MatchesFilter
import com.example.data.model.TvSettings
import com.example.data.model.UpdateState
import com.example.data.time.CasablancaTime
import com.example.data.update.OELiveUpdater
import com.example.ui.strings.stringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TvDestination {
  HOME,
  MATCHES,
  LEAGUES,
  SETTINGS,
}

data class TvUiState(
  val settings: TvSettings = TvSettings(),
  val activeTab: TvDestination = TvDestination.HOME,
  val selectedDay: DayBucket = DayBucket.TODAY,
  val matchesFilter: MatchesFilter = MatchesFilter.ALL,
  val selectedLeagueKey: String? = null,
  val dayWindowDates: Map<DayBucket, String> = CasablancaTime.windowDates(),
  val groupedMatches: List<LeagueMatchGroup> = emptyList(),
  val leagueWindowMatches: List<MatchItem> = emptyList(),
  val leagueCounts: Map<String, Int> = emptyMap(),
  val liveCountToday: Int = 0,
  val favoriteCount: Int = 0,
  val featuredMatch: MatchItem? = null,
  val lastUpdatedEpochMillis: Long? = null,
  val feedSource: FeedSource = FeedSource.BUNDLED_SAMPLE,
  val isRefreshing: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
)

private data class LocalNavState(
  val activeTab: TvDestination = TvDestination.HOME,
  val selectedDay: DayBucket = DayBucket.TODAY,
  val matchesFilter: MatchesFilter = MatchesFilter.ALL,
  val selectedLeagueKey: String? = null,
  val isRefreshing: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
)

class TvFixturesViewModel(
  private val repository: FixturesRepository,
  private val updater: OELiveUpdater,
) : ViewModel() {

  private val navState = MutableStateFlow(LocalNavState())

  val uiState: StateFlow<TvUiState> = combine(
    repository.settingsFlow,
    repository.fixturesFlow,
    repository.cacheMetaFlow,
    navState,
  ) { settings, allFixtures, metaPair, nav ->
    val windowDates = CasablancaTime.windowDates()
    val validDateSet = windowDates.values.toSet()

    // Strict 4-day window & 24-league filter
    val windowMatches = allFixtures.filter { match ->
      match.localDateCasablanca in validDateSet && LeagueCatalog.findByKey(match.leagueKey) != null
    }

    val selectedDateStr = windowDates[nav.selectedDay] ?: windowDates.getValue(DayBucket.TODAY)
    val todayDateStr = windowDates.getValue(DayBucket.TODAY)

    val dayMatches = windowMatches.filter { it.localDateCasablanca == selectedDateStr }
    val filteredDayMatches = when {
      nav.activeTab == TvDestination.HOME -> dayMatches
      nav.matchesFilter == MatchesFilter.LIVE_ONLY -> dayMatches.filter { it.status == MatchStatus.LIVE }
      nav.matchesFilter == MatchesFilter.FAVORITES_ONLY ->
        dayMatches.filter { it.id in settings.favoriteMatchIds }
      else -> dayMatches
    }

    val grouped = groupAndSortMatches(filteredDayMatches)
    val leagueCounts = windowMatches.groupingBy { it.leagueKey }.eachCount()

    val leagueMatches = nav.selectedLeagueKey?.let { key ->
      sortWithinLeague(windowMatches.filter { it.leagueKey == key })
        .sortedBy { it.localDateCasablanca }
    } ?: emptyList()

    val todayMatchesSorted = groupAndSortMatches(
      windowMatches.filter { it.localDateCasablanca == todayDateStr },
    ).flatMap { it.matches }

    val featured = todayMatchesSorted.firstOrNull { it.status == MatchStatus.LIVE }
      ?: todayMatchesSorted.firstOrNull { it.status == MatchStatus.UPCOMING }
      ?: todayMatchesSorted.firstOrNull()

    TvUiState(
      settings = settings,
      activeTab = nav.activeTab,
      selectedDay = nav.selectedDay,
      matchesFilter = nav.matchesFilter,
      selectedLeagueKey = nav.selectedLeagueKey,
      dayWindowDates = windowDates,
      groupedMatches = grouped,
      leagueWindowMatches = leagueMatches,
      leagueCounts = leagueCounts,
      liveCountToday = windowMatches.count {
        it.localDateCasablanca == todayDateStr && it.status == MatchStatus.LIVE
      },
      favoriteCount = settings.favoriteMatchIds.size,
      featuredMatch = featured,
      lastUpdatedEpochMillis = metaPair.first,
      feedSource = metaPair.second,
      isRefreshing = nav.isRefreshing,
      bannerMessage = nav.bannerMessage,
      updateState = nav.updateState,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = TvUiState(),
  )

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      refreshFixtures(silent = true)
    }
  }

  fun selectTab(tab: TvDestination) {
    navState.update {
      it.copy(
        activeTab = tab,
        selectedLeagueKey = if (tab == TvDestination.LEAGUES) it.selectedLeagueKey else null,
      )
    }
  }

  fun selectDay(day: DayBucket) {
    navState.update { it.copy(selectedDay = day) }
  }

  fun setMatchesFilter(filter: MatchesFilter) {
    navState.update { it.copy(matchesFilter = filter) }
  }

  fun openFavoritesView() {
    navState.update {
      it.copy(
        activeTab = TvDestination.MATCHES,
        matchesFilter = MatchesFilter.FAVORITES_ONLY,
        selectedLeagueKey = null,
      )
    }
  }

  fun openLeague(leagueKey: String) {
    navState.update {
      it.copy(
        activeTab = TvDestination.LEAGUES,
        selectedLeagueKey = leagueKey,
      )
    }
  }

  fun closeLeagueDetail() {
    navState.update { it.copy(selectedLeagueKey = null) }
  }

  fun handleBack(): Boolean {
    val current = navState.value
    return when {
      current.activeTab == TvDestination.LEAGUES && current.selectedLeagueKey != null -> {
        closeLeagueDetail()
        true
      }
      current.activeTab != TvDestination.HOME -> {
        selectTab(TvDestination.HOME)
        true
      }
      else -> false
    }
  }

  fun toggleFavorite(matchId: String) {
    viewModelScope.launch {
      repository.toggleFavorite(matchId)
    }
  }

  fun toggleTheme() {
    val target = !uiState.value.settings.isDarkMode
    viewModelScope.launch {
      repository.setDarkMode(target)
    }
  }

  fun setDarkMode(isDark: Boolean) {
    viewModelScope.launch { repository.setDarkMode(isDark) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { repository.setLanguage(language) }
  }

  fun setUse24Hour(use24Hour: Boolean) {
    viewModelScope.launch { repository.setUse24Hour(use24Hour) }
  }

  fun saveFixturesUrl(url: String) {
    val strings = stringsFor(uiState.value.settings.language)
    viewModelScope.launch {
      if (!url.trim().startsWith("https://", ignoreCase = true)) {
        navState.update { it.copy(bannerMessage = "HTTPS URL required") }
        return@launch
      }
      repository.setFixturesUrl(url.trim())
      navState.update { it.copy(bannerMessage = strings.settingsUrlSaved) }
      refreshFixtures(silent = false, overrideUrl = url.trim())
    }
  }

  fun resetFixturesUrl() {
    viewModelScope.launch {
      repository.resetFixturesUrl()
      val strings = stringsFor(uiState.value.settings.language)
      navState.update { it.copy(bannerMessage = strings.settingsUrlSaved) }
    }
  }

  fun refreshFixtures(silent: Boolean = false, overrideUrl: String? = null) {
    if (navState.value.isRefreshing) return
    val url = overrideUrl ?: uiState.value.settings.fixturesUrl
    val strings = stringsFor(uiState.value.settings.language)
    viewModelScope.launch {
      navState.update { it.copy(isRefreshing = true, bannerMessage = if (silent) it.bannerMessage else null) }
      val result = repository.refreshFromRemote(url)
      navState.update { state ->
        result.fold(
          onSuccess = { count ->
            state.copy(
              isRefreshing = false,
              bannerMessage = if (silent) null else strings.refreshSuccess(count),
            )
          },
          onFailure = { err ->
            state.copy(
              isRefreshing = false,
              bannerMessage = if (silent) null else strings.refreshFailed(err.message ?: "error"),
            )
          },
        )
      }
    }
  }

  fun dismissBanner() {
    navState.update { it.copy(bannerMessage = null) }
  }

  fun checkForUpdates() {
    if (navState.value.updateState is UpdateState.Checking ||
      navState.value.updateState is UpdateState.Downloading
    ) {
      return
    }
    viewModelScope.launch {
      navState.update { it.copy(updateState = UpdateState.Checking) }
      val result = updater.checkForUpdates()
      navState.update { it.copy(updateState = result) }
    }
  }

  fun downloadUpdate(context: Context, update: UpdateState.UpdateAvailable) {
    val downloadUrl = update.apkDownloadUrl
    if (downloadUrl.isNullOrBlank()) {
      updater.openReleasePage(context, update.releaseUrl)
      return
    }
    if (navState.value.updateState is UpdateState.Downloading) return
    val appContext = context.applicationContext
    viewModelScope.launch {
      navState.update {
        it.copy(
          updateState = UpdateState.Downloading(
            latestVersion = update.latestVersion,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = update.apkSizeBytes ?: 0L,
          ),
        )
      }
      val result = updater.downloadAndVerifyApk(
        context = appContext,
        downloadUrl = downloadUrl,
        expectedSizeBytes = update.apkSizeBytes,
      ) { pct, read, total ->
        navState.update {
          it.copy(
            updateState = UpdateState.Downloading(
              latestVersion = update.latestVersion,
              progressPercent = pct,
              downloadedBytes = read,
              totalBytes = total,
            ),
          )
        }
      }
      result.fold(
        onSuccess = { verified ->
          navState.update {
            it.copy(
              updateState = UpdateState.ReadyToInstall(
                latestVersion = update.latestVersion,
                apkPath = verified.file.absolutePath,
                archiveVersionName = verified.versionName,
                archiveVersionCode = verified.versionCode,
                fileSizeBytes = verified.fileSizeBytes,
              ),
            )
          }
        },
        onFailure = { err ->
          val isMismatch = err is OELiveUpdater.SignatureMismatchException ||
            err.message?.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE") == true
          navState.update {
            it.copy(
              updateState = UpdateState.Error(
                message = err.message ?: "APK verification failed",
                isSignatureMismatch = isMismatch,
              ),
            )
          }
        },
      )
    }
  }

  fun installReadyApk(context: Context, apkPath: String, latestVersion: String) {
    if (!updater.canInstallUnknownApps(context)) {
      navState.update {
        it.copy(
          updateState = UpdateState.PermissionRequired(
            latestVersion = latestVersion,
            apkPath = apkPath,
          ),
        )
      }
      updater.openUnknownAppsSettings(context)
      return
    }
    val launched = updater.launchApkInstaller(context, apkPath)
    if (!launched) {
      navState.update {
        it.copy(updateState = UpdateState.Error("Failed to launch Android package installer"))
      }
    }
  }

  fun openInstallPermissionSettings(context: Context) {
    updater.openUnknownAppsSettings(context)
  }

  fun openReleaseUrl(context: Context, url: String) {
    updater.openReleasePage(context, url)
  }

  private fun groupAndSortMatches(matches: List<MatchItem>): List<LeagueMatchGroup> {
    return matches
      .groupBy { it.leagueKey }
      .mapNotNull { (key, list) ->
        val league = LeagueCatalog.findByKey(key) ?: return@mapNotNull null
        LeagueMatchGroup(
          league = league,
          matches = sortWithinLeague(list),
        )
      }
      .sortedBy { it.league.priorityOrder }
  }

  private fun sortWithinLeague(matches: List<MatchItem>): List<MatchItem> =
    matches.sortedWith(
      compareBy<MatchItem> { it.status.sortOrder }
        .thenBy { it.kickoffTime24 }
        .thenBy { it.kickoffEpochMillis },
    )

  class Factory(
    private val repository: FixturesRepository,
    private val updater: OELiveUpdater,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return TvFixturesViewModel(repository, updater) as T
    }
  }
}
