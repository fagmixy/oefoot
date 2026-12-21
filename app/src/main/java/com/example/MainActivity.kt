package com.example

import android.os.Bundle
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FixturesRepository
import com.example.data.local.FixturesDatabase
import com.example.data.local.SettingsStore
import com.example.data.model.AppLanguage
import com.example.data.model.UpdateState
import com.example.data.remote.FixturesProvider
import com.example.data.update.OELiveUpdater
import com.example.ui.TvDestination
import com.example.ui.TvFixturesViewModel
import com.example.ui.components.ExitConfirmationDialog
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvTopNavBar
import com.example.ui.screens.TvLeaguesScreen
import com.example.ui.screens.TvMatchesScreen
import com.example.ui.screens.TvSettingsScreen
import com.example.ui.screens.TvStandingsScreen
import com.example.ui.strings.stringsFor
import com.example.ui.theme.OELiveTheme
import com.example.ui.theme.OELiveThemeTokens

class MainActivity : ComponentActivity() {

  private lateinit var viewModel: TvFixturesViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = FixturesDatabase.getInstance(applicationContext)
    val settingsStore = SettingsStore(applicationContext)
    val provider = FixturesProvider(applicationContext)
    val repository = FixturesRepository(database.fixtureDao(), provider, settingsStore)
    val updater = OELiveUpdater()

    viewModel = ViewModelProvider(
      this,
      TvFixturesViewModel.Factory(repository, updater),
    )[TvFixturesViewModel::class.java]

    setContent {
      OELiveApp(
        viewModel = viewModel,
        onExitApp = { finish() },
      )
    }
  }
}

@Composable
private fun OELiveApp(
  viewModel: TvFixturesViewModel,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = remember(state.settings.language) { stringsFor(state.settings.language) }
  val layoutDirection = if (state.settings.language == AppLanguage.AR) {
    LayoutDirection.Rtl
  } else {
    LayoutDirection.Ltr
  }

  // Intercept Back globally: closes Exit dialog -> League detail -> Home -> opens Exit confirmation
  BackHandler(enabled = true) {
    viewModel.handleBackPress()
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    OELiveTheme(
      darkTheme = state.settings.isDarkMode,
      fontScalePreset = state.settings.fontScalePreset,
      fontColorPreset = state.settings.fontColorPreset,
      borderColorPreset = state.settings.borderColorPreset,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TvTopNavBar(
            activeTab = state.activeTab,
            isDarkMode = state.settings.isDarkMode,
            liveCountNow = state.liveCountNow,
            favoriteCount = state.favoriteCount,
            isRefreshing = state.isRefreshing,
            strings = strings,
            onSelectTab = viewModel::selectTab,
            onToggleTheme = viewModel::toggleTheme,
            onOpenFavorites = viewModel::openFavoritesView,
            onRefresh = { viewModel.refreshFixtures(silent = false) },
          )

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
                border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder),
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
                strings = strings,
                onSelectDay = viewModel::selectDay,
                onSetFilter = viewModel::setMatchesFilter,
                onToggleFavorite = viewModel::toggleFavorite,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
                onGoToWeekSchedule = viewModel::openWeekSchedule,
              )
              TvDestination.LEAGUES -> TvLeaguesScreen(
                state = state,
                strings = strings,
                onSelectLeague = viewModel::openLeague,
                onBackToGrid = viewModel::closeLeagueDetail,
                onToggleFavorite = viewModel::toggleFavorite,
              )
              TvDestination.STANDINGS -> TvStandingsScreen(
                state = state,
                strings = strings,
                onSelectLeague = viewModel::selectStandingsLeague,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
              )
              TvDestination.SETTINGS -> TvSettingsScreen(
                state = state,
                strings = strings,
                onSetLanguage = viewModel::setLanguage,
                onSetDarkMode = viewModel::setDarkMode,
                onSetUse24Hour = viewModel::setUse24Hour,
                onSetTimezone = viewModel::setTimezone,
                onSetFontScale = viewModel::setFontScale,
                onSetFontColor = viewModel::setFontColor,
                onSetBorderColor = viewModel::setBorderColor,
                onMoveSourceUp = viewModel::moveSourceUp,
                onMoveSourceDown = viewModel::moveSourceDown,
                onToggleSourceEnabled = viewModel::toggleSourceEnabled,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
                onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
                onDownloadUpdate = viewModel::downloadAndInstallUpdate,
                onInstallReadyApk = viewModel::installReadyApk,
                onOpenInstallPermission = viewModel::openInstallPermissionSettings,
              )
            }
          }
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
