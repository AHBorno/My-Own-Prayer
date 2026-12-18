package com.example.util

import android.content.Context
import com.example.data.model.PrayerType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLanguageHelper {
  const val LANG_EN = "en"
  const val LANG_BN = "bn"
  const val LANG_AR = "ar"

  fun getSavedLanguage(context: Context): String {
    val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
    return prefs.getString("key_app_language", LANG_EN) ?: LANG_EN
  }

  fun setLanguage(context: Context, lang: String) {
    val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("key_app_language", lang).apply()
  }

  /**
   * Translates Western Arabic digits (0-9) to Bengali (০-৯) or Eastern Arabic (٠-٩) digits.
   */
  fun localizeNumbers(input: String, lang: String): String {
    if (input.isEmpty()) return input
    return when (lang) {
      LANG_BN -> {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (c in input) {
          if (c in '0'..'9') {
            sb.append(bnDigits[c - '0'])
          } else {
            sb.append(c)
          }
        }
        sb.toString()
      }
      LANG_AR -> {
        val arDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(input.length)
        for (c in input) {
          if (c in '0'..'9') {
            sb.append(arDigits[c - '0'])
          } else {
            sb.append(c)
          }
        }
        sb.toString()
      }
      else -> input
    }
  }

  /**
   * Localizes 12-hour time strings like "08:49 AM" or "03:17 PM".
   */
  fun localizeTime(time12h: String, lang: String): String {
    if (time12h.isEmpty() || time12h == "--:--") return time12h
    val localizedDigits = localizeNumbers(time12h, lang)
    return when (lang) {
      LANG_BN -> localizedDigits.replace("AM", "AM").replace("PM", "PM")
      LANG_AR -> localizedDigits.replace("AM", "ص").replace("PM", "م")
      else -> localizedDigits
    }
  }

  /**
   * Localizes time intervals like "05:40 AM - 05:55 AM".
   */
  fun localizeInterval(interval: String, lang: String): String {
    if (interval.isEmpty()) return interval
    val parts = interval.split("-")
    return if (parts.size == 2) {
      val start = localizeTime(parts[0].trim(), lang)
      val end = localizeTime(parts[1].trim(), lang)
      when (lang) {
        LANG_BN -> "$start - $end"
        LANG_AR -> "$start إلى $end"
        else -> "$start - $end"
      }
    } else {
      localizeTime(interval, lang)
    }
  }

  /**
   * Localizes countdown timer text (e.g. "01h 52m 43s" or "00:45:12").
   */
  fun localizeCountdown(countdown: String, lang: String): String {
    if (countdown.isEmpty()) return countdown
    val localized = localizeNumbers(countdown, lang)
    return when (lang) {
      LANG_BN -> localized
        .replace("h", " ঘণ্টা")
        .replace("m", " মি.")
        .replace("s", " সে.")
      LANG_AR -> localized
        .replace("h", " س")
        .replace("m", " د")
        .replace("s", " ث")
      else -> localized
    }
  }

  /**
   * Formats the current date in the chosen language.
   */
  fun formatFormattedDate(date: Date = Date(), lang: String): String {
    val locale = when (lang) {
      LANG_BN -> Locale("bn", "BD")
      LANG_AR -> Locale("ar", "SA")
      else -> Locale.ENGLISH
    }
    val pattern = when (lang) {
      LANG_BN -> "EEEE, d MMMM, yyyy"
      LANG_AR -> "EEEE، d MMMM yyyy"
      else -> "EEE, MMM d, yyyy"
    }
    val sdf = SimpleDateFormat(pattern, locale)
    return localizeNumbers(sdf.format(date), lang)
  }

  /**
   * Localized name for prayers.
   */
  fun getPrayerDisplayName(prayerName: String, lang: String): String {
    val type = PrayerType.fromName(prayerName)
    if (type != null) {
      return getPrayerDisplayName(type, lang)
    }
    return when (prayerName.lowercase().trim()) {
      "fajr" -> when (lang) { LANG_BN -> "ফজর"; LANG_AR -> "الفجر"; else -> "Fajr" }
      "sunrise" -> when (lang) { LANG_BN -> "সূর্যোদয়"; LANG_AR -> "الشروق"; else -> "Sunrise" }
      "ishraq" -> when (lang) { LANG_BN -> "ইশরাক"; LANG_AR -> "الإشراق"; else -> "Ishraq" }
      "duha", "chasht" -> when (lang) { LANG_BN -> "চাশত (দুহা)"; LANG_AR -> "الضحى"; else -> "Duha" }
      "dhuhr" -> when (lang) { LANG_BN -> "যোহর"; LANG_AR -> "الظهر"; else -> "Dhuhr" }
      "asr" -> when (lang) { LANG_BN -> "আসর"; LANG_AR -> "العصر"; else -> "Asr" }
      "maghrib" -> when (lang) { LANG_BN -> "মাগরিব"; LANG_AR -> "المغرب"; else -> "Maghrib" }
      "isha" -> when (lang) { LANG_BN -> "এশা"; LANG_AR -> "العشاء"; else -> "Isha" }
      "tahajjud" -> when (lang) { LANG_BN -> "তাহাজ্জুদ"; LANG_AR -> "التهجد"; else -> "Tahajjud" }
      "sunset" -> when (lang) { LANG_BN -> "সূর্যাস্ত"; LANG_AR -> "الغروب"; else -> "Sunset" }
      else -> prayerName
    }
  }

  fun getPrayerDisplayName(type: PrayerType, lang: String): String {
    return when (lang) {
      LANG_BN -> type.bengaliName
      LANG_AR -> type.arabicName
      else -> type.displayName
    }
  }

  /**
   * Localized description for prayers.
   */
  fun getPrayerDescription(type: PrayerType, lang: String): String {
    return when (type) {
      PrayerType.FAJR -> when (lang) {
        LANG_BN -> "ভোরের ফরজ সালাত (সূর্যোদয় পর্যন্ত)"
        LANG_AR -> "صلاة الفجر حتى طلوع الشمس"
        else -> "Dawn prayer until sunrise"
      }
      PrayerType.SUNRISE -> when (lang) {
        LANG_BN -> "দিগন্তে সূর্যের প্রকাশ"
        LANG_AR -> "شروق الشمس في الأفق"
        else -> "Solar horizon transit"
      }
      PrayerType.ISHRAQ -> when (lang) {
        LANG_BN -> "সূর্যোদয়ের ১৫ মিনিট পর (সুন্নত)"
        LANG_AR -> "بعد الشروق بـ ١٥ دقيقة (سنة)"
        else -> "15 min after sunrise (Sunnah)"
      }
      PrayerType.DUHA -> when (lang) {
        LANG_BN -> "চাশতের সালাত (যাওয়ালের পূর্ব পর্যন্ত)"
        LANG_AR -> "صلاة الضحى حتى استواء الشمس"
        else -> "Forenoon prayer until solar zenith (Sunnah)"
      }
      PrayerType.DHUHR -> when (lang) {
        LANG_BN -> "দুপুরের ফরজ সালাত"
        LANG_AR -> "صلاة الظهر المفروضة"
        else -> "Midday obligatory prayer"
      }
      PrayerType.ASR -> when (lang) {
        LANG_BN -> "বিকেলের ফরজ সালাত"
        LANG_AR -> "صلاة العصر المفروضة"
        else -> "Late afternoon prayer until sunset transition"
      }
      PrayerType.MAGHRIB -> when (lang) {
        LANG_BN -> "সূর্যাস্তের ফরজ সালাত"
        LANG_AR -> "صلاة المغرب المفروضة"
        else -> "Sunset obligatory prayer"
      }
      PrayerType.ISHA -> when (lang) {
        LANG_BN -> "রাত্রিকালীন ফরজ সালাত"
        LANG_AR -> "صلاة العشاء المفروضة"
        else -> "Night obligatory prayer"
      }
      PrayerType.TAHAJJUD -> when (lang) {
        LANG_BN -> "রাতের শেষ তৃতীয়াংশের নফল সালাত (কিয়ামুল লাইল)"
        LANG_AR -> "الثلث الأخير من الليل (قيام الليل)"
        else -> "Last third of night (Qiyam al-Layl)"
      }
    }
  }

  /**
   * Localized names for Forbidden times.
   */
  fun getForbiddenName(name: String, lang: String): String {
    return when {
      name.contains("Sunrise", ignoreCase = true) -> when (lang) {
        LANG_BN -> "সূর্যোদয় বিরতি"
        LANG_AR -> "شروق الشمس"
        else -> "Sunrise Transition"
      }
      name.contains("Zenith", ignoreCase = true) -> when (lang) {
        LANG_BN -> "দ্বিপ্রহরের সূর্য চূড়া (যাওয়াল)"
        LANG_AR -> "استواء الشمس (الزوال)"
        else -> "Midday Solar Zenith"
      }
      else -> when (lang) {
        LANG_BN -> "সূর্যাস্ত বিরতি"
        LANG_AR -> "غروب الشمس"
        else -> "Sunset Transition"
      }
    }
  }

  /**
   * Localized descriptions for Forbidden times.
   */
  fun getForbiddenDescription(name: String, lang: String): String {
    return when {
      name.contains("Sunrise", ignoreCase = true) -> when (lang) {
        LANG_BN -> "সূর্যোদয় থেকে দিগন্তে সূর্য পুরোপুরি ওঠার মধ্যবর্তী সময় (~১৫ মিনিট)"
        LANG_AR -> "من طلوع الشمس حتى ترتفع قيد رمح (~١٥ دقيقة)"
        else -> "From sunrise until the sun has risen above the horizon (~15 mins)"
      }
      name.contains("Zenith", ignoreCase = true) -> when (lang) {
        LANG_BN -> "সূর্য যখন ঠিক মাথার উপরে থাকে যতক্ষণ না যোহর শুরু হয় (~৫ মিনিট)"
        LANG_AR -> "عندما تكون الشمس في كبد السماء حتى تميل للظهر (~٥ دقائق)"
        else -> "When the sun is at its exact zenith until it declines into Dhuhr (~5 mins)"
      }
      else -> when (lang) {
        LANG_BN -> "সূর্যের আলো ফ্যাকাশে হয়ে মাগরিব পর্যন্ত ডোবার সময় (~১৫ মিনিট)"
        LANG_AR -> "عند اصفرار الشمس حتى تغرب ويبدأ المغرب (~١٥ دقيقة)"
        else -> "When the sun pales and sets into the horizon before Maghrib (~15 mins)"
      }
    }
  }

  fun getNotificationTitle(
    prayerName: String,
    prayerTime: String,
    lang: String,
    isRamadan: Boolean = false
  ): String {
    if (isRamadan) {
      if (prayerName.equals("Maghrib", ignoreCase = true)) {
        val locTime = localizeTime(prayerTime, lang)
        return when (lang) {
          LANG_BN -> "✨ ইফতারের সময় (মাগরিব) ($locTime)"
          LANG_AR -> "✨ موعد الإفطار (المغرب) ($locTime)"
          else -> "✨ Iftar time (Maghrib) ($prayerTime)"
        }
      } else if (prayerName.equals("Fajr", ignoreCase = true)) {
        val locTime = localizeTime(prayerTime, lang)
        return when (lang) {
          LANG_BN -> "⏳ সেহরির সময় শেষ (ফজর) ($locTime)"
          LANG_AR -> "⏳ نهاية وقت السحور (الفجر) ($locTime)"
          else -> "⏳ Suhoor Ended (Fajr) ($prayerTime)"
        }
      }
    }
    val localizedName = getPrayerDisplayName(prayerName, lang)
    val localizedTimeStr = localizeTime(prayerTime, lang)
    return when (lang) {
      LANG_BN -> "🕌 $localizedName সালাতের ওয়াক্ত হয়েছে ($localizedTimeStr)"
      LANG_AR -> "🕌 حان الآن وقت صلاة $localizedName ($localizedTimeStr)"
      else -> "🕌 Time for $localizedName Prayer ($prayerTime)"
    }
  }

  fun getNotificationSubtext(lang: String): String {
    return when (lang) {
      LANG_BN -> "সময়মতো সালাত আদায় করতে সংক্ষিপ্ত বিরতি নিন।"
      LANG_AR -> "أرحنا بها يا بلال.. أقم الصلاة لوقتها."
      else -> "Take a mindful break to establish your prayer on time."
    }
  }

  fun getPrayerQuote(prayerName: String, lang: String, isRamadan: Boolean = false): String {
    if (isRamadan) {
      if (prayerName.equals("Maghrib", ignoreCase = true)) {
        return when (lang) {
          LANG_BN -> "পিপাসা দূরীভূত হলো, শিরা-উপশিরা সিক্ত হলো এবং ইনশাআল্লাহ সওয়াব নির্ধারিত হলো। (আবু দাউদ ২৩৫৭)"
          LANG_AR -> "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ (أبو داود)"
          else -> "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills. (Abu Dawud)"
        }
      }
    }
    val key = prayerName.lowercase()
    return when (lang) {
      LANG_BN -> when (key) {
        "fajr" -> "নিশ্চয়ই ভোরের কুরআন তিলাওয়াত বিশেষভাবে উপস্থিতির সময়। (সূরা আল-ইসরা ১৭:৭৮)"
        "ishraq" -> "যে ব্যক্তি ফজরের পর সূর্যোদয় পর্যন্ত আল্লাহর জিকিরে রত থেকে দুই রাকাত নফল পড়ে, সে পূর্ণ হজ্জ ও উমরার সওয়াব পায়। (তিরমিযী)"
        "duha", "chasht" -> "মানবদেহের প্রতিটি গ্রন্থির উপর সদকা রয়েছে; দুই রাকাত চাশতের সালাত তার জন্য যথেষ্ট। (সহীহ মুসলিম)"
        "dhuhr" -> "সূর্য ঢলে পড়ার পর থেকে সালাত কায়েম করুন। (সূরা আল-ইসরা ১৭:৭৮)"
        "asr" -> "তোমরা সকল সালাতের প্রতি যত্নবান হও, বিশেষ করে মধ্যবর্তী আসর সালাতের। (সূরা আল-বাকারা ২:২৩৮)"
        "maghrib" -> "এবং সকাল-সন্ধ্যায় আপনার প্রতিপালকের পবিত্র নাম স্মরণ করুন। (সূরা আল-ইনসান ৭৬:২৫)"
        "isha" -> "এবং রাতের একাংশে তাঁর উদ্দেশ্যে সিজদাহ করুন ও দীর্ঘ রাত তাঁর মহিমা ঘোষণা করুন। (সূরা আল-ইনসান ৭৬:২৬)"
        "tahajjud" -> "ফরজ সালাতের পর সর্বোত্তম সালাত হলো রাতের তাহাজ্জুদ সালাত। (সহীহ মুসলিম)"
        else -> "নিশ্চয়ই সালাত মুমিনদের উপর নির্দিষ্ট সময়ে ফরজ করা হয়েছে। (সূরা আন-নিসা ৪:১০৩)"
      }
      LANG_AR -> when (key) {
        "fajr" -> "إِنَّ قُرْآنَ الْفَجْرِ كَانَ مَشْهُودًا (سورة الإسراء: 78)"
        "ishraq" -> "من صلى الغداة في جماعة ثم قعد يذكر الله حتى تطلع الشمس ثم صلى ركعتين كانت له كأجر حجة وعمرة. (الترمذي)"
        "duha", "chasht" -> "يُصبح على كل سُلامى من أحدكم صدقة.. ويُجزئ من ذلك ركعتان يركعهما من الضحى. (صحيح مسلم)"
        "dhuhr" -> "أَقِمِ الصَّلَاةَ لِدُلُوكِ الشَّمْسِ (سورة الإسراء: 78)"
        "asr" -> "حَافِظُوا عَلَى الصَّلَوَاتِ وَالصَّلَاةِ الْوُسْطَىٰ وَقُومُوا لِلَّهِ قَانِتِينَ (سورة البقرة: 238)"
        "maghrib" -> "وَاذْكُرِ اسْمَ رَبِّكَ بُكْرَةً وَأَصِيلًا (سورة الإنسان: 25)"
        "isha" -> "وَمِنَ اللَّيْلِ فَاسْجُدْ لَهُ وَسَبِّحْهُ لَيْلًا طَوِيلًا (سورة الإنسان: 26)"
        "tahajjud" -> "أَفْضَلُ الصَّلَاةِ بَعْدَ الصَّلَاةِ الْمَكْتُوبَةِ الصَّلَاةُ فِي جَوْفِ اللَّيْلِ (صحيح مسلم)"
        else -> "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا (سورة النساء: 103)"
      }
      else -> when (key) {
        "fajr" -> "Indeed, the recitation of dawn is ever witnessed. (Surah Al-Isra 17:78)"
        "ishraq" -> "Whoever prays Fajr, remembers Allah until sunrise, and prays two rak'ahs gets the reward of Hajj and Umrah. (Tirmidhi)"
        "duha", "chasht" -> "Charity is due upon every joint of your body; and two rak'ahs of Duha suffices for all of that. (Sahih Muslim)"
        "dhuhr" -> "Establish prayer at the decline of the sun. (Surah Al-Isra 17:78)"
        "asr" -> "Maintain with care the [obligatory] prayers and [in particular] the middle prayer. (Surah Al-Baqarah 2:238)"
        "maghrib" -> "And remember the name of your Lord morning and evening. (Surah Al-Insan 76:25)"
        "isha" -> "And during a part of the night, prostrate to Him and exalt Him a long night. (Surah Al-Insan 76:26)"
        "tahajjud" -> "The best prayer after the obligatory prayers is the night prayer (Tahajjud / Qiyam al-Layl). (Sahih Muslim)"
        else -> "Indeed, prayer has been decreed upon the believers a decree of specified times. (Surah An-Nisa 4:103)"
      }
    }
  }

  fun getForbiddenNotificationTitle(forbiddenName: String, lang: String): String {
    val localizedName = getForbiddenName(forbiddenName, lang)
    return when (lang) {
      LANG_BN -> "⚠️ সালাত আদায় নিষিদ্ধ সময়: $localizedName"
      LANG_AR -> "⚠️ وقت كراهة الصلاة: $localizedName"
      else -> "⚠️ Forbidden Prayer Time: $localizedName"
    }
  }

  fun getForbiddenNotificationBody(
    forbiddenName: String,
    intervalFormatted: String,
    lang: String
  ): String {
    val locInterval = localizeInterval(intervalFormatted, lang)
    return when (lang) {
      LANG_BN -> "এই সময়টিতে সকল প্রকার নফল নামায আদায় করা নিষিদ্ধ ($locInterval)।"
      LANG_AR -> "يُنهى عن أداء صلوات النوافل خلال هذه الفترة ($locInterval)."
      else -> "Voluntary (Nafl) prayers are prohibited during this interval ($locInterval)."
    }
  }

  fun getRamadanNotificationTitle(eventType: String, lang: String): String {
    return when (eventType) {
      "SUHOOR_SOON" -> when (lang) {
        LANG_BN -> "🌙 সাহরির শেষ সময় আসন্ন (~১৫ মিনিট)"
        LANG_AR -> "🌙 قرب انتهاء وقت السحور (~١٥ دقيقة)"
        else -> "🌙 Suhoor Ending Soon (~15 Mins)"
      }
      "SUHOOR_EXACT" -> when (lang) {
        LANG_BN -> "⏳ সাহরির সময় সমাপ্ত (ফজর শুরু)"
        LANG_AR -> "⏳ انتهى وقت السحور (بدأ الفجر)"
        else -> "⏳ Suhoor Ended (Fajr Begins)"
      }
      "IFTAR_SOON" -> when (lang) {
        LANG_BN -> "🤲 ইফতারের প্রস্তুতি নিন (~১৪ মিনিট বাকি)"
        LANG_AR -> "🤲 اقترب موعد الإفطار (~١٤ دقيقة)"
        else -> "🤲 Iftar Approaching (~14 Mins)"
      }
      "IFTAR_EXACT" -> when (lang) {
        LANG_BN -> "✨ ইফতারের সময় হয়েছে — আলহামদুলিল্লাহ!"
        LANG_AR -> "✨ حان موعد الإفطار — تقبل الله!"
        else -> "✨ It is Time for Iftar — Alhamdulillah!"
      }
      else -> "Ramadan Reminder"
    }
  }

  fun getRamadanAlertTitle(alertType: String, lang: String): String {
    return when (alertType) {
      "IFTAR_SOON" -> when (lang) {
        LANG_BN -> "🤲 ইফতারের প্রস্তুতি নিন (~১৪ মিনিট বাকি)"
        LANG_AR -> "🤲 اقترب موعد الإفطار (~١٤ دقيقة)"
        else -> "🤲 Iftar soon (~14 mins)"
      }
      "SUHOOR_END_SOON", "SUHOOR_SOON" -> when (lang) {
        LANG_BN -> "🌙 সেহরির শেষ সময় আসন্ন (~১৫ মিনিট)"
        LANG_AR -> "🌙 قرب انتهاء وقت السحور (~١٥ دقيقة)"
        else -> "🌙 Suhoor end soon (~15 mins)"
      }
      else -> getRamadanNotificationTitle(alertType, lang)
    }
  }

  fun getRamadanAlertBody(alertType: String, targetTime: String, lang: String): String {
    return getRamadanNotificationBody(alertType, targetTime, lang)
  }

  fun getRamadanNotificationBody(
    eventType: String,
    timeFormatted: String,
    lang: String
  ): String {
    val locTime = localizeTime(timeFormatted, lang)
    return when (eventType) {
      "SUHOOR_SOON" -> when (lang) {
        LANG_BN -> "সাহরি শেষ হতে প্রায় ১৫ মিনিট বাকি ($locTime)। পানাহার সমাপ্ত করে রোযার নিয়ত করুন।"
        LANG_AR -> "متبقي نحو ١٥ دقيقة على انتهاء وقت السحور ($locTime). بادر بإنهاء سحورك والاستعداد للصيام."
        else -> "Suhoor ends in about 15 minutes ($locTime). Complete your meal and prepare for fasting."
      }
      "SUHOOR_EXACT" -> when (lang) {
        LANG_BN -> "সাহরির সময় সমাপ্ত হয়েছে ($locTime)। ফজরের ওয়াক্ত শুরু এবং আজকের রোযা শুরু হলো।"
        LANG_AR -> "انتهى وقت السحور الآن ($locTime). حان وقت أذان الفجر وبدأ صيام اليوم المبارك."
        else -> "Suhoor time has ended ($locTime). Fajr has begun and today's fast starts now."
      }
      "IFTAR_SOON" -> when (lang) {
        LANG_BN -> "ইফতারের আর মাত্র ১৪ মিনিট বাকি ($locTime)। ইফতার সামনে নিয়ে বেশি বেশি ইস্তিগফার ও দোয়া করুন।"
        LANG_AR -> "متبقي نحو ١٤ دقيقة على موعد الإفطار ($locTime). هذا وقت استجابة الدعاء فأكثر من التضرع والاستغفار."
        else -> "About 14 minutes remaining until Iftar ($locTime). A blessed time for making heartfelt dua."
      }
      "IFTAR_EXACT" -> when (lang) {
        LANG_BN -> "সূর্যাস্ত হয়েছে ($locTime)। দোয়া পড়ে ইফতার করুন: 'যাহাবায জামাউ ওয়াবতাল্লাতিল উরূক্বু ওয়া ছাবাতাল আজরু ইনশাআল্লাহ'।"
        LANG_AR -> "حان الآن موعد الإفطار ($locTime): ذهب الظمأ وابتلت العروق وثبت الأجر إن شاء الله."
        else -> "The sun has set ($locTime). Break your fast: 'Dhahaba adh-dhama'u wabtallat al-'urooq wa thabat al-ajru insha'Allah'."
      }
      else -> "Time: $locTime"
    }
  }

  fun getEidMubarakNotificationTitle(lang: String): String {
    return when (lang) {
      LANG_BN -> "🌙 ঈদ মোবারক! (Eid Mubarak)"
      LANG_AR -> "🌙 عيد فطر مبارك!"
      else -> "🌙 Eid Mubarak!"
    }
  }

  fun getEidMubarakNotificationBody(lang: String): String {
    return when (lang) {
      LANG_BN -> "তাক্বাব্বালাল্লাহু মিন্না ওয়া মিনকুম। পবিত্র মাহে রমজানের সিয়াম সাধনার পর আপনার ও আপনার পরিবারের জন্য আনন্দময় এবং বরকতময় ঈদের শুভেচ্ছা।"
      LANG_AR -> "تقبل الله منا ومنكم صالح الأعمال والطاعات، وكل عام وأنتم بخير بمناسبة حلول عيد الفطر المبارك."
      else -> "Taqabbal Allahu minna wa minkum. Wishing you and your loved ones a blessed, joyful, and peaceful Eid al-Fitr!"
    }
  }

  fun getEidAlAdhaNotificationTitle(lang: String): String {
    return when (lang) {
      LANG_BN -> "🌙 ঈদুল আজহা মোবারক! (Eid Mubarak)"
      LANG_AR -> "🌙 عيد أضحى مبارك!"
      else -> "🌙 Eid al-Adha Mubarak!"
    }
  }

  fun getEidAlAdhaNotificationBody(lang: String): String {
    return when (lang) {
      LANG_BN -> "তাক্বাব্বালাল্লাহু মিন্না ওয়া মিনকুম। পবিত্র ঈদুল আজহার আনন্দময় সকাল ও বরকতময় দিনের শুভেচ্ছা।"
      LANG_AR -> "تقبل الله منا ومنكم صالح الأعمال، وكل عام وأنتم بخير بمناسبة حلول عيد الأضحى المبارك."
      else -> "Taqabbal Allahu minna wa minkum. Wishing you and your loved ones a blessed and joyful Eid al-Adha morning!"
    }
  }

  /**
   * General UI Strings.
   * NOTE: The app name NEVER changes regardless of language selection.
   */
  fun getString(key: String, lang: String): String {
    return when (key) {
      // App name is invariant
      "app_name" -> "My Own Prayer"

      // Drawer & Navigation
      "side_menu" -> when (lang) { LANG_BN -> "মেনু"; LANG_AR -> "القائمة"; else -> "Menu" }
      "settings" -> when (lang) { LANG_BN -> "সেটিংস"; LANG_AR -> "الإعدادات"; else -> "Settings" }
      "settings_sub" -> when (lang) { LANG_BN -> "ভাষা, থিম, নোটিফিকেশন অগ্রাধিকার, সাউন্ড ও ডাটা সেভার"; LANG_AR -> "اللغة والمظهر وأولوية الإشعارات وصوت التنبيه وموفر البيانات"; else -> "Language, Theme, Notification Priority, Sound & Data Saver" }
      "notification_priority" -> when (lang) { LANG_BN -> "নোটিফিকেশন অগ্রাধিকার"; LANG_AR -> "أولوية الإشعارات"; else -> "Notification Priority" }
      "notification_priority_sub" -> when (lang) { LANG_BN -> "অন্যান্য অ্যাপের তুলনায় নোটিফিকেশন কীভাবে প্রদর্শিত হবে"; LANG_AR -> "تحديد أولوية ظهور الإشعارات على شاشتك"; else -> "Set how prayer notifications appear on your screen" }
      "priority_high" -> when (lang) { LANG_BN -> "উচ্চ (High)"; LANG_AR -> "عالية (High)"; else -> "High" }
      "priority_high_desc" -> when (lang) {
        LANG_BN -> "সবসময় অন্যান্য অ্যাপের নোটিফিকেশনের উপরে থাকবে (শব্দসহ পপ-আপ)"
        LANG_AR -> "تظهر دائماً في المقدمة فوق إشعارات التطبيقات الأخرى (مع صوت)"
        else -> "Always above other app notifications (Heads-up alert with sound)"
      }
      "priority_normal" -> when (lang) { LANG_BN -> "স্বাভাবিক (Normal)"; LANG_AR -> "عادية (Normal)"; else -> "Normal" }
      "priority_normal_desc" -> when (lang) {
        LANG_BN -> "শব্দসহ স্বাভাবিক নোটিফিকেশন বারে আসবে"
        LANG_AR -> "إشعار قياسي مع صوت في شريط الإشعارات"
        else -> "Standard notification with sound"
      }
      "priority_silent" -> when (lang) { LANG_BN -> "নীরব (Silent)"; LANG_AR -> "صامتة (Silent)"; else -> "Silent" }
      "priority_silent_desc" -> when (lang) {
        LANG_BN -> "কোনো শব্দ ছাড়াই স্বাভাবিক নোটিফিকেশন বারে আসবে"
        LANG_AR -> "إشعار قياسي بدون صوت (صامت)"
        else -> "Normal notification without sound"
      }
      "all_settings" -> when (lang) { LANG_BN -> "সকল সেটিংস"; LANG_AR -> "جميع الإعدادات"; else -> "All Settings" }
      "data_saver" -> when (lang) { LANG_BN -> "ডাটা সেভার"; LANG_AR -> "موفر البيانات"; else -> "Data Saver" }
      "data_saver_sub" -> when (lang) {
        LANG_BN -> "মোবাইল ডাটা ও হটস্পটে ইন্টারনেট বন্ধ থাকবে (ওয়াইফাই সচল)"
        LANG_AR -> "حظر الإنترنت عبر بيانات الهاتف ونقاط الاتصال (الواي فاي يعمل)"
        else -> "Block mobile data & hotspot internet (Wi-Fi unaffected)"
      }
      "data_saver_active_desc" -> when (lang) {
        LANG_BN -> "চালু: মোবাইল ডাটা বা যেকোনো হটস্পটে ইন্টারনেট, অ্যাপ আপডেট চেক এবং ক্লাউড সিঙ্ক বন্ধ থাকবে (পরিবর্তনগুলো কিউয়ে জমা থাকবে এবং ওয়াইফাই পেলে আপলোড হবে)। সাধারণ ওয়াইফাই স্বাভাবিকভাবে চলবে।"
        LANG_AR -> "مفعل: يتم إيقاف الإنترنت والتحقق من تحديثات التطبيق والمزامنة السحابية على بيانات الهاتف أو نقاط الاتصال (تُحفظ التغييرات في الانتظار حتى الاتصال بالواي فاي). شبكات الواي فاي العادية تعمل دون قيود."
        else -> "Active: Internet, APK update checks, and Cloud Sync are paused on mobile data or any hotspot (Cloud Sync changes are queued until Wi-Fi). Regular Wi-Fi is unaffected."
      }
      "data_saver_inactive_desc" -> when (lang) {
        LANG_BN -> "বন্ধ: সকল ধরণের ইন্টারনেট সংযোগ (মোবাইল ডাটা, হটস্পট এবং ওয়াইফাই) অনুমোদিত।"
        LANG_AR -> "معطل: استخدام الإنترنت مسموح عبر جميع الاتصالات (بيانات الهاتف، نقطة الاتصال، الواي فاي)."
        else -> "Inactive: Internet is allowed over all connections (Mobile data, Hotspot, and Wi-Fi)."
      }
      "data_saver_mobile_blocked" -> when (lang) {
        LANG_BN -> "মোবাইল ডাটা সংযুক্ত: ডাটা সেভারের কারণে ইন্টারনেট ব্লক করা হয়েছে"
        LANG_AR -> "بيانات الهاتف متصلة: تم حظر الإنترنت بسبب تفعيل موفر البيانات"
        else -> "Connected via Mobile Data: Internet blocked by Data Saver"
      }
      "data_saver_hotspot_blocked" -> when (lang) {
        LANG_BN -> "হটস্পট সংযুক্ত: ডাটা সেভারের কারণে ইন্টারনেট ব্লক করা হয়েছে"
        LANG_AR -> "نقطة اتصال متصلة: تم حظر الإنترنت بسبب تفعيل موفر البيانات"
        else -> "Connected via Hotspot: Internet blocked by Data Saver"
      }
      "data_saver_wifi_active" -> when (lang) {
        LANG_BN -> "ওয়াইফাই সংযুক্ত: ইন্টারনেট সচল রয়েছে (ওয়াইফাই বাধামুক্ত)"
        LANG_AR -> "متصل بشبكة واي فاي: الإنترنت يعمل بحرية (الواي فاي غير مقيد)"
        else -> "Connected via Wi-Fi: Internet active (Wi-Fi unaffected)"
      }
      "data_saver_update_blocked" -> when (lang) {
        LANG_BN -> "ডাটা সেভার চালু রয়েছে: মোবাইল ডাটা বা হটস্পটে অ্যাপ আপডেট চেক বন্ধ থাকে। ওয়াইফাই সংযুক্ত করুন।"
        LANG_AR -> "موفر البيانات مفعل: تم إيقاف التحقق من تحديثات التطبيق على بيانات الهاتف أو نقطة الاتصال. اتصل بالواي فاي."
        else -> "Data Saver paused APK update check on Mobile Data/Hotspot. Connect to Wi-Fi or turn off Data Saver."
      }
      "data_saver_cloud_sync_queued" -> when (lang) {
        LANG_BN -> "ডাটা সেভারের কারণে মোবাইল ডাটা/হটস্পটে ক্লাউড সিঙ্ক বন্ধ রয়েছে — পরিবর্তনগুলো কিউয়ে জমা আছে এবং ওয়াইফাই পেলে সিঙ্ক হবে।"
        LANG_AR -> "موفر البيانات أوقف المزامنة السحابية على بيانات الهاتف/نقطة الاتصال — التغييرات في الانتظار وستتم المزامنة على الواي فاي."
        else -> "Data Saver paused Cloud Sync on Mobile Data/Hotspot. Changes are queued and will sync on Wi-Fi."
      }
      "data_saver_cloud_restore_blocked" -> when (lang) {
        LANG_BN -> "ডাটা সেভারের কারণে মোবাইল ডাটা/হটস্পটে ক্লাউড রিস্টোর বন্ধ রয়েছে। ওয়াইফাই সংযুক্ত করুন বা ডাটা সেভার বন্ধ করুন।"
        LANG_AR -> "موفر البيانات أوقف الاستعادة السحابية على بيانات الهاتف/نقطة الاتصال. اتصل بالواي فاي أو أوقف موفر البيانات."
        else -> "Data Saver paused Cloud Restore on Mobile Data/Hotspot. Connect to Wi-Fi or turn off Data Saver."
      }
      "github_token_title" -> when (lang) {
        LANG_BN -> "প্রাইভেট গিটহাব টোকেন (Private Repo Token)"
        LANG_AR -> "رمز وصول GitHub للمستودعات الخاصة"
        else -> "GitHub Personal Access Token"
      }
      "github_token_desc" -> when (lang) {
        LANG_BN -> "প্রাইভেট গিটহাব রিপোজিটরি থেকে আপডেট চেক ও ডাউনলোড করতে টোকেন দিন"
        LANG_AR -> "مطلوب للمستودعات الخاصة للتحقق من التحديثات وتنزيلها"
        else -> "Required for private GitHub repositories to check and download APK updates"
      }
      "disable_feature_notifications" -> when (lang) {
        LANG_BN -> "ফিচার নোটিফিকেশন বন্ধ করুন"
        LANG_AR -> "تعطيل إشعارات الميزات"
        else -> "Disable feature notifications"
      }
      "disable_feature_notifications_desc" -> when (lang) {
        LANG_BN -> "দৈনিক ফিচার ডিসকভারি টিপস এবং নোটিফিকেশন বন্ধ রাখবে"
        LANG_AR -> "إيقاف تلقي إشعارات ونصائح اكتشاف الميزات اليومية"
        else -> "Stop receiving daily feature discovery tips and notifications"
      }
      "support_my_works" -> when (lang) {
        LANG_BN -> "আমার কাজগুলোকে সমর্থন করুন"
        LANG_AR -> "ادعم أعمالي"
        else -> "Support My Works"
      }
      "support_my_works_sub" -> when (lang) {
        LANG_BN -> "www.supportkori.com/thequransite"
        LANG_AR -> "www.supportkori.com/thequransite"
        else -> "www.supportkori.com/thequransite"
      }
      "support_popup_title" -> when (lang) {
        LANG_BN -> "এই প্রজেক্টকে সমর্থন করুন ❤️"
        LANG_AR -> "ادعم هذا المشروع ❤️"
        else -> "Support This Project ❤️"
      }
      "support_popup_desc" -> when (lang) {
        LANG_BN -> "আপনার এই অবদান আমাকে অনেক উৎসাহিত করে এবং অ্যাপটিকে সম্পূর্ণ বিজ্ঞাপনমুক্ত রাখতে সাহায্য করে।"
        LANG_AR -> "مساهمتك تشجعني كثيراً على مواصلة العمل، كما تساعدني في إبقاء هذا التطبيق خالياً من الإعلانات."
        else -> "Your contribution encourages me a lot and also helps me keep this app completely ad-free."
      }
      "support_popup_btn_support" -> when (lang) {
        LANG_BN -> "আমার কাজকে সমর্থন করুন"
        LANG_AR -> "ادعم أعمالي"
        else -> "Support My Works"
      }
      "support_popup_btn_not_now" -> when (lang) {
        LANG_BN -> "এখন নয়"
        LANG_AR -> "ليس الآن"
        else -> "Not Now"
      }
      "support_popup_btn_never" -> when (lang) {
        LANG_BN -> "কখনো নয়"
        LANG_AR -> "إطلاقاً"
        else -> "Never"
      }
      "language" -> when (lang) { LANG_BN -> "ভাষা নির্বাচন"; LANG_AR -> "اللغة"; else -> "Language" }
      "theme" -> when (lang) { LANG_BN -> "থিম ও ডিসপ্লে"; LANG_AR -> "المظهر والسمة"; else -> "Theme" }
      "light_theme" -> when (lang) { LANG_BN -> "লাইট থিম"; LANG_AR -> "الوضع الفاتح"; else -> "Light Theme" }
      "dark_theme" -> when (lang) { LANG_BN -> "ডার্ক থিম"; LANG_AR -> "الوضع الداكن"; else -> "Dark Theme" }
      "system_theme" -> when (lang) { LANG_BN -> "সিস্টেম ডিফল্ট"; LANG_AR -> "تلقائي حسب النظام"; else -> "System Default" }
      "refresh_schedule" -> when (lang) { LANG_BN -> "নামাজের সময় রিফ্রেশ"; LANG_AR -> "تحديث مواقيت الصلاة"; else -> "Refresh Schedule" }
      "refreshing" -> when (lang) { LANG_BN -> "রিফ্রেশ হচ্ছে..."; LANG_AR -> "جاري التحديث..."; else -> "Refreshing..." }
      "pull_to_refresh_hint" -> when (lang) { LANG_BN -> "রিফ্রেশ করতে নিচে টানুন"; LANG_AR -> "اسحب للأسفل للتحديث"; else -> "Pull down to refresh schedule" }
      "qibla_compass" -> when (lang) { LANG_BN -> "কিবলা কম্পাস"; LANG_AR -> "بوصلة القبلة"; else -> "Qibla Compass" }
      "mosque_finder" -> when (lang) { LANG_BN -> "মসজিদ সন্ধান"; LANG_AR -> "البحث عن المساجد"; else -> "Mosque Finder" }
      "mosque_finder_sub" -> when (lang) { LANG_BN -> "কাছের মসজিদ ও অফলাইন ম্যাপ"; LANG_AR -> "المساجد القريبة والخرائط بدون إنترنت"; else -> "Nearby mosques & offline maps" }
      "find_nearby_mosques" -> when (lang) { LANG_BN -> "কাছের মসজিদ খুঁজুন"; LANG_AR -> "البحث عن المساجد القريبة"; else -> "Find Nearby Mosques" }
      "find_nearby_mosques_sub" -> when (lang) {
        LANG_BN -> "গুগল ম্যাপে আপনার আশেপাশের সকল মসজিদ ও জামাতের স্থান খুঁজুন"
        LANG_AR -> "ابحث عن أقرب المساجد والمصليات في موقعك الحالي عبر خرائط Google"
        else -> "Search all mosques & prayer spaces around your current location on Google Maps"
      }
      "download_offline_maps" -> when (lang) { LANG_BN -> "অফলাইন ম্যাপ ডাউনলোড করুন"; LANG_AR -> "تحميل الخرائط بدون إنترنت"; else -> "Download Offline Maps" }
      "download_offline_maps_sub" -> when (lang) {
        LANG_BN -> "ইন্টারনেট ছাড়াও যে কোনো জায়গায় মসজিদ খুঁজে পেতে ম্যাপের অফলাইন এরিয়া সেভ করুন"
        LANG_AR -> "احفظ خرائط منطقتك للاستخدام بدون إنترنت لتحديد موقع المساجد في أي وقت"
        else -> "Save offline map areas to easily find mosques anywhere even without an active internet connection"
      }
      "add_mosque_widget" -> when (lang) { LANG_BN -> "মসজিদ সন্ধান উইজেট যোগ করুন"; LANG_AR -> "إضافة أداة البحث عن المساجد"; else -> "Add Mosque Finder Widget" }
      "add_mosque_widget_sub" -> when (lang) {
        LANG_BN -> "হোম স্ক্রিনে ১-ট্যাপ শর্টকাট উইজেট যুক্ত করে সাথে সাথে কাছের মসজিদ খুঁজুন"
        LANG_AR -> "أضف أداة على الشاشة الرئيسية للبحث عن أقرب مسجد بلمسة واحدة"
        else -> "Add a 1-tap shortcut on your Home Screen to immediately find nearby mosques on Maps"
      }
      "open_in_maps" -> when (lang) { LANG_BN -> "ম্যাপে দেখুন"; LANG_AR -> "فتح في الخرائط"; else -> "Open in Maps" }
      "open_maps" -> when (lang) { LANG_BN -> "ম্যাপ খুলুন"; LANG_AR -> "فتح تطبيق الخرائط"; else -> "Open Maps" }
      "open_offline_settings" -> when (lang) { LANG_BN -> "ম্যাপ খুলুন"; LANG_AR -> "فتح تطبيق الخرائط"; else -> "Open Maps" }
      "add_widget_btn" -> when (lang) { LANG_BN -> "হোম স্ক্রিনে যোগ করুন"; LANG_AR -> "إضافة للشاشة الرئيسية"; else -> "Add to Home Screen" }
      "mosque_widget_pinned_success" -> when (lang) {
        LANG_BN -> "মসজিদ সন্ধান উইজেট হোম স্ক্রিনে যুক্ত করার অনুরোধ পাঠানো হয়েছে!"
        LANG_AR -> "تم إرسال طلب إضافة أداة البحث عن المساجد للشاشة الرئيسية!"
        else -> "Mosque Finder widget pin request sent to Home Screen!"
      }
      "select_city" -> when (lang) { LANG_BN -> "শহর নির্বাচন"; LANG_AR -> "تحديد المدينة"; else -> "Select City" }
      "check_updates" -> when (lang) { LANG_BN -> "আপডেট পরীক্ষা করুন"; LANG_AR -> "التحقق من التحديثات"; else -> "Check for Updates" }
      "tasbeeh_counter" -> when (lang) { LANG_BN -> "তাসবিহ কাউন্টার"; LANG_AR -> "المسبحة الإلكترونية"; else -> "Tasbeeh Counter" }
      "tasbeeh_counter_sub" -> when (lang) { LANG_BN -> "ডিজিটাল তাসবিহ ও জিকির গণনা"; LANG_AR -> "عداد الأذكار والتسبيح اليومي"; else -> "Digital Dhikr & Tasbeeh Counter" }
      "add_widget_to_home" -> when (lang) { LANG_BN -> "হোম স্ক্রিনে উইজেট যুক্ত করুন"; LANG_AR -> "إضافة الأداة للشاشة الرئيسية"; else -> "Add Widget to Home Screen" }
      "widget_added_success" -> when (lang) { LANG_BN -> "হোম স্ক্রিনে উইজেট পিন করার অনুরোধ পাঠানো হয়েছে!"; LANG_AR -> "تم إرسال طلب إضافة الأداة للشاشة الرئيسية!"; else -> "Widget pin request sent to Home Screen!" }
      "widget_manual_guide" -> when (lang) { LANG_BN -> "আপনার হোম স্ক্রিনের ফাঁকা জায়গায় লং-প্রেস করে উইজেটটি যুক্ত করুন"; LANG_AR -> "اضغط مطولاً على الشاشة الرئيسية لإضافة الأداة يدوياً"; else -> "Long press on your home screen to add the Tasbeeh widget" }
      "target" -> when (lang) { LANG_BN -> "লক্ষ্য"; LANG_AR -> "الهدف"; else -> "Target" }
      "rounds" -> when (lang) { LANG_BN -> "রাউন্ড"; LANG_AR -> "الجولات"; else -> "Rounds" }
      "total_dhikr" -> when (lang) { LANG_BN -> "সর্বমোট জিকির"; LANG_AR -> "مجموع التسبيحات"; else -> "Total Dhikr" }
      "reset_counter" -> when (lang) { LANG_BN -> "কাউন্টার রিসেট"; LANG_AR -> "إعادة ضبط"; else -> "Reset Counter" }
      "reset_all" -> when (lang) { LANG_BN -> "সব রিসেট"; LANG_AR -> "إعادة ضبط الكل"; else -> "Reset All" }
      "tap_to_count" -> when (lang) { LANG_BN -> "গণনা করতে চাপুন"; LANG_AR -> "اضغط للتسبيح"; else -> "Tap to Count" }
      "vibration" -> when (lang) { LANG_BN -> "ভাইব্রেশন"; LANG_AR -> "الاهتزاز"; else -> "Vibration" }
      "sound" -> when (lang) { LANG_BN -> "সাউন্ড"; LANG_AR -> "الصوت"; else -> "Sound" }
      "select_dhikr" -> when (lang) { LANG_BN -> "জিকির নির্বাচন করুন"; LANG_AR -> "اختر الذكر"; else -> "Select Dhikr" }
      "unlimited" -> when (lang) { LANG_BN -> "আনলিমিটেড"; LANG_AR -> "غير محدود"; else -> "Unlimited" }
      "custom_alert_sound" -> when (lang) { LANG_BN -> "কাস্টম এলার্ট সাউন্ড"; LANG_AR -> "صوت التنبيه المخصص"; else -> "Custom Alert Sound" }
      "custom_alert_sound_sub" -> when (lang) { LANG_BN -> "নোটিফিকেশনের জন্য নিজস্ব MP3 সাউন্ড সেট করুন"; LANG_AR -> "تعيين ملف MP3 مخصص لإشعارات الصلاة"; else -> "Set custom MP3 sound for prayer notifications" }
      "select_mp3_sound" -> when (lang) { LANG_BN -> "MP3 ফাইল নির্বাচন করুন"; LANG_AR -> "اختر ملف MP3"; else -> "Select MP3 File" }
      "preview_sound" -> when (lang) { LANG_BN -> "সাউন্ড শুনুন"; LANG_AR -> "تشغيل الصوت"; else -> "Preview Sound" }
      "stop_sound" -> when (lang) { LANG_BN -> "সাউন্ড বন্ধ করুন"; LANG_AR -> "إيقاف الصوت"; else -> "Stop Sound" }
      "reset_to_default_sound" -> when (lang) { LANG_BN -> "ডিফল্ট সাউন্ডে ফিরে যান"; LANG_AR -> "استعادة الصوت الافتراضي"; else -> "Reset to Default Sound" }
      "system_default_sound" -> when (lang) { LANG_BN -> "সিস্টেম ডিফল্ট সাউন্ড"; LANG_AR -> "نغمة النظام الافتراضية"; else -> "System Default Sound" }
      "sound_set_success" -> when (lang) { LANG_BN -> "কাস্টম এলার্ট সাউন্ড সফলভাবে সেট করা হয়েছে!"; LANG_AR -> "تم تعيين صوت التنبيه بنجاح!"; else -> "Custom alert sound set successfully!" }
      "sound_reset_success" -> when (lang) { LANG_BN -> "সিস্টেম ডিফল্ট সাউন্ডে ফিরে যাওয়া হয়েছে"; LANG_AR -> "تمت استعادة الصوت الافتراضي"; else -> "Reverted to system default sound" }
      "invalid_audio_file" -> when (lang) { LANG_BN -> "অনুগ্রহ করে একটি সঠিক অডিও/MP3 ফাইল নির্বাচন করুন"; LANG_AR -> "يرجى اختيار ملف صوتي صالح"; else -> "Please select a valid audio/MP3 file" }
      "test_notification" -> when (lang) { LANG_BN -> "টেস্ট নোটিফিকেশন"; LANG_AR -> "إشعار تجريبي"; else -> "Test Prayer Notification" }
      "test_notification_sent" -> when (lang) { LANG_BN -> "নোটিফিকেশন পাঠানো হয়েছে"; LANG_AR -> "تم إرسال الإشعار"; else -> "Notification triggered!" }
      "detect_gps" -> when (lang) { LANG_BN -> "জিপিএস অবস্থান সনাক্ত করুন"; LANG_AR -> "تحديد الموقع عبر GPS"; else -> "Detect GPS Location" }
      "detecting_location" -> when (lang) { LANG_BN -> "অবস্থান সনাক্ত করা হচ্ছে..."; LANG_AR -> "جاري تحديد الموقع..."; else -> "Detecting location..." }
      "about_app" -> when (lang) { LANG_BN -> "অ্যাপ সম্পর্কিত"; LANG_AR -> "حول التطبيق"; else -> "About App" }
      "close" -> when (lang) { LANG_BN -> "বন্ধ করুন"; LANG_AR -> "إغلاق"; else -> "Close" }
      "english" -> when (lang) { LANG_BN -> "ইংরেজি (English)"; LANG_AR -> "الإنجليزية (English)"; else -> "English" }
      "bengali" -> when (lang) { LANG_BN -> "বাংলা (Bengali)"; LANG_AR -> "البنغالية (বাংলা)"; else -> "Bengali (বাংলা)" }
      "arabic" -> when (lang) { LANG_BN -> "আরবি (Arabic)"; LANG_AR -> "العربية (Arabic)"; else -> "Arabic (العربية)" }
      "select_language_title" -> when (lang) { LANG_BN -> "অ্যাপের ভাষা নির্বাচন করুন"; LANG_AR -> "اختر لغة التطبيق"; else -> "Select App Language" }
      "language_note" -> when (lang) {
        LANG_BN -> "ভাষা পরিবর্তন করলে অ্যাপ এবং নোটিফিকেশনের ভাষাও পরিবর্তিত হবে।"
        LANG_AR -> "سيؤدي تغيير اللغة أيضًا إلى تحديث لغة الإشعارات والتنبيهات."
        else -> "Changing the language also updates all future prayer notifications."
      }
      "sync_now" -> when (lang) { LANG_BN -> "এখনই সিঙ্ক করুন"; LANG_AR -> "مزامنة الآن"; else -> "Sync Schedule Now" }
      "last_synced" -> when (lang) { LANG_BN -> "সর্বশেষ সিঙ্ক"; LANG_AR -> "آخر مزامنة"; else -> "Last synced" }

      // Hero tags & labels
      "current_prayer_tag" -> when (lang) { LANG_BN -> "চলতি সালাত"; LANG_AR -> "الصلاة الحالية"; else -> "CURRENT PRAYER" }
      "upcoming_prayer_tag" -> when (lang) { LANG_BN -> "পরবর্তী সালাত • শীঘ্রই"; LANG_AR -> "الصلاة القادمة • قريباً"; else -> "UPCOMING PRAYER • SOON" }
      "forbidden_time_tag" -> when (lang) { LANG_BN -> "নিষিদ্ধ সময় • সালাত নিষেধ"; LANG_AR -> "وقت كراهة • محظور"; else -> "FORBIDDEN TIME • PROHIBITED" }
      "prohibited_now_sub" -> when (lang) {
        LANG_BN -> "বর্তমানে সকল প্রকার সালাত আদায় নিষিদ্ধ"
        LANG_AR -> "تُنهى الصلاة في هذا الوقت"
        else -> "Prayers (Fard & Nafl) prohibited now"
      }
      "qibla" -> when (lang) { LANG_BN -> "কিবলা"; LANG_AR -> "القبلة"; else -> "Qibla" }
      "upcoming_prefix" -> when (lang) { LANG_BN -> "পরবর্তী: "; LANG_AR -> "القادمة: "; else -> "Upcoming: " }
      "current_prefix" -> when (lang) { LANG_BN -> "চলতি: "; LANG_AR -> "الحالية: "; else -> "Current: " }
      "in_prefix" -> when (lang) { LANG_BN -> "বাকি "; LANG_AR -> "خلال "; else -> "in " }
      "ending_soon" -> when (lang) { LANG_BN -> "ওয়াক্ত শেষ হতে চলেছে"; LANG_AR -> "ينتهي قريباً"; else -> "Ending soon" }
      "pray_soon" -> when (lang) { LANG_BN -> "দ্রুত আদায় করুন"; LANG_AR -> "صَلِّ قريباً"; else -> "Pray soon" }
      "time_remaining" -> when (lang) { LANG_BN -> "অবশিষ্ট সময়"; LANG_AR -> "الوقت المتبقي"; else -> "Time Remaining" }

      // Sections & Cards
      "obligatory_prayers_title" -> when (lang) { LANG_BN -> "ফরজ সালাতসমূহ"; LANG_AR -> "الصلوات المفروضة"; else -> "Obligatory Prayers (Fard)" }
      "tap_bell_hint" -> when (lang) { LANG_BN -> "অ্যালার্ট সেট করতে ঘণ্টা চাপুন"; LANG_AR -> "اضغط على الجرس لتفعيل التنبيه"; else -> "Tap bell to toggle alert" }
      "solar_transitions_title" -> when (lang) { LANG_BN -> "সূর্যোদয় ও সূর্যাস্ত"; LANG_AR -> "الشروق والغروب"; else -> "Solar Transitions" }
      "solar_transitions_subtitle" -> when (lang) { LANG_BN -> "দিগন্তে জ্যোতির্বিজ্ঞানিক সৌর অবস্থান"; LANG_AR -> "أوقات حركة الشمس في الأفق"; else -> "Astronomical horizon timings" }
      "sun_schedule_badge" -> when (lang) { LANG_BN -> "সৌর সময়সূচি"; LANG_AR -> "مواقيت الشمس"; else -> "Sun Schedule" }
      "live_sun_position" -> when (lang) { LANG_BN -> "লাইভ সূর্যের অবস্থান"; LANG_AR -> "موقع الشمس الحي"; else -> "Live Sun Position" }
      "live_sun_section_title" -> when (lang) { LANG_BN -> "লাইভ সূর্যের অবস্থান ও গতিপথ"; LANG_AR -> "موقع الشمس ومسارها الحي"; else -> "Live Sun Location & Solar Path" }
      "live_sun_section_subtitle" -> when (lang) { LANG_BN -> "দিগন্তে সূর্যের রিয়েল-টাইম অবস্থান ও নিষিদ্ধ সময়"; LANG_AR -> "الموقع المباشر للشمس في الأفق وأوقات الكراهة"; else -> "Real-time solar position & forbidden intervals" }
      "sun_above_horizon" -> when (lang) { LANG_BN -> "সূর্য দিগন্তের উপরে"; LANG_AR -> "الشمس فوق الأفق"; else -> "Sun above horizon" }
      "sun_below_horizon" -> when (lang) { LANG_BN -> "সূর্য দিগন্তের নিচে (রাত্রি)"; LANG_AR -> "الشمس تحت الأفق (ليلاً)"; else -> "Sun below horizon (Night)" }
      "horizon_line" -> when (lang) { LANG_BN -> "দিগন্তরেখা"; LANG_AR -> "خط الأفق"; else -> "Horizon" }
      "solar_noon_zawal" -> when (lang) { LANG_BN -> "দ্বিপ্রহর (জাওয়াল)"; LANG_AR -> "زوال الشمس"; else -> "Solar Noon (Zawal)" }
      "sun_altitude" -> when (lang) { LANG_BN -> "উন্নতি কোণ"; LANG_AR -> "زاوية الارتفاع"; else -> "Altitude" }
      "elapsed" -> when (lang) { LANG_BN -> "অতিবাহিত"; LANG_AR -> "مضى"; else -> "elapsed" }
      "night_until_sunrise" -> when (lang) { LANG_BN -> "সূর্যোদয় পর্যন্ত বাকি"; LANG_AR -> "حتى الشروق"; else -> "until sunrise" }
      "daylight_remaining" -> when (lang) { LANG_BN -> "অবশিষ্ট দিবালোক"; LANG_AR -> "ضوء النهار المتبقي"; else -> "Daylight Remaining" }
      "day_length" -> when (lang) { LANG_BN -> "দিবালোকের দৈর্ঘ্য"; LANG_AR -> "طول النهار"; else -> "Day Length" }
      "solar_noon" -> when (lang) { LANG_BN -> "দ্বিপ্রহর (সৌর দুপুর)"; LANG_AR -> "منتصف النهار"; else -> "Solar Noon" }
      "sun_up" -> when (lang) { LANG_BN -> "সূর্য দৃশ্যমান"; LANG_AR -> "الشمس طالعة"; else -> "Daylight" }
      "night_time" -> when (lang) { LANG_BN -> "রাত্রি"; LANG_AR -> "الليل"; else -> "Night" }
      "sunrise" -> when (lang) { LANG_BN -> "সূর্যোদয়"; LANG_AR -> "الشروق"; else -> "Sunrise" }
      "sunset" -> when (lang) { LANG_BN -> "সূর্যাস্ত"; LANG_AR -> "الغروب"; else -> "Sunset" }
      "voluntary_prayers_title" -> when (lang) { LANG_BN -> "নফল সালাত"; LANG_AR -> "صلاة التطوع والنوافل"; else -> "Voluntary Prayers (Nawafil)" }
      "voluntary_prayers_subtitle" -> when (lang) { LANG_BN -> "ইশরাক, চাশত (দুহা) ও তাহাজ্জুদ"; LANG_AR -> "الإشراق والضحى والتهجد"; else -> "Ishraq, Duha & Tahajjud" }
      "sunnah_badge" -> when (lang) { LANG_BN -> "সুন্নত"; LANG_AR -> "سنة"; else -> "Sunnah" }
      "forbidden_prayers_title" -> when (lang) { LANG_BN -> "সালাত আদায় নিষিদ্ধ সময়"; LANG_AR -> "أوقات كراهة الصلاة"; else -> "Forbidden Prayer Times" }
      "forbidden_prayers_subtitle" -> when (lang) {
        LANG_BN -> "এই ৩টি সৌর সময়ে সকল প্রকার নফল ও সাধারণ সালাত আদায় নিষিদ্ধ:"
        LANG_AR -> "تُكره صلاة النوافل في هذه الأوقات الثلاثة:"
        else -> "Voluntary (Nafl) prayers are strictly prohibited during these 3 solar intervals:"
      }
      "prohibited_now" -> when (lang) { LANG_BN -> "এখন সালাত নিষেধ"; LANG_AR -> "محظورة الآن"; else -> "PROHIBITED NOW" }

      // Badges and status
      "now_badge" -> when (lang) { LANG_BN -> "এখন"; LANG_AR -> "الآن"; else -> "NOW" }
      "next_badge" -> when (lang) { LANG_BN -> "পরবর্তী"; LANG_AR -> "التالي"; else -> "NEXT" }
      "current_badge" -> when (lang) { LANG_BN -> "চলতি"; LANG_AR -> "الحالي"; else -> "CURRENT" }
      "makruh_badge" -> when (lang) { LANG_BN -> "মাকরূহ"; LANG_AR -> "مكروه"; else -> "Makruh" }
      "makruh_soon_badge" -> when (lang) { LANG_BN -> "⏰ শীঘ্রই মাকরূহ • দ্রুত পড়ুন"; LANG_AR -> "⏰ يقترب وقت الكراهة • صلِّ الآن"; else -> "⏰ Makruh Soon • Pray Soon" }
      "pray_soon_badge" -> when (lang) { LANG_BN -> "দ্রুত পড়ুন"; LANG_AR -> "صلِّ الآن"; else -> "Pray Soon" }
      "makruh_time_label" -> when (lang) { LANG_BN -> "মাকরূহ:"; LANG_AR -> "المكروه:"; else -> "Makruh:" }
      "passed_label" -> when (lang) { LANG_BN -> "ওয়াক্ত অতিক্রান্ত"; LANG_AR -> "مضت"; else -> "Passed" }
      "passed_prefix" -> when (lang) { LANG_BN -> "অতিক্রান্ত • "; LANG_AR -> "مضت • "; else -> "Passed • " }
      "current_prayer_prefix" -> when (lang) { LANG_BN -> "চলতি ওয়াক্ত • "; LANG_AR -> "الوقت الحالي • "; else -> "Current Prayer • " }
      "ends_at_label" -> when (lang) { LANG_BN -> "শেষ:"; LANG_AR -> "ينتهي:"; else -> "Ends:" }
      "ends_at_prefix" -> when (lang) { LANG_BN -> "শেষ • "; LANG_AR -> "ينتهي • "; else -> "Ends • " }
      "isha_makruh_hero" -> when (lang) { LANG_BN -> "পাশাপাশি এশা (মাকরূহ)"; LANG_AR -> "وأيضاً العشاء (مكروه)"; else -> "Also Isha (Makruh)" }
      "isha_makruh_soon_hero" -> when (lang) { LANG_BN -> "• ⏳ দ্রুত পড়ুন: মাকরূহ শুরু হবে %s-এ"; LANG_AR -> "• ⏳ بادر بالصلاة: تبدأ الكراهة الساعة %s"; else -> "• ⏳ Pray Soon: Makruh begins at %s" }
      "isha_makruh_desc" -> when (lang) { LANG_BN -> "মধ্যরাতের পর এশার ওয়াক্ত মাকরূহ কিন্তু ফজর পর্যন্ত আদায় করা যাবে"; LANG_AR -> "وقت العشاء مكروه بعد منتصف الليل ولكن يصح أداؤها حتى الفجر"; else -> "Isha is valid until Fajr, but delayed past Islamic midnight is Makruh" }
      "isha_makruh_soon_desc" -> when (lang) { LANG_BN -> "ইসলামিক মধ্যরাতে (%s) মাকরূহ ওয়াক্ত শুরু। উত্তম সময় শেষ হওয়ার পূর্বেই দ্রুত আদায় করে নিন।"; LANG_AR -> "يبدأ وقت الكراهة عند منتصف الليل الإسلامي (%s). بادر بالصلاة قبل خروج وقت الاختيار."; else -> "Makruh begins at Islamic midnight (%s). Pray soon before preferred time ends." }
      "isha_makruh_active_desc" -> when (lang) { LANG_BN -> "বর্তমানে মাকরূহ সময়ে রয়েছে (%s-এর পর)। বিলম্ব না করে ফজরের পূর্বেই আদায় করে নিন।"; LANG_AR -> "الوقت الآن مكروه (بعد %s). صلِّ قبل طلوع الفجر دون تأخير."; else -> "Currently in Makruh time (past %s). Pray before Fajr without further delay." }
      "asr_makruh_hero" -> when (lang) { LANG_BN -> "পাশাপাশি আসর (মাকরূহ)"; LANG_AR -> "وأيضاً العصر (مكروه)"; else -> "Also Asr (Makruh)" }
      "asr_makruh_soon_hero" -> when (lang) { LANG_BN -> "• ⏳ দ্রুত পড়ুন: মাকরূহ শুরু হবে %s-এ"; LANG_AR -> "• ⏳ بادر بالصلاة: تبدأ الكراهة الساعة %s"; else -> "• ⏳ Pray Soon: Makruh begins at %s" }
      "asr_makruh_desc" -> when (lang) { LANG_BN -> "সূর্যাস্ত বিরতিতে আসরের ওয়াক্ত মাকরূহ কিন্তু মাগরিব পর্যন্ত আদায় করা যাবে"; LANG_AR -> "وقت العصر مكروه عند اصفرار الشمس والغروب ولكن يصح أداؤها حتى المغرب"; else -> "Asr is valid until Maghrib, but delayed into Sunset Transition is Makruh" }
      "asr_makruh_soon_desc" -> when (lang) { LANG_BN -> "সূর্যাস্ত বিরতিতে (%s) মাকরূহ ওয়াক্ত শুরু। উত্তম সময় শেষ হওয়ার পূর্বেই দ্রুত আদায় করে নিন।"; LANG_AR -> "يبدأ وقت الكراهة عند اصفرار الشمس (%s). بادر بالصلاة قبل خروج وقت الاختيار."; else -> "Makruh begins at Sunset Transition (%s). Pray soon before preferred time ends." }
      "asr_makruh_active_desc" -> when (lang) { LANG_BN -> "বর্তমানে মাকরূহ সময়ে রয়েছে (%s-এর পর)। বিলম্ব না করে মাগরিবের পূর্বেই আদায় করে নিন।"; LANG_AR -> "الوقت الآن مكروه (بعد %s). صلِّ قبل المغرب دون تأخير."; else -> "Currently in Makruh time (past %s). Pray before Maghrib without further delay." }

      // City Dialog
      "select_location" -> when (lang) { LANG_BN -> "শহর ও অবস্থান নির্বাচন"; LANG_AR -> "تحديد الموقع والمدينة"; else -> "Select Location" }
      "use_gps" -> when (lang) { LANG_BN -> "ফোনের লোকেশন ব্যবহার করুন (GPS)"; LANG_AR -> "استخدام موقع الهاتف (GPS)"; else -> "Use Phone Location (GPS)" }
      "auto_detect_gps" -> when (lang) { LANG_BN -> "জিপিএস দিয়ে স্বয়ংক্রিয়ভাবে শহর খুঁজুন"; LANG_AR -> "تحديد المدينة بدقة عبر GPS"; else -> "Auto-detect exact city via GPS" }
      "search_cities_placeholder" -> when (lang) { LANG_BN -> "২৭০+ বিশ্ব শহর অনুসন্ধান করুন..."; LANG_AR -> "ابحث بين ٢٧٠+ مدينة..."; else -> "Search 270+ world cities..." }
      "world_cities" -> when (lang) { LANG_BN -> "বিশ্বের শহরসমূহ"; LANG_AR -> "مدن العالم"; else -> "World Cities" }
      "filtered" -> when (lang) { LANG_BN -> "ফিল্টারকৃত"; LANG_AR -> "مصفاة"; else -> "Filtered" }
      "no_cities_found" -> when (lang) { LANG_BN -> "কোনো শহর পাওয়া যায়নি"; LANG_AR -> "لم يتم العثور على مدن"; else -> "No cities found" }

      // Important Special Prayers
      "important_prayers" -> when (lang) { LANG_BN -> "কিছু গুরুত্বপূর্ণ সালাত"; LANG_AR -> "صلوات مهمة ومأثورة"; else -> "Important Special Prayers" }
      "important_prayers_sub" -> when (lang) { LANG_BN -> "ঈদের নামায, ইস্তিখারা, সালাতুল হাজাত ও সালাতুত তাসবীহ"; LANG_AR -> "صلاة العيدين، الاستخارة، صلاة الحاجة والتسابيح"; else -> "Eid Prayer, Istikhara, Salatul Hajat & Salatut Tasbih" }

      // Hijri Calendar
      "hijri_calendar" -> when (lang) { LANG_BN -> "হিজরি ক্যালেন্ডার"; LANG_AR -> "التقويم الهجري"; else -> "Hijri Calendar" }
      "hijri_calendar_sub" -> when (lang) { LANG_BN -> "ইসলামিক দিন ও লাইভ ওয়েব সিঙ্ক"; LANG_AR -> "التقويم الإسلامي والأيام المباركة"; else -> "Islamic dates & live web sync" }
      "hijri_calendar_title" -> when (lang) { LANG_BN -> "হিজরি ক্যালেন্ডার"; LANG_AR -> "التقويم الهجري"; else -> "Hijri Calendar" }
      "hijri_calendar_subtitle" -> when (lang) { LANG_BN -> "ইসলামিক ক্যালেন্ডার ও গুরুত্বপূর্ণ দিনসমূহ"; LANG_AR -> "التقويم الإسلامي والمناسبات الدينية"; else -> "Islamic calendar & important dates" }
      "white_days" -> when (lang) { LANG_BN -> "আইয়ামে বিজ (সাদা দিনসমূহ - নফল রোজা)"; LANG_AR -> "الأيام البيض (صيام مستحب)"; else -> "Ayyam al-Beed (White Days Fasting)" }
      "moon_adjustment" -> when (lang) { LANG_BN -> "চাঁদ দেখার সমন্বয় (দিন):"; LANG_AR -> "تعديل رؤية الهلال:"; else -> "Moon Sighting Adj (days):" }
      "auto_pill" -> when (lang) { LANG_BN -> "স্বয়ংক্রিয়"; LANG_AR -> "تلقائي"; else -> "Auto" }
      "auto_moon_sighting" -> when (lang) { LANG_BN -> "লাইভ চাঁদ দেখা স্বয়ংক্রিয় সিঙ্ক"; LANG_AR -> "مزامنة رؤية الهلال الحية"; else -> "Live Moon Sighting Auto-Sync" }
      "auto_moon_sighting_desc" -> when (lang) {
        LANG_BN -> "✓ স্থানীয় চাঁদ দেখার ভিত্তিতে স্বয়ংক্রিয়ভাবে সমন্বয় করা হয়েছে"
        LANG_AR -> "✓ تم التعديل تلقائياً بناءً على رؤية الهلال المحلية"
        else -> "✓ Automatically adjusted based on local moon sighting"
      }
      "auto_moon_sighting_local_desc" -> when (lang) {
        LANG_BN -> "✓ আপনার এলাকার স্থানীয় চাঁদ দেখার তথ্য অনুযায়ী সমন্বিত"
        LANG_AR -> "✓ متزامن مع رؤية الهلال الرسمية في منطقتك"
        else -> "✓ Synced to official local moon sighting in your area"
      }
      "auto_moon_sighting_sweep_desc" -> when (lang) {
        LANG_BN -> "✓ সৌর-চক্র (সৌদি → পশ্চিম → পূর্ব) অনুযায়ী স্বয়ংক্রিয়ভাবে হিসাবকৃত"
        LANG_AR -> "✓ محسوب تلقائياً بتتابع غروب الشمس (السعودية ← الغرب ← الشرق)"
        else -> "✓ Auto-calculated via Solar-Sweep (Saudi → West → East)"
      }
      "manual_moon_sighting_desc" -> when (lang) {
        LANG_BN -> "ম্যানুয়াল সমন্বয় সক্রিয় • চাঁদ দেখার সাথে মেলাতে 'স্বয়ংক্রিয়' চাপুন"
        LANG_AR -> "التعديل اليدوي مفعّل • انقر على 'تلقائي' للمزامنة مع الهلال"
        else -> "Manual adjustment active • Tap 'Auto' to sync with local moon sighting"
      }
      "synced_live" -> when (lang) { LANG_BN -> "স্থানীয় সিঙ্ক"; LANG_AR -> "رصد محلي"; else -> "Local Sighting" }
      "synced_solar_sweep" -> when (lang) { LANG_BN -> "সৌর-চক্র সিঙ্ক"; LANG_AR -> "حساب الهلال"; else -> "Solar-Sweep" }
      "today_button" -> when (lang) { LANG_BN -> "আজ"; LANG_AR -> "اليوم"; else -> "Today" }
      "day_suffix" -> when (lang) { LANG_BN -> "হিজরি"; LANG_AR -> "هـ"; else -> "AH" }
      "gregorian" -> when (lang) { LANG_BN -> "ইংরেজি"; LANG_AR -> "ميلادي"; else -> "Gregorian" }
      "hijri" -> when (lang) { LANG_BN -> "হিজরি"; LANG_AR -> "هجري"; else -> "Hijri" }
      "hijri_tap_date_hint" -> when (lang) {
        LANG_BN -> "ঐ দিনের নামাজের সময় দেখতে যেকোনো তারিখে চেপে ধরে রাখুন"
        LANG_AR -> "اضغط مطولاً على أي تاريخ لعرض مواقيت الصلاة لذلك اليوم"
        else -> "Hold any date to view its prayer times"
      }
      "hijri_day_prayers_title" -> when (lang) {
        LANG_BN -> "দিনের নামাজের সময়সূচি"
        LANG_AR -> "مواقيت الصلاة لليوم"
        else -> "Day Prayer Schedule"
      }
      "hijri_offline_zero_storage" -> when (lang) {
        LANG_BN -> "অফলাইন গণনা • কোনো স্টোরেজ খরচ হয়নি"
        LANG_AR -> "حساب فوري بدون إنترنت • لا يستهلك مساحة"
        else -> "Calculated offline • Zero storage used"
      }
      "hijri_saved_schedule_badge" -> when (lang) {
        LANG_BN -> "সংরক্ষিত সময়সূচি"
        LANG_AR -> "من الجدول المحفوظ"
        else -> "Saved schedule"
      }
      "hijri_voluntary_times" -> when (lang) {
        LANG_BN -> "নফল ও সুন্নত সময়"
        LANG_AR -> "النوافل والسنن"
        else -> "Voluntary & Sunnah"
      }
      "hijri_makruh_forbidden" -> when (lang) {
        LANG_BN -> "মাকরূহ ও নিষিদ্ধ সময়"
        LANG_AR -> "أوقات الكراهة والنهي"
        else -> "Makruh & Forbidden"
      }
      "hijri_islamic_midnight" -> when (lang) {
        LANG_BN -> "ইসলামিক মধ্যরাত (এশা মাকরূহ)"
        LANG_AR -> "منتصف الليل (كراهة العشاء)"
        else -> "Islamic Midnight (Isha Makruh)"
      }
      "hijri_asr_makruh_sunset" -> when (lang) {
        LANG_BN -> "সূর্যাস্ত বিরতি (আসর মাকরূহ)"
        LANG_AR -> "اصفرار الشمس (كراهة العصر)"
        else -> "Sunset Transition (Asr Makruh)"
      }
      "hijri_view_prayers_btn" -> when (lang) {
        LANG_BN -> "নামাজের সময় দেখুন"
        LANG_AR -> "عرض مواقيت الصلاة"
        else -> "View Prayer Times"
      }
      "close_button" -> when (lang) {
        LANG_BN -> "বন্ধ করুন"
        LANG_AR -> "إغلاق"
        else -> "Close"
      }
      "customize_widget" -> when (lang) {
        LANG_BN -> "উইজেট কাস্টমাইজ করুন"
        LANG_AR -> "تخصيص الأداة"
        else -> "Customize Widget"
      }
      "hijri_widget_customizer_title" -> when (lang) {
        LANG_BN -> "হিজরি উইজেট কাস্টমাইজার"
        LANG_AR -> "تخصيص أداة التاريخ الهجري"
        else -> "Customize Hijri Widget"
      }
      "hijri_widget_customizer_sub" -> when (lang) {
        LANG_BN -> "ব্যাকগ্রাউন্ড, রঙ, লেআউট ও ভাষা পরিবর্তন করুন"
        LANG_AR -> "تعديل الخلفية واللون ونمط التخطيط واللغة"
        else -> "Adjust background, font color, layout & language"
      }
      "hijri_widget_preview_label" -> when (lang) {
        LANG_BN -> "লাইভ প্রিভিউ"
        LANG_AR -> "معاينة مباشرة"
        else -> "Live Preview"
      }
      "hijri_widget_wallpaper_toggle" -> when (lang) {
        LANG_BN -> "ওয়ালপেপার মোড"
        LANG_AR -> "خلفية المعاينة"
        else -> "Wallpaper Backdrop"
      }
      "hijri_widget_transparent_label" -> when (lang) {
        LANG_BN -> "স্বচ্ছ ব্যাকগ্রাউন্ড (শুধু তারিখ)"
        LANG_AR -> "خلفية شفافة (التاريخ فقط)"
        else -> "Transparent Background (Date Only)"
      }
      "hijri_widget_transparent_desc" -> when (lang) {
        LANG_BN -> "কার্ডের ব্যাকগ্রাউন্ড সরিয়ে শুধু হিজরি ও ইংরেজি তারিখ দেখান"
        LANG_AR -> "إزالة خلفية البطاقة وإظهار التاريخ مباشرة على الشاشة"
        else -> "Remove card frame and keep only the clean date text"
      }
      "hijri_widget_font_color_label" -> when (lang) {
        LANG_BN -> "ফন্টের রঙ নির্বাচন স্লাইডার"
        LANG_AR -> "شريط اختيار لون الخط"
        else -> "Font Color Slider"
      }
      "hijri_widget_layout_style_label" -> when (lang) {
        LANG_BN -> "তারিখ দেখানোর ধরন (লেআউট স্টাইল)"
        LANG_AR -> "نمط تخطيط التاريخ"
        else -> "Date Layout Style"
      }
      "hijri_widget_font_style_label" -> when (lang) {
        LANG_BN -> "ফন্টের ধরন (ফন্ট স্টাইল)"
        LANG_AR -> "نوع الخط"
        else -> "Font Style"
      }
      "hijri_widget_language_label" -> when (lang) {
        LANG_BN -> "উইজেটের ভাষা"
        LANG_AR -> "لغة الأداة"
        else -> "Widget Language"
      }
      "hijri_widget_save_apply" -> when (lang) {
        LANG_BN -> "সংরক্ষণ ও প্রয়োগ করুন"
        LANG_AR -> "حفظ وتطبيق التغييرات"
        else -> "Save & Apply Changes"
      }
      "hijri_widget_saved_msg" -> when (lang) {
        LANG_BN -> "হিজরি উইজেট কাস্টমাইজেশন আপডেট হয়েছে!"
        LANG_AR -> "تم تحديث تصميم أداة التاريخ الهجري!"
        else -> "Hijri Date widget updated!"
      }
      "hijri_widget_manual_guide" -> when (lang) {
        LANG_BN -> "হোম স্ক্রিনের ফাঁকা জায়গায় চেপে ধরে 'Hijri Date' উইজেটটি যুক্ত করুন"
        LANG_AR -> "اضغط مطولاً على الشاشة الرئيسية لإضافة أداة 'Hijri Date'"
        else -> "Long press on your home screen and add the 'Hijri Date' widget"
      }

      // Qibla Dialog
      "qibla_compass_title" -> when (lang) { LANG_BN -> "কিবলার দিক ও কাবার কম্পাস"; LANG_AR -> "اتجاه القبلة والبوصلة"; else -> "Qibla Direction & Kaaba Compass" }
      "facing_qibla" -> when (lang) { LANG_BN -> "✓ আপনি কাবার মুখোমুখি আছেন!"; LANG_AR -> "✓ أنت تواجه القبلة الآن!"; else -> "✓ You are facing the Kaaba!" }
      "turn_towards_arrow" -> when (lang) { LANG_BN -> "তীর চিহ্নের দিকে মোবাইল ঘুরান"; LANG_AR -> "أدر الهاتف باتجاه السهم"; else -> "Turn towards the green pointer" }
      "kaaba" -> when (lang) { LANG_BN -> "কাবা"; LANG_AR -> "الكعبة"; else -> "KAABA" }
      "heading" -> when (lang) { LANG_BN -> "দিক"; LANG_AR -> "الاتجاه"; else -> "Heading" }
      "qibla_angle" -> when (lang) { LANG_BN -> "কিবলার কোণ"; LANG_AR -> "زاوية القبلة"; else -> "Qibla Angle" }
      "distance_kaaba" -> when (lang) { LANG_BN -> "কাবা থেকে দূরত্ব"; LANG_AR -> "المسافة إلى الكعبة"; else -> "Distance to Kaaba" }
      "from_north" -> when (lang) { LANG_BN -> "উত্তর দিক থেকে"; LANG_AR -> "من الشمال"; else -> "from North" }
      "km" -> when (lang) { LANG_BN -> "কিমি"; LANG_AR -> "كم"; else -> "km" }
      "qibla_instructions" -> when (lang) {
        LANG_BN -> "মোবাইল সোজা ধরে তীর চিহ্নের সাথে সামঞ্জস্য করুন।"
        LANG_AR -> "أمسك هاتفك بشكل أفقي حتى يشير السهم إلى الأعلى."
        else -> "Hold your phone flat and turn until the arrow aligns with the top."
      }

      // Permissions & Updates
      "gps_location_access" -> when (lang) { LANG_BN -> "জিপিএস লোকেশন অনুমতি"; LANG_AR -> "إذن الوصول للموقع (GPS)"; else -> "GPS Location Access" }
      "gps_permission_desc" -> when (lang) {
        LANG_BN -> "স্বয়ংক্রিয়ভাবে শহর সনাক্ত করতে এবং সঠিক নামাজের সময় পেতে লোকেশন অনুমতি দিন।"
        LANG_AR -> "اسمح بالوصول إلى الموقع لتحديد مدينتك وحساب مواقيت الصلاة بدقة."
        else -> "Allow location access to automatically determine your city and compute exact prayer times via GPS."
      }
      "enable_gps_button" -> when (lang) { LANG_BN -> "জিপিএস চালু করুন"; LANG_AR -> "تفعيل موقع GPS"; else -> "Enable GPS Location" }
      "notif_permission_needed" -> when (lang) { LANG_BN -> "নোটিফিকেশন অনুমতি প্রয়োজন"; LANG_AR -> "إذن الإشعارات مطلوب"; else -> "Notification Permission Needed" }
      "notif_permission_desc" -> when (lang) {
        LANG_BN -> "সঠিক সময়ে নামাজের অ্যালার্ট পেতে নোটিফিকেশন অনুমতি প্রদান করুন।"
        LANG_AR -> "اسمح بالإشعارات لتصلك تنبيهات الصلاة بدقة في وقتها."
        else -> "Allow notifications so exact prayer alerts can be delivered on time."
      }
      "exact_alarm_permission_needed" -> when (lang) {
        LANG_BN -> "সঠিক সময়ের অ্যালার্ম অনুমতি প্রয়োজন"
        LANG_AR -> "مطلوب إذن المنبهات الدقيقة"
        else -> "Exact Alarm Permission Needed"
      }
      "exact_alarm_permission_desc" -> when (lang) {
        LANG_BN -> "কোনো নামাজের অ্যালার্ট যেন মিস বা দেরি না হয়, সেজন্য অ্যালার্ম ও রিমাইন্ডার অনুমতি চালু করুন।"
        LANG_AR -> "فعّل إذن المنبهات والتذكيرات لضمان عدم تفويت أو تأخير أي إشعار صلاة."
        else -> "Allow Alarms & Reminders so prayer notifications fire on the exact second without system delay."
      }
      "exact_alarm_permission_btn" -> when (lang) {
        LANG_BN -> "অ্যালার্ম চালু করুন"
        LANG_AR -> "تفعيل المنبهات"
        else -> "Allow Exact Alarms"
      }
      "grant_permission" -> when (lang) { LANG_BN -> "অনুমতি দিন"; LANG_AR -> "منح الإذن"; else -> "Grant Permission" }
      "update_available_title" -> when (lang) { LANG_BN -> "নতুন আপডেট উপলভ্য"; LANG_AR -> "تحديث جديد متوفر"; else -> "Update Available" }
      "update_available_desc" -> when (lang) {
        LANG_BN -> "GitHub-এ নতুন রিলিজ রয়েছে। আপডেট করতে ট্যাপ করুন।"
        LANG_AR -> "يتوفر إصدار جديد على GitHub. انقر للتحديث والاطلاع على الملاحظات."
        else -> "A new release is available on GitHub. Tap to view notes & install."
      }
      "update_now" -> when (lang) { LANG_BN -> "এখনই আপডেট করুন"; LANG_AR -> "تحديث الآن"; else -> "Update Now" }
      "view_notes" -> when (lang) { LANG_BN -> "রিলিজ নোট"; LANG_AR -> "عرض الملاحظات"; else -> "View Notes" }
      "report_bug" -> when (lang) { LANG_BN -> "বাগ বা সমস্যা রিপোর্ট করুন"; LANG_AR -> "الإبلاغ عن خطأ"; else -> "Report a bug" }
      "report_bug_sub" -> when (lang) { LANG_BN -> "মতামত জানান বা সমস্যা রিপোর্ট করুন"; LANG_AR -> "شاركنا رأيك أو أبلغ عن مشكلة"; else -> "Share feedback or report an issue" }

      // Testing verification section
      "verify_notif_title" -> when (lang) { LANG_BN -> "ব্যাকগ্রাউন্ড-মুক্ত নোটিফিকেশন পরীক্ষা"; LANG_AR -> "اختبار إشعارات توفير البطارية"; else -> "Verify Background-Free Notifications" }
      "verify_notif_desc" -> when (lang) {
        LANG_BN -> "অ্যাপ ব্যাকগ্রাউন্ডে চালু না রেখেও সময়মতো নোটিফিকেশন আসা নিশ্চিত করুন:"
        LANG_AR -> "تأكد من وصول الإشعارات في وقتها دون تشغيل التطبيق في الخلفية:"
        else -> "Verify that notifications trigger on time without requiring the app to run in the background:"
      }
      "instant_alert_btn" -> when (lang) { LANG_BN -> "তাৎক্ষণিক অ্যালার্ট"; LANG_AR -> "تنبيه فوري"; else -> "Instant Alert" }
      "alarm_10s_btn" -> when (lang) { LANG_BN -> "১০ সে. অ্যালার্ম (অ্যাপ বন্ধ করুন)"; LANG_AR -> "منبه ١٠ ثوانٍ (اخرج)"; else -> "10s Alarm (Exit App)" }
      "test_flip_mode" -> when (lang) { LANG_BN -> "'আসন্ন সালাত' মোড টেস্ট"; LANG_AR -> "اختبار وضع اقتراب الصلاة"; else -> "Test 'Approaching Prayer' Flip Mode" }
      "reset_realtime_mode" -> when (lang) { LANG_BN -> "রিয়েল-টাইম মোডে ফিরুন"; LANG_AR -> "العودة للوضع المباشر"; else -> "Reset to Real-time View Mode" }

      // Battery card
      "battery_arch_title" -> when (lang) { LANG_BN -> "ব্যাটারি অপ্টিমাইজেশন প্রযুক্তি"; LANG_AR -> "معمارية توفير البطارية"; else -> "Battery Optimization Architecture" }
      "battery_bullet_1_title" -> when (lang) { LANG_BN -> "অ্যাপ ব্যাকগ্রাউন্ডে চালু থাকে না"; LANG_AR -> "التطبيق لا يعمل في الخلفية"; else -> "App Not Running in Background" }
      "battery_bullet_1_desc" -> when (lang) {
        LANG_BN -> "অ্যাপ বন্ধ করলে কোনো ব্যাকগ্রাউন্ড সার্ভিস চালু থাকে না। ফলে ব্যাটারি খরচ শূন্য।"
        LANG_AR -> "يغلق التطبيق بالكامل بدون خدمات خلفية أو استهلاك للبطارية."
        else -> "The app closes cleanly. Zero background services or persistent wake locks."
      }
      "battery_bullet_2_title" -> when (lang) { LANG_BN -> "অ্যান্ড্রয়েড অ্যালার্ম ম্যানেজার"; LANG_AR -> "منبه النظام الدقيق"; else -> "Android AlarmManager" }
      "battery_bullet_2_desc" -> when (lang) {
        LANG_BN -> "শুধুমাত্র সঠিক সময়ে অ্যান্ড্রয়েড সিস্টেম কর্তৃক অ্যালার্ম ট্রিগার হয়।"
        LANG_AR -> "يستخدم جدولة النظام الدقيقة لإيقاظ التنبيه في وقته بالضبط."
        else -> "Uses exact system-level alarms to wake only at the precise second of prayer."
      }
      "battery_bullet_3_title" -> when (lang) { LANG_BN -> "অফলাইন লোকাল ডাটাবেস"; LANG_AR -> "قاعدة بيانات محلية تعمل بدون إنترنت"; else -> "Offline Local Database" }
      "battery_bullet_3_desc" -> when (lang) {
        LANG_BN -> "নামাজের সময়সূচি লোকাল ডিভাইসে সংরক্ষিত থাকে, ইন্টারনেটের ব্যাটারি অপচয় হয় না।"
        LANG_AR -> "المواقيت مخزنة محلياً لتوفير الاتصال المستمر بالإنترنت."
        else -> "Prayer schedules cached locally in Room for battery-efficient zero-network wakeups."
      }
      "battery_bullet_4_title" -> when (lang) { LANG_BN -> "ইন্টারনেট পেলেই তাৎক্ষণিক আপডেট"; LANG_AR -> "تحديث فوري عند توفر الإنترنت"; else -> "Instant Update on Internet" }
      "battery_bullet_4_desc" -> when (lang) {
        LANG_BN -> "যারা সবসময় অনলাইনে থাকেন না, তাদের সুবিধার্থে ইন্টারনেট সংযোগ পাওয়ার সাথে সাথেই অ্যাপটি স্বয়ংক্রিয়ভাবে ক্লাউড থেকে সর্বশেষ সঠিক সময়সূচী আপডেট করে নেয়।"
        LANG_AR -> "للذين لا يتصلون بالإنترنت دائماً، يتم تحديث مواقيت الصلاة فور اتصال الجهاز بالإنترنت مباشرة وتلقائياً."
        else -> "For users who are not online all the time, timings are refreshed immediately and automatically as soon as internet connectivity is detected."
      }

      // Network & Offline / Online Status
      "internet_restored_updated" -> when (lang) {
        LANG_BN -> "ইন্টারনেট সংযোগ পাওয়া গেছে: নামাজের সময়সূচী তাৎক্ষণিকভাবে ক্লাউড থেকে আপডেট করা হয়েছে!"
        LANG_AR -> "تم الاتصال بالإنترنت: تم تحديث مواقيت الصلاة فوراً من السحابة!"
        else -> "Internet connected: Prayer timings updated immediately from cloud!"
      }
      "offline_badge" -> when (lang) { LANG_BN -> "অফলাইন"; LANG_AR -> "بدون إنترنت"; else -> "Offline" }
      "offline_mode_badge" -> when (lang) { LANG_BN -> "অফলাইন মোড"; LANG_AR -> "وضع بدون إنترنت"; else -> "Offline Mode" }
      "offline_mode_hint" -> when (lang) { LANG_BN -> "ইন্টারনেট পেলে স্বয়ংক্রিয়ভাবে আপডেট হবে"; LANG_AR -> "يتم التحديث تلقائياً فور توفر الإنترنت"; else -> "Auto-updates immediately upon internet connection" }
      "online_mode_badge" -> when (lang) { LANG_BN -> "অনলাইন মোড (ক্লাউড সিঙ্ক)"; LANG_AR -> "متصل بالإنترنت (محدث)"; else -> "Online Mode (Cloud Synced)" }
      "cloud_sync_active" -> when (lang) { LANG_BN -> "ক্লাউড সিঙ্ক সক্রিয়"; LANG_AR -> "محدث عبر السحابة"; else -> "Cloud Synced" }

      // Ramadan Iftar & Suhoor Section
      "ramadan_iftar_suhoor_title" -> when (lang) { LANG_BN -> "পবিত্র মাহে রমজান"; LANG_AR -> "شهر رمضان المبارك"; else -> "Holy Ramadan" }
      "ramadan_today_schedule" -> when (lang) { LANG_BN -> "ইফতার ও সাহরি সময়সূচী"; LANG_AR -> "مواقيت الإفطار والسحور"; else -> "Iftar & Suhoor Schedule" }
      "day_before_ramadan_notice" -> when (lang) {
        LANG_BN -> "আগামীকাল থেকে পবিত্র মাহে রমজান শুরু (ইনশাআল্লাহ)"
        LANG_AR -> "غداً أول أيام شهر رمضان المبارك إن شاء الله"
        else -> "Holy Ramadan begins tomorrow (Insha'Allah)"
      }
      "ramadan_day_prefix" -> when (lang) { LANG_BN -> "রমজান"; LANG_AR -> "رمضان"; else -> "Ramadan" }
      "suhoor_end_label" -> when (lang) { LANG_BN -> "সাহরির শেষ সময়"; LANG_AR -> "نهاية وقت السحور"; else -> "Suhoor Ends" }
      "suhoor_desc" -> when (lang) { LANG_BN -> "ফজরের ওয়াক্ত শুরু (ইমসাক)"; LANG_AR -> "أذان الفجر (الإمساك)"; else -> "Fajr dawn begins (Imsak)" }
      "iftar_label" -> when (lang) { LANG_BN -> "ইফতারের সময়"; LANG_AR -> "موعد الإفطار"; else -> "Iftar Time" }
      "iftar_desc" -> when (lang) { LANG_BN -> "মাগরিবের সূর্যাস্তের সময়"; LANG_AR -> "غروب الشمس وأذان المغرب"; else -> "At Maghrib sunset" }
      "suhoor_countdown_label" -> when (lang) { LANG_BN -> "সাহরি শেষ হতে বাকি"; LANG_AR -> "المتبقي لانتهاء السحور"; else -> "Suhoor ends in" }
      "iftar_countdown_label" -> when (lang) { LANG_BN -> "ইফতার হতে বাকি"; LANG_AR -> "المتبقي لموعد الإفطار"; else -> "Iftar in" }
      "suhoor_time_active" -> when (lang) { LANG_BN -> "সাহরির সময় চলছে"; LANG_AR -> "وقت السحور جارٍ الآن"; else -> "Suhoor Time Active" }
      "fasting_active" -> when (lang) { LANG_BN -> "রোযার সময় চলছে"; LANG_AR -> "الصيام جارٍ الآن"; else -> "Fasting in Progress" }
      "iftar_time_active" -> when (lang) { LANG_BN -> "ইফতারের সময় হয়েছে!"; LANG_AR -> "حان موعد الإفطار!"; else -> "Time for Iftar!" }
      "suhoor_ended_badge" -> when (lang) { LANG_BN -> "সাহরি সমাপ্ত"; LANG_AR -> "انتهى السحور"; else -> "Suhoor Ended" }
      "iftar_completed_badge" -> when (lang) { LANG_BN -> "ইফতার সম্পন্ন"; LANG_AR -> "تم الإفطار"; else -> "Iftar Done" }
      "iftar_dua_title" -> when (lang) { LANG_BN -> "ইফতারের দোয়া"; LANG_AR -> "دعاء الإفطار المأثور"; else -> "Iftar Dua" }
      "iftar_dua_arabic" -> "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ"
      "iftar_dua_meaning" -> when (lang) {
        LANG_BN -> "পিপাসা দূরীভূত হলো, শিরা-উপশিরা সিক্ত হলো এবং ইনশাআল্লাহ সওয়াব নির্ধারিত হলো। (আবু দাউদ ২৩৫৭)"
        LANG_AR -> "ذهب العطش، وابتلت العروق بالماء، وثبت الثواب عند الله تعالى (أبو داود)."
        else -> "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills. (Abu Dawud)"
      }
      "ramadan_notif_hint" -> when (lang) {
        LANG_BN -> "২টি পূর্ব সতর্কবার্তা: সাহরির শেষ সময় আসন্ন (~১৫ মি.) এবং ইফতার আসন্ন (~১৪ মি.)"
        LANG_AR -> "تنبيهان مسبقان: قرب انتهاء السحور (~١٥ د) وقرب الإفطار (~١٤ د)"
        else -> "2 advance alerts: Suhoor ending soon (~15m) & Iftar approaching soon (~14m)"
      }
      "preview_ramadan_toggle" -> when (lang) {
        LANG_BN -> "রমজান মোড প্রিভিউ টেস্ট"
        LANG_AR -> "معاينة وضع رمضان"
        else -> "Preview Ramadan Mode"
      }
      "test_suhoor_notification" -> when (lang) {
        LANG_BN -> "সাহরি টেস্ট অ্যালার্ট"
        LANG_AR -> "تجربة إشعار السحور"
        else -> "Test Suhoor Alert"
      }
      "test_iftar_notification" -> when (lang) {
        LANG_BN -> "ইফতার টেস্ট অ্যালার্ট"
        LANG_AR -> "تجربة إشعار الإفطار"
        else -> "Test Iftar Alert"
      }
      "eid_mubarak_greeting" -> when (lang) {
        LANG_BN -> "🌙 ঈদ মোবারক! তাক্বাব্বালাল্লাহু মিন্না ওয়া মিনকুম।"
        LANG_AR -> "🌙 عيد فطر مبارك! تقبل الله منا ومنكم صالح الأعمال."
        else -> "🌙 Eid Mubarak! Taqabbal Allahu minna wa minkum."
      }

      // Local Mosque Prayer Timings
      "local_prayer_timings" -> when (lang) {
        LANG_BN -> "মসজিদের জামাতের সময়সূচী"
        LANG_AR -> "مواقيت صلاة المسجد"
        else -> "Local Prayer Timings"
      }
      "local_prayer_timings_sub" -> when (lang) {
        LANG_BN -> "এলাকার মসজিদের নামাজের সময় ও আগাম রিমাইন্ডার"
        LANG_AR -> "مواقيت جماعة المسجد والتنبيهات المسبقة"
        else -> "Set local mosque prayer times & advance reminders"
      }
      "local_prayer_rules_title" -> when (lang) {
        LANG_BN -> "আগাম রিমাইন্ডারের নিয়ম"
        LANG_AR -> "قواعد التنبيه المسبق"
        else -> "Advance Reminder Rules"
      }
      "local_prayer_rules_desc" -> when (lang) {
        LANG_BN -> "ফজর ও যোহর: ৩০ মিনিট আগে | আসর ও এশা: ১৫ মিনিট আগে | মাগরিব: ৫ মিনিট আগে (ব্যবধান ≤ ৫ মি. হলে মাগরিবেই)"
        LANG_AR -> "الفجر والظهر: تنبيه قبل ٣٠ دقيقة | العصر والعشاء: قبل ١٥ دقيقة | المغرب: قبل ٥ دقائق (أو مع الأذان إن كان الفارق ≤ ٥ د)"
        else -> "Fajr & Dhuhr: 30 mins before | Asr & Isha: 15 mins before | Maghrib: 5 mins before (or at Maghrib if gap ≤ 5 mins)"
      }

      "set_local_time" -> when (lang) {
        LANG_BN -> "সময় সেট করুন"
        LANG_AR -> "تحديد الوقت"
        else -> "Set Time"
      }
      "clear_time" -> when (lang) {
        LANG_BN -> "মুছুন"
        LANG_AR -> "مسح"
        else -> "Clear"
      }
      "reminder_active" -> when (lang) {
        LANG_BN -> "রিমাইন্ডার চালু"
        LANG_AR -> "التنبيه مفعل"
        else -> "Reminder Active"
      }
      "reminder_disabled" -> when (lang) {
        LANG_BN -> "রিমাইন্ডার বন্ধ"
        LANG_AR -> "التنبيه معطل"
        else -> "Reminder Off"
      }
      "local_mosque_time_prefix" -> when (lang) {
        LANG_BN -> "মসজিদ:"
        LANG_AR -> "المسجد:"
        else -> "Local:"
      }
      "local_time_not_set" -> when (lang) {
        LANG_BN -> "সেট করা নেই"
        LANG_AR -> "غير محدد"
        else -> "Not set"
      }
      "local_prayer_saved" -> when (lang) {
        LANG_BN -> "মসজিদের নামাজের সময় আপডেট করা হয়েছে"
        LANG_AR -> "تم تحديث موعد صلاة المسجد"
        else -> "Local prayer timing updated"
      }
      "local_prayer_widget_sub" -> when (lang) {
        LANG_BN -> "রিড-অনলি • অ্যাপ খুলতে ট্যাপ করুন"
        LANG_AR -> "للقراءة فقط • انقر لفتح التطبيق"
        else -> "Read-only • Tap to open app"
      }
      "add_widget" -> when (lang) {
        LANG_BN -> "উইজেট যোগ করুন"
        LANG_AR -> "إضافة أداة"
        else -> "Add Widget"
      }
      "local_widget_manual_guide" -> when (lang) {
        LANG_BN -> "আপনার হোম স্ক্রিনে লং-প্রেস করে মসজিদের জামাতের উইজেটটি যুক্ত করুন"
        LANG_AR -> "اضغط مطولاً على الشاشة الرئيسية لإضافة أداة مواقيت المسجد"
        else -> "Long press on your home screen to add the Local Mosque Timings widget"
      }
      "done_btn" -> when (lang) {
        LANG_BN -> "সম্পন্ন"
        LANG_AR -> "تم"
        else -> "Done"
      }
      "stale_local_prayer_title" -> when (lang) {
        LANG_BN -> "🕌 মসজিদের জামাতের সময় আপডেট করুন"
        LANG_AR -> "🕌 تحديث مواقيت صلاة المسجد"
        else -> "🕌 Update Local Mosque Prayer Timings"
      }
      "stale_local_prayer_body" -> when (lang) {
        LANG_BN -> "আপনার এলাকার মসজিদের নামাজের সময়সূচী ৩০ দিনের বেশি সময় ধরে পরিবর্তন করা হয়নি। জামাতের সময় পরিবর্তিত হয়েছে কিনা তা মিলিয়ে আপডেট করুন।"
        LANG_AR -> "لم يتم تحديث مواقيت صلاة المسجد منذ أكثر من ٣٠ يوماً. يرجى مراجعة وتحديث المواقيت في حال طرأ أي تغيير."
        else -> "Your local mosque prayer times haven't been updated in over 30 days. Please verify if congregation times have changed in your local mosque."
      }

      // First Launch Setup / Onboarding Screen
      "setup_welcome_badge" -> when (lang) {
        LANG_BN -> "প্রাথমিক সেটআপ ও স্বাগতম"
        LANG_AR -> "الإعداد الأولي والترحيب"
        else -> "First Launch Setup"
      }
      "setup_welcome_subtitle" -> when (lang) {
        LANG_BN -> "আপনার পছন্দের ভাষা, থিম, লোকেশন ও নোটিফিকেশন সেট করে নিন এবং হোম স্ক্রিন উইজেটগুলো জানুন।"
        LANG_AR -> "اختر لغتك والمظهر المفضل، وفعّل الموقع والإشعارات، وتعرّف على أدوات الشاشة الرئيسية السهلة."
        else -> "Personalize your language, theme, permissions, and discover easy-to-use home screen widgets."
      }
      "setup_version_prefix" -> when (lang) {
        LANG_BN -> "অ্যাপ ভার্সন"
        LANG_AR -> "إصدار التطبيق"
        else -> "App Version"
      }
      "setup_step_1_title" -> when (lang) {
        LANG_BN -> "১. পছন্দের ভাষা নির্বাচন করুন"
        LANG_AR -> "١. اختر لغتك المفضلة"
        else -> "1. Choose Preferred Language"
      }
      "setup_step_1_sub" -> when (lang) {
        LANG_BN -> "অ্যাপের সকল লেখা ও সময় আপনার নির্বাচিত ভাষায় প্রদর্শিত হবে"
        LANG_AR -> "سيتم عرض جميع المواقيت والتنبيهات باللغة المختارة"
        else -> "All prayer timings, alerts, and menus will appear in your chosen language"
      }
      "setup_step_2_title" -> when (lang) {
        LANG_BN -> "২. অ্যাপের থিম নির্বাচন করুন"
        LANG_AR -> "٢. اختر مظهر التطبيق"
        else -> "2. Choose Preferred Theme"
      }
      "setup_step_2_sub" -> when (lang) {
        LANG_BN -> "দিন বা রাতের জন্য চোখের আরামদায়ক ডিসপ্লে মোড বেছে নিন"
        LANG_AR -> "اختر الوضع الفاتح أو الداكن أو التلقائي حسب النظام"
        else -> "Select System Default, Light Mode, or Dark Mode for comfortable viewing"
      }
      "setup_step_3_title" -> when (lang) {
        LANG_BN -> "৩. লোকেশন ও নোটিফিকেশন অনুমতি"
        LANG_AR -> "٣. أذونات الموقع والإشعارات"
        else -> "3. Location & Notification Permissions"
      }
      "setup_step_3_sub" -> when (lang) {
        LANG_BN -> "সঠিক সূর্য-ভিত্তিক ওয়াক্ত, কিবলা দিকনির্দেশনা এবং সময়মতো আজান/রিমাইন্ডার পেতে অনুমতি দিন"
        LANG_AR -> "لضمان دقة مواقيت الصلاة واتجاه القبلة والتنبيهات في وقتها"
        else -> "Grant access for accurate local prayer calculations, Qibla direction, and timely prayer alerts"
      }
      "setup_loc_perm_title" -> when (lang) {
        LANG_BN -> "লোকেশন অনুমতি (GPS)"
        LANG_AR -> "إذن الموقع الجغرافي (GPS)"
        else -> "Location Permission (GPS)"
      }
      "setup_loc_perm_desc" -> when (lang) {
        LANG_BN -> "আপনার বর্তমান শহরের সঠিক নামাজের সময়সূচী, কিবলা কম্পাস এবং কাছের মসজিদ খুঁজতে ব্যবহৃত হয়।"
        LANG_AR -> "يُستخدم لتحديد مدينتك تلقائياً لحساب مواقيت الصلاة واتجاه القبلة والمساجد القريبة."
        else -> "Auto-detects your city for accurate prayer timings, Qibla bearing, and nearby mosques."
      }
      "setup_notif_perm_title" -> when (lang) {
        LANG_BN -> "নোটিফিকেশন অনুমতি"
        LANG_AR -> "إذن الإشعارات والتنبيهات"
        else -> "Notification Permission"
      }
      "setup_notif_perm_desc" -> when (lang) {
        LANG_BN -> "পাঁচ ওয়াক্ত নামাজ, সাহরি-ইফতার এবং মসজিদের জামাতের আগাম রিমাইন্ডার পেতে প্রয়োজন।"
        LANG_AR -> "ضروري لتلقي تنبيهات الصلوات الخمس، السحور والإفطار، والتنبيه المسبق لجماعة المسجد."
        else -> "Required for 5 daily prayer alerts, Suhoor/Iftar reminders, and local mosque Jamaat alerts."
      }
      "setup_perm_granted" -> when (lang) {
        LANG_BN -> "অনুমতি দেওয়া হয়েছে"
        LANG_AR -> "تم منح الإذن"
        else -> "Allowed"
      }
      "setup_allow_btn" -> when (lang) {
        LANG_BN -> "অনুমতি দিন"
        LANG_AR -> "السماح"
        else -> "Allow"
      }
      "setup_allow_all_perms" -> when (lang) {
        LANG_BN -> "লোকেশন ও নোটিফিকেশন উভয়ই অনুমতি দিন"
        LANG_AR -> "السماح بالموقع والإشعارات معاً"
        else -> "Allow Location & Notifications"
      }
      "setup_step_4_title" -> when (lang) {
        LANG_BN -> "৪. হোম স্ক্রিন উইজেট ও কুইক সেটিংস টাইল"
        LANG_AR -> "٤. أدوات الشاشة الرئيسية ولوحة الإعدادات السريعة"
        else -> "4. Widgets & Quick Settings Tile"
      }
      "setup_step_4_sub" -> when (lang) {
        LANG_BN -> "অ্যাপ না খুলেই হোম স্ক্রিন উইজেট ও কুইক সেটিংস প্যানেল থেকে দ্রুত ব্যবহার করুন (শূন্য ব্যাকগ্রাউন্ড ব্যাটারি খরচ)"
        LANG_AR -> "استخدم أدوات الشاشة الرئيسية وبلاط الإعدادات السريعة بنقرة واحدة بدون استهلاك للبطارية"
        else -> "Access widgets on your home screen and toggle prayer alert priority from Quick Settings with zero background usage"
      }
      "setup_widget_1_title" -> when (lang) {
        LANG_BN -> "মসজিদের জামাতের সময়সূচী উইজেট"
        LANG_AR -> "أداة مواقيت صلاة المسجد"
        else -> "Local Mosque Timings Widget"
      }
      "setup_widget_1_desc" -> when (lang) {
        LANG_BN -> "৫ ওয়াক্তের জামাতের সময় ও আগাম রিমাইন্ডার এক পলকে দেখুন। উইজেটটি বড় করলে লেখার আকার (Font Size) স্বয়ংক্রিয়ভাবে আরও বড় হয়!"
        LANG_AR -> "اعرض مواقيت الجماعة الخمسة والتنبيهات المسبقة. عند تكبير حجم الأداة على الشاشة يكبر حجم الخط تلقائياً!"
        else -> "Shows all 5 local mosque Jamaat times & reminder badges. Resize the widget larger on your home screen and the font size scales bigger automatically!"
      }
      "setup_widget_2_title" -> when (lang) {
        LANG_BN -> "ডিজিটাল তাসবিহ কাউন্টার উইজেট"
        LANG_AR -> "أداة عداد التسبيح والأذكار"
        else -> "Tasbeeh Counter Widget"
      }
      "setup_widget_2_desc" -> when (lang) {
        LANG_BN -> "হোম স্ক্রিনে আপনার বর্তমান তাসবিহ ও জিকিরের সংখ্যা দেখুন এবং ট্যাপ করেই সরাসরি অ্যাপের তাসবিহ কাউন্টার খুলুন।"
        LANG_AR -> "اعرض عداد التسبيح الحالي على الشاشة الرئيسية واضغط لفتح المسبحة الإلكترونية مباشرة داخل التطبيق."
        else -> "View your current Tasbeeh count on your home screen and tap anywhere to open the in-app Tasbeeh counter."
      }
      "setup_widget_3_title" -> when (lang) {
        LANG_BN -> "কাছের মসজিদ খুঁজুন উইজেট"
        LANG_AR -> "أداة الباحث السريع عن المساجد"
        else -> "Nearby Mosque Finder Widget"
      }
      "setup_widget_3_desc" -> when (lang) {
        LANG_BN -> "ভ্রমণের সময় বা নতুন স্থানে ১-ট্যাপে গুগল ম্যাপে আপনার আশেপাশের মসজিদগুলো খুঁজে বের করুন।"
        LANG_AR -> "اعثر على أقرب المساجد إليك عبر خرائط Google بنقرة واحدة فقط أثناء السفر أو التنقل."
        else -> "1-tap instant shortcut on your home screen to locate nearby mosques around you on Google Maps."
      }
      "setup_widget_4_title" -> when (lang) {
        LANG_BN -> "কাস্টমাইজযোগ্য হিজরি তারিখ উইজেট"
        LANG_AR -> "أداة التاريخ الهجري القابلة للتخصيص"
        else -> "Hijri Date Widget"
      }
      "setup_widget_4_desc" -> when (lang) {
        LANG_BN -> "হোম স্ক্রিনে আজকের হিজরি ও ছোট ফন্টে ইংরেজি তারিখ দেখুন। উইজেট বড় করলে লেখা বড় হয়—রঙ, লেআউট, ভাষা ও স্বচ্ছ ব্যাকগ্রাউন্ড কাস্টমাইজ করুন।"
        LANG_AR -> "اعرض التاريخ الهجري مع الميلادي بخط أصغر على شاشتك. يتغير حجم الخط تلقائياً، مع خيارات الشفافية والألوان واللغة وأنماط العرض."
        else -> "Shows today's Hijri date with the English date in smaller text. Fonts scale dynamically with size—customize transparent mode, color, layout style & language."
      }
      "setup_qs_tile_title" -> when (lang) {
        LANG_BN -> "নোটিফিকেশন প্রায়োরিটি কুইক সেটিংস টাইল"
        LANG_AR -> "بلاط الإعدادات السريعة لأولوية التنبيه"
        else -> "Notification Priority Quick Tile"
      }
      "setup_qs_tile_desc" -> when (lang) {
        LANG_BN -> "ফোনের কুইক সেটিংস প্যানেলে টাইলটি যোগ করুন—অ্যাপ না খুলেই ১-ট্যাপে হাই, নরমাল ও সাইলেন্ট নোটিফিকেশন পরিবর্তন করুন।"
        LANG_AR -> "أضف بلاطاً في لوحة الإعدادات السريعة للتبديل بنقرة واحدة بين تنبيهات الصلاة العالية والعادية والصامتة."
        else -> "Add a Quick Settings panel tile to switch between High, Normal, and Silent prayer notification modes with 1 tap."
      }
      "setup_add_qs_tile_btn" -> when (lang) {
        LANG_BN -> "কুইক টাইল যোগ করুন"
        LANG_AR -> "إضافة البلاط السريع"
        else -> "Add Quick Tile"
      }
      "setup_qs_tile_added" -> when (lang) {
        LANG_BN -> "কুইক সেটিংস প্যানেলে 'Prayer Alert Priority' যোগ করা হয়েছে!"
        LANG_AR -> "تمت إضافة بلاط أولوية تنبيه الصلاة إلى الإعدادات السريعة!"
        else -> "Added Prayer Alert Priority to Quick Settings!"
      }
      "setup_qs_tile_already_added" -> when (lang) {
        LANG_BN -> "এই কুইক সেটিংস টাইলটি ইতিমধ্যেই যোগ করা রয়েছে।"
        LANG_AR -> "بلاط الإعدادات السريعة مضاف بالفعل."
        else -> "This Quick Settings tile is already added."
      }
      "setup_qs_tile_manual_guide" -> when (lang) {
        LANG_BN -> "স্ট্যাটাস বার নিচে টেনে Edit (পেন্সিল) আইকনে ট্যাপ করুন এবং 'Prayer Alert Priority' টাইলটি টেনে উপরে আনুন।"
        LANG_AR -> "اسحب لوحة الإعدادات السريعة للأسفل واضغط على تعديل لإضافة بلاط 'Prayer Alert Priority'."
        else -> "Swipe down Quick Settings, tap Edit (pencil icon), and drag 'Prayer Alert Priority' into your active tiles."
      }
      "qs_tile_label" -> when (lang) {
        LANG_BN -> "নামাজের অ্যালার্ট"
        LANG_AR -> "تنبيه الصلاة"
        else -> "Prayer Alert"
      }
      "qs_tile_priority_high" -> when (lang) {
        LANG_BN -> "হাই প্রায়োরিটি"
        LANG_AR -> "أولوية عالية"
        else -> "High Priority"
      }
      "qs_tile_priority_normal" -> when (lang) {
        LANG_BN -> "নরমাল"
        LANG_AR -> "عادي"
        else -> "Normal"
      }
      "qs_tile_priority_silent" -> when (lang) {
        LANG_BN -> "সাইলেন্ট"
        LANG_AR -> "صامت"
        else -> "Silent"
      }
      "setup_widget_how_to_tip" -> when (lang) {
        LANG_BN -> "💡 টিপস: যেকোনো উইজেট বা কুইক টাইল বাটনে ট্যাপ করে সহজেই যোগ করুন, অথবা হোম স্ক্রিন Widgets / কুইক সেটিংস Edit থেকে পরেও যোগ করতে পারবেন।"
        LANG_AR -> "💡 نصيحة: اضغط على أزرار الإضافة أعلاه، أو أضفها لاحقاً من الأدوات (Widgets) وتعديل الإعدادات السريعة."
        else -> "💡 Tip: Tap 'Add Widget' or 'Add Quick Tile' above, or add them anytime via Home Screen Widgets and Quick Settings Edit."
      }
      "setup_get_started_btn" -> when (lang) {
        LANG_BN -> "শুরু করুন (অ্যাপে প্রবেশ করুন)"
        LANG_AR -> "ابدأ الآن (الدخول إلى التطبيق)"
        else -> "Get Started"
      }
      "setup_next_btn" -> when (lang) {
        LANG_BN -> "পরবর্তী"
        LANG_AR -> "التالي"
        else -> "Next"
      }
      "setup_back_btn" -> when (lang) {
        LANG_BN -> "পেছনে"
        LANG_AR -> "رجوع"
        else -> "Back"
      }
      "setup_theme_system_desc" -> when (lang) {
        LANG_BN -> "ফোনের সিস্টেম সেটিংস অনুযায়ী দিন ও রাতে স্বয়ংক্রিয় পরিবর্তন"
        LANG_AR -> "يتغير تلقائياً بين الفاتح والداكن حسب إعدادات الجهاز"
        else -> "Automatically follows your phone's light/dark setting"
      }
      "setup_theme_light_desc" -> when (lang) {
        LANG_BN -> "উজ্জ্বল ও পরিষ্কার দিনের ডিসপ্লে"
        LANG_AR -> "مظهر نهاري مشرق وواضح"
        else -> "Crisp and bright daylight display"
      }
      "setup_theme_dark_desc" -> when (lang) {
        LANG_BN -> "চোখের আরাম ও কম আলোতে ব্যাটারি সাশ্রয়ী মোড"
        LANG_AR -> "مريح للعين وموفر للطاقة في الإضاءة المنخفضة"
        else -> "Easy on the eyes in low light"
      }

      // Cloud Backup & Google Sign-In
      "cloud_backup_title" -> when (lang) {
        LANG_BN -> "ক্লাউড ব্যাকআপ ও সিঙ্ক"
        LANG_AR -> "النسخ الاحتياطي والمزامنة السحابية"
        else -> "Cloud Backup & Sync"
      }
      "cloud_backup_sub" -> when (lang) {
        LANG_BN -> "নোটিফিকেশন টগল ও মসজিদের সময় সেভ করুন"
        LANG_AR -> "حفظ التنبيهات وأوقات المسجد عبر أجهزتك"
        else -> "Save toggles & local timings across devices"
      }
      "setup_cloud_title" -> when (lang) {
        LANG_BN -> "৪. ক্লাউড ব্যাকআপ ও সিঙ্ক (ঐচ্ছিক)"
        LANG_AR -> "٤. النسخ الاحتياطي السحابي (اختياري)"
        else -> "4. Cloud Backup & Sync (Optional)"
      }
      "setup_cloud_sub" -> when (lang) {
        LANG_BN -> "আপনার ফরজ, নফল, নিষিদ্ধ সময় ও স্থানীয় মসজিদের সময় সংরক্ষণ বা রিস্টোর করতে সাইন ইন করুন।"
        LANG_AR -> "سجّل الدخول بحساب Google لحفظ أو استعادة تنبيهاتك وأوقات المسجد المحلي."
        else -> "Sign in with Google to back up or restore your Fard, Nawafil, Forbidden toggles, and Local Mosque timings."
      }
      "setup_cloud_what_syncs" -> when (lang) {
        LANG_BN -> "ক্লাউডে যা যা সংরক্ষিত থাকবে: ফরজ, নফল ও নিষিদ্ধ সময়ের নোটিফিকেশন টগল, আপনার মসজিদের জামাতের সময়, হিজরি তারিখ উইজেট কাস্টমাইজেশন এবং তাসবিহ জিকিরের সংখ্যা। অনলাইনে সাথে সাথে সিঙ্ক হবে।"
        LANG_AR -> "يتم حفظ تنبيهات الفرائض والنوافل والأوقات المنهي عنها وأوقات المسجد المحلي وتخصيص أداة التاريخ الهجري وأعداد التسبيح تلقائياً مع المزامنة الفورية عند الاتصال."
        else -> "Synced instantly: Fard, Nawafil & Forbidden toggles, Local Mosque timings, Hijri Date Widget customization, and Tasbeeh counts. Offline edits upload automatically once online."
      }
      "google_sign_in_btn" -> when (lang) {
        LANG_BN -> "গুগল দিয়ে সাইন ইন করুন"
        LANG_AR -> "المتابعة باستخدام Google"
        else -> "Continue with Google"
      }
      "skip_login_btn" -> when (lang) {
        LANG_BN -> "এখন এড়িয়ে যান (Skip)"
        LANG_AR -> "تخطي الآن"
        else -> "Skip for Now"
      }
      "signing_in" -> when (lang) {
        LANG_BN -> "সাইন ইন হচ্ছে..."
        LANG_AR -> "جاري تسجيل الدخول..."
        else -> "Signing in..."
      }
      "sign_in_background_hint" -> when (lang) {
        LANG_BN -> "ব্যাকগ্রাউন্ডে সাইন ইন হওয়ার সময় আপনি নিশ্চিন্তে আপনার অন্য কাজ করতে পারেন"
        LANG_AR -> "لا تتردد في متابعة أعمالك أثناء تسجيل الدخول في الخلفية"
        else -> "Feel free to do your works while we sign you in the background"
      }
      "auth_stage_google_sheet" -> when (lang) {
        LANG_BN -> "গুগল অ্যাকাউন্ট খোলা হচ্ছে..."
        LANG_AR -> "جاري فتح حساب Google..."
        else -> "Opening Google sign-in..."
      }
      "auth_stage_connecting" -> when (lang) {
        LANG_BN -> "অ্যাকাউন্ট সংযুক্ত হচ্ছে..."
        LANG_AR -> "جاري ربط الحساب..."
        else -> "Connecting account..."
      }
      "cancel_btn" -> when (lang) {
        LANG_BN -> "বাতিল"
        LANG_AR -> "إلغاء"
        else -> "Cancel"
      }
      "cloud_signed_in_msg" -> when (lang) {
        LANG_BN -> "গুগল অ্যাকাউন্টে সফলভাবে সাইন ইন সম্পন্ন হয়েছে!"
        LANG_AR -> "تم تسجيل الدخول بحساب Google بنجاح!"
        else -> "Signed in with Google!"
      }
      "syncing_cloud" -> when (lang) {
        LANG_BN -> "ক্লাউডের সাথে সিঙ্ক হচ্ছে..."
        LANG_AR -> "جاري المزامنة مع السحابة..."
        else -> "Syncing with cloud..."
      }
      "cloud_status_synced" -> when (lang) {
        LANG_BN -> "ক্লাউড ব্যাকআপ আপ-টু-ডেট রয়েছে"
        LANG_AR -> "النسخ الاحتياطي محدث"
        else -> "Cloud backup is up to date"
      }
      "cloud_status_pending" -> when (lang) {
        LANG_BN -> "অফলাইন পরিবর্তন জমা আছে — অনলাইনে আসলেই আপলোড হবে"
        LANG_AR -> "تغييرات غير متصلة بانتظار الرفع فور توفر الإنترنت"
        else -> "Offline changes pending — will upload immediately when online"
      }
      "cloud_status_queued_data_saver" -> when (lang) {
        LANG_BN -> "ডাটা সেভারে কিউয়ে জমা আছে — ওয়াইফাই পেলে আপলোড হবে"
        LANG_AR -> "في الانتظار (موفر البيانات) — ستُرفع عبر الواي فاي"
        else -> "Queued by Data Saver — will upload on Wi-Fi"
      }
      "cloud_status_paused_data_saver" -> when (lang) {
        LANG_BN -> "ডাটা সেভারের কারণে মোবাইল ডাটা/হটস্পটে বিরতি"
        LANG_AR -> "متوقف مؤقتاً بسبب موفر البيانات"
        else -> "Paused by Data Saver on Mobile Data/Hotspot"
      }
      "cloud_backup_now" -> when (lang) {
        LANG_BN -> "বর্তমান সেটিংস আপলোড করুন"
        LANG_AR -> "رفع الإعدادات الحالية"
        else -> "Upload Current Settings"
      }
      "cloud_restore_now" -> when (lang) {
        LANG_BN -> "ক্লাউড থেকে রিস্টোর করুন"
        LANG_AR -> "استعادة من السحابة"
        else -> "Restore Cloud Backup"
      }
      "cloud_sign_out" -> when (lang) {
        LANG_BN -> "সাইন আউট"
        LANG_AR -> "تسجيل الخروج"
        else -> "Sign Out"
      }
      "cloud_conflict_title" -> when (lang) {
        LANG_BN -> "ক্লাউড ব্যাকআপ পাওয়া গেছে"
        LANG_AR -> "تم العثور على نسخة احتياطية"
        else -> "Existing Cloud Backup Found"
      }
      "cloud_conflict_desc" -> when (lang) {
        LANG_BN -> "এই ডিভাইসে ইতিমধ্যে আপনার সেট করা সময়/টগল রয়েছে এবং আপনার অ্যাকাউন্টেও একটি ব্যাকআপ আছে। কোনটি রাখতে চান?"
        LANG_AR -> "لديك إعدادات مخصصة على هذا الجهاز ونسخة احتياطية في السحابة. اختر أيهما تريد الاحتفاظ به:"
        else -> "You have custom settings on this device and an existing backup in the cloud. Which would you like to keep?"
      }
      "cloud_conflict_device_label" -> when (lang) {
        LANG_BN -> "বর্তমান ডিভাইস"
        LANG_AR -> "إعدادات الجهاز"
        else -> "Current Device"
      }
      "cloud_conflict_cloud_label" -> when (lang) {
        LANG_BN -> "সর্বশেষ ক্লাউড ব্যাকআপ"
        LANG_AR -> "النسخة السحابية"
        else -> "Latest Cloud Backup"
      }
      "cloud_restored_msg" -> when (lang) {
        LANG_BN -> "ক্লাউড ব্যাকআপ থেকে সেটিংস রিস্টোর করা হয়েছে!"
        LANG_AR -> "تمت استعادة الإعدادات من السحابة!"
        else -> "Settings restored from cloud backup!"
      }
      "cloud_uploaded_msg" -> when (lang) {
        LANG_BN -> "ক্লাউডে ব্যাকআপ সম্পন্ন হয়েছে!"
        LANG_AR -> "تم حفظ النسخة الاحتياطية في السحابة!"
        else -> "Settings backed up to cloud!"
      }
      "cloud_requires_internet" -> when (lang) {
        LANG_BN -> "সাইন ইন বা রিস্টোর করতে ইন্টারনেট সংযোগ চালু করুন।"
        LANG_AR -> "يرجى الاتصال بالإنترنت للمتابعة."
        else -> "Internet connection required to sign in or fetch cloud backup."
      }
      "setup_step_5_title" -> when (lang) {
        LANG_BN -> "৫. হোম স্ক্রিন উইজেট ও কুইক সেটিংস টাইল"
        LANG_AR -> "٥. أدوات الشاشة الرئيسية ولوحة الإعدادات السريعة"
        else -> "5. Widgets & Quick Settings Tile"
      }
      "cloud_fard_label" -> when (lang) {
        LANG_BN -> "ফরজ"
        LANG_AR -> "الفرائض"
        else -> "Fard"
      }
      "cloud_nawafil_label" -> when (lang) {
        LANG_BN -> "নফল"
        LANG_AR -> "النوافل"
        else -> "Nawafil"
      }
      "cloud_forbidden_label" -> when (lang) {
        LANG_BN -> "নিষিদ্ধ সময়"
        LANG_AR -> "المنهي عنها"
        else -> "Forbidden"
      }
      "cloud_local_timings_label" -> when (lang) {
        LANG_BN -> "মসজিদের সময়"
        LANG_AR -> "أوقات المسجد"
        else -> "Local times"
      }
      "cloud_dhikr_label" -> when (lang) {
        LANG_BN -> "জিকির"
        LANG_AR -> "الذكر"
        else -> "Dhikr"
      }
      "cloud_total_short" -> when (lang) {
        LANG_BN -> "মোট"
        LANG_AR -> "الإجمالي"
        else -> "Total"
      }
      "cloud_rounds_short" -> when (lang) {
        LANG_BN -> "রাউন্ড"
        LANG_AR -> "جولة"
        else -> "R"
      }
      "cloud_device_name_label" -> when (lang) {
        LANG_BN -> "ডিভাইস"
        LANG_AR -> "الجهاز"
        else -> "Device"
      }
      "cloud_previous_device_fallback" -> when (lang) {
        LANG_BN -> "আগের ডিভাইস"
        LANG_AR -> "الجهاز السابق"
        else -> "Previous Device"
      }
      "widget_sideways_edge_label" -> when (lang) {
        LANG_BN -> "স্ক্রিনের পাশ (Sideways Edge)"
        LANG_AR -> "حافة الشاشة (الوضع الجانبي)"
        else -> "Screen Side (Sideways Edge)"
      }
      "widget_sideways_left_edge" -> when (lang) {
        LANG_BN -> "বাম পাশ (Left)"
        LANG_AR -> "الجهة اليسرى"
        else -> "Left Side"
      }
      "widget_sideways_right_edge" -> when (lang) {
        LANG_BN -> "ডান পাশ (Right)"
        LANG_AR -> "الجهة اليمنى"
        else -> "Right Side"
      }
      "hijri_widget_text_align_label" -> when (lang) {
        LANG_BN -> "টেক্সট অ্যালাইনমেন্ট"
        LANG_AR -> "محاذاة النص"
        else -> "Text Alignment"
      }
      "hijri_widget_line_spacing_label" -> when (lang) {
        LANG_BN -> "লাইন স্পেসিং"
        LANG_AR -> "تباعد الأسطر"
        else -> "Line Spacing"
      }
      "hijri_widget_letter_spacing_label" -> when (lang) {
        LANG_BN -> "অক্ষরের দূরত্ব (লেটার স্পেসিং)"
        LANG_AR -> "تباعد الأحرف"
        else -> "Letter Spacing"
      }
      "hijri_widget_spacing_reset" -> when (lang) {
        LANG_BN -> "রিসেট"
        LANG_AR -> "إعادة"
        else -> "Reset"
      }
      "battery_opt_needed_title" -> when (lang) {
        LANG_BN -> "নির্বিঘ্ন নোটিফিকেশনের জন্য ব্যাটারি অনুমতি"
        LANG_AR -> "تجنب تفويت إشعارات الصلاة"
        else -> "Prevent Missed Alerts on Pixel / Android"
      }
      "battery_opt_needed_desc" -> when (lang) {
        LANG_BN -> "পিক্সেল বা অ্যান্ড্রয়েড ডোজ মোডে নামাজের অ্যালার্ট মিস হওয়া ঠেকাতে: App info > App battery usage > Allow background usage (ট্যাপ করুন) > Unrestricted নির্বাচন করুন।"
        LANG_AR -> "لمنع تفويت تنبيهات الصلاة على هواتف Pixel وأندرويد: افتح معلومات التطبيق > استخدام بطارية التطبيق > السماح بالاستخدام في الخلفية > غير مقيد (Unrestricted)."
        else -> "To prevent missed alerts during Pixel Doze: tap Open Battery Settings -> App battery usage -> tap 'Allow background usage' text -> select Unrestricted."
      }
      "battery_opt_allow_btn" -> when (lang) {
        LANG_BN -> "ব্যাটারি সেটিংস খুলুন"
        LANG_AR -> "فتح إعدادات البطارية"
        else -> "Open Battery Settings"
      }
      "dismiss" -> when (lang) {
        LANG_BN -> "বন্ধ করুন"
        LANG_AR -> "إغلاق"
        else -> "Dismiss"
      }

      else -> key
    }
  }

  fun getLocalPrayerNotificationTitle(prayerName: String, minutesBefore: Int, lang: String): String {
    val prayerType = PrayerType.fromName(prayerName)
    val localizedPrayer = prayerType?.getLocalizedName(lang) ?: prayerName
    val localizedDigits = localizeNumbers(minutesBefore.toString(), lang)
    return when (lang) {
      LANG_BN -> "মসজিদে $localizedPrayer জামাত $localizedDigits মিনিট পর"
      LANG_AR -> "صلاة $localizedPrayer في المسجد بعد $localizedDigits دقيقة"
      else -> "$localizedPrayer Mosque Prayer in $minutesBefore minutes"
    }
  }

  fun getLocalPrayerNotificationBody(prayerName: String, mosqueTime: String, minutesBefore: Int, lang: String): String {
    val localizedTime = localizeTime(mosqueTime, lang)
    val localizedMins = localizeNumbers(minutesBefore.toString(), lang)
    return when (lang) {
      LANG_BN -> "মসজিদে জামাত: $localizedTime ($localizedMins মিনিট বাকি)। নামাজের প্রস্তুতি নিন।"
      LANG_AR -> "موعد صلاة الجماعة الساعة $localizedTime (متبقي $localizedMins دقيقة). استعد للصلاة!"
      else -> "Local prayer at $localizedTime (in $minutesBefore mins). Prepare for prayer!"
    }
  }
}
