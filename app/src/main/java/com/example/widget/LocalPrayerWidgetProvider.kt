package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.PrayerType
import com.example.util.AppLanguageHelper
import com.example.util.LocalPrayerManager
import com.example.util.WidgetAppearanceMode
import com.example.util.WidgetThemeHelper

class LocalPrayerWidgetProvider : AppWidgetProvider() {

  companion object {
    const val ACTION_UPDATE_LOCAL_WIDGET = "com.example.widget.LOCAL_PRAYER_UPDATE_ALL"

    fun updateAllWidgets(context: Context) {
      val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
      val thisWidget = ComponentName(context, LocalPrayerWidgetProvider::class.java)
      val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
      if (allWidgetIds != null && allWidgetIds.isNotEmpty()) {
        for (widgetId in allWidgetIds) {
          updateAppWidget(context, appWidgetManager, widgetId)
        }
      }
    }

    fun updateAppWidget(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetId: Int,
      optionsOverride: Bundle? = null
    ) {
      val views = RemoteViews(context.packageName, R.layout.widget_local_prayers)
      val lang = AppLanguageHelper.getSavedLanguage(context)

      // Read widget dimensions (in dp) to dynamically scale font sizes without ever clipping text
      val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
      val minW = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)?.takeIf { it > 0 } ?: 180).toFloat()
      val minH = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150)?.takeIf { it > 0 } ?: 150).toFloat()

      // Strictly bound title size by available width (minW - 48dp for icon & padding) so "Local Mosque Timings" never truncates
      val maxTitleSpByWidth = (minW - 48f) / 11.4f
      val maxTitleSpByHeight = minH / 11.5f
      val titleSizeSp = minOf(maxTitleSpByWidth, maxTitleSpByHeight).coerceIn(11f, 22f)

      // Bound prayer name & time size by both row height and row width so nothing cuts off vertically or horizontally
      val maxPrayerSpByWidth = (minW - 24f) / 9.8f
      val maxPrayerSpByHeight = ((minH - 46f) / 5f) * 0.68f
      val prayerSizeSp = minOf(maxPrayerSpByWidth, maxPrayerSpByHeight).coerceIn(12.5f, 26f)

      val title = when (lang) {
        "bn" -> "মসজিদের জামাতের সময়"
        "ar" -> "مواقيت صلاة المسجد"
        else -> "Local Mosque Timings"
      }

      views.setTextViewText(R.id.widget_title, title)
      views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, titleSizeSp)

      // Map each of the 5 prayers to its name and time TextViews
      val prayers = listOf(
        Pair("Fajr", Pair(R.id.widget_fajr_name, R.id.widget_fajr_time)),
        Pair("Dhuhr", Pair(R.id.widget_dhuhr_name, R.id.widget_dhuhr_time)),
        Pair("Asr", Pair(R.id.widget_asr_name, R.id.widget_asr_time)),
        Pair("Maghrib", Pair(R.id.widget_maghrib_name, R.id.widget_maghrib_time)),
        Pair("Isha", Pair(R.id.widget_isha_name, R.id.widget_isha_time))
      )

      val mode = WidgetThemeHelper.resolveWidgetAppearance(context)
      val bgRes = when (mode) {
        WidgetAppearanceMode.LIGHT -> R.drawable.widget_background_light
        WidgetAppearanceMode.DARK_OLED_BLACK -> R.drawable.widget_background_oled
        WidgetAppearanceMode.DARK_NORMAL -> R.drawable.widget_background
      }
      val isLight = mode == WidgetAppearanceMode.LIGHT
      val titleColor = Color.parseColor(if (isLight) "#047857" else "#34D399")
      val iconColor = Color.parseColor(if (isLight) "#047857" else "#10B981")
      val nameColor = Color.parseColor(if (isLight) "#1E293B" else "#F1F5F9")
      val timeColor = Color.parseColor(if (isLight) "#0F172A" else "#FFFFFF")

      views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
      views.setInt(R.id.widget_icon, "setColorFilter", iconColor)
      views.setTextColor(R.id.widget_title, titleColor)

      for ((prayerName, viewsPair) in prayers) {
        val (nameViewId, timeViewId) = viewsPair
        val prayerType = PrayerType.fromName(prayerName)
        val localizedName = prayerType?.getLocalizedName(lang) ?: prayerName
        views.setTextViewText(nameViewId, localizedName)
        views.setTextViewTextSize(nameViewId, TypedValue.COMPLEX_UNIT_SP, prayerSizeSp)
        views.setTextColor(nameViewId, nameColor)

        val timeFormatted = LocalPrayerManager.getLocalTimeFormatted(context, prayerName)

        if (!timeFormatted.isNullOrBlank()) {
          views.setTextViewText(timeViewId, AppLanguageHelper.localizeTime(timeFormatted, lang))
        } else {
          views.setTextViewText(timeViewId, "--:--")
        }
        views.setTextViewTextSize(timeViewId, TypedValue.COMPLEX_UNIT_SP, prayerSizeSp)
        views.setTextColor(timeViewId, timeColor)
      }

      // Read-only: Tapping anywhere opens the app to the Local Prayer Timings screen/dialog
      val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("OPEN_LOCAL_PRAYERS", true)
        putExtra("SOURCE", "LOCAL_PRAYER_WIDGET")
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        appWidgetId * 100 + 7,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    for (appWidgetId in appWidgetIds) {
      updateAppWidget(context, appWidgetManager, appWidgetId)
    }
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    updateAppWidget(context, appWidgetManager, appWidgetId, newOptions)
  }

  override fun onReceive(context: Context, intent: Intent?) {
    super.onReceive(context, intent)
    if (intent?.action == ACTION_UPDATE_LOCAL_WIDGET ||
      intent?.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
    ) {
      updateAllWidgets(context)
    }
  }
}
