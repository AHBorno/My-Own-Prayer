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
      com.example.alarm.PrayerNotificationHelper.LOCAL_PRAYER_NOTIFICATION_ID,
      com.example.alarm.PrayerNotificationHelper.STALE_LOCAL_PRAYER_NOTIFICATION_ID
    )
    assertEquals("All notification categories must use distinct IDs", 6, categoryIds.size)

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
}

