package com.example.util

import android.content.Context
import android.content.Intent
import com.example.MainActivity
import java.util.UUID

/**
 * Ensures one-shot feature launch intents from notifications and home-screen widgets
 * only open their target popup for that genuine tap, and never replay when the user
 * closes the popup, exits the app, and reopens via the launcher icon or Recents.
 */
object FeatureLaunchIntentHelper {
  const val EXTRA_SOURCE = "SOURCE"
  const val EXTRA_FEATURE_KEY = "FEATURE_KEY"
  const val EXTRA_OPEN_LOCAL_PRAYERS = "OPEN_LOCAL_PRAYERS"
  const val EXTRA_SHOW_UPDATE_DIALOG = "SHOW_UPDATE_DIALOG"
  const val EXTRA_EVENT_ID = "INTENT_EVENT_ID"

  private const val PREFS_NAME = "feature_launch_intent_prefs"
  private const val KEY_CONSUMED_EVENT_IDS = "consumed_event_ids"
  private const val MAX_STORED_EVENT_IDS = 64

  private val ALL_FEATURE_EXTRA_KEYS = listOf(
    EXTRA_SOURCE,
    EXTRA_FEATURE_KEY,
    EXTRA_OPEN_LOCAL_PRAYERS,
    EXTRA_SHOW_UPDATE_DIALOG,
    EXTRA_EVENT_ID,
    "PRAYER_NAME",
    "MOSQUE_TIME",
    "IS_RAMADAN",
    "EVENT_TYPE",
    "FORBIDDEN_NAME"
  )

  fun attachNotificationEventId(intent: Intent): Intent {
    intent.putExtra(EXTRA_EVENT_ID, UUID.randomUUID().toString())
    return intent
  }

  fun hasFeaturePayload(intent: Intent?): Boolean {
    if (intent == null) return false
    val source = intent.getStringExtra(EXTRA_SOURCE)
    val featureKey = intent.getStringExtra(EXTRA_FEATURE_KEY)
    val openLocalPrayers = intent.getBooleanExtra(EXTRA_OPEN_LOCAL_PRAYERS, false)
    val showUpdateDialog = intent.getBooleanExtra(EXTRA_SHOW_UPDATE_DIALOG, false)
    return source != null || featureKey != null || openLocalPrayers || showUpdateDialog
  }

  fun shouldProcessFeatureIntent(
    isSavedInstanceStateRestored: Boolean,
    flags: Int,
    action: String?,
    categories: Set<String>?,
    hasFeaturePayload: Boolean,
    eventId: String?,
    isEventConsumed: (String) -> Boolean
  ): Boolean {
    if (!hasFeaturePayload) return false
    if (isSavedInstanceStateRestored) return false
    if ((flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return false
    if (action == Intent.ACTION_MAIN && (categories?.contains(Intent.CATEGORY_LAUNCHER) == true)) {
      return false
    }
    if (!eventId.isNullOrBlank() && isEventConsumed(eventId)) return false
    return true
  }

  fun appendEventId(existing: List<String>, newId: String, maxSize: Int = MAX_STORED_EVENT_IDS): List<String> {
    if (newId.isBlank()) return existing
    val deduplicated = existing.filter { it.isNotBlank() && it != newId }.toMutableList()
    deduplicated.add(newId)
    while (deduplicated.size > maxSize) {
      deduplicated.removeAt(0)
    }
    return deduplicated
  }

  fun isEventConsumed(context: Context, eventId: String): Boolean {
    if (eventId.isBlank()) return false
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_CONSUMED_EVENT_IDS, "").orEmpty()
    if (raw.isEmpty()) return false
    return raw.split('\n').any { it == eventId }
  }

  fun markEventConsumed(context: Context, eventId: String) {
    if (eventId.isBlank()) return
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val existing = prefs.getString(KEY_CONSUMED_EVENT_IDS, "").orEmpty()
      .split('\n')
      .filter { it.isNotBlank() }
    val updated = appendEventId(existing, eventId)
    prefs.edit().putString(KEY_CONSUMED_EVENT_IDS, updated.joinToString("\n")).apply()
  }

  fun clearFeatureExtras(intent: Intent?) {
    if (intent == null) return
    for (key in ALL_FEATURE_EXTRA_KEYS) {
      intent.removeExtra(key)
    }
  }

  fun createCleanLauncherIntent(context: Context): Intent {
    return Intent(context, MainActivity::class.java).apply {
      action = Intent.ACTION_MAIN
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
  }
}
