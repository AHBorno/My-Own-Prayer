package com.example

import android.app.Application
import android.util.Log
import com.example.alarm.PrayerNotificationHelper
import com.example.util.NetworkConnectivityMonitor
import com.example.worker.PrayerSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerApplication : Application() {
  companion object {
    private const val TAG = "PrayerApplication"
    lateinit var instance: PrayerApplication
      private set
  }

  override fun onCreate() {
    super.onCreate()
    instance = this
    Log.d(TAG, "PrayerApplication initialized")

    // Create high-importance prayer notification channel
    PrayerNotificationHelper.createNotificationChannel(this)
    com.example.util.FeatureNotificationHelper.createNotificationChannel(this)

    // Register WorkManager daily idle sync task and nightly update check
    PrayerSyncManager.scheduleIdleDailySync(this)
    PrayerSyncManager.scheduleNightlyAppUpdateCheck(this)

    // Register WorkManager one-time trigger that executes immediately when internet connects
    PrayerSyncManager.scheduleInternetSyncWorker(this)

    // Monitor internet connectivity in real-time:
    // If device was offline, immediately update prayer timings as soon as internet is detected!
    NetworkConnectivityMonitor.startMonitoring(this) {
      try {
        Log.d(TAG, "Network connection detected! Performing immediate prayer timing update...")
        PrayerSyncManager.syncOnInternetRestored(this@PrayerApplication)
      } catch (e: Exception) {
        Log.e(TAG, "Failed to update prayer timings on internet restored", e)
      }
    }

    // Pre-warm Firestore disk cache immediately on process start (offline-safe, no background socket)
    CoroutineScope(Dispatchers.IO).launch {
      try {
        com.example.cloud.CloudPreferencesRepository(this@PrayerApplication)
          .warmUp(connectNetwork = com.example.cloud.CloudSyncCoordinator.isAppInForeground)
      } catch (e: Exception) {
        Log.d(TAG, "Cloud cache warmup note: ${e.message}")
      }
    }

    // Ensure today's alarms are scheduled immediately from local cache before APK cleanup or HTTP sync
    CoroutineScope(Dispatchers.IO).launch {
      try {
        com.example.alarm.PrayerAlarmScheduler.scheduleUpcomingAlarms(
          context = this@PrayerApplication,
          allowRecentCatchUp = true
        )
      } catch (e: Exception) {
        Log.e(TAG, "Immediate alarm scheduling failed", e)
      }
      try {
        com.example.update.AppUpdateManager.cleanUpOldApkFiles(this@PrayerApplication)
        val city = PrayerSyncManager.getSelectedCity(this@PrayerApplication)
        PrayerSyncManager.syncNow(this@PrayerApplication, city, allowRecentCatchUp = true)
      } catch (e: Exception) {
        Log.e(TAG, "Initial sync failed", e)
      }
    }
  }
}
