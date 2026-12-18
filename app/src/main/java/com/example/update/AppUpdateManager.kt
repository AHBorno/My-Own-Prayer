package com.example.update

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.DataSaverManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
  val hasUpdate: Boolean,
  val latestVersionName: String,
  val currentVersionName: String,
  val releaseNotes: String,
  val apkDownloadUrl: String?,
  val htmlUrl: String,
  val apkFileName: String?,
  val errorMessage: String? = null
)

object AppUpdateManager {
  private const val TAG = "AppUpdateManager"
  private const val GITHUB_OWNER = "AHBorno"
  private const val GITHUB_REPO = "My-Own-Prayer"
  private const val LATEST_RELEASE_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
  private const val ALL_RELEASES_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"

  const val UPDATE_CHANNEL_ID = "app_updates_channel"
  private const val UPDATE_NOTIFICATION_ID = 9001

  private const val PREFS_NAME = "app_update_prefs"
  private const val KEY_PENDING_DOWNLOAD_ID = "pending_update_download_id"
  private const val KEY_PENDING_APK_PATH = "pending_update_apk_path"

  // Nightly auto-check & daytime notification queue keys
  private const val KEY_LAST_AUTO_UPDATE_CHECK_MILLIS = "key_last_auto_update_check_millis"
  private const val KEY_LAST_NOTIFIED_VERSION = "key_last_notified_version"
  private const val KEY_PENDING_NOTIF_VERSION = "key_pending_notif_version"
  private const val KEY_PENDING_NOTIF_NOTES = "key_pending_notif_notes"
  private const val KEY_PENDING_NOTIF_APK_URL = "key_pending_notif_apk_url"
  private const val KEY_PENDING_NOTIF_HTML_URL = "key_pending_notif_html_url"
  private const val KEY_PENDING_NOTIF_APK_NAME = "key_pending_notif_apk_name"
  private const val KEY_CACHED_VERSION = "key_cached_update_version"
  private const val KEY_CACHED_NOTES = "key_cached_update_notes"
  private const val KEY_CACHED_APK_URL = "key_cached_update_apk_url"
  private const val KEY_CACHED_HTML_URL = "key_cached_update_html_url"
  private const val KEY_CACHED_APK_NAME = "key_cached_update_apk_name"

  const val AUTO_CHECK_COOLDOWN_MILLIS = 20L * 3600L * 1000L

  private val httpClient by lazy {
    com.example.data.remote.PrayerApiService.sharedOkHttpClient
  }

  fun getStoredGitHubToken(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString("key_github_token", "") ?: ""
  }

