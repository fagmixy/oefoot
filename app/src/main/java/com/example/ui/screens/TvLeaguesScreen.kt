package com.example.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.LeagueCategory
import com.example.data.model.LeagueEntry
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.applyCustomLeagueOrder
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
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.BroadcastCrimsonBright
import com.example.ui.theme.OEFootThemeTokens

/**
 * Leagues & Cups catalog screen with in-place **Locked D-Pad Reorder Mode**:
 * - Long-press any league card (TV remote OK hold or touch long-press) to lock it in place.
 * - Focus stays locked on that card with strong BroadcastCrimson highlight & directional guide badge.
 * - D-Pad UP / DOWN / LEFT / RIGHT swap positions live inside the grid and update #1, #2... badges.
 * - OK saves the new custom order persistently to DataStore.
 * - BACK cancels and restores the exact pre-reorder order.
 */
@Composable
fun TvLeaguesScreen(
  state: TvUiState,
  isPhoneLayout: Boolean,
  strings: AppStrings,
  onSelectCategory: (LeagueCategory) -> Unit,
  onSelectLeague: (String) -> Unit,
  onBackToGrid: () -> Unit,
  onOpenMatchDetails: (MatchItem) -> Unit,
  onRefreshStandings: () -> Unit,
  onSaveCustomLeagueOrder: (List<String>) -> Unit,
  onResetLeagueOrder: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedLeague = state.selectedLeagueKey?.let { LeagueCatalog.findByKey(it) }
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val semantic = OEFootThemeTokens.colors
  val gridState = rememberLazyGridState()

  var reorderingKey by remember { mutableStateOf<String?>(null) }
  var reorderOriginalKeys by remember { mutableStateOf<List<String>>(emptyList()) }
  var previewOrderedKeys by remember { mutableStateOf<List<String>>(emptyList()) }
  var swallowInitialKeyUp by remember { mutableStateOf(false) }
  var reorderEnteredAtMs by remember { mutableLongStateOf(0L) }
  var gridColumns by remember { mutableIntStateOf(if (isPhoneLayout) 1 else 4) }

  val lockedFocusRequester = remember { FocusRequester() }

  // Resolve full ordered catalog either from live preview (while reordering) or persisted state
  val baseAllOrdered = remember(state.settings.customLeagueOrder) {
    applyCustomLeagueOrder(LeagueCatalog.leagues, state.settings.customLeagueOrder)
  }
  val effectiveAllOrdered = remember(reorderingKey, previewOrderedKeys, baseAllOrdered) {
    if (reorderingKey != null && previewOrderedKeys.isNotEmpty()) {
      applyCustomLeagueOrder(LeagueCatalog.leagues, previewOrderedKeys)
    } else {
      baseAllOrdered
    }
  }
  val displayedLeagues = remember(effectiveAllOrdered, state.selectedLeagueCategory) {
    if (state.selectedLeagueCategory == LeagueCategory.ALL) {
      effectiveAllOrdered
    } else {
      effectiveAllOrdered.filter { it.category == state.selectedLeagueCategory }
    }
  }

  fun enterReorderMode(targetKey: String) {
    val snapshot = baseAllOrdered.map { it.leagueKey }
    reorderOriginalKeys = snapshot
    previewOrderedKeys = snapshot
    reorderingKey = targetKey
    swallowInitialKeyUp = true
    reorderEnteredAtMs = SystemClock.elapsedRealtime()
  }

  fun cancelReorderMode() {
    previewOrderedKeys = reorderOriginalKeys
    reorderingKey = null
    swallowInitialKeyUp = false
  }

  fun commitReorderMode() {
    val toSave = previewOrderedKeys
    reorderingKey = null
    swallowInitialKeyUp = false
    if (toSave.isNotEmpty() && toSave != reorderOriginalKeys) {
      onSaveCustomLeagueOrder(toSave)
    }
  }

  fun moveActiveLeagueByVisibleDelta(visibleDelta: Int) {
    val activeKey = reorderingKey ?: return
    val visibleKeys = displayedLeagues.map { it.leagueKey }
    val curVisibleIdx = visibleKeys.indexOf(activeKey)
    if (curVisibleIdx == -1) return
    val targetVisibleIdx = (curVisibleIdx + visibleDelta).coerceIn(0, visibleKeys.lastIndex)
    if (targetVisibleIdx == curVisibleIdx) return

    val targetKey = visibleKeys[targetVisibleIdx]
    val fullList = previewOrderedKeys.toMutableList()
    val fromFull = fullList.indexOf(activeKey)
    val toFull = fullList.indexOf(targetKey)
    if (fromFull == -1 || toFull == -1) return

    val moved = fullList.removeAt(fromFull)
    fullList.add(toFull, moved)
    previewOrderedKeys = fullList
  }

  // Cancel locked reorder mode cleanly on BACK before leaving the Leagues tab
  BackHandler(enabled = reorderingKey != null) {
    cancelReorderMode()
  }

  // Keep locked card focused & scrolled into view after every position swap
  LaunchedEffect(reorderingKey, previewOrderedKeys) {
    val key = reorderingKey ?: return@LaunchedEffect
    val visIdx = displayedLeagues.indexOfFirst { it.leagueKey == key }
    if (visIdx >= 0) {
      runCatching { gridState.animateScrollToItem(visIdx) }
      runCatching { lockedFocusRequester.requestFocus() }
    }
  }

  if (selectedLeague != null) {
    LeagueFixturesDetailView(
      league = selectedLeague,
      isPhoneLayout = isPhoneLayout,
      state = state,
      strings = strings,
      onBack = onBackToGrid,
      onOpenMatchDetails = onOpenMatchDetails,
      onRefreshStandings = onRefreshStandings,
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
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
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
          text = if (reorderingKey != null) strings.leagueReorderActiveBadge else strings.leagueReorderHint,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (reorderingKey != null) BroadcastCrimsonBright else MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("league_reorder_status_hint"),
        )
      }

      if (reorderingKey == null && state.settings.customLeagueOrder.isNotEmpty()) {
        TvActionButton(
          label = strings.leagueResetOrder,
          icon = Icons.Rounded.RestartAlt,
          onClick = onResetLeagueOrder,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("leagues_reset_order_button"),
        )
      }
    }

    // Category filter pills (locked while reordering so grid indices stay stable)
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(LeagueCategory.entries) { category ->
        TvFilterPill(
          label = category.displayLabel(state.settings.language),
          selected = state.selectedLeagueCategory == category,
          onClick = {
            if (reorderingKey == null) {
              onSelectCategory(category)
            }
          },
          modifier = Modifier.testTag("league_category_${category.code}"),
        )
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
          isPhoneLayout -> if (maxWidth >= 600.dp) 2 else 1
          maxWidth >= 980.dp -> 4
          maxWidth >= 680.dp -> 3
          else -> 2
        }
        LaunchedEffect(columns) { gridColumns = columns }

        LazyVerticalGrid(
          state = gridState,
          columns = GridCells.Fixed(columns),
          contentPadding = PaddingValues(bottom = if (reorderingKey != null) 88.dp else 24.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          itemsIndexed(
            items = displayedLeagues,
            key = { _, it -> it.leagueKey },
          ) { _, league ->
            val isLocked = reorderingKey == league.leagueKey
            val anyLocked = reorderingKey != null
            val cardModifier = if (isLocked) {
              Modifier
                .focusRequester(lockedFocusRequester)
                .onPreviewKeyEvent { keyEvent ->
                  val key = keyEvent.key
                  val isConfirm = key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter
                  val isBack = key == Key.Back || key == Key.Escape

                  if (isConfirm) {
                    when (keyEvent.type) {
                      KeyEventType.KeyUp -> {
                        if (swallowInitialKeyUp) {
                          swallowInitialKeyUp = false
                          true
                        } else {
                          true
                        }
                      }
                      KeyEventType.KeyDown -> {
                        val elapsed = SystemClock.elapsedRealtime() - reorderEnteredAtMs
                        if (keyEvent.nativeKeyEvent.repeatCount == 0 && elapsed > 180L && !swallowInitialKeyUp) {
                          commitReorderMode()
                        } else if (keyEvent.nativeKeyEvent.repeatCount == 0 && elapsed > 380L) {
                          swallowInitialKeyUp = false
                          commitReorderMode()
                        }
                        true
                      }
                      else -> true
                    }
                  } else if (isBack) {
                    if (keyEvent.type == KeyEventType.KeyDown) {
                      cancelReorderMode()
                    }
                    true
                  } else if (keyEvent.type == KeyEventType.KeyDown) {
                    val stepHorizontal = if (isRtl) -1 else 1
                    when (key) {
                      Key.DirectionUp -> {
                        moveActiveLeagueByVisibleDelta(-gridColumns)
                        true
                      }
                      Key.DirectionDown -> {
                        moveActiveLeagueByVisibleDelta(gridColumns)
                        true
                      }
                      Key.DirectionRight -> {
                        moveActiveLeagueByVisibleDelta(stepHorizontal)
                        true
                      }
                      Key.DirectionLeft -> {
                        moveActiveLeagueByVisibleDelta(-stepHorizontal)
                        true
                      }
                      else -> false
                    }
                  } else {
                    key == Key.DirectionUp ||
                      key == Key.DirectionDown ||
                      key == Key.DirectionLeft ||
                      key == Key.DirectionRight
                  }
                }
            } else {
              Modifier
            }

            LeagueGridCard(
              league = league,
              leagueLogoUrl = state.leagueLogoUrls[league.leagueKey],
              matchCount = state.leagueCounts[league.leagueKey] ?: 0,
              strings = strings,
              language = state.settings.language,
              isReorderLocked = isLocked,
              isDimmed = anyLocked && !isLocked,
              onClick = {
                if (isLocked) {
                  commitReorderMode()
                } else if (!anyLocked) {
                  onSelectLeague(league.leagueKey)
                }
              },
              onLongClick = {
                if (!anyLocked) {
                  enterReorderMode(league.leagueKey)
                }
              },
              modifier = cardModifier,
            )
          }
        }
      }

      // Compact floating bar shown ONLY while locked in reorder mode (touch & quick remote guidance)
      androidx.compose.animation.AnimatedVisibility(
        visible = reorderingKey != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
          border = BorderStroke(2.dp, BroadcastCrimsonBright),
          shadowElevation = 6.dp,
          modifier = Modifier.testTag("league_reorder_active_bar"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (isPhoneLayout) {
              TvActionButton(
                label = strings.leagueMoveUp,
                icon = Icons.Rounded.ArrowUpward,
                onClick = { moveActiveLeagueByVisibleDelta(-gridColumns) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.testTag("reorder_bar_up"),
              )
              TvActionButton(
                label = strings.leagueMoveDown,
                icon = Icons.Rounded.ArrowDownward,
                onClick = { moveActiveLeagueByVisibleDelta(gridColumns) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.testTag("reorder_bar_down"),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.OpenWith,
                contentDescription = null,
                tint = BroadcastCrimsonBright,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.leagueReorderActiveBadge,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = semantic.primaryTextColor,
              )
            }
            TvActionButton(
              label = "OK",
              icon = Icons.Rounded.Check,
              isPrimary = true,
              onClick = { commitReorderMode() },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.testTag("reorder_bar_save"),
            )
            TvActionButton(
              label = strings.dismiss,
              icon = Icons.Rounded.Close,
              onClick = { cancelReorderMode() },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.testTag("reorder_bar_cancel"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LeagueGridCard(
  league: LeagueEntry,
  leagueLogoUrl: String?,
  matchCount: Int,
  strings: AppStrings,
  language: AppLanguage,
  isReorderLocked: Boolean,
  isDimmed: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = when {
      isReorderLocked -> 1.045f
      isFocused -> 1.025f
      else -> 1f
    },
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "league_card_scale",
  )
  val semantic = OEFootThemeTokens.colors
  val flagUrl = if (league.countryCode.length == 2 && league.countryCode !in setOf("AF", "AS", "EU")) {
    "https://flagcdn.com/w80/${league.countryCode.lowercase()}.png"
  } else {
    null
  }
  val contentAlpha = if (isDimmed) 0.5f else 1f

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 92.dp)
      .tvSingleClickOrLongPress(
        enabled = !isDimmed,
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("league_card_${league.leagueKey}"),
    shape = RoundedCornerShape(12.dp),
    color = when {
      isReorderLocked -> BroadcastCrimson.copy(alpha = if (semantic.isDark) 0.28f else 0.16f)
      isFocused -> semantic.surfaceElevated
      else -> MaterialTheme.colorScheme.surface
    },
    border = BorderStroke(
      width = when {
        isReorderLocked -> 3.dp
        isFocused -> 1.75.dp
        else -> 1.dp
      },
      color = when {
        isReorderLocked -> BroadcastCrimsonBright
        isFocused -> semantic.focusRing.copy(alpha = 0.9f)
        else -> semantic.cardBorder.copy(alpha = if (isDimmed) 0.3f else 0.6f)
      },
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
            color = if (isReorderLocked) BroadcastCrimson else MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "#${league.priorityOrder}",
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
              color = if (isReorderLocked) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          CountryFlagBadge(flagUrl = flagUrl, countryCode = league.countryCode)
        }
        LeagueBadgeImage(logoUrl = leagueLogoUrl, league = league, size = 26.dp)
      }

      Column(
        modifier = Modifier.padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = league.displayName(language),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
          maxLines = 2,
          softWrap = true,
        )
        if (isReorderLocked) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = BroadcastCrimson.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, BroadcastCrimsonBright.copy(alpha = 0.8f)),
          ) {
            Text(
              text = strings.leagueReorderActiveBadge,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = BroadcastCrimsonBright,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        } else {
          Text(
            text = strings.matchCount(matchCount),
            style = MaterialTheme.typography.labelMedium,
            color = (if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
              .copy(alpha = contentAlpha),
          )
        }
      }
    }
  }
}

private enum class LeagueDetailTab {
  PREVIOUS,
  LIVE,
  UPCOMING,
  STANDINGS,
}

@Composable
private fun LeagueFixturesDetailView(
  league: LeagueEntry,
  isPhoneLayout: Boolean,
  state: TvUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onOpenMatchDetails: (MatchItem) -> Unit,
  onRefreshStandings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.settings.language
  val semantic = OEFootThemeTokens.colors
  val leagueLogoUrl = state.leagueLogoUrls[league.leagueKey] ?: state.leagueWindowMatches.firstOrNull()?.leagueLogoUrl
  val leagueFlagUrl = if (league.countryCode.length == 2 && league.countryCode !in setOf("AF", "AS", "EU")) {
    "https://flagcdn.com/w80/${league.countryCode.lowercase()}.png"
  } else {
    state.leagueWindowMatches.firstOrNull()?.resolvedFlagUrl(league.countryCode)
  }

  val previousMatches = remember(state.leagueWindowMatches) {
    state.leagueWindowMatches
      .filter { it.status == MatchStatus.FINISHED }
      .sortedWith(compareByDescending<MatchItem> { it.kickoffEpochMillis }.thenByDescending { it.localDateCasablanca })
  }
  val liveMatches = remember(state.leagueWindowMatches) {
    state.leagueWindowMatches
      .filter { it.status == MatchStatus.LIVE }
      .sortedWith(compareBy<MatchItem> { it.kickoffEpochMillis }.thenBy { it.kickoffTime24 })
  }
  val upcomingMatches = remember(state.leagueWindowMatches) {
    state.leagueWindowMatches
      .filter { it.status == MatchStatus.UPCOMING }
      .sortedWith(compareBy<MatchItem> { it.kickoffEpochMillis }.thenBy { it.localDateCasablanca })
  }
  val leagueStandings = remember(state.standingsList, league.leagueKey) {
    state.standingsList.firstOrNull { it.leagueKey == league.leagueKey }
  }

  // Confirmed default rule: LIVE if live matches exist for this league, otherwise UPCOMING.
  var selectedTab by remember(league.leagueKey) {
    mutableStateOf(if (liveMatches.isNotEmpty()) LeagueDetailTab.LIVE else LeagueDetailTab.UPCOMING)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("screen_league_detail"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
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
      LeagueBadgeImage(logoUrl = leagueLogoUrl, league = league, size = 28.dp)
      CountryFlagBadge(flagUrl = leagueFlagUrl, countryCode = league.countryCode)
      Text(
        text = league.displayName(lang),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // 4 D-Pad-friendly detail tabs
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.testTag("league_detail_tabs_row"),
    ) {
      item {
        TvFilterPill(
          label = "${strings.leagueTabPrevious} (${previousMatches.size})",
          selected = selectedTab == LeagueDetailTab.PREVIOUS,
          onClick = { selectedTab = LeagueDetailTab.PREVIOUS },
          modifier = Modifier.testTag("league_tab_previous"),
        )
      }
      item {
        TvFilterPill(
          label = "${strings.leagueTabLive} (${liveMatches.size})",
          selected = selectedTab == LeagueDetailTab.LIVE,
          leadingDotColor = if (liveMatches.isNotEmpty()) semantic.livePulse else null,
          onClick = { selectedTab = LeagueDetailTab.LIVE },
          modifier = Modifier.testTag("league_tab_live"),
        )
      }
      item {
        TvFilterPill(
          label = "${strings.leagueTabUpcoming} (${upcomingMatches.size})",
          selected = selectedTab == LeagueDetailTab.UPCOMING,
          onClick = { selectedTab = LeagueDetailTab.UPCOMING },
          modifier = Modifier.testTag("league_tab_upcoming"),
        )
      }
      item {
        TvFilterPill(
          label = strings.leagueTabStandings,
          selected = selectedTab == LeagueDetailTab.STANDINGS,
          onClick = { selectedTab = LeagueDetailTab.STANDINGS },
          modifier = Modifier.testTag("league_tab_standings"),
        )
      }
    }

    when (selectedTab) {
      LeagueDetailTab.STANDINGS -> {
        LeagueStandingsTableContent(
          standings = leagueStandings,
          league = league,
          leagueLogoUrl = leagueLogoUrl,
          language = lang,
          isPhoneLayout = isPhoneLayout,
          isRefreshing = state.isRefreshingStandings || state.isRefreshing,
          strings = strings,
          onRefresh = onRefreshStandings,
          modifier = Modifier.weight(1f),
        )
      }
      LeagueDetailTab.PREVIOUS, LeagueDetailTab.LIVE, LeagueDetailTab.UPCOMING -> {
        val tabMatches = when (selectedTab) {
          LeagueDetailTab.PREVIOUS -> previousMatches
          LeagueDetailTab.LIVE -> liveMatches
          LeagueDetailTab.UPCOMING -> upcomingMatches
          LeagueDetailTab.STANDINGS -> emptyList()
        }
        val emptyText = when (selectedTab) {
          LeagueDetailTab.PREVIOUS -> strings.leagueEmptyPrevious
          LeagueDetailTab.LIVE -> strings.leagueEmptyLive
          LeagueDetailTab.UPCOMING -> strings.leagueEmptyUpcoming
          LeagueDetailTab.STANDINGS -> strings.standingsEmptyTitle
        }

        if (tabMatches.isEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(36.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = emptyText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(
              items = tabMatches,
              key = { "${selectedTab.name}_${it.id}" },
            ) { match ->
              if (isPhoneLayout) {
                PhoneMatchCard(
                  match = match,
                  defaultCountryCode = league.countryCode,
                  language = lang,
                  use24Hour = state.settings.use24HourFormat,
                  timezoneId = state.settings.timezoneId,
                  strings = strings,
                  leagueEntry = league,
                  leagueLogoUrl = leagueLogoUrl,
                  showFullDateTime = true,
                  onOpenDetails = { onOpenMatchDetails(match) },
                )
              } else {
                MatchRowCard(
                  match = match,
                  defaultCountryCode = league.countryCode,
                  language = lang,
                  use24Hour = state.settings.use24HourFormat,
                  timezoneId = state.settings.timezoneId,
                  strings = strings,
                  leagueEntry = league,
                  leagueLogoUrl = leagueLogoUrl,
                  showFullDateTime = true,
                  onOpenDetails = { onOpenMatchDetails(match) },
                )
              }
            }
          }
        }
      }
    }
  }
}
