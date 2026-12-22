package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DayBucket
import com.example.data.model.MatchesFilter
import com.example.data.model.UiLayoutMode
import com.example.data.time.CasablancaTime
import com.example.ui.TvUiState
import com.example.ui.components.LeagueSectionHeader
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MatchRowCard
import com.example.ui.components.PhoneMatchCard
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.strings.AppStrings
import com.example.ui.theme.OELiveThemeTokens

/**
 * Matches / Home / Live screen.
 * Starts directly with the bold 8-day rolling strip (-1..+6 covering Sunday)
 * followed immediately by league headers and match rows (Hero banner removed).
 */
@Composable
fun TvMatchesScreen(
  state: TvUiState,
  isHomeMode: Boolean,
  isLiveOnlyMode: Boolean,
  strings: AppStrings,
  onSelectDay: (DayBucket) -> Unit,
  onSetFilter: (MatchesFilter) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onRefresh: () -> Unit,
  onGoToWeekSchedule: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.settings.language
  val use24Hour = state.settings.use24HourFormat
  val timezoneId = state.settings.timezoneId
  val isPhoneLayout = state.settings.layoutMode == UiLayoutMode.PHONE
  val semantic = OELiveThemeTokens.colors
  val activeGroups = if (isLiveOnlyMode) state.liveGroupedMatches else state.groupedMatches

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag(
        when {
          isLiveOnlyMode -> "screen_live"
          isHomeMode -> "screen_home"
          else -> "screen_matches"
        },
      ),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (isLiveOnlyMode) {
      item(key = "live_header") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LivePulseBadge(label = strings.liveNowCount(state.liveCountNow))
            Text(
              text = strings.tabLive,
              style = MaterialTheme.typography.headlineMedium,
              color = semantic.primaryTextColor,
            )
          }
          TvActionButton(
            label = strings.backToWeekSchedule,
            onClick = onGoToWeekSchedule,
            modifier = Modifier.testTag("live_back_to_week_button"),
          )
        }
      }
    } else {
      item(key = "filters_bar") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Full 8-day rolling schedule strip (-1 .. +6 in selected timezone, always covers Sunday)
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(DayBucket.entries) { bucket ->
              val dateStr = state.dayWindowDates[bucket].orEmpty()
              val shortDate = CasablancaTime.formatShortDateLabel(dateStr, timezoneId)
              TvFilterPill(
                label = strings.dayLabel(bucket, dateStr, lang, timezoneId),
                sublabel = shortDate,
                selected = state.selectedDay == bucket,
                onClick = { onSelectDay(bucket) },
                modifier = Modifier.testTag("day_tab_${bucket.name.lowercase()}"),
              )
            }
          }

          if (!isHomeMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              TvFilterPill(
                label = strings.filterAll,
                selected = state.matchesFilter == MatchesFilter.ALL,
                onClick = { onSetFilter(MatchesFilter.ALL) },
                modifier = Modifier.testTag("filter_all"),
              )
              TvFilterPill(
                label = strings.filterLive,
                selected = state.matchesFilter == MatchesFilter.LIVE_ONLY,
                leadingDotColor = semantic.livePulse,
                onClick = { onSetFilter(MatchesFilter.LIVE_ONLY) },
                modifier = Modifier.testTag("filter_live"),
              )
              TvFilterPill(
                label = "${strings.filterFavorites} (${state.favoriteCount})",
                selected = state.matchesFilter == MatchesFilter.FAVORITES_ONLY,
                leadingDotColor = semantic.favoriteGold,
                onClick = { onSetFilter(MatchesFilter.FAVORITES_ONLY) },
                modifier = Modifier.testTag("filter_favorites"),
              )
            }
          }
        }
      }
    }

    if (activeGroups.isEmpty()) {
      item(key = "empty_state") {
        EmptyMatchesCard(
          isLiveOnly = isLiveOnlyMode,
          isFavoritesFilter = !isHomeMode && !isLiveOnlyMode && state.matchesFilter == MatchesFilter.FAVORITES_ONLY,
          allSourcesDisabled = state.allSourcesDisabled,
          strings = strings,
          onRefresh = onRefresh,
          onGoToWeekSchedule = onGoToWeekSchedule,
        )
      }
    } else {
      activeGroups.forEach { group ->
        val sampleMatch = group.matches.firstOrNull()
        item(key = "header_${group.league.leagueKey}") {
          LeagueSectionHeader(
            league = group.league,
            leagueLogoUrl = sampleMatch?.leagueLogoUrl,
            flagUrl = sampleMatch?.resolvedFlagUrl(group.league.countryCode),
            leagueName = group.league.displayName(lang),
            countText = strings.matchCount(group.matches.size),
          )
        }
        items(
          items = group.matches,
          key = { "${if (isLiveOnlyMode) "live" else "list"}_${it.id}" },
        ) { match ->
          if (isPhoneLayout) {
            PhoneMatchCard(
              match = match,
              defaultCountryCode = group.league.countryCode,
              language = lang,
              use24Hour = use24Hour,
              isFavorite = match.id in state.settings.favoriteMatchIds,
              strings = strings,
              timezoneId = timezoneId,
              onToggleFavorite = { onToggleFavorite(match.id) },
            )
          } else {
            MatchRowCard(
              match = match,
              defaultCountryCode = group.league.countryCode,
              language = lang,
              use24Hour = use24Hour,
              isFavorite = match.id in state.settings.favoriteMatchIds,
              strings = strings,
              timezoneId = timezoneId,
              onToggleFavorite = { onToggleFavorite(match.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyMatchesCard(
  isLiveOnly: Boolean,
  isFavoritesFilter: Boolean,
  allSourcesDisabled: Boolean,
  strings: AppStrings,
  onRefresh: () -> Unit,
  onGoToWeekSchedule: () -> Unit,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 20.dp),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 36.dp, horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = when {
          isLiveOnly -> Icons.Outlined.LiveTv
          isFavoritesFilter -> Icons.Outlined.StarOutline
          else -> Icons.Outlined.SportsSoccer
        },
        contentDescription = null,
        tint = semantic.focusRing,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = when {
          allSourcesDisabled -> strings.settingsAllSourcesOffWarning
          isLiveOnly -> strings.emptyLiveTitle
          isFavoritesFilter -> strings.emptyFavoritesTitle
          else -> strings.emptyMatchesTitle
        },
        style = MaterialTheme.typography.titleLarge,
        color = semantic.primaryTextColor,
      )
      Text(
        text = when {
          isLiveOnly -> strings.emptyLiveBody
          isFavoritesFilter -> strings.emptyFavoritesBody
          else -> strings.emptyMatchesBody
        },
        style = MaterialTheme.typography.bodyMedium,
        color = semantic.primaryTextColor.copy(alpha = 0.72f),
      )
      Spacer(modifier = Modifier.height(4.dp))
      if (isLiveOnly) {
        TvActionButton(
          label = strings.backToWeekSchedule,
          isPrimary = true,
          onClick = onGoToWeekSchedule,
          modifier = Modifier.testTag("empty_live_week_button"),
        )
      } else if (!isFavoritesFilter) {
        TvActionButton(
          label = strings.refreshNow,
          icon = Icons.Outlined.Refresh,
          isPrimary = true,
          onClick = onRefresh,
          modifier = Modifier.testTag("empty_refresh_button"),
        )
      }
    }
  }
}
