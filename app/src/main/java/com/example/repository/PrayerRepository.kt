package com.example.repository

import android.content.Context
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerNotificationHelper
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerEntity
import com.example.data.model.CityLocation
import com.example.worker.PrayerSyncManager
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerRepository(private val context: Context) {
  private val db = PrayerDatabase.getDatabase(context)
  private val prayerDao = db.prayerDao()
  private val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)

  private val KEY_ENABLED_PRAYERS = "key_enabled_prayers"
  private val KEY_ENABLED_FORBIDDEN_TIMES = "key_enabled_forbidden_times"
  private val KEY_HAS_REQUESTED_INITIAL_PERMISSIONS = "key_has_requested_initial_permissions"
  private val KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP = "key_has_completed_first_launch_setup"
  private val KEY_APP_LANGUAGE = "key_app_language"
  private val KEY_APP_THEME = "key_app_theme"
  private val KEY_SUHOOR_NOTIF_ENABLED = "key_suhoor_notif_enabled"
  private val KEY_IFTAR_NOTIF_ENABLED = "key_iftar_notif_enabled"
  private val KEY_PREVIEW_RAMADAN_MODE = "key_preview_ramadan_mode"
  private val KEY_NOTIFICATION_PRIORITY = "key_notification_priority"

  fun hasCompletedFirstLaunchSetup(): Boolean {
    if (prefs.contains(KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP)) {
      return prefs.getBoolean(KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP, false)
    }

    val isUpdatedInstall = isAppUpdatedOverPreviousInstall()
    val appPrefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val hasLegacyManualHijri =
      appPrefs.contains("hijri_manual_adjustment_days") ||
        (appPrefs.contains("hijri_auto_adjustment_enabled") &&
          !appPrefs.getBoolean("hijri_auto_adjustment_enabled", true))

    val hasLegacyUserPrefs =
      prefs.all.isNotEmpty() ||
        hasLegacyManualHijri ||
        context.getSharedPreferences("tasbeeh_prefs", Context.MODE_PRIVATE).all.isNotEmpty() ||
        context.getSharedPreferences("local_prayer_prefs", Context.MODE_PRIVATE).all.isNotEmpty()

    if (isUpdatedInstall || hasLegacyUserPrefs) {
      prefs.edit().putBoolean(KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP, true).apply()
      return true
    }

    // Explicitly persist false on first launch so changing language, theme, or permissions
    // during setup and reopening the app before tapping "Get Started" never skips setup.
    prefs.edit().putBoolean(KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP, false).apply()
    return false
  }

  private fun isAppUpdatedOverPreviousInstall(): Boolean {
    return try {
      val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          context.packageName,
          android.content.pm.PackageManager.PackageInfoFlags.of(0)
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
      }
      (packageInfo.lastUpdateTime - packageInfo.firstInstallTime) >= 1000L
    } catch (_: Exception) {
      false
    }
  }

  fun setFirstLaunchSetupCompleted(completed: Boolean) {
    prefs.edit()
      .putBoolean(KEY_HAS_COMPLETED_FIRST_LAUNCH_SETUP, completed)
      .putBoolean(KEY_HAS_REQUESTED_INITIAL_PERMISSIONS, completed)
      .putInt(KEY_APP_LAUNCH_COUNT, if (completed) 1 else 0)
      .apply()
  }

  fun isDataSaverEnabled(): Boolean {
    return com.example.util.DataSaverManager.isDataSaverEnabled(context)
  }

  fun setDataSaverEnabled(enabled: Boolean) {
    com.example.util.DataSaverManager.setDataSaverEnabled(context, enabled)
  }

  fun isSuhoorNotificationEnabled(): Boolean {
    return prefs.getBoolean(KEY_SUHOOR_NOTIF_ENABLED, true)
  }

  fun setSuhoorNotificationEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SUHOOR_NOTIF_ENABLED, enabled).apply()
  }

  fun isIftarNotificationEnabled(): Boolean {
    return prefs.getBoolean(KEY_IFTAR_NOTIF_ENABLED, true)
  }

  fun setIftarNotificationEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_IFTAR_NOTIF_ENABLED, enabled).apply()
  }

  fun isPreviewRamadanMode(): Boolean {
    return prefs.getBoolean(KEY_PREVIEW_RAMADAN_MODE, false)
  }

  fun setPreviewRamadanMode(preview: Boolean) {
    prefs.edit().putBoolean(KEY_PREVIEW_RAMADAN_MODE, preview).apply()
  }

  fun getAppLanguage(): String {
    return prefs.getString(KEY_APP_LANGUAGE, "en") ?: "en"
  }

  fun setAppLanguage(language: String) {
    prefs.edit().putString(KEY_APP_LANGUAGE, language).apply()
  }

  fun getAppTheme(): String {
    return prefs.getString(KEY_APP_THEME, "system") ?: "system"
  }

  fun setAppTheme(theme: String) {
    prefs.edit().putString(KEY_APP_THEME, theme).apply()
  }

  fun getNotificationPriority(): String {
    return prefs.getString(KEY_NOTIFICATION_PRIORITY, PrayerNotificationHelper.PRIORITY_HIGH)
      ?: PrayerNotificationHelper.PRIORITY_HIGH
  }

  fun setNotificationPriority(priority: String) {
    prefs.edit().putString(KEY_NOTIFICATION_PRIORITY, priority).apply()
    PrayerNotificationHelper.setSavedPriority(context, priority)
  }

  fun hasRequestedInitialPermissions(): Boolean {
    return prefs.getBoolean(KEY_HAS_REQUESTED_INITIAL_PERMISSIONS, false)
  }

  fun setInitialPermissionsRequested(requested: Boolean) {
    prefs.edit().putBoolean(KEY_HAS_REQUESTED_INITIAL_PERMISSIONS, requested).apply()
  }

  private val KEY_SUPPORT_LAST_SHOWN_TIME = "key_support_last_shown_time"
  private val KEY_SUPPORT_SNOOZE_UNTIL = "key_support_snooze_until"
  private val KEY_SUPPORT_NEVER_SHOW = "key_support_never_show"
  private val KEY_APP_LAUNCH_COUNT = "key_app_launch_count"

  fun shouldShowSupportPopup(): Boolean {
    if (!hasCompletedFirstLaunchSetup()) return false

    val neverShow = prefs.getBoolean(KEY_SUPPORT_NEVER_SHOW, false)
    if (neverShow) return false

    val snoozeUntil = prefs.getLong(KEY_SUPPORT_SNOOZE_UNTIL, 0L)
    val now = System.currentTimeMillis()
    if (now < snoozeUntil) return false

    val launchCount = prefs.getInt(KEY_APP_LAUNCH_COUNT, 0) + 1
    prefs.edit().putInt(KEY_APP_LAUNCH_COUNT, launchCount).apply()

    val lastShown = prefs.getLong(KEY_SUPPORT_LAST_SHOWN_TIME, 0L)
    val thirtyDaysMs = 30L * 24 * 3600 * 1000L

    return if (lastShown == 0L) {
      launchCount >= 4
    } else {
      (now - lastShown >= thirtyDaysMs)
    }
  }

  fun recordSupportPopupShown() {
    prefs.edit().putLong(KEY_SUPPORT_LAST_SHOWN_TIME, System.currentTimeMillis()).apply()
  }

  fun snoozeSupportPopup() {
    val thirtyDaysMs = 30L * 24 * 3600 * 1000L
    prefs.edit().putLong(KEY_SUPPORT_SNOOZE_UNTIL, System.currentTimeMillis() + thirtyDaysMs).apply()
  }

  fun disableSupportPopupForever() {
    prefs.edit().putBoolean(KEY_SUPPORT_NEVER_SHOW, true).apply()
  }

  fun getTodayPrayerTimes(cityLocation: CityLocation? = null): Flow<PrayerEntity?> {
    val city = cityLocation ?: getSelectedCity()
    val cityTz = java.util.TimeZone.getTimeZone(city.timeZoneId)
    val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = cityTz
    }.format(Date())
    return prayerDao.getPrayerTimesForDate(todayDateStr)
  }

  fun getLatestPrayerTimes(): Flow<PrayerEntity?> {
    val city = getSelectedCity()
    val cityTz = java.util.TimeZone.getTimeZone(city.timeZoneId)
    val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = cityTz
    }.format(Date())
    return prayerDao.getLatestPrayerTimesOnOrBefore(todayDateStr)
  }

  suspend fun syncPrayerTimes(city: CityLocation): PrayerEntity {
    return PrayerSyncManager.syncNow(context, city)
  }

  fun getSelectedCity(): CityLocation {
    return PrayerSyncManager.getSelectedCity(context)
  }

  fun getEnabledPrayers(): Set<String> {
    return prefs.getStringSet(
      KEY_ENABLED_PRAYERS,
      setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    ) ?: setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
  }

  fun setPrayerNotificationEnabled(prayerName: String, enabled: Boolean) {
    val current = getEnabledPrayers().toMutableSet()
    if (enabled) {
      current.add(prayerName)
    } else {
      current.remove(prayerName)
    }
    prefs.edit().putStringSet(KEY_ENABLED_PRAYERS, current).apply()
  }

  fun getEnabledForbiddenTimes(): Set<String> {
    return prefs.getStringSet(
      KEY_ENABLED_FORBIDDEN_TIMES,
      setOf("Sunrise Transition", "Midday Solar Zenith", "Sunset Transition")
    ) ?: setOf("Sunrise Transition", "Midday Solar Zenith", "Sunset Transition")
  }

  fun setForbiddenTimeNotificationEnabled(forbiddenName: String, enabled: Boolean) {
    val current = getEnabledForbiddenTimes().toMutableSet()
    if (enabled) {
      current.add(forbiddenName)
    } else {
      current.remove(forbiddenName)
    }
    prefs.edit().putStringSet(KEY_ENABLED_FORBIDDEN_TIMES, current).apply()
  }

  fun hasExplicitPrayerNotificationPreference(): Boolean {
    return prefs.contains(KEY_ENABLED_PRAYERS)
  }

  fun hasExplicitForbiddenNotificationPreference(): Boolean {
    return prefs.contains(KEY_ENABLED_FORBIDDEN_TIMES)
  }

  fun applySyncedNotificationPreferences(
    enabledPrayers: Set<String>,
    enabledForbiddenTimes: Set<String>
  ) {
    prefs.edit()
      .putStringSet(KEY_ENABLED_PRAYERS, enabledPrayers.toSet())
      .putStringSet(KEY_ENABLED_FORBIDDEN_TIMES, enabledForbiddenTimes.toSet())
      .apply()
  }

  fun triggerImmediateTestNotification(prayerName: String = "Maghrib") {
    val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    PrayerNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = prayerName,
      prayerTime = currentTime,
      notificationId = 888
    )
  }

  fun scheduleTestAlarm(delaySeconds: Int = 10) {
    PrayerAlarmScheduler.scheduleTestAlarm(context, delaySeconds)
  }

  fun triggerEidMubarakNotification() {
    PrayerNotificationHelper.showEidMubarakNotification(context)
  }
}
