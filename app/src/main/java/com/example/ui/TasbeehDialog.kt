package com.example.ui

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.TasbeehPreferences

@Composable
fun TasbeehDialog(
  appLanguage: String,
  onCountsChangedOnDismiss: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val context = LocalContext.current

  val initialCounts = remember {
    Triple(
      TasbeehPreferences.getCount(context),
      TasbeehPreferences.getTotalCount(context),
      TasbeehPreferences.getRoundCount(context)
    )
  }

  var count by remember { mutableStateOf(TasbeehPreferences.getCount(context)) }
  var totalCount by remember { mutableStateOf(TasbeehPreferences.getTotalCount(context)) }
  var roundCount by remember { mutableStateOf(TasbeehPreferences.getRoundCount(context)) }
  var targetCount by remember { mutableStateOf(TasbeehPreferences.getTargetCount(context)) }
  var currentDhikr by remember { mutableStateOf(TasbeehPreferences.getCurrentDhikr(context)) }
  var vibrationEnabled by remember { mutableStateOf(TasbeehPreferences.isVibrationEnabled(context)) }
  var soundEnabled by remember { mutableStateOf(TasbeehPreferences.isSoundEnabled(context)) }

  var showDhikrPicker by remember { mutableStateOf(false) }
  var showResetConfirmDialog by remember { mutableStateOf(false) }

  val handleDismiss = {
    if (Triple(count, totalCount, roundCount) != initialCounts) {
      onCountsChangedOnDismiss()
    }
    onDismiss()
  }

  val playClickSound = remember {
    {
      if (soundEnabled) {
        try {
          val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 30)
          toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
        } catch (_: Exception) {}
      }
    }
  }

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

  Dialog(
    onDismissRequest = handleDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(if (isLandscape) 0.92f else 0.95f)
        .widthIn(max = if (isLandscape) 720.dp else 480.dp)
        .heightIn(max = if (isLandscape) 380.dp else 760.dp)
        .padding(horizontal = 8.dp, vertical = if (isLandscape) 6.dp else 16.dp)
        .testTag("tasbeeh_dialog")
    ) {
      // Reusable Dhikr Card
      @Composable
      fun DhikrSelectionCard() {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = 1.dp,
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
              shape = RoundedCornerShape(18.dp)
            )
            .clickable { showDhikrPicker = true }
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(if (isLandscape) 12.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
              ) {
                Text(
                  text = AppLanguageHelper.getString("select_dhikr", appLanguage),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
              }

              Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "Switch Dhikr",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = currentDhikr.arabic,
              style = if (isLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))

            val meaningText = when (appLanguage) {
              "bn" -> "${currentDhikr.transliteration} • ${currentDhikr.meaningBn}"
              "ar" -> currentDhikr.meaningAr
              else -> "${currentDhikr.transliteration} • ${currentDhikr.meaningEn}"
            }

            Text(
              text = meaningText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        DropdownMenu(
          expanded = showDhikrPicker,
          onDismissRequest = { showDhikrPicker = false }
        ) {
          TasbeehPreferences.DHIKR_PRESETS.forEachIndexed { index, item ->
            DropdownMenuItem(
              text = {
                Column {
                  Text(
                    text = item.arabic,
                    fontWeight = FontWeight.Bold,
                    color = if (item.id == currentDhikr.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = when (appLanguage) {
                      "bn" -> "${item.transliteration} • ${item.meaningBn}"
                      "ar" -> item.meaningAr
                      else -> "${item.transliteration} • ${item.meaningEn}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              },
              onClick = {
                TasbeehPreferences.setDhikrIndex(context, index)
                currentDhikr = item
                targetCount = item.defaultTarget
                showDhikrPicker = false
              }
            )
          }
        }
      }

      // Reusable Target Chips
      @Composable
      fun TargetChipsRow() {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          val targets = listOf(33, 99, 100, 0)
          targets.forEach { targetVal ->
            val isSelected = targetCount == targetVal
            val label = if (targetVal == 0) "∞ Free" else "$targetVal"
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier
                .weight(1f)
                .clickable {
                  targetCount = targetVal
                  TasbeehPreferences.setTargetCount(context, targetVal)
                }
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = if (isLandscape) 6.dp else 8.dp)
              )
            }
          }
        }
      }

      // Reusable Tap Button
      @Composable
      fun CircularTapButton(isLandscapeMode: Boolean) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
          targetValue = if (isPressed) 0.93f else 1f,
          animationSpec = spring(dampingRatio = 0.5f, stiffness = 800f),
          label = "tasbeeh_scale"
        )

        val progress = if (targetCount > 0) {
          (count.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
        } else {
          1f
        }

        val btnSize = if (isLandscapeMode) 200.dp else 230.dp
        val ringSize = if (isLandscapeMode) 190.dp else 220.dp
        val innerSize = if (isLandscapeMode) 160.dp else 190.dp
        val fontSp = if (isLandscapeMode) 46.sp else 54.sp

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(btnSize)
            .scale(scale)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                  MaterialTheme.colorScheme.surface
                )
              )
            )
            .clickable(
              interactionSource = interactionSource,
              indication = null
            ) {
              val result = TasbeehPreferences.increment(context)
              count = result.newCount
              totalCount = result.newTotal
              roundCount = result.newRounds
              playClickSound()
            }
            .testTag("tasbeeh_tap_button")
        ) {
          CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(ringSize),
            strokeWidth = if (isLandscapeMode) 8.dp else 10.dp,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
          )

          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(innerSize)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                  )
                )
              )
              .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                shape = CircleShape
              )
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = count.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                  fontSize = fontSp,
                  fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = if (targetCount > 0) "/ $targetCount" else "∞",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = AppLanguageHelper.getString("tap_to_count", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
              )
            }
          }
        }
      }

      // Reusable Stats & Reset Row
      @Composable
      fun StatsControlsRow() {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedIconButton(
            onClick = {
              val newC = TasbeehPreferences.decrement(context)
              count = newC
              totalCount = TasbeehPreferences.getTotalCount(context)
            },
            enabled = count > 0,
            modifier = Modifier
              .size(40.dp)
              .testTag("tasbeeh_decrement_button")
          ) {
            Icon(
              imageVector = Icons.Default.Remove,
              contentDescription = "-1",
              tint = if (count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
            )
          }

          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${AppLanguageHelper.getString("rounds", appLanguage)}: ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "$roundCount",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${AppLanguageHelper.getString("total_dhikr", appLanguage)}: ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "$totalCount",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          OutlinedIconButton(
            onClick = { showResetConfirmDialog = true },
            modifier = Modifier
              .size(40.dp)
              .testTag("tasbeeh_reset_button")
          ) {
            Icon(
              imageVector = Icons.Default.RestartAlt,
              contentDescription = AppLanguageHelper.getString("reset_counter", appLanguage),
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      }

      // Reusable Header Row
      @Composable
      fun HeaderRow() {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_tasbeeh),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = AppLanguageHelper.getString("tasbeeh_counter", appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = AppLanguageHelper.getString("tasbeeh_counter_sub", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                val newState = !vibrationEnabled
                vibrationEnabled = newState
                TasbeehPreferences.setVibrationEnabled(context, newState)
              },
              modifier = Modifier.size(34.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Vibration,
                contentDescription = AppLanguageHelper.getString("vibration", appLanguage),
                tint = if (vibrationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
              )
            }

            IconButton(
              onClick = {
                val newState = !soundEnabled
                soundEnabled = newState
                TasbeehPreferences.setSoundEnabled(context, newState)
              },
              modifier = Modifier.size(34.dp)
            ) {
              Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = AppLanguageHelper.getString("sound", appLanguage),
                tint = if (soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
              )
            }

            IconButton(
              onClick = handleDismiss,
              modifier = Modifier
                .size(34.dp)
                .testTag("tasbeeh_close_button")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = AppLanguageHelper.getString("close", appLanguage),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

      // Reusable Add Widget Button
      @Composable
      fun AddWidgetButton() {
        Button(
          onClick = {
            val pinned = TasbeehPreferences.requestPinWidget(context)
            if (pinned) {
              Toast.makeText(
                context,
                AppLanguageHelper.getString("widget_added_success", appLanguage),
                Toast.LENGTH_LONG
              ).show()
            } else {
              Toast.makeText(
                context,
                AppLanguageHelper.getString("widget_manual_guide", appLanguage),
                Toast.LENGTH_LONG
              ).show()
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .testTag("add_widget_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
          )
        ) {
          Icon(
            imageVector = Icons.Default.Widgets,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onPrimary
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = AppLanguageHelper.getString("add_widget_to_home", appLanguage),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
          )
        }
      }

      if (isLandscape) {
        // Landscape Mode: Side-by-Side Dual-Pane Layout
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Left Pane: Controls, Dhikr, Target Chips, Stats, Widget button
          Column(
            modifier = Modifier
              .weight(1.15f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            HeaderRow()
            DhikrSelectionCard()
            TargetChipsRow()
            StatsControlsRow()
            AddWidgetButton()
          }

          // Right Pane: Prominent Tap Button
          Box(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center
          ) {
            CircularTapButton(isLandscapeMode = true)
          }
        }
      } else {
        // Portrait Mode: Single Centered Vertical Column
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          HeaderRow()
          Spacer(modifier = Modifier.height(14.dp))
          DhikrSelectionCard()
          Spacer(modifier = Modifier.height(14.dp))
          TargetChipsRow()
          Spacer(modifier = Modifier.height(20.dp))
          CircularTapButton(isLandscapeMode = false)
          Spacer(modifier = Modifier.height(18.dp))
          StatsControlsRow()
          Spacer(modifier = Modifier.height(18.dp))
          AddWidgetButton()
        }
      }
    }
  }

  // Reset Confirmation Alert Dialog
  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      title = {
        Text(
          text = AppLanguageHelper.getString("reset_counter", appLanguage),
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = when (appLanguage) {
            "bn" -> "আপনি কি শুধু চলতি কাউন্ট রিসেট করতে চান, নাকি সর্বমোট জিকির সহ সব রিসেট করতে চান?"
            "ar" -> "هل ترغب في إعادة ضبط العداد الحالي فقط، أم إعادة ضبط الكل بما في ذلك مجموع الأذكار؟"
            else -> "Do you want to reset only the current count or reset all (current count, rounds, and total dhikr)?"
          }
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            TasbeehPreferences.reset(context, resetRounds = true, resetTotal = true)
            count = 0
            roundCount = 0
            totalCount = 0L
            showResetConfirmDialog = false
          }
        ) {
          Text(
            text = AppLanguageHelper.getString("reset_all", appLanguage),
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            TasbeehPreferences.reset(context, resetRounds = false, resetTotal = false)
            count = 0
            showResetConfirmDialog = false
          }
        ) {
          Text(
            text = AppLanguageHelper.getString("reset_counter", appLanguage)
          )
        }
      }
    )
  }
}
