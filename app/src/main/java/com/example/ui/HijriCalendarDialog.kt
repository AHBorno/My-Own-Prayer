package com.example.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CityLocation
import com.example.data.model.HijriCalendarDay
import com.example.data.model.HijriMonthData
import com.example.data.model.PrayerType
import com.example.util.AppLanguageHelper
import com.example.util.HijriDateHelper
import com.example.widget.HijriDateWidgetProvider
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

@Composable
fun HijriCalendarDialog(
  appLanguage: String,
  currentCity: CityLocation = CityLocation.DEFAULT_CITY,
  onAdjustmentChanged: ((Int) -> Unit)? = null,
  onWidgetConfigSaved: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var isAutoAdjustment by remember {
    mutableStateOf(HijriDateHelper.isAutoAdjustmentEnabled(context))
  }
  var adjustmentDays by remember {
    mutableIntStateOf(HijriDateHelper.getAdjustment(context))
  }

  var autoSourceMode by remember {
    mutableStateOf(HijriDateHelper.getAutoSourceMode(context))
  }

  // Initial today Hijri date (local 12:00 AM aligned)
  val initialToday = remember(adjustmentDays) {
    HijriDateHelper.getHijriDate(Date(), adjustmentDays)
  }

  var currentHijriYear by remember { mutableIntStateOf(initialToday.year) }
  var currentHijriMonth by remember { mutableIntStateOf(initialToday.month) }
  var hasUserNavigatedMonth by remember { mutableStateOf(false) }
  var localDayKey by remember {
    val cal = Calendar.getInstance()
    mutableStateOf("${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}")
  }
  var selectedDay by remember { mutableStateOf<HijriCalendarDay?>(null) }
  var prayerPopupDay by remember { mutableStateOf<HijriCalendarDay?>(null) }
  var showWidgetCustomizer by remember { mutableStateOf(false) }
  var monthData by remember { mutableStateOf<HijriMonthData?>(null) }
  var isLoading by remember { mutableStateOf(true) }

  // Automatically update moon sighting adjustment from live/solar-sweep data on opening
  LaunchedEffect(currentCity) {
    if (isAutoAdjustment) {
      val updatedAdj = HijriDateHelper.syncAutoAdjustment(
        context = context,
        city = currentCity.name,
        country = currentCity.country,
        latitude = currentCity.latitude,
        longitude = currentCity.longitude,
        timeZoneId = currentCity.timeZoneId
      )
      autoSourceMode = HijriDateHelper.getAutoSourceMode(context)
      if (updatedAdj != adjustmentDays) {
        adjustmentDays = updatedAdj
        onAdjustmentChanged?.invoke(updatedAdj)
        if (!hasUserNavigatedMonth) {
          val syncedToday = HijriDateHelper.getHijriDate(Date(), updatedAdj)
          currentHijriYear = syncedToday.year
          currentHijriMonth = syncedToday.month
        }
      }
    }
  }

  // While dialog stays open across local 12:00 AM, roll over the calendar and run daily sync once
  LaunchedEffect(currentCity) {
    while (true) {
      val nowCal = Calendar.getInstance()
      val nextMidnightCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 5)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= nowCal.timeInMillis) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }
      val waitMs = (nextMidnightCal.timeInMillis - nowCal.timeInMillis).coerceAtLeast(1000L)
      kotlinx.coroutines.delay(waitMs)
      val autoEnabled = HijriDateHelper.isAutoAdjustmentEnabled(context)
      isAutoAdjustment = autoEnabled
      if (autoEnabled) {
        val syncedAdj = HijriDateHelper.syncAutoAdjustment(
          context = context,
          city = currentCity.name,
          country = currentCity.country,
          force = true,
          latitude = currentCity.latitude,
          longitude = currentCity.longitude,
          timeZoneId = currentCity.timeZoneId
        )
        autoSourceMode = HijriDateHelper.getAutoSourceMode(context)
        adjustmentDays = syncedAdj
        onAdjustmentChanged?.invoke(syncedAdj)
      }
      val newToday = HijriDateHelper.getHijriDate(Date(), adjustmentDays)
      if (!hasUserNavigatedMonth) {
        currentHijriYear = newToday.year
        currentHijriMonth = newToday.month
      }
      val rolledCal = Calendar.getInstance()
      localDayKey = "${rolledCal.get(Calendar.YEAR)}-${rolledCal.get(Calendar.DAY_OF_YEAR)}"
    }
  }

  fun loadMonth(forceRefresh: Boolean = false) {
    isLoading = true
    coroutineScope.launch {
      val data = HijriDateHelper.getHijriMonthCalendar(
        targetHijriYear = currentHijriYear,
        targetHijriMonth = currentHijriMonth,
        adjustmentDays = adjustmentDays,
        forceRefresh = forceRefresh,
        country = currentCity.country,
        isAutoMode = isAutoAdjustment
      )
      monthData = data
      // Select today if in current month, otherwise first day
      val todayMatch = data.days.firstOrNull { it.isToday && it.isCurrentMonth }
      selectedDay = todayMatch ?: data.days.firstOrNull { it.isCurrentMonth }
      isLoading = false
    }
  }

  LaunchedEffect(currentHijriYear, currentHijriMonth, adjustmentDays, isAutoAdjustment, currentCity.country, localDayKey) {
    loadMonth(forceRefresh = false)
  }

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    )
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(if (isLandscape) 0.94f else 0.95f)
        .widthIn(max = if (isLandscape) 820.dp else 480.dp)
        .heightIn(max = if (isLandscape) 400.dp else 760.dp)
        .padding(vertical = if (isLandscape) 4.dp else 16.dp)
        .testTag("hijri_calendar_dialog"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
      ),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
      // --- Reusable Top Bar Header ---
      @Composable
      fun TopBarHeader() {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(if (isLandscape) 32.dp else 38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (isLandscape) 18.dp else 22.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = AppLanguageHelper.getString("hijri_calendar_title", appLanguage),
                style = if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = AppLanguageHelper.getString("hijri_calendar_subtitle", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(if (isLandscape) 30.dp else 36.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(if (isLandscape) 18.dp else 22.dp)
            )
          }
        }
      }

      // --- Reusable Month Header with Navigation ---
      @Composable
      fun MonthNavigationHeader(isLandscapeMode: Boolean) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 6.dp, vertical = if (isLandscapeMode) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Previous Month Button
            IconButton(
              onClick = {
                hasUserNavigatedMonth = true
                if (currentHijriMonth == 1) {
                  currentHijriMonth = 12
                  currentHijriYear -= 1
                } else {
                  currentHijriMonth -= 1
                }
              },
              modifier = Modifier.size(if (isLandscapeMode) 30.dp else 36.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Previous Month",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (isLandscapeMode) 18.dp else 22.dp)
              )
            }

            // Month & Year Label + Gregorian Span
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              val monthName = when (appLanguage) {
                AppLanguageHelper.LANG_BN -> monthData?.hijriMonthNameBn ?: ""
                AppLanguageHelper.LANG_AR -> monthData?.hijriMonthNameAr ?: ""
                else -> monthData?.hijriMonthNameEn ?: ""
              }
              val yearStr = AppLanguageHelper.localizeNumbers(currentHijriYear.toString(), appLanguage)
              val suffix = AppLanguageHelper.getString("day_suffix", appLanguage)

              Text(
                text = "$monthName $yearStr $suffix",
                style = if (isLandscapeMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              )

              val gregSpan = when (appLanguage) {
                AppLanguageHelper.LANG_BN -> monthData?.gregorianSpanBn ?: ""
                AppLanguageHelper.LANG_AR -> monthData?.gregorianSpanAr ?: ""
                else -> monthData?.gregorianSpanEn ?: ""
              }
              if (gregSpan.isNotEmpty()) {
                Text(
                  text = gregSpan,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = if (isLandscapeMode) 10.sp else 11.sp,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
              }
            }

            // Next Month Button
            IconButton(
              onClick = {
                hasUserNavigatedMonth = true
                if (currentHijriMonth == 12) {
                  currentHijriMonth = 1
                  currentHijriYear += 1
                } else {
                  currentHijriMonth += 1
                }
              },
              modifier = Modifier.size(if (isLandscapeMode) 30.dp else 36.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Next Month",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (isLandscapeMode) 18.dp else 22.dp)
              )
            }
          }
        }
      }

      // --- Reusable Sync & Today Row ---
      @Composable
      fun SyncAndTodayRow(isLandscapeMode: Boolean) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Web sync status pill
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (monthData?.isFromWeb == true) Icons.Default.CloudDone else Icons.Default.DarkMode,
                contentDescription = null,
                tint = if (monthData?.isFromWeb == true) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = when {
                  monthData?.isFromWeb == true &&
                    (!isAutoAdjustment || autoSourceMode != HijriDateHelper.MODE_LOCAL_SIGHTING) ->
                    AppLanguageHelper.getString("synced_solar_sweep", appLanguage)
                  monthData?.isFromWeb == true ->
                    AppLanguageHelper.getString("synced_live", appLanguage)
                  else -> "Umm al-Qura"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 9.sp
              )
              Spacer(modifier = Modifier.width(3.dp))
              IconButton(
                onClick = {
                  if (isAutoAdjustment) {
                    coroutineScope.launch {
                      val synced = HijriDateHelper.syncAutoAdjustment(
                        context = context,
                        city = currentCity.name,
                        country = currentCity.country,
                        force = true,
                        latitude = currentCity.latitude,
                        longitude = currentCity.longitude,
                        timeZoneId = currentCity.timeZoneId
                      )
                      autoSourceMode = HijriDateHelper.getAutoSourceMode(context)
                      adjustmentDays = synced
                      onAdjustmentChanged?.invoke(synced)
                      loadMonth(forceRefresh = true)
                    }
                  } else {
                    loadMonth(forceRefresh = true)
                  }
                },
                modifier = Modifier.size(14.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Refresh from Web",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(11.dp)
                )
              }
            }
          }

          // Jump to Today button
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.clickable {
              hasUserNavigatedMonth = false
              val todayHijri = HijriDateHelper.getHijriDate(Date(), adjustmentDays)
              currentHijriYear = todayHijri.year
              currentHijriMonth = todayHijri.month
            }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Today,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = AppLanguageHelper.getString("today_button", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp
              )
            }
          }
        }
      }

      // --- Reusable Moon Sighting Adjustment Bar (Auto, -2, -1, 0, +1, +2) ---
      @Composable
      fun MoonSightingAdjustmentRow(isLandscapeMode: Boolean) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = AppLanguageHelper.getString("moon_adjustment", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = if (isLandscapeMode) 10.sp else 11.sp
            )

            Row(
              horizontalArrangement = Arrangement.spacedBy(3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // 1. "Auto" button with sparkles icon and current auto-calculated offset
              val isAutoSelected = isAutoAdjustment
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isAutoSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .clickable {
                    isAutoAdjustment = true
                    HijriDateHelper.setAutoAdjustmentEnabled(context, true)
                    val initialAuto = HijriDateHelper.getAdjustment(context)
                    adjustmentDays = initialAuto
                    onAdjustmentChanged?.invoke(initialAuto)
                    coroutineScope.launch {
                      val synced = HijriDateHelper.syncAutoAdjustment(
                        context = context,
                        city = currentCity.name,
                        country = currentCity.country,
                        force = true,
                        latitude = currentCity.latitude,
                        longitude = currentCity.longitude,
                        timeZoneId = currentCity.timeZoneId
                      )
                      autoSourceMode = HijriDateHelper.getAutoSourceMode(context)
                      adjustmentDays = synced
                      onAdjustmentChanged?.invoke(synced)
                      loadMonth(forceRefresh = true)
                    }
                  }
                  .testTag("hijri_auto_adjustment_button")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Auto",
                    modifier = Modifier.size(10.dp),
                    tint = if (isAutoSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                  )
                  Text(
                    text = "${AppLanguageHelper.getString("auto_pill", appLanguage)}${if (isAutoSelected) " (${if (adjustmentDays > 0) "+$adjustmentDays" else "$adjustmentDays"})" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isAutoSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAutoSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                  )
                }
              }

              // 2. Manual offset chips: -2, -1, 0, +1, +2
              listOf(-2, -1, 0, 1, 2).forEach { adj ->
                val isSelected = (!isAutoAdjustment && adj == adjustmentDays)
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier
                    .clickable {
                      isAutoAdjustment = false
                      adjustmentDays = adj
                      HijriDateHelper.setManualAdjustment(context, adj)
                      onAdjustmentChanged?.invoke(adj)
                      loadMonth(forceRefresh = true)
                    }
                    .testTag("hijri_adj_${adj}")
                ) {
                  Text(
                    text = if (adj > 0) "+$adj" else "$adj",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                  )
                }
              }
            }
          }

          // Descriptive status row explaining the automatic moon sighting adjustment
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = if (isAutoAdjustment) Icons.Default.AutoAwesome else Icons.Default.DarkMode,
              contentDescription = null,
              tint = if (isAutoAdjustment) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              modifier = Modifier.size(11.dp)
            )
            Text(
              text = when {
                isAutoAdjustment && autoSourceMode == HijriDateHelper.MODE_LOCAL_SIGHTING ->
                  AppLanguageHelper.getString("auto_moon_sighting_local_desc", appLanguage)
                isAutoAdjustment ->
                  AppLanguageHelper.getString("auto_moon_sighting_sweep_desc", appLanguage)
                else ->
                  AppLanguageHelper.getString("manual_moon_sighting_desc", appLanguage)
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (isAutoAdjustment) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
              fontSize = 9.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // --- Reusable Weekday Headers ---
      @Composable
      fun WeekdayHeadersRow() {
        val weekdayLabels = HijriDateHelper.getWeekdayLabels(appLanguage)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceAround
        ) {
          weekdayLabels.forEachIndexed { index, label ->
            val isFriday = (index == 5) // Friday
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isFriday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f),
              fontSize = 11.sp
            )
          }
        }
      }

      // --- Reusable Calendar Day Grid ---
      @Composable
      fun CalendarGrid(modifier: Modifier = Modifier, isLandscapeMode: Boolean = false) {
        if (isLoading) {
          Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp)
            )
          }
        } else {
          val days = monthData?.days ?: emptyList()
          Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            days.chunked(7).forEach { weekDays ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                weekDays.forEach { day ->
                  val isSelected = (selectedDay?.hijriDay == day.hijriDay && selectedDay?.isCurrentMonth == day.isCurrentMonth)
                  Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                  ) {
                    CalendarDayCell(
                      day = day,
                      isSelected = isSelected,
                      appLanguage = appLanguage,
                      onClick = {
                        if (day.isCurrentMonth) {
                          selectedDay = day
                        }
                      },
                      onLongClick = {
                        if (day.isCurrentMonth) {
                          selectedDay = day
                          prayerPopupDay = day
                        }
                      }
                    )
                  }
                }
                if (weekDays.size < 7) {
                  repeat(7 - weekDays.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }

      if (isLandscape) {
        // Dual-pane side-by-side layout in landscape: Full calendar on left, controls & details on right!
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Top
        ) {
          // Left Pane: Month Nav + Weekdays + 7-Column Grid (entire month visible without cutoff!)
          Column(
            modifier = Modifier
              .weight(1.15f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            MonthNavigationHeader(isLandscapeMode = true)
            WeekdayHeadersRow()
            CalendarGrid(
              modifier = Modifier.fillMaxWidth(),
              isLandscapeMode = true
            )
          }

          // Right Pane: Top Bar Header, Sync/Today, Moon Adj, Selected Day Detail Card
          Column(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            TopBarHeader()
            SyncAndTodayRow(isLandscapeMode = true)
            MoonSightingAdjustmentRow(isLandscapeMode = true)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(11.dp)
              )
              Text(
                text = AppLanguageHelper.getString("hijri_tap_date_hint", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            selectedDay?.let { day ->
              SelectedDayDetailCard(
                day = day,
                appLanguage = appLanguage,
                onViewPrayerTimes = { prayerPopupDay = day }
              )
            }
            HijriWidgetActionButtons(
              appLanguage = appLanguage,
              onAddWidget = {
                val pinned = HijriDateWidgetProvider.requestPinWidget(context)
                val msgKey = if (pinned) "widget_added_success" else "hijri_widget_manual_guide"
                Toast.makeText(context, AppLanguageHelper.getString(msgKey, appLanguage), Toast.LENGTH_LONG).show()
              },
              onCustomizeWidget = { showWidgetCustomizer = true }
            )
          }
        }
      } else {
        // Single column layout in portrait
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
        ) {
          TopBarHeader()
          Spacer(modifier = Modifier.height(14.dp))
          MonthNavigationHeader(isLandscapeMode = false)
          Spacer(modifier = Modifier.height(8.dp))
          SyncAndTodayRow(isLandscapeMode = false)
          Spacer(modifier = Modifier.height(10.dp))
          MoonSightingAdjustmentRow(isLandscapeMode = false)
          Spacer(modifier = Modifier.height(12.dp))
          WeekdayHeadersRow()
          Spacer(modifier = Modifier.height(6.dp))
          CalendarGrid(
            modifier = Modifier.fillMaxWidth(),
            isLandscapeMode = false
          )
          Spacer(modifier = Modifier.height(6.dp))
          // Subtle offline prayer lookup discovery hint
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.AccessTime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = AppLanguageHelper.getString("hijri_tap_date_hint", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 10.5.sp
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          selectedDay?.let { day ->
            SelectedDayDetailCard(
              day = day,
              appLanguage = appLanguage,
              onViewPrayerTimes = { prayerPopupDay = day }
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          HijriWidgetActionButtons(
            appLanguage = appLanguage,
            onAddWidget = {
              val pinned = HijriDateWidgetProvider.requestPinWidget(context)
              val msgKey = if (pinned) "widget_added_success" else "hijri_widget_manual_guide"
              Toast.makeText(context, AppLanguageHelper.getString(msgKey, appLanguage), Toast.LENGTH_LONG).show()
            },
            onCustomizeWidget = { showWidgetCustomizer = true }
          )
        }
      }
    }
  }

  prayerPopupDay?.let { targetDay ->
    HijriDayPrayerTimesPopup(
      day = targetDay,
      city = currentCity,
      appLanguage = appLanguage,
      onDismiss = { prayerPopupDay = null }
    )
  }

  if (showWidgetCustomizer) {
    HijriWidgetCustomizerDialog(
      appLanguage = appLanguage,
      onDismiss = { showWidgetCustomizer = false },
      onSaved = onWidgetConfigSaved
    )
  }
}

@Composable
private fun HijriWidgetActionButtons(
  appLanguage: String,
  onAddWidget: () -> Unit,
  onCustomizeWidget: () -> Unit
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Button(
      onClick = onAddWidget,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("hijri_add_widget_btn"),
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
      Icon(
        imageVector = Icons.Default.Widgets,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = AppLanguageHelper.getString("add_widget", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 2
      )
    }

    OutlinedButton(
      onClick = onCustomizeWidget,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("hijri_customize_widget_btn"),
      shape = RoundedCornerShape(14.dp)
    ) {
      Icon(
        imageVector = Icons.Default.Palette,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = AppLanguageHelper.getString("customize_widget", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 2
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarDayCell(
  day: HijriCalendarDay,
  isSelected: Boolean,
  appLanguage: String,
  onClick: () -> Unit,
  onLongClick: () -> Unit
) {
  val haptic = LocalHapticFeedback.current
  val hasSpecialEvent = day.events.isNotEmpty()
  val isWhiteDay = day.isWhiteDay && day.isCurrentMonth

  val containerColor = when {
    isSelected -> MaterialTheme.colorScheme.primary
    day.isToday -> MaterialTheme.colorScheme.primaryContainer
    isWhiteDay -> Color(0xFFFEF3C7) // Light amber for Ayyam al-Beed
    hasSpecialEvent -> Color(0xFFD1FAE5) // Light emerald for Islamic event
    else -> Color.Transparent
  }

  val textColor = when {
    isSelected -> MaterialTheme.colorScheme.onPrimary
    !day.isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
    isWhiteDay -> Color(0xFF92400E)
    hasSpecialEvent -> Color(0xFF065F46)
    day.isFriday -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurface
  }

  val gregColor = when {
    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
    !day.isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
  }

  Box(
    modifier = Modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(10.dp))
      .background(containerColor)
      .then(
        if (day.isToday && !isSelected) {
          Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
        } else {
          Modifier
        }
      )
      .then(
        if (day.isCurrentMonth) {
          Modifier.testTag("hijri_day_cell_${day.hijriDay}")
        } else {
          Modifier
        }
      )
      .combinedClickable(
        enabled = day.isCurrentMonth,
        onClick = { onClick() },
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongClick()
        }
      )
      .padding(2.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Hijri Day
      Text(
        text = AppLanguageHelper.localizeNumbers(day.hijriDay.toString(), appLanguage),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (day.isToday || isSelected || isWhiteDay || hasSpecialEvent) FontWeight.Bold else FontWeight.Medium,
        color = textColor,
        fontSize = 13.sp,
        maxLines = 1
      )

      // Gregorian Day
      Text(
        text = AppLanguageHelper.localizeNumbers(day.gregorianDay.toString(), appLanguage),
        style = MaterialTheme.typography.labelSmall,
        color = gregColor,
        fontSize = 9.sp,
        maxLines = 1
      )

      // Indicator dot for Events or White Day
      if (day.isCurrentMonth && (hasSpecialEvent || isWhiteDay)) {
        Box(
          modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(if (isSelected) Color.White else if (hasSpecialEvent) Color(0xFF059669) else Color(0xFFD97706))
        )
      }
    }
  }
}

@Composable
private fun SelectedDayDetailCard(
  day: HijriCalendarDay,
  appLanguage: String,
  onViewPrayerTimes: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    )
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      // Hijri & Gregorian Date Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          val cal = Calendar.getInstance().apply {
            set(day.gregorianYear, day.gregorianMonth - 1, day.gregorianDay)
          }
          Text(
            text = HijriDateHelper.formatHijriDateFromParts(day.hijriDay, day.hijriMonth, day.hijriYear, appLanguage),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = HijriDateHelper.formatGregorianDate(cal.time, appLanguage),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        if (day.isToday) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary
          ) {
            Text(
              text = AppLanguageHelper.getString("today_button", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // Events and Sunnah Fasting Information
      if (day.events.isNotEmpty() || day.isWhiteDay || day.isMondayOrThursday || day.isFriday) {
        Spacer(modifier = Modifier.height(8.dp))

        // Islamic Occasions
        day.events.forEach { event ->
          val eventTitle = when (appLanguage) {
            AppLanguageHelper.LANG_BN -> event.titleBn
            AppLanguageHelper.LANG_AR -> event.titleAr
            else -> event.titleEn
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = Color(0xFF059669),
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = eventTitle,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF065F46)
            )
          }
        }

        // White Days (Ayyam al-Beed) recommendation
        if (day.isWhiteDay) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.DarkMode,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = AppLanguageHelper.getString("white_days", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
              color = Color(0xFF92400E)
            )
          }
        }

        // Sunnah Monday / Thursday Fasting
        if (day.isMondayOrThursday && !day.isWhiteDay && day.events.isEmpty()) {
          Text(
            text = when (appLanguage) {
              AppLanguageHelper.LANG_BN -> "• সোমবার ও বৃহস্পতিবার নফল রোজা রাখা সুন্নাত"
              AppLanguageHelper.LANG_AR -> "• يُستحب صيام الإثنين والخميس سنة"
              else -> "• Sunnah fasting recommended on Monday & Thursday"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedButton(
        onClick = onViewPrayerTimes,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("hijri_view_prayers_btn"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Schedule,
          contentDescription = null,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = AppLanguageHelper.getString("hijri_view_prayers_btn", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun HijriDayPrayerTimesPopup(
  day: HijriCalendarDay,
  city: CityLocation,
  appLanguage: String,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var preview by remember { mutableStateOf<HijriDateHelper.DayPrayerTimesPreview?>(null) }

  LaunchedEffect(day, city) {
    preview = HijriDateHelper.computeDayPrayerTimesOffline(context, day, city)
  }

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

  val gregCal = remember(day) {
    Calendar.getInstance().apply {
      set(day.gregorianYear, day.gregorianMonth - 1, day.gregorianDay, 12, 0, 0)
    }
  }
  val hijriLabel = remember(day, appLanguage) {
    HijriDateHelper.formatHijriDateFromParts(day.hijriDay, day.hijriMonth, day.hijriYear, appLanguage)
  }
  val gregLabel = remember(gregCal, appLanguage) {
    HijriDateHelper.formatGregorianDate(gregCal.time, appLanguage)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    )
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(if (isLandscape) 0.78f else 0.92f)
        .widthIn(max = if (isLandscape) 620.dp else 440.dp)
        .heightIn(max = if (isLandscape) 390.dp else 720.dp)
        .padding(vertical = 12.dp)
        .testTag("hijri_day_prayers_popup"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Header Row: Date & City + Close Button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(12.dp)
                  )
                  Text(
                    text = city.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                }
              }

              if (day.isToday) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primary
                ) {
                  Text(
                    text = AppLanguageHelper.getString("today_button", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = hijriLabel,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = gregLabel,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("hijri_day_prayers_close_icon")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = AppLanguageHelper.getString("close_button", appLanguage),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // Offline / Zero-Storage Badge
        preview?.let { data ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = if (data.isFromSavedCache) Icons.Default.CloudDone else Icons.Default.OfflineBolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = if (data.isFromSavedCache) {
                  "${AppLanguageHelper.getString("hijri_saved_schedule_badge", appLanguage)} • ${AppLanguageHelper.getString("hijri_offline_zero_storage", appLanguage)}"
                } else {
                  AppLanguageHelper.getString("hijri_offline_zero_storage", appLanguage)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }

        // Special Events / White Days Pills
        if (day.events.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            day.events.forEach { event ->
              val eventTitle = when (appLanguage) {
                AppLanguageHelper.LANG_BN -> event.titleBn
                AppLanguageHelper.LANG_AR -> event.titleAr
                else -> event.titleEn
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                  )
                  Text(
                    text = eventTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                }
              }
            }
          }
        }

        val currentPreview = preview
        if (currentPreview == null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp))
          }
        } else {
          // 1. Obligatory Prayers & Sunrise
          Text(
            text = AppLanguageHelper.getString("obligatory_prayers_title", appLanguage),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
              val obligatoryEntries = listOf(
                Triple(PrayerType.FAJR, currentPreview.fajr, true),
                Triple(PrayerType.SUNRISE, currentPreview.sunrise, false),
                Triple(PrayerType.DHUHR, currentPreview.dhuhr, true),
                Triple(PrayerType.ASR, currentPreview.asr, true),
                Triple(PrayerType.MAGHRIB, currentPreview.maghrib, true),
                Triple(PrayerType.ISHA, currentPreview.isha, true)
              )
              obligatoryEntries.forEachIndexed { idx, (type, rawTime, isObligatory) ->
                DayPrayerTimeRow(
                  icon = getPrayerIcon(type),
                  label = type.getLocalizedName(appLanguage),
                  formattedTime = AppLanguageHelper.localizeTime(rawTime, appLanguage),
                  emphasize = isObligatory
                )
                if (idx < obligatoryEntries.lastIndex) {
                  HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                  )
                }
              }
            }
          }

          // 2. Voluntary / Sunnah Prayers
          Text(
            text = AppLanguageHelper.getString("hijri_voluntary_times", appLanguage),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
              val voluntaryEntries = listOf(
                PrayerType.ISHRAQ to currentPreview.ishraq,
                PrayerType.DUHA to currentPreview.duha,
                PrayerType.TAHAJJUD to currentPreview.tahajjud
              )
              voluntaryEntries.forEachIndexed { idx, (type, rawTime) ->
                DayPrayerTimeRow(
                  icon = getPrayerIcon(type),
                  label = type.getLocalizedName(appLanguage),
                  formattedTime = AppLanguageHelper.localizeTime(rawTime, appLanguage),
                  emphasize = false
                )
                if (idx < voluntaryEntries.lastIndex) {
                  HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                  )
                }
              }
            }
          }

          // 3. Makruh & Forbidden Milestones
          Text(
            text = AppLanguageHelper.getString("hijri_makruh_forbidden", appLanguage),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
          )

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
              val makruhEntries = listOf(
                AppLanguageHelper.getForbiddenName("Sunrise Transition", appLanguage) to currentPreview.sunriseTransitionRange,
                AppLanguageHelper.getForbiddenName("Midday Solar Zenith", appLanguage) to currentPreview.middayZenithRange,
                AppLanguageHelper.getString("hijri_asr_makruh_sunset", appLanguage) to currentPreview.sunsetTransitionRange,
                AppLanguageHelper.getString("hijri_islamic_midnight", appLanguage) to currentPreview.islamicMidnight
              )
              makruhEntries.forEachIndexed { idx, (label, rawTime) ->
                DayPrayerTimeRow(
                  icon = Icons.Default.WarningAmber,
                  label = label,
                  formattedTime = AppLanguageHelper.localizeTime(rawTime, appLanguage),
                  emphasize = false,
                  tintOverride = MaterialTheme.colorScheme.error
                )
                if (idx < makruhEntries.lastIndex) {
                  HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                  )
                }
              }
            }
          }
        }

        // Bottom Dismiss Button
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("hijri_day_prayers_close_btn"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Text(
            text = AppLanguageHelper.getString("close_button", appLanguage),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
private fun DayPrayerTimeRow(
  icon: ImageVector,
  label: String,
  formattedTime: String,
  emphasize: Boolean,
  tintOverride: Color? = null
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tintOverride ?: if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (emphasize) FontWeight.SemiBold else FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Text(
      text = formattedTime,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
      color = tintOverride ?: if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}
