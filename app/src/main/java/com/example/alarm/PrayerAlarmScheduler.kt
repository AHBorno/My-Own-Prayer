package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerEntity
import com.example.data.model.CityLocation
import com.example.data.util.AstronomicalPrayerCalculator
import com.example.receiver.PrayerAlarmReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PrayerAlarmScheduler {
  private const val TAG = "PrayerAlarmScheduler"
  const val CATCH_UP_GRACE_MILLIS = 30 * 60 * 1000L
  private val scheduleMutex = Mutex()

  fun shouldCatchUpMissedNotification(
    nowMillis: Long,
    startMillis: Long,
    endMillis: Long,
    alreadyNotified: Boolean,
    allowCatchUp: Boolean
  ): Boolean {
    if (!allowCatchUp || alreadyNotified) return false
    return nowMillis in startMillis..(startMillis + CATCH_UP_GRACE_MILLIS) && nowMillis < endMillis
  }

  const val ACTION_PRAYER_ALARM = "com.example.ACTION_PRAYER_ALARM"
  const val ACTION_TEST_ALARM = "com.example.ACTION_TEST_ALARM"
  const val ACTION_RAMADAN_ALARM = "com.example.ACTION_RAMADAN_ALARM"
  const val ACTION_LOCAL_PRAYER_ALARM = "com.example.ACTION_LOCAL_PRAYER_ALARM"
  const val ACTION_DAILY_ROLLOVER_ALARM = "com.example.ACTION_DAILY_ROLLOVER_ALARM"
  const val ACTION_AUTO_DISMISS_NOTIFICATION = "com.example.ACTION_AUTO_DISMISS_NOTIFICATION"
  const val ACTION_DELIVER_QUEUED_UPDATE_ALARM = "com.example.ACTION_DELIVER_QUEUED_UPDATE_ALARM"
  const val ACTION_CRESCENT_SYNC_ALARM = "com.example.ACTION_CRESCENT_SYNC_ALARM"

  const val EXTRA_PRAYER_NAME = "EXTRA_PRAYER_NAME"
  const val EXTRA_PRAYER_TIME = "EXTRA_PRAYER_TIME"
  const val EXTRA_NOTIFICATION_ID = "EXTRA_NOTIFICATION_ID"
  const val EXTRA_IS_FORBIDDEN = "EXTRA_IS_FORBIDDEN"
  const val EXTRA_RAMADAN_EVENT = "EXTRA_RAMADAN_EVENT"
  const val EXTRA_IS_LOCAL_PRAYER = "EXTRA_IS_LOCAL_PRAYER"
  const val EXTRA_LOCAL_REMINDER_MINUTES = "EXTRA_LOCAL_REMINDER_MINUTES"
  const val EXTRA_END_TIME_MILLIS = "EXTRA_END_TIME_MILLIS"
  const val EXTRA_AUTO_DISMISS_TOKEN = "EXTRA_AUTO_DISMISS_TOKEN"

  // Base request codes for each prayer
  const val REQUEST_CODE_FAJR = 101
  const val REQUEST_CODE_DHUHR = 102
  const val REQUEST_CODE_ASR = 103
  const val REQUEST_CODE_MAGHRIB = 104
  const val REQUEST_CODE_ISHA = 105
  const val REQUEST_CODE_ISHRAQ = 106
  const val REQUEST_CODE_DUHA = 107
  const val REQUEST_CODE_TAHAJJUD = 108
  const val REQUEST_CODE_FORBIDDEN_SUNRISE = 201
  const val REQUEST_CODE_FORBIDDEN_ZENITH = 202
  const val REQUEST_CODE_FORBIDDEN_SUNSET = 203
  const val REQUEST_CODE_SUHOOR_SOON = 301
  const val REQUEST_CODE_SUHOOR_EXACT = 302
  const val REQUEST_CODE_IFTAR_SOON = 303
  const val REQUEST_CODE_IFTAR_EXACT = 304
  const val REQUEST_CODE_EID_MUBARAK = 305
  const val REQUEST_CODE_EID_AL_ADHA = 306
  const val REQUEST_CODE_MIDNIGHT_ROLLOVER = 400
  const val REQUEST_CODE_AUTO_DISMISS = 450
  const val REQUEST_CODE_QUEUED_UPDATE = 460
  const val REQUEST_CODE_CRESCENT_SYNC = 470
  const val REQUEST_CODE_FEATURE_TIP = 500
  const val REQUEST_CODE_LOCAL_FAJR = 601
  const val REQUEST_CODE_LOCAL_DHUHR = 602
  const val REQUEST_CODE_LOCAL_ASR = 603
  const val REQUEST_CODE_LOCAL_MAGHRIB = 604
  const val REQUEST_CODE_LOCAL_ISHA = 605
  const val REQUEST_CODE_TEST = 999

  const val EVENT_EID_MUBARAK = "EID_MUBARAK"
  const val EVENT_EID_AL_ADHA = "EID_AL_ADHA"

  data class PrayerScheduleDefinition(
    val name: String,
    val todayTime: String,
    val tomorrowTime: String,
    val requestCode: Int
  )

  /**
   * Schedules exact alarms for all enabled prayers for the day, including voluntary prayers
   * such as Ishraq, Duha, and Tahajjud, plus optional Forbidden Prayer Time warnings.
   */
  fun scheduleAlarmsForToday(
    context: Context,
    prayerEntity: PrayerEntity,
    enabledPrayers: Set<String> = setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"),
    enabledForbidden: Set<String> = emptySet()
  ) {
    CoroutineScope(Dispatchers.IO).launch {
      try {
        scheduleUpcomingAlarms(context, prayerEntity)
      } catch (e: Exception) {
        if (e is CancellationException) return@launch
        Log.e(TAG, "Failed to schedule upcoming alarms in background", e)
      }
    }
  }

  private const val PREFS_NOTIF_HISTORY = "prayer_notif_history_prefs"

  fun recordNotificationTriggered(
    context: Context,
    eventKey: String,
    cityName: String,
    dateStr: String
  ) {
    try {
      context.getSharedPreferences(PREFS_NOTIF_HISTORY, Context.MODE_PRIVATE)
        .edit()
        .putBoolean("notified_${eventKey}_${cityName}_$dateStr", true)
        .apply()
    } catch (_: Exception) {}
  }

  fun wasNotificationTriggeredToday(
    context: Context,
    eventKey: String,
    cityName: String,
    dateStr: String
  ): Boolean {
    return try {
      context.getSharedPreferences(PREFS_NOTIF_HISTORY, Context.MODE_PRIVATE)
        .getBoolean("notified_${eventKey}_${cityName}_$dateStr", false)
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Reschedules alarms for all upcoming prayers for today and tomorrow.
   * Guarantees that when offline:
   * 1. Alarms are ALWAYS scheduled for the true next prayer (today or tomorrow).
   * 2. Pre-caches and replenishes 30 days of offline astronomical prayer timings into Room.
   * 3. Sets a daily midnight rollover alarm to guarantee fresh schedule every morning even if offline.
   */
  suspend fun scheduleUpcomingAlarms(
    context: Context,
    explicitEntity: PrayerEntity? = null,
    allowRecentCatchUp: Boolean = false
  ) = withContext(Dispatchers.IO + NonCancellable) {
    scheduleMutex.withLock {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@withLock
      val repo = com.example.repository.PrayerRepository(context)
      val city = repo.getSelectedCity()
      val cityTz = TimeZone.getTimeZone(city.timeZoneId)
      val now = System.currentTimeMillis()

      val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = cityTz
      }
      val todayDateStr = dateFormat.format(Date(now))

      val tomorrowCal = Calendar.getInstance(cityTz).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
      }
      val tomorrowDateStr = dateFormat.format(tomorrowCal.time)

      val dayAfterTomorrowCal = Calendar.getInstance(cityTz).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 2)
      }
      val dayAfterTomorrowDateStr = dateFormat.format(dayAfterTomorrowCal.time)

      val todayEntity = if (explicitEntity != null && explicitEntity.date == todayDateStr) {
        explicitEntity
      } else {
        getOrComputePrayerEntity(context, todayDateStr, city)
      }

      val tomorrowEntity = getOrComputePrayerEntity(context, tomorrowDateStr, city)
      val dayAfterTomorrowEntity = getOrComputePrayerEntity(context, dayAfterTomorrowDateStr, city)

      // Dismiss any lingering previous notification whose window has already ended
      PrayerNotificationHelper.dismissExpiredNotificationIfNeeded(context, now)

    val enabledPrayers = repo.getEnabledPrayers()
    val enabledForbidden = repo.getEnabledForbiddenTimes()

    // 1. OBLIGATORY & VOLUNTARY PRAYERS
    val todayVoluntary = computeVoluntaryTimes(todayEntity, cityTz)
    val tomorrowVoluntary = computeVoluntaryTimes(tomorrowEntity, cityTz)

    val prayerList = listOf(
      PrayerScheduleDefinition("Fajr", todayEntity.fajr, tomorrowEntity.fajr, REQUEST_CODE_FAJR),
      PrayerScheduleDefinition("Ishraq", todayVoluntary.ishraq, tomorrowVoluntary.ishraq, REQUEST_CODE_ISHRAQ),
      PrayerScheduleDefinition("Duha", todayVoluntary.duha, tomorrowVoluntary.duha, REQUEST_CODE_DUHA),
      PrayerScheduleDefinition("Dhuhr", todayEntity.dhuhr, tomorrowEntity.dhuhr, REQUEST_CODE_DHUHR),
      PrayerScheduleDefinition("Asr", todayEntity.asr, tomorrowEntity.asr, REQUEST_CODE_ASR),
      PrayerScheduleDefinition("Maghrib", todayEntity.maghrib, tomorrowEntity.maghrib, REQUEST_CODE_MAGHRIB),
      PrayerScheduleDefinition("Isha", todayEntity.isha, tomorrowEntity.isha, REQUEST_CODE_ISHA),
      PrayerScheduleDefinition("Tahajjud", todayVoluntary.tahajjud, tomorrowVoluntary.tahajjud, REQUEST_CODE_TAHAJJUD)
    )

    val localMaghribTime = com.example.util.LocalPrayerManager.getLocalTimeHHmm(context, "Maghrib")
    val localMaghribReminderEnabled = com.example.util.LocalPrayerManager.isReminderEnabled(context, "Maghrib")
    val isMaghribReplacedByMain = localMaghribReminderEnabled &&
        com.example.util.LocalPrayerManager.shouldSkipMaghribCustomReminder(todayEntity.maghrib, localMaghribTime)

    for (def in prayerList) {
      val isEnabled = enabledPrayers.contains(def.name) || (def.name == "Maghrib" && isMaghribReplacedByMain)
      if (!isEnabled) {
        cancelAlarm(context, def.requestCode)
        continue
      }

      val todayMillis = parsePrayerTimeToMillis(todayDateStr, def.todayTime, cityTz)
      val todayEndMillis = computePrayerEndTimeMillis(def.name, todayMillis, todayEntity, tomorrowEntity, cityTz)
      val notifiedToday = wasNotificationTriggeredToday(context, def.name, city.name, todayDateStr)

      if (!notifiedToday && todayMillis > now) {
        setExactAlarm(
          context = context,
          alarmManager = alarmManager,
          triggerMillis = todayMillis,
          requestCode = def.requestCode,
          prayerName = def.name,
          prayerTime = def.todayTime,
          isForbidden = false,
          endTimeMillis = todayEndMillis
        )
      } else {
        // Missed-alarm catch-up when device boots, syncs, or recovers within 30 minutes after an enabled prayer time
        if (shouldCatchUpMissedNotification(now, todayMillis, todayEndMillis, notifiedToday, allowRecentCatchUp)) {
          recordNotificationTriggered(context, def.name, city.name, todayDateStr)
          PrayerNotificationHelper.showPrayerNotification(
            context = context,
            prayerName = def.name,
            prayerTime = def.todayTime,
            notificationId = def.requestCode,
            endTimeMillis = todayEndMillis
          )
        }
        // Today's prayer time has passed or already notified -> schedule for tomorrow's exact prayer time!
        val tomorrowMillis = parsePrayerTimeToMillis(tomorrowDateStr, def.tomorrowTime, cityTz)
        if (tomorrowMillis > now) {
          val tomorrowEndMillis = computePrayerEndTimeMillis(def.name, tomorrowMillis, tomorrowEntity, dayAfterTomorrowEntity, cityTz)
          setExactAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerMillis = tomorrowMillis,
            requestCode = def.requestCode,
            prayerName = def.name,
            prayerTime = def.tomorrowTime,
            isForbidden = false,
            endTimeMillis = tomorrowEndMillis
          )
        }
      }
    }

    // 2. FORBIDDEN PRAYER TIMES
    val todayForbidden = computeForbiddenTimesForScheduling(todayEntity, cityTz)
    val tomorrowForbidden = computeForbiddenTimesForScheduling(tomorrowEntity, cityTz)

    for (i in todayForbidden.indices) {
      val itemToday = todayForbidden[i]
      val itemTomorrow = tomorrowForbidden[i]

      if (!enabledForbidden.contains(itemToday.name)) {
        cancelAlarm(context, itemToday.requestCode)
        continue
      }

      if (itemToday.startMillis > now) {
        setExactAlarm(
          context = context,
          alarmManager = alarmManager,
          triggerMillis = itemToday.startMillis,
          requestCode = itemToday.requestCode,
          prayerName = itemToday.name,
          prayerTime = itemToday.intervalFormatted,
          isForbidden = true,
          endTimeMillis = itemToday.endMillis
        )
      } else {
        // If current time is inside today's forbidden interval right now, check if we should notify immediately!
        if (now in itemToday.startMillis until itemToday.endMillis) {
          val prefs = context.getSharedPreferences("forbidden_prefs", Context.MODE_PRIVATE)
          val lastNotifiedKey = "last_notified_${itemToday.name}_${todayEntity.date}"
          val alreadyNotifiedToday = prefs.getBoolean(lastNotifiedKey, false)
          if (!alreadyNotifiedToday) {
            prefs.edit().putBoolean(lastNotifiedKey, true).apply()
            PrayerNotificationHelper.showForbiddenTimeNotification(
              context = context,
              forbiddenName = itemToday.name,
              intervalFormatted = itemToday.intervalFormatted,
              notificationId = itemToday.requestCode,
              endTimeMillis = itemToday.endMillis
            )
          }
        }
        // Always schedule tomorrow's interval so the upcoming alarm is in place
        if (itemTomorrow.startMillis > now) {
          setExactAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerMillis = itemTomorrow.startMillis,
            requestCode = itemTomorrow.requestCode,
            prayerName = itemTomorrow.name,
            prayerTime = itemTomorrow.intervalFormatted,
            isForbidden = true,
            endTimeMillis = itemTomorrow.endMillis
          )
        }
      }
    }

    // 3. RAMADAN EXTRA NOTIFICATIONS: Suhoor Ending Soon & Iftar Approaching Soon (~15 min)
    // Use actual fasting days (Month 9) so Sha'ban days never fire premature Iftar alerts,
    // while still arming tomorrow's 1st Suhoor when tomorrow is 1st Ramadan.
    val ramadanAdj = com.example.util.HijriDateHelper.getAdjustment(context)
    val todayHijriForRamadan = com.example.util.HijriDateHelper.getHijriDate(Date(now), ramadanAdj)
    val tomorrowHijriForRamadan = com.example.util.HijriDateHelper.getHijriDate(
      Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
      }.time,
      ramadanAdj
    )
    val isPreviewRamadan = repo.isPreviewRamadanMode()
    val isFastingToday = (todayHijriForRamadan.month == 9) || isPreviewRamadan
    val isFastingTomorrow = (tomorrowHijriForRamadan.month == 9) || isPreviewRamadan

    val suhoorEnabled = repo.isSuhoorNotificationEnabled()
    val iftarEnabled = repo.isIftarNotificationEnabled()

    if (suhoorEnabled && (isFastingToday || isFastingTomorrow)) {
      val todayFajrMillis = parsePrayerTimeToMillis(todayDateStr, todayEntity.fajr, cityTz)
      val todaySuhoorSoon = todayFajrMillis - (15 * 60 * 1000L)

      val tomorrowFajrMillis = parsePrayerTimeToMillis(tomorrowDateStr, tomorrowEntity.fajr, cityTz)
      val tomorrowSuhoorSoon = tomorrowFajrMillis - (15 * 60 * 1000L)

      if (isFastingToday && todaySuhoorSoon > now &&
        !wasNotificationTriggeredToday(context, "SUHOOR_SOON", city.name, todayDateStr)
      ) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(todaySuhoorSoon))
        setExactRamadanAlarm(context, alarmManager, todaySuhoorSoon, REQUEST_CODE_SUHOOR_SOON, "SUHOOR_SOON", timeFmt, todayFajrMillis)
      } else if (isFastingTomorrow && tomorrowSuhoorSoon > now) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(tomorrowSuhoorSoon))
        setExactRamadanAlarm(context, alarmManager, tomorrowSuhoorSoon, REQUEST_CODE_SUHOOR_SOON, "SUHOOR_SOON", timeFmt, tomorrowFajrMillis)
      } else {
        cancelRamadanAlarm(context, REQUEST_CODE_SUHOOR_SOON, "SUHOOR_SOON")
      }
    } else {
      cancelRamadanAlarm(context, REQUEST_CODE_SUHOOR_SOON, "SUHOOR_SOON")
    }

    if (iftarEnabled && (isFastingToday || isFastingTomorrow)) {
      val todayMaghribMillis = parsePrayerTimeToMillis(todayDateStr, todayEntity.maghrib, cityTz)
      val todayIftarSoon = todayMaghribMillis - (14 * 60 * 1000L)

      val tomorrowMaghribMillis = parsePrayerTimeToMillis(tomorrowDateStr, tomorrowEntity.maghrib, cityTz)
      val tomorrowIftarSoon = tomorrowMaghribMillis - (14 * 60 * 1000L)

      if (isFastingToday && todayIftarSoon > now &&
        !wasNotificationTriggeredToday(context, "IFTAR_SOON", city.name, todayDateStr)
      ) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(todayIftarSoon))
        setExactRamadanAlarm(context, alarmManager, todayIftarSoon, REQUEST_CODE_IFTAR_SOON, "IFTAR_SOON", timeFmt, todayMaghribMillis)
      } else if (isFastingTomorrow && tomorrowIftarSoon > now && (isFastingToday || now > todayMaghribMillis)) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(tomorrowIftarSoon))
        setExactRamadanAlarm(context, alarmManager, tomorrowIftarSoon, REQUEST_CODE_IFTAR_SOON, "IFTAR_SOON", timeFmt, tomorrowMaghribMillis)
      } else {
        cancelRamadanAlarm(context, REQUEST_CODE_IFTAR_SOON, "IFTAR_SOON")
      }
    } else {
      cancelRamadanAlarm(context, REQUEST_CODE_IFTAR_SOON, "IFTAR_SOON")
    }

    // 3b. EID MUBARAK NOTIFICATION: Scheduled when Ramadan section disappears after last Iftar of Ramadan
    scheduleEidMubarakAlarmIfNeeded(
      context = context,
      alarmManager = alarmManager,
      todayEntity = todayEntity,
      tomorrowEntity = tomorrowEntity,
      todayDateStr = todayDateStr,
      tomorrowDateStr = tomorrowDateStr,
      cityTz = cityTz,
      now = now
    )

    // 3c. EID AL-ADHA NOTIFICATION: Scheduled for the morning of Eid al-Adha (10th Dhu al-Hijjah)
    scheduleEidAlAdhaAlarmIfNeeded(
      context = context,
      alarmManager = alarmManager,
      todayEntity = todayEntity,
      tomorrowEntity = tomorrowEntity,
      todayDateStr = todayDateStr,
      tomorrowDateStr = tomorrowDateStr,
      cityTz = cityTz,
      now = now
    )

    // 4. DAILY MIDNIGHT ROLLOVER ALARM (00:00:05 AM)
    scheduleDailyMidnightRollover(context, alarmManager, cityTz, now)

    // 4b. CRESCENT-WATCH SUNSET SYNC ALARM (runs ~45m after Maghrib ONLY on Ramadan/Eid month-boundary days)
    scheduleCrescentWatchSyncAlarm(
      context = context,
      alarmManager = alarmManager,
      todayEntity = todayEntity,
      tomorrowEntity = tomorrowEntity,
      todayDateStr = todayDateStr,
      tomorrowDateStr = tomorrowDateStr,
      cityTz = cityTz,
      now = now
    )

    // 5. DAILY FEATURE DISCOVERY TIP ALARM (Scheduled at a distinct time separated from all prayers)
    scheduleDailyFeatureTip(
      context = context,
      alarmManager = alarmManager,
      cityTz = cityTz,
      now = now,
      todayEntity = todayEntity,
      tomorrowEntity = tomorrowEntity
    )

    // 6. LOCAL MOSQUE PRAYER REMINDER ALARMS
    scheduleLocalPrayerAlarms(context, alarmManager, todayEntity, allowRecentCatchUp = allowRecentCatchUp)

    // 7. STALE LOCAL MOSQUE TIMINGS REMINDER (Triggers if timings have not been updated for > 30 days)
    com.example.util.LocalPrayerManager.checkAndNotifyStaleTimings(context, now)

    // Keep future offline cache replenished AFTER scheduling all critical alarms so 10s broadcast wakeups never timeout
    replenishOfflineCacheIfLow(context, city)
    }
  }

  /**
   * Retrieves or computes a valid PrayerEntity for any date entirely offline without internet.
   */
  suspend fun getOrComputePrayerEntity(
    context: Context,
    dateStr: String,
    rawCity: CityLocation
  ): PrayerEntity = withContext(NonCancellable) {
    val city = com.example.data.model.PresetCities.canonicalize(rawCity)
    val db = PrayerDatabase.getDatabase(context)
    val cached = db.prayerDao().getPrayerTimesForDateSync(dateStr)
    if (com.example.worker.PrayerSyncManager.isCachedEntityFreshForCity(cached, city)) {
      return@withContext cached!!
    }

    val cityTz = TimeZone.getTimeZone(city.timeZoneId)
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = cityTz }
    val parsedDate = try { sdf.parse(dateStr) ?: Date() } catch (_: Exception) { Date() }
    val cal = Calendar.getInstance(cityTz).apply { time = parsedDate }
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

    val computedEntity = PrayerEntity(
      date = dateStr,
      city = city.name,
      country = city.country,
      fajr = calc.fajr,
      sunrise = calc.sunrise,
      dhuhr = calc.dhuhr,
      asr = calc.asr,
      maghrib = calc.maghrib,
      isha = calc.isha,
      lastSyncedAt = System.currentTimeMillis(),
      syncSource = com.example.worker.PrayerSyncManager.OFFLINE_SYNC_SOURCE_V2
    )
    db.prayerDao().insertPrayerTimes(computedEntity)
    computedEntity
  }

  /**
   * Ensures that at least 30 days of offline astronomical prayer timings are always pre-cached in Room.
   */
  suspend fun replenishOfflineCacheIfLow(context: Context, rawCity: CityLocation) = withContext(NonCancellable) {
    try {
      val city = com.example.data.model.PresetCities.canonicalize(rawCity)
      val db = PrayerDatabase.getDatabase(context)
      val cityTz = TimeZone.getTimeZone(city.timeZoneId)
      val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }
      val todayStr = dateFormat.format(Date())
      val cachedCount = db.prayerDao().countFutureCachedDays(todayStr)
      if (cachedCount < 7) {
        Log.d(TAG, "Offline cache low ($cachedCount days left). Pre-calculating 30 days of offline timings...")
        val cal = Calendar.getInstance(cityTz)
        val tzOffsetHours = cityTz.getOffset(cal.timeInMillis) / 3600000.0
        val calcMethod = AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(city.country)

        val futureEntities = mutableListOf<PrayerEntity>()
        for (i in 1..30) {
          cal.add(Calendar.DAY_OF_YEAR, 1)
          val futureDateStr = dateFormat.format(cal.time)

          // Preserve fresh existing cached dates (v2 or Cloud API for current city)
          val alreadyPresent = db.prayerDao().getPrayerTimesForDateSync(futureDateStr)
          if (com.example.worker.PrayerSyncManager.isCachedEntityFreshForCity(alreadyPresent, city)) {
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
            syncSource = com.example.worker.PrayerSyncManager.OFFLINE_SYNC_SOURCE_V2
          )
          futureEntities.add(futureEntity)
        }
        if (futureEntities.isNotEmpty()) {
          db.prayerDao().insertAll(futureEntities)
        }
        Log.d(TAG, "Offline cache replenished (${futureEntities.size} days) successfully")
      }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(TAG, "Failed to replenish offline cache: ${e.message}")
    }
  }

  /**
   * Sets a silent midnight rollover alarm at local 00:00:05 AM so the scheduler wakes up at local
   * midnight to roll over Hijri/Gregorian dates, refresh widgets, and schedule alarms for the new day.
   */
  fun scheduleDailyMidnightRollover(
    context: Context,
    alarmManager: AlarmManager,
    cityTz: TimeZone,
    now: Long
  ) {
    val localTz = TimeZone.getDefault()
    val midnightCal = Calendar.getInstance(localTz).apply {
      timeInMillis = now
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 5)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= now) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }

    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_DAILY_ROLLOVER_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_MIDNIGHT_ROLLOVER,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnightCal.timeInMillis, pendingIntent)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnightCal.timeInMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled daily midnight rollover check at ${midnightCal.time}")
    } catch (e: SecurityException) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnightCal.timeInMillis, pendingIntent)
    }
  }

  fun setExactRamadanAlarm(
    context: Context,
    alarmManager: AlarmManager,
    triggerMillis: Long,
    requestCode: Int,
    eventType: String,
    timeFormatted: String,
    endTimeMillis: Long? = null
  ) {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_RAMADAN_ALARM
      data = Uri.parse("ramadan://alarm/$eventType/$requestCode")
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_RAMADAN_EVENT, eventType)
      putExtra(EXTRA_PRAYER_NAME, eventType)
      putExtra(EXTRA_PRAYER_TIME, timeFormatted)
      putExtra(EXTRA_NOTIFICATION_ID, requestCode)
      if (endTimeMillis != null && endTimeMillis > 0L) {
        putExtra(EXTRA_END_TIME_MILLIS, endTimeMillis)
      }
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    scheduleClockWakeupAlarm(
      context = context,
      alarmManager = alarmManager,
      triggerMillis = triggerMillis,
      requestCode = requestCode,
      pendingIntent = pendingIntent,
      label = "Ramadan-$eventType"
    )
  }

  fun cancelRamadanAlarm(context: Context, requestCode: Int, eventType: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_RAMADAN_ALARM
      data = Uri.parse("ramadan://alarm/$eventType/$requestCode")
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleLocalPrayerAlarms(
    context: Context,
    alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
    todayEntity: PrayerEntity? = null,
    allowRecentCatchUp: Boolean = false
  ) {
    val prayerCodes = mapOf(
      "Fajr" to REQUEST_CODE_LOCAL_FAJR,
      "Dhuhr" to REQUEST_CODE_LOCAL_DHUHR,
      "Asr" to REQUEST_CODE_LOCAL_ASR,
      "Maghrib" to REQUEST_CODE_LOCAL_MAGHRIB,
      "Isha" to REQUEST_CODE_LOCAL_ISHA
    )

    val maghribStartTime = todayEntity?.maghrib ?: com.example.util.LocalPrayerManager.getTodayMaghribStartTime(context)
    val localDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val now = System.currentTimeMillis()

    for ((prayerName, requestCode) in prayerCodes) {
      val timeHHmm = com.example.util.LocalPrayerManager.getLocalTimeHHmm(context, prayerName)
      val isEnabled = com.example.util.LocalPrayerManager.isReminderEnabled(context, prayerName)

      // Maghrib custom reminder rule: If the gap between Maghrib starting time and local mosque prayer time
      // is 5 minutes or less, the custom reminder does not trigger and is replaced by the main Maghrib reminder.
      if (prayerName == "Maghrib" && isEnabled && !timeHHmm.isNullOrBlank()) {
        if (com.example.util.LocalPrayerManager.shouldSkipMaghribCustomReminder(maghribStartTime, timeHHmm)) {
          Log.d(TAG, "Maghrib local gap is <= 5 mins ($maghribStartTime to $timeHHmm). Custom reminder cancelled; replaced by main Maghrib reminder.")
          cancelLocalPrayerAlarm(context, requestCode, prayerName)
          continue
        }
      }

      if (isEnabled && !timeHHmm.isNullOrBlank()) {
        val reminderMinutes = com.example.util.LocalPrayerManager.getReminderMinutesBefore(prayerName)
        val timeFormatted = com.example.util.LocalPrayerManager.formatTo12Hour(timeHHmm) ?: timeHHmm

        // Check if today's local reminder was missed within the last 30 minutes on boot/rollover/sync
        val notifiedToday = wasNotificationTriggeredToday(context, "LOCAL_$prayerName", "local", localDateStr)
        if (allowRecentCatchUp && !notifiedToday) {
          val parts = timeHHmm.split(":")
          val hour = parts.getOrNull(0)?.toIntOrNull()
          val minute = parts.getOrNull(1)?.toIntOrNull()
          if (hour != null && minute != null) {
            val todayReminderCal = Calendar.getInstance().apply {
              set(Calendar.HOUR_OF_DAY, hour)
              set(Calendar.MINUTE, minute)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
              add(Calendar.MINUTE, -reminderMinutes)
            }
            val todayReminderMillis = todayReminderCal.timeInMillis
            val todayJamatMillis = todayReminderMillis + (reminderMinutes * 60 * 1000L)
            if (shouldCatchUpMissedNotification(now, todayReminderMillis, todayJamatMillis, notifiedToday, allowRecentCatchUp)) {
              recordNotificationTriggered(context, "LOCAL_$prayerName", "local", localDateStr)
              PrayerNotificationHelper.showLocalPrayerNotification(
                context = context,
                prayerName = prayerName,
                mosqueTime = timeFormatted,
                minutesBefore = reminderMinutes,
                notificationId = requestCode,
                endTimeMillis = todayJamatMillis
              )
            }
          }
        }

        var triggerMillis = com.example.util.LocalPrayerManager.calculateNextReminderMillis(timeHHmm, reminderMinutes)
        // If already notified today and calculateNextReminderMillis still returned today (within early-wake jitter), shift to tomorrow
        if (notifiedToday && (triggerMillis - now) < 6 * 3600 * 1000L) {
          val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = triggerMillis
            add(Calendar.DAY_OF_YEAR, 1)
          }
          triggerMillis = tomorrowCal.timeInMillis
        }
        val jamatEndMillis = triggerMillis + (reminderMinutes * 60 * 1000L)

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
          action = ACTION_LOCAL_PRAYER_ALARM
          data = Uri.parse("localprayer://alarm/$prayerName/$requestCode")
          addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
          putExtra(EXTRA_PRAYER_NAME, prayerName)
          putExtra(EXTRA_PRAYER_TIME, timeFormatted)
          putExtra(EXTRA_NOTIFICATION_ID, requestCode)
          putExtra(EXTRA_IS_LOCAL_PRAYER, true)
          putExtra(EXTRA_LOCAL_REMINDER_MINUTES, reminderMinutes)
          putExtra(EXTRA_END_TIME_MILLIS, jamatEndMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
          context,
          requestCode,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleClockWakeupAlarm(
          context = context,
          alarmManager = alarmManager,
          triggerMillis = triggerMillis,
          requestCode = requestCode,
          pendingIntent = pendingIntent,
          label = "Local-$prayerName"
        )
      } else {
        cancelLocalPrayerAlarm(context, requestCode, prayerName)
      }
    }
  }

  fun cancelLocalPrayerAlarm(context: Context, requestCode: Int, prayerName: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_LOCAL_PRAYER_ALARM
      data = Uri.parse("localprayer://alarm/$prayerName/$requestCode")
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleEidMubarakAlarmIfNeeded(
    context: Context,
    alarmManager: AlarmManager,
    todayEntity: PrayerEntity,
    tomorrowEntity: PrayerEntity,
    todayDateStr: String,
    tomorrowDateStr: String,
    cityTz: TimeZone,
    now: Long
  ) {
    val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
    val todayDate = Date(now)
    val todayHijri = com.example.util.HijriDateHelper.getHijriDate(todayDate, adjustment)

    val prefs = context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE)
    val lastNotifiedYear = prefs.getInt("key_eid_mubarak_notified_year", 0)

    val isTodayLastDay = com.example.util.HijriDateHelper.isLastDayOfRamadan(todayDate, adjustment)

    val tomorrowCal = Calendar.getInstance().apply {
      time = todayDate
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val isTomorrowLastDay = com.example.util.HijriDateHelper.isLastDayOfRamadan(tomorrowCal.time, adjustment)

    // Case 1: Today is the last day of Ramadan
    if (isTodayLastDay) {
      val todayMaghribMillis = parsePrayerTimeToMillis(todayDateStr, todayEntity.maghrib, cityTz)
      // Disappears 1 hour after final Iftar (Maghrib)
      val disappearMillis = todayMaghribMillis + 60 * 60 * 1000L

      if (lastNotifiedYear != todayHijri.year) {
        if (now < disappearMillis) {
          val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(disappearMillis))
          setExactRamadanAlarm(context, alarmManager, disappearMillis, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK, timeFmt)
          return
        } else if (now in disappearMillis..(disappearMillis + 14 * 3600 * 1000L)) {
          // If we passed disappearance today and have not notified yet (e.g. app freshly opened or device restarted):
          PrayerNotificationHelper.showEidMubarakNotification(context)
          prefs.edit().putInt("key_eid_mubarak_notified_year", todayHijri.year).apply()
          cancelRamadanAlarm(context, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK)
          return
        }
      }
    } else if (isTomorrowLastDay) {
      // Case 2: Tomorrow is the last day of Ramadan
      val tomorrowMaghribMillis = parsePrayerTimeToMillis(tomorrowDateStr, tomorrowEntity.maghrib, cityTz)
      val tomorrowDisappearMillis = tomorrowMaghribMillis + 60 * 60 * 1000L
      val tomorrowHijri = com.example.util.HijriDateHelper.getHijriDate(tomorrowCal.time, adjustment)

      if (lastNotifiedYear != tomorrowHijri.year && now < tomorrowDisappearMillis) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(tomorrowDisappearMillis))
        setExactRamadanAlarm(context, alarmManager, tomorrowDisappearMillis, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK, timeFmt)
        return
      }
    } else if (todayHijri.month == 10 && todayHijri.day == 1 && lastNotifiedYear != todayHijri.year) {
      // Case 3: 1st of Shawwal (Eid Day) and haven't notified yet (e.g. Ramadan ended at 29 days at midnight)
      val morningMillis = computeEidAlAdhaMorningMillis(todayDateStr, todayEntity.sunrise, cityTz)
      if (now < morningMillis) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(morningMillis))
        setExactRamadanAlarm(context, alarmManager, morningMillis, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK, timeFmt)
        return
      } else {
        PrayerNotificationHelper.showEidMubarakNotification(context)
        prefs.edit().putInt("key_eid_mubarak_notified_year", todayHijri.year).apply()
        cancelRamadanAlarm(context, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK)
        return
      }
    }

    cancelRamadanAlarm(context, REQUEST_CODE_EID_MUBARAK, EVENT_EID_MUBARAK)
  }

  /**
   * Computes the next sunset+45m sync timestamp if today or tomorrow is a crescent-watch day
   * (Ramadan start/end or Eid transition window), or null otherwise.
   */
  fun computeCrescentSyncAlarmMillis(
    todayDateStr: String,
    todayMaghribTimeStr: String,
    tomorrowDateStr: String,
    tomorrowMaghribTimeStr: String,
    isTodayWatch: Boolean,
    isTomorrowWatch: Boolean,
    cityTz: TimeZone,
    now: Long
  ): Long? {
    val fortyFiveMins = 45 * 60 * 1000L
    if (isTodayWatch) {
      val todayTarget = parsePrayerTimeToMillis(todayDateStr, todayMaghribTimeStr, cityTz) + fortyFiveMins
      if (todayTarget > now) return todayTarget
    }
    if (isTomorrowWatch) {
      val tomorrowTarget = parsePrayerTimeToMillis(tomorrowDateStr, tomorrowMaghribTimeStr, cityTz) + fortyFiveMins
      if (tomorrowTarget > now) return tomorrowTarget
    }
    return null
  }

  fun scheduleCrescentWatchSyncAlarm(
    context: Context,
    alarmManager: AlarmManager,
    todayEntity: PrayerEntity,
    tomorrowEntity: PrayerEntity,
    todayDateStr: String,
    tomorrowDateStr: String,
    cityTz: TimeZone,
    now: Long
  ) {
    if (!com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(context)) {
      cancelCrescentWatchSyncAlarm(context, alarmManager)
      return
    }
    val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
    val todayDate = Date(now)
    val tomorrowDate = Calendar.getInstance().apply {
      time = todayDate
      add(Calendar.DAY_OF_YEAR, 1)
    }.time
    val isTodayWatch = com.example.util.HijriDateHelper.isCrescentWatchDay(todayDate, adjustment)
    val isTomorrowWatch = com.example.util.HijriDateHelper.isCrescentWatchDay(tomorrowDate, adjustment)

    if (!isTodayWatch && !isTomorrowWatch) {
      cancelCrescentWatchSyncAlarm(context, alarmManager)
      return
    }

    // If we are already inside tonight's post-Maghrib announcement window and haven't synced tonight, enqueue once
    val todayCheckMillis = parsePrayerTimeToMillis(todayDateStr, todayEntity.maghrib, cityTz) + 45 * 60 * 1000L
    if (isTodayWatch && now in todayCheckMillis..(todayCheckMillis + 4 * 3600 * 1000L)) {
      val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
      if (prefs.getString("key_last_crescent_sunset_sync_date", "") != todayDateStr) {
        prefs.edit().putString("key_last_crescent_sunset_sync_date", todayDateStr).apply()
        com.example.worker.PrayerSyncManager.enqueueMoonSightingSync(context)
      }
    }

    val triggerMillis = computeCrescentSyncAlarmMillis(
      todayDateStr = todayDateStr,
      todayMaghribTimeStr = todayEntity.maghrib,
      tomorrowDateStr = tomorrowDateStr,
      tomorrowMaghribTimeStr = tomorrowEntity.maghrib,
      isTodayWatch = isTodayWatch,
      isTomorrowWatch = isTomorrowWatch,
      cityTz = cityTz,
      now = now
    )

    if (triggerMillis == null) {
      cancelCrescentWatchSyncAlarm(context, alarmManager)
      return
    }

    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_CRESCENT_SYNC_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_CRESCENT_SYNC,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled crescent-watch sunset sync at ${Date(triggerMillis)}")
    } catch (_: Exception) {
      try {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      } catch (_: Exception) {}
    }
  }

  fun cancelCrescentWatchSyncAlarm(
    context: Context,
    alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
  ) {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_CRESCENT_SYNC_ALARM
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_CRESCENT_SYNC,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  /**
   * Computes Eid al-Adha morning notification timestamp: 20 minutes after sunrise (post-Ishraq),
   * or 07:00 AM local to [cityTz], whichever is later.
   */
  fun computeEidAlAdhaMorningMillis(
    dateStr: String,
    sunriseTimeStr: String,
    cityTz: TimeZone? = null
  ): Long {
    val tz = cityTz ?: TimeZone.getDefault()
    val sevenAmMillis = parsePrayerTimeToMillis(dateStr, "07:00", tz)
    val cleanSunrise = sunriseTimeStr.trim().split(" ")[0]
    val sunriseParts = cleanSunrise.split(":")
    val hasValidSunrise = sunriseParts.size >= 2 &&
      sunriseParts[0].toIntOrNull() in 0..23 &&
      sunriseParts[1].toIntOrNull() in 0..59
    if (!hasValidSunrise) return sevenAmMillis
    val postIshraqMillis = parsePrayerTimeToMillis(dateStr, cleanSunrise, tz) + (20 * 60 * 1000L)
    return maxOf(sevenAmMillis, postIshraqMillis)
  }

  fun scheduleEidAlAdhaAlarmIfNeeded(
    context: Context,
    alarmManager: AlarmManager,
    todayEntity: PrayerEntity,
    tomorrowEntity: PrayerEntity,
    todayDateStr: String,
    tomorrowDateStr: String,
    cityTz: TimeZone,
    now: Long
  ) {
    val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
    val todayDate = Date(now)
    val todayHijri = com.example.util.HijriDateHelper.getHijriDate(todayDate, adjustment)

    val tomorrowCal = Calendar.getInstance().apply {
      time = todayDate
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowHijri = com.example.util.HijriDateHelper.getHijriDate(tomorrowCal.time, adjustment)

    val prefs = context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE)
    val lastNotifiedYear = prefs.getInt("key_eid_al_adha_notified_year", 0)

    // Case 1: Today is Eid al-Adha (10th Dhu al-Hijjah)
    if (todayHijri.month == 12 && todayHijri.day == 10) {
      if (lastNotifiedYear != todayHijri.year) {
        val morningMillis = computeEidAlAdhaMorningMillis(todayDateStr, todayEntity.sunrise, cityTz)
        if (now < morningMillis) {
          val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(morningMillis))
          setExactRamadanAlarm(context, alarmManager, morningMillis, REQUEST_CODE_EID_AL_ADHA, EVENT_EID_AL_ADHA, timeFmt)
          return
        } else if (now in morningMillis..(morningMillis + 14 * 3600 * 1000L)) {
          PrayerNotificationHelper.showEidAlAdhaNotification(context)
          prefs.edit().putInt("key_eid_al_adha_notified_year", todayHijri.year).apply()
          cancelRamadanAlarm(context, REQUEST_CODE_EID_AL_ADHA, EVENT_EID_AL_ADHA)
          return
        }
      }
    } else if (tomorrowHijri.month == 12 && tomorrowHijri.day == 10) {
      // Case 2: Tomorrow is Eid al-Adha (9th Dhu al-Hijjah / Day of Arafah) -> schedule Eid morning alarm
      if (lastNotifiedYear != tomorrowHijri.year) {
        val tomorrowMorningMillis = computeEidAlAdhaMorningMillis(tomorrowDateStr, tomorrowEntity.sunrise, cityTz)
        if (now < tomorrowMorningMillis) {
          val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { this.timeZone = cityTz }.format(Date(tomorrowMorningMillis))
          setExactRamadanAlarm(context, alarmManager, tomorrowMorningMillis, REQUEST_CODE_EID_AL_ADHA, EVENT_EID_AL_ADHA, timeFmt)
          return
        }
      }
    }

    cancelRamadanAlarm(context, REQUEST_CODE_EID_AL_ADHA, EVENT_EID_AL_ADHA)
  }

  fun scheduleTestRamadanAlarm(context: Context, delaySeconds: Int = 10, eventType: String = "SUHOOR_SOON") {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val triggerMillis = System.currentTimeMillis() + (delaySeconds * 1000L)
    val reqCode = if (eventType == "SUHOOR_SOON") REQUEST_CODE_SUHOOR_SOON else REQUEST_CODE_IFTAR_SOON

    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_RAMADAN_ALARM
      data = Uri.parse("ramadan://test/$eventType")
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_RAMADAN_EVENT, eventType)
      putExtra(EXTRA_PRAYER_NAME, eventType)
      putExtra(EXTRA_PRAYER_TIME, "Exact Alarm Verified")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    scheduleClockWakeupAlarm(
      context = context,
      alarmManager = alarmManager,
      triggerMillis = triggerMillis,
      requestCode = reqCode,
      pendingIntent = pendingIntent,
      label = "TestRamadan-$eventType"
    )
  }

  fun scheduleDailyFeatureTip(
    context: Context,
    alarmManager: AlarmManager,
    cityTz: TimeZone,
    now: Long,
    todayEntity: PrayerEntity? = null,
    tomorrowEntity: PrayerEntity? = null
  ) {
    if (!com.example.util.FeatureNotificationHelper.isTipsEnabled(context)) {
      cancelAlarm(context, REQUEST_CODE_FEATURE_TIP)
      return
    }

    val localDeviceTz = TimeZone.getDefault()
    val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }.format(Date(now))
    val tomorrowCal = Calendar.getInstance(cityTz).apply {
      timeInMillis = now
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }.format(tomorrowCal.time)

    // Collect all prayer timestamps for today and tomorrow to guarantee strict separation
    val prayerTimestamps = mutableListOf<Long>()
    fun addEntityTimes(entity: PrayerEntity?, dateStr: String) {
      if (entity == null) return
      val times = listOf(
        entity.fajr, entity.sunrise, entity.dhuhr, entity.asr, entity.maghrib, entity.isha
      )
      for (t in times) {
        val m = parsePrayerTimeToMillis(dateStr, t, cityTz)
        if (m > 0) prayerTimestamps.add(m)
      }
    }
    addEntityTimes(todayEntity, todayDateStr)
    addEntityTimes(tomorrowEntity, tomorrowDateStr)

    // Also include local mosque prayer reminder timestamps across upcoming 2 days so feature tips stay separate
    for (pName in com.example.util.LocalPrayerManager.SUPPORTED_PRAYERS) {
      if (!com.example.util.LocalPrayerManager.isReminderEnabled(context, pName)) continue
      val hhmm = com.example.util.LocalPrayerManager.getLocalTimeHHmm(context, pName) ?: continue
      val parts = hhmm.split(":")
      val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
      val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
      val minsBefore = com.example.util.LocalPrayerManager.getReminderMinutesBefore(pName)
      for (dayOffset in 0..2) {
        val localCal = Calendar.getInstance(localDeviceTz).apply {
          timeInMillis = now
          add(Calendar.DAY_OF_YEAR, dayOffset)
          set(Calendar.HOUR_OF_DAY, h)
          set(Calendar.MINUTE, m)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        prayerTimestamps.add(localCal.timeInMillis)
        prayerTimestamps.add(localCal.timeInMillis - minsBefore * 60 * 1000L)
      }
    }

    // Check if feature tip was already sent today
    val prefs = context.getSharedPreferences("feature_tips_prefs", Context.MODE_PRIVATE)
    val lastSentDate = prefs.getString("key_last_feature_tip_date", "")
    val tipAlreadySentToday = (lastSentDate == todayDateStr)

    // Candidate daytime slots (Hour, Minute) during waking hours (10:30 AM to 8:00 PM)
    val candidateHours = listOf(
      Pair(10, 30),
      Pair(11, 0),
      Pair(11, 30),
      Pair(14, 30),
      Pair(15, 0),
      Pair(15, 30),
      Pair(16, 0),
      Pair(16, 30),
      Pair(19, 30),
      Pair(20, 0)
    )

    data class CandidateSlot(val timeMillis: Long, val minDistanceToPrayerMillis: Long)

    val minTriggerTime = now + 24 * 3600 * 1000L // 1 day after from now
    val minSafeDistanceMillis = 45 * 60 * 1000L // Minimum 45-minute strict buffer from ANY prayer
    val wakingHours = (10..20).toList() // 10 AM to 8 PM (no sleeping time)
    val random = java.util.Random()
    val safeCandidates = mutableListOf<CandidateSlot>()

    // Generate randomized slots across tomorrow and the next day (1 to 2 days out)
    for (dayOffset in 1..2) {
      for (i in 0..15) {
        val hour = wakingHours[random.nextInt(wakingHours.size)]
        val minute = random.nextInt(60)
        val cal = Calendar.getInstance(localDeviceTz).apply {
          timeInMillis = now
          add(Calendar.DAY_OF_YEAR, dayOffset)
          set(Calendar.HOUR_OF_DAY, hour)
          set(Calendar.MINUTE, minute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val slotTime = cal.timeInMillis
        if (slotTime >= minTriggerTime) {
          var minDistance = Long.MAX_VALUE
          for (pTime in prayerTimestamps) {
            val dist = kotlin.math.abs(slotTime - pTime)
            if (dist < minDistance) {
              minDistance = dist
            }
          }
          if (minDistance >= minSafeDistanceMillis) {
            safeCandidates.add(CandidateSlot(slotTime, minDistance))
          }
        }
      }
    }

    val chosenMillis = if (safeCandidates.isNotEmpty()) {
      safeCandidates[random.nextInt(safeCandidates.size)].timeMillis
    } else {
      minTriggerTime + (random.nextInt(8) * 3600 * 1000L)
    }

    val triggerMillis = chosenMillis
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = com.example.util.FeatureNotificationHelper.ACTION_FEATURE_TIP_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_NOTIFICATION_ID, REQUEST_CODE_FEATURE_TIP)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_FEATURE_TIP,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled daily feature tip alarm at ${Date(triggerMillis)} (strictly separated from prayer times)")
    } catch (e: Exception) {
      alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }
  }

  /**
   * Schedule a quick test alarm to demonstrate waking up and firing exact notification while minimized.
   */
  fun scheduleTestAlarm(context: Context, delaySeconds: Int = 10) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val triggerMillis = System.currentTimeMillis() + (delaySeconds * 1000L)

    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_TEST_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_PRAYER_NAME, "Test Prayer Notification")
      putExtra(EXTRA_PRAYER_TIME, "Exact Alarm Verified")
      putExtra(EXTRA_NOTIFICATION_ID, REQUEST_CODE_TEST)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_TEST,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    scheduleClockWakeupAlarm(
      context = context,
      alarmManager = alarmManager,
      triggerMillis = triggerMillis,
      requestCode = REQUEST_CODE_TEST,
      pendingIntent = pendingIntent,
      label = "TestPrayer"
    )
  }

  private fun setExactAlarm(
    context: Context,
    alarmManager: AlarmManager,
    triggerMillis: Long,
    requestCode: Int,
    prayerName: String,
    prayerTime: String,
    isForbidden: Boolean = false,
    endTimeMillis: Long? = null
  ) {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_PRAYER_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_PRAYER_NAME, prayerName)
      putExtra(EXTRA_PRAYER_TIME, prayerTime)
      putExtra(EXTRA_NOTIFICATION_ID, requestCode)
      putExtra(EXTRA_IS_FORBIDDEN, isForbidden)
      if (endTimeMillis != null && endTimeMillis > 0L) {
        putExtra(EXTRA_END_TIME_MILLIS, endTimeMillis)
      }
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    scheduleClockWakeupAlarm(
      context = context,
      alarmManager = alarmManager,
      triggerMillis = triggerMillis,
      requestCode = requestCode,
      pendingIntent = pendingIntent,
      label = prayerName
    )
  }

  /**
   * Schedules a Doze-exempt wakeup alarm using AlarmManager.setAlarmClock on M+ (falling back to
   * setExactAndAllowWhileIdle / setAndAllowWhileIdle only if exact alarm capability is absent),
   * guaranteeing critical prayer, forbidden, Ramadan, and Jamat notifications fire on time.
   */
  private fun scheduleClockWakeupAlarm(
    context: Context,
    alarmManager: AlarmManager,
    triggerMillis: Long,
    requestCode: Int,
    pendingIntent: PendingIntent,
    label: String
  ) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
          (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms())) {
        val showIntent = Intent(context, com.example.MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
          context,
          requestCode,
          showIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(
          AlarmManager.AlarmClockInfo(triggerMillis, showPendingIntent),
          pendingIntent
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled Doze-exempt alarm for $label at $triggerMillis")
    } catch (e: SecurityException) {
      Log.e(TAG, "Exact alarm not allowed for $label, falling back to setAndAllowWhileIdle", e)
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }
  }

  fun cancelAlarm(context: Context, requestCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_PRAYER_ALARM
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  /**
   * Schedules a lightweight one-shot broadcast at [dismissAtMillis] to dismiss the currently active
   * notification when its time window ends — even if the next notification is disabled by toggle.
   * Uses RTC_WAKEUP (not setAlarmClock) so no status-bar alarm icon is shown and zero background
   * services are used.
   */
  fun scheduleAutoDismissAlarm(
    context: Context,
    dismissAtMillis: Long,
    targetNotificationId: Int,
    token: Long
  ) {
    if (dismissAtMillis <= System.currentTimeMillis()) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_AUTO_DISMISS_NOTIFICATION
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
      putExtra(EXTRA_NOTIFICATION_ID, targetNotificationId)
      putExtra(EXTRA_AUTO_DISMISS_TOKEN, token)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_AUTO_DISMISS,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dismissAtMillis, pendingIntent)
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dismissAtMillis, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, dismissAtMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled one-shot auto-dismiss alarm for notification $targetNotificationId at $dismissAtMillis")
    } catch (_: SecurityException) {
      try {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dismissAtMillis, pendingIntent)
      } catch (_: Exception) {}
    } catch (_: Exception) {}
  }

  fun cancelAutoDismissAlarm(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_AUTO_DISMISS_NOTIFICATION
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_AUTO_DISMISS,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  /**
   * Schedules a one-shot wakeup alarm at [triggerAtMillis] (typically 8:00 AM) to deliver an
   * app update notification that was discovered during sleeping hours (9:00 PM - 5:00 AM).
   */
  fun scheduleQueuedUpdateNotificationAlarm(context: Context, triggerAtMillis: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_DELIVER_QUEUED_UPDATE_ALARM
      addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_QUEUED_UPDATE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
      Log.d(TAG, "Scheduled queued update notification alarm for ${Date(triggerAtMillis)}")
    } catch (_: SecurityException) {
      try {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } catch (_: Exception) {}
    } catch (_: Exception) {}
  }

  /**
   * Computes the exact epoch timestamp when [prayerName]'s valid time window ends.
   */
  fun computePrayerEndTimeMillis(
    prayerName: String,
    triggerMillis: Long,
    dayEntity: PrayerEntity,
    nextDayEntity: PrayerEntity,
    cityTz: TimeZone? = null
  ): Long {
    val dateStr = dayEntity.date
    val nextDateStr = nextDayEntity.date
    val sunriseMillis = parsePrayerTimeToMillis(dateStr, dayEntity.sunrise, cityTz)
    val dhuhrMillis = parsePrayerTimeToMillis(dateStr, dayEntity.dhuhr, cityTz)
    val maghribMillis = parsePrayerTimeToMillis(dateStr, dayEntity.maghrib, cityTz)

    return when (prayerName) {
      "Fajr" -> sunriseMillis
      "Ishraq" -> (sunriseMillis + dhuhrMillis) / 2L
      "Duha" -> dhuhrMillis - (5 * 60 * 1000L)
      "Dhuhr" -> parsePrayerTimeToMillis(dateStr, dayEntity.asr, cityTz)
      "Asr" -> maghribMillis - (15 * 60 * 1000L)
      "Maghrib" -> parsePrayerTimeToMillis(dateStr, dayEntity.isha, cityTz)
      "Isha" -> parsePrayerTimeToMillis(nextDateStr, nextDayEntity.fajr, cityTz)
      "Tahajjud" -> {
        val sameDayFajr = parsePrayerTimeToMillis(dateStr, dayEntity.fajr, cityTz)
        if (sameDayFajr > triggerMillis) sameDayFajr
        else parsePrayerTimeToMillis(nextDateStr, nextDayEntity.fajr, cityTz)
      }
      else -> triggerMillis + (60 * 60 * 1000L)
    }
  }

  /**
   * Resolves a fallback end-time timestamp when an alarm Intent lacks EXTRA_END_TIME_MILLIS.
   */
  suspend fun resolveEndTimeMillisFallback(
    context: Context,
    prayerName: String,
    isForbidden: Boolean,
    ramadanEvent: String?,
    isLocalPrayer: Boolean,
    reminderMinutes: Int,
    now: Long = System.currentTimeMillis()
  ): Long? = withContext(Dispatchers.IO) {
    try {
      if (isLocalPrayer) {
        return@withContext now + (reminderMinutes.coerceAtLeast(1) * 60 * 1000L)
      }
      val repo = com.example.repository.PrayerRepository(context)
      val city = repo.getSelectedCity()
      val cityTz = TimeZone.getTimeZone(city.timeZoneId)
      val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }
      val todayDateStr = dateFormat.format(Date(now))
      val tomorrowCal = Calendar.getInstance(cityTz).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
      }
      val tomorrowDateStr = dateFormat.format(tomorrowCal.time)
      val todayEntity = getOrComputePrayerEntity(context, todayDateStr, city)
      val tomorrowEntity = getOrComputePrayerEntity(context, tomorrowDateStr, city)

      if (!ramadanEvent.isNullOrEmpty()) {
        return@withContext when (ramadanEvent) {
          "SUHOOR_SOON" -> parsePrayerTimeToMillis(todayDateStr, todayEntity.fajr, cityTz)
          "IFTAR_SOON" -> parsePrayerTimeToMillis(todayDateStr, todayEntity.maghrib, cityTz)
          else -> null
        }
      }
      if (isForbidden) {
        val item = computeForbiddenTimesForScheduling(todayEntity, cityTz)
          .firstOrNull { it.name == prayerName }
        return@withContext item?.endMillis
      }
      computePrayerEndTimeMillis(prayerName, now, todayEntity, tomorrowEntity, cityTz)
    } catch (_: Exception) {
      null
    }
  }

  fun parsePrayerTimeToMillis(dateStr: String, timeStr: String, timeZone: TimeZone? = null): Long {
    // dateStr e.g. "2026-09-22", timeStr e.g. "05:12" or "05:12 (EEST)"
    val cleanTime = timeStr.trim().split(" ")[0]
    val fullStr = "$dateStr $cleanTime"
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
      if (timeZone != null) {
        this.timeZone = timeZone
      }
    }
    return try {
      sdf.parse(fullStr)?.time ?: System.currentTimeMillis()
    } catch (_: Exception) {
      System.currentTimeMillis()
    }
  }

  data class VoluntaryTimes(
    val ishraq: String,
    val duha: String,
    val tahajjud: String
  )

  fun computeVoluntaryTimes(prayerEntity: PrayerEntity, timeZone: TimeZone? = null): VoluntaryTimes {
    val date = prayerEntity.date
    val sunriseMillis = parsePrayerTimeToMillis(date, prayerEntity.sunrise, timeZone)
    val dhuhrMillis = parsePrayerTimeToMillis(date, prayerEntity.dhuhr, timeZone)
    val maghribMillis = parsePrayerTimeToMillis(date, prayerEntity.maghrib, timeZone)
    val fajrMillis = parsePrayerTimeToMillis(date, prayerEntity.fajr, timeZone)

    // Ishraq: 15 minutes after sunrise
    val ishraqMillis = sunriseMillis + (15 * 60 * 1000L)

    // Duha: midpoint between sunrise and dhuhr
    val duhaMillis = (sunriseMillis + dhuhrMillis) / 2

    // Tahajjud: last third of the night (between Maghrib and tomorrow's Fajr)
    val nextFajrMillis = fajrMillis + (24 * 3600 * 1000L)
    val nightDuration = (nextFajrMillis - maghribMillis).coerceAtLeast(6 * 3600 * 1000L)
    val tahajjudMillis = nextFajrMillis - (nightDuration / 3)

    val timeFormat = SimpleDateFormat("HH:mm", Locale.US).apply {
      if (timeZone != null) this.timeZone = timeZone
    }
    return VoluntaryTimes(
      ishraq = timeFormat.format(java.util.Date(ishraqMillis)),
      duha = timeFormat.format(java.util.Date(duhaMillis)),
      tahajjud = timeFormat.format(java.util.Date(tahajjudMillis))
    )
  }

  data class ForbiddenScheduleItem(
    val name: String,
    val startMillis: Long,
    val endMillis: Long,
    val intervalFormatted: String,
    val requestCode: Int
  )

  fun computeForbiddenTimesForScheduling(prayerEntity: PrayerEntity, timeZone: TimeZone? = null): List<ForbiddenScheduleItem> {
    val date = prayerEntity.date
    val sunriseMillis = parsePrayerTimeToMillis(date, prayerEntity.sunrise, timeZone)
    val dhuhrMillis = parsePrayerTimeToMillis(date, prayerEntity.dhuhr, timeZone)
    val maghribMillis = parsePrayerTimeToMillis(date, prayerEntity.maghrib, timeZone)

    val timeFormat = SimpleDateFormat("hh:mm a", Locale.US).apply {
      if (timeZone != null) this.timeZone = timeZone
    }
    val ishraqMillis = sunriseMillis + (15 * 60 * 1000L)
    val zenithStartMillis = dhuhrMillis - (5 * 60 * 1000L)
    val sunsetStartMillis = maghribMillis - (15 * 60 * 1000L)

    return listOf(
      ForbiddenScheduleItem(
        name = "Sunrise Transition",
        startMillis = sunriseMillis,
        endMillis = ishraqMillis,
        intervalFormatted = "${timeFormat.format(java.util.Date(sunriseMillis))} - ${timeFormat.format(java.util.Date(ishraqMillis))}",
        requestCode = REQUEST_CODE_FORBIDDEN_SUNRISE
      ),
      ForbiddenScheduleItem(
        name = "Midday Solar Zenith",
        startMillis = zenithStartMillis,
        endMillis = dhuhrMillis,
        intervalFormatted = "${timeFormat.format(java.util.Date(zenithStartMillis))} - ${timeFormat.format(java.util.Date(dhuhrMillis))}",
        requestCode = REQUEST_CODE_FORBIDDEN_ZENITH
      ),
      ForbiddenScheduleItem(
        name = "Sunset Transition",
        startMillis = sunsetStartMillis,
        endMillis = maghribMillis,
        intervalFormatted = "${timeFormat.format(java.util.Date(sunsetStartMillis))} - ${timeFormat.format(java.util.Date(maghribMillis))}",
        requestCode = REQUEST_CODE_FORBIDDEN_SUNSET
      )
    )
  }
}
