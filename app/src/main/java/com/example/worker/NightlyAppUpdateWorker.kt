package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.update.AppUpdateManager

/**
 * Runs once per day via WorkManager during the nighttime check window (8:00 PM - 5:00 AM).
 * Respects GitHub API rate limits by skipping duplicate runs within 20 hours and queues
 * update notifications found during sleeping hours (9:00 PM - 5:00 AM) until 8:00 AM.
 */
class NightlyAppUpdateWorker(
  private val context: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

  companion object {
    private const val TAG = "NightlyAppUpdateWorker"
    const val WORK_NAME_NIGHTLY_UPDATE = "nightly_app_update_check"
  }

  override suspend fun doWork(): Result {
    if (!AppUpdateManager.isNighttimeAutoCheckWindow()) {
      Log.d(TAG, "Skipping automatic update check: outside 8:00 PM - 5:00 AM window")
      return Result.success()
    }

    if (!AppUpdateManager.canRunAutoUpdateCheckNow(context)) {
      Log.d(TAG, "Skipping automatic update check: cooldown (<20h since last attempt) active")
      return Result.success()
    }

    if (!com.example.util.DataSaverManager.isInternetAllowed(context)) {
      Log.d(TAG, "Skipping automatic update check: Data Saver blocks current connection")
      return Result.success()
    }

    return try {
      AppUpdateManager.recordAutoUpdateCheckAttempt(context)
      val updateInfo = AppUpdateManager.checkForUpdates(context)
      if (updateInfo.hasUpdate) {
        Log.d(TAG, "Nightly update check found release v${updateInfo.latestVersionName}")
        AppUpdateManager.handleNightlyUpdateFound(context, updateInfo)
      } else {
        Log.d(TAG, "Nightly update check completed: app up to date (${updateInfo.currentVersionName})")
      }
      Result.success()
    } catch (e: Exception) {
      Log.w(TAG, "Nightly update check failed: ${e.message}")
      Result.success()
    }
  }
}
