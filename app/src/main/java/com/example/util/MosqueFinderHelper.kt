package com.example.util

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.example.widget.MosqueFinderWidgetProvider

object MosqueFinderHelper {

  /**
   * Opens Google Maps (or the default map provider) searching specifically for "mosques near me".
   */
  fun openNearbyMosques(context: Context) {
    // 1. Try native Google Maps geo search URI
    val geoUri = Uri.parse("geo:0,0?q=mosques+near+me")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
      context.startActivity(mapIntent)
      return
    } catch (_: Exception) {
      // 2. Fallback to generic geo intent without package lock
      val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(genericGeoIntent)
        return
      } catch (_: Exception) {
        // 3. Fallback to Google Maps Web search API
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=mosques+near+me")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
          context.startActivity(webIntent)
        } catch (_: Exception) {
          Toast.makeText(context, "No map application or browser found", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  /**
   * Directs the user to Google Maps offline maps area or downloads section automatically.
   * Uses multiple automated deep-link strategies and explicit actions supported by Google Maps.
   */
  fun openOfflineMaps(context: Context) {
    // Strategy 1: Direct Google Maps Action Intent for Offline Areas
    val offlineActionIntent = Intent("com.google.android.apps.maps.action.OFFLINE_AREAS").apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(offlineActionIntent)
      return
    } catch (_: Exception) {}

    // Strategy 2: Explicit known Component Names for Offline Areas
    val knownComponents = listOf(
      ComponentName("com.google.android.apps.maps", "com.google.android.apps.gmm.offline.OfflineAreasActivity"),
      ComponentName("com.google.android.apps.maps", "com.google.android.maps.offline.OfflineAreaActivity"),
      ComponentName("com.google.android.apps.maps", "com.google.android.apps.gmm.offline.OfflineAreaActivity")
    )
    for (comp in knownComponents) {
      try {
        val compIntent = Intent(Intent.ACTION_VIEW).apply {
          component = comp
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(compIntent)
        return
      } catch (_: Exception) {}
    }

    // Strategy 3: Google Maps layer=offline URI deep-link
    val offlineLayerUri = Uri.parse("http://maps.google.com/maps?layer=offline")
    val offlineIntent = Intent(Intent.ACTION_VIEW, offlineLayerUri).apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(offlineIntent)
      return
    } catch (_: Exception) {}

    // Strategy 4: Launch Google Maps app directly with automated guidance toast
    val launchIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      try {
        context.startActivity(launchIntent)
        val lang = AppLanguageHelper.getSavedLanguage(context)
        val msg = when (lang) {
          "bn" -> "প্রোফাইল ছবিতে ট্যাপ করে 'Offline maps' নির্বাচন করুন"
          "ar" -> "اضغط على صورة حسابك في الخرائط ثم اختر 'الخرائط المتوفرة بلا اتصال'"
          else -> "Tap Profile Icon in Google Maps ➜ Offline maps"
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        return
      } catch (_: Exception) {}
    }

    // Strategy 5: Web tutorial & download guide
    val guideUri = Uri.parse("https://support.google.com/maps/answer/6291838")
    val guideIntent = Intent(Intent.ACTION_VIEW, guideUri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(guideIntent)
    } catch (_: Exception) {
      Toast.makeText(context, "Unable to open Google Maps", Toast.LENGTH_SHORT).show()
    }
  }

  /**
   * Requests pinning the Mosque Finder 1-tap widget directly to the user's home screen.
   */
  fun pinMosqueFinderWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
      val myProvider = ComponentName(context, MosqueFinderWidgetProvider::class.java)
      if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
        val successCallback = PendingIntent.getBroadcast(
          context,
          0,
          Intent(context, MosqueFinderWidgetProvider::class.java).apply {
            action = MosqueFinderWidgetProvider.ACTION_WIDGET_PINNED
          },
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
      }
    }
    return false
  }
}
