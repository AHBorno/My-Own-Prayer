package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.MosqueFinderHelper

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

  override fun onReceive(context: Context, intent: Intent?) {
    super.onReceive(context, intent)
    if (intent == null) return

    when (intent.action) {
      ACTION_FIND_MOSQUES -> {
        MosqueFinderHelper.openNearbyMosques(context)
      }
      ACTION_WIDGET_PINNED -> {
        val lang = AppLanguageHelper.getSavedLanguage(context)
        Toast.makeText(
          context,
          AppLanguageHelper.getString("mosque_widget_pinned_success", lang),
          Toast.LENGTH_SHORT
        ).show()
      }
    }
  }
}
