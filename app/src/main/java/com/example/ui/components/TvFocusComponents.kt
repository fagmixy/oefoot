package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.time.CasablancaTime
import com.example.ui.TvDestination
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OELiveThemeTokens
import com.example.ui.theme.ScoreDisplayStyle

@Composable
fun OELiveBrandMark(modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val onBg = MaterialTheme.colorScheme.onBackground
  val logoCd = stringResource(R.string.cd_app_logo)

  Row(
    modifier = modifier.semantics { contentDescription = logoCd },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Canvas(modifier = Modifier.size(30.dp)) {
      val radius = size.minDimension / 2f
      drawCircle(
        color = primary.copy(alpha = 0.16f),
        radius = radius,
      )
      drawCircle(
        color = primary,
        radius = radius - 1.5.dp.toPx(),
        style = Stroke(width = 2.dp.toPx()),
      )
      val path = Path().apply {
        moveTo(size.width * 0.38f, size.height * 0.28f)
        lineTo(size.width * 0.72f, size.height * 0.50f)
        lineTo(size.width * 0.38f, size.height * 0.72f)
        close()
      }
      drawPath(path = path, color = primary)
      drawCircle(
        color = primary,
        radius = 2.dp.toPx(),
        center = Offset(size.width * 0.78f, size.height * 0.24f),
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "OE",
        color = onBg,
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        maxLines = 1,
      )
      Text(
        text = "Live",
        color = primary,
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun TvTopNavBar(
  activeTab: TvDestination,
  isDarkMode: Boolean,
  favoriteCount: Int,
  isRefreshing: Boolean,
  strings: AppStrings,
  homeFocusRequester: FocusRequester,
  onSelectTab: (TvDestination) -> Unit,
  onToggleTheme: () -> Unit,
  onOpenFavorites: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    tonalElevation = 2.dp,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      OELiveBrandMark(modifier = Modifier.testTag("brand_logo"))

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopNavTabItem(
          label = strings.tabHome,
          icon = Icons.Rounded.Home,
          selected = activeTab == TvDestination.HOME,
          onClick = { onSelectTab(TvDestination.HOME) },
          modifier = Modifier
            .focusRequester(homeFocusRequester)
            .testTag("nav_tab_home"),
        )
        TopNavTabItem(
          label = strings.tabMatches,
          icon = Icons.Rounded.SportsSoccer,
          selected = activeTab == TvDestination.MATCHES,
          onClick = { onSelectTab(TvDestination.MATCHES) },
          modifier = Modifier.testTag("nav_tab_matches"),
        )
        TopNavTabItem(
          label = strings.tabLeagues,
          icon = Icons.Rounded.EmojiEvents,
          selected = activeTab == TvDestination.LEAGUES,
          onClick = { onSelectTab(TvDestination.LEAGUES) },
          modifier = Modifier.testTag("nav_tab_leagues"),
        )
        TopNavTabItem(
          label = strings.tabSettings,
          icon = Icons.Rounded.Settings,
          selected = activeTab == TvDestination.SETTINGS,
          onClick = { onSelectTab(TvDestination.SETTINGS) },
          modifier = Modifier.testTag("nav_tab_settings"),
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopUtilityButton(
          icon = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
          contentDescription = stringResource(R.string.cd_toggle_theme),
          onClick = onToggleTheme,
          modifier = Modifier.testTag("top_toggle_theme_button"),
        )

        TopFavoritesButton(
          count = favoriteCount,
          contentDescription = stringResource(R.string.cd_open_favorites),
          onClick = onOpenFavorites,
          modifier = Modifier.testTag("top_favorites_button"),
        )

        TopUtilityButton(
          icon = Icons.Outlined.Refresh,
          contentDescription = stringResource(R.string.cd_refresh_fixtures),
          isLoading = isRefreshing,
          onClick = onRefresh,
          modifier = Modifier.testTag("top_refresh_button"),
        )
      }
    }
  }
}

@Composable
private fun TopNavTabItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.05f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val containerColor = when {
    selected -> MaterialTheme.colorScheme.primary
    isFocused -> semantic.surfaceElevated
    else -> Color.Transparent
  }
  val contentColor = when {
    selected -> MaterialTheme.colorScheme.onPrimary
    isFocused -> MaterialTheme.colorScheme.onBackground
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = if (isFocused) BorderStroke(2.5.dp, semantic.focusRing) else null,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        color = contentColor,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun TopUtilityButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isLoading: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.06f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "util_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = modifier
      .scale(scale)
      .size(48.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(enabled = !isLoading, onClick = onClick)
      .semantics { this.contentDescription = contentDescription },
    shape = CircleShape,
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else 1.dp,
      color = if (isFocused) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.7f),
    ),
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.primary,
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun TopFavoritesButton(
  count: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.05f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "fav_btn_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick)
      .semantics { this.contentDescription = contentDescription },
    shape = RoundedCornerShape(24.dp),
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else 1.dp,
      color = if (isFocused) semantic.focusRing else semantic.cardBorder.copy(alpha = 0.7f),
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (count > 0) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = null,
        tint = if (count > 0) semantic.favoriteGold else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = count.toString(),
        style = BadgeMonoStyle.copy(fontSize = 12.sp),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun TvFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  sublabel: String? = null,
  leadingDotColor: Color? = null,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "pill_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val bg = when {
    selected -> MaterialTheme.colorScheme.primaryContainer
    isFocused -> semantic.surfaceElevated
    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
  }
  val fg = when {
    selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurface
  }

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else if (selected) 1.5.dp else 1.dp,
      color = when {
        isFocused -> semantic.focusRing
        selected -> MaterialTheme.colorScheme.primary
        else -> semantic.cardBorder.copy(alpha = 0.65f)
      },
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (leadingDotColor != null) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(leadingDotColor),
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = label,
          color = fg,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          maxLines = 1,
        )
        if (!sublabel.isNullOrBlank()) {
          Text(
            text = sublabel,
            color = fg.copy(alpha = 0.72f),
            style = BadgeMonoStyle.copy(fontSize = 10.sp),
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun LivePulseBadge(
  label: String,
  minute: String? = null,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  val transition = rememberInfiniteTransition(label = "live_pulse")
  val dotAlpha by transition.animateFloat(
    initialValue = 1f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 850),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "live_dot_alpha",
  )

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = semantic.liveSurface,
    border = BorderStroke(1.dp, semantic.livePulse.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(semantic.livePulse.copy(alpha = dotAlpha)),
      )
      Text(
        text = if (!minute.isNullOrBlank()) "$label  $minute" else label,
        color = semantic.livePulse,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

/**
 * TV Match Row Card — strictly displays teams, score or 24h HH:mm kickoff,
 * live/FT/scheduled status, and favorite toggle button. No channels or commentators.
 */
@Composable
fun MatchRowCard(
  match: MatchItem,
  language: AppLanguage,
  use24Hour: Boolean,
  isFavorite: Boolean,
  strings: AppStrings,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isRowFocused by remember { mutableStateOf(false) }
  var isStarFocused by remember { mutableStateOf(false) }
  val highlighted = isRowFocused || isStarFocused
  val scale by animateFloatAsState(
    targetValue = if (isRowFocused) 1.015f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "match_card_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val formattedTime = CasablancaTime.formatTimeFrom24(match.kickoffTime24, use24Hour)
  val favCd = stringResource(R.string.cd_toggle_favorite)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 68.dp)
      .onFocusChanged { isRowFocused = it.isFocused }
      .focusable()
      .clickable(onClick = onToggleFavorite)
      .testTag("match_card_${match.id}"),
    shape = RoundedCornerShape(14.dp),
    color = if (highlighted) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (highlighted) 2.5.dp else 1.dp,
      color = when {
        highlighted -> semantic.focusRing
        match.status == MatchStatus.LIVE -> semantic.livePulse.copy(alpha = 0.45f)
        else -> semantic.cardBorder.copy(alpha = 0.7f)
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Status column
      Box(
        modifier = Modifier.width(104.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        when (match.status) {
          MatchStatus.LIVE -> LivePulseBadge(
            label = strings.statusLive,
            minute = match.minute,
          )
          MatchStatus.FINISHED -> Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = strings.statusFinished,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          MatchStatus.UPCOMING -> Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          ) {
            Text(
              text = strings.statusUpcoming,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      // Home Team
      Text(
        text = match.homeName(language),
        modifier = Modifier.weight(1f),
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      // Center Score / 24h Time Box
      Surface(
        modifier = Modifier.widthIn(min = 106.dp),
        shape = RoundedCornerShape(10.dp),
        color = when (match.status) {
          MatchStatus.LIVE -> semantic.liveSurface
          MatchStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
          MatchStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = BorderStroke(
          width = 1.dp,
          color = if (match.status == MatchStatus.LIVE) {
            semantic.livePulse.copy(alpha = 0.4f)
          } else {
            semantic.cardBorder.copy(alpha = 0.5f)
          },
        ),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (match.status == MatchStatus.UPCOMING || match.homeScore == null || match.awayScore == null) {
            Text(
              text = formattedTime,
              style = ClockTabularStyle,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
            )
          } else {
            Text(
              text = "${match.homeScore}  -  ${match.awayScore}",
              style = ScoreDisplayStyle,
              color = if (match.status == MatchStatus.LIVE) {
                semantic.livePulse
              } else {
                MaterialTheme.colorScheme.onSurface
              },
              maxLines = 1,
            )
          }
        }
      }

      // Away Team
      Text(
        text = match.awayName(language),
        modifier = Modifier.weight(1f),
        textAlign = TextAlign.Start,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      // Favorite toggle button (48.dp touch/focus target)
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(
            when {
              isStarFocused -> MaterialTheme.colorScheme.primaryContainer
              isFavorite -> semantic.favoriteGold.copy(alpha = 0.14f)
              else -> Color.Transparent
            },
          )
          .border(
            width = if (isStarFocused) 2.dp else 0.dp,
            color = if (isStarFocused) semantic.focusRing else Color.Transparent,
            shape = CircleShape,
          )
          .onFocusChanged { isStarFocused = it.isFocused }
          .focusable()
          .clickable(onClick = onToggleFavorite)
          .semantics { contentDescription = favCd }
          .testTag("fav_toggle_${match.id}"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
          contentDescription = null,
          tint = if (isFavorite) semantic.favoriteGold else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
fun TvActionButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  isPrimary: Boolean = false,
  isLoading: Boolean = false,
  contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "action_btn_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val bg = when {
    isPrimary -> MaterialTheme.colorScheme.primary
    isFocused -> semantic.surfaceElevated
    else -> MaterialTheme.colorScheme.surfaceVariant
  }
  val fg = when {
    isPrimary -> MaterialTheme.colorScheme.onPrimary
    else -> MaterialTheme.colorScheme.onSurface
  }

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .focusable()
      .clickable(enabled = !isLoading, onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else if (!isPrimary) 1.dp else 0.dp,
      color = if (isFocused) semantic.focusRing else semantic.cardBorder,
    ),
  ) {
    Row(
      modifier = Modifier.padding(contentPadding),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
          color = fg,
        )
      } else if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = label,
        color = fg,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun LeagueSectionHeader(
  priorityOrder: Int,
  shortCode: String,
  leagueName: String,
  countText: String,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 12.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = "#$priorityOrder",
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          style = BadgeMonoStyle,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, OELiveThemeTokens.colors.cardBorder.copy(alpha = 0.6f)),
      ) {
        Text(
          text = shortCode,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          style = BadgeMonoStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = leagueName,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
      )
    }
    Text(
      text = countText,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
