package com.example.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.util.AlertSoundManager
import com.example.util.AppLanguageHelper
import com.example.util.FeatureNotificationHelper
import com.example.update.AppUpdateManager

/**
 * Unified Settings Dialog containing:
 * 1. Language
 * 2. Theme
 * 3. Custom alert sound
 * 4. Data Saver
 */
@Composable
fun SettingsDialog(
  currentLanguage: String,
  currentTheme: String,
  isDataSaverEnabled: Boolean,
  notificationPriority: String = "high",
  onLanguageSelected: (String) -> Unit,
  onThemeSelected: (String) -> Unit,
  onDataSaverToggled: (Boolean) -> Unit,
  onNotificationPrioritySelected: (String) -> Unit = {},
  onOpenDetailedSoundDialog: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  var isCustomSoundEnabled by remember { mutableStateOf(AlertSoundManager.isCustomSoundEnabled(context)) }
  var customSoundName by remember { mutableStateOf(AlertSoundManager.getCustomSoundName(context)) }
  var isPlayingSound by remember { mutableStateOf(false) }

  // Clean up audio on exit
  DisposableEffect(Unit) {
    onDispose {
      AlertSoundManager.stopSound()
    }
  }

  // Audio picker launcher
  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    if (uri != null) {
      val result = AlertSoundManager.setCustomSoundFromUri(context, uri)
      if (result.isSuccess) {
        val fileName = result.getOrNull() ?: "custom_sound.mp3"
        customSoundName = fileName
        isCustomSoundEnabled = true
        val msg = AppLanguageHelper.getString("sound_set_success", currentLanguage)
        Toast.makeText(context, "$msg\n$fileName", Toast.LENGTH_SHORT).show()
      } else {
        val msg = AppLanguageHelper.getString("invalid_audio_file", currentLanguage)
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
      }
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 16.dp)
        .testTag("settings_dialog")
    ) {
      ThemeRevealHost(
        currentTheme = currentTheme,
        modifier = Modifier.fillMaxWidth()
      ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(20.dp)
      ) {
        // Dialog Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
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
                  imageVector = Icons.Default.Settings,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
            Column {
              Text(
                text = AppLanguageHelper.getString("settings", currentLanguage),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = AppLanguageHelper.getString("settings_sub", currentLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("settings_close_button")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Settings",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ----------------------------------------------------
        // 1. LANGUAGE SETTINGS
        // ----------------------------------------------------
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card_language")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Translate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = AppLanguageHelper.getString("language", currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val languages = listOf(
              Triple("en", "English", "English"),
              Triple("bn", "বাংলা", "Bengali"),
              Triple("ar", "العربية", "Arabic")
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              languages.forEach { (code, label, sub) ->
                val isSelected = currentLanguage == code
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                  border = if (!isSelected) {
                    androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                  } else null,
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onLanguageSelected(code) }
                    .testTag("settings_lang_$code")
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = sub,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ----------------------------------------------------
        // 2. THEME SETTINGS
        // ----------------------------------------------------
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card_theme")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = AppLanguageHelper.getString("theme", currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val themes = listOf(
              Triple("system", AppLanguageHelper.getString("system_theme", currentLanguage), Icons.Default.SettingsBrightness),
              Triple("light", AppLanguageHelper.getString("light_theme", currentLanguage), Icons.Default.LightMode),
              Triple("dark", AppLanguageHelper.getString("dark_theme", currentLanguage), Icons.Default.DarkMode)
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              themes.forEach { (code, label, icon) ->
                val isSelected = currentTheme == code
                val (originModifier, triggerThemeClick) = rememberThemeButtonOriginAndTrigger(
                  themeMode = code,
                  onThemeSelected = onThemeSelected
                )
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                  border = if (!isSelected) {
                    androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                  } else null,
                  modifier = Modifier
                    .weight(1f)
                    .then(originModifier)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { triggerThemeClick() }
                    .testTag("settings_theme_$code")
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ----------------------------------------------------
        // NOTIFICATION PRIORITY SETTINGS
        // ----------------------------------------------------
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card_priority")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.PriorityHigh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Column {
                Text(
                  text = AppLanguageHelper.getString("notification_priority", currentLanguage),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = AppLanguageHelper.getString("notification_priority_sub", currentLanguage),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val priorityOptions = listOf(
              Triple("high", AppLanguageHelper.getString("priority_high", currentLanguage), AppLanguageHelper.getString("priority_high_desc", currentLanguage)),
              Triple("normal", AppLanguageHelper.getString("priority_normal", currentLanguage), AppLanguageHelper.getString("priority_normal_desc", currentLanguage)),
              Triple("silent", AppLanguageHelper.getString("priority_silent", currentLanguage), AppLanguageHelper.getString("priority_silent_desc", currentLanguage))
            )

            Column(
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              priorityOptions.forEach { (key, title, desc) ->
                val isSelected = notificationPriority == key
                val icon = when (key) {
                  "high" -> Icons.Default.NotificationsActive
                  "normal" -> Icons.Default.Notifications
                  else -> Icons.Default.NotificationsOff
                }

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onNotificationPrioritySelected(key) }
                    .testTag("settings_priority_option_$key")
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    RadioButton(
                      selected = isSelected,
                      onClick = { onNotificationPrioritySelected(key) },
                      colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    )

                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Text(
                          text = title,
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                          color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        if (key == "high") {
                          Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 2.dp)
                          ) {
                            Text(
                              text = "TOP",
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.onPrimary,
                              modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                          }
                        }
                      }
                      Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ----------------------------------------------------
        // 3. CUSTOM ALERT SOUND SETTINGS
        // ----------------------------------------------------
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card_sound")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Audiotrack,
                contentDescription = null,
                tint = if (isCustomSoundEnabled) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = AppLanguageHelper.getString("custom_alert_sound", currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = AppLanguageHelper.getString("custom_alert_sound_sub", currentLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Current Sound Status Banner
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (isCustomSoundEnabled) {
                Color(0xFF047857).copy(alpha = 0.12f)
              } else {
                MaterialTheme.colorScheme.surface
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isCustomSoundEnabled) {
                      customSoundName ?: "custom_alert.mp3"
                    } else {
                      AppLanguageHelper.getString("system_default_sound", currentLanguage)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCustomSoundEnabled) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = if (isCustomSoundEnabled) "Custom MP3 Active" else "Default Android tone",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                if (isCustomSoundEnabled) {
                  // Play/Stop preview button
                  IconButton(
                    onClick = {
                      if (isPlayingSound) {
                        AlertSoundManager.stopSound()
                        isPlayingSound = false
                      } else {
                        isPlayingSound = true
                        AlertSoundManager.playAlertSound(context) {
                          isPlayingSound = false
                        }
                      }
                    },
                    modifier = Modifier.testTag("settings_preview_sound_btn")
                  ) {
                    Icon(
                      imageVector = if (isPlayingSound) Icons.Default.Stop else Icons.Default.PlayArrow,
                      contentDescription = if (isPlayingSound) "Stop Sound" else "Play Sound",
                      tint = Color(0xFF047857)
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sound Action Buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = { audioPickerLauncher.launch("audio/*") },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("settings_select_mp3_btn")
              ) {
                Icon(
                  imageVector = Icons.Default.FolderOpen,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = AppLanguageHelper.getString("select_mp3_sound", currentLanguage),
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }

              if (isCustomSoundEnabled) {
                OutlinedButton(
                  onClick = {
                    AlertSoundManager.resetToDefaultSound(context)
                    isCustomSoundEnabled = false
                    customSoundName = null
                    val msg = AppLanguageHelper.getString("sound_reset_success", currentLanguage)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("settings_reset_sound_btn")
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = AppLanguageHelper.getString("reset_to_default_sound", currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ----------------------------------------------------
        // 4. DATA SAVER SETTINGS
        // ----------------------------------------------------
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card_data_saver")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = Icons.Default.DataSaverOn,
                  contentDescription = null,
                  tint = if (isDataSaverEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp)
                )
                Column {
                  Text(
                    text = AppLanguageHelper.getString("data_saver", currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = if (isDataSaverEnabled) "Active • Mobile data & hotspot blocked" else "Disabled",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDataSaverEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Switch(
                checked = isDataSaverEnabled,
                onCheckedChange = { onDataSaverToggled(it) },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = MaterialTheme.colorScheme.primary,
                  checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("settings_data_saver_switch")
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Explanation Text
            Text(
              text = if (isDataSaverEnabled) {
                AppLanguageHelper.getString("data_saver_active_desc", currentLanguage)
              } else {
                AppLanguageHelper.getString("data_saver_inactive_desc", currentLanguage)
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Current network status badge under Data Saver
            val netType = com.example.util.DataSaverManager.getCurrentNetworkType(context)
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = when {
                !isDataSaverEnabled -> MaterialTheme.colorScheme.surface
                netType == com.example.util.DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857).copy(alpha = 0.12f)
                netType == com.example.util.DataSaverManager.NetworkType.MOBILE_DATA || netType == com.example.util.DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                else -> MaterialTheme.colorScheme.surface
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = when (netType) {
                    com.example.util.DataSaverManager.NetworkType.UNMETERED_WIFI -> Icons.Default.Wifi
                    com.example.util.DataSaverManager.NetworkType.MOBILE_DATA -> Icons.Default.SignalCellularAlt
                    com.example.util.DataSaverManager.NetworkType.HOTSPOT -> Icons.Default.WifiTethering
                    else -> Icons.Default.Check
                  },
                  contentDescription = null,
                  tint = when {
                    !isDataSaverEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    netType == com.example.util.DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857)
                    netType == com.example.util.DataSaverManager.NetworkType.MOBILE_DATA || netType == com.example.util.DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(18.dp)
                )

                Text(
                  text = when (netType) {
                    com.example.util.DataSaverManager.NetworkType.UNMETERED_WIFI -> AppLanguageHelper.getString("data_saver_wifi_active", currentLanguage)
                    com.example.util.DataSaverManager.NetworkType.MOBILE_DATA -> if (isDataSaverEnabled) AppLanguageHelper.getString("data_saver_mobile_blocked", currentLanguage) else "Mobile Data (Internet allowed)"
                    com.example.util.DataSaverManager.NetworkType.HOTSPOT -> if (isDataSaverEnabled) AppLanguageHelper.getString("data_saver_hotspot_blocked", currentLanguage) else "Hotspot (Internet allowed)"
                    else -> "No Internet / Offline"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = when {
                    !isDataSaverEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    netType == com.example.util.DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857)
                    netType == com.example.util.DataSaverManager.NetworkType.MOBILE_DATA || netType == com.example.util.DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                )
              }
            }
          }
        }



        // Disable Feature Notifications Toggle Section
        var disableFeatureNotifications by remember {
          mutableStateOf(!FeatureNotificationHelper.isTipsEnabled(context))
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = AppLanguageHelper.getString("disable_feature_notifications", currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = AppLanguageHelper.getString("disable_feature_notifications_desc", currentLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = disableFeatureNotifications,
              onCheckedChange = { checked ->
                disableFeatureNotifications = checked
                FeatureNotificationHelper.setTipsEnabled(context, !checked)
                Toast.makeText(
                  context,
                  if (checked) "Feature notifications disabled" else "Feature notifications enabled",
                  Toast.LENGTH_SHORT
                ).show()
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.error,
                checkedTrackColor = MaterialTheme.colorScheme.errorContainer
              ),
              modifier = Modifier.testTag("disable_feature_notifications_switch")
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // GitHub Personal Access Token for Private Repo Updates
        var githubToken by remember {
          mutableStateOf(AppUpdateManager.getStoredGitHubToken(context))
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = AppLanguageHelper.getString("github_token_title", currentLanguage),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = AppLanguageHelper.getString("github_token_desc", currentLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            androidx.compose.material3.OutlinedTextField(
              value = githubToken,
              onValueChange = { newValue ->
                githubToken = newValue
                AppUpdateManager.setStoredGitHubToken(context, newValue)
              },
              label = { Text("GitHub Token (ghp_...)") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("github_token_input")
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Done / Close button
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_done_btn")
        ) {
          Text(AppLanguageHelper.getString("close", currentLanguage))
        }
      }
      }
    }
  }
}
