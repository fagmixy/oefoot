package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.DataSourceConfig
import com.example.data.model.TvSettings
import com.example.data.time.CasablancaTime
import com.example.ui.components.TvActionButton
import com.example.ui.components.tvSingleClick
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OEFootThemeTokens
import java.util.Locale
import kotlin.math.roundToInt

data class SettingsDialogOption<T>(
  val value: T,
  val label: String,
  val subtitle: String? = null,
  val swatchColor: Color? = null,
  val testTag: String,
)

@Composable
internal fun <T> SingleChoiceSettingsDialog(
  title: String,
  options: List<SettingsDialogOption<T>>,
  selectedValue: T,
  dismissLabel: String,
  dialogTestTag: String,
  onSelect: (T) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  val selectedFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { selectedFocus.requestFocus() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.9f)
        .widthIn(max = 500.dp)
        .padding(vertical = 24.dp)
        .testTag(dialogTestTag),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, semantic.focusRing.copy(alpha = 0.72f)),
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
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
            modifier = Modifier.weight(1f),
          )
          TvActionButton(
            label = dismissLabel,
            onClick = onDismiss,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("${dialogTestTag}_dismiss"),
          )
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          itemsIndexed(
            items = options,
            key = { idx, opt -> "${opt.testTag}_$idx" },
          ) { idx, option ->
            val isSelected = option.value == selectedValue
            var isFocused by remember { mutableStateOf(false) }
            val requestFocusHere = isSelected || (idx == 0 && options.none { it.value == selectedValue })

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .then(if (requestFocusHere) Modifier.focusRequester(selectedFocus) else Modifier)
                .tvSingleClick(
                  onFocusedChanged = { isFocused = it },
                  onClick = { onSelect(option.value) },
                )
                .testTag(option.testTag),
              shape = RoundedCornerShape(12.dp),
              color = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                isFocused -> semantic.surfaceElevated
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
              border = BorderStroke(
                width = if (isFocused || isSelected) 1.75.dp else 1.dp,
                color = if (isFocused || isSelected) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.45f),
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (option.swatchColor != null) {
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(option.swatchColor)
                      .border(1.5.dp, semantic.primaryTextColor.copy(alpha = 0.4f), CircleShape),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = option.label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = semantic.primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (!option.subtitle.isNullOrBlank()) {
                    Text(
                      text = option.subtitle,
                      style = MaterialTheme.typography.labelMedium,
                      color = semantic.primaryTextColor.copy(alpha = 0.72f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Icon(
                  imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (isSelected) semantic.focusRing else semantic.primaryTextColor.copy(alpha = 0.4f),
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun FontSizePickerDialog(
  currentPercent: Int,
  strings: AppStrings,
  onSetPercent: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  val clamped = currentPercent.coerceIn(1, 100)
  val realScalePct = (TvSettings.fontScaleFromPercent(clamped) * 100f).roundToInt()
  val sliderFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { sliderFocus.requestFocus() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 540.dp)
        .padding(vertical = 24.dp)
        .testTag("font_size_picker_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, semantic.focusRing.copy(alpha = 0.72f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.settingsFontSize,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = strings.settingsFontScaleReadout(clamped, realScalePct),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        // Only consumes LEFT / RIGHT so UP / DOWN always move focus cleanly to buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TvActionButton(
            label = "-5%",
            enabled = clamped > 1,
            onClick = { onSetPercent((clamped - 5).coerceIn(1, 100)) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("settings_font_minus_button"),
          )
          Slider(
            value = clamped.toFloat(),
            onValueChange = { onSetPercent(it.roundToInt().coerceIn(1, 100)) },
            valueRange = 1f..100f,
            colors = SliderDefaults.colors(
              thumbColor = semantic.focusRing,
              activeTrackColor = semantic.focusRing,
              inactiveTrackColor = semantic.cardBorder.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .weight(1f)
              .focusRequester(sliderFocus)
              .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) {
                  return@onPreviewKeyEvent keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.DirectionRight
                }
                when (keyEvent.key) {
                  Key.DirectionLeft -> {
                    onSetPercent((clamped - 2).coerceIn(1, 100))
                    true
                  }
                  Key.DirectionRight -> {
                    onSetPercent((clamped + 2).coerceIn(1, 100))
                    true
                  }
                  // Explicitly allow UP/DOWN to traverse focus normally
                  else -> false
                }
              }
              .testTag("settings_font_slider"),
          )
          TvActionButton(
            label = "+5%",
            enabled = clamped < 100,
            onClick = { onSetPercent((clamped + 5).coerceIn(1, 100)) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("settings_font_plus_button"),
          )
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.45f)),
        ) {
          Text(
            text = strings.settingsFontScalePreview,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = (15f * TvSettings.fontScaleFromPercent(clamped)).sp,
              fontWeight = FontWeight.Bold,
            ),
            color = semantic.primaryTextColor,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TvActionButton(
            label = "OK",
            isPrimary = true,
            onClick = onDismiss,
            modifier = Modifier.testTag("font_size_picker_done"),
          )
        }
      }
    }
  }
}

@Composable
internal fun TimezonePickerDialog(
  currentZoneId: String,
  use24Hour: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onSelectZone: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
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
              val previewTime = remember(item.zoneId, nowMillis, use24Hour) {
                CasablancaTime.formatEpochTime(nowMillis, use24Hour, item.zoneId)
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

@Composable
internal fun SourcesPriorityDialog(
  sources: List<DataSourceConfig>,
  allSourcesDisabled: Boolean,
  isPhoneLayout: Boolean,
  strings: AppStrings,
  onMoveUp: (String) -> Unit,
  onMoveDown: (String) -> Unit,
  onToggleEnabled: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .widthIn(max = 720.dp)
        .padding(vertical = 20.dp)
        .testTag("sources_priority_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, semantic.focusRing.copy(alpha = 0.72f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.settingsSourcesTitle,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = semantic.primaryTextColor,
            )
            Text(
              text = strings.settingsSourcesSubtitle,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          TvActionButton(
            label = strings.dismiss,
            onClick = onDismiss,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("sources_dialog_dismiss"),
          )
        }

        if (allSourcesDisabled) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = semantic.liveSurface,
            border = BorderStroke(1.dp, semantic.livePulse.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = semantic.livePulse,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.settingsAllSourcesOffWarning,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = semantic.livePulse,
              )
            }
          }
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          itemsIndexed(
            items = sources,
            key = { _, item -> "source_${item.id}" },
          ) { index, source ->
            DataSourceDialogRow(
              source = source,
              isFirst = index == 0,
              isLast = index == sources.lastIndex,
              isPhoneLayout = isPhoneLayout,
              strings = strings,
              onMoveUp = { onMoveUp(source.id) },
              onMoveDown = { onMoveDown(source.id) },
              onToggleEnabled = { onToggleEnabled(source.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DataSourceDialogRow(
  source: DataSourceConfig,
  isFirst: Boolean,
  isLast: Boolean,
  isPhoneLayout: Boolean,
  strings: AppStrings,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onToggleEnabled: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  val textAlpha = if (source.enabled) 1f else 0.52f

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_source_row_${source.id}"),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(
      width = 1.dp,
      color = if (source.enabled) semantic.cardBorder.copy(alpha = 0.7f) else semantic.cardBorder.copy(alpha = 0.3f),
    ),
  ) {
    if (isPhoneLayout) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PriorityBadge(priority = source.priority, enabled = source.enabled)
          Text(
            text = source.displayName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor.copy(alpha = textAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          SourceTogglePill(
            enabled = source.enabled,
            onLabel = strings.settingsSourceEnabled,
            offLabel = strings.settingsSourceDisabled,
            onClick = onToggleEnabled,
            modifier = Modifier.testTag("settings_source_toggle_${source.id}"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TvActionButton(
            label = strings.settingsMoveUp,
            icon = Icons.Rounded.ArrowUpward,
            enabled = !isFirst,
            onClick = onMoveUp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("settings_source_up_${source.id}"),
          )
          TvActionButton(
            label = strings.settingsMoveDown,
            icon = Icons.Rounded.ArrowDownward,
            enabled = !isLast,
            onClick = onMoveDown,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("settings_source_down_${source.id}"),
          )
        }
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PriorityBadge(priority = source.priority, enabled = source.enabled)
        Column(modifier = Modifier.weight(1f)) {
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
              fontSize = 11.5.sp,
              textDirection = TextDirection.Ltr,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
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
        SourceTogglePill(
          enabled = source.enabled,
          onLabel = strings.settingsSourceEnabled,
          offLabel = strings.settingsSourceDisabled,
          onClick = onToggleEnabled,
          modifier = Modifier.testTag("settings_source_toggle_${source.id}"),
        )
      }
    }
  }
}

@Composable
private fun PriorityBadge(priority: Int, enabled: Boolean) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Text(
      text = "#$priority",
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
      color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SourceTogglePill(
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
  val semantic = OEFootThemeTokens.colors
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
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (enabled) semantic.primaryTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