  fun setStoredGitHubToken(context: Context, token: String) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString("key_github_token", token.trim()).apply()
  }

  /**
   * Automatic GitHub APK update checks run strictly at night: 8:00 PM to 5:00 AM.
   */
  fun isNighttimeAutoCheckWindow(
    hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  ): Boolean {
    return hourOfDay >= 20 || hourOfDay < 5
  }

  /**
   * Update notifications are delivered only during waking hours: 8:00 AM to 9:00 PM
   * (so 8:00 PM - 9:00 PM fires immediately; 9:00 PM - 5:00 AM is queued until 8:00 AM).
   */
  fun isDaytimeNotificationWindow(
    hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  ): Boolean {
    return hourOfDay in 8..20
  }

  fun canRunAutoUpdateCheck(lastCheckMillis: Long, nowMillis: Long): Boolean {
    if (lastCheckMillis <= 0L) return true
    val elapsed = nowMillis - lastCheckMillis
    return elapsed < 0L || elapsed >= AUTO_CHECK_COOLDOWN_MILLIS
  }

  fun canRunAutoUpdateCheckNow(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastCheck = prefs.getLong(KEY_LAST_AUTO_UPDATE_CHECK_MILLIS, 0L)
    return canRunAutoUpdateCheck(lastCheck, nowMillis)
  }

  fun recordAutoUpdateCheckAttempt(context: Context, nowMillis: Long = System.currentTimeMillis()) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putLong(KEY_LAST_AUTO_UPDATE_CHECK_MILLIS, nowMillis).apply()
  }

  fun computeNextDaytimeNotificationMillis(nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 8)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  fun computeInitialNightlyWorkerDelayMillis(
    nowMillis: Long = System.currentTimeMillis(),
    lastCheckMillis: Long = 0L
  ): Long {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val hour = nowCal.get(Calendar.HOUR_OF_DAY)
    if (isNighttimeAutoCheckWindow(hour) && canRunAutoUpdateCheck(lastCheckMillis, nowMillis)) {
      // Delay briefly so opening/installing inside the night window never fires GitHub on startup
      return TimeUnit.MINUTES.toMillis(15)
    }
    val nextNightCal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 5)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis || !canRunAutoUpdateCheck(lastCheckMillis, timeInMillis)) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return (nextNightCal.timeInMillis - nowMillis).coerceAtLeast(TimeUnit.MINUTES.toMillis(15))
  }

  fun cacheUpdateInfo(context: Context, updateInfo: AppUpdateInfo) {
    if (!updateInfo.hasUpdate) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putString(KEY_CACHED_VERSION, updateInfo.latestVersionName)
      .putString(KEY_CACHED_NOTES, updateInfo.releaseNotes)
      .putString(KEY_CACHED_APK_URL, updateInfo.apkDownloadUrl ?: "")
      .putString(KEY_CACHED_HTML_URL, updateInfo.htmlUrl)
      .putString(KEY_CACHED_APK_NAME, updateInfo.apkFileName ?: "")
      .apply()
  }

  fun getCachedOrPendingUpdateInfo(context: Context): AppUpdateInfo? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val currentVersion = BuildConfig.VERSION_NAME
    val pendingVersion = prefs.getString(KEY_PENDING_NOTIF_VERSION, null)?.takeIf { it.isNotBlank() }
    val version = pendingVersion ?: prefs.getString(KEY_CACHED_VERSION, null)?.takeIf { it.isNotBlank() } ?: return null
    if (!isVersionNewer(version, currentVersion)) return null

    val isPending = pendingVersion == version
    val notes = prefs.getString(if (isPending) KEY_PENDING_NOTIF_NOTES else KEY_CACHED_NOTES, "") ?: ""
    val apkUrl = prefs.getString(if (isPending) KEY_PENDING_NOTIF_APK_URL else KEY_CACHED_APK_URL, "")?.takeIf { it.isNotBlank() }
    val htmlUrl = prefs.getString(if (isPending) KEY_PENDING_NOTIF_HTML_URL else KEY_CACHED_HTML_URL, null)
      ?.takeIf { it.isNotBlank() }
      ?: "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
    val apkName = prefs.getString(if (isPending) KEY_PENDING_NOTIF_APK_NAME else KEY_CACHED_APK_NAME, "")?.takeIf { it.isNotBlank() }

    return AppUpdateInfo(
      hasUpdate = true,
      latestVersionName = version,
      currentVersionName = currentVersion,
      releaseNotes = notes,
      apkDownloadUrl = apkUrl,
      htmlUrl = htmlUrl,
      apkFileName = apkName,
      errorMessage = null
    )
  }

  fun clearPendingUpdateNotification(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .remove(KEY_PENDING_NOTIF_VERSION)
      .remove(KEY_PENDING_NOTIF_NOTES)
      .remove(KEY_PENDING_NOTIF_APK_URL)
      .remove(KEY_PENDING_NOTIF_HTML_URL)
      .remove(KEY_PENDING_NOTIF_APK_NAME)
      .apply()
  }

  fun hasPendingUpdateNotification(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return !prefs.getString(KEY_PENDING_NOTIF_VERSION, null).isNullOrBlank()
  }

  /**
   * Handles an update discovered during the nightly automatic check:
   * - If currently inside 8:00 AM - 9:00 PM (which includes 8:00 PM - 9:00 PM), sends notification immediately.
   * - If outside (9:00 PM - 5:00 AM sleeping hours), queues it locally and schedules an 8:00 AM alarm.
   */
  fun handleNightlyUpdateFound(
    context: Context,
    updateInfo: AppUpdateInfo,
    nowMillis: Long = System.currentTimeMillis()
  ) {
    if (!updateInfo.hasUpdate) return
    cacheUpdateInfo(context, updateInfo)
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastNotified = prefs.getString(KEY_LAST_NOTIFIED_VERSION, null)
    if (lastNotified == updateInfo.latestVersionName) {
      clearPendingUpdateNotification(context)
      return
    }

    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    if (isDaytimeNotificationWindow(hour)) {
      showUpdateNotification(context, updateInfo)
      prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, updateInfo.latestVersionName).apply()
      clearPendingUpdateNotification(context)
    } else {
      prefs.edit()
        .putString(KEY_PENDING_NOTIF_VERSION, updateInfo.latestVersionName)
        .putString(KEY_PENDING_NOTIF_NOTES, updateInfo.releaseNotes)
        .putString(KEY_PENDING_NOTIF_APK_URL, updateInfo.apkDownloadUrl ?: "")
        .putString(KEY_PENDING_NOTIF_HTML_URL, updateInfo.htmlUrl)
        .putString(KEY_PENDING_NOTIF_APK_NAME, updateInfo.apkFileName ?: "")
        .apply()
      val nextDaytimeMillis = computeNextDaytimeNotificationMillis(nowMillis)
      com.example.alarm.PrayerAlarmScheduler.scheduleQueuedUpdateNotificationAlarm(context, nextDaytimeMillis)
    }
  }

  fun deliverPendingUpdateNotificationIfWindowOpen(
    context: Context,
    nowMillis: Long = System.currentTimeMillis()
  ): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val pendingVersion = prefs.getString(KEY_PENDING_NOTIF_VERSION, null)?.takeIf { it.isNotBlank() } ?: return false
    if (!isVersionNewer(pendingVersion, BuildConfig.VERSION_NAME)) {
      clearPendingUpdateNotification(context)
      return false
    }

    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    if (!isDaytimeNotificationWindow(hour)) {
      com.example.alarm.PrayerAlarmScheduler.scheduleQueuedUpdateNotificationAlarm(
        context,
        computeNextDaytimeNotificationMillis(nowMillis)
      )
      return false
    }

    val pendingInfo = AppUpdateInfo(
      hasUpdate = true,
      latestVersionName = pendingVersion,
      currentVersionName = BuildConfig.VERSION_NAME,
      releaseNotes = prefs.getString(KEY_PENDING_NOTIF_NOTES, "") ?: "",
      apkDownloadUrl = prefs.getString(KEY_PENDING_NOTIF_APK_URL, "")?.takeIf { it.isNotBlank() },
      htmlUrl = prefs.getString(KEY_PENDING_NOTIF_HTML_URL, null)?.takeIf { it.isNotBlank() }
        ?: "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases",
      apkFileName = prefs.getString(KEY_PENDING_NOTIF_APK_NAME, "")?.takeIf { it.isNotBlank() },
      errorMessage = null
    )
    cacheUpdateInfo(context, pendingInfo)
    val lastNotified = prefs.getString(KEY_LAST_NOTIFIED_VERSION, null)
    if (lastNotified != pendingVersion) {
      showUpdateNotification(context, pendingInfo)
      prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, pendingVersion).apply()
    }
    clearPendingUpdateNotification(context)
    return true
  }

  /**
   * Helper to check if a version string indicates a Beta / Pre-release version
   * (e.g., "1.5 Beta", "1.7 Beta", "v1.1-beta", "1.0-rc1", "alpha").
   */
  fun isBetaVersion(version: String?): Boolean {
    if (version.isNullOrBlank()) return false
    val v = version.lowercase().trim()
    return v.contains("beta") || v.contains("alpha") || v.contains("rc") || v.contains("preview") || v.contains("dev")
  }

  /**
   * Extracts integer version components from a version string (e.g. "1.5 Beta" -> [1, 5]).
   */
  fun extractVersionNumbers(versionStr: String): List<Int> {
    return Regex("""\d+""")
      .findAll(versionStr)
      .mapNotNull { it.value.toIntOrNull() }
      .toList()
  }

  private fun isNumericPartsGreater(remoteParts: List<Int>, localParts: List<Int>): Boolean {
    val maxLen = maxOf(remoteParts.size, localParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val l = localParts.getOrElse(i) { 0 }
      if (r > l) return true
      if (r < l) return false
    }
    return false
  }

  /**
   * Extracts a clean version string from GitHub release JSON (tag_name or name).
   */
  fun getCleanVersion(json: JSONObject): String {
    val rawTag = json.optString("tag_name", "").trim()
    val cleanTag = rawTag.removePrefix("v").removePrefix("V").trim()
    val name = json.optString("name", "").trim().removePrefix("v").removePrefix("V").trim()
    return if (cleanTag.isNotEmpty()) cleanTag else name
  }

  /**
   * Finds the APK asset in a GitHub release.
   */
  fun findApkAsset(json: JSONObject): Pair<String?, String?> {
    val assets = json.optJSONArray("assets") ?: return Pair(null, null)
    for (i in 0 until assets.length()) {
      val asset = assets.getJSONObject(i)
      val name = asset.optString("name", "")
      if (name.endsWith(".apk", ignoreCase = true)) {
        val url = asset.optString("browser_download_url", null)
        return Pair(url, name)
      }
    }
    return Pair(null, null)
  }

  /**
   * Compares remote release version with local installed version.
   * Special Rule:
   * When current installed version is a Beta version (e.g., "1.5 Beta", "1.7 Beta")
   * and the remote release is the official Stable release without "beta" (e.g., "1.0", "1.0.0", "v1.0"):
   * It is ALWAYS treated as the latest update, even though the number 1.0 is smaller than
   * previous beta version numbers (e.g. 1.5 or 1.7).
   */
  fun isVersionNewer(remote: String, local: String): Boolean {
    if (remote.isBlank() || local.isBlank()) return false
    val cleanRemote = remote.trim().removePrefix("v").removePrefix("V").trim()
    val cleanLocal = local.trim().removePrefix("v").removePrefix("V").trim()
    if (cleanRemote.equals(cleanLocal, ignoreCase = true)) return false

    val localIsBeta = isBetaVersion(cleanLocal)
    val remoteIsBeta = isBetaVersion(cleanRemote)

    // User's Core Rule:
    // If local is currently in Beta (e.g., "1.5 Beta", "1.7 Beta") and remote is the official
    // Stable release without "beta" (e.g., "1.0", "1.0.0"):
    // It MUST be checked as the latest update regardless of version number.
    if (localIsBeta && !remoteIsBeta) {
      return true
    }

    // Conversely, if the installed app is already on a Stable release (e.g. "1.0"),
    // older or parallel beta pre-releases must never be prompted as updates.
    if (!localIsBeta && remoteIsBeta) {
      return false
    }

    try {
      val remoteNumbers = extractVersionNumbers(cleanRemote)
      val localNumbers = extractVersionNumbers(cleanLocal)

      return isNumericPartsGreater(remoteNumbers, localNumbers)
    } catch (_: Exception) {
      return !cleanRemote.equals(cleanLocal, ignoreCase = true)
    }
  }

  /**
   * Finds the best release candidate among fetched GitHub releases.
   */
  fun findBestUpdateRelease(releases: List<JSONObject>, currentVersion: String): JSONObject? {
    val localIsBeta = isBetaVersion(currentVersion)

    var bestStableWithApk: JSONObject? = null
    var bestStableNoApk: JSONObject? = null
    var bestBetaWithApk: JSONObject? = null
    var bestBetaNoApk: JSONObject? = null

    for (rel in releases) {
      val version = getCleanVersion(rel)
      if (!isVersionNewer(version, currentVersion)) continue

      val (apkUrl, _) = findApkAsset(rel)
      val hasApk = apkUrl != null
      val relIsBeta = isBetaVersion(version)

      if (!relIsBeta) {
        // Stable release candidate without "beta"
        if (hasApk && bestStableWithApk == null) bestStableWithApk = rel
        if (!hasApk && bestStableNoApk == null) bestStableNoApk = rel
      } else {
        // Beta release candidate
        if (hasApk && bestBetaWithApk == null) bestBetaWithApk = rel
        if (!hasApk && bestBetaNoApk == null) bestBetaNoApk = rel
      }
    }

    return if (localIsBeta) {
      // Prioritize official Stable release over beta updates
      bestStableWithApk ?: bestStableNoApk ?: bestBetaWithApk ?: bestBetaNoApk
    } else {
      bestStableWithApk ?: bestStableNoApk
    }
  }

  /**
   * Checks GitHub releases for a newer version compared to current BuildConfig.VERSION_NAME.
   * Inspects both /releases/latest and /releases to reliably support both Stable and Pre-releases.
   */
  suspend fun checkForUpdates(context: Context): AppUpdateInfo = withContext(Dispatchers.IO) {
    val currentVersion = BuildConfig.VERSION_NAME
    if (DataSaverManager.isBlockedByDataSaver(context)) {
      val msg = DataSaverManager.getUpdateBlockedMessage(context)
      Log.d(TAG, "Skipping APK update check: $msg")
      return@withContext AppUpdateInfo(
        hasUpdate = false,
        latestVersionName = currentVersion,
        currentVersionName = currentVersion,
        releaseNotes = "",
        apkDownloadUrl = null,
        htmlUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases",
        apkFileName = null,
        errorMessage = msg
      )
    }
    try {
      val releasesList = mutableListOf<JSONObject>()
      var httpCode = 0

      val token = getStoredGitHubToken(context)
      val authHeader = if (token.isNotBlank()) "token $token" else null

      val allReleasesBuilder = Request.Builder()
        .url(ALL_RELEASES_URL)
        .header("Accept", "application/vnd.github.v3+json")
        .header("User-Agent", "My-Own-Prayer-App")
      if (authHeader != null) allReleasesBuilder.header("Authorization", authHeader)
      val allReleasesRequest = allReleasesBuilder.build()

      try {
        httpClient.newCall(allReleasesRequest).execute().use { allReleasesResp ->
          httpCode = allReleasesResp.code
          if (allReleasesResp.isSuccessful) {
            val body = allReleasesResp.body?.string().orEmpty()
            if (body.startsWith("[")) {
              val jsonArray = org.json.JSONArray(body)
              for (i in 0 until jsonArray.length()) {
                releasesList.add(jsonArray.getJSONObject(i))
              }
            }
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "Failed fetching all releases: ${e.message}")
      }

      // Also query /releases/latest for the official latest stable release
      if (httpCode != 404) {
        val latestBuilder = Request.Builder()
          .url(LATEST_RELEASE_URL)
          .header("Accept", "application/vnd.github.v3+json")
          .header("User-Agent", "My-Own-Prayer-App")
        if (authHeader != null) latestBuilder.header("Authorization", authHeader)
        val latestRequest = latestBuilder.build()
        try {
          httpClient.newCall(latestRequest).execute().use { latestResp ->
            if (latestResp.isSuccessful) {
              val body = latestResp.body?.string().orEmpty()
              if (body.startsWith("{")) {
                val latestJson = JSONObject(body)
                val latestId = latestJson.optLong("id", -1L)
                if (latestId != -1L && releasesList.none { it.optLong("id", -2L) == latestId }) {
                  releasesList.add(0, latestJson)
                }
              }
            }
          }
        } catch (e: Exception) {
          Log.w(TAG, "Failed fetching latest release: ${e.message}")
        }
      }

      if (releasesList.isEmpty()) {
        val msg = when (httpCode) {
          404 -> "Repository is private or URL incorrect (HTTP 404)."
          403 -> "GitHub API rate limit exceeded (HTTP 403). Try again in a few minutes."
          0 -> "Could not connect to GitHub."
          else -> "GitHub returned HTTP $httpCode."
        }
        Log.w(TAG, msg)
        return@withContext AppUpdateInfo(
          hasUpdate = false,
          latestVersionName = currentVersion,
          currentVersionName = currentVersion,
          releaseNotes = "",
          apkDownloadUrl = null,
          htmlUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases",
          apkFileName = null,
          errorMessage = msg
        )
      }

      // Find the best update release among candidates
      val updateCandidate = findBestUpdateRelease(releasesList, currentVersion)
      val finalJson = updateCandidate ?: releasesList[0]

      val versionStr = getCleanVersion(finalJson)
      val rawTagName = finalJson.optString("tag_name", "").trim()
      val releaseBody = finalJson.optString("body", "A new version of the app is available.")
      val htmlUrl = finalJson.optString("html_url", "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases")

      val (apkUrl, apkName) = findApkAsset(finalJson)
      val hasUpdate = updateCandidate != null

      AppUpdateInfo(
        hasUpdate = hasUpdate,
        latestVersionName = if (versionStr.isNotEmpty()) versionStr else rawTagName,
        currentVersionName = currentVersion,
        releaseNotes = releaseBody,
        apkDownloadUrl = apkUrl,
        htmlUrl = htmlUrl,
        apkFileName = apkName,
        errorMessage = null
      )
    } catch (e: Exception) {
      Log.w(TAG, "Error checking for updates: ${e.message}")
      AppUpdateInfo(
        hasUpdate = false,
        latestVersionName = currentVersion,
        currentVersionName = currentVersion,
        releaseNotes = "",
        apkDownloadUrl = null,
        htmlUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases",
        apkFileName = null,
        errorMessage = "Error: ${e.localizedMessage ?: e.message}"
      )
    }
  }

  fun showUpdateNotification(context: Context, updateInfo: AppUpdateInfo) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        UPDATE_CHANNEL_ID,
        "App Updates",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Notifies when a new version of the app is available on GitHub"
      }
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(channel)
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SHOW_UPDATE_DIALOG", true)
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      UPDATE_NOTIFICATION_ID,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle("🚀 App Update Available: v${updateInfo.latestVersionName}")
      .setContentText("A new version is ready! Tap to download and update.")
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle("🚀 App Update Available: v${updateInfo.latestVersionName}")
          .bigText("Current: v${updateInfo.currentVersionName} ➜ Latest: v${updateInfo.latestVersionName}\n\n${updateInfo.releaseNotes.take(300)}\n\nTap to download and install.")
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    try {
      nm.cancel(com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID)
      nm.notify(UPDATE_NOTIFICATION_ID, notification)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to post notification: ${e.message}")
    }
  }

  /**
   * Starts downloading the new APK file via DownloadManager.
   * Cleans up any previously downloaded leftover APKs before starting.
   */
  fun startApkDownload(context: Context, downloadUrl: String, fileName: String?): Long {
    if (DataSaverManager.isBlockedByDataSaver(context)) {
      Toast.makeText(context, DataSaverManager.getUpdateBlockedMessage(context), Toast.LENGTH_LONG).show()
      return -1L
    }
    // 1. Clean up old leftover APKs first
    cleanUpOldApkFiles(context)

    val actualFileName = fileName?.takeIf { it.isNotBlank() } ?: "My.Own.Prayer.apk"
    val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
    val targetFile = File(downloadDir, actualFileName)

    if (targetFile.exists()) {
      targetFile.delete()
    }

    val token = getStoredGitHubToken(context)
    if (token.isNotBlank()) {
      Toast.makeText(context, "Downloading update from private repo...", Toast.LENGTH_SHORT).show()
      kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
        try {
          val req = Request.Builder()
            .url(downloadUrl)
            .header("Authorization", "token $token")
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "My-Own-Prayer-App")
            .build()

          httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
              resp.body?.byteStream()?.use { input ->
                targetFile.outputStream().use { output ->
                  input.copyTo(output)
                }
              }
              withContext(Dispatchers.Main) {
                if (targetFile.exists() && targetFile.length() > 0) {
                  installApk(context, targetFile)
                } else {
                  Toast.makeText(context, "Downloaded file is empty", Toast.LENGTH_LONG).show()
                }
              }
            } else {
              withContext(Dispatchers.Main) {
                Toast.makeText(context, "Download failed: HTTP ${resp.code}", Toast.LENGTH_LONG).show()
              }
            }
          }
        } catch (e: Exception) {
          withContext(Dispatchers.Main) {
            Toast.makeText(context, "Download error: ${e.message}", Toast.LENGTH_LONG).show()
          }
        }
      }
      return -999L
    }

    val uri = Uri.parse(downloadUrl)
    val dataSaverOn = DataSaverManager.isDataSaverEnabled(context)
    val request = DownloadManager.Request(uri).apply {
      setTitle("My Own Prayer Update")
      setDescription("Downloading $actualFileName...")
      setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
      setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, actualFileName)
      setMimeType("application/vnd.android.package-archive")
      if (dataSaverOn) {
        setAllowedOverMetered(false)
        setAllowedOverRoaming(false)
      }
    }

    val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val downloadId = downloadManager.enqueue(request)

    // Save download tracking in SharedPreferences
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putLong(KEY_PENDING_DOWNLOAD_ID, downloadId)
      .putString(KEY_PENDING_APK_PATH, targetFile.absolutePath)
      .apply()

    Toast.makeText(context, "Downloading update...", Toast.LENGTH_SHORT).show()
    return downloadId
  }

  /**
   * Called when DownloadManager completes a download.
   * Immediately pops the Android system installation dialog.
   */
  fun handleDownloadCompleted(context: Context, downloadId: Long) {
    try {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val savedId = prefs.getLong(KEY_PENDING_DOWNLOAD_ID, -1L)
      val savedPath = prefs.getString(KEY_PENDING_APK_PATH, null)

      val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
      val query = DownloadManager.Query().setFilterById(downloadId)
      val cursor = downloadManager.query(query)

      var apkFile: File? = null

      if (cursor != null && cursor.moveToFirst()) {
        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
        val status = if (statusIdx != -1) cursor.getInt(statusIdx) else -1

        if (status == DownloadManager.STATUS_SUCCESSFUL) {
          val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
          val localUriStr = if (localUriIdx != -1) cursor.getString(localUriIdx) else null
          if (!localUriStr.isNullOrBlank()) {
            val uri = Uri.parse(localUriStr)
            val path = uri.path
            if (!path.isNullOrBlank()) {
              val f = File(path)
              if (f.exists() && f.length() > 0) {
                apkFile = f
              }
            }
          }
        }
        cursor.close()
      }

      if (apkFile == null && !savedPath.isNullOrBlank()) {
        val fallback = File(savedPath)
        if (fallback.exists() && fallback.length() > 0) {
          apkFile = fallback
        }
      }

      if (apkFile == null) {
        // Try searching in downloads directory
        val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val candidate = downloadDir?.listFiles()?.firstOrNull { it.extension.equals("apk", ignoreCase = true) }
        if (candidate != null && candidate.exists() && candidate.length() > 0) {
          apkFile = candidate
        }
      }

      if (apkFile != null && apkFile.exists() && apkFile.length() > 0) {
        Log.d(TAG, "Download finished successfully. Launching package installer for: ${apkFile.absolutePath}")
        installApk(context, apkFile)
      } else {
        Log.w(TAG, "Downloaded APK file not found or empty.")
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error handling download completion", e)
    }
  }

  /**
   * Installs downloaded APK file using FileProvider and opens the installation dialogue.
   */
  fun installApk(context: Context, apkFile: File) {
    try {
      // Android 8.0+ Check for unknown sources installation permission
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (!context.packageManager.canRequestPackageInstalls()) {
          // Save path so we can auto-install upon returning
          val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          prefs.edit().putString(KEY_PENDING_APK_PATH, apkFile.absolutePath).apply()

          Toast.makeText(
            context,
            "Please allow installing updates for My Own Prayer",
            Toast.LENGTH_LONG
          ).show()

          val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(settingsIntent)
          return
        }
      }

      val apkUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
      )

      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }

      Log.d(TAG, "Opening package installer dialog for ${apkFile.name}...")
      Toast.makeText(
        context,
        "Tip: If Android reports 'conflicts with another version', please uninstall the older app first.",
        Toast.LENGTH_LONG
      ).show()
      context.startActivity(intent)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to launch package installer: ${e.message}", e)
      try {
        Toast.makeText(context, "Error opening installer: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
      } catch (_: Exception) {}
    }
  }

  /**
   * Checks if an install was pending due to permission request and triggers it.
   */
  fun resumePendingInstallIfAny(context: Context) {
    try {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val pendingPath = prefs.getString(KEY_PENDING_APK_PATH, null) ?: return
      val file = File(pendingPath)
      if (file.exists() && file.length() > 0) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
          prefs.edit().remove(KEY_PENDING_APK_PATH).apply()
          installApk(context, file)
        }
      } else {
        prefs.edit().remove(KEY_PENDING_APK_PATH).apply()
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error resuming pending install", e)
    }
  }

  /**
   * Cleans up previously downloaded APK files to free up device space.
   * Matches files such as:
   * - My.Own.Prayer.apk
   * - My.Own.Prayer (1).apk, My.Own.Prayer (2).apk
   * - My-Own-Prayer-update.apk
   * - Any other update APK in the app's download or cache folders.
   */
  fun cleanUpOldApkFiles(context: Context) {
    try {
      val directories = listOfNotNull(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
        context.getExternalFilesDir(null),
        context.filesDir,
        context.cacheDir,
        context.externalCacheDir
      )

      // Regex matching standard downloaded APK naming schemes
      val apkPattern = Regex("(?i).*(my[._\\-\\s]*own[._\\-\\s]*prayer|update|app).*\\.apk$")

      var deletedCount = 0
      var freedBytes = 0L

      for (dir in directories) {
        if (!dir.exists() || !dir.isDirectory) continue

        val files = dir.listFiles() ?: continue
        for (file in files) {
          if (file.isFile && (file.extension.equals("apk", ignoreCase = true) || apkPattern.matches(file.name))) {
            val length = file.length()
            val name = file.name
            if (file.delete()) {
              deletedCount++
              freedBytes += length
              Log.d(TAG, "Cleaned up old downloaded APK: $name (${length / 1024} KB freed)")
            }
          }
        }
      }

      // Also clean public Downloads if accessible and created by our package
      try {
        val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (publicDownloads != null && publicDownloads.exists()) {
          val publicFiles = publicDownloads.listFiles()
          if (publicFiles != null) {
            for (file in publicFiles) {
              if (file.isFile && apkPattern.matches(file.name)) {
                val length = file.length()
                val name = file.name
                if (file.delete()) {
                  deletedCount++
                  freedBytes += length
                  Log.d(TAG, "Cleaned up public downloaded APK: $name")
                }
              }
            }
          }
        }
      } catch (_: Exception) {
        // Handled gracefully on scoped-storage Android versions
      }

      if (deletedCount > 0) {
        val mb = "%.2f".format(freedBytes / (1024.0 * 1024.0))
        Log.i(TAG, "Total old APKs cleaned up: $deletedCount files ($mb MB freed)")
      }

      // Clear pending download IDs from preferences
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit().remove(KEY_PENDING_DOWNLOAD_ID).apply()
    } catch (e: Exception) {
      Log.e(TAG, "Error cleaning up old APK files", e)
    }
  }
}
