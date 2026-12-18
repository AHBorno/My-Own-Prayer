package com.example.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.example.alarm.PrayerAlarmScheduler
import com.example.worker.PrayerSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
  companion object {
    private const val TAG = "BootCompletedReceiver"
    private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    private const val ACTION_HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"
  }

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    Log.d(TAG, "BootCompletedReceiver triggered on action: $action")

    if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
      val settingsPrefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
      if (!settingsPrefs.contains("key_has_completed_first_launch_setup")) {
        settingsPrefs.edit()
          .putBoolean("key_has_completed_first_launch_setup", true)
          .apply()
      }
    }

    val isExactAlarmPermChanged = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
      action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

    if (action == Intent.ACTION_BOOT_COMPLETED ||
        action == ACTION_QUICKBOOT_POWERON ||
        action == ACTION_HTC_QUICKBOOT ||
        action == Intent.ACTION_MY_PACKAGE_REPLACED ||
        action == Intent.ACTION_TIME_CHANGED ||
        action == Intent.ACTION_TIMEZONE_CHANGED ||
        isExactAlarmPermChanged) {

      // Ensure periodic WorkManager task, nightly update check, and internet-connected sync are active
      PrayerSyncManager.scheduleIdleDailySync(context)
      PrayerSyncManager.scheduleNightlyAppUpdateCheck(context)
      PrayerSyncManager.scheduleInternetSyncWorker(context)

      val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      val wakeLock = try {
        powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyOwnPrayer:BootRescheduleWakeLock")?.apply {
          acquire(15_000L)
        }
      } catch (_: Exception) {
        null
      }

      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          PrayerAlarmScheduler.scheduleUpcomingAlarms(context, allowRecentCatchUp = true)
          if (com.example.update.AppUpdateManager.hasPendingUpdateNotification(context)) {
            com.example.update.AppUpdateManager.deliverPendingUpdateNotificationIfWindowOpen(context)
          }
          com.example.util.WidgetThemeHelper.updateAllAppWidgets(context)
          Log.d(TAG, "Rescheduled upcoming prayer alarms after system event: $action")
        } catch (e: Exception) {
          Log.e(TAG, "Failed to reschedule on $action", e)
        } finally {
          try {
            if (wakeLock?.isHeld == true) wakeLock.release()
          } catch (_: Exception) {}
          pendingResult.finish()
        }
      }
    }
  }
}
