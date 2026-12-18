package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.text.format.Formatter
import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Manages Data Saver functionality.
 * When enabled:
 * - The app will NOT use internet from mobile data.
 * - The app will NOT use internet if connected to any portable hotspot (Android, iOS, or metered hotspot).
 * - Regular Wi-Fi (unmetered home/office broadband) won't have any effect on this (internet works normally).
 */
object DataSaverManager {
  private const val TAG = "DataSaverManager"
  private const val PREFS_NAME = "prayer_settings_prefs"
  private const val KEY_DATA_SAVER = "key_data_saver_enabled"

  fun isDataSaverEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_DATA_SAVER, false)
  }

  fun setDataSaverEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
    Log.d(TAG, "Data Saver setting changed to: $enabled")
  }

  enum class NetworkType {
    NONE,
    UNMETERED_WIFI,      // Normal Wi-Fi (Home / Office broadband) -> Allowed
    MOBILE_DATA,         // Cellular 3G/4G/5G -> Blocked when Data Saver is ON
    HOTSPOT,             // Portable Hotspot / Metered Wi-Fi -> Blocked when Data Saver is ON
    OTHER_ALLOWED
  }

  fun getCurrentNetworkType(context: Context): NetworkType {
    return try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return NetworkType.NONE
      val activeNetwork = cm.activeNetwork ?: return NetworkType.NONE
      val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkType.NONE

      if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
        return NetworkType.NONE
      }

      // 1. Mobile Cellular Data
      if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
        return NetworkType.MOBILE_DATA
      }

      // 2. Wi-Fi
      if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
        // Hotspot heuristics:
        // A) Android marks mobile hotspots (both Android & iOS personal hotspots) as metered
        val isMetered = cm.isActiveNetworkMetered || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        // B) Gateway IP heuristics for popular hotspot defaults
        val isHotspotGateway = checkIsHotspotGateway(context)

        if (isMetered || isHotspotGateway) {
          return NetworkType.HOTSPOT
        }

        // Regular Wi-Fi: "Wifi won't have any effect on this"
        return NetworkType.UNMETERED_WIFI
      }

      // 3. Ethernet or unmetered others
      if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
        return NetworkType.UNMETERED_WIFI
      }

      if (cm.isActiveNetworkMetered) NetworkType.HOTSPOT else NetworkType.OTHER_ALLOWED
    } catch (e: Exception) {
      Log.w(TAG, "Error checking network type: ${e.message}")
      NetworkType.NONE
    }
  }

  private fun checkIsHotspotGateway(context: Context): Boolean {
    return try {
      val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return false
      val dhcp = wifiManager.dhcpInfo ?: return false
      @Suppress("DEPRECATION")
      val gatewayIp = Formatter.formatIpAddress(dhcp.gateway)
      // Standard portable hotspot gateway IPs
      gatewayIp == "192.168.43.1" || // Android portable hotspot default
      gatewayIp == "172.20.10.1" ||  // iOS personal hotspot default
      gatewayIp == "192.168.137.1"   // Windows hotspot default
    } catch (_: Exception) {
      false
    }
  }

  fun isInternetAllowedForNetwork(
    isDataSaverEnabled: Boolean,
    netType: NetworkType
  ): Boolean {
    if (!isDataSaverEnabled) {
      return true
    }
    return when (netType) {
      NetworkType.MOBILE_DATA -> false
      NetworkType.HOTSPOT -> false
      NetworkType.UNMETERED_WIFI -> true
      NetworkType.OTHER_ALLOWED -> true
      NetworkType.NONE -> false
    }
  }

  fun isBlockedByDataSaverForNetwork(
    isDataSaverEnabled: Boolean,
    netType: NetworkType
  ): Boolean {
    return isDataSaverEnabled && (netType == NetworkType.MOBILE_DATA || netType == NetworkType.HOTSPOT)
  }

  /**
   * Returns whether the app is allowed to use internet under current Data Saver conditions.
   * If Data Saver is OFF: returns true (if internet capability is present).
   * If Data Saver is ON:
   *   - Mobile data: FALSE (blocked)
   *   - Hotspot / metered Wi-Fi: FALSE (blocked)
   *   - Normal Wi-Fi: TRUE (allowed, Wi-Fi won't have any effect)
   */
  fun isInternetAllowed(context: Context): Boolean {
    val enabled = isDataSaverEnabled(context)
    if (!enabled) return true
    return isInternetAllowedForNetwork(enabled, getCurrentNetworkType(context))
  }

  /**
   * Returns true strictly when Data Saver is enabled AND the active connection is
   * Mobile Data or a Portable/Metered Hotspot.
   */
  fun isBlockedByDataSaver(context: Context): Boolean {
    val enabled = isDataSaverEnabled(context)
    if (!enabled) return false
    return isBlockedByDataSaverForNetwork(enabled, getCurrentNetworkType(context))
  }

  fun getUpdateBlockedMessage(context: Context): String {
    val lang = AppLanguageHelper.getSavedLanguage(context)
    return AppLanguageHelper.getString("data_saver_update_blocked", lang)
  }

  fun getCloudSyncQueuedMessage(context: Context): String {
    val lang = AppLanguageHelper.getSavedLanguage(context)
    return AppLanguageHelper.getString("data_saver_cloud_sync_queued", lang)
  }

  fun getStatusDescription(context: Context, lang: String): String {
    val enabled = isDataSaverEnabled(context)
    if (!enabled) {
      return AppLanguageHelper.getString("data_saver_inactive_desc", lang)
    }
    val netType = getCurrentNetworkType(context)
    return when (netType) {
      NetworkType.MOBILE_DATA -> AppLanguageHelper.getString("data_saver_mobile_blocked", lang)
      NetworkType.HOTSPOT -> AppLanguageHelper.getString("data_saver_hotspot_blocked", lang)
      NetworkType.UNMETERED_WIFI -> AppLanguageHelper.getString("data_saver_wifi_active", lang)
      else -> AppLanguageHelper.getString("data_saver_active_desc", lang)
    }
  }

  /**
   * OkHttp Interceptor to enforce Data Saver blocking across all HTTP clients.
   */
  class DataSaverInterceptor(private val context: Context) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
      if (isDataSaverEnabled(context) && !isInternetAllowed(context)) {
        val netType = getCurrentNetworkType(context)
        val reason = if (netType == NetworkType.MOBILE_DATA) "Mobile Data" else "Hotspot"
        throw IOException("Data Saver is ON: Internet access blocked on $reason. Connect to regular Wi-Fi or turn off Data Saver.")
      }
      return chain.proceed(chain.request())
    }
  }
}
