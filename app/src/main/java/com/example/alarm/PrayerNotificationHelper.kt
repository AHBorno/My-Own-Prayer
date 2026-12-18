package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.receiver.PrayerAlarmReceiver
import com.example.util.AlertSoundManager
import com.example.util.AppLanguageHelper

object PrayerNotificationHelper {
  // Notification Priority Modes
  const val PRIORITY_HIGH = "high"
  const val PRIORITY_NORMAL = "normal"
  const val PRIORITY_SILENT = "silent"

  // Channel IDs for each priority and sound mode
  const val CHANNEL_ID_HIGH = "prayer_notifications_high_v1"
  const val CHANNEL_ID_HIGH_CUSTOM = "prayer_notifications_high_custom_v1"
  const val CHANNEL_ID_NORMAL = "prayer_notifications_normal_v1"
  const val CHANNEL_ID_NORMAL_CUSTOM = "prayer_notifications_normal_custom_v1"
  const val CHANNEL_ID_SILENT = "prayer_notifications_silent_v1"

  // Legacy channel aliases for backwards compatibility
  const val CHANNEL_ID = CHANNEL_ID_HIGH
  const val CHANNEL_ID_CUSTOM = CHANNEL_ID_HIGH_CUSTOM
  private const val CHANNEL_NAME = "Prayer Times Reminders"
  private const val CHANNEL_DESC = "Exact battery-optimized notifications for daily prayers"

  // Category-specific Notification IDs so different notification types never overwrite each other
  const val PRAYER_NOTIFICATION_ID = 1000
  const val FORBIDDEN_NOTIFICATION_ID = 1002
  const val RAMADAN_NOTIFICATION_ID = 1003
  const val EID_MUBARAK_NOTIFICATION_ID = 1005
  const val EID_AL_ADHA_NOTIFICATION_ID = 1006
  const val LOCAL_PRAYER_NOTIFICATION_ID = 1010
  const val STALE_LOCAL_PRAYER_NOTIFICATION_ID = 1015

  // Legacy IDs to clear
  private const val PREFS_SETTINGS = "prayer_settings_prefs"
  private const val KEY_ACTIVE_NOTIF_TOKEN = "key_active_notif_token"
  private const val KEY_ACTIVE_NOTIF_ID = "key_active_notif_id"
  private const val KEY_ACTIVE_NOTIF_END_MILLIS = "key_active_notif_end_millis"
  private val tokenCounter = java.util.concurrent.atomic.AtomicLong(0L)

  const val DELIVERY_GRACE_MILLIS = 5 * 60 * 1000L
  const val GRACE_AUTO_DISMISS_MILLIS = 2 * 60 * 1000L

  /**
   * Computes how long a timed notification should remain active before auto-dismissal.
   * Returns:
   * - `null` when no explicit end time was provided.
   * - Positive milliseconds remaining when within the active window or within the 5-minute
   *   Doze-delivery grace window after [endTimeMillis] (capping grace display at 2 minutes).
   * - `-1L` when the alert is genuinely expired past the grace window and should be skipped.
   */
  fun resolveNotificationTimeoutMillis(nowMillis: Long, endTimeMillis: Long?): Long? {
    if (endTimeMillis == null) return null
    if (endTimeMillis > nowMillis) {
      return endTimeMillis - nowMillis
    }
    val overdueMillis = nowMillis - endTimeMillis
    return if (overdueMillis <= DELIVERY_GRACE_MILLIS) {
      GRACE_AUTO_DISMISS_MILLIS
    } else {
      -1L
    }
  }

  private fun nextNotificationToken(): Long {
    val now = System.currentTimeMillis()
    val token = (now shl 8) xor tokenCounter.incrementAndGet()
    return if (token == 0L) 1L else token
  }

