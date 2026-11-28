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

    // Handle dismissing notification or stopping audio
    if (action == ACTION_DISMISS_NOTIFICATION || action == ACTION_STOP_AUDIO) {
      Log.d(TAG, "Notification dismissed or stop audio requested; stopping alert sound")
      com.example.util.AlertSoundManager.stopSound()
      return
    }

    // Handle silent daily midnight rollover check (00:01 AM)
    if (action == PrayerAlarmScheduler.ACTION_DAILY_ROLLOVER_ALARM) {
      Log.d(TAG, "Daily midnight rollover alarm triggered: rescheduling upcoming alarms for new day")
      val wakeLock = acquireShortWakeLock(context)
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          PrayerAlarmScheduler.scheduleUpcomingAlarms(context, allowRecentCatchUp = true)
          com.example.util.LocalPrayerManager.checkAndNotifyStaleTimings(context)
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
      val wakeLock = acquireShortWakeLock(context)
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
      val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Prayer"
      val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
      val reminderMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_LOCAL_REMINDER_MINUTES, 15)
      val notificationId = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID, 600)

      val localDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      PrayerAlarmScheduler.recordNotificationTriggered(context, "LOCAL_$prayerName", "local", localDateStr)

      Log.d(TAG, "Triggering local prayer reminder for $prayerName ($prayerTime, $reminderMinutes min before)")
      PrayerNotificationHelper.showLocalPrayerNotification(
        context = context,
        prayerName = prayerName,
        mosqueTime = prayerTime,
        minutesBefore = reminderMinutes,
        notificationId = notificationId
      )

      val wakeLock = acquireShortWakeLock(context)
      val pendingResult = goAsync()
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

    val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Prayer"
    val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
    val notificationId = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID, 100)
    val isForbidden = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_FORBIDDEN, false) || notificationId in 200..299
    val ramadanEvent = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_EVENT)
    val isRamadanAlarm = (action == PrayerAlarmScheduler.ACTION_RAMADAN_ALARM) || !ramadanEvent.isNullOrEmpty()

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
      } else {
        PrayerNotificationHelper.showRamadanNotification(
          context = context,
          eventType = effectiveEvent,
          timeFormatted = prayerTime,
          notificationId = notificationId
        )
      }
    } else if (isForbidden) {
      val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      context.getSharedPreferences("forbidden_prefs", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("last_notified_${prayerName}_$todayStr", true)
        .apply()
      PrayerAlarmScheduler.recordNotificationTriggered(context, prayerName, city.name, cityDateStr)

      PrayerNotificationHelper.showForbiddenTimeNotification(
        context = context,
        forbiddenName = prayerName,
        intervalFormatted = prayerTime,
        notificationId = notificationId
      )
    } else {
      PrayerAlarmScheduler.recordNotificationTriggered(context, prayerName, city.name, cityDateStr)
      // Show high-priority prayer notification immediately
      PrayerNotificationHelper.showPrayerNotification(
        context = context,
        prayerName = prayerName,
        prayerTime = prayerTime,
        notificationId = notificationId
      )
    }

    // Reschedule upcoming alarms fast (<100ms) under a short WakeLock, and offload any network check to WorkManager
    val wakeLock = acquireShortWakeLock(context)
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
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
