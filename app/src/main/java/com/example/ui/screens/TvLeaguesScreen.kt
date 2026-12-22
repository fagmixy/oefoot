package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.widthIn
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.LeagueCategory
import com.example.data.model.LeagueEntry
import com.example.data.model.UiLayoutMode
import com.example.ui.TvUiState
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.LeagueBadgeImage
import com.example.ui.components.MatchRowCard
import com.example.ui.components.PhoneMatchCard
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterPill
import com.example.ui.components.tvSingleClickOrLongPress
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OELiveThemeTokens

@Composable
fun TvLeaguesScreen(
  state: TvUiState,
  strings: AppStrings,
  onSelectCategory: (LeagueCategory) -> Unit,
  onSelectLeague: (String) -> Unit,
  onBackToGrid: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onMoveLeagueUp: (String) -> Unit,
  onMoveLeagueDown: (String) -> Unit,
  onMoveLeagueToTop: (String) -> Unit,
  onResetLeagueOrder: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedLeague = state.selectedLeagueKey?.let { LeagueCatalog.findByKey(it) }
  val isPhoneLayout = state.settings.layoutMode == UiLayoutMode.PHONE
  var reorderTargetKey by remember { mutableStateOf<String?>(null) }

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
    verticalArrangement = Arrangement.spacedBy(10.dp),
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
      Text(
        text = strings.leagueReorderHint,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
    }

    // Category filter pills (All / Arab / Europe / National / Cups & Super / World & Other)
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(LeagueCategory.entries) { category ->
        TvFilterPill(
          label = category.displayLabel(state.settings.language),
          selected = state.selectedLeagueCategory == category,
          onClick = { onSelectCategory(category) },
          modifier = Modifier.testTag("league_category_${category.code}"),
        )
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val columns = when {
        isPhoneLayout -> if (maxWidth >= 600.dp) 2 else 1
        maxWidth >= 980.dp -> 4
        maxWidth >= 680.dp -> 3
        else -> 2
      }
      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(
          items = state.visibleLeagues,
          key = { it.leagueKey },
        ) { league ->
          LeagueGridCard(
            league = league,
            leagueLogoUrl = state.leagueLogoUrls[league.leagueKey],
            matchCount = state.leagueCounts[league.leagueKey] ?: 0,
            strings = strings,
            language = state.settings.language,
            onClick = { onSelectLeague(league.leagueKey) },
            onLongClick = { reorderTargetKey = league.leagueKey },
          )
        }
      }
    }
  }

  val targetLeague = reorderTargetKey?.let { key ->
    state.visibleLeagues.firstOrNull { it.leagueKey == key } ?: LeagueCatalog.findByKey(key)
  }
  if (targetLeague != null) {
    LeagueReorderDialog(
      league = targetLeague,
      language = state.settings.language,
      leagueLogoUrl = state.leagueLogoUrls[targetLeague.leagueKey],
      strings = strings,
      hasCustomOrder = state.settings.customLeagueOrder.isNotEmpty(),
      onMoveToTop = {
        onMoveLeagueToTop(targetLeague.leagueKey)
        reorderTargetKey = null
      },
      onMoveUp = { onMoveLeagueUp(targetLeague.leagueKey) },
      onMoveDown = { onMoveLeagueDown(targetLeague.leagueKey) },
      onResetOrder = {
        onResetLeagueOrder()
        reorderTargetKey = null
      },
      onDismiss = { reorderTargetKey = null },
    )
  }
}

