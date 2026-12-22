package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.LeagueEntry
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.NetworkStatus
import com.example.data.model.NetworkTransport
import com.example.data.time.CasablancaTime
import com.example.ui.TvDestination
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OELiveThemeTokens
import com.example.ui.theme.ScoreDisplayStyle
import kotlinx.coroutines.delay

/**
 * Root-cause D-Pad single-click modifier for Android TV.
 * Ensures ONE focus stop and immediate single execution on DirectionCenter / Enter / NumPadEnter / click.
 */
fun Modifier.tvSingleClick(
  enabled: Boolean = true,
  onFocusedChanged: (Boolean) -> Unit = {},
  onClick: () -> Unit,
): Modifier = composed {
  val currentOnClick by rememberUpdatedState(onClick)
  val lastFireAt = remember { mutableLongStateOf(0L) }
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()
  var isFocused by remember { mutableStateOf(false) }

  LaunchedEffect(isFocused, isHovered) {
    onFocusedChanged(isFocused || isHovered)
  }

  val fireOnce = {
    val now = SystemClock.elapsedRealtime()
    if (now - lastFireAt.longValue >= 220L) {
      lastFireAt.longValue = now
      currentOnClick()
    }
  }

  this
    .hoverable(interactionSource = interactionSource, enabled = enabled)
    .onFocusChanged { isFocused = it.isFocused }
    .onKeyEvent { keyEvent ->
      if (!enabled) return@onKeyEvent false
      val isConfirmKey = keyEvent.key == Key.DirectionCenter ||
        keyEvent.key == Key.Enter ||
        keyEvent.key == Key.NumPadEnter
      if (!isConfirmKey) return@onKeyEvent false
      when (keyEvent.type) {
        KeyEventType.KeyDown -> {
          if (keyEvent.nativeKeyEvent.repeatCount == 0) {
            fireOnce()
          }
          true
        }
        KeyEventType.KeyUp -> true
        else -> false
      }
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = fireOnce,
    )
}

