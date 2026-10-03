package com.example.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.util.AlertSoundManager
import com.example.util.AppLanguageHelper
import com.example.util.DataSaverManager

/**
 * Dedicated, separate full-screen Settings Interface.
 * Replaces popup dialogs with a clean, responsive Material 3 screen
 * featuring a standard TopAppBar, BackHandler, and well-structured settings sections:
 * 1. Language selection
 * 2. Theme & Display mode
 * 3. Custom Alert Sound (MP3 picker & player)
 * 4. Data Saver (Wi-Fi unrestricted, Mobile data & Hotspot blocked)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  currentLanguage: String,
  currentTheme: String,
  isDataSaverEnabled: Boolean,
  onLanguageSelected: (String) -> Unit,
  onThemeSelected: (String) -> Unit,
  onDataSaverToggled: (Boolean) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  // Hardware and gesture back handler to return to Prayer Screen
  BackHandler {
    onBack()
  }

  var isCustomSoundEnabled by remember { mutableStateOf(AlertSoundManager.isCustomSoundEnabled(context)) }
  var customSoundName by remember { mutableStateOf(AlertSoundManager.getCustomSoundName(context)) }
  var isPlayingSound by remember { mutableStateOf(false) }

  // Clean up audio on exit
  DisposableEffect(Unit) {
    onDispose {
      AlertSoundManager.stopSound()
    }
  }

  // Audio picker launcher for custom MP3 files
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

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = AppLanguageHelper.getString("settings", currentLanguage),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = AppLanguageHelper.getString("settings_sub", currentLanguage),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .size(48.dp)
              .testTag("settings_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to Prayer Times",
              tint = MaterialTheme.colorScheme.onSurface
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
          titleContentColor = MaterialTheme.colorScheme.onSurface
        )
      )
    },
    containerColor = MaterialTheme.colorScheme.background,
    modifier = Modifier.fillMaxSize()
  ) { paddingValues ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp)
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {

        // ====================================================
        // 1. LANGUAGE SETTINGS
        // ====================================================
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_screen_card_language")
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
              Column {
                Text(
                  text = AppLanguageHelper.getString("language", currentLanguage),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = when (currentLanguage) {
                    AppLanguageHelper.LANG_BN -> "বাংলা নির্বাচন করা রয়েছে"
                    AppLanguageHelper.LANG_AR -> "اللغة العربية محددة"
                    else -> "English selected"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Language Options Grid
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val languages = listOf(
                Triple(AppLanguageHelper.LANG_EN, "English", "English"),
                Triple(AppLanguageHelper.LANG_BN, "বাংলা", "Bengali"),
                Triple(AppLanguageHelper.LANG_AR, "العربية", "Arabic")
              )

              languages.forEach { (code, title, sub) ->
                val isSelected = currentLanguage == code
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  border = androidx.compose.foundation.BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onLanguageSelected(code) }
                    .testTag("settings_screen_lang_$code")
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Text(
                      text = title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = sub,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isSelected) {
                      Spacer(modifier = Modifier.height(4.dp))
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // ====================================================
        // 2. THEME SETTINGS
        // ====================================================
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_screen_card_theme")
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
              Column {
                Text(
                  text = AppLanguageHelper.getString("theme", currentLanguage),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = when (currentTheme) {
                    "light" -> AppLanguageHelper.getString("light_theme", currentLanguage)
                    "dark" -> AppLanguageHelper.getString("dark_theme", currentLanguage)
                    else -> AppLanguageHelper.getString("system_theme", currentLanguage)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Theme Options Grid
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val themes = listOf(
                Triple("system", AppLanguageHelper.getString("system_theme", currentLanguage), Icons.Default.SettingsBrightness),
                Triple("light", AppLanguageHelper.getString("light_theme", currentLanguage), Icons.Default.LightMode),
                Triple("dark", AppLanguageHelper.getString("dark_theme", currentLanguage), Icons.Default.DarkMode)
              )

              themes.forEach { (mode, title, icon) ->
                val isSelected = currentTheme == mode
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  border = androidx.compose.foundation.BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onThemeSelected(mode) }
                    .testTag("settings_screen_theme_$mode")
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = title,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }

        // ====================================================
        // 3. CUSTOM ALERT SOUND SETTINGS
        // ====================================================
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_screen_card_sound")
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Audiotrack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
              Column {
                Text(
                  text = AppLanguageHelper.getString("custom_alert_sound", currentLanguage),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = if (isCustomSoundEnabled) {
                    customSoundName ?: "custom_alert.mp3"
                  } else {
                    AppLanguageHelper.getString("system_default_sound", currentLanguage)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = if (isCustomSoundEnabled) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = AppLanguageHelper.getString("custom_alert_sound_sub", currentLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Current Sound Card with Status
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Surface(
                    shape = CircleShape,
                    color = if (isCustomSoundEnabled) Color(0xFF047857).copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = if (isCustomSoundEnabled) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                  Column {
                    Text(
                      text = if (isCustomSoundEnabled) {
                        customSoundName ?: "custom_audio.mp3"
                      } else {
                        AppLanguageHelper.getString("system_default_sound", currentLanguage)
                      },
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = if (isCustomSoundEnabled) "MP3 Audio Active" else "Standard tone",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }

                // Play / Stop Preview button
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
                  modifier = Modifier
                    .size(40.dp)
                    .testTag("settings_screen_preview_sound_btn")
                ) {
                  Icon(
                    imageVector = if (isPlayingSound) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlayingSound) "Stop" else "Preview",
                    tint = if (isPlayingSound) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons: Select MP3 & Reset
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = { audioPickerLauncher.launch("audio/*") },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("settings_screen_select_mp3_btn")
              ) {
                Icon(
                  imageVector = Icons.Default.FolderOpen,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = AppLanguageHelper.getString("select_mp3_file", currentLanguage),
                  style = MaterialTheme.typography.labelLarge,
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
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.testTag("settings_screen_reset_sound_btn")
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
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

        // ====================================================
        // 4. DATA SAVER SETTINGS
        // ====================================================
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_screen_card_data_saver")
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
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
                  shape = RoundedCornerShape(10.dp),
                  color = if (isDataSaverEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  modifier = Modifier.size(36.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Default.DataSaverOn,
                      contentDescription = null,
                      tint = if (isDataSaverEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                  }
                }
                Column {
                  Text(
                    text = AppLanguageHelper.getString("data_saver", currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = if (isDataSaverEnabled) "Active • Mobile Data & Hotspot Blocked" else "Disabled",
                    style = MaterialTheme.typography.bodySmall,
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

            Spacer(modifier = Modifier.height(10.dp))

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

            Spacer(modifier = Modifier.height(12.dp))

            // Live Network Status Badge
            val netType = DataSaverManager.getCurrentNetworkType(context)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = when {
                !isDataSaverEnabled -> MaterialTheme.colorScheme.surface
                netType == DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857).copy(alpha = 0.12f)
                netType == DataSaverManager.NetworkType.MOBILE_DATA || netType == DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                else -> MaterialTheme.colorScheme.surface
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = when (netType) {
                    DataSaverManager.NetworkType.UNMETERED_WIFI -> Icons.Default.Wifi
                    DataSaverManager.NetworkType.MOBILE_DATA -> Icons.Default.SignalCellularAlt
                    DataSaverManager.NetworkType.HOTSPOT -> Icons.Default.WifiTethering
                    else -> Icons.Default.Check
                  },
                  contentDescription = null,
                  tint = when {
                    !isDataSaverEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    netType == DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857)
                    netType == DataSaverManager.NetworkType.MOBILE_DATA || netType == DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(20.dp)
                )

                Text(
                  text = when (netType) {
                    DataSaverManager.NetworkType.UNMETERED_WIFI -> AppLanguageHelper.getString("data_saver_wifi_active", currentLanguage)
                    DataSaverManager.NetworkType.MOBILE_DATA -> if (isDataSaverEnabled) AppLanguageHelper.getString("data_saver_mobile_blocked", currentLanguage) else "Mobile Data (Internet allowed)"
                    DataSaverManager.NetworkType.HOTSPOT -> if (isDataSaverEnabled) AppLanguageHelper.getString("data_saver_hotspot_blocked", currentLanguage) else "Hotspot (Internet allowed)"
                    else -> "No Internet / Offline"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = when {
                    !isDataSaverEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    netType == DataSaverManager.NetworkType.UNMETERED_WIFI -> Color(0xFF047857)
                    netType == DataSaverManager.NetworkType.MOBILE_DATA || netType == DataSaverManager.NetworkType.HOTSPOT -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
