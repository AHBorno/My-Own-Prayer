package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerEntity
import com.example.data.model.CityLocation
import com.example.data.model.PresetCities
import com.example.data.remote.PrayerApiService
import com.example.data.util.AstronomicalPrayerCalculator
import com.example.update.AppUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object PrayerSyncManager {
  private const val TAG = "PrayerSyncManager"

  const val KEY_LAST_DAILY_CHECK_DATE = "key_last_daily_check_date"
  const val KEY_LAST_DAILY_CHECK_TIME = "key_last_daily_check_time"
  const val KEY_LAST_CALC_SIGNATURE = "key_last_calc_signature"
  const val OFFLINE_SYNC_SOURCE_V2 = "Astronomical Solar Engine v2 (Accurate Offline)"

  fun buildCalculationSignature(city: CityLocation): String {
    val canonical = PresetCities.canonicalize(city)
    return String.format(
      Locale.US,
      "%s|%s|%.4f|%.4f|%s|v%d",
      canonical.name,
      canonical.country,
      canonical.latitude,
      canonical.longitude,
      canonical.timeZoneId,
      AstronomicalPrayerCalculator.ENGINE_VERSION
    )
  }

  fun isCachedEntityFreshForCity(entity: PrayerEntity?, city: CityLocation): Boolean {
    if (entity == null) return false
    if (!entity.city.equals(city.name, ignoreCase = true)) return false
    if (entity.country.isNotBlank() && city.country.isNotBlank() &&
      !entity.country.equals(city.country, ignoreCase = true)
    ) {
      return false
    }
    if (entity.fajr.isBlank() || entity.dhuhr.isBlank() || entity.maghrib.isBlank()) {
      return false
    }
    return entity.syncSource.contains("Cloud API") || entity.syncSource == OFFLINE_SYNC_SOURCE_V2
  }

  /**
   * Sets up WorkManager to sync prayer times and check updates daily when the phone is IDLE.
   * This completely respects Android's battery-saving architecture:
   * No background service or continuous process runs.
   */
  fun scheduleIdleDailySync(context: Context) {
    try {
      val constraints = Constraints.Builder()
        .setRequiresBatteryNotLow(true)
        .build()

      // Run every 24 hours (with flex interval) even when offline
      val idleSyncWork = PeriodicWorkRequestBuilder<IdlePrayerSyncWorker>(
        24, TimeUnit.HOURS,
        6, TimeUnit.HOURS // flex interval
      )
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        IdlePrayerSyncWorker.WORK_NAME_PERIODIC_IDLE,
        ExistingPeriodicWorkPolicy.KEEP,
        idleSyncWork
      )
      Log.d(TAG, "WorkManager periodic sync scheduled")
    } catch (e: Exception) {
      Log.w(TAG, "WorkManager periodic sync initialization skipped or unavailable: ${e.message}")
    }
  }

  /**
   * Schedules a single daily background APK update check via WorkManager during the nighttime
   * window (8:00 PM - 5:00 AM), using KEEP policy so app opens/refreshes never reset or trigger it.
   */
  fun scheduleNightlyAppUpdateCheck(context: Context) {
    try {
      val prefs = context.getSharedPreferences("app_update_prefs", Context.MODE_PRIVATE)
      val lastCheck = prefs.getLong("key_last_auto_update_check_millis", 0L)
      val initialDelayMillis = AppUpdateManager.computeInitialNightlyWorkerDelayMillis(
        nowMillis = System.currentTimeMillis(),
        lastCheckMillis = lastCheck
      )

      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

      val nightlyUpdateWork = PeriodicWorkRequestBuilder<NightlyAppUpdateWorker>(
        24, TimeUnit.HOURS
      )
        .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        NightlyAppUpdateWorker.WORK_NAME_NIGHTLY_UPDATE,
        ExistingPeriodicWorkPolicy.KEEP,
        nightlyUpdateWork
      )
      Log.d(TAG, "Scheduled nightly app update WorkManager check (initialDelay=${initialDelayMillis / 60000}m)")
    } catch (e: Exception) {
      Log.w(TAG, "Nightly app update WorkManager scheduling skipped: ${e.message}")
    }
  }

  /**
   * Sets up WorkManager to immediately update prayer timings as soon as the device connects
   * to the internet. Ensures users who don't stay online all the time have their prayer
   * timings refreshed automatically the moment internet connectivity returns.
   */
  fun scheduleInternetSyncWorker(context: Context) {
    try {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val internetSyncWork = OneTimeWorkRequestBuilder<InternetConnectedPrayerSyncWorker>()
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        InternetConnectedPrayerSyncWorker.WORK_NAME,
        ExistingWorkPolicy.KEEP,
        internetSyncWork
      )
      Log.d(TAG, "WorkManager internet-connected sync task scheduled")
    } catch (e: Exception) {
      Log.w(TAG, "Failed to schedule internet sync task: ${e.message}")
    }
  }

  /**
   * Called immediately whenever internet connectivity is restored on the device.
   * Fetches fresh official cloud timings, stores them in the Room database, and updates alarms.
   */
  suspend fun syncOnInternetRestored(context: Context): PrayerEntity = withContext(Dispatchers.IO) {
    Log.d(TAG, "Device reconnected to internet! Triggering immediate prayer timing sync...")
    val city = getSelectedCity(context)
    val entity = syncNow(context, city)
    Log.d(TAG, "Prayer timings updated immediately after getting internet: ${entity.syncSource}")
    entity
  }

  /**
   * Returns true if a daily sync & update check has already succeeded today or in the last 18 hours.
   */
  fun hasPerformedDailyCheckToday(context: Context): Boolean {
    val prefs = context.getSharedPreferences(IdlePrayerSyncWorker.PREFS_NAME, Context.MODE_PRIVATE)
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val lastDate = prefs.getString(KEY_LAST_DAILY_CHECK_DATE, "")
    val lastTime = prefs.getLong(KEY_LAST_DAILY_CHECK_TIME, 0L)
    val now = System.currentTimeMillis()
    val isChecked = (lastDate == todayStr) || (now - lastTime in 0..(18 * 3600 * 1000L))
    return isChecked
  }

  /**
   * Records that daily check was performed.
   */
  fun recordDailyCheck(context: Context) {
    val prefs = context.getSharedPreferences(IdlePrayerSyncWorker.PREFS_NAME, Context.MODE_PRIVATE)
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    prefs.edit()
      .putString(KEY_LAST_DAILY_CHECK_DATE, todayStr)
      .putLong(KEY_LAST_DAILY_CHECK_TIME, System.currentTimeMillis())
      .apply()
  }

  /**
   * Enqueues a connected one-time fallback check in WorkManager so alarm receivers never block
   * BroadcastReceiver threads with slow network calls (preventing 10s ANR process kills).
   */
  fun enqueueDailyFallbackSync(context: Context) {
    try {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val workRequest = OneTimeWorkRequestBuilder<IdlePrayerSyncWorker>()
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        "${IdlePrayerSyncWorker.WORK_NAME_ONE_TIME}_daily_fallback",
        ExistingWorkPolicy.KEEP,
        workRequest
      )
      Log.d(TAG, "Enqueued non-blocking WorkManager fallback daily sync")
    } catch (e: Exception) {
      Log.w(TAG, "Failed to enqueue daily fallback sync: ${e.message}")
    }
  }

  /**
   * Enqueues a connected WorkManager sync specifically for moon-sighting transition evenings
   * (Ramadan start/end and Eid al-Fitr / Eid al-Adha), keeping background work event-driven and battery-safe.
   */
  fun enqueueMoonSightingSync(context: Context) {
    try {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val workRequest = OneTimeWorkRequestBuilder<InternetConnectedPrayerSyncWorker>()
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        "${InternetConnectedPrayerSyncWorker.WORK_NAME}_moon_sighting",
        ExistingWorkPolicy.REPLACE,
        workRequest
      )
      Log.d(TAG, "Enqueued non-blocking WorkManager moon-sighting sync")
    } catch (e: Exception) {
      Log.w(TAG, "Failed to enqueue moon-sighting sync: ${e.message}")
    }
  }

  /**
   * Performs the daily check: updates prayer timings, syncs auto moon-sighting adjustment, and refreshes widgets.
   * Runs during any idle time of the day; if idle time is not found, runs once per day
   * during prayer notification delivery.
   */
  suspend fun performDailyCheckAndSync(context: Context, triggerSource: String): Boolean = withContext(Dispatchers.IO) {
    recordDailyCheck(context)
    Log.d(TAG, "Executing daily check & timing update. Trigger: $triggerSource")

    // 1. Refresh prayer timings and force daily moon-sighting / Solar-Sweep refresh
    try {
      val city = getSelectedCity(context)
      if (com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(context)) {
        com.example.util.HijriDateHelper.syncAutoAdjustment(
          context = context,
          city = city.name,
          country = city.country,
          force = true,
          latitude = city.latitude,
          longitude = city.longitude,
          timeZoneId = city.timeZoneId
        )
      }
      syncNow(context, city, allowRecentCatchUp = true)
      com.example.util.WidgetThemeHelper.updateAllAppWidgets(context)
      Log.d(TAG, "Daily prayer timings and Hijri adjustment updated successfully ($triggerSource)")
    } catch (e: Exception) {
      Log.w(TAG, "Failed to update prayer timings during $triggerSource: ${e.message}")
    }

    // 2. App updates are checked exclusively via NightlyAppUpdateWorker (8 PM - 5 AM, max once/day)
    // or manual user tap in Settings to respect GitHub API rate limits and sleep hours.

    // 3. Feature tips discovery notifications are delivered at dedicated non-conflicting times via AlarmManager.
    // Strictly avoid sending during prayer notification delivery or anywhere near prayer times.
    if (!triggerSource.contains("Notification", ignoreCase = true) &&
        com.example.util.FeatureNotificationHelper.isSafeHourForNotification() &&
        !com.example.util.FeatureNotificationHelper.isNearPrayerTime(context, bufferMinutes = 45)
    ) {
      try {
        com.example.util.FeatureNotificationHelper.checkAndSendDailyFeatureNotification(context)
      } catch (e: Exception) {
        Log.w(TAG, "Feature notification check failed during $triggerSource: ${e.message}")
      }
    } else {
      Log.d(TAG, "Skipping feature tip delivery during $triggerSource to keep prayer notifications isolated.")
    }

    // 4. Stale local mosque prayer timings check (> 30 days unchanged)
    try {
      com.example.util.LocalPrayerManager.checkAndNotifyStaleTimings(context)
    } catch (e: Exception) {
      Log.w(TAG, "Stale local prayer timings check failed during $triggerSource: ${e.message}")
    }

    true
  }

  fun saveSelectedCity(context: Context, city: CityLocation) {
    val canonical = PresetCities.canonicalize(city)
    val prefs = context.getSharedPreferences(IdlePrayerSyncWorker.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putString(IdlePrayerSyncWorker.KEY_CITY_NAME, canonical.name)
      .putString(IdlePrayerSyncWorker.KEY_COUNTRY_NAME, canonical.country)
      .putFloat(IdlePrayerSyncWorker.KEY_LAT, canonical.latitude.toFloat())
      .putFloat(IdlePrayerSyncWorker.KEY_LNG, canonical.longitude.toFloat())
      .putString(IdlePrayerSyncWorker.KEY_TIMEZONE, canonical.timeZoneId)
      .apply()
  }

  fun getSelectedCity(context: Context): CityLocation {
    val prefs = context.getSharedPreferences(IdlePrayerSyncWorker.PREFS_NAME, Context.MODE_PRIVATE)
    val name = prefs.getString(IdlePrayerSyncWorker.KEY_CITY_NAME, CityLocation.DEFAULT_CITY.name) ?: CityLocation.DEFAULT_CITY.name
    val country = prefs.getString(IdlePrayerSyncWorker.KEY_COUNTRY_NAME, CityLocation.DEFAULT_CITY.country) ?: CityLocation.DEFAULT_CITY.country
    val lat = prefs.getFloat(IdlePrayerSyncWorker.KEY_LAT, CityLocation.DEFAULT_CITY.latitude.toFloat()).toDouble()
    val lng = prefs.getFloat(IdlePrayerSyncWorker.KEY_LNG, CityLocation.DEFAULT_CITY.longitude.toFloat()).toDouble()
    val tz = prefs.getString(IdlePrayerSyncWorker.KEY_TIMEZONE, CityLocation.DEFAULT_CITY.timeZoneId) ?: CityLocation.DEFAULT_CITY.timeZoneId
    return PresetCities.canonicalize(CityLocation(name, country, lat, lng, tz))
  }

  /**
   * Synchronizes prayer times immediately (e.g. on first launch or city change),
   * saves to Room, and sets up exact alarms for today.
   */
  suspend fun syncNow(
    context: Context,
    rawCity: CityLocation,
    allowRecentCatchUp: Boolean = false
  ): PrayerEntity = withContext(Dispatchers.IO) {
    val city = PresetCities.canonicalize(rawCity)
    saveSelectedCity(context, city)

    val prefs = context.getSharedPreferences(IdlePrayerSyncWorker.PREFS_NAME, Context.MODE_PRIVATE)
    val targetSignature = buildCalculationSignature(city)
    val previousSignature = prefs.getString(KEY_LAST_CALC_SIGNATURE, null)
    val signatureChanged = previousSignature != targetSignature
    if (signatureChanged) {
      try {
        PrayerDatabase.getDatabase(context).prayerDao().clearAllPrayers()
        Log.d(TAG, "Cleared stale prayer cache due to signature update: $targetSignature")
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w(TAG, "Failed to clear stale prayer cache: ${e.message}")
      }
    }

    val cityTz = TimeZone.getTimeZone(city.timeZoneId)
    val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = cityTz
    }.format(Date())

    var entity: PrayerEntity? = null
    val aladhanMethod = PrayerApiService.getAladhanMethodForCountry(city.country)
    val localCalendarMethod = PrayerApiService.getLocalCalendarMethodIfAuthoritative(city.country)
    val apiCalendarMethod = localCalendarMethod ?: "HJCoSA"

    val isInternetPermitted = com.example.util.DataSaverManager.isInternetAllowed(context)

    // Try online API only if internet is permitted (not blocked by Data Saver on mobile data / hotspot)
    if (isInternetPermitted) {
      try {
        val apiService = PrayerApiService.create()
        val response = if (city.latitude != 0.0 || city.longitude != 0.0) {
          try {
            apiService.getTimingsByCoordinates(
              timestamp = System.currentTimeMillis() / 1000,
              latitude = city.latitude,
              longitude = city.longitude,
              method = aladhanMethod,
              calendarMethod = apiCalendarMethod
            )
          } catch (_: Exception) {
            apiService.getTimingsByCity(
              city = city.name,
              country = city.country,
              method = aladhanMethod,
              calendarMethod = apiCalendarMethod
            )
          }
        } else {
          apiService.getTimingsByCity(
            city = city.name,
            country = city.country,
            method = aladhanMethod,
            calendarMethod = apiCalendarMethod
          )
        }
        val timings = response.data?.timings
        val hijriData = response.data?.date?.hijri
        if (hijriData != null) {
          val day = hijriData.day?.trim()?.toIntOrNull()
          val month = hijriData.month?.number
          val year = hijriData.year?.trim()?.toIntOrNull()
          if (day != null && month != null && year != null) {
            if (localCalendarMethod != null) {
              if (localCalendarMethod == "HJCoSA") {
                com.example.util.HijriDateHelper.saveSaudiLiveAnchor(context, day, month, year)
              }
              com.example.util.HijriDateHelper.processAndStoreLiveHijriDate(
                context = context,
                city = city.name,
                country = city.country,
                liveHijriDay = day,
                liveHijriMonth = month,
                liveHijriYear = year,
                sourceLabel = "Local Sighting ($localCalendarMethod: ${city.name})"
              )
            } else {
              // No authoritative local sighting feed for this country: use HJCoSA only as Wave-1 anchor,
              // then resolve the regional date via Saudi -> West -> East Solar-Sweep.
              com.example.util.HijriDateHelper.saveSaudiLiveAnchor(context, day, month, year)
              com.example.util.HijriDateHelper.markOnlineSyncCompleted(context, city.name, city.country)
              com.example.util.HijriDateHelper.resolveSolarSweepForCity(context, city)
            }
          } else {
            com.example.util.HijriDateHelper.resolveSolarSweepForCity(context, city)
          }
        } else {
          com.example.util.HijriDateHelper.resolveSolarSweepForCity(context, city)
        }
        if (timings != null && timings.fajr != null) {
          entity = PrayerEntity(
            date = todayDateStr,
            city = city.name,
            country = city.country,
            fajr = timings.fajr.trim().split(" ")[0],
            sunrise = (timings.sunrise ?: "06:00").trim().split(" ")[0],
            dhuhr = (timings.dhuhr ?: "12:00").trim().split(" ")[0],
            asr = (timings.asr ?: "15:30").trim().split(" ")[0],
            maghrib = (timings.maghrib ?: "18:00").trim().split(" ")[0],
            isha = (timings.isha ?: "19:30").trim().split(" ")[0],
            lastSyncedAt = System.currentTimeMillis(),
            syncSource = "Google & Aladhan Cloud API (Online GPS)"
          )
        }
      } catch (_: Exception) {
        // Offline fallback: refresh Solar-Sweep so auto Hijri date stays accurate without network
        try {
          com.example.util.HijriDateHelper.resolveSolarSweepForCity(context, city)
        } catch (_: Exception) {}
      }
    } else {
      // Data Saver or offline mode: keep auto Solar-Sweep Hijri date up to date
      try {
        com.example.util.HijriDateHelper.resolveSolarSweepForCity(context, city)
      } catch (_: Exception) {}
    }

    if (entity == null) {
      // Check if we already have valid, up-to-date prayer times stored in Room for today.
      // Preserve fresh entries (v2 offline or Cloud API for current city/coordinates),
      // while automatically replacing stale v1 entries.
      val existing = if (!signatureChanged) {
        try {
          val db = PrayerDatabase.getDatabase(context)
          db.prayerDao().getPrayerTimesForDateSync(todayDateStr)
        } catch (_: Exception) { null }
      } else {
        null
      }

      if (isCachedEntityFreshForCity(existing, city)) {
        entity = existing!!
      } else {
        val cal = Calendar.getInstance(cityTz)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = cityTz.getOffset(cal.timeInMillis) / 3600000.0
        val calcMethod = AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(city.country)

        val calc = AstronomicalPrayerCalculator.calculate(
          lat = city.latitude,
          lng = city.longitude,
          timezoneOffsetHours = tzOffsetHours,
          year = year,
          month = month,
          day = day,
          method = calcMethod
        )

        entity = PrayerEntity(
          date = todayDateStr,
          city = city.name,
          country = city.country,
          fajr = calc.fajr,
          sunrise = calc.sunrise,
          dhuhr = calc.dhuhr,
          asr = calc.asr,
          maghrib = calc.maghrib,
          isha = calc.isha,
          lastSyncedAt = System.currentTimeMillis(),
          syncSource = OFFLINE_SYNC_SOURCE_V2
        )
      }
    }

    // Run database persistence, offline cache pre-calculation, and alarm scheduling
    // in NonCancellable so that system alarms are reliably scheduled even if the calling job was cancelled.
    withContext(NonCancellable) {
      val db = PrayerDatabase.getDatabase(context)
      try {
        db.prayerDao().insertPrayerTimes(entity)
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w(TAG, "Failed to insert today prayer times into Room: ${e.message}")
      }

      // Pre-calculate upcoming 30 days offline schedule into Room
      // Guarantees that users who stay completely offline for 10-15+ days always have
      // accurate, mathematically calculated solar prayer timings ready on their device
      try {
        val cal = Calendar.getInstance(cityTz)
        val tzOffsetHours = cityTz.getOffset(cal.timeInMillis) / 3600000.0
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
          timeZone = cityTz
        }
        val calcMethod = AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(city.country)

        val futureEntities = mutableListOf<PrayerEntity>()
        for (i in 1..30) {
          cal.add(Calendar.DAY_OF_YEAR, 1)
          val futureDateStr = dateFormat.format(cal.time)

          // Only skip if the date already has a fresh v2/cloud entry for this city
          val alreadyPresent = db.prayerDao().getPrayerTimesForDateSync(futureDateStr)
          if (isCachedEntityFreshForCity(alreadyPresent, city)) {
            continue
          }

          val futureYear = cal.get(Calendar.YEAR)
          val futureMonth = cal.get(Calendar.MONTH) + 1
          val futureDay = cal.get(Calendar.DAY_OF_MONTH)
          val futureCalc = AstronomicalPrayerCalculator.calculate(
            lat = city.latitude,
            lng = city.longitude,
            timezoneOffsetHours = tzOffsetHours,
            year = futureYear,
            month = futureMonth,
            day = futureDay,
            method = calcMethod
          )
          val futureEntity = PrayerEntity(
            date = futureDateStr,
            city = city.name,
            country = city.country,
            fajr = futureCalc.fajr,
            sunrise = futureCalc.sunrise,
            dhuhr = futureCalc.dhuhr,
            asr = futureCalc.asr,
            maghrib = futureCalc.maghrib,
            isha = futureCalc.isha,
            lastSyncedAt = System.currentTimeMillis(),
            syncSource = OFFLINE_SYNC_SOURCE_V2
          )
          futureEntities.add(futureEntity)
        }
        if (futureEntities.isNotEmpty()) {
          db.prayerDao().insertAll(futureEntities)
        }
        if (signatureChanged) {
          prefs.edit().putString(KEY_LAST_CALC_SIGNATURE, targetSignature).apply()
        }
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w(TAG, "Failed to pre-cache upcoming offline days: ${e.message}")
      }

      try {
        PrayerAlarmScheduler.scheduleUpcomingAlarms(context, entity, allowRecentCatchUp = allowRecentCatchUp)
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.e(TAG, "Failed to schedule upcoming alarms after sync", e)
      }
    }

    entity
  }
}