/**
 * Supports both instant single-click (short OK/Enter press or tap) AND
 * long-press (~550ms OK/Enter hold on TV remote OR touch long-press on Phone).
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvSingleClickOrLongPress(
  enabled: Boolean = true,
  onFocusedChanged: (Boolean) -> Unit = {},
  onClick: () -> Unit,
  onLongClick: () -> Unit,
): Modifier = composed {
  val currentOnClick by rememberUpdatedState(onClick)
  val currentOnLongClick by rememberUpdatedState(onLongClick)
  val lastFireAt = remember { mutableLongStateOf(0L) }
  val isKeyPressed = remember { mutableStateOf(false) }
  val longPressTriggered = remember { mutableStateOf(false) }
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()
  var isFocused by remember { mutableStateOf(false) }

  LaunchedEffect(isFocused, isHovered) {
    onFocusedChanged(isFocused || isHovered)
  }

  LaunchedEffect(isKeyPressed.value, enabled) {
    if (isKeyPressed.value && enabled) {
      delay(550L)
      if (isKeyPressed.value && !longPressTriggered.value) {
        longPressTriggered.value = true
        lastFireAt.longValue = SystemClock.elapsedRealtime()
        currentOnLongClick()
      }
    }
  }

  val fireClickOnce = {
    val now = SystemClock.elapsedRealtime()
    if (now - lastFireAt.longValue >= 220L) {
      lastFireAt.longValue = now
      currentOnClick()
    }
  }

  val fireLongOnce = {
    val now = SystemClock.elapsedRealtime()
    if (now - lastFireAt.longValue >= 320L) {
      lastFireAt.longValue = now
      currentOnLongClick()
    }
  }

  this
    .hoverable(interactionSource = interactionSource, enabled = enabled)
    .onFocusChanged { isFocused = it.isFocused }
    .onKeyEvent { keyEvent ->
      if (!enabled) return@onKeyEvent false
      val isConfirmKey = keyEvent.key == Key.DirectionCenter ||
        keyEvent.key == Key.Enter ||
        keyEvent.key == Key.NumPadEnter
      if (!isConfirmKey) return@onKeyEvent false
      when (keyEvent.type) {
        KeyEventType.KeyDown -> {
          if (keyEvent.nativeKeyEvent.repeatCount == 0) {
            isKeyPressed.value = true
            longPressTriggered.value = false
          } else if (!longPressTriggered.value && keyEvent.nativeKeyEvent.eventTime - keyEvent.nativeKeyEvent.downTime >= 520L) {
            longPressTriggered.value = true
            fireLongOnce()
          }
          true
        }
        KeyEventType.KeyUp -> {
          val wasLong = longPressTriggered.value
          isKeyPressed.value = false
          longPressTriggered.value = false
          if (!wasLong) {
            fireClickOnce()
          }
          true
        }
        else -> false
      }
    }
    .combinedClickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = fireClickOnce,
      onLongClick = fireLongOnce,
    )
}

@Composable
fun OELiveBrandMark(modifier: Modifier = Modifier) {
  val isDark = OELiveThemeTokens.colors.isDark
  val logoCd = stringResource(R.string.cd_app_logo)

  Surface(
    modifier = modifier.semantics { contentDescription = logoCd },
    shape = RoundedCornerShape(10.dp),
    color = if (isDark) Color.Transparent else Color(0xFF0E1015),
  ) {
    Image(
      painter = painterResource(id = R.drawable.oelive_brand_logo),
      contentDescription = logoCd,
      modifier = Modifier
        .height(34.dp)
        .padding(horizontal = if (isDark) 0.dp else 8.dp, vertical = if (isDark) 0.dp else 3.dp),
      contentScale = ContentScale.Fit,
    )
  }
}

@Composable
fun TvTopNavBar(
  activeTab: TvDestination,
  isDarkMode: Boolean,
  liveCountNow: Int,
  favoriteCount: Int,
  isRefreshing: Boolean,
  currentClock24: String,
  networkStatus: NetworkStatus,
  strings: AppStrings,
  onSelectTab: (TvDestination) -> Unit,
  onToggleTheme: () -> Unit,
  onOpenFavorites: () -> Unit,
  onOpenNetworkDialog: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    tonalElevation = 1.dp,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      OELiveBrandMark(modifier = Modifier.testTag("brand_logo"))

      Row(
        modifier = Modifier
          .weight(1f, fill = false)
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopNavTabItem(
          label = strings.tabHome,
          icon = Icons.Rounded.Home,
          selected = activeTab == TvDestination.HOME,
          onClick = { onSelectTab(TvDestination.HOME) },
          modifier = Modifier.testTag("nav_tab_home"),
        )
        TopNavTabItem(
          label = if (liveCountNow > 0) "${strings.tabLive} ($liveCountNow)" else strings.tabLive,
          icon = Icons.Rounded.LiveTv,
          selected = activeTab == TvDestination.LIVE,
          showLiveDot = liveCountNow > 0,
          onClick = { onSelectTab(TvDestination.LIVE) },
          modifier = Modifier.testTag("nav_tab_live"),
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
          label = strings.tabStandings,
          icon = Icons.Rounded.FormatListNumbered,
          selected = activeTab == TvDestination.STANDINGS,
          onClick = { onSelectTab(TvDestination.STANDINGS) },
          modifier = Modifier.testTag("nav_tab_standings"),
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopClockChip(
          time24 = currentClock24,
          modifier = Modifier.testTag("top_clock_chip"),
        )

        TopNetworkBadge(
          status = networkStatus,
          contentDescription = if (networkStatus.isConnected) strings.networkOnline else strings.networkOffline,
          onClick = onOpenNetworkDialog,
          modifier = Modifier.testTag("top_network_button"),
        )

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
fun TopClockChip(
  time24: String,
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.55f)),
  ) {
    Text(
      text = time24,
      modifier = Modifier.padding(
        horizontal = if (compact) 8.dp else 11.dp,
        vertical = if (compact) 4.dp else 6.dp,
      ),
      style = ClockTabularStyle.copy(
        fontSize = ((if (compact) 12.5f else 14.5f) * semantic.fontScale).coerceAtMost(20f).sp,
        fontWeight = FontWeight.Bold,
      ),
      color = semantic.primaryTextColor,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
fun TopNetworkBadge(
  status: NetworkStatus,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.05f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "net_badge_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val onlineColor = if (semantic.isDark) Color(0xFF22C55E) else Color(0xFF15803D)
  val offlineColor = if (semantic.isDark) Color(0xFFEF4444) else Color(0xFFB91C1C)
  val tint = if (status.isConnected) onlineColor else offlineColor
  val icon = when {
    !status.isConnected -> Icons.Rounded.WifiOff
    status.transport == NetworkTransport.ETHERNET -> Icons.Rounded.SettingsEthernet
    status.transport == NetworkTransport.CELLULAR -> Icons.Rounded.SignalCellularAlt
    else -> Icons.Rounded.Wifi
  }

  Surface(
    modifier = modifier
      .scale(scale)
      .size(48.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      )
      .semantics { this.contentDescription = contentDescription },
    shape = CircleShape,
    color = if (isFocused) tint.copy(alpha = 0.2f) else tint.copy(alpha = 0.1f),
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = if (isFocused) semantic.focusRing else tint.copy(alpha = 0.55f),
    ),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(21.dp),
      )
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
  showLiveDot: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.035f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nav_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val contentColor = when {
    selected || isFocused -> semantic.primaryTextColor
    else -> semantic.primaryTextColor.copy(alpha = 0.78f)
  }
  val iconTint = when {
    selected || isFocused -> semantic.focusRing
    else -> semantic.primaryTextColor.copy(alpha = 0.75f)
  }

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
    } else {
      null
    },
  ) {
    Box(
      modifier = Modifier.heightIn(min = 48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        if (showLiveDot) {
          PulsingDot(
            color = semantic.livePulse,
            size = 8.dp,
          )
        } else {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = label,
          color = contentColor,
          style = MaterialTheme.typography.labelLarge.copy(
            fontSize = (15f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          softWrap = false,
        )
      }
      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .width(30.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(semantic.focusRing),
        )
      }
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
    targetValue = if (isFocused) 1.05f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "util_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = modifier
      .scale(scale)
      .size(48.dp)
      .tvSingleClick(
        enabled = !isLoading,
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      )
      .semantics { this.contentDescription = contentDescription },
    shape = CircleShape,
    color = if (isFocused) semantic.surfaceElevated else Color.Transparent,
    border = if (isFocused) {
      BorderStroke(2.dp, semantic.focusRing)
    } else {
      BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.55f))
    },
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = semantic.focusRing,
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (isFocused) semantic.focusRing else semantic.primaryTextColor,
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
    targetValue = if (isFocused) 1.04f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "fav_btn_scale",
  )
  val semantic = OELiveThemeTokens.colors

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      )
      .semantics { this.contentDescription = contentDescription },
    shape = RoundedCornerShape(24.dp),
    color = if (isFocused) semantic.surfaceElevated else Color.Transparent,
    border = if (isFocused) {
      BorderStroke(2.dp, semantic.focusRing)
    } else {
      BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.55f))
    },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = if (count > 0) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = null,
        tint = if (count > 0) semantic.favoriteGold else semantic.primaryTextColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = count.toString(),
        style = BadgeMonoStyle.copy(fontSize = (13f * semantic.fontScale).sp),
        color = semantic.primaryTextColor,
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
    targetValue = if (isFocused) 1.03f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "pill_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val fg = when {
    selected || isFocused -> semantic.primaryTextColor
    else -> semantic.primaryTextColor.copy(alpha = 0.80f)
  }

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
    } else if (!selected) {
      BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.35f))
    } else {
      null
    },
  ) {
    Box(
      modifier = Modifier.heightIn(min = 48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
            style = MaterialTheme.typography.labelLarge.copy(
              fontSize = (14f * semantic.fontScale).sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
          if (!sublabel.isNullOrBlank()) {
            Text(
              text = sublabel,
              color = fg.copy(alpha = if (selected || isFocused) 0.96f else 0.76f),
              style = BadgeMonoStyle.copy(
                fontSize = (11.5f * semantic.fontScale).sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
          }
        }
      }
      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 3.dp)
            .width(28.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(semantic.focusRing),
        )
      }
    }
  }
}

@Composable
private fun PulsingDot(color: Color, size: Dp = 7.dp) {
  val transition = rememberInfiniteTransition(label = "live_pulse")
  val dotAlpha by transition.animateFloat(
    initialValue = 1f,
    targetValue = 0.3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 800),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "live_dot_alpha",
  )
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .background(color.copy(alpha = dotAlpha)),
  )
}

@Composable
fun LivePulseBadge(
  label: String,
  minute: String? = null,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = semantic.liveSurface,
    border = BorderStroke(1.dp, semantic.livePulse.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      PulsingDot(color = semantic.livePulse, size = 6.dp)
      Text(
        text = if (!minute.isNullOrBlank()) "$label  $minute" else label,
        color = semantic.livePulse,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = (11.5f * semantic.fontScale).sp,
          fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
      )
    }
  }
}

private val MONOGRAM_SKIP_PREFIXES = setOf(
  "fc", "sc", "ac", "as", "cf", "afc", "rc", "cd", "club", "team", "the",
  "نادي", "منتخب", "فريق", "الجمعية",
)

private fun extractClubMonogram(rawName: String): String {
  val words = rawName
    .trim()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
  val meaningful = words.firstOrNull { it.lowercase() !in MONOGRAM_SKIP_PREFIXES } ?: words.firstOrNull()
  val clean = meaningful?.filter { it.isLetterOrDigit() }.orEmpty()
  return clean.take(2).uppercase()
}

@Composable
fun TeamCrestImage(
  logoUrl: String?,
  teamName: String,
  size: Dp = 28.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val semantic = OELiveThemeTokens.colors
  val monogram = remember(teamName) { extractClubMonogram(teamName) }
  val sizePx = remember(size, density) { with(density) { size.roundToPx().coerceAtLeast(32) } }

  if (!logoUrl.isNullOrBlank()) {
    val request = remember(logoUrl, sizePx) {
      ImageRequest.Builder(context)
        .data(logoUrl)
        .size(sizePx, sizePx)
        .precision(Precision.INEXACT)
        .crossfade(true)
        .memoryCacheKey(logoUrl)
        .diskCacheKey(logoUrl)
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .build()
    }
    SubcomposeAsyncImage(
      model = request,
      contentDescription = teamName,
      contentScale = ContentScale.Fit,
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.08f))
        .padding(2.dp),
      loading = { CrestFallback(monogram = monogram, size = size, borderColor = semantic.cardBorder) },
      error = { CrestFallback(monogram = monogram, size = size, borderColor = semantic.cardBorder) },
    )
  } else {
    CrestFallback(monogram = monogram, size = size, borderColor = semantic.cardBorder, modifier = modifier)
  }
}

@Composable
private fun CrestFallback(
  monogram: String,
  size: Dp,
  borderColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .border(1.dp, borderColor.copy(alpha = 0.5f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (monogram.isNotBlank()) {
      Text(
        text = monogram,
        style = BadgeMonoStyle.copy(fontSize = 9.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    } else {
      Icon(
        imageVector = Icons.Outlined.Shield,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(size * 0.55f),
      )
    }
  }
}

@Composable
fun CountryFlagBadge(
  flagUrl: String?,
  countryCode: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val semantic = OELiveThemeTokens.colors
  val width = 20.dp
  val height = 14.dp
  val widthPx = remember(density) { with(density) { width.roundToPx().coerceAtLeast(24) } }
  val heightPx = remember(density) { with(density) { height.roundToPx().coerceAtLeast(16) } }

  if (!flagUrl.isNullOrBlank()) {
    val request = remember(flagUrl, widthPx, heightPx) {
      ImageRequest.Builder(context)
        .data(flagUrl)
        .size(widthPx, heightPx)
        .precision(Precision.INEXACT)
        .crossfade(true)
        .memoryCacheKey(flagUrl)
        .diskCacheKey(flagUrl)
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .build()
    }
    SubcomposeAsyncImage(
      model = request,
      contentDescription = countryCode ?: "flag",
      contentScale = ContentScale.Crop,
      modifier = modifier
        .size(width = width, height = height)
        .clip(RoundedCornerShape(3.dp))
        .border(0.5.dp, semantic.cardBorder.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
      loading = { FlagFallback(countryCode, width, height) },
      error = { FlagFallback(countryCode, width, height) },
    )
  } else {
    FlagFallback(countryCode, width, height, modifier = modifier)
  }
}

@Composable
private fun FlagFallback(
  countryCode: String?,
  width: Dp,
  height: Dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(width = width, height = height)
      .clip(RoundedCornerShape(3.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center,
  ) {
    if (!countryCode.isNullOrBlank() && countryCode.length == 2 && countryCode !in setOf("AF", "AS", "EU")) {
      Text(
        text = countryCode,
        style = BadgeMonoStyle.copy(fontSize = 7.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Public,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(11.dp),
      )
    }
  }
}

@Composable
fun LeagueBadgeImage(
  logoUrl: String?,
  league: LeagueEntry,
  size: Dp = 24.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val semantic = OELiveThemeTokens.colors
  val resolvedUrl = logoUrl ?: league.defaultLogoUrl
  val sizePx = remember(size, density) { with(density) { size.roundToPx().coerceAtLeast(32) } }

  if (!resolvedUrl.isNullOrBlank()) {
    val request = remember(resolvedUrl, sizePx) {
      ImageRequest.Builder(context)
        .data(resolvedUrl)
        .size(sizePx, sizePx)
        .precision(Precision.INEXACT)
        .crossfade(true)
        .memoryCacheKey(resolvedUrl)
        .diskCacheKey(resolvedUrl)
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .build()
    }
    SubcomposeAsyncImage(
      model = request,
      contentDescription = league.nameEn,
      contentScale = ContentScale.Fit,
      modifier = modifier
        .size(size)
        .clip(RoundedCornerShape(6.dp))
        .background(Color.White.copy(alpha = 0.08f))
        .padding(2.dp),
      loading = { LeagueCodeBox(league.shortCode, size, semantic.cardBorder) },
      error = { LeagueCodeBox(league.shortCode, size, semantic.cardBorder) },
    )
  } else {
    LeagueCodeBox(league.shortCode, size, semantic.cardBorder, modifier = modifier)
  }
}

@Composable
private fun LeagueCodeBox(
  shortCode: String,
  size: Dp,
  borderColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(size)
      .widthIn(min = size + 12.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .border(1.dp, borderColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
      .padding(horizontal = 5.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = shortCode,
      style = BadgeMonoStyle.copy(fontSize = 9.sp),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
fun MatchRowCard(
  match: MatchItem,
  defaultCountryCode: String,
  language: AppLanguage,
  use24Hour: Boolean,
  isFavorite: Boolean,
  strings: AppStrings,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
  timezoneId: String = CasablancaTime.TIMEZONE_ID,
) {
  var isRowFocused by remember { mutableStateOf(false) }
  var isStarFocused by remember { mutableStateOf(false) }
  val highlighted = isRowFocused || isStarFocused
  val scale by animateFloatAsState(
    targetValue = if (isRowFocused) 1.01f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "match_card_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val formattedTime = if (match.kickoffEpochMillis > 0L) {
    CasablancaTime.formatEpochTime(match.kickoffEpochMillis, use24Hour, timezoneId)
  } else {
    CasablancaTime.formatTimeFrom24(match.kickoffTime24, use24Hour)
  }
  val favCd = stringResource(R.string.cd_toggle_favorite)
  val flagUrl = match.resolvedFlagUrl(defaultCountryCode)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 60.dp)
      .tvSingleClick(
        onFocusedChanged = { isRowFocused = it },
        onClick = onToggleFavorite,
      )
      .testTag("match_card_${match.id}"),
    shape = RoundedCornerShape(12.dp),
    color = if (highlighted) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (highlighted) 2.dp else 1.dp,
      color = when {
        highlighted -> semantic.focusRing
        match.status == MatchStatus.LIVE -> semantic.livePulse.copy(alpha = 0.5f)
        else -> semantic.cardBorder.copy(alpha = 0.6f)
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.width(116.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CountryFlagBadge(
          flagUrl = flagUrl,
          countryCode = match.countryCode ?: defaultCountryCode,
        )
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
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Home Team (full name, no truncation)
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
      ) {
        Text(
          text = match.homeName(language),
          modifier = Modifier
            .weight(1f, fill = false)
            .padding(end = 8.dp),
          textAlign = TextAlign.End,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = (15.5f * semantic.fontScale).sp,
            lineHeight = (20f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = semantic.primaryTextColor,
          maxLines = 3,
          softWrap = true,
        )
        TeamCrestImage(
          logoUrl = match.homeLogoUrl,
          teamName = match.homeName(language),
          size = 30.dp,
        )
      }

      // Center Score / Kickoff Box
      Surface(
        modifier = Modifier.widthIn(min = 98.dp),
        shape = RoundedCornerShape(8.dp),
        color = when (match.status) {
          MatchStatus.LIVE -> semantic.liveSurface
          MatchStatus.UPCOMING -> semantic.kickoffPillBg
          MatchStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        },
        border = BorderStroke(
          width = 1.dp,
          color = if (match.status == MatchStatus.LIVE) {
            semantic.livePulse.copy(alpha = 0.55f)
          } else {
            semantic.cardBorder.copy(alpha = 0.45f)
          },
        ),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (match.status == MatchStatus.UPCOMING || match.homeScore == null || match.awayScore == null) {
            Text(
              text = formattedTime,
              style = ClockTabularStyle.copy(fontSize = (16.5f * semantic.fontScale).sp),
              color = semantic.kickoffText,
              maxLines = 1,
            )
          } else {
            Text(
              text = "${match.homeScore}  -  ${match.awayScore}",
              style = ScoreDisplayStyle.copy(fontSize = (19.5f * semantic.fontScale).sp),
              color = if (match.status == MatchStatus.LIVE) {
                semantic.livePulse
              } else {
                semantic.primaryTextColor
              },
              maxLines = 1,
            )
          }
        }
      }

      // Away Team (full name, no truncation)
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
      ) {
        TeamCrestImage(
          logoUrl = match.awayLogoUrl,
          teamName = match.awayName(language),
          size = 30.dp,
        )
        Text(
          text = match.awayName(language),
          modifier = Modifier
            .weight(1f, fill = false)
            .padding(start = 8.dp),
          textAlign = TextAlign.Start,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = (15.5f * semantic.fontScale).sp,
            lineHeight = (20f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = semantic.primaryTextColor,
          maxLines = 3,
          softWrap = true,
        )
      }

      // Favorite toggle (48.dp touch target)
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
          .tvSingleClick(
            onFocusedChanged = { isStarFocused = it },
            onClick = onToggleFavorite,
          )
          .semantics { contentDescription = favCd }
          .testTag("fav_toggle_${match.id}"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
          contentDescription = null,
          tint = if (isFavorite) semantic.favoriteGold else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(21.dp),
        )
      }
    }
  }
}

/**
 * Vertical portrait-friendly match card for Phone layout mode.
 * Stacks status/time header above full-width Home and Away club rows so
 * names and scores never crowd or truncate on narrow screens.
 */
