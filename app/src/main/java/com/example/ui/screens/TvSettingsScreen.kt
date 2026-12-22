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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.DataSourceConfig
import com.example.data.model.FontColorPreset
import com.example.data.model.TvSettings
import com.example.data.model.UiLayoutMode
import com.example.data.model.UpdateState
import com.example.data.time.CasablancaTime
import com.example.ui.TvUiState
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.components.tvSingleClick
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OELiveThemeTokens
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Android TV Settings screen:
 * - Language (AR/EN/FR), Theme (Dark/Light), Clock format (24h/12h), searchable global Timezone picker + Auto.
 * - Typography & Focus Frame controls (Font size 1..100%, 10 font colors, 11 border colors, 10 background colors).
 * - TV/Phone layout switcher (Phone locks to Portrait).
 * - 10 configurable data sources with priority reordering (1..10) and ON/OFF toggle.
 * - Direct in-app OTA APK updater (fagmixy/oelive GitHub Releases — never opens browser).
 * - Data Refresh card kept strictly minimal: title + Refresh button ONLY.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvSettingsScreen(
  state: TvUiState,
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
  val semantic = OELiveThemeTokens.colors

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_settings"),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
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

    item(key = "preferences_grid") {
      val forceVertical = state.settings.layoutMode == UiLayoutMode.PHONE
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = !forceVertical && maxWidth >= 700.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            PreferencesCard(
              state = state,
              strings = strings,
              onSetLanguage = onSetLanguage,
              onSetDarkMode = onSetDarkMode,
              onSetUse24Hour = onSetUse24Hour,
              onSetTimezoneId = onSetTimezoneId,
              onSetLayoutMode = onSetLayoutMode,
              modifier = Modifier.weight(1f),
            )
            UpdatesCard(
              updateState = state.updateState,
              strings = strings,
              onCheckForUpdates = onCheckForUpdates,
              onDownloadUpdate = { update -> onDownloadUpdate(context, update) },
              onInstallReadyApk = { path, ver -> onInstallReadyApk(context, path, ver) },
              onOpenInstallPermission = { onOpenInstallPermission(context) },
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PreferencesCard(
              state = state,
              strings = strings,
              onSetLanguage = onSetLanguage,
              onSetDarkMode = onSetDarkMode,
              onSetUse24Hour = onSetUse24Hour,
              onSetTimezoneId = onSetTimezoneId,
              onSetLayoutMode = onSetLayoutMode,
              modifier = Modifier.fillMaxWidth(),
            )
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
      }
    }

    item(key = "display_focus_card") {
      DisplayAndFocusCard(
        state = state,
        strings = strings,
        onSetFontSizePercent = onSetFontSizePercent,
        onSetFontColor = onSetFontColor,
        onSetBorderColor = onSetBorderColor,
        onSetBackgroundColor = onSetBackgroundColor,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    item(key = "sources_header_card") {
      SettingsSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.settingsSourcesTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
          )
          Text(
            text = strings.settingsSourcesSubtitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (state.allSourcesDisabled) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = semantic.liveSurface,
              border = BorderStroke(1.dp, semantic.livePulse.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Warning,
                  contentDescription = null,
                  tint = semantic.livePulse,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = strings.settingsAllSourcesOffWarning,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = semantic.livePulse,
                )
              }
            }
          }
        }
      }
    }

    itemsIndexed(
      items = state.settings.sourceConfigs,
      key = { _, item -> "source_${item.id}" },
    ) { index, source ->
      DataSourceRowCard(
        source = source,
        isFirst = index == 0,
        isLast = index == state.settings.sourceConfigs.lastIndex,
        strings = strings,
        onMoveUp = { onMoveSourceUp(source.id) },
        onMoveDown = { onMoveSourceDown(source.id) },
        onToggleEnabled = { onToggleSourceEnabled(source.id) },
      )
    }

    // Minimal hidden-note refresh card: title + Refresh button ONLY (no URLs or extra text)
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
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesCard(
  state: TvUiState,
  strings: AppStrings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetDarkMode: (Boolean) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  onSetTimezoneId: (String) -> Unit,
  onSetLayoutMode: (UiLayoutMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  var showTimezonePicker by remember { mutableStateOf(false) }

  SettingsSurfaceCard(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = strings.settingsLanguage,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
          TvFilterPill(
            label = strings.settingsFrench,
            selected = state.settings.language == AppLanguage.FR,
            onClick = { onSetLanguage(AppLanguage.FR) },
            modifier = Modifier.testTag("settings_lang_fr"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = strings.settingsTheme,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = strings.settingsTimeFormat,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = strings.settingsTimezoneTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        val activeLabel = remember(state.settings.timezoneId, state.settings.language) {
          CasablancaTime.displayLabelForZone(state.settings.timezoneId, state.settings.language)
        }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .tvSingleClick(onClick = { showTimezonePicker = true })
            .testTag("settings_timezone_picker_button"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, semantic.focusRing.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = semantic.focusRing,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = activeLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = semantic.primaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = strings.settingsTimezoneChange,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = semantic.focusRing,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = strings.settingsLayoutMode,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          UiLayoutMode.entries.forEach { mode ->
            TvFilterPill(
              label = mode.displayLabel(state.settings.language),
              selected = state.settings.layoutMode == mode,
              onClick = { onSetLayoutMode(mode) },
              modifier = Modifier.testTag("settings_layout_${mode.code}"),
            )
          }
        }
      }
    }
  }

  if (showTimezonePicker) {
    TimezonePickerDialog(
      currentZoneId = state.settings.timezoneId,
      language = state.settings.language,
      strings = strings,
      onSelectZone = { zoneId ->
        onSetTimezoneId(zoneId)
        showTimezonePicker = false
      },
      onDismiss = { showTimezonePicker = false },
    )
  }
}

@Composable
private fun TimezonePickerDialog(
  currentZoneId: String,
  language: AppLanguage,
  strings: AppStrings,
  onSelectZone: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = OELiveThemeTokens.colors
  var query by remember { mutableStateOf("") }
  val nowMillis = remember { System.currentTimeMillis() }
  val allZones = remember(language) { CasablancaTime.availableTimezones(language, nowMillis) }
  val filtered = remember(allZones, query) {
    val q = query.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) {
      allZones
    } else {
      allZones.filter { item ->
        item.isAuto ||
          item.zoneId.lowercase(Locale.ROOT).contains(q) ||
          item.label.lowercase(Locale.ROOT).contains(q) ||
          item.offsetLabel.lowercase(Locale.ROOT).contains(q)
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 560.dp)
        .padding(vertical = 24.dp)
        .testTag("timezone_picker_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, semantic.focusRing.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.settingsTimezonePickerTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
          )
          TvActionButton(
            label = strings.dismiss,
            onClick = onDismiss,
            modifier = Modifier.testTag("timezone_picker_dismiss"),
          )
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("timezone_search_input"),
          singleLine = true,
          placeholder = { Text(strings.settingsTimezoneSearchHint) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = semantic.focusRing,
            )
          },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = semantic.focusRing,
            unfocusedBorderColor = semantic.cardBorder,
            focusedTextColor = semantic.primaryTextColor,
            unfocusedTextColor = semantic.primaryTextColor,
          ),
          shape = RoundedCornerShape(12.dp),
        )

        if (filtered.isEmpty()) {
          Text(
            text = strings.settingsTimezoneNoResults,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 18.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(
              items = filtered,
              key = { it.zoneId },
            ) { item ->
              val selected = currentZoneId.equals(item.zoneId, ignoreCase = true)
              val previewTime = remember(item.zoneId, nowMillis) {
                CasablancaTime.formatEpochTime(nowMillis, true, item.zoneId)
              }
              var isFocused by remember { mutableStateOf(false) }
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 50.dp)
                  .tvSingleClick(
                    onFocusedChanged = { isFocused = it },
                    onClick = { onSelectZone(item.zoneId) },
                  )
                  .testTag("tz_choice_${item.zoneId}"),
                shape = RoundedCornerShape(10.dp),
                color = when {
                  selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                  isFocused -> semantic.surfaceElevated
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = BorderStroke(
                  width = if (isFocused || selected) 1.5.dp else 1.dp,
                  color = if (isFocused || selected) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.4f),
                ),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.label,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                      color = semantic.primaryTextColor,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${item.zoneId} • ${item.offsetLabel}",
                      style = BadgeMonoStyle.copy(fontSize = 11.5.sp),
                      color = semantic.primaryTextColor.copy(alpha = 0.7f),
                      maxLines = 1,
                    )
                  }
                  Text(
                    text = previewTime,
                    style = ClockTabularStyle.copy(fontWeight = FontWeight.Bold),
                    color = semantic.focusRing,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayAndFocusCard(
  state: TvUiState,
  strings: AppStrings,
  onSetFontSizePercent: (Int) -> Unit,
  onSetFontColor: (FontColorPreset) -> Unit,
  onSetBorderColor: (BorderColorPreset) -> Unit,
  onSetBackgroundColor: (BackgroundColorPreset) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  val isDark = semantic.isDark
  val lang = state.settings.language
  val fontPercent = state.settings.fontSizePercent.coerceIn(1, 100)
  val realScalePct = (TvSettings.fontScaleFromPercent(fontPercent) * 100f).roundToInt()

  SettingsSurfaceCard(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Text(
        text = strings.settingsDisplayGroupTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = semantic.primaryTextColor,
      )

      // (a) Background Color (10 TV & light presets)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsBackgroundColor,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BackgroundColorPreset.entries.forEach { preset ->
            ColorSwatchChip(
              label = preset.displayLabel(lang),
              swatchColor = Color(preset.backgroundHex),
              selected = state.settings.backgroundColorPreset == preset,
              onClick = { onSetBackgroundColor(preset) },
              modifier = Modifier.testTag("settings_bg_color_${preset.code}"),
            )
          }
        }
      }

      // (b) Font Size Slider (1% .. 100% mapped comfortably to 70% .. 160%)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.settingsFontSize,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = strings.settingsFontScaleReadout(fontPercent, realScalePct),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TvActionButton(
            label = "-5%",
            enabled = fontPercent > 1,
            onClick = { onSetFontSizePercent((fontPercent - 5).coerceIn(1, 100)) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("settings_font_minus_button"),
          )
          Slider(
            value = fontPercent.toFloat(),
            onValueChange = { onSetFontSizePercent(it.roundToInt().coerceIn(1, 100)) },
            valueRange = 1f..100f,
            colors = SliderDefaults.colors(
              thumbColor = semantic.focusRing,
              activeTrackColor = semantic.focusRing,
              inactiveTrackColor = semantic.cardBorder.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("settings_font_slider"),
          )
          TvActionButton(
            label = "+5%",
            enabled = fontPercent < 100,
            onClick = { onSetFontSizePercent((fontPercent + 5).coerceIn(1, 100)) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("settings_font_plus_button"),
          )
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.45f)),
        ) {
          Text(
            text = strings.settingsFontScalePreview,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = (15f * semantic.fontScale).sp,
              fontWeight = FontWeight.Bold,
            ),
            color = semantic.primaryTextColor,
          )
        }
      }

      // (b) Font Color (10 TV-readable light colors)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsFontColor,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FontColorPreset.entries.forEach { preset ->
            val swatch = Color(if (isDark) preset.colorHex else preset.lightModeHex)
            ColorSwatchChip(
              label = preset.displayLabel(lang),
              swatchColor = swatch,
              selected = state.settings.fontColorPreset == preset,
              onClick = { onSetFontColor(preset) },
              modifier = Modifier.testTag("settings_font_color_${preset.code}"),
            )
          }
        }
      }

      // (c) Border / Focus Frame Color (11 curated light colors)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsBorderColor,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BorderColorPreset.entries.forEach { preset ->
            val swatch = Color(if (isDark) preset.colorHex else preset.lightModeHex)
            ColorSwatchChip(
              label = preset.displayLabel(lang),
              swatchColor = swatch,
              selected = state.settings.borderColorPreset == preset,
              onClick = { onSetBorderColor(preset) },
              modifier = Modifier.testTag("settings_border_color_${preset.code}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ColorSwatchChip(
  label: String,
  swatchColor: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "swatch_chip_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      ),
    shape = RoundedCornerShape(10.dp),
    color = Color.Transparent,
    border = if (isFocused) {
      BorderStroke(2.dp, semantic.focusRing)
    } else if (selected) {
      BorderStroke(1.5.dp, swatchColor.copy(alpha = 0.85f))
    } else {
      BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.5f))
    },
  ) {
    Box(
      modifier = Modifier.heightIn(min = 48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(swatchColor)
            .border(1.dp, semantic.primaryTextColor.copy(alpha = 0.35f), CircleShape),
        )
        Text(
          text = label,
          color = if (selected || isFocused) semantic.primaryTextColor else semantic.primaryTextColor.copy(alpha = 0.85f),
          style = MaterialTheme.typography.labelLarge.copy(
            fontSize = (13.5f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
        )
      }
      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 3.dp)
            .width(26.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(swatchColor),
        )
      }
    }
  }
}