  private fun clearActiveNotificationTracking(context: Context) {
    try {
      context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_ACTIVE_NOTIF_TOKEN)
        .remove(KEY_ACTIVE_NOTIF_ID)
        .remove(KEY_ACTIVE_NOTIF_END_MILLIS)
        .apply()
    } catch (_: Exception) {}
  }

  private fun prepareAutoDismissForNotification(
    context: Context,
    builder: NotificationCompat.Builder,
    targetNotificationId: Int,
    endTimeMillis: Long?
  ): Pair<Long, Long>? {
    val now = System.currentTimeMillis()
    val timeoutMillis = resolveNotificationTimeoutMillis(now, endTimeMillis) ?: return null
    if (timeoutMillis <= 0L) return null
    val effectiveDismissAt = if (endTimeMillis != null && endTimeMillis > now) {
      endTimeMillis
    } else {
      now + timeoutMillis
    }

    builder.setTimeoutAfter(timeoutMillis)
    val token = nextNotificationToken()
    try {
      context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
        .edit()
        .putLong(KEY_ACTIVE_NOTIF_TOKEN, token)
        .putInt(KEY_ACTIVE_NOTIF_ID, targetNotificationId)
        .putLong(KEY_ACTIVE_NOTIF_END_MILLIS, effectiveDismissAt)
        .apply()
    } catch (_: Exception) {}
    return Pair(token, effectiveDismissAt)
  }

  private fun commitAutoDismissAlarm(
    context: Context,
    targetNotificationId: Int,
    autoDismissInfo: Pair<Long, Long>?
  ) {
    if (autoDismissInfo == null) return
    PrayerAlarmScheduler.scheduleAutoDismissAlarm(
      context = context,
      dismissAtMillis = autoDismissInfo.second,
      targetNotificationId = targetNotificationId,
      token = autoDismissInfo.first
    )
  }

  /**
   * Handles automatic end-of-window dismissal broadcast. Verifies [token] matches the currently
   * active notification so a delayed or stale auto-dismiss alarm can never dismiss a newer alert.
   */
  fun handleAutoDismiss(context: Context, token: Long, targetNotificationId: Int) {
    try {
      val prefs = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
      val activeToken = prefs.getLong(KEY_ACTIVE_NOTIF_TOKEN, 0L)
      if (token != 0L && activeToken != 0L && token != activeToken) {
        return
      }
      if (activeToken == 0L && token != 0L) {
        return
      }

      AlertSoundManager.stopSound()
      clearActiveNotificationTracking(context)
      val notificationManager = NotificationManagerCompat.from(context)
      notificationManager.cancel(targetNotificationId)
      notificationManager.cancel(PRAYER_NOTIFICATION_ID)
      notificationManager.cancel(FORBIDDEN_NOTIFICATION_ID)
      notificationManager.cancel(RAMADAN_NOTIFICATION_ID)
      notificationManager.cancel(LOCAL_PRAYER_NOTIFICATION_ID)
    } catch (_: Exception) {}
  }

  /**
   * Handles manual user swipe/dismissal so audio stops and pending auto-dismiss alarms are cleaned up.
   */
  fun handleUserDismissed(context: Context) {
    AlertSoundManager.stopSound()
    clearActiveNotificationTracking(context)
    PrayerAlarmScheduler.cancelAutoDismissAlarm(context)
  }

  /**
   * Dismisses any previously posted timed notification whose window end time has already passed.
   */
  fun dismissExpiredNotificationIfNeeded(context: Context, now: Long = System.currentTimeMillis()) {
    try {
      val prefs = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
      val activeEndMillis = prefs.getLong(KEY_ACTIVE_NOTIF_END_MILLIS, 0L)
      if (activeEndMillis in 1L..now) {
        val activeId = prefs.getInt(KEY_ACTIVE_NOTIF_ID, PRAYER_NOTIFICATION_ID)
        val notificationManager = NotificationManagerCompat.from(context)
        notificationManager.cancel(activeId)
        notificationManager.cancel(PRAYER_NOTIFICATION_ID)
        notificationManager.cancel(FORBIDDEN_NOTIFICATION_ID)
        notificationManager.cancel(RAMADAN_NOTIFICATION_ID)
        notificationManager.cancel(LOCAL_PRAYER_NOTIFICATION_ID)
        AlertSoundManager.stopSound()
        clearActiveNotificationTracking(context)
        PrayerAlarmScheduler.cancelAutoDismissAlarm(context)
      }
    } catch (_: Exception) {}
  }

  /**
   * Attaches a one-shot auto-dismiss alarm to an already-posted notification (e.g. legacy alarm fallback).
   */
  fun attachAutoDismissToActiveNotification(
    context: Context,
    targetNotificationId: Int,
    endTimeMillis: Long
  ) {
    if (endTimeMillis <= System.currentTimeMillis()) return
    try {
      val prefs = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
      if (prefs.getLong(KEY_ACTIVE_NOTIF_END_MILLIS, 0L) > 0L) return
      val token = nextNotificationToken()
      prefs.edit()
        .putLong(KEY_ACTIVE_NOTIF_TOKEN, token)
        .putInt(KEY_ACTIVE_NOTIF_ID, targetNotificationId)
        .putLong(KEY_ACTIVE_NOTIF_END_MILLIS, endTimeMillis)
        .apply()
      PrayerAlarmScheduler.scheduleAutoDismissAlarm(
        context = context,
        dismissAtMillis = endTimeMillis,
        targetNotificationId = targetNotificationId,
        token = token
      )
    } catch (_: Exception) {}
  }

  /**
   * Cancels ALL previously posted prayer-cycle notifications across categories so a new notification
   * always replaces the previous one, and clears any pending auto-dismiss alarm.
   */
  fun clearPreviousNotifications(context: Context, categoryNotificationId: Int? = null) {
    try {
      val notificationManager = NotificationManagerCompat.from(context)
      if (categoryNotificationId == STALE_LOCAL_PRAYER_NOTIFICATION_ID) {
        notificationManager.cancel(STALE_LOCAL_PRAYER_NOTIFICATION_ID)
        return
      }

      AlertSoundManager.stopSound()
      clearActiveNotificationTracking(context)
      PrayerAlarmScheduler.cancelAutoDismissAlarm(context)

      notificationManager.cancel(PRAYER_NOTIFICATION_ID)
      notificationManager.cancel(FORBIDDEN_NOTIFICATION_ID)
      notificationManager.cancel(RAMADAN_NOTIFICATION_ID)
      notificationManager.cancel(EID_MUBARAK_NOTIFICATION_ID)
      notificationManager.cancel(EID_AL_ADHA_NOTIFICATION_ID)
      notificationManager.cancel(LOCAL_PRAYER_NOTIFICATION_ID)
      notificationManager.cancel(STALE_LOCAL_PRAYER_NOTIFICATION_ID)
      notificationManager.cancel(com.example.util.FeatureNotificationHelper.NOTIFICATION_ID)
      if (categoryNotificationId != null) {
        notificationManager.cancel(categoryNotificationId)
      }
      // Also clear any legacy individual prayer/forbidden notification IDs
      val legacyIds = intArrayOf(100, 101, 102, 103, 104, 105, 106, 107, 108, 200, 201, 202, 203, 888, 999)
      for (id in legacyIds) {
        notificationManager.cancel(id)
      }
    } catch (_: Exception) {}
  }

  fun getSavedPriority(context: Context): String {
    val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
    return prefs.getString("key_notification_priority", PRIORITY_HIGH) ?: PRIORITY_HIGH
  }

  fun setSavedPriority(context: Context, priority: String) {
    val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("key_notification_priority", priority).apply()
    createNotificationChannel(context)
    com.example.service.NotificationPriorityTileService.requestTileRefresh(context)
  }

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .build()

      // 1. High Priority (Standard Sound) - IMPORTANCE_HIGH (heads-up, stays on top of other app notifications)
      val highChannel = NotificationChannel(
        CHANNEL_ID_HIGH,
        "$CHANNEL_NAME (High Priority)",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "High priority prayer alerts that stay above other app notifications with sound"
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 400, 200, 400)
        setSound(soundUri, audioAttributes)
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(highChannel)

      // 2. High Priority (Custom Sound) - IMPORTANCE_HIGH (silent system tone so MediaPlayer plays custom MP3)
      val highCustomChannel = NotificationChannel(
        CHANNEL_ID_HIGH_CUSTOM,
        "$CHANNEL_NAME (High Priority - Custom Sound)",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "High priority prayer alerts with custom MP3 sound that stay above other app notifications"
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 400, 200, 400)
        setSound(null, null)
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(highCustomChannel)

      // 3. Normal Priority (Standard Sound) - IMPORTANCE_DEFAULT (standard notification shade alert with sound)
      val normalChannel = NotificationChannel(
        CHANNEL_ID_NORMAL,
        "$CHANNEL_NAME (Normal Priority)",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Standard prayer alerts with sound in the notification shade"
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 400, 200, 400)
        setSound(soundUri, audioAttributes)
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(normalChannel)

      // 4. Normal Priority (Custom Sound) - IMPORTANCE_DEFAULT (standard priority, custom MP3 via MediaPlayer)
      val normalCustomChannel = NotificationChannel(
        CHANNEL_ID_NORMAL_CUSTOM,
        "$CHANNEL_NAME (Normal Priority - Custom Sound)",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Standard prayer alerts with custom MP3 sound in the notification shade"
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 400, 200, 400)
        setSound(null, null)
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(normalCustomChannel)

      // 5. Silent Priority - IMPORTANCE_LOW (normal notification shade entry, without sound or vibration)
      val silentChannel = NotificationChannel(
        CHANNEL_ID_SILENT,
        "$CHANNEL_NAME (Silent)",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Quiet prayer alerts in notification drawer without sound"
        enableVibration(false)
        vibrationPattern = null
        setSound(null, null)
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(silentChannel)
    }
  }

  fun getActiveChannelId(context: Context): String {
    val priority = getSavedPriority(context)
    val isCustom = AlertSoundManager.isCustomSoundEnabled(context)
    return when (priority) {
      PRIORITY_SILENT -> CHANNEL_ID_SILENT
      PRIORITY_NORMAL -> if (isCustom) CHANNEL_ID_NORMAL_CUSTOM else CHANNEL_ID_NORMAL
      else -> if (isCustom) CHANNEL_ID_HIGH_CUSTOM else CHANNEL_ID_HIGH
    }
  }

  /**
   * Checks whether the currently active notification channel has not been individually disabled
   * (IMPORTANCE_NONE) by the user or OS notification settings on Android 8+.
   */
  fun isActiveChannelEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
    return try {
      createNotificationChannel(context)
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
      val channel = nm.getNotificationChannel(getActiveChannelId(context)) ?: return true
      channel.importance != NotificationManager.IMPORTANCE_NONE
    } catch (_: Exception) {
      true
    }
  }

  private fun playAlertSoundIfCustom(context: Context) {
    val priority = getSavedPriority(context)
    if (priority == PRIORITY_SILENT) return // Silent mode: strictly no audio!
    if (AlertSoundManager.isCustomSoundEnabled(context)) {
      AlertSoundManager.playAlertSound(context)
    }
  }

  private fun getDeletePendingIntent(context: Context, requestCode: Int): PendingIntent {
    val deleteIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = PrayerAlarmReceiver.ACTION_DISMISS_NOTIFICATION
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      deleteIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  private fun getStopAudioPendingIntent(context: Context, requestCode: Int): PendingIntent {
    val stopIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = PrayerAlarmReceiver.ACTION_STOP_AUDIO
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  fun showPrayerNotification(
    context: Context,
    prayerName: String,
    prayerTime: String,
    notificationId: Int = PRAYER_NOTIFICATION_ID,
    isRamadan: Boolean = false,
    endTimeMillis: Long? = null
  ) {
    val resolvedTimeout = resolveNotificationTimeoutMillis(System.currentTimeMillis(), endTimeMillis)
    if (resolvedTimeout != null && resolvedTimeout < 0L) {
      return
    }

    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)

    // Dismiss any previous active notification across all categories
    clearPreviousNotifications(context, PRAYER_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "NOTIFICATION")
      putExtra("PRAYER_NAME", prayerName)
      putExtra("IS_RAMADAN", isRamadan)
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val targetNotificationId = PRAYER_NOTIFICATION_ID
    val pendingIntent = PendingIntent.getActivity(
      context,
      targetNotificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, targetNotificationId + 1000)

    val title = AppLanguageHelper.getNotificationTitle(prayerName, prayerTime, lang)
    val quranQuote = AppLanguageHelper.getPrayerQuote(prayerName, lang)
    val subtext = AppLanguageHelper.getNotificationSubtext(lang)

    // If local mosque timing is set, include it in the notification text (especially when replacing custom Maghrib reminder)
    val localMosqueTimeFormatted = com.example.util.LocalPrayerManager.getLocalTimeFormatted(context, prayerName)
    val bodyText = if (prayerName.equals("Maghrib", ignoreCase = true) && !localMosqueTimeFormatted.isNullOrBlank()) {
      val jamatLabel = when (lang) {
        "bn" -> "মসজিদের জামাত"
        "ar" -> "صلاة الجماعة"
        else -> "Mosque Jamat"
      }
      "$quranQuote\n\n🕌 $jamatLabel: $localMosqueTimeFormatted\n$subtext"
    } else {
      "$quranQuote\n\n$subtext"
    }

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(quranQuote)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(bodyText)
      )

      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 400, 200, 400))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, targetNotificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val autoDismissInfo = prepareAutoDismissForNotification(
      context = context,
      builder = builder,
      targetNotificationId = targetNotificationId,
      endTimeMillis = endTimeMillis
    )

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(targetNotificationId, notification)
      commitAutoDismissAlarm(context, targetNotificationId, autoDismissInfo)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      clearActiveNotificationTracking(context)
    }
  }

  fun showRamadanNotification(
    context: Context,
    eventType: String,
    timeFormatted: String,
    notificationId: Int = PRAYER_NOTIFICATION_ID,
    endTimeMillis: Long? = null
  ) {
    val resolvedTimeout = resolveNotificationTimeoutMillis(System.currentTimeMillis(), endTimeMillis)
    if (resolvedTimeout != null && resolvedTimeout < 0L) {
      return
    }

    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)

    // Dismiss any previous active notification across all categories
    clearPreviousNotifications(context, RAMADAN_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "RAMADAN_NOTIFICATION")
      putExtra("EVENT_TYPE", eventType)
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val targetNotificationId = RAMADAN_NOTIFICATION_ID
    val pendingIntent = PendingIntent.getActivity(
      context,
      targetNotificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, targetNotificationId + 1000)

    val title = AppLanguageHelper.getRamadanNotificationTitle(eventType, lang)
    val body = AppLanguageHelper.getRamadanNotificationBody(eventType, timeFormatted, lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 350, 150, 350))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, targetNotificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val autoDismissInfo = prepareAutoDismissForNotification(
      context = context,
      builder = builder,
      targetNotificationId = targetNotificationId,
      endTimeMillis = endTimeMillis
    )

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(targetNotificationId, notification)
      commitAutoDismissAlarm(context, targetNotificationId, autoDismissInfo)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      clearActiveNotificationTracking(context)
    }
  }

  fun showForbiddenTimeNotification(
    context: Context,
    forbiddenName: String,
    intervalFormatted: String,
    notificationId: Int = PRAYER_NOTIFICATION_ID,
    endTimeMillis: Long? = null
  ) {
    val resolvedTimeout = resolveNotificationTimeoutMillis(System.currentTimeMillis(), endTimeMillis)
    if (resolvedTimeout != null && resolvedTimeout < 0L) {
      return
    }

    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)

    // Dismiss any previous active notification across all categories
    clearPreviousNotifications(context, FORBIDDEN_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "FORBIDDEN_NOTIFICATION")
      putExtra("FORBIDDEN_NAME", forbiddenName)
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val targetNotificationId = FORBIDDEN_NOTIFICATION_ID
    val pendingIntent = PendingIntent.getActivity(
      context,
      targetNotificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, targetNotificationId + 1000)

    val title = AppLanguageHelper.getForbiddenNotificationTitle(forbiddenName, lang)
    val body = AppLanguageHelper.getForbiddenNotificationBody(forbiddenName, intervalFormatted, lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 300, 150, 300))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, targetNotificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val autoDismissInfo = prepareAutoDismissForNotification(
      context = context,
      builder = builder,
      targetNotificationId = targetNotificationId,
      endTimeMillis = endTimeMillis
    )

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(targetNotificationId, notification)
      commitAutoDismissAlarm(context, targetNotificationId, autoDismissInfo)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      clearActiveNotificationTracking(context)
    }
  }

  fun showEidMubarakNotification(
    context: Context,
    notificationId: Int = EID_MUBARAK_NOTIFICATION_ID
  ) {
    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)
    clearPreviousNotifications(context, EID_MUBARAK_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "EID_MUBARAK_NOTIFICATION")
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, notificationId + 1000)

    val title = AppLanguageHelper.getEidMubarakNotificationTitle(lang)
    val body = AppLanguageHelper.getEidMubarakNotificationBody(lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_EVENT)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 400, 200, 400, 200, 400))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, notificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      // Permission not granted yet
    }
  }

  fun showEidAlAdhaNotification(
    context: Context,
    notificationId: Int = EID_AL_ADHA_NOTIFICATION_ID
  ) {
    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)
    clearPreviousNotifications(context, EID_AL_ADHA_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "EID_AL_ADHA_NOTIFICATION")
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, notificationId + 1000)

    val title = AppLanguageHelper.getEidAlAdhaNotificationTitle(lang)
    val body = AppLanguageHelper.getEidAlAdhaNotificationBody(lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_EVENT)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 400, 200, 400, 200, 400))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, notificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      // Permission not granted yet
    }
  }

  fun showLocalPrayerNotification(
    context: Context,
    prayerName: String,
    mosqueTime: String,
    minutesBefore: Int,
    notificationId: Int = LOCAL_PRAYER_NOTIFICATION_ID,
    endTimeMillis: Long? = null
  ) {
    val resolvedTimeout = resolveNotificationTimeoutMillis(System.currentTimeMillis(), endTimeMillis)
    if (resolvedTimeout != null && resolvedTimeout < 0L) {
      return
    }

    com.example.util.FeatureNotificationHelper.recordPrayerNotificationPosted(context)
    createNotificationChannel(context)
    clearPreviousNotifications(context, LOCAL_PRAYER_NOTIFICATION_ID)

    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "LOCAL_PRAYER_NOTIFICATION")
      putExtra("PRAYER_NAME", prayerName)
      putExtra("MOSQUE_TIME", mosqueTime)
      putExtra("OPEN_LOCAL_PRAYERS", true)
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val targetNotificationId = LOCAL_PRAYER_NOTIFICATION_ID
    val pendingIntent = PendingIntent.getActivity(
      context,
      targetNotificationId,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val deletePendingIntent = getDeletePendingIntent(context, targetNotificationId + 1000)

    val title = AppLanguageHelper.getLocalPrayerNotificationTitle(prayerName, minutesBefore, lang)
    val body = AppLanguageHelper.getLocalPrayerNotificationBody(prayerName, mosqueTime, minutesBefore, lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setDeleteIntent(deletePendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    } else {
      builder.setVibrate(longArrayOf(0, 400, 200, 400))
    }

    if (AlertSoundManager.isCustomSoundEnabled(context) && priority != PRIORITY_SILENT) {
      val stopAudioPendingIntent = getStopAudioPendingIntent(context, targetNotificationId + 2000)
      val stopLabel = when (lang) {
        "bn" -> "সাউন্ড বন্ধ করুন"
        "ar" -> "إيقاف الصوت"
        else -> "Stop Audio"
      }
      builder.addAction(R.drawable.ic_notification, stopLabel, stopAudioPendingIntent)
    }

    val autoDismissInfo = prepareAutoDismissForNotification(
      context = context,
      builder = builder,
      targetNotificationId = targetNotificationId,
      endTimeMillis = endTimeMillis
    )

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(targetNotificationId, notification)
      commitAutoDismissAlarm(context, targetNotificationId, autoDismissInfo)
      playAlertSoundIfCustom(context)
    } catch (_: SecurityException) {
      clearActiveNotificationTracking(context)
    }
  }

  fun showStaleLocalPrayerNotification(context: Context) {
    createNotificationChannel(context)
    clearPreviousNotifications(context, STALE_LOCAL_PRAYER_NOTIFICATION_ID)
    val lang = AppLanguageHelper.getSavedLanguage(context)

    val contentIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("OPEN_LOCAL_PRAYERS", true)
      putExtra("SOURCE", "STALE_LOCAL_PRAYER_NOTIFICATION")
      com.example.util.FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      STALE_LOCAL_PRAYER_NOTIFICATION_ID,
      contentIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val title = AppLanguageHelper.getString("stale_local_prayer_title", lang)
    val body = AppLanguageHelper.getString("stale_local_prayer_body", lang)

    val priority = getSavedPriority(context)
    val builderPriority = when (priority) {
      PRIORITY_SILENT -> NotificationCompat.PRIORITY_LOW
      PRIORITY_NORMAL -> NotificationCompat.PRIORITY_DEFAULT
      else -> NotificationCompat.PRIORITY_MAX
    }

    val builder = NotificationCompat.Builder(context, getActiveChannelId(context))
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(body)
      )
      .setPriority(builderPriority)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    if (priority == PRIORITY_SILENT) {
      builder.setVibrate(null)
      builder.setSound(null)
    }

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(STALE_LOCAL_PRAYER_NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {
      // Permission not granted yet
    }
  }
}