@Composable
private fun LeagueGridCard(
  league: LeagueEntry,
  leagueLogoUrl: String?,
  matchCount: Int,
  strings: AppStrings,
  language: AppLanguage,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.025f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "league_card_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val flagUrl = if (league.countryCode.length == 2 && league.countryCode !in setOf("AF", "AS", "EU")) {
    "https://flagcdn.com/w80/${league.countryCode.lowercase()}.png"
  } else {
    null
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 90.dp)
      .tvSingleClickOrLongPress(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("league_card_${league.leagueKey}"),
    shape = RoundedCornerShape(12.dp),
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isFocused) 1.5.dp else 1.dp,
      color = if (isFocused) semantic.focusRing.copy(alpha = 0.85f) else semantic.cardBorder.copy(alpha = 0.6f),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "#${league.priorityOrder}",
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              style = BadgeMonoStyle,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          CountryFlagBadge(flagUrl = flagUrl, countryCode = league.countryCode)
        }
        LeagueBadgeImage(logoUrl = leagueLogoUrl, league = league, size = 26.dp)
      }

      Column(
        modifier = Modifier.padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = league.displayName(language),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          softWrap = true,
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
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      TvActionButton(
        label = strings.backToLeagues,
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        onClick = onBack,
        modifier = Modifier.testTag("back_to_leagues_button"),
      )
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = "#${league.priorityOrder}",
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          style = BadgeMonoStyle,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      LeagueBadgeImage(logoUrl = state.leagueWindowMatches.firstOrNull()?.leagueLogoUrl, league = league, size = 28.dp)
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
        border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.65f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(36.dp),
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
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(
          items = state.leagueWindowMatches,
          key = { it.id },
        ) { match ->
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = match.localDateCasablanca,
              style = BadgeMonoStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp),
            )
            if (state.settings.layoutMode == UiLayoutMode.PHONE) {
              PhoneMatchCard(
                match = match,
                defaultCountryCode = league.countryCode,
                language = lang,
                use24Hour = state.settings.use24HourFormat,
                timezoneId = state.settings.timezoneId,
                isFavorite = match.id in state.settings.favoriteMatchIds,
                strings = strings,
                onToggleFavorite = { onToggleFavorite(match.id) },
              )
            } else {
              MatchRowCard(
                match = match,
                defaultCountryCode = league.countryCode,
                language = lang,
                use24Hour = state.settings.use24HourFormat,
                timezoneId = state.settings.timezoneId,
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
}

@Composable
private fun LeagueReorderDialog(
  league: LeagueEntry,
  language: AppLanguage,
  leagueLogoUrl: String?,
  strings: AppStrings,
  hasCustomOrder: Boolean,
  onMoveToTop: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onResetOrder: () -> Unit,
  onDismiss: () -> Unit,
) {
  val topFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    runCatching { topFocus.requestFocus() }
  }
  val semantic = OELiveThemeTokens.colors

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .widthIn(min = 320.dp, max = 460.dp)
        .padding(20.dp)
        .testTag("league_reorder_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, semantic.focusRing.copy(alpha = 0.75f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          LeagueBadgeImage(logoUrl = leagueLogoUrl, league = league, size = 34.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.leagueReorderTitle,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = semantic.focusRing,
            )
            Text(
              text = "${league.displayName(language)} (#${league.priorityOrder})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = semantic.primaryTextColor,
              maxLines = 2,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          TvActionButton(
            label = strings.leagueMoveToTop,
            icon = Icons.Rounded.VerticalAlignTop,
            isPrimary = true,
            onClick = onMoveToTop,
            modifier = Modifier
              .focusRequester(topFocus)
              .fillMaxWidth()
              .testTag("league_reorder_top"),
          )
          TvActionButton(
            label = strings.leagueMoveUp,
            icon = Icons.Rounded.ArrowUpward,
            enabled = league.priorityOrder > 1,
            onClick = onMoveUp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("league_reorder_up"),
          )
          TvActionButton(
            label = strings.leagueMoveDown,
            icon = Icons.Rounded.ArrowDownward,
            enabled = league.priorityOrder < LeagueCatalog.leagues.size,
            onClick = onMoveDown,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("league_reorder_down"),
          )
          if (hasCustomOrder) {
            TvActionButton(
              label = strings.leagueResetOrder,
              icon = Icons.Rounded.RestartAlt,
              onClick = onResetOrder,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("league_reorder_reset"),
            )
          }
          TvActionButton(
            label = strings.dismiss,
            onClick = onDismiss,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("league_reorder_dismiss"),
          )
        }
      }
    }
  }
}
