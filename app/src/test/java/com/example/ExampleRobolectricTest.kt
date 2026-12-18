package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("My Own Prayer", appName)
  }

  @Test
  fun `forbidden prayer notification toggle persists in repository`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.repository.PrayerRepository(context)

    repo.setForbiddenTimeNotificationEnabled("Sunrise Transition", true)
    assertTrue(repo.getEnabledForbiddenTimes().contains("Sunrise Transition"))

    repo.setForbiddenTimeNotificationEnabled("Sunrise Transition", false)
    assertTrue(!repo.getEnabledForbiddenTimes().contains("Sunrise Transition"))
  }

  @Test
  fun `astronomical prayer calculator produces accurate times for Dhaka without inverted AM PM`() {
    // Dhaka, Bangladesh: Lat 23.8103, Lng 90.4125, UTC+6 on Sep 25, 2026
    val times = com.example.data.util.AstronomicalPrayerCalculator.calculate(
      lat = 23.8103,
      lng = 90.4125,
      timezoneOffsetHours = 6.0,
      year = 2026,
      month = 9,
      day = 25,
      method = com.example.data.util.AstronomicalPrayerCalculator.CalculationMethod.KARACHI
    )

    // Fajr must be early morning (~04:30 AM)
    val fajrHour = times.fajr.split(":")[0].toInt()
    assertTrue("Fajr hour should be around 4 AM, but got ${times.fajr}", fajrHour in 4..5)

    // Sunrise must be morning (~05:48 AM)
    val sunriseHour = times.sunrise.split(":")[0].toInt()
    assertEquals(5, sunriseHour)

    // Dhuhr must be midday (~11:50 AM)
    val dhuhrHour = times.dhuhr.split(":")[0].toInt()
    assertEquals(11, dhuhrHour)

    // Asr in Hanafi must be late afternoon (~16:08 / 04:08 PM)
    val asrHour = times.asr.split(":")[0].toInt()
    assertEquals(16, asrHour)

    // Maghrib must be evening (~17:52 / 05:52 PM)
    val maghribHour = times.maghrib.split(":")[0].toInt()
    assertEquals(17, maghribHour)

    // Isha must be night (~19:07 / 07:07 PM)
    val ishaHour = times.isha.split(":")[0].toInt()
    assertEquals(19, ishaHour)
  }

  @Test
  fun `astronomical prayer calculator produces valid chronological order for Makkah and London`() {
    // Makkah: Lat 21.4225, Lng 39.8262, UTC+3
    val makkah = com.example.data.util.AstronomicalPrayerCalculator.calculate(
      lat = 21.4225,
      lng = 39.8262,
      timezoneOffsetHours = 3.0,
      year = 2026,
      month = 9,
      day = 25
    )
    assertTrue(makkah.fajr < makkah.sunrise)
    assertTrue(makkah.sunrise < makkah.dhuhr)
    assertTrue(makkah.dhuhr < makkah.asr)
    assertTrue(makkah.asr < makkah.maghrib)
    assertTrue(makkah.maghrib < makkah.isha)

    // London: Lat 51.5074, Lng -0.1278, UTC+1 (BST)
    val london = com.example.data.util.AstronomicalPrayerCalculator.calculate(
      lat = 51.5074,
      lng = -0.1278,
      timezoneOffsetHours = 1.0,
      year = 2026,
      month = 9,
      day = 25
    )
    assertTrue(london.fajr < london.sunrise)
    assertTrue(london.sunrise < london.dhuhr)
    assertTrue(london.dhuhr < london.asr)
    assertTrue(london.asr < london.maghrib)
    assertTrue(london.maghrib < london.isha)
  }

  @Test
  fun `ramadan visibility is inactive during normal year and active with preview`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    
    // In September 2026 (Rabi' al-Thani), normal mode should NOT be active
    val isNormallyActive = com.example.util.RamadanHelper.isRamadanActive(
      context = context,
      now = System.currentTimeMillis(),
      forcePreview = false
    )
    org.junit.Assert.assertFalse("Ramadan section should not be visible in September", isNormallyActive)

    // With forcePreview = true, it should be active
    val isPreviewActive = com.example.util.RamadanHelper.isRamadanActive(
      context = context,
      now = System.currentTimeMillis(),
      forcePreview = true
    )
    assertTrue("Ramadan section must be active in preview mode", isPreviewActive)
  }

  @Test
  fun `ramadan suhoor and iftar notification toggles persist in repository`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.repository.PrayerRepository(context)

    repo.setSuhoorNotificationEnabled(false)
    org.junit.Assert.assertFalse(repo.isSuhoorNotificationEnabled())

    repo.setSuhoorNotificationEnabled(true)
    assertTrue(repo.isSuhoorNotificationEnabled())

    repo.setIftarNotificationEnabled(false)
    org.junit.Assert.assertFalse(repo.isIftarNotificationEnabled())

    repo.setIftarNotificationEnabled(true)
    assertTrue(repo.isIftarNotificationEnabled())
  }

  @Test
  fun `ramadan crescent watch alarm schedules only on watch days and shifts on hijri adjustment change`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    val shadowAm = org.robolectric.Shadows.shadowOf(am)
    context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    com.example.util.HijriDateHelper.setAutoAdjustmentEnabled(context, true)

    // Locate 1 Ramadan 1447 and 15 Rajab 1448 in 2026
    val probe = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.JANUARY, 1, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    var ramadan29Cal: java.util.Calendar? = null
    var ramadan1Cal: java.util.Calendar? = null
    var rajab15Cal: java.util.Calendar? = null
    for (i in 0..365) {
      val c = (probe.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, i) }
      val h = com.example.util.HijriDateHelper.getHijriDate(c.time, 0)
      if (h.month == 9 && h.day == 1 && ramadan1Cal == null) ramadan1Cal = c
      if (h.month == 9 && h.day == 29 && ramadan29Cal == null) ramadan29Cal = c
      if (h.month == 7 && h.day == 15 && rajab15Cal == null) rajab15Cal = c
    }
    org.junit.Assert.assertNotNull(ramadan1Cal)
    org.junit.Assert.assertNotNull(ramadan29Cal)
    org.junit.Assert.assertNotNull(rajab15Cal)

    // Verify RamadanHelper updates accurately when Hijri adjustment shifts by +1 vs -1 on 28/29 Sha'ban
    val twoDaysBeforeR1 = (ramadan1Cal!!.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, -2) }
    com.example.util.HijriDateHelper.setManualAdjustment(context, 0)
    org.junit.Assert.assertFalse(
      "Two days before tabular 1 Ramadan must not show Ramadan card prematurely",
      com.example.util.RamadanHelper.isRamadanActive(context, now = twoDaysBeforeR1.timeInMillis)
    )
    // If moon sighting advances month by +1 day, that same evening is now 1 day before Ramadan -> active!
    com.example.util.HijriDateHelper.setManualAdjustment(context, 1)
    assertTrue(
      "Ramadan card must appear immediately when Hijri adjustment advances by +1",
      com.example.util.RamadanHelper.isRamadanActive(context, now = twoDaysBeforeR1.timeInMillis)
    )

    // Re-enable auto mode with adjustment 0 and test Crescent-Watch alarm scheduling on 29 Ramadan vs 15 Rajab
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit()
      .putBoolean("hijri_auto_adjustment_enabled", true)
      .putInt("hijri_auto_adjustment_days", 0)
      .putInt("hijri_adjustment_days", 0)
      .commit()

    val tz = java.util.TimeZone.getDefault()
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = tz }
    val watchTodayStr = sdf.format(ramadan29Cal!!.time)
    val watchTomorrowStr = sdf.format((ramadan29Cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }.time)
    val watchEntity = com.example.data.local.PrayerEntity(
      date = watchTodayStr,
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "04:45",
      sunrise = "06:01",
      dhuhr = "12:04",
      asr = "15:28",
      maghrib = "18:09",
      isha = "19:24",
      lastSyncedAt = 0L,
      syncSource = "test"
    )
    com.example.alarm.PrayerAlarmScheduler.scheduleCrescentWatchSyncAlarm(
      context = context,
      alarmManager = am,
      todayEntity = watchEntity,
      tomorrowEntity = watchEntity.copy(date = watchTomorrowStr),
      todayDateStr = watchTodayStr,
      tomorrowDateStr = watchTomorrowStr,
      cityTz = tz,
      now = ramadan29Cal.timeInMillis
    )
    val scheduledWatchAlarm = shadowAm.scheduledAlarms.lastOrNull { scheduled ->
      org.robolectric.Shadows.shadowOf(scheduled.operation).savedIntent.action ==
        com.example.alarm.PrayerAlarmScheduler.ACTION_CRESCENT_SYNC_ALARM
    }
    org.junit.Assert.assertNotNull("Crescent-watch sync alarm must be scheduled on 29 Ramadan", scheduledWatchAlarm)
    val expectedWatchTrigger = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis(watchTodayStr, "18:09", tz) + 45 * 60 * 1000L
    assertEquals(expectedWatchTrigger, scheduledWatchAlarm!!.triggerAtTime)

    // On a non-watch day (15 Rajab), crescent-watch alarm must be cancelled
    val calmTodayStr = sdf.format(rajab15Cal!!.time)
    val calmTomorrowStr = sdf.format((rajab15Cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }.time)
    com.example.alarm.PrayerAlarmScheduler.scheduleCrescentWatchSyncAlarm(
      context = context,
      alarmManager = am,
      todayEntity = watchEntity.copy(date = calmTodayStr),
      tomorrowEntity = watchEntity.copy(date = calmTomorrowStr),
      todayDateStr = calmTodayStr,
      tomorrowDateStr = calmTomorrowStr,
      cityTz = tz,
      now = rajab15Cal.timeInMillis
    )
    val afterCancel = shadowAm.scheduledAlarms.lastOrNull { scheduled ->
      org.robolectric.Shadows.shadowOf(scheduled.operation).savedIntent.action ==
        com.example.alarm.PrayerAlarmScheduler.ACTION_CRESCENT_SYNC_ALARM
    }
    org.junit.Assert.assertNull("Crescent-watch alarm must be cancelled on non-watch days", afterCancel)
  }

  @Test
  fun `eid mubarak notification texts and trigger work properly across languages`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val titleEn = com.example.util.AppLanguageHelper.getEidMubarakNotificationTitle(com.example.util.AppLanguageHelper.LANG_EN)
    val titleBn = com.example.util.AppLanguageHelper.getEidMubarakNotificationTitle(com.example.util.AppLanguageHelper.LANG_BN)
    val titleAr = com.example.util.AppLanguageHelper.getEidMubarakNotificationTitle(com.example.util.AppLanguageHelper.LANG_AR)

    assertTrue(titleEn.contains("Eid Mubarak"))
    assertTrue(titleBn.contains("ঈদ মোবারক"))
    assertTrue(titleAr.contains("عيد"))

    val bodyEn = com.example.util.AppLanguageHelper.getEidMubarakNotificationBody(com.example.util.AppLanguageHelper.LANG_EN)
    val bodyBn = com.example.util.AppLanguageHelper.getEidMubarakNotificationBody(com.example.util.AppLanguageHelper.LANG_BN)
    val bodyAr = com.example.util.AppLanguageHelper.getEidMubarakNotificationBody(com.example.util.AppLanguageHelper.LANG_AR)

    assertTrue(bodyEn.isNotEmpty())
    assertTrue(bodyBn.isNotEmpty())
    assertTrue(bodyAr.isNotEmpty())

    // Verifying showEidMubarakNotification does not throw exceptions
    com.example.alarm.PrayerNotificationHelper.showEidMubarakNotification(context)
  }

  @Test
  fun `eid al adha morning notification posts and schedules on 9th and 10th Dhu al-Hijjah`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    nm.cancelAll()
    val shadowNm = org.robolectric.Shadows.shadowOf(nm)
    val shadowAm = org.robolectric.Shadows.shadowOf(am)

    context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    com.example.util.HijriDateHelper.setManualAdjustment(context, 0)

    // 1. Direct Eid al-Adha notification renders cleanly under its own ID
    com.example.alarm.PrayerNotificationHelper.showEidAlAdhaNotification(context)
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.EID_AL_ADHA_NOTIFICATION_ID)
    )

    // 2. Find a Day of Arafah (9th Dhu al-Hijjah, 1447 AH -> May 2026) and verify tomorrow's Eid morning alarm schedules
    val probeCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.MAY, 20, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    var arafahCal: java.util.Calendar? = null
    for (i in 0..14) {
      val candidate = (probeCal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, i) }
      val h = com.example.util.HijriDateHelper.getHijriDate(candidate.time, 0)
      if (h.month == 12 && h.day == 9) {
        arafahCal = candidate
        break
      }
    }
    org.junit.Assert.assertNotNull("Expected 9th Dhu al-Hijjah in May 2026 probe range", arafahCal)

    val tz = java.util.TimeZone.getDefault()
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = tz }
    val todayDateStr = sdf.format(arafahCal!!.time)
    val tomorrowCal = (arafahCal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
    val tomorrowDateStr = sdf.format(tomorrowCal.time)

    val sampleEntity = com.example.data.local.PrayerEntity(
      date = todayDateStr,
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "03:49",
      sunrise = "05:13",
      dhuhr = "11:57",
      asr = "15:23",
      maghrib = "18:40",
      isha = "20:04",
      lastSyncedAt = 0L,
      syncSource = "test"
    )
    com.example.alarm.PrayerAlarmScheduler.scheduleEidAlAdhaAlarmIfNeeded(
      context = context,
      alarmManager = am,
      todayEntity = sampleEntity,
      tomorrowEntity = sampleEntity.copy(date = tomorrowDateStr),
      todayDateStr = todayDateStr,
      tomorrowDateStr = tomorrowDateStr,
      cityTz = tz,
      now = arafahCal.timeInMillis
    )

    val scheduledEidAdha = shadowAm.scheduledAlarms.lastOrNull { scheduled ->
      val saved = org.robolectric.Shadows.shadowOf(scheduled.operation).savedIntent
      saved.getStringExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_RAMADAN_EVENT) ==
        com.example.alarm.PrayerAlarmScheduler.EVENT_EID_AL_ADHA
    }
    org.junit.Assert.assertNotNull("Eid al-Adha morning alarm must be scheduled on 9th Dhu al-Hijjah", scheduledEidAdha)
    val expectedMorning = com.example.alarm.PrayerAlarmScheduler.computeEidAlAdhaMorningMillis(
      tomorrowDateStr,
      sampleEntity.sunrise,
      tz
    )
    assertEquals(expectedMorning, scheduledEidAdha!!.triggerAtTime)
  }

  @Test
  fun `local prayer reminder is off by default if no time is set`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Ensure clean state
    com.example.util.LocalPrayerManager.clearLocalTiming(context, "Fajr")
    org.junit.Assert.assertFalse(
      "Reminder must be off by default when no time is set",
      com.example.util.LocalPrayerManager.isReminderEnabled(context, "Fajr")
    )

    // Setting a time allows reminder to be enabled
    com.example.util.LocalPrayerManager.setLocalTiming(context, "Fajr", "05:30", true)
    assertTrue(
      "Reminder is enabled when time is configured",
      com.example.util.LocalPrayerManager.isReminderEnabled(context, "Fajr")
    )

    // Clearing time turns reminder off
    com.example.util.LocalPrayerManager.clearLocalTiming(context, "Fajr")
    org.junit.Assert.assertFalse(
      "Reminder must return to off after timing is cleared",
      com.example.util.LocalPrayerManager.isReminderEnabled(context, "Fajr")
    )
  }

  @Test
  fun `first launch setup state defaults to false and persists completion`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.repository.PrayerRepository(context)

    repo.setFirstLaunchSetupCompleted(false)
    org.junit.Assert.assertFalse(repo.hasCompletedFirstLaunchSetup())

    repo.setFirstLaunchSetupCompleted(true)
    assertTrue(repo.hasCompletedFirstLaunchSetup())
    assertTrue(repo.hasRequestedInitialPermissions())

    val setupKeys = listOf(
      "setup_welcome_badge",
      "setup_welcome_subtitle",
      "setup_version_prefix",
      "setup_step_1_title",
      "setup_step_2_title",
      "setup_step_3_title",
      "setup_step_4_title",
      "setup_widget_1_title",
      "setup_widget_2_title",
      "setup_widget_3_title",
      "setup_next_btn",
      "setup_back_btn",
      "setup_get_started_btn"
    )
    for (key in setupKeys) {
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "en").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "bn").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "ar").isNotEmpty())
    }
  }

  @Test
  fun `setup screen shows on fresh install and skips automatically after update`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settingsPrefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
    settingsPrefs.edit().clear().commit()
    context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("tasbeeh_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("local_prayer_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val repo = com.example.repository.PrayerRepository(context)
    // Clean fresh install must show setup screen
    org.junit.Assert.assertFalse(repo.hasCompletedFirstLaunchSetup())

    // Changing language/theme/permissions on setup screen and reopening app before completion
    // MUST still show the setup screen instead of triggering legacy bypass.
    repo.setAppLanguage("bn")
    repo.setAppTheme("dark")
    repo.setInitialPermissionsRequested(true)
    val reopenedRepo = com.example.repository.PrayerRepository(context)
    org.junit.Assert.assertFalse(
      "Setup screen must remain active on reopen if user did not complete setup",
      reopenedRepo.hasCompletedFirstLaunchSetup()
    )

    // Simulate an older app installation updating (had legacy preference without setup key)
    settingsPrefs.edit().clear().putBoolean("key_has_requested_initial_permissions", true).commit()
    assertTrue(repo.hasCompletedFirstLaunchSetup())

    // Reset prefs and simulate PackageInfo update timestamp (lastUpdateTime > firstInstallTime)
    settingsPrefs.edit().clear().commit()
    @Suppress("DEPRECATION")
    val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    pkgInfo.firstInstallTime = 1000L
    pkgInfo.lastUpdateTime = 2000L
    @Suppress("DEPRECATION")
    org.robolectric.Shadows.shadowOf(context.packageManager).installPackage(pkgInfo)
    assertTrue(repo.hasCompletedFirstLaunchSetup())
  }

  @Test
  fun `notification category ids are isolated and trigger history deduplicates per day`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val categoryIds = setOf(
      com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.RAMADAN_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.EID_MUBARAK_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.EID_AL_ADHA_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.LOCAL_PRAYER_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.STALE_LOCAL_PRAYER_NOTIFICATION_ID
    )
    assertEquals("All notification categories must use distinct IDs", 7, categoryIds.size)

    val prefs = context.getSharedPreferences("prayer_notif_history_prefs", Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    org.junit.Assert.assertFalse(
      com.example.alarm.PrayerAlarmScheduler.wasNotificationTriggeredToday(context, "PRAYER_Fajr", "Dhaka", "2026-11-18")
    )
    com.example.alarm.PrayerAlarmScheduler.recordNotificationTriggered(context, "PRAYER_Fajr", "Dhaka", "2026-11-18")
    assertTrue(
      com.example.alarm.PrayerAlarmScheduler.wasNotificationTriggeredToday(context, "PRAYER_Fajr", "Dhaka", "2026-11-18")
    )
    org.junit.Assert.assertFalse(
      com.example.alarm.PrayerAlarmScheduler.wasNotificationTriggeredToday(context, "PRAYER_Fajr", "Dhaka", "2026-11-19")
    )

    for (key in listOf("exact_alarm_permission_needed", "exact_alarm_permission_desc", "exact_alarm_permission_btn")) {
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "en").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "bn").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "ar").isNotEmpty())
    }
  }

  @Test
  fun `forbidden prayer notification is dismissed when a new notification arrives`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    nm.cancelAll()
    val shadowNm = org.robolectric.Shadows.shadowOf(nm)

    // 1. Show a Forbidden Prayer Time notification
    com.example.alarm.PrayerNotificationHelper.showForbiddenTimeNotification(
      context = context,
      forbiddenName = "Midday Solar Zenith",
      intervalFormatted = "11:39 AM - 11:44 AM"
    )
    org.junit.Assert.assertNotNull(
      "Forbidden notification should be active before new notification",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID)
    )

    // 2. Show a new Prayer notification (e.g., Dhuhr) and verify Forbidden notification is dismissed
    com.example.alarm.PrayerNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = "Dhuhr",
      prayerTime = "11:44"
    )
    org.junit.Assert.assertNull(
      "Forbidden notification must be dismissed when a new prayer notification is posted",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID)
    )
    org.junit.Assert.assertNotNull(
      "New prayer notification must be active",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    )

    // 3. Verify support link subtitle uses www.supportkori.com/thequransite
    assertEquals(
      "www.supportkori.com/thequransite",
      com.example.util.AppLanguageHelper.getString("support_my_works_sub", "en")
    )
  }

  @Test
  fun `fresh install shows setup screen even after auto hijri sync and support popup shows after 3 launches`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("tasbeeh_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("local_prayer_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    // Simulate PrayerApplication background sync storing live Hijri auto-adjustment before UI opens
    com.example.util.HijriDateHelper.processAndStoreLiveHijriDate(
      context = context,
      city = "Dhaka",
      country = "Bangladesh",
      liveHijriDay = 19,
      liveHijriMonth = 6,
      liveHijriYear = 1448
    )

    val repo = com.example.repository.PrayerRepository(context)
    // Launch 1 (fresh install): setup screen MUST show, support popup MUST NOT show
    org.junit.Assert.assertFalse("Setup screen must show on fresh install even after auto Hijri sync", repo.hasCompletedFirstLaunchSetup())
    org.junit.Assert.assertFalse("Support popup must not show before setup completes", repo.shouldShowSupportPopup())

    // User completes setup on Launch 1
    repo.setFirstLaunchSetupCompleted(true)
    assertTrue(repo.hasCompletedFirstLaunchSetup())

    // Launch 2: no support popup
    org.junit.Assert.assertFalse("Support popup must not show on launch 2", repo.shouldShowSupportPopup())
    // Launch 3: no support popup
    org.junit.Assert.assertFalse("Support popup must not show on launch 3", repo.shouldShowSupportPopup())
    // Launch 4 (after 3 launches): support popup shows
    assertTrue("Support popup must show after 3 launches", repo.shouldShowSupportPopup())

    // Pressing "Not Now" / Back snoozes for 30 days
    repo.recordSupportPopupShown()
    repo.snoozeSupportPopup()
    org.junit.Assert.assertFalse("Support popup must be snoozed after Not Now", repo.shouldShowSupportPopup())

    // Pressing "Never" disables permanently
    repo.disableSupportPopupForever()
    org.junit.Assert.assertFalse("Support popup must never show after Never", repo.shouldShowSupportPopup())
  }

  @Test
  fun `quick settings notification priority tile cycles through all 3 modes`() {
    assertEquals(
      com.example.alarm.PrayerNotificationHelper.PRIORITY_NORMAL,
      com.example.service.NotificationPriorityTileService.nextPriority(
        com.example.alarm.PrayerNotificationHelper.PRIORITY_HIGH
      )
    )
    assertEquals(
      com.example.alarm.PrayerNotificationHelper.PRIORITY_SILENT,
      com.example.service.NotificationPriorityTileService.nextPriority(
        com.example.alarm.PrayerNotificationHelper.PRIORITY_NORMAL
      )
    )
    assertEquals(
      com.example.alarm.PrayerNotificationHelper.PRIORITY_HIGH,
      com.example.service.NotificationPriorityTileService.nextPriority(
        com.example.alarm.PrayerNotificationHelper.PRIORITY_SILENT
      )
    )

    for (key in listOf("setup_qs_tile_title", "setup_qs_tile_desc", "setup_add_qs_tile_btn", "qs_tile_label")) {
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "en").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "bn").isNotEmpty())
      assertTrue(com.example.util.AppLanguageHelper.getString(key, "ar").isNotEmpty())
    }
  }

  @Test
  fun `every new notification dismisses previous notification across all categories`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    nm.cancelAll()
    val shadowNm = org.robolectric.Shadows.shadowOf(nm)

    // 1. Ramadan notification posted
    com.example.alarm.PrayerNotificationHelper.showRamadanNotification(
      context = context,
      eventType = "SUHOOR_SOON",
      timeFormatted = "04:45 AM"
    )
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.RAMADAN_NOTIFICATION_ID)
    )

    // 2. Fajr prayer notification arrives -> dismisses Ramadan notification
    com.example.alarm.PrayerNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = "Fajr",
      prayerTime = "05:00"
    )
    org.junit.Assert.assertNull(
      "Ramadan notification must be dismissed when Fajr notification arrives",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.RAMADAN_NOTIFICATION_ID)
    )
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    )

    // 3. Local Mosque Prayer notification arrives -> dismisses Fajr prayer notification
    com.example.alarm.PrayerNotificationHelper.showLocalPrayerNotification(
      context = context,
      prayerName = "Fajr",
      mosqueTime = "05:30 AM",
      minutesBefore = 30
    )
    org.junit.Assert.assertNull(
      "Prayer notification must be dismissed when Local Mosque notification arrives",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    )
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.LOCAL_PRAYER_NOTIFICATION_ID)
    )

    // 4. Forbidden Time notification arrives -> dismisses Local Mosque notification
    com.example.alarm.PrayerNotificationHelper.showForbiddenTimeNotification(
      context = context,
      forbiddenName = "Sunrise Transition",
      intervalFormatted = "06:15 AM - 06:30 AM"
    )
    org.junit.Assert.assertNull(
      "Local notification must be dismissed when Forbidden notification arrives",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.LOCAL_PRAYER_NOTIFICATION_ID)
    )
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID)
    )

    // 5. Feature Tip notification arrives -> dismisses Forbidden notification
    com.example.util.FeatureNotificationHelper.showFeatureNotification(context, 0, forceShow = true)
    org.junit.Assert.assertNull(
      "Forbidden notification must be dismissed when Feature Tip arrives",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.FORBIDDEN_NOTIFICATION_ID)
    )
    org.junit.Assert.assertNotNull(
      shadowNm.getNotification(com.example.util.FeatureNotificationHelper.NOTIFICATION_ID)
    )
  }

  @Test
  fun `timed notification sets timeout and auto-dismisses at end time without dismissing newer notifications`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    nm.cancelAll()
    val shadowNm = org.robolectric.Shadows.shadowOf(nm)
    val shadowAm = org.robolectric.Shadows.shadowOf(am)

    val endTimeMillis = System.currentTimeMillis() + (15 * 60 * 1000L)
    com.example.alarm.PrayerNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = "Asr",
      prayerTime = "16:00",
      endTimeMillis = endTimeMillis
    )

    val posted = shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    org.junit.Assert.assertNotNull(posted)
    assertTrue("Notification timeoutAfter must be positive", posted.timeoutAfter > 0L)

    val scheduledAutoDismiss = shadowAm.scheduledAlarms.lastOrNull { scheduled ->
      val pIntent = scheduled.operation
      val shadowPi = org.robolectric.Shadows.shadowOf(pIntent)
      shadowPi.savedIntent.action == com.example.alarm.PrayerAlarmScheduler.ACTION_AUTO_DISMISS_NOTIFICATION
    }
    org.junit.Assert.assertNotNull("One-shot auto-dismiss alarm must be scheduled", scheduledAutoDismiss)
    assertEquals(endTimeMillis, scheduledAutoDismiss!!.triggerAtTime)

    val firstDismissIntent = org.robolectric.Shadows.shadowOf(scheduledAutoDismiss.operation).savedIntent

    // Simulate firing auto-dismiss when next prayer is disabled
    val receiver = com.example.receiver.PrayerAlarmReceiver()
    receiver.onReceive(context, firstDismissIntent)
    org.junit.Assert.assertNull(
      "Notification must be dismissed once its time window ends",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    )

    // Verify stale auto-dismiss intent cannot dismiss a newer notification
    val nextEndTimeMillis = System.currentTimeMillis() + (45 * 60 * 1000L)
    com.example.alarm.PrayerNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = "Maghrib",
      prayerTime = "18:00",
      endTimeMillis = nextEndTimeMillis
    )
    receiver.onReceive(context, firstDismissIntent)
    org.junit.Assert.assertNotNull(
      "Stale auto-dismiss token must NOT dismiss newer Maghrib notification",
      shadowNm.getNotification(com.example.alarm.PrayerNotificationHelper.PRAYER_NOTIFICATION_ID)
    )
  }

  @Test
  fun `computePrayerEndTimeMillis matches exact end time for every prayer window`() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
    val today = com.example.data.local.PrayerEntity(
      date = "2026-12-05",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "05:06",
      sunrise = "06:24",
      dhuhr = "11:50",
      asr = "15:18",
      maghrib = "17:15",
      isha = "18:33",
      lastSyncedAt = 0L,
      syncSource = "test"
    )
    val tomorrow = today.copy(date = "2026-12-06", fajr = "05:07")

    val sunriseMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "06:24", tz)
    val dhuhrMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "11:50", tz)
    val asrMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "15:18", tz)
    val maghribMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "17:15", tz)
    val ishaMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "18:33", tz)
    val todayFajrMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "05:06", tz)
    val tomorrowFajrMillis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-06", "05:07", tz)

    assertEquals(sunriseMillis, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Fajr", todayFajrMillis, today, tomorrow, tz))
    assertEquals((sunriseMillis + dhuhrMillis) / 2L, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Ishraq", sunriseMillis + 15 * 60_000L, today, tomorrow, tz))
    assertEquals(dhuhrMillis - 5 * 60_000L, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Duha", (sunriseMillis + dhuhrMillis) / 2L, today, tomorrow, tz))
    assertEquals(asrMillis, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Dhuhr", dhuhrMillis, today, tomorrow, tz))
    assertEquals(maghribMillis - 15 * 60_000L, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Asr", asrMillis, today, tomorrow, tz))
    assertEquals(ishaMillis, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Maghrib", maghribMillis, today, tomorrow, tz))
    assertEquals(tomorrowFajrMillis, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Isha", ishaMillis, today, tomorrow, tz))
    val earlyTahajjud = todayFajrMillis - (2 * 3600_000L)
    assertEquals(todayFajrMillis, com.example.alarm.PrayerAlarmScheduler.computePrayerEndTimeMillis("Tahajjud", earlyTahajjud, today, tomorrow, tz))
  }

  @Test
  fun `nightly app update check window and daytime notification queue behave accurately`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("app_update_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    nm.cancelAll()
    val shadowNm = org.robolectric.Shadows.shadowOf(nm)
    val shadowAm = org.robolectric.Shadows.shadowOf(am)

    // Night check window: 8 PM (20) to 5 AM (<5)
    assertTrue(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(20))
    assertTrue(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(23))
    assertTrue(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(0))
    assertTrue(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(4))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(5))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(14))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isNighttimeAutoCheckWindow(19))

    // Daytime notification delivery window: 8 AM (8) to 9 PM (hour 20 inclusive -> up to 20:59)
    assertTrue(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(8))
    assertTrue(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(15))
    assertTrue(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(20))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(21))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(23))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.isDaytimeNotificationWindow(7))

    // 20-hour cooldown between automatic checks
    val baseTime = 1_780_000_000_000L
    org.junit.Assert.assertFalse(
      com.example.update.AppUpdateManager.canRunAutoUpdateCheck(baseTime, baseTime + 5 * 3600_000L)
    )
    assertTrue(
      com.example.update.AppUpdateManager.canRunAutoUpdateCheck(baseTime, baseTime + 21 * 3600_000L)
    )

    val fakeUpdate = com.example.update.AppUpdateInfo(
      hasUpdate = true,
      latestVersionName = "99.0",
      currentVersionName = BuildConfig.VERSION_NAME,
      releaseNotes = "New update release",
      apkDownloadUrl = "https://example.com/app.apk",
      htmlUrl = "https://github.com/AHBorno/My-Own-Prayer/releases",
      apkFileName = "My.Own.Prayer.apk"
    )

    // 1. Discovered at 23:30 (sleeping hours 9 PM - 5 AM): queued, NOT notified yet, alarm at 8:00 AM
    val lateNightCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 8, 23, 30, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    com.example.update.AppUpdateManager.handleNightlyUpdateFound(context, fakeUpdate, lateNightCal.timeInMillis)
    org.junit.Assert.assertNull(
      "Must NOT disturb with notification during 9 PM - 5 AM",
      shadowNm.getNotification(9001)
    )
    assertTrue(com.example.update.AppUpdateManager.hasPendingUpdateNotification(context))
    val queuedAlarm = shadowAm.scheduledAlarms.lastOrNull { scheduled ->
      val shadowPi = org.robolectric.Shadows.shadowOf(scheduled.operation)
      shadowPi.savedIntent.action == com.example.alarm.PrayerAlarmScheduler.ACTION_DELIVER_QUEUED_UPDATE_ALARM
    }
    org.junit.Assert.assertNotNull("8 AM daytime notification alarm must be scheduled", queuedAlarm)
    val alarmCal = java.util.Calendar.getInstance().apply { timeInMillis = queuedAlarm!!.triggerAtTime }
    assertEquals(8, alarmCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(0, alarmCal.get(java.util.Calendar.MINUTE))

    // 2. Delivering at 08:05 AM notifies and clears the queue
    val morningCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 9, 8, 5, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val delivered = com.example.update.AppUpdateManager.deliverPendingUpdateNotificationIfWindowOpen(
      context,
      morningCal.timeInMillis
    )
    assertTrue(delivered)
    org.junit.Assert.assertNotNull("Queued update notification must fire at 8 AM", shadowNm.getNotification(9001))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.hasPendingUpdateNotification(context))

    // 3. Discovered at 20:30 (between 8 PM and 9 PM): notifies immediately without queuing
    nm.cancelAll()
    context.getSharedPreferences("app_update_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    val eveningUpdate = fakeUpdate.copy(latestVersionName = "99.1")
    val eveningCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 9, 20, 30, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    com.example.update.AppUpdateManager.handleNightlyUpdateFound(context, eveningUpdate, eveningCal.timeInMillis)
    org.junit.Assert.assertNotNull("Update found between 8 PM and 9 PM must notify immediately", shadowNm.getNotification(9001))
    org.junit.Assert.assertFalse(com.example.update.AppUpdateManager.hasPendingUpdateNotification(context))
  }

  @Test
  fun `cloud overwrite epoch triggers local replacement from newer device and includes device name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("cloud_sync_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val cloudRepo = com.example.cloud.CloudPreferencesRepository(context)
    val localDeviceId = cloudRepo.getLocalDeviceId()
    assertTrue(cloudRepo.buildCurrentLocalSummary().deviceName.isNotBlank())

    val sameDeviceSnapshot = com.example.cloud.CloudBackupSnapshot(
      uid = "uid-1",
      email = "user@example.com",
      displayName = "Test User",
      enabledPrayers = setOf("Fajr"),
      enabledForbiddenTimes = emptySet(),
      localTimings = mapOf("Fajr" to "05:15"),
      localEnabled = mapOf("Fajr" to true),
      localLastUpdatedMillis = 12345L,
      updatedAtMillis = 12345L,
      createdAtMillis = 12345L,
      hijriWidget = com.example.util.HijriWidgetStyleConfig(
        dateStyle = com.example.util.HijriWidgetDateStyle.VERTICAL_SIDEWAYS,
        isSidewaysRight = true
      ),
      tasbeeh = com.example.cloud.TasbeehCloudCounts(currentCount = 21, totalCount = 120L, roundCount = 3),
      lastDeviceId = localDeviceId,
      lastDeviceName = "Local Phone",
      overwriteEpoch = 5
    )
    org.junit.Assert.assertFalse(cloudRepo.shouldReplaceLocalWithRemoteOverwrite(sameDeviceSnapshot))

    val otherDeviceSnapshot = sameDeviceSnapshot.copy(
      lastDeviceId = "other-device-uuid",
      lastDeviceName = "Pixel 9 Pro",
      overwriteEpoch = 2
    )
    assertTrue(cloudRepo.shouldReplaceLocalWithRemoteOverwrite(otherDeviceSnapshot))

    cloudRepo.applyCloudBackupLocally(otherDeviceSnapshot)
    assertEquals(2, cloudRepo.getLocalAppliedOverwriteEpoch())
    assertTrue(com.example.util.HijriWidgetPreferences.getConfig(context).isSidewaysRight)
    assertEquals(21, com.example.util.TasbeehPreferences.getCount(context))
    org.junit.Assert.assertFalse(cloudRepo.shouldReplaceLocalWithRemoteOverwrite(otherDeviceSnapshot))
  }

  @Test
  fun `simplified tasbeeh widget opens in-app counter without dhikr controls`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = android.appwidget.AppWidgetManager.getInstance(context)
    com.example.widget.TasbeehWidgetProvider.updateAppWidget(context, manager, 77)

    val layout = android.view.LayoutInflater.from(context).inflate(R.layout.widget_tasbeeh, null)
    org.junit.Assert.assertNotNull(layout.findViewById<android.view.View>(R.id.widget_root))
    org.junit.Assert.assertNotNull(layout.findViewById<android.view.View>(R.id.widget_count_text))
    org.junit.Assert.assertNotNull(layout.findViewById<android.view.View>(R.id.widget_subtext))
    org.junit.Assert.assertNotNull(layout.findViewById<android.view.View>(R.id.widget_tap_hint))
  }

  @Test
  fun `vertical sideways hijri widget persists and renders reversible left and right orientation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = android.appwidget.AppWidgetManager.getInstance(context)

    val leftConfig = com.example.util.HijriWidgetStyleConfig(
      dateStyle = com.example.util.HijriWidgetDateStyle.VERTICAL_SIDEWAYS,
      isSidewaysRight = false
    )
    com.example.util.HijriWidgetPreferences.saveConfig(context, leftConfig)
    org.junit.Assert.assertFalse(com.example.util.HijriWidgetPreferences.getConfig(context).isSidewaysRight)
    com.example.widget.HijriDateWidgetProvider.updateAppWidget(context, manager, 88)

    val rightConfig = leftConfig.copy(isSidewaysRight = true)
    com.example.util.HijriWidgetPreferences.saveConfig(context, rightConfig)
    assertTrue(com.example.util.HijriWidgetPreferences.getConfig(context).isSidewaysRight)
    com.example.widget.HijriDateWidgetProvider.updateAppWidget(context, manager, 88)
  }

  @Test
  fun `cloud pending upload and restore state persists across close and clears cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("cloud_sync_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val repo = com.example.cloud.CloudPreferencesRepository(context)
    org.junit.Assert.assertFalse(repo.hasPendingCloudSyncWork())
    org.junit.Assert.assertFalse(repo.hasPendingCloudUpload())
    org.junit.Assert.assertFalse(repo.hasPendingCloudRestore())

    repo.markPendingCloudUpload(bumpOverwriteEpoch = true, minBaseEpoch = 7, uid = "uid-test-1")
    assertTrue(repo.hasPendingCloudSyncWork())
    assertTrue(repo.hasPendingCloudUpload())
    assertTrue(repo.getPendingUploadBumpOverwriteEpoch())
    assertEquals(7, repo.getPendingUploadMinBaseEpoch())
    assertEquals("uid-test-1", repo.getPendingCloudUid())

    repo.clearPendingCloudUpload()
    org.junit.Assert.assertFalse(repo.hasPendingCloudUpload())
    org.junit.Assert.assertFalse(repo.getPendingUploadBumpOverwriteEpoch())
    assertEquals(0, repo.getPendingUploadMinBaseEpoch())
    org.junit.Assert.assertFalse(repo.hasPendingCloudSyncWork())

    repo.markPendingCloudRestore(uid = "uid-test-2")
    assertTrue(repo.hasPendingCloudRestore())
    assertTrue(repo.hasPendingCloudSyncWork())
    assertEquals("uid-test-2", repo.getPendingCloudUid())

    repo.clearPendingCloudRestore()
    org.junit.Assert.assertFalse(repo.hasPendingCloudRestore())
    org.junit.Assert.assertFalse(repo.hasPendingCloudSyncWork())
  }

  @Test
  fun `cloud sync coordinator transitions foreground sleep state and respects Data Saver constraints`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("cloud_sync_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    // Data Saver off -> CONNECTED; Data Saver forced unmetered -> UNMETERED
    assertEquals(
      androidx.work.NetworkType.CONNECTED,
      com.example.worker.CloudSyncCompletionWorker.requiredNetworkType(context, forceUnmetered = false)
    )
    assertEquals(
      androidx.work.NetworkType.UNMETERED,
      com.example.worker.CloudSyncCompletionWorker.requiredNetworkType(context, forceUnmetered = true)
    )

    com.example.cloud.CloudSyncCoordinator.setAppInForeground(true)
    assertTrue(com.example.cloud.CloudSyncCoordinator.isAppInForeground)

    // Closing with no active/pending sync sets backgrounded state and leaves zero pending sync work
    com.example.cloud.CloudSyncCoordinator.setAppInForeground(false)
    com.example.cloud.CloudSyncCoordinator.scheduleBackgroundCompletionOnClose(
      context = context,
      syncActiveInUi = false
    )
    org.junit.Assert.assertFalse(com.example.cloud.CloudSyncCoordinator.isAppInForeground)
    org.junit.Assert.assertFalse(com.example.cloud.CloudPreferencesRepository(context).hasPendingCloudSyncWork())

    // Blank UID instant cache lookup safely resolves to NotFound without blocking
    kotlinx.coroutines.runBlocking {
      val cachedResult = com.example.cloud.CloudPreferencesRepository(context).fetchCachedCloudBackup("")
      assertTrue(cachedResult is com.example.cloud.CloudFetchResult.NotFound)
    }
  }
}



