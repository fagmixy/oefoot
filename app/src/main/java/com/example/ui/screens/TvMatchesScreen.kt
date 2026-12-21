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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.TeamCrestImage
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
    if (isHomeMode) {
      item(key = "hero_banner") {
        HeroStadiumBanner(
          featuredMatch = state.featuredMatch,
          liveCountNow = state.liveCountNow,
          lastUpdatedText = CasablancaTime.formatLastUpdated(
            state.lastUpdatedEpochMillis,
            lang,
            use24Hour,
          ),
          language = lang,
          use24Hour = use24Hour,
          strings = strings,
        )
      }
    }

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
              color = MaterialTheme.colorScheme.onBackground,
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
            .padding(top = if (isHomeMode) 6.dp else 2.dp, bottom = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Full 7-day rolling schedule strip (-1 .. +5 in Africa/Casablanca)
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(DayBucket.entries) { bucket ->
              val dateStr = state.dayWindowDates[bucket].orEmpty()
              val shortDate = CasablancaTime.formatShortDateLabel(dateStr)
              TvFilterPill(
                label = strings.dayLabel(bucket, dateStr, lang),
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
          MatchRowCard(
            match = match,
            defaultCountryCode = group.league.countryCode,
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
  liveCountNow: Int,
  lastUpdatedText: String,
  language: AppLanguage,
  use24Hour: Boolean,
  strings: AppStrings,
) {
  val semantic = OELiveThemeTokens.colors
  // Compact TV hero banner (118.dp) so significantly more matches show above the fold
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .height(118.dp),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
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
              colors = listOf(semantic.heroScrimStart, semantic.heroScrimEnd, Color(0xCC0A0B0E)),
            ),
          ),
      )

      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LivePulseBadge(label = strings.liveNowCount(liveCountNow))
            Text(
              text = "${strings.lastUpdatedLabel}: $lastUpdatedText",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }
          Text(
            text = strings.heroTitle,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 1,
          )
          Text(
            text = strings.heroSubtitle,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (featuredMatch != null) {
          Spacer(modifier = Modifier.width(16.dp))
          val league = LeagueCatalog.findByKey(featuredMatch.leagueKey)
          Surface(
            modifier = Modifier.widthIn(min = 340.dp, max = 430.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xD90E1015),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = league?.displayName(language) ?: strings.featuredMatchLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFFB3BA),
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
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.End,
                ) {
                  Text(
                    text = featuredMatch.homeName(language),
                    modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    softWrap = true,
                  )
                  TeamCrestImage(featuredMatch.homeLogoUrl, featuredMatch.homeName(language), size = 24.dp)
                }

                Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                  if (featuredMatch.status == MatchStatus.UPCOMING ||
                    featuredMatch.homeScore == null ||
                    featuredMatch.awayScore == null
                  ) {
                    Text(
                      text = CasablancaTime.formatTimeFrom24(featuredMatch.kickoffTime24, use24Hour),
                      style = ClockTabularStyle.copy(fontSize = 15.sp),
                      color = Color.White,
                    )
                  } else {
                    Text(
                      text = "${featuredMatch.homeScore}-${featuredMatch.awayScore}",
                      style = ScoreDisplayStyle.copy(fontSize = 18.sp),
                      color = Color.White,
                    )
                  }
                }

                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Start,
                ) {
                  TeamCrestImage(featuredMatch.awayLogoUrl, featuredMatch.awayName(language), size = 24.dp)
                  Text(
                    text = featuredMatch.awayName(language),
                    modifier = Modifier.weight(1f, fill = false).padding(start = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    softWrap = true,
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
private fun EmptyMatchesCard(
  isLiveOnly: Boolean,
  isFavoritesFilter: Boolean,
  strings: AppStrings,
  onRefresh: () -> Unit,
  onGoToWeekSchedule: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 20.dp),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.65f)),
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
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = when {
          isLiveOnly -> strings.emptyLiveTitle
          isFavoritesFilter -> strings.emptyFavoritesTitle
          else -> strings.emptyMatchesTitle
        },
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = when {
          isLiveOnly -> strings.emptyLiveBody
          isFavoritesFilter -> strings.emptyFavoritesBody
          else -> strings.emptyMatchesBody
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
