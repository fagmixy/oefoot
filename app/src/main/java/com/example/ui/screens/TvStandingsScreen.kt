package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.StandingRow
import com.example.ui.TvUiState
import com.example.ui.components.LeagueBadgeImage
import com.example.ui.components.TeamCrestImage
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.components.tvSingleClick
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OEFootThemeTokens

/**
 * Standings tab positioned between Leagues and Settings.
 * Displays horizontal D-Pad league selector pills above the standings table
 * (Rank, Club + Crest, P, W, D, L, GD, PTS) with group headers for multi-group
 * competitions, direct live refresh button, and Phone-friendly horizontal table scrolling.
 */
@Composable
fun TvStandingsScreen(
  state: TvUiState,
  isPhoneLayout: Boolean,
  strings: AppStrings,
  onSelectLeague: (String) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.settings.language
  val semantic = OEFootThemeTokens.colors
  val activeStandings = state.standingsList.firstOrNull {
    it.leagueKey == state.selectedStandingsLeagueKey
  } ?: state.standingsList.firstOrNull()

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_standings"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = strings.standingsTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = semantic.primaryTextColor,
        )
        Text(
          text = strings.standingsSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = semantic.primaryTextColor.copy(alpha = 0.72f),
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!isPhoneLayout && activeStandings != null) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.6f)),
          ) {
            Text(
              text = activeStandings.season,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              style = BadgeMonoStyle.copy(fontSize = (12f * semantic.fontScale).sp),
              color = semantic.focusRing,
            )
          }
        }
        TvActionButton(
          label = if (state.isRefreshingStandings) strings.refreshing else strings.refreshNow,
          icon = Icons.Outlined.Refresh,
          isLoading = state.isRefreshingStandings,
          onClick = onRefresh,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("standings_refresh_button"),
        )
      }
    }

    if (state.standingsList.isNotEmpty()) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items(
          items = state.standingsList,
          key = { it.leagueKey },
        ) { item ->
          val league = LeagueCatalog.findByKey(item.leagueKey)
          TvFilterPill(
            label = league?.displayName(lang) ?: item.leagueKey,
            selected = item.leagueKey == activeStandings?.leagueKey,
            onClick = { onSelectLeague(item.leagueKey) },
            modifier = Modifier.testTag("standings_league_pill_${item.leagueKey}"),
          )
        }
      }
    }

    LeagueStandingsTableContent(
      standings = activeStandings,
      league = activeStandings?.let { LeagueCatalog.findByKey(it.leagueKey) },
      leagueLogoUrl = activeStandings?.let { it.leagueLogoUrl ?: state.leagueLogoUrls[it.leagueKey] },
      language = lang,
      isPhoneLayout = isPhoneLayout,
      isRefreshing = state.isRefreshingStandings || state.isRefreshing,
      strings = strings,
      onRefresh = onRefresh,
      modifier = Modifier.weight(1f),
    )
  }
}

/**
 * Reusable league standings table embedded directly inside League Detail Tab 4.
 */
