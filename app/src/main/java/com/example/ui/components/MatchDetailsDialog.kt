package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.LeagueEntry
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.remote.BroadcastChannelItem
import com.example.data.remote.BroadcastChannelsState
import com.example.data.time.CasablancaTime
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.BroadcastCrimsonBright
import com.example.ui.theme.ClockTabularStyle
import com.example.ui.theme.OEFootThemeTokens
import com.example.ui.theme.ScoreDisplayStyle

/**
 * D-Pad-friendly modal dialog opened when long-pressing (or selecting) any match.
 * Displays league logo + country flag, club crests + full names, score/status,
 * full day/date/time label, and ALL broadcast channels from LiveOnSat (primary)
 * or jdwel.com (fallback), sorted with Arabic channels strictly first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchDetailsDialog(
  match: MatchItem,
  league: LeagueEntry?,
  leagueLogoUrl: String?,
  channelsState: BroadcastChannelsState,
  language: AppLanguage,
  use24Hour: Boolean,
  timezoneId: String,
  strings: AppStrings,
  onRetryChannels: () -> Unit,
  onDismiss: () -> Unit,
) {
  val closeFocusRequester = remember { FocusRequester() }
  val semantic = OEFootThemeTokens.colors
  val scrollState = rememberScrollState()

  LaunchedEffect(match.id) {
    runCatching { closeFocusRequester.requestFocus() }
  }

  val fullDateTime = remember(match, language, use24Hour, timezoneId) {
    CasablancaTime.formatFullDayDateTime(
      dateStr = match.localDateCasablanca,
      kickoffEpochMillis = match.kickoffEpochMillis,
      kickoffTime24 = match.kickoffTime24,
      language = language,
      use24Hour = use24Hour,
      timezoneId = timezoneId,
    )
  }
  val defaultCountry = league?.countryCode ?: match.countryCode ?: ""
  val flagUrl = match.resolvedFlagUrl(defaultCountry)
  val hasScore = match.status != MatchStatus.UPCOMING && match.homeScore != null && match.awayScore != null

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(min = 320.dp, max = 680.dp)
        .heightIn(max = 640.dp)
        .padding(20.dp)
        .testTag("match_details_dialog"),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(
        width = 1.5.dp,
        color = if (match.status == MatchStatus.LIVE) {
          semantic.livePulse.copy(alpha = 0.8f)
        } else {
          semantic.focusRing.copy(alpha = 0.65f)
        },
      ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header: league badge + country flag + league name + close action
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (league != null) {
              LeagueBadgeImage(
                logoUrl = leagueLogoUrl ?: match.leagueLogoUrl,
                league = league,
                size = 28.dp,
              )
            }
            CountryFlagBadge(
              flagUrl = flagUrl,
              countryCode = match.countryCode ?: defaultCountry,
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                text = league?.displayName(language) ?: match.leagueKey,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = semantic.primaryTextColor,
                maxLines = 2,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Schedule,
                  contentDescription = null,
                  tint = semantic.primaryTextColor.copy(alpha = 0.65f),
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = fullDateTime,
                  style = BadgeMonoStyle.copy(
                    fontSize = (12f * semantic.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = semantic.primaryTextColor.copy(alpha = 0.78f),
                )
              }
            }
          }

          TvActionButton(
            label = strings.dismiss,
            icon = Icons.Rounded.Close,
            onClick = onDismiss,
            modifier = Modifier
              .focusRequester(closeFocusRequester)
              .testTag("match_details_close_button"),
          )
        }

        // Scrollable Match Summary + Broadcast Channels
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(scrollState),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Match Scoreboard Hero
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.6f)),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  )
                }
                MatchStatus.UPCOMING -> Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                  Text(
                    text = strings.statusUpcoming,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  TeamCrestImage(
                    logoUrl = match.homeLogoUrl,
                    teamName = match.homeName(language),
                    size = 44.dp,
                  )
                  Text(
                    text = match.homeName(language),
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontSize = (15f * semantic.fontScale).sp,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = semantic.primaryTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                  )
                }

                // Transparent red border & red score text when LIVE
                Surface(
                  modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .widthIn(min = 100.dp),
                  shape = RoundedCornerShape(10.dp),
                  color = when (match.status) {
                    MatchStatus.LIVE -> Color.Transparent
                    MatchStatus.UPCOMING -> semantic.kickoffPillBg
                    MatchStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant
                  },
                  border = BorderStroke(
                    width = if (match.status == MatchStatus.LIVE) 1.5.dp else 1.dp,
                    color = if (match.status == MatchStatus.LIVE) {
                      semantic.livePulse
                    } else {
                      semantic.cardBorder.copy(alpha = 0.55f)
                    },
                  ),
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (hasScore) {
                      Text(
                        text = "${match.homeScore}  -  ${match.awayScore}",
                        style = ScoreDisplayStyle.copy(fontSize = (22f * semantic.fontScale).sp),
                        color = if (match.status == MatchStatus.LIVE) {
                          semantic.livePulse
                        } else {
                          semantic.primaryTextColor
                        },
                        maxLines = 1,
                      )
                    } else {
                      val kickoffOnly = if (match.kickoffEpochMillis > 0L) {
                        CasablancaTime.formatEpochTime(match.kickoffEpochMillis, use24Hour, timezoneId)
                      } else {
                        CasablancaTime.formatTimeFrom24(match.kickoffTime24, use24Hour)
                      }
                      Text(
                        text = kickoffOnly,
                        style = ClockTabularStyle.copy(fontSize = (18f * semantic.fontScale).sp),
                        color = semantic.kickoffText,
                        maxLines = 1,
                      )
                    }
                  }
                }

                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  TeamCrestImage(
                    logoUrl = match.awayLogoUrl,
                    teamName = match.awayName(language),
                    size = 44.dp,
                  )
                  Text(
                    text = match.awayName(language),
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontSize = (15f * semantic.fontScale).sp,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = semantic.primaryTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                  )
                }
              }
            }
          }

          HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.45f))

          // Broadcast Channels section
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = BroadcastCrimsonBright,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = strings.matchDetailsChannelsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = semantic.primaryTextColor,
              )
            }
            if (channelsState is BroadcastChannelsState.Success && channelsState.source.label.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.6f)),
              ) {
                Text(
                  text = strings.matchDetailsChannelsSource(channelsState.source.label),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  style = BadgeMonoStyle.copy(fontSize = (11f * semantic.fontScale).sp),
                  color = semantic.primaryTextColor.copy(alpha = 0.85f),
                )
              }
            }
          }

          when (channelsState) {
            is BroadcastChannelsState.Loading -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                  color = BroadcastCrimsonBright,
                )
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                  text = strings.matchDetailsChannelsLoading,
                  style = MaterialTheme.typography.bodyMedium,
                  color = semantic.primaryTextColor.copy(alpha = 0.8f),
                )
              }
            }

            is BroadcastChannelsState.Empty -> {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.45f)),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.LiveTv,
                    contentDescription = null,
                    tint = semantic.primaryTextColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(26.dp),
                  )
                  Text(
                    text = strings.matchDetailsChannelsEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.primaryTextColor.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                  )
                  TvActionButton(
                    label = strings.matchDetailsRetry,
                    icon = Icons.Outlined.Refresh,
                    onClick = onRetryChannels,
                    modifier = Modifier.testTag("match_details_retry_channels_button"),
                  )
                }
              }
            }

            is BroadcastChannelsState.Error -> {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.25.dp, semantic.livePulse.copy(alpha = 0.7f)),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = strings.matchDetailsChannelsError,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = semantic.livePulse,
                    textAlign = TextAlign.Center,
                  )
                  TvActionButton(
                    label = strings.matchDetailsRetry,
                    icon = Icons.Outlined.Refresh,
                    isPrimary = true,
                    onClick = onRetryChannels,
                    modifier = Modifier.testTag("match_details_retry_channels_button"),
                  )
                }
              }
            }

            is BroadcastChannelsState.Success -> {
              val arabicChannels = remember(channelsState.channels) {
                channelsState.channels.filter { it.isArabic }
              }
              val otherChannels = remember(channelsState.channels) {
                channelsState.channels.filterNot { it.isArabic }
              }

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (arabicChannels.isNotEmpty()) {
                  Text(
                    text = "${strings.matchDetailsArabicChannels} (${arabicChannels.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = BroadcastCrimsonBright,
                  )
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    arabicChannels.forEach { channel ->
                      ChannelChip(item = channel, highlighted = true)
                    }
                  }
                }

                if (otherChannels.isNotEmpty()) {
                  if (arabicChannels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                  }
                  Text(
                    text = "${strings.matchDetailsOtherChannels} (${otherChannels.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = semantic.primaryTextColor.copy(alpha = 0.78f),
                  )
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    otherChannels.forEach { channel ->
                      ChannelChip(item = channel, highlighted = false)
                    }
                  }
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
private fun ChannelChip(
  item: BroadcastChannelItem,
  highlighted: Boolean,
) {
  val semantic = OEFootThemeTokens.colors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (highlighted) {
      BroadcastCrimsonBright.copy(alpha = if (semantic.isDark) 0.14f else 0.1f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    },
    border = BorderStroke(
      width = if (highlighted) 1.25.dp else 1.dp,
      color = if (highlighted) {
        BroadcastCrimsonBright.copy(alpha = 0.7f)
      } else {
        semantic.cardBorder.copy(alpha = 0.55f)
      },
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .background(
            color = if (highlighted) BroadcastCrimsonBright else semantic.primaryTextColor.copy(alpha = 0.5f),
            shape = RoundedCornerShape(999.dp),
          ),
      )
      Text(
        text = item.name,
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = (13f * semantic.fontScale).sp,
          fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
        ),
        color = semantic.primaryTextColor,
        maxLines = 1,
      )
    }
  }
}
