package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FixturesRepository
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.DayBucket
import com.example.data.model.FeedSource
import com.example.data.model.FontColorPreset
import com.example.data.model.FontScalePreset
import com.example.data.model.LeagueCategory
import com.example.data.model.LeagueEntry
import com.example.data.model.LeagueMatchGroup
import com.example.data.model.LeagueStandings
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.MatchesFilter
import com.example.data.model.SignatureStatus
import com.example.data.model.TvSettings
import com.example.data.model.TvTimezoneOption
import com.example.data.model.UiLayoutMode
import com.example.data.model.UpdateState
import com.example.data.model.applyCustomLeagueOrder
import com.example.data.remote.BroadcastChannelsProvider
import com.example.data.remote.BroadcastChannelsState
import com.example.data.time.CasablancaTime
import com.example.data.update.OEFootUpdater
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
  val selectedLeagueCategory: LeagueCategory = LeagueCategory.ALL,
  val selectedStandingsLeagueKey: String? = null,
  val standingsList: List<LeagueStandings> = emptyList(),
  val isRefreshingStandings: Boolean = false,
  val allSourcesDisabled: Boolean = false,
  val dayWindowDates: Map<DayBucket, String> = CasablancaTime.windowDates(),
  val groupedMatches: List<LeagueMatchGroup> = emptyList(),
  val liveGroupedMatches: List<LeagueMatchGroup> = emptyList(),
  val visibleLeagues: List<LeagueEntry> = LeagueCatalog.leagues,
  val leagueWindowMatches: List<MatchItem> = emptyList(),
  val leagueCounts: Map<String, Int> = emptyMap(),
  val leagueLogoUrls: Map<String, String> = emptyMap(),
  val liveCountNow: Int = 0,
  val lastUpdatedEpochMillis: Long? = null,
  val feedSource: FeedSource = FeedSource.BUNDLED_SAMPLE,
  val isRefreshing: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
  val updateBannerDismissed: Boolean = false,
  val updateDialogDismissed: Boolean = false,
  val showExitDialog: Boolean = false,
  val selectedMatchForDetails: MatchItem? = null,
  val channelsState: BroadcastChannelsState = BroadcastChannelsState.Loading,
)

private data class LocalNavState(
  val activeTab: TvDestination = TvDestination.HOME,
  val selectedDay: DayBucket = DayBucket.TODAY,
  val matchesFilter: MatchesFilter = MatchesFilter.ALL,
  val selectedLeagueKey: String? = null,
  val selectedLeagueCategory: LeagueCategory = LeagueCategory.ALL,
  val selectedStandingsLeagueKey: String? = null,
  val isRefreshing: Boolean = false,
  val isRefreshingStandings: Boolean = false,
  val bannerMessage: String? = null,
  val updateState: UpdateState = UpdateState.Idle,
  val updateBannerDismissed: Boolean = false,
  val updateDialogDismissed: Boolean = false,
  val showExitDialog: Boolean = false,
  val selectedMatchForDetails: MatchItem? = null,
  val channelsState: BroadcastChannelsState = BroadcastChannelsState.Loading,
)

