package com.example

import android.content.Intent
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerNotificationHelper
import com.example.cloud.CloudSyncSchema
import com.example.cloud.TasbeehCloudCounts
import com.example.data.remote.PrayerApiService
import com.example.update.AppUpdateManager
import com.example.util.AppLanguageHelper
import com.example.util.DataSaverManager
import com.example.util.FeatureLaunchIntentHelper
import com.example.util.HijriDateHelper
import com.example.util.HijriWidgetDateStyle
import com.example.util.HijriWidgetDisplayData
import com.example.util.HijriWidgetPreferences
import com.example.util.HijriWidgetStyleConfig
import com.example.util.HijriWidgetTextAlign
import com.example.util.NothingDotMatrix
import com.example.widget.HijriDateWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AppLogicUnitTest {

  @Test
  fun `nightly check window is strictly 8 PM to 5 AM`() {
    assertTrue(AppUpdateManager.isNighttimeAutoCheckWindow(20))
    assertTrue(AppUpdateManager.isNighttimeAutoCheckWindow(23))
    assertTrue(AppUpdateManager.isNighttimeAutoCheckWindow(0))
    assertTrue(AppUpdateManager.isNighttimeAutoCheckWindow(4))
    assertFalse(AppUpdateManager.isNighttimeAutoCheckWindow(5))
    assertFalse(AppUpdateManager.isNighttimeAutoCheckWindow(12))
    assertFalse(AppUpdateManager.isNighttimeAutoCheckWindow(19))
  }

  @Test
  fun `daytime notification window is 8 AM to 9 PM`() {
    assertTrue(AppUpdateManager.isDaytimeNotificationWindow(8))
    assertTrue(AppUpdateManager.isDaytimeNotificationWindow(14))
    assertTrue(AppUpdateManager.isDaytimeNotificationWindow(20)) // 8 PM - 8:59 PM notifies immediately
    assertFalse(AppUpdateManager.isDaytimeNotificationWindow(21))
    assertFalse(AppUpdateManager.isDaytimeNotificationWindow(23))
    assertFalse(AppUpdateManager.isDaytimeNotificationWindow(0))
    assertFalse(AppUpdateManager.isDaytimeNotificationWindow(7))
  }

  @Test
  fun `next daytime notification targets 8 AM`() {
    val lateNightCal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 8, 22, 15, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val nextMorningMillis = AppUpdateManager.computeNextDaytimeNotificationMillis(lateNightCal.timeInMillis)
    val resultCal = Calendar.getInstance().apply { timeInMillis = nextMorningMillis }
    assertEquals(2026, resultCal.get(Calendar.YEAR))
    assertEquals(Calendar.DECEMBER, resultCal.get(Calendar.MONTH))
    assertEquals(9, resultCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(8, resultCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, resultCal.get(Calendar.MINUTE))

    val earlyMorningCal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 9, 2, 10, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val sameDayMillis = AppUpdateManager.computeNextDaytimeNotificationMillis(earlyMorningCal.timeInMillis)
    val sameDayResult = Calendar.getInstance().apply { timeInMillis = sameDayMillis }
    assertEquals(9, sameDayResult.get(Calendar.DAY_OF_MONTH))
    assertEquals(8, sameDayResult.get(Calendar.HOUR_OF_DAY))
  }

  @Test
  fun `auto update cooldown enforces 20 hour minimum`() {
    val base = 1_780_000_000_000L
    assertTrue(AppUpdateManager.canRunAutoUpdateCheck(0L, base))
    assertFalse(AppUpdateManager.canRunAutoUpdateCheck(base, base + 10L * 3600L * 1000L))
    assertTrue(AppUpdateManager.canRunAutoUpdateCheck(base, base + 20L * 3600L * 1000L))
  }

  @Test
  fun `cloud summary includes device name and counts`() {
    val summary = CloudSyncSchema.buildSummary(
      enabledPrayers = setOf("Fajr", "Dhuhr", "Ishraq"),
      enabledForbiddenTimes = setOf("Sunrise Transition"),
      localTimings = mapOf("Fajr" to "05:10", "Maghrib" to "17:20"),
      localEnabled = mapOf("Fajr" to true, "Maghrib" to false),
      updatedAtMillis = 9999L,
      tasbeeh = TasbeehCloudCounts(currentCount = 33, totalCount = 330L, roundCount = 10),
      deviceName = "Pixel 9"
    )
    assertEquals("Pixel 9", summary.deviceName)
    assertEquals(2, summary.enabledFardCount)
    assertEquals(1, summary.enabledNawafilCount)
    assertEquals(1, summary.enabledForbiddenCount)
    assertEquals(2, summary.localTimingsCount)
    assertEquals(10, summary.tasbeehRounds)
    assertEquals(330L, summary.tasbeehTotal)
    assertEquals("vertical_sideways", HijriWidgetDateStyle.VERTICAL_SIDEWAYS.id)
  }

  @Test
  fun `nothing dot matrix supports english hijri strings and rejects non-ascii`() {
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("17 SHA'BAN 1448 AH"))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("Tue, Dec 8, 2026"))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("06"))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("17-SHA’BAN"))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("SUN • 1448 AH"))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs("16°"))

    assertFalse(NothingDotMatrix.canRenderAllGlyphs("রবিবার"))
    assertFalse(NothingDotMatrix.canRenderAllGlyphs("شعبان ١٤٤٨"))
  }

  @Test
  fun `nothing dot matrix widths scale consistently and uppercase matches lowercase`() {
    val lowerW = NothingDotMatrix.measureWidthPx("monday", 48f)
    val upperW = NothingDotMatrix.measureWidthPx("MONDAY", 48f)
    val longerW = NothingDotMatrix.measureWidthPx("MONDAY AUG 7", 48f)
    assertEquals(upperW, lowerW, 0.001f)
    assertTrue(upperW > 0f)
    assertTrue(longerW > upperW)
  }

  @Test
  fun `nothing dot matrix letter spacing and widget alignment defaults work correctly`() {
    val tightW = NothingDotMatrix.measureWidthPx("MONDAY", 48f, letterSpacingEm = -0.05f)
    val normalW = NothingDotMatrix.measureWidthPx("MONDAY", 48f, letterSpacingEm = 0.0f)
    val wideW = NothingDotMatrix.measureWidthPx("MONDAY", 48f, letterSpacingEm = 0.20f)
    assertTrue(tightW < normalW)
    assertTrue(normalW < wideW)

    assertEquals(HijriWidgetTextAlign.LEFT, HijriWidgetTextAlign.fromId("left"))
    assertEquals(HijriWidgetTextAlign.CENTER, HijriWidgetTextAlign.fromId("center"))
    assertEquals(HijriWidgetTextAlign.RIGHT, HijriWidgetTextAlign.fromId("right"))
    assertEquals(HijriWidgetTextAlign.CENTER, HijriWidgetTextAlign.fromId(null))

    val defaultConfig = HijriWidgetStyleConfig()
    assertEquals(HijriWidgetTextAlign.CENTER, defaultConfig.textAlign)
    assertEquals(HijriWidgetPreferences.DEFAULT_LINE_SPACING, defaultConfig.lineSpacing, 0.001f)
    assertEquals(HijriWidgetPreferences.DEFAULT_LETTER_SPACING, defaultConfig.letterSpacing, 0.001f)
  }

  @Test
  fun `data saver blocks mobile data and hotspot while allowing unmetered wifi`() {
    assertTrue(DataSaverManager.isBlockedByDataSaverForNetwork(true, DataSaverManager.NetworkType.MOBILE_DATA))
    assertTrue(DataSaverManager.isBlockedByDataSaverForNetwork(true, DataSaverManager.NetworkType.HOTSPOT))
    assertFalse(DataSaverManager.isBlockedByDataSaverForNetwork(true, DataSaverManager.NetworkType.UNMETERED_WIFI))
    assertFalse(DataSaverManager.isBlockedByDataSaverForNetwork(true, DataSaverManager.NetworkType.NONE))
    assertFalse(DataSaverManager.isBlockedByDataSaverForNetwork(false, DataSaverManager.NetworkType.MOBILE_DATA))
    assertFalse(DataSaverManager.isBlockedByDataSaverForNetwork(false, DataSaverManager.NetworkType.HOTSPOT))

    assertFalse(DataSaverManager.isInternetAllowedForNetwork(true, DataSaverManager.NetworkType.MOBILE_DATA))
    assertFalse(DataSaverManager.isInternetAllowedForNetwork(true, DataSaverManager.NetworkType.HOTSPOT))
    assertTrue(DataSaverManager.isInternetAllowedForNetwork(true, DataSaverManager.NetworkType.UNMETERED_WIFI))
    assertTrue(DataSaverManager.isInternetAllowedForNetwork(false, DataSaverManager.NetworkType.MOBILE_DATA))
    assertTrue(DataSaverManager.isInternetAllowedForNetwork(false, DataSaverManager.NetworkType.HOTSPOT))
  }

  @Test
  fun `feature launch intents only trigger once and ignore restored history or launcher launches`() {
    val consumed = mutableSetOf("notif-1")

    // Fresh widget tap opens popup
    assertTrue(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = false,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        action = null,
        categories = null,
        hasFeaturePayload = true,
        eventId = null,
        isEventConsumed = { it in consumed }
      )
    )

    // Fresh notification tap with unseen ID opens popup
    assertTrue(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = false,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK,
        action = null,
        categories = null,
        hasFeaturePayload = true,
        eventId = "notif-2",
        isEventConsumed = { it in consumed }
      )
    )

    // Already-consumed notification ID never replays
    assertFalse(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = false,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK,
        action = null,
        categories = null,
        hasFeaturePayload = true,
        eventId = "notif-1",
        isEventConsumed = { it in consumed }
      )
    )

    // Restored activity state (e.g. background kill / config change) never replays
    assertFalse(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = true,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK,
        action = null,
        categories = null,
        hasFeaturePayload = true,
        eventId = null,
        isEventConsumed = { it in consumed }
      )
    )

    // Relaunch from Recents (FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) never replays
    assertFalse(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = false,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY,
        action = null,
        categories = null,
        hasFeaturePayload = true,
        eventId = null,
        isEventConsumed = { it in consumed }
      )
    )

    // App icon launcher intent never replays even if extras somehow attached
    assertFalse(
      FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
        isSavedInstanceStateRestored = false,
        flags = Intent.FLAG_ACTIVITY_NEW_TASK,
        action = Intent.ACTION_MAIN,
        categories = setOf(Intent.CATEGORY_LAUNCHER),
        hasFeaturePayload = true,
        eventId = null,
        isEventConsumed = { it in consumed }
      )
    )

    // Bounded FIFO list keeps newest entries and deduplicates
    val bounded = FeatureLaunchIntentHelper.appendEventId(
      existing = listOf("a", "b", "c"),
      newId = "d",
      maxSize = 3
    )
    assertEquals(listOf("b", "c", "d"), bounded)
  }

  @Test
  fun `hijri widget reference sizing prevents inflation on short month names`() {
    fun sampleData(
      day: String,
      paddedDay: String,
      month: String,
      yearSuffix: String,
      shortWeekday: String,
      comma: String = ", "
    ): HijriWidgetDisplayData {
      return HijriWidgetDisplayData(
        dayText = day,
        paddedDayText = paddedDay,
        monthNameText = month,
        yearSuffixText = yearSuffix,
        monthYearText = "$month $yearSuffix",
        fullHijriText = "$day $month $yearSuffix",
        dayMonthText = "$day $month",
        dayDashMonthText = "$day-$month",
        weekdayText = shortWeekday,
        shortWeekdayText = shortWeekday,
        weekdayHijriMonthYearText = "$shortWeekday$comma$month $yearSuffix",
        englishFullText = "Tue, Dec 8, 2026",
        englishCompactText = "Dec 8",
        weekStripDays = emptyList()
      )
    }

    val enShort = sampleData("1", "01", "Rajab", "1448 AH", "Thu")
    val enRef = HijriWidgetPreferences.buildReferenceDataForSizing(enShort, AppLanguageHelper.LANG_EN)
    assertEquals("28", enRef.dayText)
    assertEquals("28", enRef.paddedDayText)
    assertEquals("Jumada al-Akhirah", enRef.monthNameText)
    assertEquals("Jumada al-Akhirah 1448 AH", enRef.monthYearText)
    assertEquals("28 Jumada al-Akhirah 1448 AH", enRef.fullHijriText)
    assertEquals("28 Jumada al-Akhirah", enRef.dayMonthText)
    assertEquals("28-Jumada al-Akhirah", enRef.dayDashMonthText)
    assertEquals("Thu, Jumada al-Akhirah 1448 AH", enRef.weekdayHijriMonthYearText)
    assertTrue(NothingDotMatrix.canRenderAllGlyphs(enRef.fullHijriText))
    assertTrue(NothingDotMatrix.canRenderAllGlyphs(enRef.dayDashMonthText))

    // Verify "01-RAJAB" (VERTICAL_SIDEWAYS) sizes identically to "28-JUMADA AL-AKHIRAH"
    val maxWidthPx = 420f
    val desiredPx = 80f
    val rajabSidewaysW = NothingDotMatrix.measureWidthPx(enShort.dayDashMonthText, desiredPx)
    val jumadaAkhirahSidewaysW = NothingDotMatrix.measureWidthPx(enRef.dayDashMonthText, desiredPx)
    assertTrue(rajabSidewaysW < jumadaAkhirahSidewaysW)

    val rajabFit = (desiredPx * (maxWidthPx / rajabSidewaysW)).coerceAtMost(desiredPx)
    val jumadaAkhirahFit = (desiredPx * (maxWidthPx / jumadaAkhirahSidewaysW)).coerceAtMost(desiredPx)
    assertEquals(jumadaAkhirahFit, minOf(rajabFit, jumadaAkhirahFit), 0.001f)

    val bnShort = sampleData("১", "০১", "রজব", "১৪৪৮ হি.", "বৃহঃ")
    val bnRef = HijriWidgetPreferences.buildReferenceDataForSizing(bnShort, AppLanguageHelper.LANG_BN)
    assertEquals("২৮", bnRef.dayText)
    assertEquals("জমাদিউল আউয়াল", bnRef.monthNameText)
    assertEquals("২৮ জমাদিউল আউয়াল ১৪৪৮ হি.", bnRef.fullHijriText)

    val arShort = sampleData("١", "٠١", "رجب", "١٤٤٨ هـ", "الخميس", "، ")
    val arRef = HijriWidgetPreferences.buildReferenceDataForSizing(arShort, AppLanguageHelper.LANG_AR)
    assertEquals("٢٨", arRef.dayText)
    assertEquals("جمادى الآخرة", arRef.monthNameText)
    assertEquals("٢٨ جمادى الآخرة ١٤٤٨ هـ", arRef.fullHijriText)
    assertEquals("الخميس، جمادى الآخرة ١٤٤٨ هـ", arRef.weekdayHijriMonthYearText)

    // Verify Vertical Sideways margins stay anchored to the exact same top/bottom edge
    val widgetH = 1000f
    val refLen = 940f
    val shortLineLen = 450f
    val (longTop, longBottom) = HijriDateWidgetProvider.computeVerticalSidewaysMargins(widgetH, refLen, refLen)
    val (shortTop, shortBottom) = HijriDateWidgetProvider.computeVerticalSidewaysMargins(widgetH, shortLineLen, refLen)
    assertEquals(longTop, shortTop, 0.001f)
    assertEquals(longBottom, shortBottom, 0.001f)
  }

  @Test
  fun `notification delivery grace window prevents dropping slightly delayed short alerts`() {
    val start = 1_780_000_000_000L
    val end = start + 5 * 60 * 1000L // 5-minute window (e.g. Local Maghrib or Midday Zenith)

    // No explicit end time -> null timeout
    assertEquals(null, PrayerNotificationHelper.resolveNotificationTimeoutMillis(start, null))

    // Active window -> exact remaining milliseconds
    assertEquals(180_000L, PrayerNotificationHelper.resolveNotificationTimeoutMillis(start + 120_000L, end))

    // Slightly delayed past endTimeMillis (within 5-min Doze grace) -> short 2-min display instead of silent drop
    assertEquals(
      PrayerNotificationHelper.GRACE_AUTO_DISMISS_MILLIS,
      PrayerNotificationHelper.resolveNotificationTimeoutMillis(end + 1L, end)
    )
    assertEquals(
      PrayerNotificationHelper.GRACE_AUTO_DISMISS_MILLIS,
      PrayerNotificationHelper.resolveNotificationTimeoutMillis(end + PrayerNotificationHelper.DELIVERY_GRACE_MILLIS, end)
    )

    // Expired past 5-minute Doze grace -> -1L (skip cleanly)
    assertEquals(
      -1L,
      PrayerNotificationHelper.resolveNotificationTimeoutMillis(end + PrayerNotificationHelper.DELIVERY_GRACE_MILLIS + 1L, end)
    )
  }

  @Test
  fun `missed notification catch-up triggers only within active window and 30m grace`() {
    val start = 1_780_000_000_000L
    val longEnd = start + 90 * 60 * 1000L
    val shortEnd = start + 15 * 60 * 1000L

    // Missed by 20 mins inside a 90-min prayer window -> recovers cleanly
    assertTrue(
      PrayerAlarmScheduler.shouldCatchUpMissedNotification(
        nowMillis = start + 20 * 60 * 1000L,
        startMillis = start,
        endMillis = longEnd,
        alreadyNotified = false,
        allowCatchUp = true
      )
    )

    // Already notified today -> never duplicate
    assertFalse(
      PrayerAlarmScheduler.shouldCatchUpMissedNotification(
        nowMillis = start + 10 * 60 * 1000L,
        startMillis = start,
        endMillis = longEnd,
        alreadyNotified = true,
        allowCatchUp = true
      )
    )

    // Past the 30-min catch-up grace -> do not spam late alerts
    assertFalse(
      PrayerAlarmScheduler.shouldCatchUpMissedNotification(
        nowMillis = start + PrayerAlarmScheduler.CATCH_UP_GRACE_MILLIS + 1L,
        startMillis = start,
        endMillis = longEnd,
        alreadyNotified = false,
        allowCatchUp = true
      )
    )

    // Short 15-min window already ended at 20 mins -> do not catch up
    assertFalse(
      PrayerAlarmScheduler.shouldCatchUpMissedNotification(
        nowMillis = start + 20 * 60 * 1000L,
        startMillis = start,
        endMillis = shortEnd,
        alreadyNotified = false,
        allowCatchUp = true
      )
    )

    // Verify battery optimization & Hijri status translations exist for en, bn, ar
    for (key in listOf(
      "battery_opt_needed_title",
      "battery_opt_needed_desc",
      "battery_opt_allow_btn",
      "dismiss",
      "synced_live",
      "synced_solar_sweep",
      "auto_moon_sighting_local_desc",
      "auto_moon_sighting_sweep_desc"
    )) {
      for (lang in listOf("en", "bn", "ar")) {
        val text = AppLanguageHelper.getString(key, lang)
        assertTrue("Missing translation for $key ($lang)", text.isNotBlank() && text != key)
      }
    }
  }

  @Test
  fun `authoritative local calendar method resolves only for countries with official local feeds`() {
    assertEquals("HJCoSA", PrayerApiService.getLocalCalendarMethodIfAuthoritative("Saudi Arabia"))
    assertEquals("HJCoSA", PrayerApiService.getLocalCalendarMethodIfAuthoritative("United Arab Emirates"))
    assertEquals("HJCoSA", PrayerApiService.getLocalCalendarMethodIfAuthoritative("Qatar"))
    assertEquals("HJCoSA", PrayerApiService.getLocalCalendarMethodIfAuthoritative("Jordan"))
    assertEquals("DIYANET", PrayerApiService.getLocalCalendarMethodIfAuthoritative("Turkey"))
    assertEquals("DIYANET", PrayerApiService.getLocalCalendarMethodIfAuthoritative("Türkiye"))

    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("Bangladesh"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("Pakistan"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("India"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("Morocco"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("United Kingdom"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("United States"))
    assertNull(PrayerApiService.getLocalCalendarMethodIfAuthoritative("Indonesia"))
  }

  @Test
  fun `solar sweep gives Saudi and West new month first and advances East on eastward return`() {
    assertEquals(
      HijriDateHelper.SolarSweepWave.SAUDI_WAVE_1,
      HijriDateHelper.classifySolarSweepWave(39.8262, "Saudi Arabia")
    )
    assertEquals(
      HijriDateHelper.SolarSweepWave.WEST_WAVE_2,
      HijriDateHelper.classifySolarSweepWave(-0.1276, "United Kingdom")
    )
    assertEquals(
      HijriDateHelper.SolarSweepWave.WEST_WAVE_2,
      HijriDateHelper.classifySolarSweepWave(-74.0060, "United States")
    )
    assertEquals(
      HijriDateHelper.SolarSweepWave.EAST_WAVE_3,
      HijriDateHelper.classifySolarSweepWave(90.4125, "Bangladesh")
    )

    // Dec 10, 2026: 1 Rajab 1448 anchored for Saudi Wave 1 -> West (London/NY/Rabat) shares Dec 10,
    // while East (Dhaka/Karachi/Jakarta) completes month on Dec 10 and starts 1 Rajab on Dec 11
    val dec10Cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 10, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val dec11Cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 11, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val saudiDec10Ref = HijriDateHelper.SaudiAnchor(
      day = 1,
      month = 7,
      year = 1448,
      civilDayInt = run {
        val method = HijriDateHelper::class.java.getDeclaredMethod("dateToLocalCivilDayInt", java.util.Date::class.java)
        method.isAccessible = true
        method.invoke(HijriDateHelper, dec10Cal.time) as Int
      }
    )

    val makkahDec10 = HijriDateHelper.computeSolarSweepHijriDate(
      dec10Cal.time, 21.4225, 39.8262, "Saudi Arabia", saudiDec10Ref
    )
    val londonDec10 = HijriDateHelper.computeSolarSweepHijriDate(
      dec10Cal.time, 51.5072, -0.1276, "United Kingdom", saudiDec10Ref
    )
    val nyDec10 = HijriDateHelper.computeSolarSweepHijriDate(
      dec10Cal.time, 40.7128, -74.0060, "United States", saudiDec10Ref
    )
    val dhakaDec10 = HijriDateHelper.computeSolarSweepHijriDate(
      dec10Cal.time, 23.8103, 90.4125, "Bangladesh", saudiDec10Ref
    )
    val dhakaDec11 = HijriDateHelper.computeSolarSweepHijriDate(
      dec11Cal.time, 23.8103, 90.4125, "Bangladesh", saudiDec10Ref
    )

    assertEquals(7, makkahDec10.hijriMonth)
    assertEquals(1, makkahDec10.hijriDay)
    assertEquals(makkahDec10.hijriDay, londonDec10.hijriDay)
    assertEquals(makkahDec10.hijriDay, nyDec10.hijriDay)
    assertEquals(1, londonDec10.adjustmentDays)

    // Dhaka (East) has sunset earlier than Dec 9 crescent maturity -> still 30 Jumada al-Akhirah on Dec 10,
    // then 1 Rajab on Dec 11 with stable 0 adjustment across both boundary days
    assertEquals(6, dhakaDec10.hijriMonth)
    assertEquals(30, dhakaDec10.hijriDay)
    assertEquals(0, dhakaDec10.adjustmentDays)
    assertEquals(7, dhakaDec11.hijriMonth)
    assertEquals(1, dhakaDec11.hijriDay)
    assertEquals(0, dhakaDec11.adjustmentDays)

    // Check unanchored pure astronomical sweep too: East never precedes Saudi/West
    val unanchoredMakkah = HijriDateHelper.computeSolarSweepHijriDate(
      dec11Cal.time, 21.4225, 39.8262, "Saudi Arabia", null
    )
    val unanchoredWest = HijriDateHelper.computeSolarSweepHijriDate(
      dec11Cal.time, 40.7128, -74.0060, "United States", null
    )
    val unanchoredEast = HijriDateHelper.computeSolarSweepHijriDate(
      dec11Cal.time, 23.8103, 90.4125, "Bangladesh", null
    )
    assertEquals(unanchoredMakkah.hijriMonth, unanchoredWest.hijriMonth)
    assertEquals(unanchoredMakkah.hijriDay, unanchoredWest.hijriDay)
    assertTrue(
      (unanchoredEast.hijriMonth < unanchoredMakkah.hijriMonth) ||
        (unanchoredEast.hijriMonth == unanchoredMakkah.hijriMonth && unanchoredEast.hijriDay <= unanchoredMakkah.hijriDay)
    )
  }

  @Test
  fun `dhaka dec 17 2026 prayer calculation matches google 5_15 maghrib and canonicalizes gps`() {
    val presetDhaka = com.example.data.model.PresetCities.ALL_CITIES.first {
      it.name == "Dhaka" && it.country == "Bangladesh"
    }

    // 1. Offline / astronomical calculation matches Google & AlAdhan on Dec 17, 2026:
    // Fajr 05:13, Sunrise 06:34, Dhuhr 11:54, Asr 15:39, Maghrib 17:15 (5:15 PM), Isha 18:35
    val method = com.example.data.util.AstronomicalPrayerCalculator.CalculationMethod.getMethodForCountry(presetDhaka.country)
    val times = com.example.data.util.AstronomicalPrayerCalculator.calculate(
      lat = presetDhaka.latitude,
      lng = presetDhaka.longitude,
      timezoneOffsetHours = 6.0,
      year = 2026,
      month = 12,
      day = 17,
      method = method
    )
    assertEquals("05:13", times.fajr)
    assertEquals("06:34", times.sunrise)
    assertEquals("11:54", times.dhuhr)
    assertEquals("15:39", times.asr)
    assertEquals("17:15", times.maghrib)
    assertEquals("18:35", times.isha)

    // 2. GPS inside Dhaka (different neighborhood coordinates + wrong device timezone like PST) snaps to Preset Dhaka
    val gpsDhaka = com.example.data.model.CityLocation(
      name = "Dhaka",
      country = "Bangladesh",
      latitude = 23.7510,
      longitude = 90.4400,
      timeZoneId = "America/Los_Angeles"
    )
    val snappedDhaka = com.example.data.model.PresetCities.canonicalize(gpsDhaka)
    assertEquals(presetDhaka, snappedDhaka)

    // 3. Sub-area like Mirpur with subAdminArea "Dhaka District" snaps to Preset Dhaka
    val gpsMirpur = com.example.data.model.CityLocation(
      name = "Mirpur",
      country = "Bangladesh",
      latitude = 23.8223,
      longitude = 90.3654,
      timeZoneId = "Asia/Dhaka"
    )
    val snappedMirpur = com.example.data.model.PresetCities.canonicalize(
      city = gpsMirpur,
      subAdminAreaHint = "Dhaka District",
      adminAreaHint = "Dhaka Division"
    )
    assertEquals(presetDhaka, snappedMirpur)

    // 4. Distinct preset neighbor city like Gazipur stays Gazipur instead of collapsing into Dhaka
    val gpsGazipur = com.example.data.model.CityLocation(
      name = "Gazipur",
      country = "Bangladesh",
      latitude = 24.0010,
      longitude = 90.4190,
      timeZoneId = "Asia/Dhaka"
    )
    val snappedGazipur = com.example.data.model.PresetCities.canonicalize(
      city = gpsGazipur,
      subAdminAreaHint = "Gazipur District",
      adminAreaHint = "Dhaka Division"
    )
    assertEquals("Gazipur", snappedGazipur.name)
    assertEquals(23.9999, snappedGazipur.latitude, 0.0001)
    assertEquals(90.4203, snappedGazipur.longitude, 0.0001)

    // 5. Old v1 Room cached entities are flagged stale so devices auto-refresh to v2 (5:15)
    val staleV1Entity = com.example.data.local.PrayerEntity(
      date = "2026-12-17",
      city = "Dhaka",
      country = "Bangladesh",
      fajr = "05:13",
      sunrise = "06:34",
      dhuhr = "11:54",
      asr = "15:39",
      maghrib = "17:14",
      isha = "18:35",
      lastSyncedAt = 1000L,
      syncSource = "Astronomical Solar Engine (Accurate Offline)"
    )
    assertFalse(com.example.worker.PrayerSyncManager.isCachedEntityFreshForCity(staleV1Entity, presetDhaka))

    val freshV2Entity = staleV1Entity.copy(
      maghrib = "17:15",
      syncSource = com.example.worker.PrayerSyncManager.OFFLINE_SYNC_SOURCE_V2
    )
    assertTrue(com.example.worker.PrayerSyncManager.isCachedEntityFreshForCity(freshV2Entity, presetDhaka))

    // 6. Online API and Offline calculation method IDs match across Gulf / Kuwait / Qatar / SE Asia / Somalia
    assertEquals(9, PrayerApiService.getAladhanMethodForCountry("Kuwait"))
    assertEquals(10, PrayerApiService.getAladhanMethodForCountry("Qatar"))
    assertEquals(8, PrayerApiService.getAladhanMethodForCountry("United Arab Emirates"))
    assertEquals(5, PrayerApiService.getAladhanMethodForCountry("Somalia"))
    assertEquals(11, PrayerApiService.getAladhanMethodForCountry("Thailand"))
  }

  @Test
  fun `theme reveal math computes farthest corner radius and clamped origin accurately`() {
    val math = com.example.ui.ThemeRevealMath
    assertTrue(math.shouldAnimateThemeChange("light", "dark"))
    assertFalse(math.shouldAnimateThemeChange("dark", "DARK"))

    // Origin near top-right corner of 1080x2400 screen -> farthest corner is bottom-left (0, 2400)
    val origin = androidx.compose.ui.geometry.Offset(900f, 300f)
    val maxR = math.computeMaxRadius(origin, width = 1080f, height = 2400f)
    val expectedMaxR = kotlin.math.hypot(900f, 2100f)
    assertEquals(expectedMaxR, maxR, 0.01f)

    // Progress clamps to [0, 1] and reaches exact maxRadius at 1.0f
    assertEquals(0f, math.computeCurrentRadius(origin, 1080f, 2400f, -0.5f), 0.001f)
    assertEquals(expectedMaxR * 0.5f, math.computeCurrentRadius(origin, 1080f, 2400f, 0.5f), 0.01f)
    assertEquals(expectedMaxR, math.computeCurrentRadius(origin, 1080f, 2400f, 1.5f), 0.01f)

    // Screen origin converts into host-local coordinates and falls back to center when null
    val fallback = math.resolveHostLocalOrigin(
      originOnScreen = null,
      hostScreenOffset = androidx.compose.ui.geometry.Offset(0f, 100f),
      hostWidth = 1000f,
      hostHeight = 2000f
    )
    assertEquals(500f, fallback.x, 0.01f)
    assertEquals(1000f, fallback.y, 0.01f)

    val mapped = math.resolveHostLocalOrigin(
      originOnScreen = androidx.compose.ui.geometry.Offset(320f, 950f),
      hostScreenOffset = androidx.compose.ui.geometry.Offset(20f, 50f),
      hostWidth = 1000f,
      hostHeight = 2000f
    )
    assertEquals(300f, mapped.x, 0.01f)
    assertEquals(900f, mapped.y, 0.01f)
  }

  @Test
  fun `eid al adha morning time respects 7am floor and post sunrise buffer and strings are localized`() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")

    // Early summer sunrise (05:12 AM) -> waits until 07:00 AM on Eid morning
    val summerMorning = PrayerAlarmScheduler.computeEidAlAdhaMorningMillis("2026-05-27", "05:12", tz)
    val expectedSevenAm = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-05-27", "07:00", tz)
    assertEquals(expectedSevenAm, summerMorning)

    // Late winter sunrise (06:50 AM) -> schedules 20 min after sunrise (07:10 AM)
    val winterMorning = PrayerAlarmScheduler.computeEidAlAdhaMorningMillis("2026-12-20", "06:50", tz)
    val expectedPostIshraq = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-12-20", "07:10", tz)
    assertEquals(expectedPostIshraq, winterMorning)

    // Invalid sunrise falls back cleanly to 07:00 AM
    assertEquals(expectedSevenAm, PrayerAlarmScheduler.computeEidAlAdhaMorningMillis("2026-05-27", "", tz))

    // Localized Eid al-Adha titles/bodies and hold-date hint
    for (lang in listOf(AppLanguageHelper.LANG_EN, AppLanguageHelper.LANG_BN, AppLanguageHelper.LANG_AR)) {
      assertTrue(AppLanguageHelper.getEidAlAdhaNotificationTitle(lang).isNotBlank())
      assertTrue(AppLanguageHelper.getEidAlAdhaNotificationBody(lang).isNotBlank())
    }
    assertTrue(AppLanguageHelper.getString("hijri_tap_date_hint", AppLanguageHelper.LANG_EN).contains("Hold", ignoreCase = true))
    assertTrue(AppLanguageHelper.getString("hijri_tap_date_hint", AppLanguageHelper.LANG_BN).contains("চেপে"))
    assertTrue(AppLanguageHelper.getString("hijri_tap_date_hint", AppLanguageHelper.LANG_AR).contains("مطولاً"))

    // Hijri calendar marks 10th Dhu al-Hijjah as Eid al-Adha
    val eidAdhaEvents = HijriDateHelper.getIslamicEvents(10, 12)
    assertTrue(eidAdhaEvents.any { it.titleEn.contains("Eid al-Adha", ignoreCase = true) })
  }

  @Test
  fun `crescent watch days and day-before-ramadan boundaries handle 29 and 30 day months accurately`() {
    // Dynamically probe dates starting from 2026-01-01 across 3 Hijri years to test exact boundary dates
    val probe = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 1, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    var thirtyDayShaban29Date: java.util.Date? = null
    var ramadan1Date: java.util.Date? = null
    var ramadan15Date: java.util.Date? = null
    var ramadan29Date: java.util.Date? = null
    var shawwal1Date: java.util.Date? = null
    var shawwal15Date: java.util.Date? = null
    var rajab15Date: java.util.Date? = null
    var dhulQidah29Date: java.util.Date? = null
    var dhulHijjah9Date: java.util.Date? = null
    var dhulHijjah10Date: java.util.Date? = null

    for (i in 0..1100) {
      val d = (probe.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }.time
      val h = HijriDateHelper.getHijriDate(d, 0)
      val nextD = (probe.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i + 1) }.time
      val nextH = HijriDateHelper.getHijriDate(nextD, 0)

      if (h.month == 8 && h.day == 29 && nextH.month == 8 && nextH.day == 30 && thirtyDayShaban29Date == null) {
        thirtyDayShaban29Date = d
      }
      if (h.month == 9 && h.day == 1 && ramadan1Date == null) ramadan1Date = d
      if (h.month == 9 && h.day == 15 && ramadan15Date == null) ramadan15Date = d
      if (h.month == 9 && h.day == 29 && ramadan29Date == null) ramadan29Date = d
      if (h.month == 10 && h.day == 1 && shawwal1Date == null) shawwal1Date = d
      if (h.month == 10 && h.day == 15 && shawwal15Date == null) shawwal15Date = d
      if (h.month == 7 && h.day == 15 && rajab15Date == null) rajab15Date = d
      if (h.month == 11 && h.day == 29 && dhulQidah29Date == null) dhulQidah29Date = d
      if (h.month == 12 && h.day == 9 && dhulHijjah9Date == null) dhulHijjah9Date = d
      if (h.month == 12 && h.day == 10 && dhulHijjah10Date == null) dhulHijjah10Date = d
    }

    // Even when tabular Sha'ban ends at 29 days, verify day-before-Ramadan works for -1/+1 shifts too
    val r1Cal = Calendar.getInstance().apply { time = ramadan1Date!! }
    val eveOfR1 = (r1Cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }.time
    val twoDaysBeforeR1 = (r1Cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }.time
    assertTrue(HijriDateHelper.isDayBeforeRamadan(eveOfR1, 0))
    assertFalse(HijriDateHelper.isDayBeforeRamadan(twoDaysBeforeR1, 0))
    if (thirtyDayShaban29Date != null) {
      assertFalse(HijriDateHelper.isDayBeforeRamadan(thirtyDayShaban29Date, 0))
    }

    // Crescent watch days cover all Ramadan & Eid boundary windows and stay off mid-month
    assertTrue(HijriDateHelper.isCrescentWatchDay(eveOfR1, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(ramadan1Date!!, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(ramadan29Date!!, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(shawwal1Date!!, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(dhulQidah29Date!!, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(dhulHijjah9Date!!, 0))
    assertTrue(HijriDateHelper.isCrescentWatchDay(dhulHijjah10Date!!, 0))

    assertFalse(HijriDateHelper.isCrescentWatchDay(rajab15Date!!, 0))
    assertFalse(HijriDateHelper.isCrescentWatchDay(ramadan15Date!!, 0))
    assertFalse(HijriDateHelper.isCrescentWatchDay(shawwal15Date!!, 0))

    // Crescent sync timing targets sunset + 45m on watch days only
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
    val beforeSunset = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-03-19", "16:00", tz)
    val expectedTodaySync = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-03-19", "18:09", tz) + 45 * 60 * 1000L
    val expectedTomorrowSync = PrayerAlarmScheduler.parsePrayerTimeToMillis("2026-03-20", "18:10", tz) + 45 * 60 * 1000L

    assertEquals(
      expectedTodaySync,
      PrayerAlarmScheduler.computeCrescentSyncAlarmMillis(
        todayDateStr = "2026-03-19",
        todayMaghribTimeStr = "18:09",
        tomorrowDateStr = "2026-03-20",
        tomorrowMaghribTimeStr = "18:10",
        isTodayWatch = true,
        isTomorrowWatch = true,
        cityTz = tz,
        now = beforeSunset
      )
    )
    assertEquals(
      expectedTomorrowSync,
      PrayerAlarmScheduler.computeCrescentSyncAlarmMillis(
        todayDateStr = "2026-03-19",
        todayMaghribTimeStr = "18:09",
        tomorrowDateStr = "2026-03-20",
        tomorrowMaghribTimeStr = "18:10",
        isTodayWatch = true,
        isTomorrowWatch = true,
        cityTz = tz,
        now = expectedTodaySync + 60_000L
      )
    )
    assertNull(
      PrayerAlarmScheduler.computeCrescentSyncAlarmMillis(
        todayDateStr = "2026-03-19",
        todayMaghribTimeStr = "18:09",
        tomorrowDateStr = "2026-03-20",
        tomorrowMaghribTimeStr = "18:10",
        isTodayWatch = false,
        isTomorrowWatch = false,
        cityTz = tz,
        now = beforeSunset
      )
    )
  }
}
