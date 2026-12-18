package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class FeatureTip(
  val id: String,
  val iconEmoji: String,
  val titleEn: String,
  val titleBn: String,
  val titleAr: String,
  val bodyEn: String,
  val bodyBn: String,
  val bodyAr: String,
  val featureKey: String
)

object FeatureNotificationHelper {
  private const val TAG = "FeatureNotifHelper"
  const val CHANNEL_ID = "feature_tips_channel_v1"
  const val NOTIFICATION_ID = 2000
  const val ACTION_FEATURE_TIP_ALARM = "com.example.ACTION_FEATURE_TIP_ALARM"

  private const val PREFS_NAME = "feature_tips_prefs"
  private const val KEY_LAST_SENT_DATE = "key_last_feature_tip_date"
  private const val KEY_CURRENT_INDEX = "key_current_feature_index"
  private const val KEY_TIPS_ENABLED = "key_feature_tips_enabled"
  private const val KEY_LAST_PRAYER_NOTIF_TIME = "key_last_prayer_notification_time"

  val FEATURES: List<FeatureTip> = listOf(
    FeatureTip(
      id = "qibla_compass",
      iconEmoji = "🧭",
      titleEn = "🧭 Accurate Qibla Compass",
      titleBn = "🧭 সঠিক কিবলা কম্পাস ও কাবার দিক",
      titleAr = "🧭 بوصلة القبلة الدقيقة نحو الكعبة",
      bodyEn = "Find the exact direction of the Kaaba (Qibla) with real-time compass calibration from wherever you are in the world.",
      bodyBn = "আপনি পৃথিবীর যেখানেই থাকুন না কেন, লাইভ সেন্সর ক্যালিব্রেশনের মাধ্যমে পবিত্র কাবার (কিবলার) সঠিক দিক নির্ণয় করুন।",
      bodyAr = "حدد اتجاه القبلة والكعبة المشرفة بدقة متناهية من أي مكان تتواجد فيه حول العالم عبر بوصلة القبلة المدمجة.",
      featureKey = "QIBLA"
    ),
    FeatureTip(
      id = "local_prayer_timings",
      iconEmoji = "🕌",
      titleEn = "🕌 Set Local Mosque Prayer Timings",
      titleBn = "🕌 স্থানীয় মসজিদের জামাতের সময় সেট করুন",
      titleAr = "🕌 اضبط مواقيت صلاة المسجد المحلي",
      bodyEn = "Never miss congregation! Set your local mosque prayer times to receive advance reminders, view them directly on your prayer cards, and add the home screen widget.",
      bodyBn = "জামাত মিস করবেন না! আপনার স্থানীয় মসজিদের জামাতের সময় সেট করুন, আগাম রিমাইন্ডার পান, নামাজের কার্ডে জামাতের সময় দেখুন এবং হোম স্ক্রিন উইজেট যোগ করুন।",
      bodyAr = "لا تفوت صلاة الجماعة! اضبط مواقيت صلاة المسجد في منطقتك لتلقي تنبيهات مسبقة، وعرضها على بطاقات الصلاة وإضافة أداة الشاشة الرئيسية.",
      featureKey = "LOCAL_PRAYERS"
    ),


    FeatureTip(
      id = "hijri_calendar",
      iconEmoji = "🌙",
      titleEn = "🌙 Hijri Calendar & Moon Sighting",
      titleBn = "🌙 হিজরি ক্যালেন্ডার ও চাঁদ দেখার সমন্বয়",
      titleAr = "🌙 التقويم الهجري وتعديل رؤية الهلال",
      bodyEn = "Explore Islamic dates, White Days (Ayyam al-Beed) for fasting, Islamic events, and adjust days based on local moon sighting.",
      bodyBn = "ইসলামিক হিজরি ক্যালেন্ডার, আইয়ামে বিজের নফল রোজা, গুরুত্বপূর্ণ দিনসমূহ দেখুন এবং স্থানীয় চাঁদ দেখার সাথে দিন সমন্বয় করুন।",
      bodyAr = "تابع التقويم الهجري والأيام البيض المستحب صيامها والمناسبات الإسلامية، مع إمكانية تعديل رؤية الهلال حسب بلدك.",
      featureKey = "HIJRI"
    ),
    FeatureTip(
      id = "hijri_date_prayer_times",
      iconEmoji = "📅",
      titleEn = "📅 Any Date Prayer Times (Offline)",
      titleBn = "📅 ক্যালেন্ডারের যেকোনো দিনের নামাজের সময়",
      titleAr = "📅 مواقيت الصلاة لأي يوم (بدون إنترنت)",
      bodyEn = "Tap any date in the Hijri Calendar to instantly preview that day's Fard, Nawafil, and Makruh prayer times—works offline with zero extra storage used!",
      bodyBn = "হিজরি ক্যালেন্ডারের যেকোনো তারিখে ট্যাপ করে সেই দিনের ফরজ, নফল ও মাকরূহ নামাজের সময় দেখুন—সম্পূর্ণ অফলাইনে এবং কোনো স্টোরেজ খরচ ছাড়াই!",
      bodyAr = "انقر على أي تاريخ في التقويم الهجري لعرض مواقيت الفرائض والنوافل وأوقات الكراهة لذلك اليوم فوراً بدون إنترنت وبدون استهلاك مساحة تخزين!",
      featureKey = "HIJRI_PRAYER_LOOKUP"
    ),
    FeatureTip(
      id = "important_prayers",
      iconEmoji = "✨",
      titleEn = "✨ Special Prayers & Forbidden Times",
      titleBn = "✨ গুরুত্বপূর্ণ বিশেষ সালাত ও নিষিদ্ধ সময়",
      titleAr = "✨ صلوات مأثورة مهمة وأوقات الكراهة",
      bodyEn = "Learn how to pray Eid prayer, Istikhara, Salatul Hajat, and Salatut Tasbih with full step-by-step guidance, and stay mindful of the 3 forbidden solar prayer intervals.",
      bodyBn = "ঈদের নামাযের সহজ নিয়ম, ইস্তিখারা, সালাতুল হাজত ও সালাতুত তাসবীহ জানুন এবং সালাত আদায়ের ৩টি নিষিদ্ধ সময় সম্পর্কে সতর্ক থাকুন।",
      bodyAr = "تعرف على كيفية صلاة العيدين والاستخارة وصلاة الحاجة وصلاة التسابيح مع خطواتها وأدعيتها، وتجنب أوقات كراهة الصلاة.",
      featureKey = "IMPORTANT_PRAYERS"
    ),
    FeatureTip(
      id = "tasbeeh_widget",
      iconEmoji = "📿",
      titleEn = "📿 Tasbeeh Counter & Home Screen Widget",
      titleBn = "📿 ডিজিটাল তাসবিহ ও হোম স্ক্রিন উইজেট",
      titleAr = "📿 المسبحة الإلكترونية وأداة الشاشة الرئيسية",
      bodyEn = "Count daily Dhikr with vibration feedback, or add the interactive widget to your Home Screen to count without opening the app!",
      bodyBn = "ভাইব্রেশন ফিডব্যাক সহ দৈনিক জিকির গণনা করুন, অথবা অ্যাপ না খুলেই সরাসরি হোম স্ক্রিন উইজেট থেকে জিকির করুন!",
      bodyAr = "حافظ على وردك اليومي من الأذكار، وأضف أداة الشاشة الرئيسية للتسبيح بلمسة واحدة دون الحاجة لفتح التطبيق!",
      featureKey = "TASBEEH"
    ),
    FeatureTip(
      id = "custom_sound",
      iconEmoji = "🔊",
      titleEn = "🔊 Custom Adhan & Alert Sounds",
      titleBn = "🔊 কাস্টম আযান ও অ্যালার্ট সাউন্ড",
      titleAr = "🔊 تخصيص صوت الأذان والتنبيهات",
      bodyEn = "Set your favorite MP3 Adhan or custom notification sound from your phone storage for high-priority prayer reminders.",
      bodyBn = "আপনার ফোনের মেমোরি থেকে পছন্দের যেকোনো MP3 আযান বা সুন্দর অডিও সাউন্ড নামাজের নোটিফিকেশন হিসেবে সেট করুন।",
      bodyAr = "خصص نغمة إشعار الصلاة باختيار أي ملف صوتي MP3 أو أذان من هاتفك لتنبيهات الصلاة اليومية.",
      featureKey = "CUSTOM_SOUND"
    ),
    FeatureTip(
      id = "three_languages",
      iconEmoji = "🌍",
      titleEn = "🌍 3 Languages: English, বাংলা & العربية",
      titleBn = "🌍 ৩টি ভাষা: ইংরেজি, বাংলা ও আরবি",
      titleAr = "🌍 دعم ٣ لغات: العربية والإنجليزية والبنغالية",
      bodyEn = "Full localized translation for the entire app, Duas, and prayer notifications in English, Bengali, and Arabic.",
      bodyBn = "সম্পূর্ণ অ্যাপের ইন্টারফেস, প্রয়োজনীয় দোয়া এবং নামাজের নোটিফিকেশন উপভোগ করুন ইংরেজি, বাংলা ও আরবি ভাষায়।",
      bodyAr = "ترجمة وتوطين شامل لكافة شاشات التطبيق والأدعية المأثورة والإشعارات باللغات العربية والإنجليزية والبنغالية.",
      featureKey = "LANGUAGES"
    ),
    FeatureTip(
      id = "report_bug",
      iconEmoji = "💬",
      titleEn = "💬 Report a Bug & Share Feedback",
      titleBn = "💬 সমস্যা রিপোর্ট ও মতামত জানান",
      titleAr = "💬 الإبلاغ عن مشكلة ومراسلة المطور",
      bodyEn = "Notice incorrect timings or want a new feature? Easily report issues or share feedback directly with the developer.",
      bodyBn = "নামাজের সময়ে কোনো অসঙ্গতি দেখলে বা নতুন কোনো ফিচার যোগ করতে চাইলে সরাসরি ডেভেলপারকে জানান।",
      bodyAr = "هل لاحظت أي خطأ في المواقيت أو تود اقتراح ميزة جديدة؟ يمكنك إرسال تقرير وملاحظاتك للمطور مباشرة.",
      featureKey = "BUG_REPORT"
    ),
    FeatureTip(
      id = "notification_priority",
      iconEmoji = "🔔",
      titleEn = "🔔 Notification Priority",
      titleBn = "🔔 নোটিফিকেশন অগ্রাধিকার",
      titleAr = "🔔 أولوية الإشعارات",
      bodyEn = "Choose how prayer notifications appear on your screen: High (heads-up above other apps), Normal (standard sound), or Silent.",
      bodyBn = "নামাজের নোটিফিকেশন কীভাবে দেখাবে তা ঠিক করুন: উচ্চ (সবসময় উপরে ও শব্দসহ), স্বাভাবিক, অথবা নীরব।",
      bodyAr = "تحكم في طريقة ظهور إشعارات الصلاة: أولوية عالية (تظهر في المقدمة)، عادية مع صوت، أو صامتة.",
      featureKey = "NOTIFICATION_PRIORITY"
    ),
    FeatureTip(
      id = "data_saver",
      iconEmoji = "🛡️",
      titleEn = "🛡️ Data Saver",
      titleBn = "🛡️ ডাটা সেভার",
      titleAr = "🛡️ موفر البيانات",
      bodyEn = "Save mobile data when connected to mobile data or personal hotspots while keeping unmetered Wi-Fi completely untouched.",
      bodyBn = "মোবাইল ডাটা বা হটস্পটে সংযুক্ত থাকলে ডাটা সেভ করুন এবং সাধারণ ওয়াইফাই স্বাভাবিক রাখুন।",
      bodyAr = "وفر بيانات هاتفك عند الاتصال ببيانات الهاتف أو نقاط الاتصال المحمولة مع ترك شبكات الواي فاي العادية دون قيود.",
      featureKey = "DATA_SAVER"
    ),
    FeatureTip(
      id = "cloud_sync",
      iconEmoji = "☁️",
      titleEn = "☁️ Cloud Backup & Sync Across Devices",
      titleBn = "☁️ ক্লাউড ব্যাকআপ ও ডিভাইস সিঙ্ক",
      titleAr = "☁️ النسخ الاحتياطي السحابي والمزامنة",
      bodyEn = "Sign in to automatically back up your prayer alert toggles and local mosque timings to the cloud so you never lose your setup.",
      bodyBn = "আপনার নামাজের অ্যালার্ট ও স্থানীয় মসজিদের জামাতের সময় ক্লাউডে নিরাপদে সংরক্ষণ করতে সাইন ইন করুন, যেন ফোন বদলালেও সেটিংস হারিয়ে না যায়।",
      bodyAr = "سجّل الدخول لحفظ إعدادات تنبيهات الصلاة ومواقيت المسجد المحلي في السحابة تلقائياً واستعادتها على أي جهاز.",
      featureKey = "CLOUD_SYNC"
    ),
    FeatureTip(
      id = "support_my_works",
      iconEmoji = "❤️",
      titleEn = "❤️ Support This Project",
      titleBn = "❤️ এই প্রজেক্টকে সমর্থন করুন",
      titleAr = "❤️ ادعم استمرار هذا المشروع",
      bodyEn = "Enjoying the app? Help keep it ad-free and continually updated by supporting this project with a small contribution.",
      bodyBn = "অ্যাপটি কি আপনার ভালো লাগছে? এই প্রজেক্টকে সমর্থন করে একে বিজ্ঞাপনমুক্ত ও নিয়মিত আপডেট রাখতে সহযোগিতা করুন।",
      bodyAr = "هل تستمتع بالتطبيق؟ ساهم في الحفاظ عليه بدون إعلانات ودعمه ليستمر في التطور.",
      featureKey = "SUPPORT_WORKS"
    )
  )

