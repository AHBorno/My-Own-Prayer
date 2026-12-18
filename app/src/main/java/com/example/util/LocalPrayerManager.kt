package com.example.util

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.widget.LocalPrayerWidgetProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class LocalPrayerConfig(
  val prayerName: String, // "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"
  val timeHHmm: String?, // "05:30"
  val timeFormatted: String?, // "05:30 AM"
  val isEnabled: Boolean,
  val reminderMinutesBefore: Int // 30 for Fajr & Dhuhr, 15 for Asr, Maghrib, Isha
)

object LocalPrayerManager {
  private const val PREFS_NAME = "local_prayer_prefs"
  private const val KEY_PREFIX_TIME = "key_local_time_"
  private const val KEY_PREFIX_ENABLED = "key_local_enabled_"
  const val KEY_LAST_UPDATED_TIME = "key_local_last_updated_time"
  const val KEY_LAST_STALE_NOTIF_TIME = "key_local_last_stale_notif_time"
  const val THIRTY_DAYS_MILLIS = 30L * 24 * 3600 * 1000L

  val SUPPORTED_PRAYERS = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

  fun getReminderMinutesBefore(prayerName: String): Int {
    return when (prayerName.lowercase(Locale.US)) {
      "fajr" -> 30
      "dhuhr" -> 30
      "asr" -> 15
      "maghrib" -> 5
      "isha" -> 15
      else -> 15
    }
  }

  /**
   * Calculates the difference in minutes between starting time and local mosque time.
   * Positive value means local mosque prayer is after starting time.
   */
  fun getMinutesGap(startTimeHHmm: String, localTimeHHmm: String): Int? {
    val startParts = startTimeHHmm.trim().split(":")
    val localParts = localTimeHHmm.trim().split(":")
    if (startParts.size < 2 || localParts.size < 2) return null
    val startH = startParts[0].toIntOrNull() ?: return null
    val startM = startParts[1].toIntOrNull() ?: return null
    val localH = localParts[0].toIntOrNull() ?: return null
    val localM = localParts[1].toIntOrNull() ?: return null
    val startMinutes = startH * 60 + startM
    val localMinutes = localH * 60 + localM
    return localMinutes - startMinutes
  }

  /**
   * Returns true if the gap between Maghrib starting time and local mosque prayer time
   * is 5 minutes or less (or if local time is set before/at Maghrib start).
   * In this case, the custom reminder does not trigger and is replaced by the main Maghrib reminder.
   */
  fun shouldSkipMaghribCustomReminder(maghribStartTimeHHmm: String?, localMaghribTimeHHmm: String?): Boolean {
    if (maghribStartTimeHHmm.isNullOrBlank() || localMaghribTimeHHmm.isNullOrBlank()) return false
    val gap = getMinutesGap(maghribStartTimeHHmm, localMaghribTimeHHmm) ?: return false
    return gap <= 5
  }

  /**
   * Retrieves today's astronomical Maghrib start time in "HH:mm" 24h format.
   */
  fun getTodayMaghribStartTime(context: Context): String? {
    return try {
      val repo = com.example.repository.PrayerRepository(context)
      val city = repo.getSelectedCity()
      val cityTz = java.util.TimeZone.getTimeZone(city.timeZoneId)
      val cal = java.util.Calendar.getInstance(cityTz)
      val calc = com.example.data.util.AstronomicalPrayerCalculator.calculate(
        lat = city.latitude,
        lng = city.longitude,
        timezoneOffsetHours = cityTz.getOffset(cal.timeInMillis) / 3600000.0,
        year = cal.get(java.util.Calendar.YEAR),
        month = cal.get(java.util.Calendar.MONTH) + 1,
        day = cal.get(java.util.Calendar.DAY_OF_MONTH),
        method = com.example.data.util.AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(city.country)
      )
      calc.maghrib
    } catch (_: Exception) {
      null
    }
  }


