package com.example.util

import android.content.Context
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PrayerDatabase
import com.example.data.model.CityLocation
import com.example.data.model.HijriCalendarDay
import com.example.data.model.HijriDate
import com.example.data.model.HijriMonthData
import com.example.data.model.IslamicEvent
import com.example.data.model.PresetCities
import com.example.data.remote.PrayerApiService
import com.example.data.util.AstronomicalPrayerCalculator
import com.example.worker.PrayerSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object HijriDateHelper {

  private val HIJRI_MONTHS_EN = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
    "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
    "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
  )

  private val HIJRI_MONTHS_AR = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
  )

  private val HIJRI_MONTHS_BN = listOf(
    "মুহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি",
    "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান",
    "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"
  )

  private val GREG_MONTHS_BN = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
  )

  private val GREG_MONTHS_AR = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
  )

  private val GREG_MONTHS_EN = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
  )

  private val WEEKDAYS_BN = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
  private val WEEKDAYS_AR = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
  private val WEEKDAYS_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

  private val webCache = mutableMapOf<String, HijriMonthData>()

  private const val PREF_KEY_AUTO_ADJUSTMENT = "hijri_auto_adjustment_enabled"
  private const val PREF_KEY_ACTIVE_ADJUSTMENT = "hijri_adjustment_days"
  private const val PREF_KEY_MANUAL_ADJUSTMENT = "hijri_manual_adjustment_days"
  private const val PREF_KEY_AUTO_DAYS = "hijri_auto_adjustment_days"
  private const val PREF_KEY_AUTO_SOURCE = "hijri_auto_adjustment_source"
  private const val PREF_KEY_AUTO_MODE = "hijri_auto_adjustment_mode"
  private const val PREF_KEY_AUTO_CITY = "hijri_auto_adjustment_city"
  private const val PREF_KEY_AUTO_DATE = "hijri_auto_adjustment_date"
  private const val PREF_KEY_AUTO_TIMESTAMP = "hijri_auto_adjustment_updated_at"
  private const val PREF_KEY_AUTO_ONLINE_DATE = "hijri_auto_online_sync_date"
  private const val PREF_KEY_AUTO_ONLINE_CITY = "hijri_auto_online_sync_city"

  private const val PREF_KEY_SAUDI_ANCHOR_DAY = "hijri_saudi_anchor_day"
  private const val PREF_KEY_SAUDI_ANCHOR_MONTH = "hijri_saudi_anchor_month"
  private const val PREF_KEY_SAUDI_ANCHOR_YEAR = "hijri_saudi_anchor_year"
  private const val PREF_KEY_SAUDI_ANCHOR_CIVIL_DAY = "hijri_saudi_anchor_civil_day"

  const val MODE_LOCAL_SIGHTING = "local_sighting"
  const val MODE_SOLAR_SWEEP = "solar_sweep"

  private const val MAKKAH_LAT = 21.4225
  private const val MAKKAH_LNG = 39.8262

  data class SaudiAnchor(
    val day: Int,
    val month: Int,
    val year: Int,
    val civilDayInt: Int
  ) {
    val startCivilDayInt: Int get() = civilDayInt - (day - 1)
  }

  enum class SolarSweepWave {
    SAUDI_WAVE_1,
    WEST_WAVE_2,
    EAST_WAVE_3
  }

  data class SolarSweepResult(
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val adjustmentDays: Int,
    val wave: SolarSweepWave
  )

  private fun localTodayDateKey(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  }

  private fun resolveCityDetails(
    context: Context,
    city: String,
    country: String,
    latitude: Double?,
    longitude: Double?,
    timeZoneId: String?
  ): CityLocation {
    if (latitude != null && longitude != null && !timeZoneId.isNullOrBlank()) {
      return CityLocation(city, country, latitude, longitude, timeZoneId)
    }
    val selected = try {
      PrayerSyncManager.getSelectedCity(context)
    } catch (_: Exception) {
      null
    }
    if (selected != null && selected.name.equals(city, ignoreCase = true) &&
      (country.isBlank() || selected.country.equals(country, ignoreCase = true))
    ) {
      return selected
    }
    val presetMatch = PresetCities.ALL_CITIES.firstOrNull {
      it.name.equals(city, ignoreCase = true) &&
        (country.isBlank() || it.country.equals(country, ignoreCase = true))
    } ?: PresetCities.ALL_CITIES.firstOrNull {
      it.country.equals(country, ignoreCase = true)
    }
    if (presetMatch != null) {
      return CityLocation(city, country.ifBlank { presetMatch.country }, presetMatch.latitude, presetMatch.longitude, presetMatch.timeZoneId)
    }
    val (lat, lng, tz) = representativeCoordsForCountry(country)
    return CityLocation(city, country, lat, lng, tz)
  }

  /**
   * Returns whether moon sighting adjustment updates automatically based on local sighting
   * (when published for the user's own area) or Saudi -> West -> East solar-sweep calculation.
   */
  fun isAutoAdjustmentEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_KEY_AUTO_ADJUSTMENT, true)
  }

  fun setAutoAdjustmentEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit().putBoolean(PREF_KEY_AUTO_ADJUSTMENT, enabled).apply()
    if (enabled) {
      val city = try {
        PrayerSyncManager.getSelectedCity(context)
      } catch (_: Exception) {
        CityLocation.DEFAULT_CITY
      }
      val fallbackAdj = computeSolarSweepAdjustment(
        date = Date(),
        latitude = city.latitude,
        longitude = city.longitude,
        country = city.country,
        saudiAnchor = getSaudiLiveAnchor(context)
      )
      val autoAdj = if (prefs.contains(PREF_KEY_AUTO_DAYS)) prefs.getInt(PREF_KEY_AUTO_DAYS, fallbackAdj) else fallbackAdj
      prefs.edit().putInt(PREF_KEY_ACTIVE_ADJUSTMENT, autoAdj).apply()
    }
    webCache.clear()
    com.example.widget.HijriDateWidgetProvider.updateAllWidgets(context)
  }

  /**
   * Retrieves the effective Hijri adjustment in days (-2..+2).
   * If auto-adjustment is enabled, returns the active auto-resolved adjustment.
   */
  fun getAdjustment(context: Context): Int {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val isAuto = prefs.getBoolean(PREF_KEY_AUTO_ADJUSTMENT, true)
    return if (isAuto) {
      if (prefs.contains(PREF_KEY_AUTO_DAYS)) {
        prefs.getInt(PREF_KEY_AUTO_DAYS, 1)
      } else {
        val city = try {
          PrayerSyncManager.getSelectedCity(context)
        } catch (_: Exception) {
          CityLocation.DEFAULT_CITY
        }
        computeSolarSweepAdjustment(
          date = Date(),
          latitude = city.latitude,
          longitude = city.longitude,
          country = city.country,
          saudiAnchor = getSaudiLiveAnchor(context)
        )
      }
    } else {
      if (prefs.contains(PREF_KEY_ACTIVE_ADJUSTMENT)) {
        prefs.getInt(PREF_KEY_ACTIVE_ADJUSTMENT, 0)
      } else {
        prefs.getInt(PREF_KEY_MANUAL_ADJUSTMENT, 0)
      }
    }
  }

  fun getAutoAdjustment(context: Context): Int {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    if (prefs.contains(PREF_KEY_AUTO_DAYS)) {
      return prefs.getInt(PREF_KEY_AUTO_DAYS, 1)
    }
    val city = try {
      PrayerSyncManager.getSelectedCity(context)
    } catch (_: Exception) {
      CityLocation.DEFAULT_CITY
    }
    return computeSolarSweepAdjustment(
      date = Date(),
      latitude = city.latitude,
      longitude = city.longitude,
      country = city.country,
      saudiAnchor = getSaudiLiveAnchor(context)
    )
  }

  fun getManualAdjustment(context: Context): Int {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    return prefs.getInt(PREF_KEY_MANUAL_ADJUSTMENT, 0)
  }

  /**
   * Manually sets the adjustment. Disables auto-mode to respect the user's explicit manual override.
   */
  fun setAdjustment(context: Context, adjustment: Int) {
    setManualAdjustment(context, adjustment)
  }

  fun setManualAdjustment(context: Context, adjustment: Int) {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit()
      .putBoolean(PREF_KEY_AUTO_ADJUSTMENT, false)
      .putInt(PREF_KEY_ACTIVE_ADJUSTMENT, adjustment)
      .putInt(PREF_KEY_MANUAL_ADJUSTMENT, adjustment)
      .apply()
    webCache.clear()
    com.example.widget.HijriDateWidgetProvider.updateAllWidgets(context)
  }

  fun getAutoAdjustmentSource(context: Context): String {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    return prefs.getString(PREF_KEY_AUTO_SOURCE, "Solar-Sweep Calculation") ?: "Solar-Sweep Calculation"
  }

  fun getAutoSourceMode(context: Context): String {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    return prefs.getString(PREF_KEY_AUTO_MODE, MODE_SOLAR_SWEEP) ?: MODE_SOLAR_SWEEP
  }

  fun saveSaudiLiveAnchor(
    context: Context,
    day: Int,
    month: Int,
    year: Int,
    referenceDate: Date = Date()
  ) {
    val civilDayInt = dateToLocalCivilDayInt(referenceDate)
    context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
      .edit()
      .putInt(PREF_KEY_SAUDI_ANCHOR_DAY, day)
      .putInt(PREF_KEY_SAUDI_ANCHOR_MONTH, month)
      .putInt(PREF_KEY_SAUDI_ANCHOR_YEAR, year)
      .putInt(PREF_KEY_SAUDI_ANCHOR_CIVIL_DAY, civilDayInt)
      .apply()
  }

  fun getSaudiLiveAnchor(context: Context, referenceDate: Date = Date()): SaudiAnchor? {
    return try {
      val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
      val day = prefs.getInt(PREF_KEY_SAUDI_ANCHOR_DAY, 0)
      val month = prefs.getInt(PREF_KEY_SAUDI_ANCHOR_MONTH, 0)
      val year = prefs.getInt(PREF_KEY_SAUDI_ANCHOR_YEAR, 0)
      val civilDayInt = prefs.getInt(PREF_KEY_SAUDI_ANCHOR_CIVIL_DAY, 0)
      if (day !in 1..30 || month !in 1..12 || year < 1400 || civilDayInt <= 0) {
        return null
      }
      val nowCivil = dateToLocalCivilDayInt(referenceDate)
      // Keep Saudi live anchor valid for at most the active lunation window (~32 days)
      if (abs(nowCivil - civilDayInt) > 32) return null
      SaudiAnchor(day = day, month = month, year = year, civilDayInt = civilDayInt)
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Calculates the exact day adjustment (-2..+2) required so that getHijriDate(date, adj)
   * matches the authoritative live crescent sighting date.
   */
  fun calculateAdjustmentForLiveDate(
    liveDay: Int,
    liveMonth: Int,
    liveYear: Int,
    referenceDate: Date = Date()
  ): Int {
    // 1. Test candidates for an exact date match
    for (candidate in listOf(2, 1, 0, -1, -2)) {
      val h = getHijriDate(referenceDate, adjustmentDays = candidate)
      if (h.year == liveYear && h.month == liveMonth && h.day == liveDay) {
        return candidate
      }
    }
    // 2. Fallback: align by 1st-of-month civil boundary difference so 30th days of even months
    // never jump by an extra day against tabular 29-day even months
    val todayCivil = dateToLocalCivilDayInt(referenceDate)
    val liveMonthStartCivil = todayCivil - (liveDay - 1)
    val tabularFirstCal = hijriToExactTabularDate(liveYear, liveMonth, 1)
    if (tabularFirstCal != null) {
      val tabularFirstCivil = dateToLocalCivilDayInt(tabularFirstCal)
      return (tabularFirstCivil - liveMonthStartCivil).coerceIn(-2, 2)
    }
    val unadjusted = getHijriDate(referenceDate, adjustmentDays = 0)
    val deltaDays = (liveYear - unadjusted.year) * 354 + (liveMonth - unadjusted.month) * 30 + (liveDay - unadjusted.day)
    return deltaDays.coerceIn(-2, 2)
  }

  /**
   * Stores the authoritative local moon sighting date for regions with genuine local sighting data
   * and auto-updates the active adjustment.
   */
  fun processAndStoreLiveHijriDate(
    context: Context,
    city: String,
    country: String,
    liveHijriDay: Int,
    liveHijriMonth: Int,
    liveHijriYear: Int,
    sourceLabel: String? = null,
    referenceDate: Date = Date()
  ): Int {
    val adj = calculateAdjustmentForLiveDate(liveHijriDay, liveHijriMonth, liveHijriYear, referenceDate)
    val resolvedLabel = sourceLabel ?: "Local Moon Sighting ($city, $country)"
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val cityKey = "$city, $country"
    prefs.edit()
      .putInt(PREF_KEY_AUTO_DAYS, adj)
      .putString(PREF_KEY_AUTO_SOURCE, resolvedLabel)
      .putString(PREF_KEY_AUTO_MODE, MODE_LOCAL_SIGHTING)
      .putString(PREF_KEY_AUTO_CITY, cityKey)
      .putString(PREF_KEY_AUTO_DATE, localTodayDateKey())
      .putLong(PREF_KEY_AUTO_TIMESTAMP, System.currentTimeMillis())
      .putString(PREF_KEY_AUTO_ONLINE_DATE, localTodayDateKey())
      .putString(PREF_KEY_AUTO_ONLINE_CITY, cityKey)
      .apply()

    if (isAutoAdjustmentEnabled(context)) {
      prefs.edit().putInt(PREF_KEY_ACTIVE_ADJUSTMENT, adj).apply()
      webCache.clear()
      com.example.widget.HijriDateWidgetProvider.updateAllWidgets(context)
    }
    return adj
  }

  /**
   * Resolves and stores the Solar-Sweep calculation adjustment for a city when no authoritative
   * local announcement feed is published for its country (or while offline).
   */
  fun resolveSolarSweepForCity(
    context: Context,
    city: CityLocation,
    referenceDate: Date = Date()
  ): Int {
    val anchor = getSaudiLiveAnchor(context, referenceDate)
    val sweep = computeSolarSweepHijriDate(
      date = referenceDate,
      latitude = city.latitude,
      longitude = city.longitude,
      country = city.country,
      saudiAnchor = anchor
    )
    val waveTag = when (sweep.wave) {
      SolarSweepWave.SAUDI_WAVE_1 -> "Saudi Sweep"
      SolarSweepWave.WEST_WAVE_2 -> "Westward Sweep"
      SolarSweepWave.EAST_WAVE_3 -> "Eastward Return"
    }
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit()
      .putInt(PREF_KEY_AUTO_DAYS, sweep.adjustmentDays)
      .putString(PREF_KEY_AUTO_SOURCE, "Solar-Sweep ($waveTag: ${city.name})")
      .putString(PREF_KEY_AUTO_MODE, MODE_SOLAR_SWEEP)
      .putString(PREF_KEY_AUTO_CITY, "${city.name}, ${city.country}")
      .putString(PREF_KEY_AUTO_DATE, localTodayDateKey())
      .putLong(PREF_KEY_AUTO_TIMESTAMP, System.currentTimeMillis())
      .apply()

    if (isAutoAdjustmentEnabled(context)) {
      prefs.edit().putInt(PREF_KEY_ACTIVE_ADJUSTMENT, sweep.adjustmentDays).apply()
      webCache.clear()
      com.example.widget.HijriDateWidgetProvider.updateAllWidgets(context)
    }
    return sweep.adjustmentDays
  }

  /**
   * Records that an online local-sighting or Saudi anchor check succeeded today for [city], [country].
   */
  fun markOnlineSyncCompleted(context: Context, city: String, country: String) {
    context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
      .edit()
      .putString(PREF_KEY_AUTO_ONLINE_DATE, localTodayDateKey())
      .putString(PREF_KEY_AUTO_ONLINE_CITY, "$city, $country")
      .apply()
  }

  /**
   * Returns true during moon-sighting transition windows where Ramadan start/end or either Eid day
   * can shift by +/- 1 day after sunset (Sha'ban 28-30, Ramadan 1-2 & 28-30, Shawwal 1-2,
   * Dhu al-Qi'dah 28-30, Dhu al-Hijjah 1-2 & 8-10), evaluating both adjusted and baseline dates.
   */
  fun isCrescentWatchDay(date: Date = Date(), adjustmentDays: Int = 0): Boolean {
    fun matchesWatchWindow(h: HijriDate): Boolean {
      return (h.month in listOf(8, 9, 11) && h.day >= 28) ||
        (h.month in listOf(9, 10, 12) && h.day <= 2) ||
        (h.month == 12 && h.day in 8..10)
    }
    val adjusted = getHijriDate(date, adjustmentDays)
    val baseline = getHijriDate(date, 0)
    return matchesWatchWindow(adjusted) || matchesWatchWindow(baseline)
  }

  /**
   * Priority 1: If genuine LOCAL sighting info is available for the user's area and internet is permitted,
   * fetch and use that directly (Saudi/Gulf -> HJCoSA, Turkey/Azerbaijan -> DIYANET).
   * Priority 2: Otherwise, refresh the Saudi Wave-1 anchor if online & permitted and compute the global
   * Saudi -> West -> East solar-sweep date for the user's exact coordinates (works identically offline).
   */
  suspend fun syncAutoAdjustment(
    context: Context,
    city: String,
    country: String,
    force: Boolean = false,
    latitude: Double? = null,
    longitude: Double? = null,
    timeZoneId: String? = null
  ): Int = withContext(Dispatchers.IO) {
    val resolvedCity = resolveCityDetails(context, city, country, latitude, longitude, timeZoneId)
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val lastUpdated = prefs.getLong(PREF_KEY_AUTO_TIMESTAMP, 0L)
    val lastCity = prefs.getString(PREF_KEY_AUTO_CITY, "") ?: ""
    val lastDate = prefs.getString(PREF_KEY_AUTO_DATE, "") ?: ""
    val lastOnlineDate = prefs.getString(PREF_KEY_AUTO_ONLINE_DATE, "") ?: ""
    val lastOnlineCity = prefs.getString(PREF_KEY_AUTO_ONLINE_CITY, "") ?: ""
    val todayKey = localTodayDateKey()
    val now = System.currentTimeMillis()
    val cityKey = "${resolvedCity.name}, ${resolvedCity.country}"

    val isInternetPermitted = try {
      DataSaverManager.isInternetAllowed(context)
    } catch (_: Exception) {
      true
    }
    val hasOnlineCheckToday = lastOnlineDate == todayKey && lastOnlineCity.equals(cityKey, ignoreCase = true)
    val currentCachedAdj = if (prefs.contains(PREF_KEY_AUTO_DAYS)) {
      prefs.getInt(PREF_KEY_AUTO_DAYS, getCityDefaultAdjustment(resolvedCity))
    } else {
      getCityDefaultAdjustment(resolvedCity)
    }
    val isWatchWindow = isCrescentWatchDay(Date(now), currentCachedAdj)
    val onlineCooldownMillis = if (isWatchWindow) 2 * 3600 * 1000L else 6 * 3600 * 1000L

    // Cache valid within the same local calendar day (12 AM boundary) unless forced, city changed,
    // no online sighting check completed yet today, or crescent-watch 2h evening re-check elapsed.
    if (!force &&
      (now - lastUpdated in 0 until onlineCooldownMillis) &&
      lastDate == todayKey &&
      lastCity.equals(cityKey, ignoreCase = true) &&
      prefs.contains(PREF_KEY_AUTO_DAYS) &&
      (!isInternetPermitted || hasOnlineCheckToday)
    ) {
      if (isAutoAdjustmentEnabled(context)) {
        prefs.edit().putInt(PREF_KEY_ACTIVE_ADJUSTMENT, currentCachedAdj).apply()
      }
      return@withContext currentCachedAdj
    }

    val localCalendarMethod = PrayerApiService.getLocalCalendarMethodIfAuthoritative(resolvedCity.country)

    if (isInternetPermitted) {
      if (localCalendarMethod != null) {
        // Tier 1: Genuine local authority data exists for this country
        val liveDate = fetchLiveHijriFromAlAdhan(
          city = resolvedCity.name,
          country = resolvedCity.country,
          calendarMethod = localCalendarMethod
        )
        if (liveDate != null) {
          val (hDay, hMonth, hYear) = liveDate
          if (localCalendarMethod == "HJCoSA") {
            saveSaudiLiveAnchor(context, hDay, hMonth, hYear)
          }
          return@withContext processAndStoreLiveHijriDate(
            context = context,
            city = resolvedCity.name,
            country = resolvedCity.country,
            liveHijriDay = hDay,
            liveHijriMonth = hMonth,
            liveHijriYear = hYear,
            sourceLabel = "Local Sighting ($localCalendarMethod: ${resolvedCity.name})"
          )
        }
      } else {
        // Tier 2 online enhancement: refresh Saudi HJCoSA Wave-1 anchor only (never copy Saudi directly to other areas)
        val saudiLive = fetchLiveHijriFromAlAdhan(
          city = "Makkah",
          country = "Saudi Arabia",
          calendarMethod = "HJCoSA"
        )
        if (saudiLive != null) {
          saveSaudiLiveAnchor(context, saudiLive.first, saudiLive.second, saudiLive.third)
          prefs.edit()
            .putString(PREF_KEY_AUTO_ONLINE_DATE, todayKey)
            .putString(PREF_KEY_AUTO_ONLINE_CITY, cityKey)
            .apply()
        }
      }
    }

    // Tier 2 (or offline Tier 1 fallback): Solar-Sweep Saudi -> West -> East calculation
    return@withContext resolveSolarSweepForCity(context, resolvedCity)
  }

  private fun fetchLiveHijriFromAlAdhan(
    city: String,
    country: String,
    calendarMethod: String
  ): Triple<Int, Int, Int>? {
    return try {
      val encodedCity = URLEncoder.encode(city, "UTF-8")
      val encodedCountry = URLEncoder.encode(country, "UTF-8")
      val encodedMethod = URLEncoder.encode(calendarMethod, "UTF-8")
      val url = "https://api.aladhan.com/v1/timingsByCity?city=$encodedCity&country=$encodedCountry&calendarMethod=$encodedMethod"
      val request = Request.Builder().url(url).build()
      PrayerApiService.sharedOkHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        val body = response.body?.string() ?: return null
        val root = JSONObject(body)
        val hijriObj = root.optJSONObject("data")?.optJSONObject("date")?.optJSONObject("hijri")
          ?: return null
        val hDay = hijriObj.optString("day").trim().toIntOrNull() ?: return null
        val hMonth = hijriObj.optJSONObject("month")?.optInt("number") ?: return null
        val hYear = hijriObj.optString("year").trim().toIntOrNull() ?: return null
        Triple(hDay, hMonth, hYear)
      }
    } catch (e: Exception) {
      android.util.Log.w("HijriDateHelper", "Failed to fetch live Hijri ($calendarMethod) for $city, $country: ${e.message}")
      null
    }
  }

  fun getCityDefaultAdjustment(city: CityLocation, referenceDate: Date = Date()): Int {
    return computeSolarSweepAdjustment(
      date = referenceDate,
      latitude = city.latitude,
      longitude = city.longitude,
      country = city.country
    )
  }

  fun getCountryDefaultAdjustment(country: String, referenceDate: Date = Date()): Int {
    val (lat, lng, _) = representativeCoordsForCountry(country)
    return computeSolarSweepAdjustment(
      date = referenceDate,
      latitude = lat,
      longitude = lng,
      country = country
    )
  }

  private fun representativeCoordsForCountry(country: String): Triple<Double, Double, String> {
    val c = country.trim().lowercase(Locale.US)
    val preset = PresetCities.ALL_CITIES.firstOrNull { it.country.equals(country.trim(), ignoreCase = true) }
    if (preset != null) {
      return Triple(preset.latitude, preset.longitude, preset.timeZoneId)
    }
    return when {
      c.contains("bangladesh") -> Triple(23.8103, 90.4125, "Asia/Dhaka")
      c.contains("pakistan") -> Triple(24.8607, 67.0011, "Asia/Karachi")
      c.contains("india") -> Triple(28.6139, 77.2090, "Asia/Kolkata")
      c.contains("sri lanka") -> Triple(6.9271, 79.8612, "Asia/Colombo")
      c.contains("indonesia") -> Triple(-6.2088, 106.8456, "Asia/Jakarta")
      c.contains("malaysia") -> Triple(3.1390, 101.6869, "Asia/Kuala_Lumpur")
      c.contains("singapore") -> Triple(1.3521, 103.8198, "Asia/Singapore")
      c.contains("saudi") || c.contains("arabia") -> Triple(MAKKAH_LAT, MAKKAH_LNG, "Asia/Riyadh")
      c.contains("uae") || c.contains("emirates") || c.contains("dubai") -> Triple(25.2048, 55.2708, "Asia/Dubai")
      c.contains("turkey") || c.contains("türkiye") || c.contains("turkiye") -> Triple(41.0082, 28.9784, "Europe/Istanbul")
      c.contains("egypt") -> Triple(30.0444, 31.2357, "Africa/Cairo")
      c.contains("morocco") -> Triple(33.5731, -7.5898, "Africa/Casablanca")
      c.contains("united kingdom") || c.contains("uk") -> Triple(51.5072, -0.1276, "Europe/London")
      c.contains("united states") || c.contains("usa") -> Triple(40.7128, -74.0060, "America/New_York")
      c.contains("canada") -> Triple(43.6532, -79.3832, "America/Toronto")
      c.contains("australia") -> Triple(-33.8688, 151.2093, "Australia/Sydney")
      else -> Triple(MAKKAH_LAT, MAKKAH_LNG, "Asia/Riyadh")
    }
  }

  /**
   * Computes the Hijri date and tabular offset for any Earth coordinates using the global
   * Saudi -> West -> East solar-sweep rule anchored on New Moon conjunction + local sunset geometry.
   * Always resolves against the user's local 12:00 AM Gregorian civil date.
   */
  fun computeSolarSweepHijriDate(
    date: Date,
    latitude: Double,
    longitude: Double,
    country: String = "",
    saudiAnchor: SaudiAnchor? = null
  ): SolarSweepResult {
    val targetCivilDay = dateToLocalCivilDayInt(date)
    val cal = Calendar.getInstance().apply { time = date }
    val gYear = cal.get(Calendar.YEAR)
    val gMonth = cal.get(Calendar.MONTH) + 1
    val approxDecimalYear = gYear + (gMonth - 0.5) / 12.0
    var k = floor((approxDecimalYear - 2000.0) * 12.3685).roundToIntSafe()

    val wave = classifySolarSweepWave(longitude, country)

    fun startCivilForLunation(lunK: Int): Pair<Int, Double> {
      val nmJd = newMoonJulianDayUtc(lunK)
      val baseSaudiStart = computeSaudiWaveStartCivilDay(nmJd)
      val saudiStart = if (saudiAnchor != null) {
        val anchorStart = saudiAnchor.startCivilDayInt
        if (abs(anchorStart - baseSaudiStart) <= 2) anchorStart else baseSaudiStart
      } else {
        baseSaudiStart
      }
      val cityStart = when (wave) {
        SolarSweepWave.SAUDI_WAVE_1 -> saudiStart
        SolarSweepWave.WEST_WAVE_2 -> saudiStart // West receives on the same westward sunset sweep as Saudi
        SolarSweepWave.EAST_WAVE_3 -> {
          val eveningBeforeStart = saudiStart - 1
          val eastSunsetJd = computeSunsetJulianDayUtc(latitude, longitude, eveningBeforeStart)
          if (eastSunsetJd > nmJd) {
            val metrics = computeLunarCrescentMetricsAtJd(eastSunsetJd, nmJd, latitude, longitude)
            if (metrics.ageHours >= 18.0 && metrics.moonAltitudeDeg >= 4.0 && metrics.arclDeg >= 8.5) {
              saudiStart
            } else {
              saudiStart + 1
            }
          } else {
            saudiStart + 1
          }
        }
      }
      return cityStart to nmJd
    }

    while (startCivilForLunation(k).first > targetCivilDay) {
      k -= 1
    }
    while (startCivilForLunation(k + 1).first <= targetCivilDay) {
      k += 1
    }

    val (monthStartCivil, _) = startCivilForLunation(k)
    val (nextMonthStartCivil, _) = startCivilForLunation(k + 1)
    val hDay = (targetCivilDay - monthStartCivil + 1).coerceIn(1, 30)

    // Mid-month civil JD unambiguously identifies Hijri (year, month) in tabular Umm al-Qura
    val midMonthJd = (monthStartCivil + 15) - 0.5
    val (hYear, hMonth, _) = julianDayToHijri(midMonthJd)

    // Align month start against tabular 1st of month so adjustmentDays (-2..+2) stays stable all month
    val targetAlignYear: Int
    val targetAlignMonth: Int
    val targetActualStartCivil: Int
    if (hDay >= 29) {
      // Near month boundary, align on upcoming month's 1st day so tabular 29- vs 30-day lengths never slip by 1 day
      val nextMidJd = (nextMonthStartCivil + 15) - 0.5
      val (ny, nm, _) = julianDayToHijri(nextMidJd)
      targetAlignYear = ny
      targetAlignMonth = nm
      targetActualStartCivil = nextMonthStartCivil
    } else {
      targetAlignYear = hYear
      targetAlignMonth = hMonth
      targetActualStartCivil = monthStartCivil
    }
    val tabularFirstCal = hijriToExactTabularDate(targetAlignYear, targetAlignMonth, 1)
    val adj = if (tabularFirstCal != null) {
      (dateToLocalCivilDayInt(tabularFirstCal) - targetActualStartCivil).coerceIn(-2, 2)
    } else {
      calculateAdjustmentForLiveDate(hDay, hMonth, hYear, date)
    }

    return SolarSweepResult(
      hijriYear = hYear,
      hijriMonth = hMonth,
      hijriDay = hDay,
      adjustmentDays = adj,
      wave = wave
    )
  }

  fun computeSolarSweepAdjustment(
    date: Date,
    latitude: Double,
    longitude: Double,
    country: String = "",
    saudiAnchor: SaudiAnchor? = null
  ): Int {
    return computeSolarSweepHijriDate(date, latitude, longitude, country, saudiAnchor).adjustmentDays
  }

  fun classifySolarSweepWave(longitude: Double, country: String = ""): SolarSweepWave {
    val c = country.trim().lowercase(Locale.US)
    val isSaudiGulfAnchorCountry = c.contains("saudi") || c.contains("arabia") ||
      c.contains("emirates") || c.contains("dubai") || c.contains("uae") ||
      c.contains("qatar") || c.contains("kuwait") || c.contains("bahrain") ||
      c.contains("oman") || c.contains("yemen") || c.contains("jordan") ||
      c.contains("palestine")
    return when {
      isSaudiGulfAnchorCountry || longitude in 32.0..60.0 -> SolarSweepWave.SAUDI_WAVE_1
      longitude < 32.0 -> SolarSweepWave.WEST_WAVE_2
      else -> SolarSweepWave.EAST_WAVE_3
    }
  }

  private fun computeSaudiWaveStartCivilDay(nmJd: Double): Int {
    val nmCivilDay = floor(nmJd + 0.5).toInt()
    for (eveningCivilDay in (nmCivilDay - 1)..(nmCivilDay + 2)) {
      val makkahSunsetJd = computeSunsetJulianDayUtc(MAKKAH_LAT, MAKKAH_LNG, eveningCivilDay)
      if (makkahSunsetJd > nmJd) {
        val metrics = computeLunarCrescentMetricsAtJd(makkahSunsetJd, nmJd, MAKKAH_LAT, MAKKAH_LNG)
        if (metrics.ageHours >= 11.5 && metrics.moonAltitudeDeg >= -0.25) {
          return eveningCivilDay + 1
        }
      }
    }
    return nmCivilDay + 2
  }

  private fun dateToLocalCivilDayInt(date: Date): Int {
    val cal = Calendar.getInstance().apply { time = date }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return floor(gregorianToJulianDay(y, m, d) + 0.5).toInt()
  }

  private fun hijriToExactTabularDate(hYear: Int, hMonth: Int, hDay: Int): Date? {
    val approx = hijriToApproximateGregorian(hYear, hMonth, hDay)
    val cal = Calendar.getInstance().apply { time = approx }
    for (shift in -5..5) {
      val probe = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, shift) }
      val h = getHijriDate(probe.time, 0)
      if (h.year == hYear && h.month == hMonth && h.day == hDay) {
        return probe.time
      }
    }
    return null
  }

  /**
   * Convert Gregorian Date to HijriDate using Umm al-Qura / Tabular astronomical algorithm
   * shifted by [adjustmentDays]. Rolls over at local 12:00 AM together with the Gregorian date.
   */
  fun getHijriDate(date: Date, adjustmentDays: Int = 0): HijriDate {
    val cal = Calendar.getInstance()
    cal.time = date
    if (adjustmentDays != 0) {
      cal.add(Calendar.DAY_OF_YEAR, adjustmentDays)
    }

    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1 // 1-12
    val day = cal.get(Calendar.DAY_OF_MONTH)

    val jd = gregorianToJulianDay(year, month, day)
    val (hYear, hMonth, hDay) = julianDayToHijri(jd)

    val safeMonthIdx = (hMonth - 1).coerceIn(0, 11)
    val events = getIslamicEvents(hDay, hMonth)

    return HijriDate(
      day = hDay,
      month = hMonth,
      monthNameEn = HIJRI_MONTHS_EN[safeMonthIdx],
      monthNameAr = HIJRI_MONTHS_AR[safeMonthIdx],
      monthNameBn = HIJRI_MONTHS_BN[safeMonthIdx],
      year = hYear,
      events = events.map { it.titleEn }
    )
  }

  fun formatHijriDate(hijriDate: HijriDate, lang: String): String {
    return formatHijriDateFromParts(hijriDate.day, hijriDate.month, hijriDate.year, lang)
  }

  fun formatHijriDateFromParts(day: Int, month: Int, year: Int, lang: String): String {
    val safeMonthIdx = (month - 1).coerceIn(0, 11)
    val dayStr = AppLanguageHelper.localizeNumbers(day.toString(), lang)
    val yearStr = AppLanguageHelper.localizeNumbers(year.toString(), lang)
    return when (lang) {
      AppLanguageHelper.LANG_BN -> "$dayStr ${HIJRI_MONTHS_BN[safeMonthIdx]} $yearStr হিজরি"
      AppLanguageHelper.LANG_AR -> "$dayStr ${HIJRI_MONTHS_AR[safeMonthIdx]} $yearStr هـ"
      else -> "$dayStr ${HIJRI_MONTHS_EN[safeMonthIdx]} $yearStr AH"
    }
  }

  fun formatGregorianDate(date: Date, lang: String): String {
    val cal = Calendar.getInstance().apply { time = date }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
    val year = cal.get(Calendar.YEAR)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat

    val dayStr = AppLanguageHelper.localizeNumbers(day.toString(), lang)
    val yearStr = AppLanguageHelper.localizeNumbers(year.toString(), lang)

    return when (lang) {
      AppLanguageHelper.LANG_BN -> {
        val weekday = when (dayOfWeek) {
          Calendar.SUNDAY -> "রবিবার"
          Calendar.MONDAY -> "সোমবার"
          Calendar.TUESDAY -> "মঙ্গলবার"
          Calendar.WEDNESDAY -> "বুধবার"
          Calendar.THURSDAY -> "বৃহস্পতিবার"
          Calendar.FRIDAY -> "শুক্রবার"
          else -> "শনিবার"
        }
        "$weekday, $dayStr ${GREG_MONTHS_BN[monthIdx]} $yearStr"
      }
      AppLanguageHelper.LANG_AR -> {
        val weekday = when (dayOfWeek) {
          Calendar.SUNDAY -> "الأحد"
          Calendar.MONDAY -> "الاثنين"
          Calendar.TUESDAY -> "الثلاثاء"
          Calendar.WEDNESDAY -> "الأربعاء"
          Calendar.THURSDAY -> "الخميس"
          Calendar.FRIDAY -> "الجمعة"
          else -> "السبت"
        }
        "$weekday، $dayStr ${GREG_MONTHS_AR[monthIdx]} $yearStr"
      }
      else -> {
        val weekday = when (dayOfWeek) {
          Calendar.SUNDAY -> "Sun"
          Calendar.MONDAY -> "Mon"
          Calendar.TUESDAY -> "Tue"
          Calendar.WEDNESDAY -> "Wed"
          Calendar.THURSDAY -> "Thu"
          Calendar.FRIDAY -> "Fri"
          else -> "Sat"
        }
        "$weekday, ${GREG_MONTHS_EN[monthIdx].take(3)} $day, $year"
      }
    }
  }

  fun getWeekdayLabels(lang: String): List<String> {
    return when (lang) {
      AppLanguageHelper.LANG_BN -> WEEKDAYS_BN
      AppLanguageHelper.LANG_AR -> WEEKDAYS_AR
      else -> WEEKDAYS_EN
    }
  }

  /**
   * Generates calendar month data for a given Hijri month and year.
   * When online and permitted by Data Saver, fetches synchronized month calendar from AlAdhan API
   * using either the genuine local authority method (for local sighting areas) or
   * `calendarMethod=MATHEMATICAL&adjustment=$adjustmentDays` (so Solar-Sweep and manual offsets match 1:1).
   */
  suspend fun getHijriMonthCalendar(
    targetHijriYear: Int,
    targetHijriMonth: Int,
    adjustmentDays: Int = 0,
    forceRefresh: Boolean = false,
    country: String = "",
    isAutoMode: Boolean = true
  ): HijriMonthData = withContext(Dispatchers.IO) {
    val todayKey = localTodayDateKey()
    val localMethod = if (isAutoMode && country.isNotBlank()) {
      PrayerApiService.getLocalCalendarMethodIfAuthoritative(country)
    } else {
      null
    }
    val cacheKey = "$todayKey-$targetHijriYear-$targetHijriMonth-$adjustmentDays-${localMethod ?: "MATHEMATICAL"}"
    if (!forceRefresh && webCache.containsKey(cacheKey)) {
      return@withContext webCache[cacheKey]!!
    }

    // 1. First generate local astronomical month data as instant fallback
    val localData = computeLocalHijriMonth(targetHijriYear, targetHijriMonth, adjustmentDays)

    // 2. Try fetching from Web (AlAdhan API) via Data-Saver-guarded client
    try {
      val webData = fetchHijriMonthFromWeb(
        hYear = targetHijriYear,
        hMonth = targetHijriMonth,
        adjustment = adjustmentDays,
        localMethod = localMethod
      )
      if (webData != null) {
        webCache[cacheKey] = webData
        return@withContext webData
      }
    } catch (_: Exception) {
      // Fallback to local computed data
    }

    // Do not cache offline fallback into webCache so reopening while online always fetches fresh web/local data
    return@withContext localData
  }

  private fun fetchHijriMonthFromWeb(
    hYear: Int,
    hMonth: Int,
    adjustment: Int,
    localMethod: String? = null
  ): HijriMonthData? {
    val url = if (localMethod != null) {
      "https://api.aladhan.com/v1/hijriCalendar/$hYear/$hMonth?calendarMethod=$localMethod"
    } else {
      "https://api.aladhan.com/v1/hijriCalendar/$hYear/$hMonth?calendarMethod=MATHEMATICAL&adjustment=$adjustment"
    }
    val request = Request.Builder().url(url).build()
    val body = PrayerApiService.sharedOkHttpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return null
      response.body?.string()
    } ?: return null

    val rootJson = JSONObject(body)
    if (rootJson.optInt("code") != 200) return null

    val dataArray = rootJson.optJSONArray("data") ?: return null
    if (dataArray.length() == 0) return null

    val days = mutableListOf<HijriCalendarDay>()
    val todayCal = Calendar.getInstance()
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayMonth = todayCal.get(Calendar.MONTH) + 1
    val todayYear = todayCal.get(Calendar.YEAR)

    var firstGregMonth = 1
    var firstGregYear = todayYear
    var lastGregMonth = 1
    var lastGregYear = todayYear

    for (i in 0 until dataArray.length()) {
      val dayObj = dataArray.getJSONObject(i)
      val hijriObj = dayObj.getJSONObject("date").getJSONObject("hijri")
      val gregObj = dayObj.getJSONObject("date").getJSONObject("gregorian")

      val hD = hijriObj.getString("day").toIntOrNull() ?: (i + 1)
      val hM = hijriObj.getJSONObject("month").getInt("number")
      val hY = hijriObj.getString("year").toIntOrNull() ?: hYear

      val gD = gregObj.getString("day").toIntOrNull() ?: 1
      val gM = gregObj.getJSONObject("month").getInt("number")
      val gY = gregObj.getString("year").toIntOrNull() ?: todayYear

      val cal = Calendar.getInstance().apply { set(gY, gM - 1, gD) }
      val dow = cal.get(Calendar.DAY_OF_WEEK)

      if (i == 0) {
        firstGregMonth = gM
        firstGregYear = gY
      }
      if (i == dataArray.length() - 1) {
        lastGregMonth = gM
        lastGregYear = gY
      }

      val isToday = (gD == todayDay && gM == todayMonth && gY == todayYear)
      val isWhiteDay = (hD in 13..15)
      val isFriday = (dow == Calendar.FRIDAY)
      val isMonOrThu = (dow == Calendar.MONDAY || dow == Calendar.THURSDAY)
      val events = getIslamicEvents(hD, hM)

      days.add(
        HijriCalendarDay(
          hijriDay = hD,
          hijriMonth = hM,
          hijriYear = hY,
          gregorianDay = gD,
          gregorianMonth = gM,
          gregorianYear = gY,
          dayOfWeek = dow,
          isCurrentMonth = true,
          isToday = isToday,
          isWhiteDay = isWhiteDay,
          isFriday = isFriday,
          isMondayOrThursday = isMonOrThu,
          events = events
        )
      )
    }

    // Pad beginning of week (if 1st day of month is not Sunday)
    val firstDayDow = days.first().dayOfWeek
    val paddedDays = mutableListOf<HijriCalendarDay>()
    if (firstDayDow > Calendar.SUNDAY) {
      val calFirst = Calendar.getInstance().apply {
        set(days.first().gregorianYear, days.first().gregorianMonth - 1, days.first().gregorianDay)
      }
      for (offset in (firstDayDow - 1) downTo 1) {
        val prevCal = Calendar.getInstance().apply {
          timeInMillis = calFirst.timeInMillis - (offset * 24 * 3600 * 1000L)
        }
        val prevHijri = getHijriDate(prevCal.time, adjustment)
        paddedDays.add(
          HijriCalendarDay(
            hijriDay = prevHijri.day,
            hijriMonth = prevHijri.month,
            hijriYear = prevHijri.year,
            gregorianDay = prevCal.get(Calendar.DAY_OF_MONTH),
            gregorianMonth = prevCal.get(Calendar.MONTH) + 1,
            gregorianYear = prevCal.get(Calendar.YEAR),
            dayOfWeek = prevCal.get(Calendar.DAY_OF_WEEK),
            isCurrentMonth = false,
            isToday = false,
            isWhiteDay = false,
            events = emptyList()
          )
        )
      }
    }
    paddedDays.addAll(days)

    val monthIdx = (hMonth - 1).coerceIn(0, 11)
    val spanEn = "${GREG_MONTHS_EN[firstGregMonth - 1].take(3)} $firstGregYear - ${GREG_MONTHS_EN[lastGregMonth - 1].take(3)} $lastGregYear"
    val spanBn = "${GREG_MONTHS_BN[firstGregMonth - 1]} - ${GREG_MONTHS_BN[lastGregMonth - 1]} $lastGregYear"
    val spanAr = "${GREG_MONTHS_AR[firstGregMonth - 1]} - ${GREG_MONTHS_AR[lastGregMonth - 1]} $lastGregYear"

    return HijriMonthData(
      hijriYear = hYear,
      hijriMonth = hMonth,
      hijriMonthNameEn = HIJRI_MONTHS_EN[monthIdx],
      hijriMonthNameAr = HIJRI_MONTHS_AR[monthIdx],
      hijriMonthNameBn = HIJRI_MONTHS_BN[monthIdx],
      gregorianSpanEn = spanEn,
      gregorianSpanBn = spanBn,
      gregorianSpanAr = spanAr,
      days = paddedDays,
      isFromWeb = true
    )
  }

  private fun computeLocalHijriMonth(hYear: Int, hMonth: Int, adjustment: Int): HijriMonthData {
    val monthIdx = (hMonth - 1).coerceIn(0, 11)
    val daysInMonth = if (hMonth % 2 == 1 || (hMonth == 12 && isHijriLeapYear(hYear))) 30 else 29

    val approxGregDate = hijriToApproximateGregorian(hYear, hMonth, 1)
    val cal = Calendar.getInstance().apply { time = approxGregDate }

    // Align to exact 1st of Hijri month
    var attempts = 0
    while (attempts < 10) {
      val h = getHijriDate(cal.time, adjustment)
      if (h.year == hYear && h.month == hMonth && h.day == 1) break
      if (h.year < hYear || (h.year == hYear && h.month < hMonth) || (h.year == hYear && h.month == hMonth && h.day > 15)) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
      } else if (h.day > 1) {
        cal.add(Calendar.DAY_OF_YEAR, -(h.day - 1))
      } else {
        cal.add(Calendar.DAY_OF_YEAR, 1)
      }
      attempts++
    }

    val todayCal = Calendar.getInstance()
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayMonth = todayCal.get(Calendar.MONTH) + 1
    val todayYear = todayCal.get(Calendar.YEAR)

    val days = mutableListOf<HijriCalendarDay>()
    val startCal = cal.clone() as Calendar

    for (d in 1..daysInMonth) {
      val gD = cal.get(Calendar.DAY_OF_MONTH)
      val gM = cal.get(Calendar.MONTH) + 1
      val gY = cal.get(Calendar.YEAR)
      val dow = cal.get(Calendar.DAY_OF_WEEK)

      val isToday = (gD == todayDay && gM == todayMonth && gY == todayYear)
      val isWhiteDay = (d in 13..15)
      val isFriday = (dow == Calendar.FRIDAY)
      val isMonOrThu = (dow == Calendar.MONDAY || dow == Calendar.THURSDAY)
      val events = getIslamicEvents(d, hMonth)

      days.add(
        HijriCalendarDay(
          hijriDay = d,
          hijriMonth = hMonth,
          hijriYear = hYear,
          gregorianDay = gD,
          gregorianMonth = gM,
          gregorianYear = gY,
          dayOfWeek = dow,
          isCurrentMonth = true,
          isToday = isToday,
          isWhiteDay = isWhiteDay,
          isFriday = isFriday,
          isMondayOrThursday = isMonOrThu,
          events = events
        )
      )
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }

    val firstDayDow = days.first().dayOfWeek
    val paddedDays = mutableListOf<HijriCalendarDay>()
    if (firstDayDow > Calendar.SUNDAY) {
      for (offset in (firstDayDow - 1) downTo 1) {
        val prevCal = (startCal.clone() as Calendar).apply {
          add(Calendar.DAY_OF_YEAR, -offset)
        }
        val prevHijri = getHijriDate(prevCal.time, adjustment)
        paddedDays.add(
          HijriCalendarDay(
            hijriDay = prevHijri.day,
            hijriMonth = prevHijri.month,
            hijriYear = prevHijri.year,
            gregorianDay = prevCal.get(Calendar.DAY_OF_MONTH),
            gregorianMonth = prevCal.get(Calendar.MONTH) + 1,
            gregorianYear = prevCal.get(Calendar.YEAR),
            dayOfWeek = prevCal.get(Calendar.DAY_OF_WEEK),
            isCurrentMonth = false,
            isToday = false,
            isWhiteDay = false,
            events = emptyList()
          )
        )
      }
    }
    paddedDays.addAll(days)

    val firstG = days.first()
    val lastG = days.last()
    val spanEn = "${GREG_MONTHS_EN[firstG.gregorianMonth - 1].take(3)} - ${GREG_MONTHS_EN[lastG.gregorianMonth - 1].take(3)} ${lastG.gregorianYear}"
    val spanBn = "${GREG_MONTHS_BN[firstG.gregorianMonth - 1]} - ${GREG_MONTHS_BN[lastG.gregorianMonth - 1]} ${lastG.gregorianYear}"
    val spanAr = "${GREG_MONTHS_AR[firstG.gregorianMonth - 1]} - ${GREG_MONTHS_AR[lastG.gregorianMonth - 1]} ${lastG.gregorianYear}"

    return HijriMonthData(
      hijriYear = hYear,
      hijriMonth = hMonth,
      hijriMonthNameEn = HIJRI_MONTHS_EN[monthIdx],
      hijriMonthNameAr = HIJRI_MONTHS_AR[monthIdx],
      hijriMonthNameBn = HIJRI_MONTHS_BN[monthIdx],
      gregorianSpanEn = spanEn,
      gregorianSpanBn = spanBn,
      gregorianSpanAr = spanAr,
      days = paddedDays,
      isFromWeb = false
    )
  }

  fun getIslamicEvents(hDay: Int, hMonth: Int): List<IslamicEvent> {
    val events = mutableListOf<IslamicEvent>()

    when (hMonth) {
      1 -> { // Muharram
        if (hDay == 1) events.add(IslamicEvent("Islamic New Year", "হিজরি নববর্ষ", "رأس السنة الهجرية", isMajorHoliday = true))
        if (hDay in 9..10) events.add(IslamicEvent("Ashura & Tasu'a", "আশুরা ও তাসূআ", "عاشوراء وتاسوعاء", isFastingRecommended = true))
      }
      3 -> { // Rabi' al-Awwal
        if (hDay == 12) events.add(IslamicEvent("Mawlid an-Nabi", "ঈদে মিলাদুন্নবী (সা.)", "المولد النبوي الشريف", isMajorHoliday = true))
      }
      7 -> { // Rajab
        if (hDay == 27) events.add(IslamicEvent("Isra and Mi'raj", "শবে মেরাজ", "الإسراء والمعراج", isMajorHoliday = true))
      }
      8 -> { // Sha'ban
        if (hDay == 15) events.add(IslamicEvent("Shab-e-Barat (Mid-Sha'ban)", "শবে বরাত (লাইলাতুল বারাআত)", "ليلة النصف من شعبان", isFastingRecommended = true))
      }
      9 -> { // Ramadan
        if (hDay == 1) events.add(IslamicEvent("1st of Ramadan", "রমজানের ১ম দিন", "أول أيام رمضان المبارك", isMajorHoliday = true, isFastingRecommended = true))
        if (hDay in listOf(21, 23, 25, 27, 29)) events.add(IslamicEvent("Laylat al-Qadr (Odd Night)", "শবে কদর (বেজোড় রাত)", "ليلة القدر", isMajorHoliday = true))
      }
      10 -> { // Shawwal
        if (hDay == 1) events.add(IslamicEvent("Eid al-Fitr", "ঈদুল ফিতর", "عيد الفطر المبارك", isMajorHoliday = true))
        if (hDay in 2..3) events.add(IslamicEvent("Eid al-Fitr Days", "ঈদুল ফিতরের দিনসমূহ", "أيام عيد الفطر", isMajorHoliday = true))
        if (hDay in 2..30) events.add(IslamicEvent("Six Fasts of Shawwal", "শাওয়ালের ৬ রোজা (মুস্তাহাব)", "ست من شوال", isFastingRecommended = true))
      }
      11 -> { // Dhu al-Qi'dah
        if (hDay == 1) events.add(IslamicEvent("Sacred Month", "পবিত্র হারাম মাস", "الأشهر الحرم"))
      }
      12 -> { // Dhu al-Hijjah
        if (hDay in 1..9) events.add(IslamicEvent("First 10 Days of Dhu al-Hijjah", "জিলহজের প্রথম ১০ দিন (ফজিলতপূর্ণ)", "عشر ذي الحجة", isFastingRecommended = true))
        if (hDay == 8) events.add(IslamicEvent("Day of Tarwiyah", "তারবিয়ার দিন (হজের সূচনা)", "يوم التروية"))
        if (hDay == 9) events.add(IslamicEvent("Day of Arafah", "আরাফার দিন (রোজা সুন্নত)", "يوم عرفة", isMajorHoliday = true, isFastingRecommended = true))
        if (hDay == 10) events.add(IslamicEvent("Eid al-Adha", "ঈদুল আজহা", "عيد الأضحى المبارك", isMajorHoliday = true))
        if (hDay in 11..13) events.add(IslamicEvent("Ayyam at-Tashriq", "আইয়ামে তাশরিক", "أيام التشريق"))
      }
    }

    if (hDay in 13..15) {
      events.add(IslamicEvent("Ayyam al-Beed (White Days)", "আইয়ামে বিজ (নফল রোজা)", "الأيام البيض", isFastingRecommended = true))
    }

    return events
  }

  // --- Algorithmic Astronomy Helpers ---

  private fun isHijriLeapYear(year: Int): Boolean {
    val mod = ((11 * year) + 14) % 30
    return mod < 11
  }

  private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = (y / 100).toDouble().toInt()
    val b = 2 - a + (a / 4)
    return (365.25 * (y + 4716)).toInt() + (30.6001 * (m + 1)).toInt() + day + b - 1524.5
  }

  private fun julianDayToHijri(jd: Double): Triple<Int, Int, Int> {
    val epoch = 1948439.5
    val l = (jd - epoch).toInt() + 10632
    val n = ((l - 1) / 10631).toInt()
    val l1 = l - 10631 * n + 354
    val j = (((10985 - l1) / 5316).toInt()) * (((50 * l1) / 17719).toInt()) +
      ((l1 / 5670).toInt()) * (((43 * l1) / 15238).toInt())
    val l2 = l1 - (((30 - j) / 15).toInt()) * (((17719 * j) / 50).toInt()) -
      ((j / 16).toInt()) * (((15238 * j) / 43).toInt()) + 29
    val m = ((24 * l2) / 709).toInt()
    val d = l2 - ((709 * m) / 24).toInt()
    val y = 30 * n + j - 30

    return Triple(y, m, d)
  }

  private fun hijriToApproximateGregorian(hYear: Int, hMonth: Int, hDay: Int): Date {
    val epoch = 1948439.5
    val jd = ((11 * hYear + 3) / 30).toInt() + 354 * hYear + 30 * hMonth - ((hMonth - 1) / 2).toInt() + hDay + epoch - 385
    val z = (jd + 0.5).toInt()
    val a = if (z < 2299161) z else {
      val alpha = (((z - 1867216.25) / 36524.25).toInt())
      z + 1 + alpha - (alpha / 4).toInt()
    }
    val b = a + 1524
    val c = (((b - 122.1) / 365.25).toInt())
    val d = (365.25 * c).toInt()
    val e = (((b - d) / 30.6001).toInt())
    val day = b - d - (30.6001 * e).toInt()
    val month = if (e < 14) e - 1 else e - 13
    val year = if (month > 2) c - 4716 else c - 4715

    return Calendar.getInstance().apply {
      set(year, month - 1, day, 12, 0, 0)
    }.time
  }

  /**
   * Returns true if the date is a day before Ramadan (Sha'ban 29/30 when tomorrow is Ramadan 1st).
   */
  fun isDayBeforeRamadan(date: Date = Date(), adjustmentDays: Int = 0): Boolean {
    val todayHijri = getHijriDate(date, adjustmentDays)
    val tomorrowCal = Calendar.getInstance().apply {
      time = date
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowHijri = getHijriDate(tomorrowCal.time, adjustmentDays)
    return todayHijri.month == 8 && tomorrowHijri.month == 9
  }

  /**
   * Returns true if the date is the last day of Ramadan (tomorrow is 1st of Shawwal or day >= 30).
   */
  fun isLastDayOfRamadan(date: Date = Date(), adjustmentDays: Int = 0): Boolean {
    val todayHijri = getHijriDate(date, adjustmentDays)
    if (todayHijri.month != 9) return false
    val tomorrowCal = Calendar.getInstance().apply {
      time = date
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowHijri = getHijriDate(tomorrowCal.time, adjustmentDays)
    return tomorrowHijri.month == 10 || todayHijri.day >= 30
  }

  /**
   * Checks whether the Ramadan Iftar & Suhoor timing section should be visible according to Hijri calendar:
   * - Appears on the day immediately before 1st Ramadan (whether Sha'ban has 29 or 30 days)
   * - Remains active during Ramadan
   * - Disappears on the last day of Ramadan
   */
  fun isRamadanSeasonActive(date: Date = Date(), adjustmentDays: Int = 0): Boolean {
    val todayHijri = getHijriDate(date, adjustmentDays)
    val tomorrowCal = Calendar.getInstance().apply {
      time = date
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowHijri = getHijriDate(tomorrowCal.time, adjustmentDays)

    val isDayBefore = todayHijri.month == 8 && tomorrowHijri.month == 9

    val isRamadan = todayHijri.month == 9
    val isLastDay = isRamadan && (tomorrowHijri.month == 10 || todayHijri.day >= 30)

    return isDayBefore || (isRamadan && !isLastDay)
  }

  data class DayPrayerTimesPreview(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val ishraq: String,
    val duha: String,
    val tahajjud: String,
    val sunriseTransitionRange: String,
    val middayZenithRange: String,
    val sunsetTransitionRange: String,
    val islamicMidnight: String,
    val isFromSavedCache: Boolean,
    val methodName: String
  )

  /**
   * Computes a full day's prayer schedule completely offline without writing a single byte to storage.
   * Uses a read-only check against Room first so today / synced days match the main screen 1:1,
   * and calculates any past or future date in memory via AstronomicalPrayerCalculator.
   */
  suspend fun computeDayPrayerTimesOffline(
    context: Context,
    day: HijriCalendarDay,
    rawCity: CityLocation
  ): DayPrayerTimesPreview = withContext(Dispatchers.IO) {
    val city = com.example.data.model.PresetCities.canonicalize(rawCity)
    val cityTz = TimeZone.getTimeZone(city.timeZoneId)
    val dayCal = Calendar.getInstance(cityTz).apply {
      set(day.gregorianYear, day.gregorianMonth - 1, day.gregorianDay, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }
    val dateStr = dateFormat.format(dayCal.time)

    val calcMethod = AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(city.country)

    // 1. Read-only check against existing fresh Room schedule for this date & city (no disk writes!)
    val cachedEntity = try {
      PrayerDatabase.getDatabase(context).prayerDao().getPrayerTimesForDateSync(dateStr)
        ?.takeIf { com.example.worker.PrayerSyncManager.isCachedEntityFreshForCity(it, city) }
    } catch (_: Exception) {
      null
    }

    val fajr24: String
    val sunrise24: String
    val dhuhr24: String
    val asr24: String
    val maghrib24: String
    val isha24: String
    val isFromSavedCache: Boolean

    if (cachedEntity != null) {
      fajr24 = cachedEntity.fajr
      sunrise24 = cachedEntity.sunrise
      dhuhr24 = cachedEntity.dhuhr
      asr24 = cachedEntity.asr
      maghrib24 = cachedEntity.maghrib
      isha24 = cachedEntity.isha
      isFromSavedCache = true
    } else {
      val tzOffsetHours = cityTz.getOffset(dayCal.timeInMillis) / 3600000.0
      val calc = AstronomicalPrayerCalculator.calculate(
        lat = city.latitude,
        lng = city.longitude,
        timezoneOffsetHours = tzOffsetHours,
        year = day.gregorianYear,
        month = day.gregorianMonth,
        day = day.gregorianDay,
        method = calcMethod
      )
      fajr24 = calc.fajr
      sunrise24 = calc.sunrise
      dhuhr24 = calc.dhuhr
      asr24 = calc.asr
      maghrib24 = calc.maghrib
      isha24 = calc.isha
      isFromSavedCache = false
    }

    val fajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(dateStr, fajr24, cityTz)
    val sunriseMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(dateStr, sunrise24, cityTz)
    val dhuhrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(dateStr, dhuhr24, cityTz)
    val maghribMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(dateStr, maghrib24, cityTz)

    // Next day's Fajr for exact Islamic Midnight & Tahajjud night boundaries (in-memory only)
    val nextDayCal = (dayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val nextDateStr = dateFormat.format(nextDayCal.time)
    val nextFajr24 = try {
      val nextCached = PrayerDatabase.getDatabase(context).prayerDao().getPrayerTimesForDateSync(nextDateStr)
        ?.takeIf { it.city.equals(city.name, ignoreCase = true) && it.fajr.isNotBlank() }
      if (nextCached != null) {
        nextCached.fajr
      } else {
        val nextTzOffset = cityTz.getOffset(nextDayCal.timeInMillis) / 3600000.0
        AstronomicalPrayerCalculator.calculate(
          lat = city.latitude,
          lng = city.longitude,
          timezoneOffsetHours = nextTzOffset,
          year = nextDayCal.get(Calendar.YEAR),
          month = nextDayCal.get(Calendar.MONTH) + 1,
          day = nextDayCal.get(Calendar.DAY_OF_MONTH),
          method = calcMethod
        ).fajr
      }
    } catch (_: Exception) {
      fajr24
    }
    val nextFajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(nextDateStr, nextFajr24, cityTz)
      .let { if (it <= maghribMillis) fajrMillis + 24 * 3600 * 1000L else it }

    val ishraqMillis = sunriseMillis + 15 * 60 * 1000L
    val duhaMillis = (sunriseMillis + dhuhrMillis) / 2
    val nightDuration = (nextFajrMillis - maghribMillis).coerceAtLeast(6 * 3600 * 1000L)
    val midnightMillis = maghribMillis + (nightDuration / 2)
    val tahajjudMillis = nextFajrMillis - (nightDuration / 3)
    val zenithStartMillis = dhuhrMillis - 5 * 60 * 1000L
    val sunsetStartMillis = maghribMillis - 15 * 60 * 1000L

    val fmt12 = SimpleDateFormat("hh:mm a", Locale.US).apply { timeZone = cityTz }
    fun fmt(ms: Long): String = fmt12.format(Date(ms))

    DayPrayerTimesPreview(
      fajr = RamadanHelper.format12h(fajr24),
      sunrise = RamadanHelper.format12h(sunrise24),
      dhuhr = RamadanHelper.format12h(dhuhr24),
      asr = RamadanHelper.format12h(asr24),
      maghrib = RamadanHelper.format12h(maghrib24),
      isha = RamadanHelper.format12h(isha24),
      ishraq = fmt(ishraqMillis),
      duha = fmt(duhaMillis),
      tahajjud = fmt(tahajjudMillis),
      sunriseTransitionRange = "${fmt(sunriseMillis)} - ${fmt(ishraqMillis)}",
      middayZenithRange = "${fmt(zenithStartMillis)} - ${fmt(dhuhrMillis)}",
      sunsetTransitionRange = "${fmt(sunsetStartMillis)} - ${fmt(maghribMillis)}",
      islamicMidnight = fmt(midnightMillis),
      isFromSavedCache = isFromSavedCache,
      methodName = calcMethod.displayName
    )
  }

  private fun Double.roundToIntSafe(): Int = kotlin.math.round(this).toInt()

  private data class LunarCrescentMetrics(
    val ageHours: Double,
    val arclDeg: Double,
    val moonAltitudeDeg: Double
  )

  private fun normalizeDeg360(deg: Double): Double {
    var d = deg % 360.0
    if (d < 0.0) d += 360.0
    return d
  }

  private fun normalizeDegSigned180(deg: Double): Double {
    var d = normalizeDeg360(deg)
    if (d > 180.0) d -= 360.0
    return d
  }

  private fun civilDayToYmd(civilDayInt: Int): Triple<Int, Int, Int> {
    val z = civilDayInt
    val a = if (z < 2299161) z else {
      val alpha = ((z - 1867216.25) / 36524.25).toInt()
      z + 1 + alpha - (alpha / 4)
    }
    val b = a + 1524
    val c = ((b - 122.1) / 365.25).toInt()
    val d = (365.25 * c).toInt()
    val e = ((b - d) / 30.6001).toInt()
    val day = b - d - (30.6001 * e).toInt()
    val month = if (e < 14) e - 1 else e - 13
    val year = if (month > 2) c - 4716 else c - 4715
    return Triple(year, month, day)
  }

  /**
   * Computes true New Moon (conjunction) Julian Day in UT using Jean Meeus Ch. 49.
   */
  private fun newMoonJulianDayUtc(k: Int): Double {
    val kd = k.toDouble()
    val t = kd / 1236.85
    val t2 = t * t
    val t3 = t2 * t
    val t4 = t3 * t

    val jde0 = 2451550.09766 +
      29.530588861 * kd +
      0.00015437 * t2 -
      0.000000150 * t3 +
      0.00000000073 * t4

    val e = 1.0 - 0.002516 * t - 0.0000074 * t2
    val mSun = Math.toRadians(normalizeDeg360(2.5534 + 29.10535670 * kd - 0.0000014 * t2 - 0.00000011 * t3))
    val mMoon = Math.toRadians(normalizeDeg360(201.5643 + 385.81693528 * kd + 0.0107582 * t2 + 0.00001238 * t3 - 0.000000058 * t4))
    val f = Math.toRadians(normalizeDeg360(160.7108 + 390.67050284 * kd - 0.0016118 * t2 - 0.00000227 * t3 + 0.000000011 * t4))
    val omega = Math.toRadians(normalizeDeg360(124.7746 - 1.56375588 * kd + 0.0020672 * t2 + 0.00000215 * t3))

    val corr = -0.40720 * sin(mMoon) +
      0.17241 * e * sin(mSun) +
      0.01608 * sin(2.0 * mMoon) +
      0.01039 * sin(2.0 * f) +
      0.00739 * e * sin(mMoon - mSun) -
      0.00514 * e * sin(mMoon + mSun) +
      0.00208 * e * e * sin(2.0 * mSun) -
      0.00111 * sin(mMoon - 2.0 * f) -
      0.00057 * sin(mMoon + 2.0 * f) +
      0.00056 * e * sin(2.0 * mMoon + mSun) -
      0.00042 * sin(3.0 * mMoon) +
      0.00042 * e * sin(mSun + 2.0 * f) +
      0.00038 * e * sin(mSun - 2.0 * f) -
      0.00024 * e * sin(2.0 * mMoon - mSun) -
      0.00017 * sin(omega) -
      0.00007 * sin(mMoon + 2.0 * mSun) +
      0.00004 * sin(2.0 * mMoon - 2.0 * f) +
      0.00004 * sin(3.0 * mSun) +
      0.00003 * sin(mMoon + mSun - 2.0 * f) +
      0.00003 * sin(2.0 * mMoon + 2.0 * f) -
      0.00003 * sin(mMoon + mSun + 2.0 * f) +
      0.00003 * sin(mMoon - mSun + 2.0 * f) -
      0.00002 * sin(mMoon - mSun - 2.0 * f) -
      0.00002 * sin(3.0 * mMoon + mSun) +
      0.00002 * sin(4.0 * mMoon)

    val a1 = Math.toRadians(normalizeDeg360(299.77 + 0.107408 * kd - 0.009173 * t2))
    val a2 = Math.toRadians(normalizeDeg360(251.88 + 0.016321 * kd))
    val a3 = Math.toRadians(normalizeDeg360(251.83 + 26.651886 * kd))
    val a4 = Math.toRadians(normalizeDeg360(349.42 + 36.412478 * kd))
    val a5 = Math.toRadians(normalizeDeg360(84.66 + 18.206239 * kd))
    val a6 = Math.toRadians(normalizeDeg360(141.74 + 53.303771 * kd))
    val a7 = Math.toRadians(normalizeDeg360(207.14 + 2.453732 * kd))
    val a8 = Math.toRadians(normalizeDeg360(154.84 + 7.306860 * kd))
    val a9 = Math.toRadians(normalizeDeg360(34.52 + 27.261239 * kd))
    val a10 = Math.toRadians(normalizeDeg360(207.19 + 0.121824 * kd))
    val a11 = Math.toRadians(normalizeDeg360(291.34 + 1.844379 * kd))
    val a12 = Math.toRadians(normalizeDeg360(161.72 + 24.198154 * kd))
    val a13 = Math.toRadians(normalizeDeg360(239.56 + 25.513099 * kd))
    val a14 = Math.toRadians(normalizeDeg360(331.55 + 3.592518 * kd))

    val planetary = 0.000325 * sin(a1) +
      0.000165 * sin(a2) +
      0.000164 * sin(a3) +
      0.000126 * sin(a4) +
      0.000110 * sin(a5) +
      0.000062 * sin(a6) +
      0.000060 * sin(a7) +
      0.000056 * sin(a8) +
      0.000047 * sin(a9) +
      0.000042 * sin(a10) +
      0.000040 * sin(a11) +
      0.000037 * sin(a12) +
      0.000035 * sin(a13) +
      0.000023 * sin(a14)

    // Convert TT (JDE) to UT (~69s / 86400s = 0.00080 days)
    return jde0 + corr + planetary - 0.00080
  }

  /**
   * Computes local sunset Julian Day in UT for [civilDayInt] at ([lat], [lng]).
   */
  private fun computeSunsetJulianDayUtc(lat: Double, lng: Double, civilDayInt: Int): Double {
    val latRad = Math.toRadians(lat.coerceIn(-65.0, 65.0))
    var jd = civilDayInt.toDouble() - lng / 360.0 + 0.25
    repeat(2) {
      val d = jd - 2451545.0
      val g = Math.toRadians(normalizeDeg360(357.529 + 0.98560028 * d))
      val q = normalizeDeg360(280.459 + 0.98564736 * d)
      val lRad = Math.toRadians(normalizeDeg360(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
      val oblRad = Math.toRadians(23.439 - 0.00000036 * d)
      val raDeg = normalizeDeg360(Math.toDegrees(atan2(cos(oblRad) * sin(lRad), cos(lRad))))
      val decRad = asin((sin(oblRad) * sin(lRad)).coerceIn(-1.0, 1.0))
      val eqtDeg = normalizeDegSigned180(q - raDeg)
      val cosH0 = ((sin(Math.toRadians(-0.8333)) - sin(latRad) * sin(decRad)) /
        (cos(latRad) * cos(decRad))).coerceIn(-0.999999, 0.999999)
      val h0Deg = Math.toDegrees(acos(cosH0))
      jd = civilDayInt.toDouble() + (h0Deg - eqtDeg - lng) / 360.0
    }
    return jd
  }

  /**
   * Computes lunar crescent metrics (age since New Moon, elongation ArcL, topocentric altitude)
   * at a given sunset Julian Day [jdUtc] for observer coordinates ([lat], [lng]).
   */
  private fun computeLunarCrescentMetricsAtJd(
    jdUtc: Double,
    nmJd: Double,
    lat: Double,
    lng: Double
  ): LunarCrescentMetrics {
    val ageHours = (jdUtc - nmJd) * 24.0
    val t = (jdUtc - 2451545.0) / 36525.0
    val dSun = jdUtc - 2451545.0

    // Sun ecliptic longitude
    val gSun = Math.toRadians(normalizeDeg360(357.529 + 0.98560028 * dSun))
    val qSun = normalizeDeg360(280.459 + 0.98564736 * dSun)
    val sunLonDeg = normalizeDeg360(qSun + 1.915 * sin(gSun) + 0.020 * sin(2.0 * gSun))

    // Moon ecliptic coordinates (Meeus Ch. 47 principal terms)
    val dElong = Math.toRadians(normalizeDeg360(297.8501921 + 445267.1114034 * t))
    val mSun = Math.toRadians(normalizeDeg360(357.5291092 + 35999.0502909 * t))
    val mMoon = Math.toRadians(normalizeDeg360(134.9633964 + 477198.8675055 * t))
    val fMoon = Math.toRadians(normalizeDeg360(93.2720950 + 483202.0175233 * t))
    val lMeanMoon = normalizeDeg360(218.3164477 + 481267.88123421 * t)

    val moonLonDeg = normalizeDeg360(
      lMeanMoon +
        6.288774 * sin(mMoon) +
        1.274027 * sin(2.0 * dElong - mMoon) +
        0.658314 * sin(2.0 * dElong) +
        0.213618 * sin(2.0 * mMoon) -
        0.185116 * sin(mSun) -
        0.114332 * sin(2.0 * fMoon)
    )
    val moonLatDeg = 5.128122 * sin(fMoon) +
      0.280602 * sin(mMoon + fMoon) +
      0.277693 * sin(mMoon - fMoon) +
      0.173237 * sin(2.0 * dElong - fMoon)

    val moonParallaxDeg = (3422.45 +
      186.54 * cos(mMoon) +
      34.31 * cos(2.0 * dElong - mMoon) +
      28.23 * cos(2.0 * dElong)) / 3600.0

    val lonDiffRad = Math.toRadians(moonLonDeg - sunLonDeg)
    val latMoonRad = Math.toRadians(moonLatDeg)
    val lonMoonRad = Math.toRadians(moonLonDeg)

    val arclDeg = Math.toDegrees(acos((cos(latMoonRad) * cos(lonDiffRad)).coerceIn(-1.0, 1.0)))

    val oblRad = Math.toRadians(23.439291 - 0.0130042 * t)
    val xEq = cos(latMoonRad) * cos(lonMoonRad)
    val yEq = cos(oblRad) * cos(latMoonRad) * sin(lonMoonRad) - sin(oblRad) * sin(latMoonRad)
    val zEq = sin(oblRad) * cos(latMoonRad) * sin(lonMoonRad) + cos(oblRad) * sin(latMoonRad)
    val raMoonDeg = normalizeDeg360(Math.toDegrees(atan2(yEq, xEq)))
    val decMoonRad = asin(zEq.coerceIn(-1.0, 1.0))

    val gmstDeg = normalizeDeg360(280.46061837 + 360.98564736629 * dSun)
    val lhaRad = Math.toRadians(normalizeDegSigned180(gmstDeg + lng - raMoonDeg))
    val latRad = Math.toRadians(lat)
    val sinAltGeo = (sin(latRad) * sin(decMoonRad) + cos(latRad) * cos(decMoonRad) * cos(lhaRad))
      .coerceIn(-1.0, 1.0)
    val altGeoDeg = Math.toDegrees(asin(sinAltGeo))
    val topocentricAltDeg = altGeoDeg - moonParallaxDeg * cos(Math.toRadians(altGeoDeg))

    return LunarCrescentMetrics(
      ageHours = ageHours,
      arclDeg = arclDeg,
      moonAltitudeDeg = topocentricAltDeg
    )
  }
}