@Composable
fun PhoneMatchCard(
  match: MatchItem,
  defaultCountryCode: String,
  language: AppLanguage,
  use24Hour: Boolean,
  isFavorite: Boolean,
  strings: AppStrings,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
  timezoneId: String = CasablancaTime.TIMEZONE_ID,
) {
  var isFocused by remember { mutableStateOf(false) }
  val semantic = OELiveThemeTokens.colors
  val formattedTime = if (match.kickoffEpochMillis > 0L) {
    CasablancaTime.formatEpochTime(match.kickoffEpochMillis, use24Hour, timezoneId)
  } else {
    CasablancaTime.formatTimeFrom24(match.kickoffTime24, use24Hour)
  }
  val favCd = stringResource(R.string.cd_toggle_favorite)
  val flagUrl = match.resolvedFlagUrl(defaultCountryCode)
  val hasScore = match.status != MatchStatus.UPCOMING && match.homeScore != null && match.awayScore != null

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .tvSingleClick(
        onFocusedChanged = { isFocused = it },
        onClick = onToggleFavorite,
      )
      .testTag("phone_match_card_${match.id}"),
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) semantic.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = when {
        isFocused -> semantic.focusRing
        match.status == MatchStatus.LIVE -> semantic.livePulse.copy(alpha = 0.6f)
        else -> semantic.cardBorder.copy(alpha = 0.65f)
      },
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Header row: flag + status badge + kickoff pill + star
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CountryFlagBadge(
            flagUrl = flagUrl,
            countryCode = match.countryCode ?: defaultCountryCode,
          )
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
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              )
            }
            MatchStatus.UPCOMING -> Surface(
              shape = RoundedCornerShape(999.dp),
              color = semantic.kickoffPillBg,
            ) {
              Text(
                text = formattedTime,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                color = semantic.kickoffText,
                style = ClockTabularStyle.copy(fontSize = (13.5f * semantic.fontScale).sp),
                maxLines = 1,
              )
            }
          }
          if (match.status != MatchStatus.UPCOMING) {
            Text(
              text = formattedTime,
              style = BadgeMonoStyle.copy(fontSize = (12f * semantic.fontScale).sp),
              color = semantic.primaryTextColor.copy(alpha = 0.65f),
            )
          }
        }

        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isFavorite) semantic.favoriteGold.copy(alpha = 0.14f) else Color.Transparent)
            .tvSingleClick(onFocusedChanged = {}, onClick = onToggleFavorite)
            .semantics { contentDescription = favCd }
            .testTag("phone_fav_toggle_${match.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = if (isFavorite) semantic.favoriteGold else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(21.dp),
          )
        }
      }

      // Home Team Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TeamCrestImage(
          logoUrl = match.homeLogoUrl,
          teamName = match.homeName(language),
          size = 28.dp,
        )
        Text(
          text = match.homeName(language),
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = (15f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = semantic.primaryTextColor,
          maxLines = 2,
          softWrap = true,
        )
        if (hasScore) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (match.status == MatchStatus.LIVE) semantic.liveSurface else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(min = 38.dp),
          ) {
            Text(
              text = match.homeScore.toString(),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              textAlign = TextAlign.Center,
              style = ScoreDisplayStyle.copy(fontSize = (18f * semantic.fontScale).sp),
              color = if (match.status == MatchStatus.LIVE) semantic.livePulse else semantic.primaryTextColor,
            )
          }
        }
      }

      // Away Team Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TeamCrestImage(
          logoUrl = match.awayLogoUrl,
          teamName = match.awayName(language),
          size = 28.dp,
        )
        Text(
          text = match.awayName(language),
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = (15f * semantic.fontScale).sp,
            fontWeight = FontWeight.Bold,
          ),
          color = semantic.primaryTextColor,
          maxLines = 2,
          softWrap = true,
        )
        if (hasScore) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (match.status == MatchStatus.LIVE) semantic.liveSurface else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(min = 38.dp),
          ) {
            Text(
              text = match.awayScore.toString(),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              textAlign = TextAlign.Center,
              style = ScoreDisplayStyle.copy(fontSize = (18f * semantic.fontScale).sp),
              color = if (match.status == MatchStatus.LIVE) semantic.livePulse else semantic.primaryTextColor,
            )
          }
        }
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
  enabled: Boolean = true,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused && enabled) 1.035f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "action_btn_scale",
  )
  val semantic = OELiveThemeTokens.colors
  val fg = when {
    !enabled -> semantic.primaryTextColor.copy(alpha = 0.4f)
    isFocused || isPrimary -> semantic.primaryTextColor
    else -> semantic.primaryTextColor.copy(alpha = 0.9f)
  }

  Surface(
    modifier = modifier
      .scale(scale)
      .heightIn(min = 48.dp)
      .tvSingleClick(
        enabled = enabled && !isLoading,
        onFocusedChanged = { isFocused = it },
        onClick = onClick,
      ),
    shape = RoundedCornerShape(10.dp),
    color = if (isFocused && enabled) semantic.surfaceElevated.copy(alpha = 0.25f) else Color.Transparent,
    border = BorderStroke(
      width = if (isFocused && enabled) 2.dp else 1.dp,
      color = when {
        !enabled -> semantic.cardBorder.copy(alpha = 0.35f)
        isFocused -> semantic.focusRing
        isPrimary -> semantic.focusRing.copy(alpha = 0.65f)
        else -> semantic.cardBorder.copy(alpha = 0.7f)
      },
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
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
      )
    }
  }
}

