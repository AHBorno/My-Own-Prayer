package com.example.ui

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable

import android.content.res.Configuration
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Widgets

import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.PrayerType
import com.example.util.AppLanguageHelper
import com.example.util.LocalPrayerConfig
import com.example.util.LocalPrayerManager
import java.util.Calendar
import java.util.Locale

@Composable
fun LocalPrayerTimingsDialog(
  appLanguage: String,
  onDismiss: () -> Unit,
  onTimingsUpdated: () -> Unit = {}
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  // Track state for the 5 prayers: Fajr, Dhuhr, Asr, Maghrib, Isha
  val prayerConfigs = remember {
    val initialList = LocalPrayerManager.getAllConfigs(context)
    val map = mutableStateMapOf<String, LocalPrayerConfig>()
    initialList.forEach { config ->
      map[config.prayerName] = config
    }
    map
  }

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val maxDialogHeight = if (isLandscape) {
    (configuration.screenHeightDp.dp - 28.dp).coerceIn(280.dp, 420.dp)
  } else {
    (configuration.screenHeightDp.dp - 96.dp).coerceIn(400.dp, 720.dp)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 12.dp, vertical = if (isLandscape) 8.dp else 16.dp)
        .fillMaxWidth(if (isLandscape) 0.90f else 1f)
        .widthIn(max = if (isLandscape) 640.dp else 500.dp)
        .heightIn(max = maxDialogHeight)
        .testTag("dialog_local_prayer_timings")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(if (isLandscape) 16.dp else 20.dp)
      ) {
        // Dialog Header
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
              modifier = Modifier.size(40.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  painter = painterResource(id = R.drawable.ic_mosque),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp)
                )
              }
            }
            Column(
              modifier = Modifier.weight(1f)
            ) {
              Text(
                text = AppLanguageHelper.getString("local_prayer_timings", appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(12.dp))
              )
              Text(
                text = AppLanguageHelper.getString("local_prayer_timings_sub", appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(12.dp))
              )
            }
          }


          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(40.dp)
              .testTag("btn_close_local_prayers")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable List of 5 Prayers
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(scrollState),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          LocalPrayerManager.SUPPORTED_PRAYERS.forEach { prayerName ->
            val config = prayerConfigs[prayerName] ?: LocalPrayerConfig(
              prayerName = prayerName,
              timeHHmm = null,
              timeFormatted = null,
              isEnabled = false,
              reminderMinutesBefore = LocalPrayerManager.getReminderMinutesBefore(prayerName)
            )

            val prayerType = PrayerType.fromName(prayerName)
            val localizedName = prayerType?.getLocalizedName(appLanguage) ?: prayerName
            val reminderMinutes = config.reminderMinutesBefore
            val hasTime = !config.timeHHmm.isNullOrBlank()
            val isReminderOn = hasTime && config.isEnabled

            // Open Android Native TimePickerDialog
            val currentParts = config.timeHHmm?.split(":")
            val initialHour = currentParts?.getOrNull(0)?.toIntOrNull() ?: when (prayerName.lowercase(Locale.US)) {
              "fajr" -> 5
              "dhuhr" -> 13
              "asr" -> 16
              "maghrib" -> 18
              "isha" -> 20
              else -> 12
            }
            val initialMinute = currentParts?.getOrNull(1)?.toIntOrNull() ?: 30

            val openTimePickerDialog = {
              TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                  val newTimeHHmm = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                  val newFormatted = LocalPrayerManager.formatTo12Hour(newTimeHHmm)
                  val updated = config.copy(
                    timeHHmm = newTimeHHmm,
                    timeFormatted = newFormatted,
                    isEnabled = true
                  )
                  prayerConfigs[prayerName] = updated
                  LocalPrayerManager.setLocalTiming(context, prayerName, newTimeHHmm, true)
                  com.example.alarm.PrayerAlarmScheduler.scheduleLocalPrayerAlarms(context)
                  kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    com.example.alarm.PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
                  }
                  onTimingsUpdated()
                },
                initialHour,
                initialMinute,
                false
              ).show()
            }

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isReminderOn) {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                }
              ),
              border = if (isReminderOn) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
              } else null,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("local_prayer_card_${prayerName.lowercase(Locale.US)}")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp)
              ) {
                // Top Row: Prayer name + Toggle switch
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Surface(
                      shape = CircleShape,
                      color = if (isReminderOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      modifier = Modifier.size(10.dp)
                    ) {}
                    Text(
                      text = localizedName,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }

                  // Switch toggle for this prayer
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = if (isReminderOn) {
                        AppLanguageHelper.getString("reminder_active", appLanguage)
                      } else {
                        AppLanguageHelper.getString("reminder_disabled", appLanguage)
                      },
                      style = MaterialTheme.typography.labelSmall,
                      fontSize = 11.sp,
                      color = if (isReminderOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(end = 8.dp)
                    )
                    Switch(
                      checked = isReminderOn,
                      onCheckedChange = { checked ->
                        if (!hasTime) {
                          openTimePickerDialog()
                        } else {
                          val updated = config.copy(isEnabled = checked)
                          prayerConfigs[prayerName] = updated
                          LocalPrayerManager.setReminderEnabled(context, prayerName, checked)
                          com.example.alarm.PrayerAlarmScheduler.scheduleLocalPrayerAlarms(context)
                          kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            com.example.alarm.PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
                          }
                          onTimingsUpdated()
                        }
                      },
                      colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                      ),
                      modifier = Modifier.testTag("switch_local_${prayerName.lowercase(Locale.US)}")
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Row: Time Picker Button & Clear Button
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  // Time button
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasTime) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                      1.dp,
                      if (hasTime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable {
                        openTimePickerDialog()
                      }
                      .testTag("btn_time_${prayerName.lowercase(Locale.US)}")
                  ) {

                    Row(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = if (hasTime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                      )
                      Text(
                        text = if (hasTime && config.timeFormatted != null) {
                          AppLanguageHelper.localizeTime(config.timeFormatted, appLanguage)
                        } else {
                          AppLanguageHelper.getString("set_local_time", appLanguage)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (hasTime) FontWeight.Bold else FontWeight.Normal,
                        color = if (hasTime) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }

                  // Clear button if time is set
                  if (hasTime) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                      onClick = {
                        val updated = config.copy(
                          timeHHmm = null,
                          timeFormatted = null,
                          isEnabled = false
                        )
                        prayerConfigs[prayerName] = updated
                        LocalPrayerManager.clearLocalTiming(context, prayerName)
                        com.example.alarm.PrayerAlarmScheduler.cancelLocalPrayerAlarm(
                          context,
                          when (prayerName.lowercase(Locale.US)) {
                            "fajr" -> com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_FAJR
                            "dhuhr" -> com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_DHUHR
                            "asr" -> com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_ASR
                            "maghrib" -> com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_MAGHRIB
                            else -> com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_ISHA
                          },
                          prayerName
                        )
                        onTimingsUpdated()
                      },
                      modifier = Modifier
                        .size(38.dp)
                        .testTag("btn_clear_${prayerName.lowercase(Locale.US)}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                }

                // Advance reminder info text under the card
                if (hasTime && config.isEnabled) {
                  Spacer(modifier = Modifier.height(6.dp))
                  val isMaghrib = prayerName.equals("Maghrib", ignoreCase = true)
                  val maghribStart = if (isMaghrib) LocalPrayerManager.getTodayMaghribStartTime(context) else null
                  val isMaghribGapShort = isMaghrib && LocalPrayerManager.shouldSkipMaghribCustomReminder(maghribStart, config.timeHHmm)

                  val reminderNote = if (isMaghribGapShort) {
                    when (appLanguage) {
                      "bn" -> "⚠️ মাগরিবের শুরু থেকে ব্যবধান ≤ ৫ মিনিট। মূল মাগরিবের সতর্কবার্তাতেই জামাত অন্তর্ভুক্ত থাকবে।"
                      "ar" -> "⚠️ الفارق عن بداية وقت المغرب ٥ د أو أقل؛ سيتم التنبيه مع أذان المغرب مباشرة."
                      else -> "⚠️ Gap from Maghrib start is ≤ 5 mins; replaced with main Maghrib reminder."
                    }
                  } else {
                    when (appLanguage) {
                      "bn" -> "🔔 জামাতের $reminderMinutes মিনিট পূর্বে সতর্কবার্তা বাজবে"
                      "ar" -> "🔔 تنبيه قبل موعد الصلاة بـ $reminderMinutes دقيقة"
                      else -> "🔔 Advance reminder $reminderMinutes mins before mosque time"
                    }
                  }
                  Text(
                    text = reminderNote,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = if (isMaghribGapShort) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(12.dp))
                  )
                }


              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Action Row: Add Widget + Done Button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = {
              val success = LocalPrayerManager.requestPinWidget(context)
              if (success) {
                Toast.makeText(
                  context,
                  AppLanguageHelper.getString("widget_added_success", appLanguage),
                  Toast.LENGTH_SHORT
                ).show()
              } else {
                Toast.makeText(
                  context,
                  AppLanguageHelper.getString("local_widget_manual_guide", appLanguage),
                  Toast.LENGTH_LONG
                ).show()
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("btn_add_local_prayer_widget")
          ) {
            Icon(
              imageVector = Icons.Default.Widgets,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = AppLanguageHelper.getString("add_widget", appLanguage),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(12.dp))
            )
          }

          Button(
            onClick = {
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("btn_done_local_prayers")
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = AppLanguageHelper.getString("done_btn", appLanguage),
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(12.dp))
            )
          }
        }
      }
    }
  }
}
