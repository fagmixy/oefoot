package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.model.UpdateState
import com.example.data.time.CasablancaTime
import com.example.ui.TvUiState
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OELiveThemeTokens
import java.util.Locale

@Composable
fun TvSettingsScreen(
  state: TvUiState,
  strings: AppStrings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetDarkMode: (Boolean) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  onSaveFixturesUrl: (String) -> Unit,
  onResetFixturesUrl: () -> Unit,
  onRefresh: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onDownloadUpdate: (android.content.Context, UpdateState.UpdateAvailable) -> Unit,
  onInstallReadyApk: (android.content.Context, String, String) -> Unit,
  onOpenInstallPermission: (android.content.Context) -> Unit,
  onOpenReleaseUrl: (android.content.Context, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var urlDraft by remember { mutableStateOf(state.settings.fixturesUrl) }

  LaunchedEffect(state.settings.fixturesUrl) {
    urlDraft = state.settings.fixturesUrl
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_settings"),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "settings_header") {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = strings.settingsAboutTvOnly,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "preferences_grid") {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PreferencesCard(
              state = state,
              strings = strings,
              onSetLanguage = onSetLanguage,
              onSetDarkMode = onSetDarkMode,
              onSetUse24Hour = onSetUse24Hour,
              modifier = Modifier.weight(1f),
            )
            UpdatesCard(
              updateState = state.updateState,
              strings = strings,
              onCheckForUpdates = onCheckForUpdates,
              onDownloadUpdate = { update -> onDownloadUpdate(context, update) },
              onInstallReadyApk = { path, ver -> onInstallReadyApk(context, path, ver) },
              onOpenInstallPermission = { onOpenInstallPermission(context) },
              onOpenReleaseUrl = { url -> onOpenReleaseUrl(context, url) },
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PreferencesCard(
              state = state,
              strings = strings,
              onSetLanguage = onSetLanguage,
              onSetDarkMode = onSetDarkMode,
              onSetUse24Hour = onSetUse24Hour,
              modifier = Modifier.fillMaxWidth(),
            )
            UpdatesCard(
              updateState = state.updateState,
              strings = strings,
              onCheckForUpdates = onCheckForUpdates,
              onDownloadUpdate = { update -> onDownloadUpdate(context, update) },
              onInstallReadyApk = { path, ver -> onInstallReadyApk(context, path, ver) },
              onOpenInstallPermission = { onOpenInstallPermission(context) },
              onOpenReleaseUrl = { url -> onOpenReleaseUrl(context, url) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    item(key = "source_card") {
      SettingsSurfaceCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.settingsSourceTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = strings.sourceLabel(state.feedSource),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }

          OutlinedTextField(
            value = urlDraft,
            onValueChange = { urlDraft = it },
            label = { Text(strings.settingsSourceHint) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_url_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              TvActionButton(
                label = strings.settingsSaveUrl,
                icon = Icons.Outlined.Save,
                isPrimary = true,
                onClick = { onSaveFixturesUrl(urlDraft) },
                modifier = Modifier.testTag("settings_save_url_button"),
              )
              TvActionButton(
                label = strings.settingsResetUrl,
                onClick = onResetFixturesUrl,
                modifier = Modifier.testTag("settings_reset_url_button"),
              )
              TvActionButton(
                label = if (state.isRefreshing) strings.refreshing else strings.refreshNow,
                icon = Icons.Outlined.Refresh,
                isLoading = state.isRefreshing,
                onClick = onRefresh,
                modifier = Modifier.testTag("settings_refresh_button"),
              )
            }

            val formattedSync = CasablancaTime.formatLastUpdated(
              state.lastUpdatedEpochMillis,
              state.settings.language,
              state.settings.use24HourFormat,
            )
            Text(
              text = "${strings.lastUpdatedLabel}: $formattedSync",
              style = BadgeMonoStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PreferencesCard(
  state: TvUiState,
  strings: AppStrings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetDarkMode: (Boolean) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  SettingsSurfaceCard(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsLanguage,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TvFilterPill(
            label = strings.settingsArabic,
            selected = state.settings.language == AppLanguage.AR,
            onClick = { onSetLanguage(AppLanguage.AR) },
            modifier = Modifier.testTag("settings_lang_ar"),
          )
          TvFilterPill(
            label = strings.settingsEnglish,
            selected = state.settings.language == AppLanguage.EN,
            onClick = { onSetLanguage(AppLanguage.EN) },
            modifier = Modifier.testTag("settings_lang_en"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsTheme,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TvFilterPill(
            label = strings.settingsDark,
            selected = state.settings.isDarkMode,
            onClick = { onSetDarkMode(true) },
            modifier = Modifier.testTag("settings_theme_dark"),
          )
          TvFilterPill(
            label = strings.settingsLight,
            selected = !state.settings.isDarkMode,
            onClick = { onSetDarkMode(false) },
            modifier = Modifier.testTag("settings_theme_light"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsTimeFormat,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TvFilterPill(
            label = strings.settings24h,
            selected = state.settings.use24HourFormat,
            onClick = { onSetUse24Hour(true) },
            modifier = Modifier.testTag("settings_time_24h"),
          )
          TvFilterPill(
            label = strings.settings12h,
            selected = !state.settings.use24HourFormat,
            onClick = { onSetUse24Hour(false) },
            modifier = Modifier.testTag("settings_time_12h"),
          )
        }
        Text(
          text = strings.settingsTimezoneNote,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun UpdatesCard(
  updateState: UpdateState,
  strings: AppStrings,
  onCheckForUpdates: () -> Unit,
  onDownloadUpdate: (UpdateState.UpdateAvailable) -> Unit,
  onInstallReadyApk: (String, String) -> Unit,
  onOpenInstallPermission: () -> Unit,
  onOpenReleaseUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  SettingsSurfaceCard(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.settingsUpdatesTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = "v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = BadgeMonoStyle,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Text(
        text = strings.settingsCurrentVersion(BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      TvActionButton(
        label = if (updateState is UpdateState.Checking) {
          strings.settingsCheckingUpdates
        } else {
          strings.settingsCheckUpdates
        },
        icon = Icons.Outlined.CloudDownload,
        isPrimary = updateState is UpdateState.Idle || updateState is UpdateState.UpToDate || updateState is UpdateState.Error,
        isLoading = updateState is UpdateState.Checking,
        onClick = onCheckForUpdates,
        modifier = Modifier.testTag("settings_check_updates_button"),
      )

      when (updateState) {
        is UpdateState.UpToDate -> {
          Text(
            text = strings.settingsUpToDate(updateState.currentVersion),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        is UpdateState.UpdateAvailable -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.settingsUpdateAvailable(updateState.latestVersion),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              updateState.apkSizeBytes?.let { bytes ->
                val mb = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                Text(
                  text = strings.settingsApkSizeMb(mb),
                  style = BadgeMonoStyle,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              if (updateState.releaseNotes.isNotBlank()) {
                Text(
                  text = updateState.releaseNotes.take(180),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!updateState.apkDownloadUrl.isNullOrBlank()) {
                  TvActionButton(
                    label = strings.settingsDownloadUpdate,
                    icon = Icons.Outlined.CloudDownload,
                    isPrimary = true,
                    onClick = { onDownloadUpdate(updateState) },
                    modifier = Modifier.testTag("settings_download_update_button"),
                  )
                }
                TvActionButton(
                  label = strings.settingsOpenRelease,
                  icon = Icons.AutoMirrored.Rounded.OpenInNew,
                  isPrimary = updateState.apkDownloadUrl.isNullOrBlank(),
                  onClick = { onOpenReleaseUrl(updateState.releaseUrl) },
                  modifier = Modifier.testTag("settings_open_release_button"),
                )
              }
            }
          }
        }
        is UpdateState.Downloading -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.settingsDownloadingPercent(updateState.progressPercent),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              if (updateState.totalBytes > 0L) {
                val dlMb = String.format(Locale.US, "%.1f", updateState.downloadedBytes / (1024.0 * 1024.0))
                val totMb = String.format(Locale.US, "%.1f", updateState.totalBytes / (1024.0 * 1024.0))
                Text(
                  text = "$dlMb / $totMb MB",
                  style = BadgeMonoStyle,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            LinearProgressIndicator(
              progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth(),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        is UpdateState.ReadyToInstall -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.settingsVerifiedApk(
                  updateState.archiveVersionName,
                  updateState.archiveVersionCode,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              val mb = String.format(Locale.US, "%.1f", updateState.fileSizeBytes / (1024.0 * 1024.0))
              Text(
                text = strings.settingsApkSizeMb(mb),
                style = BadgeMonoStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              TvActionButton(
                label = strings.settingsInstallNow,
                icon = Icons.Outlined.InstallDesktop,
                isPrimary = true,
                onClick = { onInstallReadyApk(updateState.apkPath, updateState.latestVersion) },
                modifier = Modifier.testTag("settings_install_now_button"),
              )
            }
          }
        }
        is UpdateState.PermissionRequired -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = OELiveThemeTokens.colors.liveSurface,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.settingsPermissionNeeded,
                style = MaterialTheme.typography.bodyMedium,
                color = OELiveThemeTokens.colors.livePulse,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvActionButton(
                  label = strings.settingsGrantPermission,
                  icon = Icons.Outlined.Security,
                  isPrimary = true,
                  onClick = onOpenInstallPermission,
                  modifier = Modifier.testTag("settings_grant_install_perm_button"),
                )
                TvActionButton(
                  label = strings.settingsInstallNow,
                  icon = Icons.Outlined.InstallDesktop,
                  onClick = { onInstallReadyApk(updateState.apkPath, updateState.latestVersion) },
                  modifier = Modifier.testTag("settings_retry_install_button"),
                )
              }
            }
          }
        }
        is UpdateState.Error -> {
          Text(
            text = if (updateState.isSignatureMismatch) {
              strings.settingsSignatureMismatch
            } else {
              strings.settingsUpdateError(updateState.message)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = OELiveThemeTokens.colors.livePulse,
          )
        }
        UpdateState.Idle, UpdateState.Checking -> Unit
      }

      Text(
        text = strings.settingsUpdateComplianceNote,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SettingsSurfaceCard(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.7f)),
  ) {
    BoxWithConstraints(modifier = Modifier.padding(20.dp)) {
      content()
    }
  }
}
