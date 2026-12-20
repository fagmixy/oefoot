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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FixturesRepository
import com.example.data.local.FixturesDatabase
import com.example.data.local.SettingsStore
import com.example.data.model.AppLanguage
import com.example.data.remote.FixturesProvider
import com.example.data.update.OELiveUpdater
import com.example.ui.TvDestination
import com.example.ui.TvFixturesViewModel
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvTopNavBar
import com.example.ui.screens.TvLeaguesScreen
import com.example.ui.screens.TvMatchesScreen
import com.example.ui.screens.TvSettingsScreen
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
      OELiveApp(viewModel = viewModel)
    }
  }
}

@Composable
private fun OELiveApp(viewModel: TvFixturesViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = remember(state.settings.language) { stringsFor(state.settings.language) }
  val layoutDirection = if (state.settings.language == AppLanguage.AR) {
    LayoutDirection.Rtl
  } else {
    LayoutDirection.Ltr
  }
  val homeFocusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { homeFocusRequester.requestFocus() }
  }

  BackHandler(
    enabled = state.activeTab != TvDestination.HOME || state.selectedLeagueKey != null,
  ) {
    viewModel.handleBack()
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    OELiveTheme(darkTheme = state.settings.isDarkMode) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          TvTopNavBar(
            activeTab = state.activeTab,
            isDarkMode = state.settings.isDarkMode,
            favoriteCount = state.favoriteCount,
            isRefreshing = state.isRefreshing,
            strings = strings,
            homeFocusRequester = homeFocusRequester,
            onSelectTab = viewModel::selectTab,
            onToggleTheme = viewModel::toggleTheme,
            onOpenFavorites = viewModel::openFavoritesView,
            onRefresh = { viewModel.refreshFixtures(silent = false) },
          )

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
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                strings = strings,
                onSelectDay = viewModel::selectDay,
                onSetFilter = viewModel::setMatchesFilter,
                onToggleFavorite = viewModel::toggleFavorite,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
              )
              TvDestination.MATCHES -> TvMatchesScreen(
                state = state,
                isHomeMode = false,
                strings = strings,
                onSelectDay = viewModel::selectDay,
                onSetFilter = viewModel::setMatchesFilter,
                onToggleFavorite = viewModel::toggleFavorite,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
              )
              TvDestination.LEAGUES -> TvLeaguesScreen(
                state = state,
                strings = strings,
                onSelectLeague = viewModel::openLeague,
                onBackToGrid = viewModel::closeLeagueDetail,
                onToggleFavorite = viewModel::toggleFavorite,
              )
              TvDestination.SETTINGS -> TvSettingsScreen(
                state = state,
                strings = strings,
                onSetLanguage = viewModel::setLanguage,
                onSetDarkMode = viewModel::setDarkMode,
                onSetUse24Hour = viewModel::setUse24Hour,
                onSaveFixturesUrl = viewModel::saveFixturesUrl,
                onResetFixturesUrl = viewModel::resetFixturesUrl,
                onRefresh = { viewModel.refreshFixtures(silent = false) },
                onCheckForUpdates = viewModel::checkForUpdates,
                onDownloadUpdate = viewModel::downloadUpdate,
                onInstallReadyApk = viewModel::installReadyApk,
                onOpenInstallPermission = viewModel::openInstallPermissionSettings,
                onOpenReleaseUrl = viewModel::openReleaseUrl,
              )
            }
          }
        }
      }
    }
  }
}
