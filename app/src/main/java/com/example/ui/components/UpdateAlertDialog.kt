package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fagmixy.oefoot.BuildConfig
import com.example.data.model.SignatureStatus
import com.example.data.model.UpdateState
import com.example.data.update.OEFootUpdater
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BadgeMonoStyle
import com.example.ui.theme.OEFootThemeTokens
import java.util.Locale

/**
 * High-contrast, D-Pad-focused in-app alert dialog shown automatically
 * when a newer OEFoot release is detected. Displays zero URLs or external links.
 */
@Composable
fun UpdateAvailableDialog(
  update: UpdateState.UpdateAvailable,
  strings: AppStrings,
  onUpdateNow: () -> Unit,
  onDismissLater: () -> Unit,
) {
  val semantic = OEFootThemeTokens.colors
  val sanitizedNotes = remember(update.releaseNotes) {
    OEFootUpdater.sanitizeReleaseNotes(update.releaseNotes)
  }
  val sanitizedTitle = remember(update.releaseTitle) {
    OEFootUpdater.sanitizeReleaseNotes(update.releaseTitle).ifBlank { "OEFoot ${update.latestVersion}" }
  }
  val primaryFocus = remember { FocusRequester() }

  LaunchedEffect(update.latestVersion) {
    runCatching { primaryFocus.requestFocus() }
  }

  Dialog(
    onDismissRequest = onDismissLater,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .widthIn(min = 320.dp, max = 520.dp)
        .padding(horizontal = 24.dp)
        .testTag("update_alert_dialog"),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(2.dp, semantic.focusRing),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Icon(
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = strings.settingsUpdateDialogTitle,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier
                .padding(10.dp)
                .size(28.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = strings.settingsUpdateDialogTitle,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = semantic.primaryTextColor,
            )
            Text(
              text = sanitizedTitle,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = strings.settingsUpdateVersionComparison(
                BuildConfig.VERSION_NAME,
                update.latestVersion,
              ),
              style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
              color = semantic.primaryTextColor,
            )
            update.apkSizeBytes?.let { bytes ->
              val mb = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
              Text(
                text = strings.settingsApkSizeMb(mb),
                style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        when (update.signatureStatus) {
          SignatureStatus.MATCH -> {
            val verifiedColor = Color(0xFF16A34A)
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_dialog_sig_match"),
              shape = RoundedCornerShape(10.dp),
              color = verifiedColor.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, verifiedColor.copy(alpha = 0.65f)),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = strings.settingsSigningVerified,
                    tint = verifiedColor,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.settingsSigningVerified,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = semantic.primaryTextColor,
                  )
                }
                update.installedFingerprint?.let { fp ->
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = "SHA-256: ${OEFootUpdater.formatShortFingerprint(fp)}",
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = verifiedColor,
                    )
                  }
                }
              }
            }
          }
          SignatureStatus.MISMATCH -> {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_dialog_sig_mismatch"),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = strings.settingsSigningMismatchTitle,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = strings.settingsSigningMismatchTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
                Text(
                  text = strings.settingsSigningMismatchHint,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                update.installedFingerprint?.let { fp ->
                  Text(
                    text = strings.settingsInstalledFingerprintLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = OEFootUpdater.formatShortFingerprint(fp),
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
                update.expectedFingerprint?.let { fp ->
                  Text(
                    text = strings.settingsUpdateFingerprintLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                  )
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                      text = OEFootUpdater.formatShortFingerprint(fp),
                      style = BadgeMonoStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
          SignatureStatus.UNKNOWN -> Unit
        }

        if (sanitizedNotes.isNotBlank()) {
          Text(
            text = sanitizedNotes.take(260),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = semantic.primaryTextColor.copy(alpha = 0.9f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TvActionButton(
            label = strings.settingsUpdateLater,
            onClick = onDismissLater,
            modifier = Modifier
              .padding(end = 10.dp)
              .let { if (update.signatureStatus == SignatureStatus.MISMATCH) it.focusRequester(primaryFocus) else it }
              .testTag("update_dialog_later_button"),
          )
          if (!update.apkDownloadUrl.isNullOrBlank() && update.signatureStatus != SignatureStatus.MISMATCH) {
            TvActionButton(
              label = strings.settingsUpdateNowAction,
              icon = Icons.Outlined.CloudDownload,
              isPrimary = true,
              onClick = onUpdateNow,
              modifier = Modifier
                .focusRequester(primaryFocus)
                .testTag("update_dialog_now_button"),
            )
          }
        }
      }
    }
  }
}
