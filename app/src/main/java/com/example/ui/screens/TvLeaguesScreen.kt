package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeagueCatalog
import com.example.data.model.LeagueEntry
import com.example.ui.TvUiState
import com.example.ui.components.MatchRowCard
import com.example.ui.components.TvActionButton
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OELiveThemeTokens

@Composable
fun TvLeaguesScreen(
  state: TvUiState,
  strings: AppStrings,
  onSelectLeague: (String) -> Unit,
  onBackToGrid: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedLeague = state.selectedLeagueKey?.let { LeagueCatalog.findByKey(it) }

  if (selectedLeague != null) {
    LeagueFixturesDetailView(
      league = selectedLeague,
      state = state,
      strings = strings,
      onBack = onBackToGrid,
      onToggleFavorite = onToggleFavorite,
      modifier = modifier,
    )
    return
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_leagues"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = strings.tabLeagues,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = strings.leaguesSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val columns = when {
        maxWidth >= 980.dp -> 4
        maxWidth >= 680.dp -> 3
        else -> 2
      }
      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(
          items = LeagueCatalog.leagues,
          key = { it.leagueKey },
        ) { league ->
          LeagueGridCard(
            league = league,
            matchCount = state.leagueCounts[league.leagueKey] ?: 0,
            strings = strings,
            language = state.settings.language,
            onClick = { onSelectLeague(league.leagueKey) },
          )
        }
      }
    }
  }
}

@Composable
private fun LeagueGridCard(
  league: LeagueEntry,
  matchCount: Int,
  strings: AppStrings,
  language: com.example.data.model.AppLanguage,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.035f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "league_card_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 104.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .testTag("league_card_${league.leagueKey}"),
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else 1.dp,
      color = if (isFocused) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.7f),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "#${league.priorityOrder}",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = BadgeMonoStyle,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = league.shortCode,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = BadgeMonoStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = league.displayName(language),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = strings.matchCount(matchCount),
          style = MaterialTheme.typography.labelMedium,
          color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun LeagueFixturesDetailView(
  league: LeagueEntry,
  state: TvUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.settings.language
  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_league_detail"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      TvActionButton(
        label = strings.backToLeagues,
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        onClick = onBack,
        modifier = Modifier.testTag("back_to_leagues_button"),
      )
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = "#${league.priorityOrder}",
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          style = BadgeMonoStyle,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Text(
        text = league.displayName(lang),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (state.leagueWindowMatches.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.7f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = strings.emptyMatchesTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = strings.emptyMatchesBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(
          items = state.leagueWindowMatches,
          key = { it.id },
        ) { match ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = match.localDateCasablanca,
              style = BadgeMonoStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp),
            )
            MatchRowCard(
              match = match,
              language = lang,
              use24Hour = state.settings.use24HourFormat,
              isFavorite = match.id in state.settings.favoriteMatchIds,
              strings = strings,
              onToggleFavorite = { onToggleFavorite(match.id) },
            )
          }
        }
      }
    }
  }
}
