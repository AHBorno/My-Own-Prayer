package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.TasbeehPreferences
import com.example.util.WidgetAppearanceMode
import com.example.util.WidgetThemeHelper

class TasbeehWidgetProvider : AppWidgetProvider() {

  companion object {
    const val ACTION_UPDATE_WIDGET = "com.example.widget.TASBEEH_UPDATE_ALL"

    fun updateAllWidgets(context: Context) {
      val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
      val thisWidget = ComponentName(context, TasbeehWidgetProvider::class.java)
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
      appWidgetId: Int
    ) {
      val views = RemoteViews(context.packageName, R.layout.widget_tasbeeh)

      val count = TasbeehPreferences.getCount(context)
      val rounds = TasbeehPreferences.getRoundCount(context)
      val target = TasbeehPreferences.getTargetCount(context)
      val lang = AppLanguageHelper.getSavedLanguage(context)

      val targetStr = if (target > 0) AppLanguageHelper.localizeNumbers(target.toString(), lang) else "∞"
      val countStr = AppLanguageHelper.localizeNumbers(count.toString(), lang)
      val roundsStr = AppLanguageHelper.localizeNumbers(rounds.toString(), lang)

      val titleStr = when (lang) {
        "bn" -> "তাসবিহ"
        "ar" -> "مسبحة"
        else -> "Tasbeeh"
      }
      val subtext = when (lang) {
        "bn" -> "লক্ষ্য: $targetStr • রাউন্ড: $roundsStr"
        "ar" -> "الهدف: $targetStr • الجولة: $roundsStr"
        else -> "Target: $targetStr • R $roundsStr"
      }
      val tapHint = when (lang) {
        "bn" -> "খুলতে ট্যাপ করুন"
        "ar" -> "انقر للفتح"
        else -> "Tap to open"
      }

      views.setTextViewText(R.id.widget_title, titleStr)
      views.setTextViewText(R.id.widget_count_text, countStr)
      views.setTextViewText(R.id.widget_subtext, subtext)
      views.setTextViewText(R.id.widget_tap_hint, tapHint)

      // Apply dynamic Light (White), Dark, or Dark+BatterySaver (OLED Black) theme
      val mode = WidgetThemeHelper.resolveWidgetAppearance(context)
      when (mode) {
        WidgetAppearanceMode.LIGHT -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_light)
          views.setTextColor(R.id.widget_title, Color.parseColor("#047857"))
          views.setTextColor(R.id.widget_count_text, Color.parseColor("#047857"))
          views.setTextColor(R.id.widget_subtext, Color.parseColor("#475569"))
          views.setTextColor(R.id.widget_tap_hint, Color.parseColor("#64748B"))
          views.setInt(R.id.widget_tasbeeh_icon, "setColorFilter", Color.parseColor("#047857"))
        }
        WidgetAppearanceMode.DARK_OLED_BLACK -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_oled)
          views.setTextColor(R.id.widget_title, Color.parseColor("#34D399"))
          views.setTextColor(R.id.widget_count_text, Color.parseColor("#10B981"))
          views.setTextColor(R.id.widget_subtext, Color.parseColor("#94A3B8"))
          views.setTextColor(R.id.widget_tap_hint, Color.parseColor("#64748B"))
          views.setInt(R.id.widget_tasbeeh_icon, "setColorFilter", Color.WHITE)
        }
        WidgetAppearanceMode.DARK_NORMAL -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background)
          views.setTextColor(R.id.widget_title, Color.parseColor("#34D399"))
          views.setTextColor(R.id.widget_count_text, Color.parseColor("#10B981"))
          views.setTextColor(R.id.widget_subtext, Color.parseColor("#94A3B8"))
          views.setTextColor(R.id.widget_tap_hint, Color.parseColor("#64748B"))
          views.setInt(R.id.widget_tasbeeh_icon, "setColorFilter", Color.WHITE)
        }
      }

      // Clicking anywhere on the widget opens the in-app Tasbeeh counter
      val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("SOURCE", "TASBEEH")
      }
      val openAppPendingIntent = PendingIntent.getActivity(
        context,
        appWidgetId * 100 + 4,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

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
    updateAppWidget(context, appWidgetManager, appWidgetId)
  }

  override fun onReceive(context: Context, intent: Intent?) {
    super.onReceive(context, intent)
    if (intent == null) return

    when (intent.action) {
      ACTION_UPDATE_WIDGET,
      AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
        updateAllWidgets(context)
      }
    }
  }
}
