package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.cloud.CloudPreferencesRepository
import com.example.cloud.CloudSyncCoordinator
import com.example.util.DataSaverManager
import kotlinx.coroutines.CancellationException

/**
 * One-shot background worker that completes any pending or interrupted Firestore cloud backup sync
 * when the user closes the app mid-sync, then puts Firestore to sleep with zero lingering background work.
 */
class CloudSyncCompletionWorker(
  private val context: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

  companion object {
    private const val TAG = "CloudSyncWorker"
    const val WORK_NAME = "cloud_sync_completion_one_shot"
    private const val MAX_RETRY_ATTEMPTS = 3

    fun requiredNetworkType(context: Context, forceUnmetered: Boolean = false): NetworkType {
      return if (forceUnmetered || DataSaverManager.isBlockedByDataSaver(context)) {
        NetworkType.UNMETERED
      } else {
        NetworkType.CONNECTED
      }
    }

    fun enqueue(context: Context, requireUnmetered: Boolean = false) {
      try {
        val appContext = context.applicationContext
        val networkType = requiredNetworkType(appContext, requireUnmetered)
        val constraints = Constraints.Builder()
          .setRequiredNetworkType(networkType)
          .build()

        val request = OneTimeWorkRequestBuilder<CloudSyncCompletionWorker>()
          .setConstraints(constraints)
          .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
          WORK_NAME,
          ExistingWorkPolicy.REPLACE,
          request
        )
        Log.d(TAG, "Scheduled one-shot cloud sync completion worker (network=$networkType)")
      } catch (e: Exception) {
        Log.w(TAG, "Unable to enqueue cloud sync completion worker: ${e.message}")
      }
    }

    fun cancel(context: Context) {
      try {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
      } catch (_: Exception) {}
    }
  }

  override suspend fun doWork(): Result {
    if (isStopped) return Result.success()
    val repo = CloudPreferencesRepository(context)
    if (!repo.hasPendingCloudSyncWork()) {
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(context)
      return Result.success()
    }

    if (DataSaverManager.isBlockedByDataSaver(context)) {
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(context)
      enqueue(context, requireUnmetered = true)
      return Result.success()
    }

    return try {
      val completed = CloudSyncCoordinator.executePendingCloudSync(context)
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(context)
      if (completed) {
        Log.d(TAG, "Cloud sync completed in background; app returning to sleep.")
        Result.success()
      } else if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
        Result.retry()
      } else {
        Log.w(TAG, "Cloud sync worker deferred remaining pending edits until next launch/connection.")
        Result.success()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Cloud sync completion worker error: ${e.message}")
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(context)
      if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
    }
  }
}