  fun getLocalTimeHHmm(context: Context, prayerName: String): String? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val time = prefs.getString("$KEY_PREFIX_TIME${prayerName.lowercase(Locale.US)}", null)
    return if (time.isNullOrBlank()) null else time
  }

  fun getLocalTimeFormatted(context: Context, prayerName: String): String? {
    val timeHHmm = getLocalTimeHHmm(context, prayerName) ?: return null
    return formatTo12Hour(timeHHmm)
  }

  fun isReminderEnabled(context: Context, prayerName: String): Boolean {
    val timeHHmm = getLocalTimeHHmm(context, prayerName)
    val hasTime = !timeHHmm.isNullOrBlank()
    if (!hasTime) {
      return false
    }
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean("$KEY_PREFIX_ENABLED${prayerName.lowercase(Locale.US)}", true)
  }


  fun setLocalTiming(context: Context, prayerName: String, timeHHmm: String?, enabled: Boolean = true) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val key = prayerName.lowercase(Locale.US)
    prefs.edit().apply {
      if (timeHHmm.isNullOrBlank()) {
        remove("$KEY_PREFIX_TIME$key")
        putBoolean("$KEY_PREFIX_ENABLED$key", false)
      } else {
        putString("$KEY_PREFIX_TIME$key", timeHHmm)
        putBoolean("$KEY_PREFIX_ENABLED$key", enabled)
        putLong(KEY_LAST_UPDATED_TIME, System.currentTimeMillis())
      }
      apply()
    }

    // If no timings remain set at all, clear stale notification timestamps
    if (!hasAnyLocalTimingSet(context)) {
      prefs.edit().apply {
        remove(KEY_LAST_UPDATED_TIME)
        remove(KEY_LAST_STALE_NOTIF_TIME)
        apply()
      }
    }

    updateWidgets(context)
  }

  fun setReminderEnabled(context: Context, prayerName: String, enabled: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val key = prayerName.lowercase(Locale.US)
    prefs.edit().putBoolean("$KEY_PREFIX_ENABLED$key", enabled).apply()
    updateWidgets(context)
  }

  fun clearLocalTiming(context: Context, prayerName: String) {
    setLocalTiming(context, prayerName, null, false)
  }

  fun applySyncedLocalTimings(
    context: Context,
    timings: Map<String, String>,
    enabledMap: Map<String, Boolean>,
    lastUpdatedMillis: Long
  ) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().apply {
      var anySet = false
      for (prayer in SUPPORTED_PRAYERS) {
        val key = prayer.lowercase(Locale.US)
        val hhmm = timings[prayer]
        if (!hhmm.isNullOrBlank()) {
          putString("$KEY_PREFIX_TIME$key", hhmm)
          putBoolean("$KEY_PREFIX_ENABLED$key", enabledMap[prayer] ?: true)
          anySet = true
        } else {
          remove("$KEY_PREFIX_TIME$key")
          putBoolean("$KEY_PREFIX_ENABLED$key", false)
        }
      }
      if (anySet) {
        val ts = if (lastUpdatedMillis > 0L) lastUpdatedMillis else System.currentTimeMillis()
        putLong(KEY_LAST_UPDATED_TIME, ts)
      } else {
        remove(KEY_LAST_UPDATED_TIME)
        remove(KEY_LAST_STALE_NOTIF_TIME)
      }
      apply()
    }
    updateWidgets(context)
  }

  fun getAllConfigs(context: Context): List<LocalPrayerConfig> {
    return SUPPORTED_PRAYERS.map { name ->
      val timeHHmm = getLocalTimeHHmm(context, name)
      LocalPrayerConfig(
        prayerName = name,
        timeHHmm = timeHHmm,
        timeFormatted = formatTo12Hour(timeHHmm),
        isEnabled = isReminderEnabled(context, name),
        reminderMinutesBefore = getReminderMinutesBefore(name)
      )
    }
  }

  fun formatTo12Hour(timeHHmm: String?): String? {
    if (timeHHmm.isNullOrBlank()) return null
    return try {
      val parser = SimpleDateFormat("HH:mm", Locale.US)
      val formatter = SimpleDateFormat("hh:mm a", Locale.US)
      val date = parser.parse(timeHHmm) ?: return timeHHmm
      formatter.format(date)
    } catch (e: Exception) {
      timeHHmm
    }
  }

  /**
   * Calculates next reminder trigger time in epoch millis.
   * Subtracts reminderMinutesBefore from the user-defined mosque prayer time.
   * If today's reminder time has already passed, schedules for tomorrow.
   */
  fun calculateNextReminderMillis(timeHHmm: String, reminderMinutesBefore: Int): Long {
    val parts = timeHHmm.split(":")
    val hour = parts[0].toIntOrNull() ?: 12
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

    val now = Calendar.getInstance()
    val reminderCal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      add(Calendar.MINUTE, -reminderMinutesBefore)
    }

    if (reminderCal.timeInMillis <= now.timeInMillis) {
      // Already passed for today, roll over to tomorrow
      reminderCal.add(Calendar.DAY_OF_YEAR, 1)
    }

    return reminderCal.timeInMillis
  }

  fun updateWidgets(context: Context) {
    try {
      LocalPrayerWidgetProvider.updateAllWidgets(context)
    } catch (e: Exception) {
      // Ignore if widget not yet registered or error
    }
  }

  fun requestPinWidget(context: Context): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        val myProvider = ComponentName(context, LocalPrayerWidgetProvider::class.java)
        if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
          val successCallback = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, LocalPrayerWidgetProvider::class.java).apply {
              action = LocalPrayerWidgetProvider.ACTION_UPDATE_LOCAL_WIDGET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
        } else {
          false
        }
      } else {
        false
      }
    } catch (_: Exception) {
      false
    }
  }

  fun hasAnyLocalTimingSet(context: Context): Boolean {
    return SUPPORTED_PRAYERS.any { !getLocalTimeHHmm(context, it).isNullOrBlank() }
  }

  fun getLastUpdatedTime(context: Context): Long {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val time = prefs.getLong(KEY_LAST_UPDATED_TIME, 0L)
    if (time == 0L && hasAnyLocalTimingSet(context)) {
      val now = System.currentTimeMillis()
      prefs.edit().putLong(KEY_LAST_UPDATED_TIME, now).apply()
      return now
    }
    return time
  }

  fun isStaleForMoreThan30Days(context: Context, now: Long = System.currentTimeMillis()): Boolean {
    if (!hasAnyLocalTimingSet(context)) return false
    val lastUpdated = getLastUpdatedTime(context)
    if (lastUpdated <= 0L) return false
    return (now - lastUpdated) >= THIRTY_DAYS_MILLIS
  }

  fun checkAndNotifyStaleTimings(context: Context, now: Long = System.currentTimeMillis()): Boolean {
    if (!isStaleForMoreThan30Days(context, now)) return false
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastNotified = prefs.getLong(KEY_LAST_STALE_NOTIF_TIME, 0L)
    // Only notify once per 30 days
    if (now - lastNotified < THIRTY_DAYS_MILLIS) {
      return false
    }
    com.example.alarm.PrayerNotificationHelper.showStaleLocalPrayerNotification(context)
    prefs.edit().putLong(KEY_LAST_STALE_NOTIF_TIME, now).apply()
    return true
  }
}
