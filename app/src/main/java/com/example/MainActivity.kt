package com.example

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.data.FixturesRepository
import com.example.data.local.FixturesDatabase
import com.example.data.local.SettingsStore
import com.example.data.model.AppLanguage
import com.example.data.model.NetworkStatus
import com.example.data.model.UiLayoutMode
import com.example.data.model.UpdateState
import com.example.data.network.rememberNetworkStatus
import com.example.data.remote.FixturesProvider
import com.example.data.time.CasablancaTime
import com.example.data.update.OEFootUpdater
import com.example.ui.TvDestination
import com.example.ui.TvFixturesViewModel
import com.example.ui.components.ExitConfirmationDialog
import com.example.ui.components.NetworkStatusDialog
import com.example.ui.components.OEFootBrandMark
import com.example.ui.components.TopClockChip
import com.example.ui.components.TopNetworkBadge
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvTopNavBar
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.tvSingleClick
import com.example.ui.screens.TvLeaguesScreen
import com.example.ui.screens.TvMatchesScreen
import com.example.ui.screens.TvSettingsScreen
import com.example.ui.screens.TvStandingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.strings.stringsFor
import com.example.ui.theme.OEFootTheme
import com.example.ui.theme.OEFootThemeTokens

class MainActivity : ComponentActivity() {

  private lateinit var viewModel: TvFixturesViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = FixturesDatabase.getInstance(applicationContext)
    val settingsStore = SettingsStore(applicationContext)
    val provider = FixturesProvider(applicationContext)
    val repository = FixturesRepository(database.fixtureDao(), provider, settingsStore)
    val updater = OEFootUpdater()

    viewModel = ViewModelProvider(
      this,
      TvFixturesViewModel.Factory(repository, updater),
    )[TvFixturesViewModel::class.java]

    setContent {
      OEFootApp(
        viewModel = viewModel,
        onApplyOrientation = { isPhone ->
          requestedOrientation = if (isPhone) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
          } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
          }
        },
        onExitApp = { finish() },
      )
    }
  }
}

private fun isTelevisionDevice(context: Context): Boolean {
  val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
  val isTvUiMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
  val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
  return isTvUiMode || hasLeanback
}

