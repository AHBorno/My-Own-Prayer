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
import android.widget.Toast
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.MosqueFinderHelper
import com.example.util.WidgetAppearanceMode
import com.example.util.WidgetThemeHelper

class MosqueFinderWidgetProvider : AppWidgetProvider() {

  companion object {
    const val ACTION_FIND_MOSQUES = "com.example.widget.ACTION_FIND_MOSQUES"
    const val ACTION_WIDGET_PINNED = "com.example.widget.MOSQUE_WIDGET_PINNED"

    fun updateAllWidgets(context: Context) {
      val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
      val thisWidget = ComponentName(context, MosqueFinderWidgetProvider::class.java)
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
      val views = RemoteViews(context.packageName, R.layout.widget_mosque_finder)
      val lang = AppLanguageHelper.getSavedLanguage(context)

      val title = when (lang) {
        "bn" -> "মসজিদ সন্ধান"
        "ar" -> "البحث عن المساجد"
        else -> "Mosque Finder"
      }

      val mainText = when (lang) {
        "bn" -> "কাছের মসজিদ খুঁজুন"
        "ar" -> "البحث عن أقرب مسجد"
        else -> "Find Nearby Mosques"
      }

      val hintText = when (lang) {
        "bn" -> "১-ট্যাপে গুগল ম্যাপে খুঁজুন"
        "ar" -> "فتح الخرائط بنقرة واحدة"
        else -> "1-Tap search in Google Maps"
      }

      views.setTextViewText(R.id.widget_title, title)
      views.setTextViewText(R.id.widget_main_text, mainText)
      views.setTextViewText(R.id.widget_hint_text, hintText)

      when (WidgetThemeHelper.resolveWidgetAppearance(context)) {
        WidgetAppearanceMode.LIGHT -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_light)
          views.setInt(R.id.btn_find_mosques_widget, "setBackgroundResource", R.drawable.widget_rounded_btn_light)
          views.setTextColor(R.id.widget_title, Color.parseColor("#047857"))
          views.setTextColor(R.id.widget_main_text, Color.parseColor("#064E3B"))
          views.setTextColor(R.id.widget_hint_text, Color.parseColor("#047857"))
          views.setInt(R.id.widget_mosque_header_icon, "setColorFilter", Color.parseColor("#047857"))
          views.setInt(R.id.widget_maps_pin_icon, "setColorFilter", Color.parseColor("#334155"))
          views.setInt(R.id.widget_mosque_center_icon, "setColorFilter", Color.parseColor("#047857"))
        }
        WidgetAppearanceMode.DARK_OLED_BLACK -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_oled)
          views.setInt(R.id.btn_find_mosques_widget, "setBackgroundResource", R.drawable.widget_rounded_btn_oled)
          views.setTextColor(R.id.widget_title, Color.parseColor("#34D399"))
          views.setTextColor(R.id.widget_main_text, Color.WHITE)
          views.setTextColor(R.id.widget_hint_text, Color.parseColor("#6EE7B7"))
          views.setInt(R.id.widget_mosque_header_icon, "setColorFilter", Color.parseColor("#10B981"))
          views.setInt(R.id.widget_maps_pin_icon, "setColorFilter", Color.WHITE)
          views.setInt(R.id.widget_mosque_center_icon, "setColorFilter", Color.parseColor("#10B981"))
        }
        WidgetAppearanceMode.DARK_NORMAL -> {
          views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background)
          views.setInt(R.id.btn_find_mosques_widget, "setBackgroundResource", R.drawable.widget_rounded_btn)
          views.setTextColor(R.id.widget_title, Color.parseColor("#34D399"))
          views.setTextColor(R.id.widget_main_text, Color.WHITE)
          views.setTextColor(R.id.widget_hint_text, Color.parseColor("#6EE7B7"))
          views.setInt(R.id.widget_mosque_header_icon, "setColorFilter", Color.parseColor("#10B981"))
          views.setInt(R.id.widget_maps_pin_icon, "setColorFilter", Color.WHITE)
          views.setInt(R.id.widget_mosque_center_icon, "setColorFilter", Color.parseColor("#10B981"))
        }
      }

      // Intent to open nearby mosques in Google Maps
      val findMosquesIntent = Intent(context, MosqueFinderWidgetProvider::class.java).apply {
        action = ACTION_FIND_MOSQUES
      }
      val findMosquesPendingIntent = PendingIntent.getBroadcast(
        context,
        appWidgetId * 10 + 1,
        findMosquesIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      views.setOnClickPendingIntent(R.id.btn_find_mosques_widget, findMosquesPendingIntent)
      views.setOnClickPendingIntent(R.id.widget_root, findMosquesPendingIntent)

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
      ACTION_FIND_MOSQUES -> {
        updateAllWidgets(context)
        MosqueFinderHelper.openNearbyMosques(context)
      }
      ACTION_WIDGET_PINNED -> {
        updateAllWidgets(context)
        val lang = AppLanguageHelper.getSavedLanguage(context)
        Toast.makeText(
          context,
          AppLanguageHelper.getString("mosque_widget_pinned_success", lang),
          Toast.LENGTH_SHORT
        ).show()
      }
      AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
        updateAllWidgets(context)
      }
    }
  }
}