@Composable
fun LeagueSectionHeader(
  league: LeagueEntry,
  leagueLogoUrl: String?,
  flagUrl: String?,
  leagueName: String,
  countText: String,
  modifier: Modifier = Modifier,
) {
  val semantic = OELiveThemeTokens.colors
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 10.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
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
      LeagueBadgeImage(
        logoUrl = leagueLogoUrl,
        league = league,
        size = 24.dp,
      )
      CountryFlagBadge(
        flagUrl = flagUrl,
        countryCode = league.countryCode,
      )
      Text(
        text = leagueName,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = semantic.primaryTextColor,
        maxLines = 1,
      )
    }
    Text(
      text = countText,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = semantic.primaryTextColor.copy(alpha = 0.72f),
    )
  }
}

@Composable
fun ExitConfirmationDialog(
  strings: AppStrings,
  onConfirmExit: () -> Unit,
  onDismiss: () -> Unit,
) {
  val noFocusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    runCatching { noFocusRequester.requestFocus() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .widthIn(min = 380.dp, max = 460.dp)
        .padding(24.dp)
        .testTag("exit_confirmation_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, OELiveThemeTokens.colors.focusRing.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        OELiveBrandMark()
        Text(
          text = strings.exitDialogTitle,
          style = MaterialTheme.typography.titleLarge,
          color = OELiveThemeTokens.colors.primaryTextColor,
          textAlign = TextAlign.Center,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
          TvActionButton(
            label = strings.exitDialogNo,
            isPrimary = false,
            onClick = onDismiss,
            modifier = Modifier
              .focusRequester(noFocusRequester)
              .weight(1f)
              .testTag("exit_dialog_no_button"),
          )
          TvActionButton(
            label = strings.exitDialogYes,
            isPrimary = true,
            onClick = onConfirmExit,
            modifier = Modifier
              .weight(1f)
              .testTag("exit_dialog_yes_button"),
          )
        }
      }
    }
  }
}