  /**
   * Returns true if the given feature tip is eligible to be sent as a notification.
   * The Cloud Sync notification is strictly restricted to users who have NOT signed in yet.
   */
  fun isTipEligibleForNotification(tip: FeatureTip): Boolean {
    if (tip.featureKey == "CLOUD_SYNC") {
      return try {
        com.example.cloud.GoogleAuthManager.getCurrentUser() == null
      } catch (_: Exception) {
        true
      }
    }
    return true
  }

  private fun findNextEligibleIndex(startIndex: Int): Int {
    val total = FEATURES.size
    for (offset in 0 until total) {
      val idx = ((startIndex + offset) % total + total) % total
      if (isTipEligibleForNotification(FEATURES[idx])) {
        return idx
      }
    }
    return (startIndex % total + total) % total
  }

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .build()

      val channel = NotificationChannel(
        CHANNEL_ID,
        "Feature Tips & Discoveries",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Helpful daily tips discovering features of My Own Prayer"
        setShowBadge(true)
        enableVibration(true)
        setSound(defaultSoundUri, audioAttributes)
      }
      notificationManager.createNotificationChannel(channel)
    }
  }

  fun isTipsEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_TIPS_ENABLED, true)
  }

  fun setTipsEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_TIPS_ENABLED, enabled).apply()
  }

  // Feature tips should only be delivered during active daytime / awake hours
  // NEVER during sleep hours (e.g. 8:00 PM to 10:00 AM, and especially not around 2:00 AM).
  // Safe delivery window is 10:00 AM to 8:00 PM in the user's local device timezone.
  const val SAFE_WINDOW_START_HOUR = 10 // 10:00 AM
  const val SAFE_WINDOW_END_HOUR = 20   // 8:00 PM

  /**
   * Records when a prayer notification was shown so feature tips are never delivered at or near the same time.
   */
  fun recordPrayerNotificationPosted(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putLong(KEY_LAST_PRAYER_NOTIF_TIME, System.currentTimeMillis()).apply()
  }

  /**
   * Checks whether the current time is within bufferMinutes of a recent prayer notification
   * or a scheduled prayer time today, ensuring feature tips are delivered at a completely separate time.
   */
  fun isNearPrayerTime(context: Context, bufferMinutes: Int = 45): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastPrayerTime = prefs.getLong(KEY_LAST_PRAYER_NOTIF_TIME, 0L)
    val now = System.currentTimeMillis()
    val bufferMillis = bufferMinutes * 60 * 1000L

    // 1. If a prayer notification was posted recently within the buffer window
    if (now >= lastPrayerTime && (now - lastPrayerTime) <= bufferMillis) {
      Log.d(TAG, "A prayer notification was posted ${(now - lastPrayerTime) / 60000}m ago; deferring feature tip.")
      return true
    }

    // 2. Check today's database prayer times to verify we are not within bufferMinutes of an upcoming or just-passed prayer
    try {
      val db = com.example.data.local.PrayerDatabase.getDatabase(context)
      val repo = com.example.repository.PrayerRepository(context)
      val city = repo.getSelectedCity()
      val cityTz = TimeZone.getTimeZone(city.timeZoneId)
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }
      val todayDateStr = sdf.format(Date(now))
      val entity = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        db.prayerDao().getPrayerTimesForDateSync(todayDateStr)
      }
      if (entity != null) {
        val prayerTimes = listOf(
          entity.fajr,
          entity.sunrise,
          entity.dhuhr,
          entity.asr,
          entity.maghrib,
          entity.isha
        )
        for (timeStr in prayerTimes) {
          val millis = com.example.alarm.PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDateStr, timeStr, cityTz)
          if (kotlin.math.abs(now - millis) <= bufferMillis) {
            Log.d(TAG, "Current time is within $bufferMinutes mins of prayer time ($timeStr); deferring feature tip.")
            return true
          }
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Could not check proximity to prayer times: ${e.message}")
    }

    // 3. Also avoid colliding with enabled Local Mosque Prayer reminder/congregation windows
    try {
      for (prayerName in LocalPrayerManager.SUPPORTED_PRAYERS) {
        if (!LocalPrayerManager.isReminderEnabled(context, prayerName)) continue
        val hhmm = LocalPrayerManager.getLocalTimeHHmm(context, prayerName) ?: continue
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
        val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
        val minsBefore = LocalPrayerManager.getReminderMinutesBefore(prayerName)
        val jamatCal = Calendar.getInstance().apply {
          timeInMillis = now
          set(Calendar.HOUR_OF_DAY, h)
          set(Calendar.MINUTE, m)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val jamatMillis = jamatCal.timeInMillis
        val reminderMillis = jamatMillis - minsBefore * 60 * 1000L
        if (kotlin.math.abs(now - jamatMillis) <= bufferMillis || kotlin.math.abs(now - reminderMillis) <= bufferMillis) {
          Log.d(TAG, "Current time is within $bufferMinutes mins of local mosque prayer ($prayerName); deferring feature tip.")
          return true
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Could not check proximity to local mosque times: ${e.message}")
    }

    return false
  }

  /**
   * Checks whether the current time in the device's local timezone is within safe daytime hours
   * (10:00 AM - 8:00 PM) and NOT during sleep hours.
   */
  fun isSafeHourForNotification(): Boolean {
    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return currentHour in SAFE_WINDOW_START_HOUR..SAFE_WINDOW_END_HOUR
  }

  /**
   * Checks if a daily feature tip was already sent today. If not, sends the next feature notification,
   * provided it is daytime and safely separated from all prayer times.
   */
  fun checkAndSendDailyFeatureNotification(context: Context, forceTimeCheck: Boolean = true): Boolean {
    if (!isTipsEnabled(context)) return false

    // Strictly prevent notifications during sleep time (e.g. 8:00 PM to 10:00 AM, especially around 2:00 AM)
    if (forceTimeCheck && !isSafeHourForNotification()) {
      Log.d(TAG, "Current time is within sleep hours (${Calendar.getInstance().get(Calendar.HOUR_OF_DAY)}:00); deferring feature tip to daytime.")
      return false
    }

    // Strictly prevent notifications from coinciding with or arriving near any prayer notification
    if (forceTimeCheck && isNearPrayerTime(context, bufferMinutes = 45)) {
      Log.d(TAG, "Current time is near a prayer time or prayer notification; deferring feature tip to a distinct time.")
      return false
    }

    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val lastDate = prefs.getString(KEY_LAST_SENT_DATE, "")

    if (lastDate == todayStr) {
      Log.d(TAG, "Feature notification already sent today ($todayStr); skipping.")
      return false
    }

    val rawIndex = prefs.getInt(KEY_CURRENT_INDEX, 0) % FEATURES.size
    val eligibleIndex = findNextEligibleIndex(rawIndex)
    showFeatureNotification(context, eligibleIndex)

    prefs.edit()
      .putString(KEY_LAST_SENT_DATE, todayStr)
      .putInt(KEY_CURRENT_INDEX, (eligibleIndex + 1) % FEATURES.size)
      .apply()

    return true
  }

  /**
   * Shows a specific feature notification by index.
   */
  fun showFeatureNotification(context: Context, index: Int, forceShow: Boolean = false) {
    val safeIndex = (index % FEATURES.size + FEATURES.size) % FEATURES.size
    val tip = FEATURES[safeIndex]
    if (!isTipEligibleForNotification(tip)) {
      Log.d(TAG, "Skipping feature tip '${tip.id}' because user is already signed in.")
      return
    }
    val lang = AppLanguageHelper.getSavedLanguage(context)

    createNotificationChannel(context)

    val title = when (lang) {
      AppLanguageHelper.LANG_BN -> tip.titleBn
      AppLanguageHelper.LANG_AR -> tip.titleAr
      else -> tip.titleEn
    }

    val body = when (lang) {
      AppLanguageHelper.LANG_BN -> tip.bodyBn
      AppLanguageHelper.LANG_AR -> tip.bodyAr
      else -> tip.bodyEn
    }

    val tapHint = when (lang) {
      AppLanguageHelper.LANG_BN -> "অ্যাপে এই ফিচারটি দেখতে চাপুন।"
      AppLanguageHelper.LANG_AR -> "اضغط لاستكشاف هذه الميزة في التطبيق."
      else -> "Tap to explore this feature in the app."
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra("SOURCE", "FEATURE_TIP")
      putExtra("FEATURE_KEY", tip.featureKey)
      FeatureLaunchIntentHelper.attachNotificationEventId(this)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      NOTIFICATION_ID + safeIndex,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Explicitly use phone's default notification sound; custom alert sounds only apply to prayer alarms
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText("$body\n\n$tapHint")
      )
      .setSound(defaultSoundUri)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    try {
      com.example.alarm.PrayerNotificationHelper.clearPreviousNotifications(context, NOTIFICATION_ID)
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
      Log.d(TAG, "Posted feature notification: $title")
    } catch (_: SecurityException) {
      Log.w(TAG, "Notification permission not granted for feature tips")
    }
  }

  /**
   * Sends the next feature tip and advances the counter (useful for test trigger or immediate preview).
   */
  fun sendNextFeatureTipNow(context: Context): FeatureTip {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val rawIndex = prefs.getInt(KEY_CURRENT_INDEX, 0) % FEATURES.size
    val eligibleIndex = findNextEligibleIndex(rawIndex)
    val tip = FEATURES[eligibleIndex]

    showFeatureNotification(context, eligibleIndex, forceShow = true)

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    prefs.edit()
      .putString(KEY_LAST_SENT_DATE, todayStr)
      .putInt(KEY_CURRENT_INDEX, (eligibleIndex + 1) % FEATURES.size)
      .apply()

    return tip
  }
}
