package com.example.service

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.example.R
import com.example.alarm.PrayerNotificationHelper
import com.example.util.AppLanguageHelper

/**
 * Quick Settings panel tile for toggling Prayer Notification Priority between:
 * High Priority -> Normal -> Silent -> High Priority
 *
 * Uses zero background resources; updates only when the user opens Quick Settings or taps the tile.
 */
class NotificationPriorityTileService : TileService() {

  override fun onTileAdded() {
    super.onTileAdded()
    updateTileState()
  }

  override fun onStartListening() {
    super.onStartListening()
    updateTileState()
  }

  override fun onClick() {
    super.onClick()
    val current = PrayerNotificationHelper.getSavedPriority(this)
    val next = nextPriority(current)
    PrayerNotificationHelper.setSavedPriority(this, next)
    updateTileState()
  }

  private fun updateTileState() {
    val tile = qsTile ?: return
    val priority = PrayerNotificationHelper.getSavedPriority(this)
    val lang = AppLanguageHelper.getSavedLanguage(this)

    val (iconRes, tileState, priorityTextKey) = when (priority) {
      PrayerNotificationHelper.PRIORITY_NORMAL -> Triple(
        R.drawable.ic_qs_priority_normal,
        Tile.STATE_ACTIVE,
        "qs_tile_priority_normal"
      )
      PrayerNotificationHelper.PRIORITY_SILENT -> Triple(
        R.drawable.ic_qs_priority_silent,
        Tile.STATE_INACTIVE,
        "qs_tile_priority_silent"
      )
      else -> Triple(
        R.drawable.ic_qs_priority_high,
        Tile.STATE_ACTIVE,
        "qs_tile_priority_high"
      )
    }

    val baseLabel = AppLanguageHelper.getString("qs_tile_label", lang)
    val priorityLabel = AppLanguageHelper.getString(priorityTextKey, lang)

    tile.icon = Icon.createWithResource(this, iconRes)
    tile.state = tileState
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.label = baseLabel
      tile.subtitle = priorityLabel
    } else {
      tile.label = "$baseLabel: $priorityLabel"
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      tile.stateDescription = priorityLabel
    }
    tile.contentDescription = "$baseLabel: $priorityLabel"
    tile.updateTile()
  }

  companion object {
    fun nextPriority(current: String): String {
      return when (current) {
        PrayerNotificationHelper.PRIORITY_HIGH -> PrayerNotificationHelper.PRIORITY_NORMAL
        PrayerNotificationHelper.PRIORITY_NORMAL -> PrayerNotificationHelper.PRIORITY_SILENT
        PrayerNotificationHelper.PRIORITY_SILENT -> PrayerNotificationHelper.PRIORITY_HIGH
        else -> PrayerNotificationHelper.PRIORITY_HIGH
      }
    }

    fun requestTileRefresh(context: Context) {
      try {
        requestListeningState(
          context.applicationContext,
          ComponentName(context.applicationContext, NotificationPriorityTileService::class.java)
        )
      } catch (_: Exception) {
      }
    }

    fun requestAddTile(context: Context, lang: String) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
          val statusBarManager = context.getSystemService(StatusBarManager::class.java)
          if (statusBarManager != null) {
            statusBarManager.requestAddTileService(
              ComponentName(context, NotificationPriorityTileService::class.java),
              AppLanguageHelper.getString("qs_tile_label", lang),
              Icon.createWithResource(context, R.drawable.ic_qs_priority_high),
              context.mainExecutor
            ) { resultCode ->
              val msgKey = when (resultCode) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "setup_qs_tile_added"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "setup_qs_tile_already_added"
                else -> "setup_qs_tile_manual_guide"
              }
              Toast.makeText(
                context,
                AppLanguageHelper.getString(msgKey, lang),
                Toast.LENGTH_LONG
              ).show()
            }
            return
          }
        } catch (_: Exception) {
        }
      }

      Toast.makeText(
        context,
        AppLanguageHelper.getString("setup_qs_tile_manual_guide", lang),
        Toast.LENGTH_LONG
      ).show()
    }
  }
}