@Composable
fun LeagueStandingsTableContent(
  standings: com.example.data.model.LeagueStandings?,
  league: com.example.data.model.LeagueEntry?,
  leagueLogoUrl: String?,
  language: AppLanguage,
  isPhoneLayout: Boolean,
  isRefreshing: Boolean,
  strings: AppStrings,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = OEFootThemeTokens.colors
  if (standings == null || standings.rows.isEmpty()) {
    Surface(
      modifier = modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp),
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
          imageVector = Icons.Outlined.Leaderboard,
          contentDescription = null,
          tint = semantic.focusRing,
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = strings.standingsEmptyTitle,
          style = MaterialTheme.typography.titleLarge,
          color = semantic.primaryTextColor,
        )
        Text(
          text = strings.standingsEmptyBody,
          style = MaterialTheme.typography.bodyMedium,
          color = semantic.primaryTextColor.copy(alpha = 0.75f),
        )
        Spacer(modifier = Modifier.height(4.dp))
        TvActionButton(
          label = strings.refreshNow,
          icon = Icons.Outlined.Refresh,
          isPrimary = true,
          isLoading = isRefreshing,
          onClick = onRefresh,
          modifier = Modifier.testTag("standings_empty_refresh_button"),
        )
      }
    }
    return
  }

  val groupedRows = remember(standings) {
    standings.rows.groupBy { it.groupName.orEmpty() }
  }
  val hasGroups = groupedRows.size > 1 || (groupedRows.keys.firstOrNull()?.isNotBlank() == true)
  val tableScrollState = rememberScrollState()

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (league != null) {
            LeagueBadgeImage(
              logoUrl = leagueLogoUrl ?: standings.leagueLogoUrl,
              league = league,
              size = 26.dp,
            )
            Text(
              text = league.displayName(language),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = semantic.primaryTextColor,
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = standings.season,
            style = BadgeMonoStyle.copy(fontSize = (11.5f * semantic.fontScale).sp),
            color = semantic.primaryTextColor.copy(alpha = 0.7f),
          )
          TvActionButton(
            label = if (isRefreshing) strings.refreshing else strings.refreshNow,
            icon = Icons.Outlined.Refresh,
            isLoading = isRefreshing,
            onClick = onRefresh,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("league_standings_refresh_button"),
          )
        }
      }

      val contentModifier = if (isPhoneLayout) {
        Modifier
          .fillMaxSize()
          .horizontalScroll(tableScrollState)
      } else {
        Modifier.fillMaxSize()
      }

      Box(modifier = contentModifier) {
        Column(
          modifier = if (isPhoneLayout) Modifier.width(620.dp) else Modifier.fillMaxWidth(),
        ) {
          StandingsHeaderRow(strings = strings)

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            groupedRows.forEach { (groupLabel, rowsInGroup) ->
              if (hasGroups && groupLabel.isNotBlank()) {
                item(key = "${standings.leagueKey}_grp_$groupLabel") {
                  Text(
                    text = groupLabel,
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                      .padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = semantic.focusRing,
                  )
                }
              }
              items(
                items = rowsInGroup,
                key = { "${standings.leagueKey}_${groupLabel}_${it.rank}_${it.teamEn}" },
              ) { row ->
                StandingsTableRow(
                  row = row,
                  totalRows = rowsInGroup.size,
                  language = language,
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
private fun StandingsHeaderRow(strings: AppStrings) {
  val semantic = OEFootThemeTokens.colors
  val headerColor = semantic.primaryTextColor.copy(alpha = 0.72f)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
      .padding(horizontal = 14.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = strings.standingsColRank,
      modifier = Modifier.width(42.dp),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = headerColor,
      textAlign = TextAlign.Center,
    )
    Text(
      text = strings.standingsColTeam,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = headerColor,
    )
    TableStatHeader(strings.standingsColPlayed, 48.dp, headerColor)
    TableStatHeader(strings.standingsColWon, 42.dp, headerColor)
    TableStatHeader(strings.standingsColDrawn, 42.dp, headerColor)
    TableStatHeader(strings.standingsColLost, 42.dp, headerColor)
    TableStatHeader(strings.standingsColGd, 54.dp, headerColor)
    TableStatHeader(strings.standingsColPts, 58.dp, semantic.focusRing)
  }
}

@Composable
private fun TableStatHeader(label: String, width: Dp, color: Color) {
  Text(
    text = label,
    modifier = Modifier.width(width),
    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
    color = color,
    textAlign = TextAlign.Center,
    maxLines = 1,
  )
}

@Composable
private fun StandingsTableRow(
  row: StandingRow,
  totalRows: Int,
  language: AppLanguage,
) {
  var isFocused by remember { mutableStateOf(false) }
  val semantic = OEFootThemeTokens.colors
  val zoneColor = when {
    row.rank <= 4 -> Color(0xFF22C55E)
    totalRows >= 10 && row.rank > totalRows - 3 -> semantic.livePulse
    else -> Color.Transparent
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 6.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = {},
      )
      .testTag("standings_row_${row.rank}"),
    shape = RoundedCornerShape(8.dp),
    color = when {
      isFocused -> semantic.surfaceElevated
      row.rank % 2 == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
      else -> Color.Transparent
    },
    border = if (isFocused) BorderStroke(1.5.dp, semantic.focusRing) else null,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.width(42.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier = Modifier
            .width(3.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(zoneColor),
        )
        Text(
          text = row.rank.toString(),
          modifier = Modifier.weight(1f),
          style = BadgeMonoStyle.copy(fontSize = (13.5f * semantic.fontScale).sp),
          color = semantic.primaryTextColor,
          textAlign = TextAlign.Center,
        )
      }

      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TeamCrestImage(
          logoUrl = row.teamLogoUrl,
          teamName = row.teamName(language),
          size = 26.dp,
        )
        Text(
          text = row.teamName(language),
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = (14.5f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = semantic.primaryTextColor,
          maxLines = 2,
          softWrap = true,
        )
      }

      TableStatCell(row.played.toString(), 48.dp, semantic.primaryTextColor.copy(alpha = 0.9f))
      TableStatCell(row.won.toString(), 42.dp, Color(0xFF4ADE80))
      TableStatCell(row.drawn.toString(), 42.dp, semantic.primaryTextColor.copy(alpha = 0.78f))
      TableStatCell(row.lost.toString(), 42.dp, semantic.livePulse.copy(alpha = 0.9f))
      val gdText = if (row.goalDiff > 0) "+${row.goalDiff}" else row.goalDiff.toString()
      TableStatCell(gdText, 54.dp, semantic.primaryTextColor)
      TableStatCell(
        text = row.points.toString(),
        width = 58.dp,
        color = semantic.focusRing,
        fontSizeScale = 1.08f,
      )
    }
  }
}

@Composable
private fun TableStatCell(
  text: String,
  width: Dp,
  color: Color,
  fontSizeScale: Float = 1.0f,
) {
  val semantic = OEFootThemeTokens.colors
  Text(
    text = text,
    modifier = Modifier.width(width),
    style = BadgeMonoStyle.copy(
      fontSize = (13.5f * semantic.fontScale * fontSizeScale).sp,
      fontWeight = FontWeight.Bold,
    ),
    color = color,
    textAlign = TextAlign.Center,
    maxLines = 1,
  )
}