@Composable
fun NetworkStatusDialog(
  status: NetworkStatus,
  isRefreshing: Boolean,
  strings: AppStrings,
  onRefresh: () -> Unit,
  onOpenWifiSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val closeFocusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    runCatching { closeFocusRequester.requestFocus() }
  }
  val semantic = OELiveThemeTokens.colors
  val onlineColor = if (semantic.isDark) Color(0xFF22C55E) else Color(0xFF15803D)
  val offlineColor = if (semantic.isDark) Color(0xFFEF4444) else Color(0xFFB91C1C)
  val statusColor = if (status.isConnected) onlineColor else offlineColor
  val icon = when {
    !status.isConnected -> Icons.Rounded.WifiOff
    status.transport == NetworkTransport.ETHERNET -> Icons.Rounded.SettingsEthernet
    status.transport == NetworkTransport.CELLULAR -> Icons.Rounded.SignalCellularAlt
    else -> Icons.Rounded.Wifi
  }
  val transportLabel = when (status.transport) {
    NetworkTransport.ETHERNET -> strings.networkEthernet
    NetworkTransport.WIFI -> strings.networkWifi
    NetworkTransport.CELLULAR -> strings.networkCellular
    NetworkTransport.OTHER -> strings.networkOther
    NetworkTransport.NONE -> strings.networkOffline
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .widthIn(min = 320.dp, max = 460.dp)
        .padding(20.dp)
        .testTag("network_status_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = statusColor.copy(alpha = 0.14f),
          border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.6f)),
          modifier = Modifier.size(56.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(28.dp),
            )
          }
        }
        Text(
          text = strings.networkDialogTitle,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = semantic.primaryTextColor,
        )
        Text(
          text = "${if (status.isConnected) strings.networkOnline else strings.networkOffline} • $transportLabel",
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
          color = statusColor,
          textAlign = TextAlign.Center,
        )
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TvActionButton(
            label = if (isRefreshing) strings.refreshing else strings.refreshNow,
            icon = Icons.Outlined.Refresh,
            isPrimary = true,
            isLoading = isRefreshing,
            onClick = {
              onRefresh()
              onDismiss()
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("network_dialog_refresh_button"),
          )
          TvActionButton(
            label = strings.networkOpenSettings,
            icon = Icons.Rounded.Settings,
            onClick = {
              onDismiss()
              onOpenWifiSettings()
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("network_dialog_wifi_settings_button"),
          )
          TvActionButton(
            label = strings.dismiss,
            onClick = onDismiss,
            modifier = Modifier
              .focusRequester(closeFocusRequester)
              .fillMaxWidth()
              .testTag("network_dialog_dismiss_button"),
          )
        }
      }
    }
  }
}