class TvFixturesViewModel(
  private val repository: FixturesRepository,
  private val updater: OEFootUpdater,
  private val channelsProvider: BroadcastChannelsProvider = BroadcastChannelsProvider(),
) : ViewModel() {

  private val navState = MutableStateFlow(LocalNavState())
  private var lastUpdateCheckEpochMs: Long = 0L
  private var cachedInstalledFingerprint: String? = null

  val uiState: StateFlow<TvUiState> = combine(
    repository.settingsFlow,
    repository.fixturesFlow,
    repository.standingsFlow,
    repository.cacheMetaFlow,
    navState,
  ) { settings, allFixtures, standingsList, metaPair, nav ->
    val tzId = settings.timezoneId
    val windowDates = CasablancaTime.windowDates(timezoneId = tzId)
    val validDateSet = windowDates.values.toSet()
    val allDisabled = settings.sourceConfigs.none { it.enabled }

    val nowMillis = System.currentTimeMillis()
    val orderedAllLeagues = applyCustomLeagueOrder(LeagueCatalog.leagues, settings.customLeagueOrder)
    val orderedLeagueMap = orderedAllLeagues.associateBy { it.leagueKey }

    // Apply user's source priority & ON/OFF toggles + timezone-aware date projection + stale-LIVE guard
    val resolvedFixtures = allFixtures.mapNotNull { raw ->
      val resolved = raw.resolveForSources(settings.sourceConfigs)?.withStaleLiveExpired(nowMillis)
        ?: return@mapNotNull null
      val league = orderedLeagueMap[resolved.leagueKey] ?: return@mapNotNull null
      val projectedDate = if (resolved.kickoffEpochMillis > 0L) {
        CasablancaTime.formatEpochDate(resolved.kickoffEpochMillis, tzId)
      } else {
        resolved.localDateCasablanca
      }
      resolved.copy(
        priorityOrder = league.priorityOrder,
        localDateCasablanca = projectedDate,
      )
    }

    // Strict 8-day rolling window (-1..+6) & verified catalog filter
    val windowMatches = resolvedFixtures.filter { match ->
      match.localDateCasablanca in validDateSet && match.leagueKey in orderedLeagueMap
    }

    val leagueCounts = windowMatches.groupingBy { it.leagueKey }.eachCount()
    val leagueLogoUrls = buildMap {
      for (match in windowMatches) {
        val url = match.leagueLogoUrl
        if (!url.isNullOrBlank() && match.leagueKey !in this) {
          put(match.leagueKey, url)
        }
      }
      for (st in standingsList) {
        val url = st.leagueLogoUrl
        if (!url.isNullOrBlank() && st.leagueKey !in this) {
          put(st.leagueKey, url)
        }
      }
    }

    // Expose ALL catalog leagues inside the Leagues tab (filtered by category pill, honoring custom order)
    val visibleLeagues = if (nav.selectedLeagueCategory == LeagueCategory.ALL) {
      orderedAllLeagues
    } else {
      orderedAllLeagues.filter { it.category == nav.selectedLeagueCategory }
    }

    val selectedDateStr = windowDates[nav.selectedDay] ?: windowDates.getValue(DayBucket.TODAY)
    val dayMatches = windowMatches.filter { it.localDateCasablanca == selectedDateStr }
    val filteredDayMatches = when {
      nav.activeTab == TvDestination.HOME -> dayMatches
      nav.matchesFilter == MatchesFilter.LIVE_ONLY -> dayMatches.filter { it.status == MatchStatus.LIVE }
      else -> dayMatches
    }

    val liveMatchesAll = windowMatches.filter { it.status == MatchStatus.LIVE }
    val liveGrouped = groupAndSortMatches(liveMatchesAll, orderedLeagueMap)
    val grouped = groupAndSortMatches(filteredDayMatches, orderedLeagueMap)

    val leagueMatches = nav.selectedLeagueKey?.let { key ->
      sortWithinLeague(windowMatches.filter { it.leagueKey == key })
        .sortedBy { it.localDateCasablanca }
    } ?: emptyList()

    val effectiveStandingsKey = nav.selectedStandingsLeagueKey
      ?.takeIf { key -> standingsList.any { it.leagueKey == key } }
      ?: standingsList.firstOrNull()?.leagueKey

    TvUiState(
      settings = settings,
      activeTab = nav.activeTab,
      selectedDay = nav.selectedDay,
      matchesFilter = nav.matchesFilter,
      selectedLeagueKey = nav.selectedLeagueKey,
      selectedLeagueCategory = nav.selectedLeagueCategory,
      selectedStandingsLeagueKey = effectiveStandingsKey,
      standingsList = standingsList,
      isRefreshingStandings = nav.isRefreshingStandings,
      allSourcesDisabled = allDisabled,
      dayWindowDates = windowDates,
      groupedMatches = grouped,
      liveGroupedMatches = liveGrouped,
      visibleLeagues = visibleLeagues,
      leagueWindowMatches = leagueMatches,
      leagueCounts = leagueCounts,
      leagueLogoUrls = leagueLogoUrls,
      liveCountNow = liveMatchesAll.size,
      lastUpdatedEpochMillis = metaPair.first,
      feedSource = metaPair.second,
      isRefreshing = nav.isRefreshing,
      bannerMessage = nav.bannerMessage,
      updateState = nav.updateState,
      updateBannerDismissed = nav.updateBannerDismissed,
      updateDialogDismissed = nav.updateDialogDismissed,
      showExitDialog = nav.showExitDialog,
      selectedMatchForDetails = nav.selectedMatchForDetails,
      channelsState = nav.channelsState,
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

  fun selectStandingsLeague(leagueKey: String) {
    navState.update { it.copy(selectedStandingsLeagueKey = leagueKey) }
  }

  fun selectLeagueCategory(category: LeagueCategory) {
    navState.update { it.copy(selectedLeagueCategory = category) }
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

  fun openLeague(leagueKey: String) {
    navState.update {
      it.copy(
        activeTab = TvDestination.LEAGUES,
        selectedLeagueKey = leagueKey,
        selectedStandingsLeagueKey = leagueKey,
      )
    }
  }

  fun closeLeagueDetail() {
    navState.update { it.copy(selectedLeagueKey = null) }
  }

  fun openMatchDetails(match: MatchItem) {
    navState.update {
      it.copy(
        selectedMatchForDetails = match,
        channelsState = BroadcastChannelsState.Loading,
      )
    }
    fetchChannelsForSelected(match, forceRefresh = false)
  }

  fun retryMatchChannels() {
    val match = navState.value.selectedMatchForDetails ?: return
    navState.update { it.copy(channelsState = BroadcastChannelsState.Loading) }
    fetchChannelsForSelected(match, forceRefresh = true)
  }

  fun dismissMatchDetails() {
    navState.update {
      it.copy(
        selectedMatchForDetails = null,
        channelsState = BroadcastChannelsState.Loading,
      )
    }
  }

  private fun fetchChannelsForSelected(match: MatchItem, forceRefresh: Boolean) {
    viewModelScope.launch {
      val result = channelsProvider.fetchChannelsForMatch(match, forceRefresh = forceRefresh)
      navState.update { state ->
        if (state.selectedMatchForDetails?.id == match.id) {
          state.copy(channelsState = result)
        } else {
          state
        }
      }
    }
  }

  fun handleBackPress() {
    val current = navState.value
    when {
      current.selectedMatchForDetails != null -> dismissMatchDetails()
      current.showExitDialog -> navState.update { it.copy(showExitDialog = false) }
      current.activeTab == TvDestination.LEAGUES && current.selectedLeagueKey != null -> closeLeagueDetail()
      current.activeTab != TvDestination.HOME -> selectTab(TvDestination.HOME)
      else -> navState.update { it.copy(showExitDialog = true) }
    }
  }

  fun dismissExitDialog() {
    navState.update { it.copy(showExitDialog = false) }
  }

  fun toggleTheme() {
    val target = !uiState.value.settings.isDarkMode
    viewModelScope.launch { repository.setDarkMode(target) }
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

  fun setTimezone(option: TvTimezoneOption) {
    viewModelScope.launch { repository.setTimezone(option) }
  }

  fun setTimezoneId(zoneId: String) {
    viewModelScope.launch { repository.setTimezoneId(zoneId) }
  }

  fun setFontScale(preset: FontScalePreset) {
    viewModelScope.launch { repository.setFontScale(preset) }
  }

  fun setFontSizePercent(percent: Int) {
    viewModelScope.launch { repository.setFontSizePercent(percent) }
  }

  fun setFontColor(preset: FontColorPreset) {
    viewModelScope.launch { repository.setFontColor(preset) }
  }

  fun setBorderColor(preset: BorderColorPreset) {
    viewModelScope.launch { repository.setBorderColor(preset) }
  }

  fun setBackgroundColor(preset: BackgroundColorPreset) {
    viewModelScope.launch { repository.setBackgroundColor(preset) }
  }

  fun setLayoutMode(mode: UiLayoutMode) {
    viewModelScope.launch { repository.setLayoutMode(mode) }
  }

  fun moveLeagueUp(leagueKey: String) {
    val baseKeys = LeagueCatalog.leagues.sortedBy { it.priorityOrder }.map { it.leagueKey }
    viewModelScope.launch { repository.moveLeague(leagueKey, -1, baseKeys) }
  }

  fun moveLeagueDown(leagueKey: String) {
    val baseKeys = LeagueCatalog.leagues.sortedBy { it.priorityOrder }.map { it.leagueKey }
    viewModelScope.launch { repository.moveLeague(leagueKey, +1, baseKeys) }
  }

  fun moveLeagueToTop(leagueKey: String) {
    val baseKeys = LeagueCatalog.leagues.sortedBy { it.priorityOrder }.map { it.leagueKey }
    viewModelScope.launch { repository.moveLeagueToTop(leagueKey, baseKeys) }
  }

  fun resetLeagueOrder() {
    viewModelScope.launch { repository.resetLeagueOrder() }
  }

  fun saveCustomLeagueOrder(orderedKeys: List<String>) {
    viewModelScope.launch { repository.saveCustomLeagueOrder(orderedKeys) }
  }

  fun moveSourceUp(sourceId: String) {
    viewModelScope.launch { repository.moveSource(sourceId, -1) }
  }

  fun moveSourceDown(sourceId: String) {
    viewModelScope.launch { repository.moveSource(sourceId, +1) }
  }

  fun toggleSourceEnabled(sourceId: String) {
    viewModelScope.launch { repository.toggleSourceEnabled(sourceId) }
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

  fun refreshLiveTodayOnly() {
    if (navState.value.isRefreshing) return
    viewModelScope.launch {
      repository.refreshLiveTodayOnly()
    }
  }

  fun refreshStandings() {
    if (navState.value.isRefreshingStandings) return
    viewModelScope.launch {
      navState.update { it.copy(isRefreshingStandings = true) }
      repository.refreshStandingsOnly()
      navState.update { it.copy(isRefreshingStandings = false) }
    }
  }

  fun dismissBanner() {
    navState.update { it.copy(bannerMessage = null) }
  }

  fun dismissUpdateBanner() {
    navState.update { it.copy(updateBannerDismissed = true) }
  }

  fun dismissUpdateDialog() {
    navState.update { it.copy(updateDialogDismissed = true) }
  }

  fun setInstalledSignatureFingerprint(fingerprint: String?) {
    val normalized = OEFootUpdater.normalizeSha256(fingerprint) ?: return
    if (cachedInstalledFingerprint == normalized) return
    cachedInstalledFingerprint = normalized
    navState.update { state ->
      val current = state.updateState
      if (current is UpdateState.UpdateAvailable) {
        state.copy(
          updateState = current.copy(
            installedFingerprint = normalized,
            signatureStatus = OEFootUpdater.compareFingerprints(normalized, current.expectedFingerprint),
          ),
        )
      } else {
        state
      }
    }
  }

  fun checkForUpdatesIfStale(installedFingerprint: String? = null) {
    if (!installedFingerprint.isNullOrBlank()) {
      setInstalledSignatureFingerprint(installedFingerprint)
    }
    val now = System.currentTimeMillis()
    if (now - lastUpdateCheckEpochMs >= UPDATE_CHECK_INTERVAL_MS) {
      checkForUpdates(silent = true, installedFingerprint = cachedInstalledFingerprint)
    }
  }

  fun checkForUpdates(silent: Boolean = false, installedFingerprint: String? = null) {
    if (!installedFingerprint.isNullOrBlank()) {
      setInstalledSignatureFingerprint(installedFingerprint)
    }
    if (navState.value.updateState is UpdateState.Checking ||
      navState.value.updateState is UpdateState.Downloading
    ) {
      return
    }
    lastUpdateCheckEpochMs = System.currentTimeMillis()
    viewModelScope.launch {
      if (!silent) {
        navState.update {
          it.copy(
            updateState = UpdateState.Checking,
            updateBannerDismissed = false,
            updateDialogDismissed = false,
          )
        }
      }
      val result = updater.checkForUpdates(cachedInstalledFingerprint)
      if (silent && result is UpdateState.Error) {
        return@launch
      }
      navState.update {
        it.copy(
          updateState = result,
          updateBannerDismissed = if (result is UpdateState.UpdateAvailable) false else it.updateBannerDismissed,
          updateDialogDismissed = if (result is UpdateState.UpdateAvailable) false else it.updateDialogDismissed,
        )
      }
    }
  }

  fun downloadAndInstallUpdate(context: Context, update: UpdateState.UpdateAvailable) {
    val installedFp = update.installedFingerprint
      ?: cachedInstalledFingerprint
      ?: OEFootUpdater.getInstalledSignatureFingerprint(context).also { cachedInstalledFingerprint = it }
    if (update.signatureStatus == SignatureStatus.MISMATCH ||
      OEFootUpdater.compareFingerprints(installedFp, update.expectedFingerprint) == SignatureStatus.MISMATCH
    ) {
      navState.update {
        it.copy(
          updateState = UpdateState.Error(
            message = "INSTALL_FAILED_UPDATE_INCOMPATIBLE",
            isSignatureMismatch = true,
            installedFingerprint = installedFp,
            archiveFingerprint = update.expectedFingerprint,
          ),
        )
      }
      return
    }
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
          if (verified.packageName != appContext.packageName) {
            navState.update {
              it.copy(
                updateState = UpdateState.Error(
                  message = "Package mismatch: ${verified.packageName}",
                  isPackageMismatch = true,
                  installedPackageName = appContext.packageName,
                  archivePackageName = verified.packageName,
                ),
              )
            }
            return@fold
          }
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
          installReadyApk(context, verified.file.absolutePath, update.latestVersion)
        },
        onFailure = { err ->
          val packageMismatchErr = err as? OEFootUpdater.PackageMismatchException
          val isPackageMismatch = packageMismatchErr != null ||
            err.message?.contains("Package mismatch", ignoreCase = true) == true
          val sigMismatchErr = if (isPackageMismatch) null else err as? OEFootUpdater.SignatureMismatchException
          val isSigMismatch = !isPackageMismatch && (
            sigMismatchErr != null ||
              err.message?.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE") == true
            )
          navState.update {
            it.copy(
              updateState = UpdateState.Error(
                message = err.message ?: "APK verification failed",
                isSignatureMismatch = isSigMismatch,
                isPackageMismatch = isPackageMismatch,
                installedFingerprint = sigMismatchErr?.installedFingerprint ?: installedFp,
                archiveFingerprint = sigMismatchErr?.archiveFingerprint ?: update.expectedFingerprint,
                installedPackageName = packageMismatchErr?.installedPackageName
                  ?: if (isPackageMismatch) appContext.packageName else null,
                archivePackageName = packageMismatchErr?.archivePackageName,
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

  private fun groupAndSortMatches(
    matches: List<MatchItem>,
    leagueMap: Map<String, LeagueEntry>,
  ): List<LeagueMatchGroup> {
    return matches
      .groupBy { it.leagueKey }
      .mapNotNull { (key, list) ->
        val league = leagueMap[key] ?: LeagueCatalog.findByKey(key) ?: return@mapNotNull null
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
        .thenBy { it.kickoffEpochMillis }
        .thenBy { it.kickoffTime24 },
    )

  class Factory(
    private val repository: FixturesRepository,
    private val updater: OEFootUpdater,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return TvFixturesViewModel(repository, updater) as T
    }
  }

  companion object {
    private const val UPDATE_CHECK_INTERVAL_MS = 10L * 60L * 1000L
  }
}