@Composable
private fun OEFootApp(
  viewModel: TvFixturesViewModel,
  onApplyOrientation: (Boolean) -> Unit,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isTvDevice = remember(context) { isTelevisionDevice(context) }
  val installedFingerprint = remember(context) { OEFootUpdater.getInstalledSignatureFingerprint(context) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = remember(state.settings.language) { stringsFor(state.settings.language) }
  val layoutDirection = if (state.settings.language == AppLanguage.AR) {
    LayoutDirection.Rtl
  } else {
    LayoutDirection.Ltr
  }
  val effectiveLayoutMode = state.settings.layoutMode.resolveForDevice(isTvDevice)
  val isPhoneLayout = effectiveLayoutMode == UiLayoutMode.PHONE
  val use24Hour = state.settings.use24HourFormat
  val networkStatus by rememberNetworkStatus()
  var showNetworkDialog by remember { mutableStateOf(false) }

  // Live clock synchronized to active timezone and 12h/24h setting
  var currentClockText by remember(state.settings.timezoneId, use24Hour) {
    mutableStateOf(
      CasablancaTime.formatEpochTime(
        epochMillis = System.currentTimeMillis(),
        use24Hour = use24Hour,
        timezoneId = state.settings.timezoneId,
      ),
    )
  }
  LaunchedEffect(lifecycleOwner, state.settings.timezoneId, use24Hour) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (isActive) {
        currentClockText = CasablancaTime.formatEpochTime(
          epochMillis = System.currentTimeMillis(),
          use24Hour = use24Hour,
          timezoneId = state.settings.timezoneId,
        )
        delay(5_000L)
      }
    }
  }

  // Strictly lock Phone layout to Portrait and TV layout to Sensor Landscape
  LaunchedEffect(isPhoneLayout) {
    onApplyOrientation(isPhoneLayout)
  }

  LaunchedEffect(installedFingerprint) {
    viewModel.setInstalledSignatureFingerprint(installedFingerprint)
  }

  // Automatically re-check for newer GitHub Releases when returning to foreground (throttled)
  DisposableEffect(lifecycleOwner, installedFingerprint) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.checkForUpdatesIfStale(installedFingerprint)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Automatically refresh live/today/tomorrow fixtures every 60 seconds while foregrounded
  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (isActive) {
        delay(60_000L)
        viewModel.refreshLiveTodayOnly()
      }
    }
  }

  // Intercept Back globally: closes Network dialog -> Exit dialog -> League detail -> Home -> opens Exit confirmation
  BackHandler(enabled = true) {
    if (showNetworkDialog) {
      showNetworkDialog = false
    } else {
      viewModel.handleBackPress()
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    OEFootTheme(
      darkTheme = state.settings.isDarkMode,
      fontScalePreset = state.settings.fontScalePreset,
      fontScaleFloat = state.settings.effectiveFontScale,
      fontColorPreset = state.settings.fontColorPreset,
      borderColorPreset = state.settings.borderColorPreset,
      backgroundColorPreset = state.settings.backgroundColorPreset,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(
                horizontal = if (isPhoneLayout) 12.dp else 20.dp,
                vertical = if (isPhoneLayout) 6.dp else 10.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(if (isPhoneLayout) 8.dp else 10.dp),
          ) {
            if (isPhoneLayout) {
              PhoneTopHeader(
                isDarkMode = state.settings.isDarkMode,
                liveCountNow = state.liveCountNow,
                favoriteCount = state.favoriteCount,
                isRefreshing = state.isRefreshing,
                currentClock24 = currentClockText,
                networkStatus = networkStatus,
                strings = strings,
                onToggleTheme = viewModel::toggleTheme,
                onOpenFavorites = viewModel::openFavoritesView,
                onOpenNetworkDialog = { showNetworkDialog = true },
                onRefresh = { viewModel.refreshFixtures(silent = false) },
              )
            } else {
              TvTopNavBar(
                activeTab = state.activeTab,
                isDarkMode = state.settings.isDarkMode,
                liveCountNow = state.liveCountNow,
                favoriteCount = state.favoriteCount,
                isRefreshing = state.isRefreshing,
                currentClock24 = currentClockText,
                networkStatus = networkStatus,
                strings = strings,
                onSelectTab = viewModel::selectTab,
                onToggleTheme = viewModel::toggleTheme,
                onOpenFavorites = viewModel::openFavoritesView,
                onOpenNetworkDialog = { showNetworkDialog = true },
                onRefresh = { viewModel.refreshFixtures(silent = false) },
              )
            }

            // Non-blocking top auto-update banner (detected automatically on launch)
            val updateState = state.updateState
            val showUpdateBanner = !state.updateBannerDismissed &&
              (updateState is UpdateState.UpdateAvailable ||
                updateState is UpdateState.Downloading ||
                updateState is UpdateState.ReadyToInstall)

            AnimatedVisibility(
              visible = showUpdateBanner,
              enter = fadeIn(),
              exit = fadeOut(),
            ) {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("auto_update_banner"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    val bannerText = when (updateState) {
                      is UpdateState.UpdateAvailable -> strings.settingsUpdateBannerText(updateState.latestVersion)
                      is UpdateState.Downloading -> strings.settingsDownloadingPercent(updateState.progressPercent)
                      is UpdateState.ReadyToInstall -> strings.settingsVerifiedApk(
                        updateState.archiveVersionName,
                        updateState.archiveVersionCode,
                      )
                      else -> ""
                    }
                    Text(
                      text = bannerText,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      when (updateState) {
                        is UpdateState.UpdateAvailable -> {
                          if (!updateState.apkDownloadUrl.isNullOrBlank()) {
                            TvActionButton(
                              label = strings.settingsUpdateNowAction,
                              icon = Icons.Outlined.CloudDownload,
                              isPrimary = true,
                              onClick = { viewModel.downloadAndInstallUpdate(context, updateState) },
                              modifier = Modifier.testTag("update_banner_action_button"),
                            )
                          }
                        }
                        is UpdateState.ReadyToInstall -> {
                          TvActionButton(
                            label = strings.settingsInstallNow,
                            isPrimary = true,
                            onClick = {
                              viewModel.installReadyApk(context, updateState.apkPath, updateState.latestVersion)
                            },
                            modifier = Modifier.testTag("update_banner_install_button"),
                          )
                        }
                        else -> Unit
                      }
                      TvActionButton(
                        label = strings.dismiss,
                        onClick = viewModel::dismissUpdateBanner,
                        modifier = Modifier.testTag("update_banner_dismiss_button"),
                      )
                    }
                  }
                  if (updateState is UpdateState.Downloading) {
                    LinearProgressIndicator(
                      progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
                      modifier = Modifier.fillMaxWidth(),
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = state.bannerMessage != null,
              enter = fadeIn(),
              exit = fadeOut(),
            ) {
              state.bannerMessage?.let { msg ->
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_banner"),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, OEFootThemeTokens.colors.cardBorder),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = msg,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f),
                    )
                    TvActionButton(
                      label = strings.dismiss,
                      onClick = viewModel::dismissBanner,
                      modifier = Modifier.testTag("dismiss_banner_button"),
                    )
                  }
                }
              }
            }

            Crossfade(
              targetState = state.activeTab,
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              label = "tv_tab_transition",
            ) { destination ->
              when (destination) {
                TvDestination.HOME -> TvMatchesScreen(
                  state = state,
                  isHomeMode = true,
                  isLiveOnlyMode = false,
                  isPhoneLayout = isPhoneLayout,
                  strings = strings,
                  onSelectDay = viewModel::selectDay,
                  onSetFilter = viewModel::setMatchesFilter,
                  onToggleFavorite = viewModel::toggleFavorite,
                  onRefresh = { viewModel.refreshFixtures(silent = false) },
                  onGoToWeekSchedule = viewModel::openWeekSchedule,
                )
                TvDestination.LIVE -> TvMatchesScreen(
                  state = state,
                  isHomeMode = false,
                  isLiveOnlyMode = true,
                  isPhoneLayout = isPhoneLayout,
                  strings = strings,
                  onSelectDay = viewModel::selectDay,
                  onSetFilter = viewModel::setMatchesFilter,
                  onToggleFavorite = viewModel::toggleFavorite,
                  onRefresh = { viewModel.refreshFixtures(silent = false) },
                  onGoToWeekSchedule = viewModel::openWeekSchedule,
                )
                TvDestination.MATCHES -> TvMatchesScreen(
                  state = state,
                  isHomeMode = false,
                  isLiveOnlyMode = false,
                  isPhoneLayout = isPhoneLayout,
                  strings = strings,
                  onSelectDay = viewModel::selectDay,
                  onSetFilter = viewModel::setMatchesFilter,
                  onToggleFavorite = viewModel::toggleFavorite,
                  onRefresh = { viewModel.refreshFixtures(silent = false) },
                  onGoToWeekSchedule = viewModel::openWeekSchedule,
                )
                TvDestination.LEAGUES -> TvLeaguesScreen(
                  state = state,
                  isPhoneLayout = isPhoneLayout,
                  strings = strings,
                  onSelectCategory = viewModel::selectLeagueCategory,
                  onSelectLeague = viewModel::openLeague,
                  onBackToGrid = viewModel::closeLeagueDetail,
                  onToggleFavorite = viewModel::toggleFavorite,
                  onSaveCustomLeagueOrder = viewModel::saveCustomLeagueOrder,
                  onResetLeagueOrder = viewModel::resetLeagueOrder,
                )
                TvDestination.STANDINGS -> TvStandingsScreen(
                  state = state,
                  isPhoneLayout = isPhoneLayout,
                  strings = strings,
                  onSelectLeague = viewModel::selectStandingsLeague,
                  onRefresh = viewModel::refreshStandings,
                )
                TvDestination.SETTINGS -> TvSettingsScreen(
                  state = state,
                  isPhoneLayout = isPhoneLayout,
                  isTvDevice = isTvDevice,
                  strings = strings,
                  onSetLanguage = viewModel::setLanguage,
                  onSetDarkMode = viewModel::setDarkMode,
                  onSetUse24Hour = viewModel::setUse24Hour,
                  onSetTimezoneId = viewModel::setTimezoneId,
                  onSetFontSizePercent = viewModel::setFontSizePercent,
                  onSetFontColor = viewModel::setFontColor,
                  onSetBorderColor = viewModel::setBorderColor,
                  onSetBackgroundColor = viewModel::setBackgroundColor,
                  onSetLayoutMode = viewModel::setLayoutMode,
                  onMoveSourceUp = viewModel::moveSourceUp,
                  onMoveSourceDown = viewModel::moveSourceDown,
                  onToggleSourceEnabled = viewModel::toggleSourceEnabled,
                  onRefresh = { viewModel.refreshFixtures(silent = false) },
                  onCheckForUpdates = {
                    viewModel.checkForUpdates(
                      silent = false,
                      installedFingerprint = installedFingerprint,
                    )
                  },
                  onDownloadUpdate = viewModel::downloadAndInstallUpdate,
                  onInstallReadyApk = viewModel::installReadyApk,
                  onOpenInstallPermission = viewModel::openInstallPermissionSettings,
                )
              }
            }
          }

          if (isPhoneLayout) {
            PhoneBottomNavBar(
              activeTab = state.activeTab,
              liveCountNow = state.liveCountNow,
              strings = strings,
              onSelectTab = viewModel::selectTab,
            )
          }
        }

        val pendingUpdate = state.updateState
        if (pendingUpdate is UpdateState.UpdateAvailable && !state.updateDialogDismissed) {
          UpdateAvailableDialog(
            update = pendingUpdate,
            strings = strings,
            onUpdateNow = {
              viewModel.dismissUpdateDialog()
              viewModel.downloadAndInstallUpdate(context, pendingUpdate)
            },
            onDismissLater = viewModel::dismissUpdateDialog,
          )
        }

        if (showNetworkDialog) {
          NetworkStatusDialog(
            status = networkStatus,
            isRefreshing = state.isRefreshing,
            strings = strings,
            onRefresh = { viewModel.refreshFixtures(silent = false) },
            onOpenWifiSettings = {
              runCatching {
                context.startActivity(
                  Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
              }.onFailure {
                runCatching {
                  context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                  )
                }
              }
            },
            onDismiss = { showNetworkDialog = false },
          )
        }

        if (state.showExitDialog) {
          ExitConfirmationDialog(
            strings = strings,
            onConfirmExit = onExitApp,
            onDismiss = viewModel::dismissExitDialog,
          )
        }
      }
    }
  }
}

