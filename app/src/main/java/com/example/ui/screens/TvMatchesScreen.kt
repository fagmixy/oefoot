package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.DayBucket
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.MatchesFilter
import com.example.data.time.CasablancaTime
import com.example.ui.TvUiState
import com.example.ui.components.LeagueSectionHeader
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MatchRowCard
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.strings.AppStrings
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OELiveThemeTokens
import com.example.ui.theme.ScoreDisplayStyle

@Composable
fun TvMatchesScreen(
  state: TvUiState,
  isHomeMode: Boolean,
  strings: AppStrings,
  onSelectDay: (DayBucket) -> Unit,
  onSetFilter: (MatchesFilter) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.settings.language
  val use24Hour = state.settings.use24HourFormat
  val semantic = OELiveThemeTokens.colors

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag(if (isHomeMode) "screen_home" else "screen_matches"),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (isHomeMode) {
      item(key = "hero_banner") {
        HeroStadiumBanner(
          featuredMatch = state.featuredMatch,
          liveCountToday = state.liveCountToday,
          lastUpdatedText = CasablancaTime.formatLastUpdated(
            state.lastUpdatedEpochMillis,
            lang,
            use24Hour,
          ),
          sourceLabel = strings.sourceLabel(state.feedSource),
          language = lang,
          use24Hour = use24Hour,
          strings = strings,
        )
      }
    }

    item(key = "filters_bar") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = if (isHomeMode) 8.dp else 4.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayBucket.entries.forEach { bucket ->
              val dateStr = state.dayWindowDates[bucket].orEmpty()
              val shortDate = CasablancaTime.formatShortDateLabel(dateStr, lang)
              TvFilterPill(
                label = strings.dayLabel(bucket),
                sublabel = shortDate,
                selected = state.selectedDay == bucket,
                onClick = { onSelectDay(bucket) },
                modifier = Modifier.testTag("day_tab_${bucket.name.lowercase()}"),
              )
            }
          }

          if (!isHomeMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
          } else {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
              Text(
                text = strings.noChannelsBadge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (state.groupedMatches.isEmpty()) {
      item(key = "empty_state") {
        EmptyMatchesCard(
          isFavoritesFilter = !isHomeMode && state.matchesFilter == MatchesFilter.FAVORITES_ONLY,
          strings = strings,
          onRefresh = onRefresh,
        )
      }
    } else {
      state.groupedMatches.forEach { group ->
        item(key = "header_${group.league.leagueKey}") {
          LeagueSectionHeader(
            priorityOrder = group.league.priorityOrder,
            shortCode = group.league.shortCode,
            leagueName = group.league.displayName(lang),
            countText = strings.matchCount(group.matches.size),
          )
        }
        items(
          items = group.matches,
          key = { it.id },
        ) { match ->
          MatchRowCard(
            match = match,
            language = lang,
            use24Hour = use24Hour,
            isFavorite = match.id in state.settings.favoriteMatchIds,
            strings = strings,
            onToggleFavorite = { onToggleFavorite(match.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun HeroStadiumBanner(
  featuredMatch: MatchItem?,
  liveCountToday: Int,
  lastUpdatedText: String,
  sourceLabel: String,
  language: AppLanguage,
  use24Hour: Boolean,
  strings: AppStrings,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .height(178.dp),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.8f)),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_stadium),
        contentDescription = stringResource(R.string.cd_hero_stadium),
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(semantic.heroScrimStart, semantic.heroScrimEnd, Color(0xAA090D12)),
            ),
          ),
      )

      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LivePulseBadge(label = strings.liveNowCount(liveCountToday))
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = Color.White.copy(alpha = 0.14f),
            ) {
              Text(
                text = sourceLabel,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }

          Text(
            text = strings.heroTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 1,
          )
          Text(
            text = strings.heroSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${strings.lastUpdatedLabel}: $lastUpdatedText",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF6EE7B7),
          )
        }

        if (featuredMatch != null) {
          Spacer(modifier = Modifier.width(18.dp))
          val league = LeagueCatalog.findByKey(featuredMatch.leagueKey)
          Surface(
            modifier = Modifier.width(340.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xCC0D141C),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = league?.displayName(language) ?: strings.featuredMatchLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color(0xFF6EE7B7),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (featuredMatch.status == MatchStatus.LIVE) {
                  LivePulseBadge(
                    label = strings.statusLive,
                    minute = featuredMatch.minute,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = featuredMatch.homeName(language),
                  modifier = Modifier.weight(1f),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                  if (featuredMatch.status == MatchStatus.UPCOMING ||
                    featuredMatch.homeScore == null ||
                    featuredMatch.awayScore == null
                  ) {
                    Text(
                      text = CasablancaTime.formatTimeFrom24(featuredMatch.kickoffTime24, use24Hour),
                      style = ClockTabularStyle,
                      color = Color(0xFF34D399),
                    )
                  } else {
                    Text(
                      text = "${featuredMatch.homeScore}-${featuredMatch.awayScore}",
                      style = ScoreDisplayStyle,
                      color = Color.White,
                    )
                  }
                }
                Text(
                  text = featuredMatch.awayName(language),
                  modifier = Modifier.weight(1f),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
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
private fun EmptyMatchesCard(
  isFavoritesFilter: Boolean,
  strings: AppStrings,
  onRefresh: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 24.dp),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 42.dp, horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = if (isFavoritesFilter) Icons.Outlined.StarOutline else Icons.Outlined.SportsSoccer,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = if (isFavoritesFilter) strings.emptyFavoritesTitle else strings.emptyMatchesTitle,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (isFavoritesFilter) strings.emptyFavoritesBody else strings.emptyMatchesBody,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!isFavoritesFilter) {
        Spacer(modifier = Modifier.height(6.dp))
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
