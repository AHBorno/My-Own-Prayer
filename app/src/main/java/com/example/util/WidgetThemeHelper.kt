package com.example.util

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.PowerManager
import com.example.widget.HijriDateWidgetProvider
import com.example.widget.LocalPrayerWidgetProvider
import com.example.widget.MosqueFinderWidgetProvider
import com.example.widget.TasbeehWidgetProvider

enum class WidgetAppearanceMode {
  LIGHT,
  DARK_NORMAL,
  DARK_OLED_BLACK
}

object WidgetThemeHelper {

  fun isBatterySaverEnabled(context: Context): Boolean {
    return try {
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      pm?.isPowerSaveMode == true
    } catch (_: Exception) {
      false
    }
  }

  fun isAppDarkThemeEnabled(context: Context): Boolean {
    val savedTheme = try {
      context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
        .getString("key_app_theme", "system") ?: "system"
    } catch (_: Exception) {
      "system"
    }
    return when (savedTheme) {
      "light" -> false
      "dark" -> true
      else -> {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        nightMask == Configuration.UI_MODE_NIGHT_YES
      }
    }
  }

  fun resolveWidgetAppearance(
    context: Context,
    isDarkOverride: Boolean? = null,
    isBatterySaverOverride: Boolean? = null
  ): WidgetAppearanceMode {
    val isDark = isDarkOverride ?: isAppDarkThemeEnabled(context)
    if (!isDark) {
      return WidgetAppearanceMode.LIGHT
    }
    val batterySaver = isBatterySaverOverride ?: isBatterySaverEnabled(context)
    return if (batterySaver) {
      WidgetAppearanceMode.DARK_OLED_BLACK
    } else {
      WidgetAppearanceMode.DARK_NORMAL
    }
  }

  /**
   * Keeps user's saved color intact in preferences while protecting legibility when
   * rendering non-transparent Hijri cards on crisp white (#FFFFFF) in Light Mode.
   */
  fun ensureContrastOnWhite(argb: Int): Int {
    val luminance = (
      0.2126 * Color.red(argb) +
        0.7152 * Color.green(argb) +
        0.0722 * Color.blue(argb)
      ) / 255.0
    return if (luminance > 0.58) {
      Color.parseColor("#0F172A")
    } else {
      argb
    }
  }

  fun updateAllAppWidgets(context: Context) {
    try {
      HijriDateWidgetProvider.updateAllWidgets(context)
    } catch (_: Exception) {}
    try {
      TasbeehWidgetProvider.updateAllWidgets(context)
    } catch (_: Exception) {}
    try {
      LocalPrayerWidgetProvider.updateAllWidgets(context)
    } catch (_: Exception) {}
    try {
      MosqueFinderWidgetProvider.updateAllWidgets(context)
    } catch (_: Exception) {}
  }
}
