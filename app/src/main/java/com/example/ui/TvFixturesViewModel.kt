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
import com.example.data.model.LeagueEntry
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
  LIVE,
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
  val liveGroupedMatches: List<LeagueMatchGroup> = emptyList(),
  val visibleLeagues: List<LeagueEntry> = LeagueCatalog.visibleLeagues(emptyMap()),
  val leagueWindowMatches: List<MatchItem> = emptyList(),
  val leagueCounts: Map<String, Int> = emptyMap(),
  val leagueLogoUrls: Map<String, String> = emptyMap(),
  val liveCountNow: Int = 0,
  val favoriteCount: Int = 0,
  val featuredMatch: MatchItem? = null,
  val lastUpdatedEpochMillis: Long? = null,
  val feedSource: FeedSource = FeedSource.BUNDLED_SAMPLE,
  val isRefreshing: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
  val updateBannerDismissed: Boolean = false,
  val showExitDialog: Boolean = false,
)

private data class LocalNavState(
  val activeTab: TvDestination = TvDestination.HOME,
  val selectedDay: DayBucket = DayBucket.TODAY,
  val matchesFilter: MatchesFilter = MatchesFilter.ALL,
  val selectedLeagueKey: String? = null,
  val isRefreshing: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
  val updateBannerDismissed: Boolean = false,
  val showExitDialog: Boolean = false,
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

    // Strict 7-day rolling window & 32-league catalog filter
    val windowMatches = allFixtures.filter { match ->
      match.localDateCasablanca in validDateSet && LeagueCatalog.findByKey(match.leagueKey) != null
    }

    val leagueCounts = windowMatches.groupingBy { it.leagueKey }.eachCount()
    val leagueLogoUrls = buildMap {
      for (match in windowMatches) {
        val url = match.leagueLogoUrl
        if (!url.isNullOrBlank() && match.leagueKey !in this) {
          put(match.leagueKey, url)
        }
      }
    }
    // Leagues 1..24 always visible; 25..32 only visible when count > 0 in current 7-day window
    val visibleLeagues = LeagueCatalog.visibleLeagues(leagueCounts)
    val visibleKeySet = visibleLeagues.mapTo(mutableSetOf()) { it.leagueKey }

    val selectedDateStr = windowDates[nav.selectedDay] ?: windowDates.getValue(DayBucket.TODAY)
    val todayDateStr = windowDates.getValue(DayBucket.TODAY)

    val dayMatches = windowMatches.filter {
      it.localDateCasablanca == selectedDateStr && it.leagueKey in visibleKeySet
    }
    val filteredDayMatches = when {
      nav.activeTab == TvDestination.HOME -> dayMatches
      nav.matchesFilter == MatchesFilter.LIVE_ONLY -> dayMatches.filter { it.status == MatchStatus.LIVE }
      nav.matchesFilter == MatchesFilter.FAVORITES_ONLY ->
        dayMatches.filter { it.id in settings.favoriteMatchIds }
      else -> dayMatches
    }

    val liveMatchesAll = windowMatches.filter {
      it.status == MatchStatus.LIVE && it.leagueKey in visibleKeySet
    }
    val liveGrouped = groupAndSortMatches(liveMatchesAll)
    val grouped = groupAndSortMatches(filteredDayMatches)

    val leagueMatches = nav.selectedLeagueKey?.let { key ->
      sortWithinLeague(windowMatches.filter { it.leagueKey == key })
        .sortedBy { it.localDateCasablanca }
    } ?: emptyList()

    val todayMatchesSorted = groupAndSortMatches(
      windowMatches.filter { it.localDateCasablanca == todayDateStr },
    ).flatMap { it.matches }

    val featured = liveGrouped.flatMap { it.matches }.firstOrNull()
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
      liveGroupedMatches = liveGrouped,
      visibleLeagues = visibleLeagues,
      leagueWindowMatches = leagueMatches,
      leagueCounts = leagueCounts,
      leagueLogoUrls = leagueLogoUrls,
      liveCountNow = liveMatchesAll.size,
      favoriteCount = settings.favoriteMatchIds.size,
      featuredMatch = featured,
      lastUpdatedEpochMillis = metaPair.first,
      feedSource = metaPair.second,
      isRefreshing = nav.isRefreshing,
      bannerMessage = nav.bannerMessage,
      updateState = nav.updateState,
      updateBannerDismissed = nav.updateBannerDismissed,
      showExitDialog = nav.showExitDialog,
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
    // Automatic background check for GitHub Releases updates on startup
    viewModelScope.launch {
      checkForUpdates(silent = true)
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

  fun openWeekSchedule() {
    navState.update {
      it.copy(
        activeTab = TvDestination.MATCHES,
        matchesFilter = MatchesFilter.ALL,
        selectedDay = DayBucket.TODAY,
        selectedLeagueKey = null,
      )
    }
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

  fun handleBackPress() {
    val current = navState.value
    when {
      current.showExitDialog -> navState.update { it.copy(showExitDialog = false) }
      current.activeTab == TvDestination.LEAGUES && current.selectedLeagueKey != null -> closeLeagueDetail()
      current.activeTab != TvDestination.HOME -> selectTab(TvDestination.HOME)
      else -> navState.update { it.copy(showExitDialog = true) }
    }
  }

  fun dismissExitDialog() {
    navState.update { it.copy(showExitDialog = false) }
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

  fun refreshFixtures(silent: Boolean = false) {
    if (navState.value.isRefreshing) return
    val strings = stringsFor(uiState.value.settings.language)
    viewModelScope.launch {
      navState.update {
        it.copy(
          isRefreshing = true,
          bannerMessage = if (silent) it.bannerMessage else null,
        )
      }
      val result = repository.refreshFromRemote()
      navState.update { state ->
        result.fold(
          onSuccess = { count ->
            state.copy(
              isRefreshing = false,
              bannerMessage = if (silent) null else strings.refreshSuccess(count),
            )
          },
          onFailure = {
            state.copy(
              isRefreshing = false,
              bannerMessage = if (silent) null else strings.refreshFailed,
            )
          },
        )
      }
    }
  }

  fun dismissBanner() {
    navState.update { it.copy(bannerMessage = null) }
  }

  fun dismissUpdateBanner() {
    navState.update { it.copy(updateBannerDismissed = true) }
  }

  fun checkForUpdates(silent: Boolean = false) {
    if (navState.value.updateState is UpdateState.Checking ||
      navState.value.updateState is UpdateState.Downloading
    ) {
      return
    }
    viewModelScope.launch {
      if (!silent) {
        navState.update { it.copy(updateState = UpdateState.Checking, updateBannerDismissed = false) }
      }
      val result = updater.checkForUpdates()
      if (silent && result is UpdateState.Error) {
        return@launch
      }
      navState.update {
        it.copy(
          updateState = result,
          updateBannerDismissed = if (result is UpdateState.UpdateAvailable) false else it.updateBannerDismissed,
        )
      }
    }
  }

  fun downloadAndInstallUpdate(context: Context, update: UpdateState.UpdateAvailable) {
    val downloadUrl = update.apkDownloadUrl ?: return
    if (navState.value.updateState is UpdateState.Downloading) return
    val appContext = context.applicationContext
    viewModelScope.launch {
      navState.update {
        it.copy(
          updateBannerDismissed = false,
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
          // Directly prompt in-place APK installer without opening browser
          installReadyApk(context, verified.file.absolutePath, update.latestVersion)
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
