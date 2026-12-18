package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cloud.CloudBackupSummary
import com.example.cloud.CloudSyncConflictData
import com.example.cloud.CloudSyncUiState
import com.example.util.AppLanguageHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudSyncAccountDialog(
  appLanguage: String,
  cloudSync: CloudSyncUiState,
  localSummary: CloudBackupSummary,
  isOnline: Boolean,
  isDataSaverBlocked: Boolean = false,
  onSignInWithGoogle: () -> Unit,
  onCancelSignIn: () -> Unit = {},
  onUploadNow: () -> Unit,
  onRestoreNow: () -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit
) {
  val busy = cloudSync.isAuthBusy || cloudSync.isSyncBusy

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .testTag("dialog_cloud_sync_account")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(42.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.CloudSync,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = AppLanguageHelper.getString("cloud_backup_title", appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = AppLanguageHelper.getString("cloud_backup_sub", appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("btn_close_cloud_sync_dialog")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = AppLanguageHelper.getString("close", appLanguage),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        if (!cloudSync.errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cloud_sync_error_banner")
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = cloudSync.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            }
          }
        }

        if (!cloudSync.isSignedIn) {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = AppLanguageHelper.getString("setup_cloud_what_syncs", appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
              )
              PreferenceSummaryChips(appLanguage = appLanguage, summary = localSummary)
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (cloudSync.isAuthBusy) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            },
            border = BorderStroke(
              1.dp,
              if (cloudSync.isAuthBusy) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("drawer_sign_in_background_hint")
          ) {
            Text(
              text = AppLanguageHelper.getString("sign_in_background_hint", appLanguage),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = if (cloudSync.isAuthBusy) FontWeight.SemiBold else FontWeight.Normal,
              color = if (cloudSync.isAuthBusy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 18.sp,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
          }

          Button(
            onClick = onSignInWithGoogle,
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("drawer_google_sign_in_btn")
          ) {
            if (busy) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = cloudSync.authStageMessage?.takeIf { it.isNotBlank() }
                  ?: AppLanguageHelper.getString("signing_in", appLanguage),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            } else {
              Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = AppLanguageHelper.getString("google_sign_in_btn", appLanguage),
                fontWeight = FontWeight.Bold
              )
            }
          }

          if (cloudSync.isAuthBusy) {
            TextButton(
              onClick = onCancelSignIn,
              modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .height(48.dp)
                .testTag("drawer_google_sign_in_cancel_btn")
            ) {
              Text(
                text = AppLanguageHelper.getString("cancel_btn", appLanguage),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          // Signed-In Account Card
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cloudSync.displayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (!cloudSync.email.isNullOrBlank()) {
                    Text(
                      text = cloudSync.email,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

              // Live Sync Status Badge
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                when {
                  cloudSync.isSyncBusy -> {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                      text = AppLanguageHelper.getString("syncing_cloud", appLanguage),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                  isDataSaverBlocked || cloudSync.hasPendingOfflineChanges || !isOnline -> {
                    Icon(
                      imageVector = if (cloudSync.hasPendingOfflineChanges) Icons.Default.CloudUpload else Icons.Default.CloudOff,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.tertiary,
                      modifier = Modifier.size(17.dp)
                    )
                    Text(
                      text = when {
                        isDataSaverBlocked && cloudSync.hasPendingOfflineChanges ->
                          AppLanguageHelper.getString("cloud_status_queued_data_saver", appLanguage)
                        isDataSaverBlocked ->
                          AppLanguageHelper.getString("cloud_status_paused_data_saver", appLanguage)
                        else ->
                          AppLanguageHelper.getString("cloud_status_pending", appLanguage)
                      },
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.tertiary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                  else -> {
                    Icon(
                      imageVector = Icons.Default.CloudDone,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(17.dp)
                    )
                    Column {
                      Text(
                        text = AppLanguageHelper.getString("cloud_status_synced", appLanguage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                      )
                      if (cloudSync.lastCloudSyncMillis > 0L) {
                        Text(
                          text = formatCloudSyncTimestamp(cloudSync.lastCloudSyncMillis, appLanguage),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  }
                }
              }

              PreferenceSummaryChips(appLanguage = appLanguage, summary = localSummary)
            }
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
              onClick = onUploadNow,
              enabled = !busy,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("cloud_upload_backup_btn")
            ) {
              Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = AppLanguageHelper.getString("cloud_backup_now", appLanguage),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
            }

            OutlinedButton(
              onClick = onRestoreNow,
              enabled = !busy,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("cloud_restore_backup_btn")
            ) {
              Icon(
                imageVector = Icons.Default.CloudDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = AppLanguageHelper.getString("cloud_restore_now", appLanguage),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          TextButton(
            onClick = onSignOut,
            enabled = !busy,
            colors = ButtonDefaults.textButtonColors(
              contentColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier
              .align(Alignment.End)
              .height(48.dp)
              .testTag("cloud_sign_out_btn")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = AppLanguageHelper.getString("cloud_sign_out", appLanguage),
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }
  }
}

@Composable
fun CloudBackupConflictDialog(
  appLanguage: String,
  conflictData: CloudSyncConflictData,
  isBusy: Boolean,
  errorMessage: String? = null,
  onUseCloudBackup: () -> Unit,
  onUploadCurrentDevice: () -> Unit,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnClickOutside = false
    )
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .testTag("dialog_cloud_conflict")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("cloud_conflict_title", appLanguage),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            if (conflictData.email.isNotBlank()) {
              Text(
                text = conflictData.email,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }

        Text(
          text = AppLanguageHelper.getString("cloud_conflict_desc", appLanguage),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          lineHeight = 19.sp
        )

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            }
          }
        }

        // Latest Cloud Backup Card
        ConflictOptionSummaryCard(
          title = AppLanguageHelper.getString("cloud_conflict_cloud_label", appLanguage),
          summary = conflictData.cloudSummary,
          appLanguage = appLanguage,
          isHighlighted = true
        )

        // Current Device Settings Card
        ConflictOptionSummaryCard(
          title = AppLanguageHelper.getString("cloud_conflict_device_label", appLanguage),
          summary = conflictData.localSummary,
          appLanguage = appLanguage,
          isHighlighted = false
        )

        Button(
          onClick = onUseCloudBackup,
          enabled = !isBusy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("cloud_conflict_restore_btn")
        ) {
          Icon(
            imageVector = Icons.Default.CloudDownload,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = AppLanguageHelper.getString("cloud_restore_now", appLanguage),
            fontWeight = FontWeight.Bold
          )
        }

        OutlinedButton(
          onClick = onUploadCurrentDevice,
          enabled = !isBusy,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("cloud_conflict_upload_btn")
        ) {
          Icon(
            imageVector = Icons.Default.CloudUpload,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = AppLanguageHelper.getString("cloud_backup_now", appLanguage),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }
    }
  }
}

@Composable
private fun ConflictOptionSummaryCard(
  title: String,
  summary: CloudBackupSummary,
  appLanguage: String,
  isHighlighted: Boolean
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      }
    ),
    border = BorderStroke(
      1.dp,
      if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        if (summary.updatedAtMillis > 0L) {
          Text(
            text = formatCloudSyncTimestamp(summary.updatedAtMillis, appLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      PreferenceSummaryChips(appLanguage = appLanguage, summary = summary)
    }
  }
}

@Composable
fun PreferenceSummaryChips(
  appLanguage: String,
  summary: CloudBackupSummary
) {
  val deviceLabel = AppLanguageHelper.getString("cloud_device_name_label", appLanguage)
  val deviceValue = summary.deviceName.ifBlank {
    AppLanguageHelper.getString("cloud_previous_device_fallback", appLanguage)
  }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      SummaryPill(
        label = "$deviceLabel: $deviceValue",
        icon = Icons.Default.Smartphone,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("cloud_summary_pill_device")
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      SummaryPill(
        label = "${AppLanguageHelper.getString("cloud_fard_label", appLanguage)}: ${AppLanguageHelper.localizeNumbers("${summary.enabledFardCount}/5", appLanguage)}",
        modifier = Modifier.weight(1f)
      )
      SummaryPill(
        label = "${AppLanguageHelper.getString("cloud_nawafil_label", appLanguage)}: ${AppLanguageHelper.localizeNumbers("${summary.enabledNawafilCount}/3", appLanguage)}",
        modifier = Modifier.weight(1f)
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      SummaryPill(
        label = "${AppLanguageHelper.getString("cloud_forbidden_label", appLanguage)}: ${AppLanguageHelper.localizeNumbers("${summary.enabledForbiddenCount}/3", appLanguage)}",
        modifier = Modifier.weight(1f)
      )
      SummaryPill(
        label = "${AppLanguageHelper.getString("cloud_local_timings_label", appLanguage)}: ${AppLanguageHelper.localizeNumbers("${summary.localTimingsCount} (${summary.localTogglesEnabledCount} on)", appLanguage)}",
        modifier = Modifier.weight(1f)
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      val dhikrLabel = AppLanguageHelper.getString("cloud_dhikr_label", appLanguage)
      val totalLabel = AppLanguageHelper.getString("cloud_total_short", appLanguage)
      val roundsShort = AppLanguageHelper.getString("cloud_rounds_short", appLanguage)
      val dhikrNumbers = AppLanguageHelper.localizeNumbers(
        "${summary.tasbeehCount} • $totalLabel ${summary.tasbeehTotal} • ${summary.tasbeehRounds}$roundsShort",
        appLanguage
      )
      SummaryPill(
        label = "$dhikrLabel: $dhikrNumbers",
        modifier = Modifier
          .fillMaxWidth()
          .testTag("cloud_summary_pill_dhikr")
      )
    }
  }
}

@Composable
private fun SummaryPill(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.CheckCircle,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = modifier
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(12.dp)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

fun formatCloudSyncTimestamp(millis: Long, appLanguage: String): String {
  if (millis <= 0L) return ""
  return try {
    val sdf = SimpleDateFormat("MMM d, hh:mm a", Locale.US)
    AppLanguageHelper.localizeNumbers(sdf.format(Date(millis)), appLanguage)
  } catch (_: Exception) {
    ""
  }
}
