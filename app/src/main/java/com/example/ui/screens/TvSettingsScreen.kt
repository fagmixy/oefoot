package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fagmixy.oefoot.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.FontColorPreset
import com.example.data.model.SignatureStatus
import com.example.data.model.TvSettings
import com.example.data.model.UiLayoutMode
import com.example.data.model.UpdateState
import com.example.data.time.CasablancaTime
import com.example.data.update.OEFootUpdater
import com.example.ui.TvUiState
import com.example.ui.components.TvActionButton
import com.example.ui.components.tvSingleClick
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OEFootThemeTokens
import java.util.Locale
import kotlin.math.roundToInt

private enum class ActiveSettingsDialog {
  NONE,
  LANGUAGE,
  APPEARANCE,
  CLOCK_FORMAT,
  TIMEZONE,
  LAYOUT_MODE,
  BACKGROUND_COLOR,
  FONT_SIZE,
  FONT_COLOR,
  BORDER_COLOR,
  SOURCES,
}

/**
 * Unified single-row popup Settings screen for OEFoot.
 * Every preference renders as a crisp single horizontal row (Label + Current Value + "Change")
 * that opens a D-Pad-friendly modal dialog with single-click selection.
 * Data Refresh remains strictly minimal (title + Refresh button only, zero URLs).
 */
