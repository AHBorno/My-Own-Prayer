package com.example.cloud

import android.content.Context
import android.util.Log
import com.example.alarm.PrayerAlarmScheduler
import com.example.util.DataSaverManager
import com.example.util.WidgetThemeHelper
import com.example.worker.CloudSyncCompletionWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Coordinates foreground and background cloud sync operations under a single process-wide lock.
 * Ensures in-flight cloud uploads/restores are never lost when the UI is closed, and puts Firestore
 * to sleep immediately once background completion finishes.
 */
object CloudSyncCoordinator {
  private const val TAG = "CloudSyncCoordinator"

  val syncMutex = Mutex()
  val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  @Volatile
  var isAppInForeground: Boolean = false
    private set

  fun setAppInForeground(foreground: Boolean) {
    isAppInForeground = foreground
  }

  /**
   * Executes any queued or interrupted cloud restore/upload work safely under [syncMutex].
   * Returns `true` when all pending cloud sync work is resolved, or `false` if deferred by network/Data Saver.
   */
  suspend fun executePendingCloudSync(context: Context): Boolean {
    val appContext = context.applicationContext
    return withContext(Dispatchers.IO + NonCancellable) {
      syncMutex.withLock {
        val repo = CloudPreferencesRepository(appContext)
        val user = GoogleAuthManager.getCurrentUser()
        if (user == null) {
          repo.clearPendingCloudRestore()
          return@withLock true
        }
        val expectedUid = repo.getPendingCloudUid()
        if (!expectedUid.isNullOrBlank() && expectedUid != user.uid) {
          repo.clearPendingCloudUpload()
          repo.clearPendingCloudRestore()
          return@withLock true
        }
        if (!repo.hasPendingCloudSyncWork()) {
          return@withLock true
        }
        if (DataSaverManager.isBlockedByDataSaver(appContext)) {
          repo.syncFirestoreNetworkWithDataSaver()
          return@withLock false
        }

        repo.syncFirestoreNetworkWithDataSaver()

        if (repo.hasPendingCloudRestore()) {
          when (val fetchResult = repo.fetchCloudBackup(user.uid)) {
            is CloudFetchResult.Found -> {
              repo.applyCloudBackupLocally(fetchResult.snapshot)
              WidgetThemeHelper.updateAllAppWidgets(appContext)
              try {
                PrayerAlarmScheduler.scheduleUpcomingAlarms(appContext)
              } catch (e: CancellationException) {
                throw e
              } catch (e: Exception) {
                Log.w(TAG, "Alarm reschedule after background cloud restore warning: ${e.message}")
              }
            }
            is CloudFetchResult.NotFound -> {
              repo.clearPendingCloudRestore()
            }
            is CloudFetchResult.Error -> {
              return@withLock false
            }
          }
        }

        if (repo.hasPendingCloudUpload()) {
          val pushResult = repo.pushLocalPreferences(
            uid = user.uid,
            email = user.email,
            displayName = user.displayName,
            bumpOverwriteEpoch = repo.getPendingUploadBumpOverwriteEpoch(),
            minBaseEpoch = repo.getPendingUploadMinBaseEpoch()
          )
          if (pushResult is CloudPushResult.Error) {
            return@withLock false
          }
        }

        !repo.hasPendingCloudSyncWork()
      }
    }
  }

  /**
   * Called when the UI closes or loses foreground visibility while a cloud sync may be running or pending.
   * Launches an in-process NonCancellable completion pass AND schedules WorkManager as a process-kill
   * safety net so the sync always finishes before Firestore goes back to sleep.
   */
  fun scheduleBackgroundCompletionOnClose(
    context: Context,
    syncActiveInUi: Boolean
  ) {
    val appContext = context.applicationContext
    val repo = CloudPreferencesRepository(appContext)
    val user = GoogleAuthManager.getCurrentUser()
    if (user == null || (!syncActiveInUi && !repo.hasPendingCloudSyncWork())) {
      CloudSyncCompletionWorker.cancel(appContext)
      putFirestoreToSleepIfBackgrounded(appContext)
      return
    }

    // Schedule WorkManager one-shot job in case the OS terminates the process right after swipe-close
    CloudSyncCompletionWorker.enqueue(
      context = appContext,
      requireUnmetered = DataSaverManager.isBlockedByDataSaver(appContext)
    )

    // If the process remains alive for a moment after closing the screen, complete immediately and sleep
    backgroundScope.launch {
      try {
        val done = executePendingCloudSync(appContext)
        if (done) {
          CloudSyncCompletionWorker.cancel(appContext)
          putFirestoreToSleepIfBackgrounded(appContext)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Background close sync attempt deferred to WorkManager: ${e.message}")
      }
    }
  }

  /**
   * Puts Firestore's network stream to sleep if the UI is not currently foregrounded and no sync is pending.
   */
  fun putFirestoreToSleepIfBackgrounded(context: Context) {
    val appContext = context.applicationContext
    if (!isAppInForeground) {
      CloudPreferencesRepository(appContext).putFirestoreToSleep()
    }
  }
}