@Composable
private fun PhoneTopHeader(
  isDarkMode: Boolean,
  liveCountNow: Int,
  favoriteCount: Int,
  isRefreshing: Boolean,
  currentClock24: String,
  networkStatus: NetworkStatus,
  strings: AppStrings,
  onToggleTheme: () -> Unit,
  onOpenFavorites: () -> Unit,
  onOpenNetworkDialog: () -> Unit,
  onRefresh: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("phone_top_header"),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OEFootBrandMark(modifier = Modifier.testTag("phone_brand_logo"))
        TopClockChip(
          time24 = currentClock24,
          compact = true,
          modifier = Modifier.testTag("phone_clock_chip"),
        )
        if (liveCountNow > 0) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = semantic.liveSurface,
            border = BorderStroke(1.dp, semantic.livePulse.copy(alpha = 0.5f)),
          ) {
            Text(
              text = strings.liveNowCount(liveCountNow),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              color = semantic.livePulse,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopNetworkBadge(
          status = networkStatus,
          contentDescription = if (networkStatus.isConnected) strings.networkOnline else strings.networkOffline,
          onClick = onOpenNetworkDialog,
          modifier = Modifier.testTag("phone_network_button"),
        )
        CompactHeaderAction(
          icon = Icons.Rounded.Favorite,
          contentDescription = strings.filterFavorites,
          tint = if (favoriteCount > 0) semantic.favoriteGold else semantic.primaryTextColor,
          onClick = onOpenFavorites,
          modifier = Modifier.testTag("phone_favorites_button"),
        )
        CompactHeaderAction(
          icon = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
          contentDescription = strings.settingsTheme,
          tint = semantic.primaryTextColor,
          onClick = onToggleTheme,
          modifier = Modifier.testTag("phone_theme_toggle"),
        )
        CompactHeaderAction(
          icon = Icons.Outlined.Refresh,
          contentDescription = strings.refreshNow,
          tint = semantic.primaryTextColor,
          isLoading = isRefreshing,
          onClick = onRefresh,
          modifier = Modifier.testTag("phone_refresh_button"),
        )
      }
    }
  }
}