@Composable
private fun DataSourceRowCard(
  source: DataSourceConfig,
  isFirst: Boolean,
  isLast: Boolean,
  strings: AppStrings,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onToggleEnabled: () -> Unit,
) {
  val semantic = OELiveThemeTokens.colors
  val textAlpha = if (source.enabled) 1f else 0.52f

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_source_row_${source.id}"),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = 1.dp,
      color = if (source.enabled) semantic.cardBorder.copy(alpha = 0.7f) else semantic.cardBorder.copy(alpha = 0.35f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Priority rank badge
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (source.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = "#${source.priority}",
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          style = BadgeMonoStyle.copy(
            fontSize = (13.5f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = if (source.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Source display name & exact URL (always LTR)
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = source.displayName,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor.copy(alpha = textAlpha),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = source.url,
          style = BadgeMonoStyle.copy(
            fontSize = (12.5f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
            textDirection = TextDirection.Ltr,
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Priority reorder controls
      TvActionButton(
        label = strings.settingsMoveUp,
        icon = Icons.Rounded.ArrowUpward,
        enabled = !isFirst,
        onClick = onMoveUp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.testTag("settings_source_up_${source.id}"),
      )
      TvActionButton(
        label = strings.settingsMoveDown,
        icon = Icons.Rounded.ArrowDownward,
        enabled = !isLast,
        onClick = onMoveDown,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.testTag("settings_source_down_${source.id}"),
      )

      // Single-click ON / OFF toggle
      SourceToggleButton(
        enabled = source.enabled,
        onLabel = strings.settingsSourceEnabled,
        offLabel = strings.settingsSourceDisabled,
        onClick = onToggleEnabled,
        modifier = Modifier.testTag("settings_source_toggle_${source.id}"),
      )
    }
  }
}

@Composable
private fun SourceToggleButton(
  enabled: Boolean,
  onLabel: String,
  offLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "src_toggle_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val activeTint = if (enabled) semantic.focusRing else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      ),
    shape = RoundedCornerShape(10.dp),
    color = if (isFocused) semantic.surfaceElevated.copy(alpha = 0.25f) else Color.Transparent,
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.25.dp,
      color = if (isFocused) semantic.focusRing else activeTint.copy(alpha = 0.7f),
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (enabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (enabled) semantic.focusRing else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (enabled) onLabel else offLabel,
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = (13.5f * semantic.fontScale).sp,
          fontWeight = FontWeight.Bold,
        ),
        color = if (enabled) semantic.primaryTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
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
  val semantic = OELiveThemeTokens.colors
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
              if (updateState.releaseNotes.isNotBlank()) {
                Text(
                  text = updateState.releaseNotes.take(180),
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              if (!updateState.apkDownloadUrl.isNullOrBlank()) {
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
            color = semantic.liveSurface,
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
                color = semantic.livePulse,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = semantic.livePulse,
          )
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
    border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.65f)),
  ) {
    BoxWithConstraints(modifier = Modifier.padding(18.dp)) {
      content()
    }
  }
}
