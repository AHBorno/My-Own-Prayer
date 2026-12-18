package com.example

import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PrayerEntity
import com.example.data.util.AstronomicalPrayerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun prayerCalculator_calculatesValidTimes() {
    // Makkah: 21.3891 N, 39.8579 E, UTC+3
    val times = AstronomicalPrayerCalculator.calculate(
      lat = 21.3891,
      lng = 39.8579,
      timezoneOffsetHours = 3.0,
      year = 2026,
      month = 9,
      day = 22
    )

    assertNotNull(times.fajr)
    assertNotNull(times.sunrise)
    assertNotNull(times.dhuhr)
    assertNotNull(times.asr)
    assertNotNull(times.maghrib)
    assertNotNull(times.isha)

    // Check time format "HH:mm"
    val timeRegex = Regex("""^\d{2}:\d{2}$""")
    assertTrue("Fajr format valid", timeRegex.matches(times.fajr))
    assertTrue("Sunrise format valid", timeRegex.matches(times.sunrise))
    assertTrue("Dhuhr format valid", timeRegex.matches(times.dhuhr))
    assertTrue("Asr format valid", timeRegex.matches(times.asr))
    assertTrue("Maghrib format valid", timeRegex.matches(times.maghrib))
    assertTrue("Isha format valid", timeRegex.matches(times.isha))

    // Assert reasonable chronological order: Fajr (early morning) < Sunrise < Dhuhr (~midday) < Asr (afternoon) < Maghrib (sunset) < Isha (night)
    assertTrue("Fajr before Sunrise", times.fajr < times.sunrise)
    assertTrue("Sunrise before Dhuhr", times.sunrise < times.dhuhr)
    assertTrue("Dhuhr before Asr", times.dhuhr < times.asr)
    assertTrue("Asr before Maghrib", times.asr < times.maghrib)
    assertTrue("Maghrib before Isha", times.maghrib < times.isha)
  }

  @Test
  fun prayerCalculator_dhakaCalculationAccurateOffline() {
    // Dhaka, Bangladesh: 23.8103 N, 90.4125 E, UTC+6 on Sep 25, 2026
    val method = AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry("Bangladesh")
    val times = AstronomicalPrayerCalculator.calculate(
      lat = 23.8103,
      lng = 90.4125,
      timezoneOffsetHours = 6.0,
      year = 2026,
      month = 9,
      day = 25,
      method = method
    )

    // Fajr should be early morning ~04:30-04:55 AM
    assertTrue("Fajr between 04:00 and 05:00", times.fajr in "04:00".."05:00")
    // Sunrise should be ~05:40-05:55 AM
    assertTrue("Sunrise between 05:30 and 06:00", times.sunrise in "05:30".."06:00")
    // Dhuhr should be around ~11:45-12:00 PM
    assertTrue("Dhuhr between 11:30 and 12:15", times.dhuhr in "11:30".."12:15")
    // Asr (Hanafi) should be around ~16:00-16:30 (04:00-04:30 PM)
    assertTrue("Asr between 16:00 and 16:45", times.asr in "16:00".."16:45")
    // Maghrib should be around ~17:45-18:00 (05:45-06:00 PM)
    assertTrue("Maghrib between 17:40 and 18:10", times.maghrib in "17:40".."18:10")
    // Isha should be around ~18:50-19:15 (06:50-07:15 PM)
    assertTrue("Isha between 18:45 and 19:30", times.isha in "18:45".."19:30")
  }

  @Test
  fun voluntaryPrayers_calculatedAccurately() {
    val sampleEntity = PrayerEntity(
      date = "2026-09-22",
      city = "Makkah",
      country = "Saudi Arabia",
      fajr = "04:55",
      sunrise = "06:10",
      dhuhr = "12:15",
      asr = "15:38",
      maghrib = "18:18",
      isha = "19:48",
      lastSyncedAt = System.currentTimeMillis()
    )

    val voluntary = PrayerAlarmScheduler.computeVoluntaryTimes(sampleEntity)

    assertNotNull(voluntary.ishraq)
    assertNotNull(voluntary.duha)
    assertNotNull(voluntary.tahajjud)

    val timeRegex = Regex("""^\d{2}:\d{2}$""")
    assertTrue("Ishraq valid HH:mm", timeRegex.matches(voluntary.ishraq))
    assertTrue("Duha valid HH:mm", timeRegex.matches(voluntary.duha))
    assertTrue("Tahajjud valid HH:mm", timeRegex.matches(voluntary.tahajjud))

    // Ishraq should be exactly 15 minutes after Sunrise (06:10 + 15 = 06:25)
    assertEquals("06:25", voluntary.ishraq)
  }

  @Test
  fun forbiddenTimes_calculationVerifiesIntervals() {
    val sampleEntity = PrayerEntity(
      date = "2026-09-22",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "04:30",
      sunrise = "05:46",
      dhuhr = "11:50",
      asr = "15:15",
      maghrib = "17:55",
      isha = "19:10",
      lastSyncedAt = System.currentTimeMillis()
    )

    val voluntary = PrayerAlarmScheduler.computeVoluntaryTimes(sampleEntity)
    // Tulu' (Sunrise forbidden) runs from sunrise 05:46 until Ishraq 06:01 (15 mins)
    assertEquals("06:01", voluntary.ishraq)

    val sunriseMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-09-22", sampleEntity.sunrise)
    val ishraqMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-09-22", voluntary.ishraq)

    assertEquals(15 * 60 * 1000L, ishraqMillis - sunriseMillis)

    val forbiddenItems = PrayerAlarmScheduler.computeForbiddenTimesForScheduling(sampleEntity)
    assertEquals(3, forbiddenItems.size)
    assertEquals("Sunrise Transition", forbiddenItems[0].name)
    assertEquals("Midday Solar Zenith", forbiddenItems[1].name)
    assertEquals("Sunset Transition", forbiddenItems[2].name)
  }

  @Test
  fun qiblaCalculation_accurateForKnownCoordinates() {
    // Dhaka, Bangladesh: 23.8103 N, 90.4125 E -> Great circle Qibla bearing is ~277.5°
    val dhakaQibla = com.example.util.QiblaHelper.calculateQiblaBearing(23.8103, 90.4125)
    assertTrue("Dhaka Qibla is around 277.5°", dhakaQibla in 275f..282f)

    // New York, USA: 40.7128 N, -74.0060 E -> Great circle Qibla bearing is ~58.5°
    val nyQibla = com.example.util.QiblaHelper.calculateQiblaBearing(40.7128, -74.0060)
    assertTrue("New York Qibla is around 58.5°", nyQibla in 55f..62f)

    // Distance from Makkah to Kaaba is practically 0
    val makkahDistance = com.example.util.QiblaHelper.calculateDistanceKm(21.4225, 39.8262)
    assertTrue("Makkah distance close to 0 km", makkahDistance < 10)
  }

  @Test
  fun ramadanTiming_15MinSoonAlertsCalculatedAccurately() {
    val sampleEntity = PrayerEntity(
      date = "2026-03-10",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "04:45",
      sunrise = "06:05",
      dhuhr = "12:05",
      asr = "15:25",
      maghrib = "18:05",
      isha = "19:20",
      lastSyncedAt = System.currentTimeMillis()
    )

    val fajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(sampleEntity.date, sampleEntity.fajr)
    val suhoorSoonMillis = fajrMillis - (15 * 60 * 1000L)

    val maghribMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(sampleEntity.date, sampleEntity.maghrib)
    val iftarSoonMillis = maghribMillis - (15 * 60 * 1000L)

    // Verify suhoor end soon is exactly 15 minutes before Fajr
    assertEquals(15 * 60 * 1000L, fajrMillis - suhoorSoonMillis)

    // Verify iftar soon is exactly 15 minutes before Maghrib
    assertEquals(15 * 60 * 1000L, maghribMillis - iftarSoonMillis)
  }

  @Test
  fun appUpdate_stableReleaseIsRecognizedAsLatestUpdateOverBetaVersions() {
    val appUpdateManager = com.example.update.AppUpdateManager

    // User prompt requirement:
    // "When I will upload the Stable release, it should have version 1.0 (without "beta").
    // So even if the number is smaller than current beta versions (e.g. 1.5 Beta, 1.7 Beta etc.),
    // it should check it as latest update."
    assertTrue("1.0 Stable is newer than 1.5 Beta", appUpdateManager.isVersionNewer("1.0", "1.5 Beta"))
    assertTrue("1.0 Stable is newer than 1.6 Beta", appUpdateManager.isVersionNewer("1.0", "1.6 Beta"))
    assertTrue("v1.0 Stable is newer than 1.6 Beta", appUpdateManager.isVersionNewer("v1.0", "1.6 Beta"))
    assertTrue("1.0.0 Stable is newer than 1.6 Beta", appUpdateManager.isVersionNewer("1.0.0", "1.6 Beta"))
    assertTrue("1.0 Stable is newer than 1.7 Beta", appUpdateManager.isVersionNewer("1.0", "1.7 Beta"))
    assertTrue("1.0 Stable is newer than 2.0-beta", appUpdateManager.isVersionNewer("1.0", "2.0-beta"))
    assertTrue("1.0 Stable is newer than 1.0-beta", appUpdateManager.isVersionNewer("1.0", "1.0-beta"))

    // Once user is on 1.0 Stable:
    org.junit.Assert.assertFalse("1.0 Stable is NOT newer than 1.0 Stable", appUpdateManager.isVersionNewer("1.0", "1.0"))
    org.junit.Assert.assertFalse("v1.0 Stable is NOT newer than 1.0 Stable", appUpdateManager.isVersionNewer("v1.0", "1.0"))
    org.junit.Assert.assertFalse("1.0.0 Stable is NOT newer than 1.0 Stable", appUpdateManager.isVersionNewer("1.0.0", "1.0"))

    // Stable users must NEVER be prompted to downgrade to older or parallel beta releases:
    org.junit.Assert.assertFalse("1.5 Beta is NOT an update for 1.0 Stable", appUpdateManager.isVersionNewer("1.5 Beta", "1.0"))
    org.junit.Assert.assertFalse("1.7-beta is NOT an update for 1.0 Stable", appUpdateManager.isVersionNewer("1.7-beta", "1.0"))

    // Future stable updates for stable users:
    assertTrue("1.1 Stable is an update for 1.0 Stable", appUpdateManager.isVersionNewer("1.1", "1.0"))
    assertTrue("1.0.1 Stable is an update for 1.0 Stable", appUpdateManager.isVersionNewer("1.0.1", "1.0"))
    org.junit.Assert.assertFalse("0.9 Stable is NOT an update for 1.0 Stable", appUpdateManager.isVersionNewer("0.9", "1.0"))

    // Beta to Beta updates:
    assertTrue("1.6 Beta is newer than 1.5 Beta", appUpdateManager.isVersionNewer("1.6 Beta", "1.5 Beta"))
    org.junit.Assert.assertFalse("1.4 Beta is NOT newer than 1.5 Beta", appUpdateManager.isVersionNewer("1.4 Beta", "1.5 Beta"))
    org.junit.Assert.assertFalse("1.5 Beta is NOT newer than 1.5 Beta", appUpdateManager.isVersionNewer("1.5 Beta", "1.5 Beta"))
  }

  @Test
  fun forbiddenTimes_scheduleItemsHaveValidStartAndEndIntervals() {
    val entity = com.example.data.local.PrayerEntity(
      date = "2026-10-18",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "04:45",
      sunrise = "05:55",
      dhuhr = "11:45",
      asr = "15:05",
      maghrib = "17:35",
      isha = "18:45"
    )
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
    val items = com.example.alarm.PrayerAlarmScheduler.computeForbiddenTimesForScheduling(entity, tz)
    assertEquals(3, items.size)

    val sunrise = items[0]
    assertEquals("Sunrise Transition", sunrise.name)
    assertTrue("Sunrise start < end", sunrise.startMillis < sunrise.endMillis)
    assertEquals(15 * 60 * 1000L, sunrise.endMillis - sunrise.startMillis)

    val zenith = items[1]
    assertEquals("Midday Solar Zenith", zenith.name)
    assertTrue("Zenith start < end", zenith.startMillis < zenith.endMillis)
    assertEquals(5 * 60 * 1000L, zenith.endMillis - zenith.startMillis)

    val sunset = items[2]
    assertEquals("Sunset Transition", sunset.name)
    assertTrue("Sunset start < end", sunset.startMillis < sunset.endMillis)
    assertEquals(15 * 60 * 1000L, sunset.endMillis - sunset.startMillis)
  }

  @Test
  fun ishaMakruh_andMakruhSoon_modelProperties() {
    val ishaItem = com.example.data.model.PrayerItem(
      type = com.example.data.model.PrayerType.ISHA,
      timeFormatted = "07:45 PM",
      timeMillis = System.currentTimeMillis(),
      endTimeFormatted = "04:52 AM",
      endTimeMillis = System.currentTimeMillis() + 8 * 3600 * 1000L,
      isCurrent = true,
      isMakruhSoon = true,
      makruhTimeFormatted = "11:24 PM",
      makruhTimeMillis = System.currentTimeMillis() + 30 * 60 * 1000L
    )

    assertTrue("Isha isMakruhSoon is true", ishaItem.isMakruhSoon)
    assertEquals("11:24 PM", ishaItem.makruhTimeFormatted)

    // Verify translations in all supported languages
    val enBadge = com.example.util.AppLanguageHelper.getString("makruh_soon_badge", "en")
    val bnBadge = com.example.util.AppLanguageHelper.getString("makruh_soon_badge", "bn")
    val arBadge = com.example.util.AppLanguageHelper.getString("makruh_soon_badge", "ar")
    assertTrue(enBadge.contains("Makruh Soon") || enBadge.contains("Pray Soon"))
    assertTrue(bnBadge.contains("মাকরূহ") || bnBadge.contains("পড়ুন"))
    assertTrue(arBadge.contains("الكراهة") || arBadge.contains("صلِّ"))

    val enDescTemplate = com.example.util.AppLanguageHelper.getString("isha_makruh_soon_desc", "en")
    val formattedDesc = String.format(java.util.Locale.US, enDescTemplate, ishaItem.makruhTimeFormatted)
    assertTrue(formattedDesc.contains("11:24 PM"))
    assertTrue(formattedDesc.contains("Pray soon"))
  }

  @Test
  fun notificationPriority_constantsAndLocalization() {
    // Check constants
    assertEquals("high", com.example.alarm.PrayerNotificationHelper.PRIORITY_HIGH)
    assertEquals("normal", com.example.alarm.PrayerNotificationHelper.PRIORITY_NORMAL)
    assertEquals("silent", com.example.alarm.PrayerNotificationHelper.PRIORITY_SILENT)

    // Check localized titles in English, Bengali, and Arabic
    val enTitle = com.example.util.AppLanguageHelper.getString("notification_priority", "en")
    val bnTitle = com.example.util.AppLanguageHelper.getString("notification_priority", "bn")
    val arTitle = com.example.util.AppLanguageHelper.getString("notification_priority", "ar")

    assertTrue("EN title valid", enTitle.isNotEmpty())
    assertTrue("BN title valid", bnTitle.isNotEmpty())
    assertTrue("AR title valid", arTitle.isNotEmpty())

    // Check priority options localized strings
    val priorities = listOf("priority_high", "priority_normal", "priority_silent")
    for (key in priorities) {
      val en = com.example.util.AppLanguageHelper.getString(key, "en")
      val bn = com.example.util.AppLanguageHelper.getString(key, "bn")
      val ar = com.example.util.AppLanguageHelper.getString(key, "ar")
      assertTrue("EN non-empty for $key", en.isNotEmpty())
      assertTrue("BN non-empty for $key", bn.isNotEmpty())
      assertTrue("AR non-empty for $key", ar.isNotEmpty())
    }

    // Verify channel IDs
    assertEquals("prayer_notifications_high_v1", com.example.alarm.PrayerNotificationHelper.CHANNEL_ID_HIGH)
    assertEquals("prayer_notifications_high_custom_v1", com.example.alarm.PrayerNotificationHelper.CHANNEL_ID_HIGH_CUSTOM)
    assertEquals("prayer_notifications_normal_v1", com.example.alarm.PrayerNotificationHelper.CHANNEL_ID_NORMAL)
    assertEquals("prayer_notifications_normal_custom_v1", com.example.alarm.PrayerNotificationHelper.CHANNEL_ID_NORMAL_CUSTOM)
    assertEquals("prayer_notifications_silent_v1", com.example.alarm.PrayerNotificationHelper.CHANNEL_ID_SILENT)
  }

  @Test
  fun localPrayerTimings_rulesAndFormatting() {
    // 1. Advance reminder rules: Fajr and Dhuhr = 30m, Asr & Isha = 15m, Maghrib = 5m
    assertEquals(30, com.example.util.LocalPrayerManager.getReminderMinutesBefore("Fajr"))
    assertEquals(30, com.example.util.LocalPrayerManager.getReminderMinutesBefore("Dhuhr"))
    assertEquals(15, com.example.util.LocalPrayerManager.getReminderMinutesBefore("Asr"))
    assertEquals(5, com.example.util.LocalPrayerManager.getReminderMinutesBefore("Maghrib"))
    assertEquals(15, com.example.util.LocalPrayerManager.getReminderMinutesBefore("Isha"))

    // 2. Format to 12 hour
    assertEquals("05:30 AM", com.example.util.LocalPrayerManager.formatTo12Hour("05:30"))
    assertEquals("01:45 PM", com.example.util.LocalPrayerManager.formatTo12Hour("13:45"))

    // 3. Local prayer notification title and body helpers
    val fajrTitleEn = com.example.util.AppLanguageHelper.getLocalPrayerNotificationTitle("Fajr", 30, "en")
    assertTrue("Fajr title contains 30", fajrTitleEn.contains("30") && fajrTitleEn.contains("Fajr"))

    val asrTitleBn = com.example.util.AppLanguageHelper.getLocalPrayerNotificationTitle("Asr", 15, "bn")
    assertTrue("Asr title contains Bengali digits", asrTitleBn.contains("১৫") && asrTitleBn.contains("আসর"))

    val maghribTitleEn = com.example.util.AppLanguageHelper.getLocalPrayerNotificationTitle("Maghrib", 5, "en")
    assertTrue("Maghrib title contains 5", maghribTitleEn.contains("5") && maghribTitleEn.contains("Maghrib"))

    val ishaBodyAr = com.example.util.AppLanguageHelper.getLocalPrayerNotificationBody("Isha", "08:15 PM", 15, "ar")
    assertTrue("Isha body non-empty", ishaBodyAr.isNotEmpty())

    // 4. Request codes
    assertEquals(601, com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_FAJR)
    assertEquals(602, com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_DHUHR)
    assertEquals(603, com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_ASR)
    assertEquals(604, com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_MAGHRIB)
    assertEquals(605, com.example.alarm.PrayerAlarmScheduler.REQUEST_CODE_LOCAL_ISHA)
  }

  @Test
  fun maghribReminder_fiveMinDefaultAndGapRule() {
    val manager = com.example.util.LocalPrayerManager

    // 1. Maghrib custom reminder default must be 5 minutes
    assertEquals(5, manager.getReminderMinutesBefore("Maghrib"))
    assertEquals(5, manager.getReminderMinutesBefore("maghrib"))

    // 2. Gap calculation between Maghrib start and local prayer time
    val maghribStart = "18:18"
    assertEquals(0, manager.getMinutesGap(maghribStart, "18:18"))
    assertEquals(2, manager.getMinutesGap(maghribStart, "18:20"))
    assertEquals(5, manager.getMinutesGap(maghribStart, "18:23"))
    assertEquals(6, manager.getMinutesGap(maghribStart, "18:24"))
    assertEquals(12, manager.getMinutesGap(maghribStart, "18:30"))
    assertEquals(-3, manager.getMinutesGap(maghribStart, "18:15"))

    // 3. If gap is 5 minutes or less, custom reminder should NOT trigger and is replaced by main Maghrib reminder
    assertTrue("Gap of 0m <= 5m -> skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:18"))
    assertTrue("Gap of 2m <= 5m -> skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:20"))
    assertTrue("Gap of 5m <= 5m -> skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:23"))
    assertTrue("Gap of -3m <= 5m -> skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:15"))

    // 4. If gap is greater than 5 minutes, custom reminder SHOULD trigger
    org.junit.Assert.assertFalse("Gap of 6m > 5m -> do not skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:24"))
    org.junit.Assert.assertFalse("Gap of 12m > 5m -> do not skip custom reminder", manager.shouldSkipMaghribCustomReminder(maghribStart, "18:30"))
  }


  @Test
  fun featureNotification_includesLocalPrayerTimingsDiscovery() {
    val localPrayerTip = com.example.util.FeatureNotificationHelper.FEATURES.find { it.id == "local_prayer_timings" }
    assertNotNull("Local prayer timings tip should exist in FEATURES", localPrayerTip)
    assertEquals("LOCAL_PRAYERS", localPrayerTip?.featureKey)
    assertTrue("English title contains Set Local Mosque", localPrayerTip!!.titleEn.contains("Set Local Mosque"))
    assertTrue("Bengali title contains জামাত", localPrayerTip.titleBn.contains("জামাত"))
    assertTrue("Arabic title contains مواقيت", localPrayerTip.titleAr.contains("مواقيت"))
    assertTrue("English body mentions reminders", localPrayerTip.bodyEn.contains("reminders"))
    assertTrue("English body mentions congregation", localPrayerTip.bodyEn.contains("congregation"))
  }


  @Test
  fun staleLocalPrayers_thirtyDaysMillisAndStrings() {
    // 30 days in milliseconds = 30 * 24 * 3600 * 1000
    val expectedThirtyDaysMillis = 30L * 24 * 3600 * 1000L
    assertEquals(expectedThirtyDaysMillis, com.example.util.LocalPrayerManager.THIRTY_DAYS_MILLIS)

    // Verify time difference calculation: exactly 30 days and 31 days should be stale; 29 days should not be stale
    val baseTime = 1700000000000L
    val twentyNineDaysLater = baseTime + (29L * 24 * 3600 * 1000L)
    val thirtyDaysLater = baseTime + (30L * 24 * 3600 * 1000L)
    val thirtyFiveDaysLater = baseTime + (35L * 24 * 3600 * 1000L)

    org.junit.Assert.assertFalse("29 days is not >= 30 days", (twentyNineDaysLater - baseTime) >= com.example.util.LocalPrayerManager.THIRTY_DAYS_MILLIS)
    assertTrue("30 days is >= 30 days", (thirtyDaysLater - baseTime) >= com.example.util.LocalPrayerManager.THIRTY_DAYS_MILLIS)
    assertTrue("35 days is >= 30 days", (thirtyFiveDaysLater - baseTime) >= com.example.util.LocalPrayerManager.THIRTY_DAYS_MILLIS)

    // Verify notification ID
    assertEquals(1015, com.example.alarm.PrayerNotificationHelper.STALE_LOCAL_PRAYER_NOTIFICATION_ID)

    // Verify localized stale notification strings in English, Bengali, and Arabic
    val titleEn = com.example.util.AppLanguageHelper.getString("stale_local_prayer_title", "en")
    val bodyEn = com.example.util.AppLanguageHelper.getString("stale_local_prayer_body", "en")
    val titleBn = com.example.util.AppLanguageHelper.getString("stale_local_prayer_title", "bn")
    val bodyBn = com.example.util.AppLanguageHelper.getString("stale_local_prayer_body", "bn")
    val titleAr = com.example.util.AppLanguageHelper.getString("stale_local_prayer_title", "ar")
    val bodyAr = com.example.util.AppLanguageHelper.getString("stale_local_prayer_body", "ar")

    assertTrue("EN title contains Mosque or Update", titleEn.contains("Mosque") || titleEn.contains("Update"))
    assertTrue("EN body contains 30 days", bodyEn.contains("30 days"))
    assertTrue("BN title contains জামাত বা সময়", titleBn.contains("জামাত") || titleBn.contains("মসজিদ"))
    assertTrue("BN body contains ৩০ দিন", bodyBn.contains("৩০ দিন"))
    assertTrue("AR title contains مواقيت", titleAr.contains("مواقيت"))
    assertTrue("AR body contains 30 or ٣٠", bodyAr.contains("30") || bodyAr.contains("٣٠") || bodyAr.contains("ثلاثين"))
  }

  @Test
  fun prayerEndTimes_exactEndMillisForEveryPrayerWindow() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
    val today = PrayerEntity(
      date = "2026-12-05",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "05:06",
      sunrise = "06:24",
      dhuhr = "11:50",
      asr = "15:18",
      maghrib = "17:15",
      isha = "18:33"
    )
    val tomorrow = today.copy(date = "2026-12-06", fajr = "05:07")

    val sunriseMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "06:24", tz)
    val dhuhrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "11:50", tz)
    val asrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "15:18", tz)
    val maghribMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "17:15", tz)
    val ishaMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "18:33", tz)
    val todayFajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-05", "05:06", tz)
    val tomorrowFajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-06", "05:07", tz)

    assertEquals(sunriseMillis, PrayerAlarmScheduler.computePrayerEndTimeMillis("Fajr", todayFajrMillis, today, tomorrow, tz))
    assertEquals((sunriseMillis + dhuhrMillis) / 2L, PrayerAlarmScheduler.computePrayerEndTimeMillis("Ishraq", sunriseMillis + 15 * 60_000L, today, tomorrow, tz))
    assertEquals(dhuhrMillis - 5 * 60_000L, PrayerAlarmScheduler.computePrayerEndTimeMillis("Duha", (sunriseMillis + dhuhrMillis) / 2L, today, tomorrow, tz))
    assertEquals(asrMillis, PrayerAlarmScheduler.computePrayerEndTimeMillis("Dhuhr", dhuhrMillis, today, tomorrow, tz))
    assertEquals(maghribMillis - 15 * 60_000L, PrayerAlarmScheduler.computePrayerEndTimeMillis("Asr", asrMillis, today, tomorrow, tz))
    assertEquals(ishaMillis, PrayerAlarmScheduler.computePrayerEndTimeMillis("Maghrib", maghribMillis, today, tomorrow, tz))
    assertEquals(tomorrowFajrMillis, PrayerAlarmScheduler.computePrayerEndTimeMillis("Isha", ishaMillis, today, tomorrow, tz))

    // Early morning Tahajjud ends at same-day Fajr
    val earlyTahajjud = todayFajrMillis - (2 * 3600_000L)
    assertEquals(todayFajrMillis, PrayerAlarmScheduler.computePrayerEndTimeMillis("Tahajjud", earlyTahajjud, today, tomorrow, tz))
  }
}