@Composable
private fun CompactHeaderAction(
  icon: ImageVector,
  contentDescription: String,
  tint: Color,
  isLoading: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val semantic = OEFootThemeTokens.colors
  Surface(
    modifier = modifier
      .size(48.dp)
      .tvSingleClick(
        enabled = !isLoading,
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      )
      .semantics { this.contentDescription = contentDescription },
    shape = CircleShape,
    color = if (isFocused) semantic.surfaceElevated else Color.Transparent,
    border = if (isFocused) {
      BorderStroke(2.dp, semantic.focusRing)
    } else {
      BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.5f))
    },
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = semantic.focusRing,
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (isFocused) semantic.focusRing else tint,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun PhoneBottomNavBar(
  activeTab: TvDestination,
  liveCountNow: Int,
  strings: AppStrings,
  onSelectTab: (TvDestination) -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("phone_bottom_nav"),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PhoneBottomNavItem(
        label = strings.tabHome,
        icon = Icons.Rounded.Home,
        selected = activeTab == TvDestination.HOME,
        onClick = { onSelectTab(TvDestination.HOME) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_home"),
      )
      PhoneBottomNavItem(
        label = strings.tabLive,
        icon = Icons.Rounded.LiveTv,
        selected = activeTab == TvDestination.LIVE,
        showLiveDot = liveCountNow > 0,
        onClick = { onSelectTab(TvDestination.LIVE) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_live"),
      )
      PhoneBottomNavItem(
        label = strings.tabMatches,
        icon = Icons.Rounded.SportsSoccer,
        selected = activeTab == TvDestination.MATCHES,
        onClick = { onSelectTab(TvDestination.MATCHES) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_matches"),
      )
      PhoneBottomNavItem(
        label = strings.tabLeagues,
        icon = Icons.Rounded.EmojiEvents,
        selected = activeTab == TvDestination.LEAGUES,
        onClick = { onSelectTab(TvDestination.LEAGUES) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_leagues"),
      )
      PhoneBottomNavItem(
        label = strings.tabStandings,
        icon = Icons.Rounded.FormatListNumbered,
        selected = activeTab == TvDestination.STANDINGS,
        onClick = { onSelectTab(TvDestination.STANDINGS) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_standings"),
      )
      PhoneBottomNavItem(
        label = strings.tabSettings,
        icon = Icons.Rounded.Settings,
        selected = activeTab == TvDestination.SETTINGS,
        onClick = { onSelectTab(TvDestination.SETTINGS) },
        modifier = Modifier
          .weight(1f)
          .testTag("phone_nav_settings"),
      )
    }
  }
}

@Composable
private fun PhoneBottomNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  showLiveDot: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val semantic = OEFootThemeTokens.colors
  val fg = if (selected || isFocused) semantic.primaryTextColor else semantic.primaryTextColor.copy(alpha = 0.68f)

  Surface(
    modifier = modifier
      .heightIn(min = 52.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      ),
    shape = RoundedCornerShape(10.dp),
    color = Color.Transparent,
    border = if (isFocused) BorderStroke(2.dp, semantic.focusRing) else null,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Column(
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Box {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) semantic.focusRing else fg,
            modifier = Modifier.size(20.dp),
          )
          if (showLiveDot) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(7.dp)
                .clip(CircleShape)
                .background(semantic.livePulse),
            )
          }
        }
        Text(
          text = label,
          color = fg,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = (10.5f * semantic.fontScale).coerceAtMost(13f).sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 2.dp)
            .width(22.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(semantic.focusRing),
        )
      }
    }
  }
}