@Composable
fun TvSettingsScreen(
  state: TvUiState,
  isPhoneLayout: Boolean,
  isTvDevice: Boolean,
  strings: AppStrings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetDarkMode: (Boolean) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  onSetTimezoneId: (String) -> Unit,
  onSetFontSizePercent: (Int) -> Unit,
  onSetFontColor: (FontColorPreset) -> Unit,
  onSetBorderColor: (BorderColorPreset) -> Unit,
  onSetBackgroundColor: (BackgroundColorPreset) -> Unit,
  onSetLayoutMode: (UiLayoutMode) -> Unit,
  onMoveSourceUp: (String) -> Unit,
  onMoveSourceDown: (String) -> Unit,
  onToggleSourceEnabled: (String) -> Unit,
  onRefresh: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onDownloadUpdate: (Context, UpdateState.UpdateAvailable) -> Unit,
  onInstallReadyApk: (Context, String, String) -> Unit,
  onOpenInstallPermission: (Context) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val semantic = OEFootThemeTokens.colors
  val lang = state.settings.language
  val isDark = semantic.isDark
  var activeDialog by remember { mutableStateOf(ActiveSettingsDialog.NONE) }

  val activeLangLabel = when (lang) {
    AppLanguage.AR -> strings.settingsArabic
    AppLanguage.EN -> strings.settingsEnglish
    AppLanguage.FR -> strings.settingsFrench
  }
  val activeThemeLabel = if (state.settings.isDarkMode) strings.settingsDark else strings.settingsLight
  val activeClockLabel = if (state.settings.use24HourFormat) strings.settings24h else strings.settings12h
  val activeTzLabel = remember(state.settings.timezoneId, lang) {
    CasablancaTime.displayLabelForZone(state.settings.timezoneId, lang)
  }
  val detectedModeLabel = if (isTvDevice) {
    UiLayoutMode.TV.displayLabel(lang)
  } else {
    UiLayoutMode.PHONE.displayLabel(lang)
  }
  val activeLayoutLabel = if (state.settings.layoutMode == UiLayoutMode.AUTO) {
    strings.settingsLayoutAutoActiveHint(detectedModeLabel)
  } else {
    state.settings.layoutMode.displayLabel(lang)
  }
  val fontPercent = state.settings.fontSizePercent.coerceIn(1, 100)
  val realScalePct = (TvSettings.fontScaleFromPercent(fontPercent) * 100f).roundToInt()
  val enabledSourcesCount = state.settings.sourceConfigs.count { it.enabled }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_settings"),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "settings_header") {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        Text(
          text = strings.settingsAboutTvOnly,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 1. Language
    item(key = "row_language") {
      SettingPickerRow(
        icon = Icons.Rounded.Language,
        title = strings.settingsLanguage,
        currentValue = activeLangLabel,
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.LANGUAGE },
        modifier = Modifier.testTag("settings_row_language"),
      )
    }

    // 2. Appearance (Dark / Light)
    item(key = "row_appearance") {
      SettingPickerRow(
        icon = Icons.Rounded.DarkMode,
        title = strings.settingsTheme,
        currentValue = activeThemeLabel,
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.APPEARANCE },
        modifier = Modifier.testTag("settings_row_appearance"),
      )
    }

    // 3. Clock Format (24h / 12h)
    item(key = "row_clock_format") {
      SettingPickerRow(
        icon = Icons.Rounded.Schedule,
        title = strings.settingsTimeFormat,
        currentValue = activeClockLabel,
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.CLOCK_FORMAT },
        modifier = Modifier.testTag("settings_row_clock_format"),
      )
    }

    // 4. Timezone (searchable global list + AUTO)
    item(key = "row_timezone") {
      SettingPickerRow(
        icon = Icons.Rounded.Public,
        title = strings.settingsTimezoneTitle,
        currentValue = activeTzLabel,
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.TIMEZONE },
        modifier = Modifier.testTag("settings_timezone_picker_button"),
      )
    }

    // 5. Layout Mode (AUTO / TV / PHONE)
    item(key = "row_layout_mode") {
      SettingPickerRow(
        icon = Icons.Rounded.Devices,
        title = strings.settingsLayoutMode,
        currentValue = activeLayoutLabel,
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.LAYOUT_MODE },
        modifier = Modifier.testTag("settings_row_layout_mode"),
      )
    }

    // 6. Background Color (10 presets)
    item(key = "row_background_color") {
      SettingPickerRow(
        icon = Icons.Rounded.Palette,
        title = strings.settingsBackgroundColor,
        currentValue = state.settings.backgroundColorPreset.displayLabel(lang),
        actionLabel = strings.settingsChange,
        swatchColor = Color(state.settings.backgroundColorPreset.backgroundHex),
        onClick = { activeDialog = ActiveSettingsDialog.BACKGROUND_COLOR },
        modifier = Modifier.testTag("settings_row_background_color"),
      )
    }

    // 7. Font Size (1% - 100%)
    item(key = "row_font_size") {
      SettingPickerRow(
        icon = Icons.Rounded.FormatSize,
        title = strings.settingsFontSize,
        currentValue = strings.settingsFontScaleReadout(fontPercent, realScalePct),
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.FONT_SIZE },
        modifier = Modifier.testTag("settings_row_font_size"),
      )
    }

    // 8. Font Color (10 presets)
    item(key = "row_font_color") {
      val fgPreset = state.settings.fontColorPreset
      SettingPickerRow(
        icon = Icons.Rounded.FormatColorText,
        title = strings.settingsFontColor,
        currentValue = fgPreset.displayLabel(lang),
        actionLabel = strings.settingsChange,
        swatchColor = Color(if (isDark) fgPreset.colorHex else fgPreset.lightModeHex),
        onClick = { activeDialog = ActiveSettingsDialog.FONT_COLOR },
        modifier = Modifier.testTag("settings_row_font_color"),
      )
    }

    // 9. Buttons & Focus Frame Color (11 presets)
    item(key = "row_border_color") {
      val borderPreset = state.settings.borderColorPreset
      SettingPickerRow(
        icon = Icons.Rounded.BorderColor,
        title = strings.settingsBorderColor,
        currentValue = borderPreset.displayLabel(lang),
        actionLabel = strings.settingsChange,
        swatchColor = Color(if (isDark) borderPreset.colorHex else borderPreset.lightModeHex),
        onClick = { activeDialog = ActiveSettingsDialog.BORDER_COLOR },
        modifier = Modifier.testTag("settings_row_border_color"),
      )
    }

    // 10. Sources & Priority (10 sources ON/OFF + Up/Down)
    item(key = "row_sources") {
      SettingPickerRow(
        icon = Icons.Rounded.Tune,
        title = strings.settingsSourcesTitle,
        currentValue = "$enabledSourcesCount / ${state.settings.sourceConfigs.size} ${strings.settingsSourceEnabled}",
        actionLabel = strings.settingsChange,
        onClick = { activeDialog = ActiveSettingsDialog.SOURCES },
        isWarning = state.allSourcesDisabled,
        modifier = Modifier.testTag("settings_row_sources"),
      )
    }

    // Minimal Data Source Update row: title + Refresh button ONLY (zero URLs or provider names)
    item(key = "data_refresh_card") {
      SettingsSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.settingsDataRefreshTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
          )
          TvActionButton(
            label = if (state.isRefreshing) strings.refreshing else strings.refreshNow,
            icon = Icons.Outlined.Refresh,
            isPrimary = true,
            isLoading = state.isRefreshing,
            onClick = onRefresh,
            modifier = Modifier.testTag("settings_refresh_button"),
          )
        }
      }
    }

    // In-app OTA updates card (zero GitHub URLs or external links rendered)
    item(key = "updates_card") {
      UpdatesCard(
        updateState = state.updateState,
        strings = strings,
        onCheckForUpdates = onCheckForUpdates,
        onDownloadUpdate = { update -> onDownloadUpdate(context, update) },
        onInstallReadyApk = { path, ver -> onInstallReadyApk(context, path, ver) },
        onOpenInstallPermission = { onOpenInstallPermission(context) },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }

  // Active modal dialog for the tapped setting row
  when (activeDialog) {
    ActiveSettingsDialog.NONE -> Unit
    ActiveSettingsDialog.LANGUAGE -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsLanguage,
        options = listOf(
          SettingsDialogOption(AppLanguage.AR, strings.settingsArabic, testTag = "settings_lang_ar"),
          SettingsDialogOption(AppLanguage.EN, strings.settingsEnglish, testTag = "settings_lang_en"),
          SettingsDialogOption(AppLanguage.FR, strings.settingsFrench, testTag = "settings_lang_fr"),
        ),
        selectedValue = lang,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_language",
        onSelect = {
          onSetLanguage(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.APPEARANCE -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsTheme,
        options = listOf(
          SettingsDialogOption(true, strings.settingsDark, testTag = "settings_theme_dark"),
          SettingsDialogOption(false, strings.settingsLight, testTag = "settings_theme_light"),
        ),
        selectedValue = state.settings.isDarkMode,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_appearance",
        onSelect = {
          onSetDarkMode(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.CLOCK_FORMAT -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsTimeFormat,
        options = listOf(
          SettingsDialogOption(true, strings.settings24h, testTag = "settings_time_24h"),
          SettingsDialogOption(false, strings.settings12h, testTag = "settings_time_12h"),
        ),
        selectedValue = state.settings.use24HourFormat,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_clock_format",
        onSelect = {
          onSetUse24Hour(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.TIMEZONE -> {
      TimezonePickerDialog(
        currentZoneId = state.settings.timezoneId,
        use24Hour = state.settings.use24HourFormat,
        language = lang,
        strings = strings,
        onSelectZone = { zoneId ->
          onSetTimezoneId(zoneId)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.LAYOUT_MODE -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsLayoutMode,
        options = UiLayoutMode.entries.map { mode ->
          SettingsDialogOption(
            value = mode,
            label = mode.displayLabel(lang),
            subtitle = if (mode == UiLayoutMode.AUTO) detectedModeLabel else null,
            testTag = "settings_layout_${mode.code}",
          )
        },
        selectedValue = state.settings.layoutMode,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_layout_mode",
        onSelect = {
          onSetLayoutMode(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.BACKGROUND_COLOR -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsBackgroundColor,
        options = BackgroundColorPreset.entries.map { preset ->
          SettingsDialogOption(
            value = preset,
            label = preset.displayLabel(lang),
            swatchColor = Color(preset.backgroundHex),
            testTag = "settings_bg_color_${preset.code}",
          )
        },
        selectedValue = state.settings.backgroundColorPreset,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_background_color",
        onSelect = {
          onSetBackgroundColor(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.FONT_SIZE -> {
      FontSizePickerDialog(
        currentPercent = fontPercent,
        strings = strings,
        onSetPercent = onSetFontSizePercent,
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.FONT_COLOR -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsFontColor,
        options = FontColorPreset.entries.map { preset ->
          SettingsDialogOption(
            value = preset,
            label = preset.displayLabel(lang),
            swatchColor = Color(if (isDark) preset.colorHex else preset.lightModeHex),
            testTag = "settings_font_color_${preset.code}",
          )
        },
        selectedValue = state.settings.fontColorPreset,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_font_color",
        onSelect = {
          onSetFontColor(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.BORDER_COLOR -> {
      SingleChoiceSettingsDialog(
        title = strings.settingsBorderColor,
        options = BorderColorPreset.entries.map { preset ->
          SettingsDialogOption(
            value = preset,
            label = preset.displayLabel(lang),
            swatchColor = Color(if (isDark) preset.colorHex else preset.lightModeHex),
            testTag = "settings_border_color_${preset.code}",
          )
        },
        selectedValue = state.settings.borderColorPreset,
        dismissLabel = strings.dismiss,
        dialogTestTag = "dialog_border_color",
        onSelect = {
          onSetBorderColor(it)
          activeDialog = ActiveSettingsDialog.NONE
        },
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
    ActiveSettingsDialog.SOURCES -> {
      SourcesPriorityDialog(
        sources = state.settings.sourceConfigs,
        allSourcesDisabled = state.allSourcesDisabled,
        isPhoneLayout = isPhoneLayout,
        strings = strings,
        onMoveUp = onMoveSourceUp,
        onMoveDown = onMoveSourceDown,
        onToggleEnabled = onToggleSourceEnabled,
        onDismiss = { activeDialog = ActiveSettingsDialog.NONE },
      )
    }
  }
}

@Composable
private fun SettingPickerRow(
  icon: ImageVector,
  title: String,
  currentValue: String,
  actionLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  swatchColor: Color? = null,
  isWarning: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.015f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "setting_row_scale",
  )
  val semantic = OEFootThemeTokens.colors

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 58.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      ),
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = when {
        isFocused -> semantic.focusRing
        isWarning -> semantic.livePulse.copy(alpha = 0.7f)
        else -> semantic.cardBorder.copy(alpha = 0.65f)
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = if (isWarning) Icons.Rounded.Warning else icon,
        contentDescription = null,
        tint = if (isWarning) semantic.livePulse else semantic.focusRing,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (swatchColor != null) {
            Box(
              modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, semantic.primaryTextColor.copy(alpha = 0.45f), CircleShape),
            )
          }
          Text(
            text = currentValue,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (isWarning) semantic.livePulse else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isFocused) semantic.focusRing.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
          width = 1.dp,
          color = if (isFocused) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.45f),
        ),
      ) {
        Text(
          text = actionLabel,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = semantic.focusRing,
          maxLines = 1,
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
  modifier: Modifier = Modifier,
) {
  val semantic = OEFootThemeTokens.colors
  val context = LocalContext.current
  val installedFingerprint = remember(context) {
    OEFootUpdater.getInstalledSignatureFingerprint(context)
  }
  SettingsSurfaceCard(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.settingsUpdatesTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = "v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Text(
        text = strings.settingsCurrentVersion(BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      installedFingerprint?.let { fp ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_installed_fingerprint_card"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = strings.settingsSigningFingerprintLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.settingsSigningFingerprintLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Text(
                text = OEFootUpdater.formatShortFingerprint(fp),
                style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                color = semantic.primaryTextColor,
              )
            }
          }
        }
      }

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
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        is UpdateState.UpdateAvailable -> {
          val cleanNotes = remember(updateState.releaseNotes) {
            OEFootUpdater.sanitizeReleaseNotes(updateState.releaseNotes)
          }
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
                text = strings.settingsUpdateAvailable(updateState.latestVersion),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              updateState.apkSizeBytes?.let { bytes ->
                val mb = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                Text(
                  text = strings.settingsApkSizeMb(mb),
                  style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              if (updateState.signatureStatus == SignatureStatus.MATCH) {
                val verifiedColor = Color(0xFF16A34A)
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = strings.settingsSigningVerified,
                    tint = verifiedColor,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = strings.settingsSigningVerified,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = verifiedColor,
                  )
                }
              } else if (updateState.signatureStatus == SignatureStatus.MISMATCH) {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sig_mismatch_warning"),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = strings.settingsSigningMismatchTitle,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                      text = strings.settingsSigningMismatchHint,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    updateState.expectedFingerprint?.let { fp ->
                      Text(
                        text = strings.settingsUpdateFingerprintLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                      )
                      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                          text = OEFootUpdater.formatShortFingerprint(fp),
                          style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }
              if (cleanNotes.isNotBlank()) {
                Text(
                  text = cleanNotes.take(180),
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              if (!updateState.apkDownloadUrl.isNullOrBlank() && updateState.signatureStatus != SignatureStatus.MISMATCH) {
                TvActionButton(
                  label = strings.settingsDownloadUpdate,
                  icon = Icons.Outlined.CloudDownload,
                  isPrimary = true,
                  onClick = { onDownloadUpdate(updateState) },
                  modifier = Modifier.testTag("settings_download_update_button"),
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
              if (updateState.totalBytes > 0L) {
                val dlMb = String.format(Locale.US, "%.1f", updateState.downloadedBytes / (1024.0 * 1024.0))
                val totMb = String.format(Locale.US, "%.1f", updateState.totalBytes / (1024.0 * 1024.0))
                Text(
                  text = "$dlMb / $totMb MB",
                  style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.settingsPermissionNeeded,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              TvActionButton(
                label = strings.settingsGrantPermission,
                icon = Icons.Outlined.Security,
                isPrimary = true,
                onClick = onOpenInstallPermission,
                modifier = Modifier.testTag("settings_grant_permission_button"),
              )
            }
          }
        }
        is UpdateState.Error -> {
          if (updateState.isSignatureMismatch) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_signature_mismatch_error"),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = strings.settingsSigningMismatchTitle,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.settingsSigningMismatchTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error,
                  )
                }
                Text(
                  text = strings.settingsSignatureMismatch,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                (updateState.installedFingerprint ?: installedFingerprint)?.let { fp ->
                  Text(
                    text = strings.settingsInstalledFingerprintLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = OEFootUpdater.formatShortFingerprint(fp),
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
                updateState.archiveFingerprint?.let { fp ->
                  Text(
                    text = strings.settingsUpdateFingerprintLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = OEFootUpdater.formatShortFingerprint(fp),
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          } else if (updateState.isPackageMismatch) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_package_mismatch_error"),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = strings.settingsPackageMismatchTitle,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.settingsPackageMismatchTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error,
                  )
                }
                Text(
                  text = strings.settingsPackageMismatchHint,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                updateState.installedPackageName?.let { pkg ->
                  Text(
                    text = strings.settingsInstalledPackageLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = pkg,
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
                updateState.archivePackageName?.let { pkg ->
                  Text(
                    text = strings.settingsUpdatePackageLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = pkg,
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          } else {
            Text(
              text = strings.settingsUpdateError(
                OEFootUpdater.sanitizeReleaseNotes(updateState.message).ifBlank { updateState.message },
              ),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
        UpdateState.Idle, UpdateState.Checking -> Unit
      }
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
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, OEFootThemeTokens.colors.cardBorder.copy(alpha = 0.65f)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
    ) {
      content()
    }
  }
}
