package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerNotificationHelper
import com.example.worker.PrayerSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class PrayerAlarmReceiver : BroadcastReceiver() {
  companion object {
    private const val TAG = "PrayerAlarmReceiver"
    const val ACTION_DISMISS_NOTIFICATION = "com.example.ACTION_DISMISS_NOTIFICATION"
    const val ACTION_STOP_AUDIO = "com.example.ACTION_STOP_AUDIO"
  }

  private fun acquireShortWakeLock(context: Context): PowerManager.WakeLock? {
    return try {
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyOwnPrayer:AlarmReceiverWakeLock")?.apply {
        acquire(15_000L)
      }
    } catch (_: Exception) {
      null
    }
  }

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent == null) return

    val action = intent.action
    Log.d(TAG, "PrayerAlarmReceiver woke up with action: $action")

    // Handle automatic end-of-window notification dismissal
    if (action == PrayerAlarmScheduler.ACTION_AUTO_DISMISS_NOTIFICATION) {
      val token = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_AUTO_DISMISS_TOKEN, 0L)
      val targetId = intent.getIntExtra(
        PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID,
        PrayerNotificationHelper.PRAYER_NOTIFICATION_ID
      )
      Log.d(TAG, "Auto-dismissing notification $targetId at window end (token=$token)")
      PrayerNotificationHelper.handleAutoDismiss(context, token, targetId)
      return
    }

    // Handle user dismissing notification or tapping Stop Audio
    if (action == ACTION_DISMISS_NOTIFICATION) {
      Log.d(TAG, "Notification dismissed by user; stopping alert sound and clearing auto-dismiss")
      PrayerNotificationHelper.handleUserDismissed(context)
      return
    }

    if (action == ACTION_STOP_AUDIO) {
      Log.d(TAG, "Stop audio requested; stopping alert sound")
      com.example.util.AlertSoundManager.stopSound()
      return
    }

    // Deliver queued app update notification when daytime window (8:00 AM - 9:00 PM) opens
    if (action == PrayerAlarmScheduler.ACTION_DELIVER_QUEUED_UPDATE_ALARM) {
      val wakeLock = acquireShortWakeLock(context)
      try {
        Log.d(TAG, "Queued update notification alarm triggered; checking daytime delivery window")
        com.example.update.AppUpdateManager.deliverPendingUpdateNotificationIfWindowOpen(context)
      } finally {
        try {
          if (wakeLock?.isHeld == true) wakeLock.release()
        } catch (_: Exception) {}
      }
      return
    }

    // Acquire WakeLock immediately for all alarm delivery & rescheduling paths
    val wakeLock = acquireShortWakeLock(context)

    // Handle sunset crescent-watch sync alarm on Ramadan/Eid month boundaries (zero blocking HTTP inside receiver)
    if (action == PrayerAlarmScheduler.ACTION_CRESCENT_SYNC_ALARM) {
      val pendingResult = goAsync()
      try {
        Log.d(TAG, "Crescent-watch sunset alarm triggered: enqueuing moon-sighting sync")
        PrayerSyncManager.enqueueMoonSightingSync(context)
      } finally {
        try {
          if (wakeLock?.isHeld == true) wakeLock.release()
        } catch (_: Exception) {}
        pendingResult.finish()
      }
      return
    }

    // Handle silent daily midnight rollover check (local 12:00:05 AM)
    if (action == PrayerAlarmScheduler.ACTION_DAILY_ROLLOVER_ALARM) {
      Log.d(TAG, "Daily midnight rollover alarm triggered: refreshing Hijri date, widgets, and upcoming alarms")
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val city = PrayerSyncManager.getSelectedCity(context)
          val prevAdj = com.example.util.HijriDateHelper.getAdjustment(context)
          // 1. Always arm alarms and widgets immediately so slow networks can never cause an ANR or missed Fajr/Suhoor/Eid
          PrayerAlarmScheduler.scheduleUpcomingAlarms(context, allowRecentCatchUp = true)
          com.example.util.LocalPrayerManager.checkAndNotifyStaleTimings(context)
          com.example.util.WidgetThemeHelper.updateAllAppWidgets(context)

          // 2. Bounded online moon-sighting check (max 4.5s inside receiver; fall back to WorkManager if network stalls)
          if (com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(context)) {
            val syncedAdj = kotlinx.coroutines.withTimeoutOrNull(4500L) {
              com.example.util.HijriDateHelper.syncAutoAdjustment(
                context = context,
                city = city.name,
                country = city.country,
                force = true,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.timeZoneId
              )
            }
            if (syncedAdj == null) {
              PrayerSyncManager.enqueueMoonSightingSync(context)
            } else if (syncedAdj != prevAdj) {
              PrayerAlarmScheduler.scheduleUpcomingAlarms(context, allowRecentCatchUp = true)
              com.example.util.WidgetThemeHelper.updateAllAppWidgets(context)
            }
          }
        } catch (e: Exception) {
          Log.e(TAG, "Error rescheduling on midnight rollover", e)
        } finally {
          try {
            if (wakeLock?.isHeld == true) wakeLock.release()
          } catch (_: Exception) {}
          pendingResult.finish()
        }
      }
      return
    }

    // Handle daily feature tips discovery notification
    if (action == com.example.util.FeatureNotificationHelper.ACTION_FEATURE_TIP_ALARM) {
      Log.d(TAG, "Daily feature tip alarm triggered; checking if safe to send")
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          if (com.example.util.FeatureNotificationHelper.isNearPrayerTime(context, bufferMinutes = 45)) {
            Log.d(TAG, "Current time is near a prayer time; deferring feature tip to a distinct non-conflicting time")
            PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
          } else {
            com.example.util.FeatureNotificationHelper.checkAndSendDailyFeatureNotification(context)
            PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
          }
        } catch (e: Exception) {
          Log.e(TAG, "Error sending feature tip notification on alarm", e)
        } finally {
          try {
            if (wakeLock?.isHeld == true) wakeLock.release()
          } catch (_: Exception) {}
          pendingResult.finish()
        }
      }
      return
    }

    // Handle local mosque prayer reminder alarm
    if (action == PrayerAlarmScheduler.ACTION_LOCAL_PRAYER_ALARM) {
      val pendingResult = goAsync()
      try {
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Prayer"
        val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
        val reminderMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_LOCAL_REMINDER_MINUTES, 15)
        val notificationId = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID, 600)
        val endTimeExtra = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_END_TIME_MILLIS, -1L)
        val effectiveEndTime = if (endTimeExtra > 0L) {
          endTimeExtra
        } else {
          System.currentTimeMillis() + (reminderMinutes.coerceAtLeast(1) * 60 * 1000L)
        }

        val localDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        PrayerAlarmScheduler.recordNotificationTriggered(context, "LOCAL_$prayerName", "local", localDateStr)

        Log.d(TAG, "Triggering local prayer reminder for $prayerName ($prayerTime, $reminderMinutes min before)")
        PrayerNotificationHelper.showLocalPrayerNotification(
          context = context,
          prayerName = prayerName,
          mosqueTime = prayerTime,
          minutesBefore = reminderMinutes,
          notificationId = notificationId,
          endTimeMillis = effectiveEndTime
        )
      } catch (e: Exception) {
        Log.e(TAG, "Error showing local prayer notification", e)
      }

      CoroutineScope(Dispatchers.IO).launch {
        try {
          PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
        } catch (e: Exception) {
          Log.e(TAG, "Error rescheduling alarms after local prayer notification", e)
        } finally {
          try {
            if (wakeLock?.isHeld == true) wakeLock.release()
          } catch (_: Exception) {}
          pendingResult.finish()
        }
      }
      return
    }

    val pendingResult = goAsync()
    val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Prayer"
    val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
    val notificationId = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID, 100)
    val isForbidden = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_FORBIDDEN, false) || notificationId in 200..299
    val ramadanEvent = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_EVENT)
    val isRamadanAlarm = (action == PrayerAlarmScheduler.ACTION_RAMADAN_ALARM) || !ramadanEvent.isNullOrEmpty()
    val endTimeExtra = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_END_TIME_MILLIS, -1L)
    val endTimeMillis: Long? = if (endTimeExtra > 0L) endTimeExtra else null

    var activeNotifIdForFallback: Int? = null
    try {
      val city = PrayerSyncManager.getSelectedCity(context)
      val cityTz = TimeZone.getTimeZone(city.timeZoneId)
      val cityDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = cityTz
      }.format(Date())

      if (isRamadanAlarm) {
        val effectiveEvent = if (!ramadanEvent.isNullOrEmpty()) ramadanEvent else prayerName
        PrayerAlarmScheduler.recordNotificationTriggered(context, effectiveEvent, city.name, cityDateStr)
        if (effectiveEvent == PrayerAlarmScheduler.EVENT_EID_MUBARAK || effectiveEvent == "EID_MUBARAK") {
          PrayerNotificationHelper.showEidMubarakNotification(context)
          val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
          val hijriDate = com.example.util.HijriDateHelper.getHijriDate(Date(), adjustment)
          context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE)
            .edit()
            .putInt("key_eid_mubarak_notified_year", hijriDate.year)
            .apply()
        } else if (effectiveEvent == PrayerAlarmScheduler.EVENT_EID_AL_ADHA || effectiveEvent == "EID_AL_ADHA") {
          PrayerNotificationHelper.showEidAlAdhaNotification(context)
          val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
          val hijriDate = com.example.util.HijriDateHelper.getHijriDate(Date(), adjustment)
          context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE)
            .edit()
            .putInt("key_eid_al_adha_notified_year", hijriDate.year)
            .apply()
        } else {
          activeNotifIdForFallback = PrayerNotificationHelper.RAMADAN_NOTIFICATION_ID
          PrayerNotificationHelper.showRamadanNotification(
            context = context,
            eventType = effectiveEvent,
            timeFormatted = prayerTime,
            notificationId = notificationId,
            endTimeMillis = endTimeMillis
          )
        }
      } else if (isForbidden) {
        context.getSharedPreferences("forbidden_prefs", Context.MODE_PRIVATE)
          .edit()
          .putBoolean("last_notified_${prayerName}_$cityDateStr", true)
          .apply()
        PrayerAlarmScheduler.recordNotificationTriggered(context, prayerName, city.name, cityDateStr)

        activeNotifIdForFallback = PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID
        PrayerNotificationHelper.showForbiddenTimeNotification(
          context = context,
          forbiddenName = prayerName,
          intervalFormatted = prayerTime,
          notificationId = notificationId,
          endTimeMillis = endTimeMillis
        )
      } else {
        PrayerAlarmScheduler.recordNotificationTriggered(context, prayerName, city.name, cityDateStr)
        if (action != PrayerAlarmScheduler.ACTION_TEST_ALARM) {
          activeNotifIdForFallback = PrayerNotificationHelper.PRAYER_NOTIFICATION_ID
        }
        // Show high-priority prayer notification immediately
        PrayerNotificationHelper.showPrayerNotification(
          context = context,
          prayerName = prayerName,
          prayerTime = prayerTime,
          notificationId = notificationId,
          endTimeMillis = endTimeMillis
        )
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error showing prayer notification", e)
    }

    // Reschedule upcoming alarms fast (<100ms) under WakeLock, and offload any network check to WorkManager
    CoroutineScope(Dispatchers.IO).launch {
      try {
        if (endTimeMillis == null && activeNotifIdForFallback != null) {
          val resolvedEndMillis = PrayerAlarmScheduler.resolveEndTimeMillisFallback(
            context = context,
            prayerName = prayerName,
            isForbidden = isForbidden,
            ramadanEvent = ramadanEvent,
            isLocalPrayer = false,
            reminderMinutes = 0
          )
          if (resolvedEndMillis != null) {
            PrayerNotificationHelper.attachAutoDismissToActiveNotification(
              context = context,
              targetNotificationId = activeNotifIdForFallback,
              endTimeMillis = resolvedEndMillis
            )
          }
        }

        PrayerAlarmScheduler.scheduleUpcomingAlarms(context)

        // Never run slow HTTP requests synchronously inside BroadcastReceiver.goAsync()
        if (!PrayerSyncManager.hasPerformedDailyCheckToday(context)) {
          Log.d(TAG, "Daily check has not run today; scheduling non-blocking WorkManager fallback sync")
          PrayerSyncManager.enqueueDailyFallbackSync(context)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error in background alarm notification task", e)
      } finally {
        try {
          if (wakeLock?.isHeld == true) wakeLock.release()
        } catch (_: Exception) {}
        pendingResult.finish()
      }
    }
  }
}
