package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class HijriWidgetDateStyle(val id: String) {
  NORMAL_INLINE("normal_inline"),
  HERO_DAY_INLINE("hero_day_inline"),
  SPLIT_DAY_LEFT("split_day_left"),
  MONTH_TOP("month_top"),
  MONTH_BOTTOM("month_bottom"),
  EDITORIAL_TRIAD("editorial_triad"),
  MERGED_SUBTITLE("merged_subtitle"),
  MINIMAL_DAY_MONTH("minimal_day_month"),
  EDITORIAL_SLANTED("editorial_slanted"),
  VERTICAL_SIDEWAYS("vertical_sideways"),
  CONDENSED_POSTER("condensed_poster"),
  WEEK_STRIP("week_strip"),
  TALL_MINIMALIST("tall_minimalist");

  companion object {
    fun fromId(id: String?): HijriWidgetDateStyle {
      return entries.find { it.id == id } ?: NORMAL_INLINE
    }
  }
}

enum class HijriWidgetFontStyle(val id: String) {
  DEFAULT("default"),
  NOTHING_DOTS("nothing_dots"),
  CONDENSED("condensed"),
  EDITORIAL_SERIF("editorial_serif"),
  MODERN_TECH("modern_tech"),
  MONO("mono");

  companion object {
    fun fromId(id: String?): HijriWidgetFontStyle {
      return entries.find { it.id == id } ?: DEFAULT
    }
  }
}

enum class HijriWidgetTextAlign(val id: String) {
  LEFT("left"),
  CENTER("center"),
  RIGHT("right");

  companion object {
    fun fromId(id: String?): HijriWidgetTextAlign {
      return entries.find { it.id == id } ?: CENTER
    }
  }
}

data class HijriWidgetStyleConfig(
  val isTransparent: Boolean = false,
  val fontColorArgb: Int = Color.WHITE,
  val colorSliderPosition: Float = 0.0f,
  val dateStyle: HijriWidgetDateStyle = HijriWidgetDateStyle.NORMAL_INLINE,
  val fontStyle: HijriWidgetFontStyle = HijriWidgetFontStyle.DEFAULT,
  val language: String = AppLanguageHelper.LANG_EN,
  val isSidewaysRight: Boolean = false,
  val textAlign: HijriWidgetTextAlign = HijriWidgetTextAlign.CENTER,
  val lineSpacing: Float = HijriWidgetPreferences.DEFAULT_LINE_SPACING,
  val letterSpacing: Float = HijriWidgetPreferences.DEFAULT_LETTER_SPACING
)

data class WeekStripDay(
  val weekdayLabel: String,
  val hijriDayText: String,
  val isToday: Boolean
)

data class HijriWidgetDisplayData(
  val dayText: String,
  val paddedDayText: String,
  val monthNameText: String,
  val yearSuffixText: String,
  val monthYearText: String,
  val fullHijriText: String,
  val dayMonthText: String,
  val dayDashMonthText: String,
  val weekdayText: String,
  val shortWeekdayText: String,
  val weekdayHijriMonthYearText: String,
  val englishFullText: String,
  val englishCompactText: String,
  val weekStripDays: List<WeekStripDay>
)

object HijriWidgetPreferences {
  private const val PREFS_NAME = "hijri_widget_prefs"
  private const val KEY_TRANSPARENT = "key_hijri_widget_transparent"
  private const val KEY_FONT_COLOR = "key_hijri_widget_font_color"
  private const val KEY_COLOR_SLIDER_POS = "key_hijri_widget_color_slider_pos"
  private const val KEY_DATE_STYLE = "key_hijri_widget_date_style"
  private const val KEY_FONT_STYLE = "key_hijri_widget_font_style"
  private const val KEY_LANGUAGE = "key_hijri_widget_language"
  private const val KEY_SIDEWAYS_RIGHT = "key_hijri_widget_sideways_right"
  private const val KEY_TEXT_ALIGN = "key_hijri_widget_text_align"
  private const val KEY_LINE_SPACING = "key_hijri_widget_line_spacing"
  private const val KEY_LETTER_SPACING = "key_hijri_widget_letter_spacing"

  const val MIN_LINE_SPACING = 0.5f
  const val MAX_LINE_SPACING = 2.0f
  const val DEFAULT_LINE_SPACING = 1.0f
  const val MIN_LETTER_SPACING = -0.05f
  const val MAX_LETTER_SPACING = 0.25f
  const val DEFAULT_LETTER_SPACING = 0.0f

  // Continuous gradient stops: White -> Vibrant Spectrum -> Charcoal Black
  val COLOR_SLIDER_STOPS: List<Pair<Float, Int>> = listOf(
    0.00f to 0xFFFFFFFF.toInt(),
    0.10f to 0xFFFDE047.toInt(),
    0.21f to 0xFFFB923C.toInt(),
    0.32f to 0xFFEF4444.toInt(),
    0.44f to 0xFFEC4899.toInt(),
    0.55f to 0xFFA855F7.toInt(),
    0.66f to 0xFF3B82F6.toInt(),
    0.77f to 0xFF06B6D4.toInt(),
    0.88f to 0xFF10B981.toInt(),
    0.95f to 0xFF475569.toInt(),
    1.00f to 0xFF000000.toInt()
  )

  fun colorFromSliderPosition(pos: Float): Int {
    val clamped = pos.coerceIn(0f, 1f)
    for (i in 0 until COLOR_SLIDER_STOPS.lastIndex) {
      val (p1, c1) = COLOR_SLIDER_STOPS[i]
      val (p2, c2) = COLOR_SLIDER_STOPS[i + 1]
      if (clamped <= p2) {
        val t = if (p2 > p1) (clamped - p1) / (p2 - p1) else 0f
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).roundToInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).roundToInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
      }
    }
    return COLOR_SLIDER_STOPS.last().second
  }

  fun getConfig(context: Context): HijriWidgetStyleConfig {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val defaultLang = AppLanguageHelper.getSavedLanguage(context)
    val savedLang = prefs.getString(KEY_LANGUAGE, null) ?: defaultLang
    return HijriWidgetStyleConfig(
      isTransparent = prefs.getBoolean(KEY_TRANSPARENT, false),
      fontColorArgb = prefs.getInt(KEY_FONT_COLOR, Color.WHITE),
      colorSliderPosition = prefs.getFloat(KEY_COLOR_SLIDER_POS, 0.0f).coerceIn(0f, 1f),
      dateStyle = HijriWidgetDateStyle.fromId(prefs.getString(KEY_DATE_STYLE, null)),
      fontStyle = HijriWidgetFontStyle.fromId(prefs.getString(KEY_FONT_STYLE, null)),
      language = savedLang,
      isSidewaysRight = prefs.getBoolean(KEY_SIDEWAYS_RIGHT, false),
      textAlign = HijriWidgetTextAlign.fromId(prefs.getString(KEY_TEXT_ALIGN, null)),
      lineSpacing = prefs.getFloat(KEY_LINE_SPACING, DEFAULT_LINE_SPACING).coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING),
      letterSpacing = prefs.getFloat(KEY_LETTER_SPACING, DEFAULT_LETTER_SPACING).coerceIn(MIN_LETTER_SPACING, MAX_LETTER_SPACING)
    )
  }

  fun saveConfig(context: Context, config: HijriWidgetStyleConfig) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putBoolean(KEY_TRANSPARENT, config.isTransparent)
      .putInt(KEY_FONT_COLOR, config.fontColorArgb)
      .putFloat(KEY_COLOR_SLIDER_POS, config.colorSliderPosition.coerceIn(0f, 1f))
      .putString(KEY_DATE_STYLE, config.dateStyle.id)
      .putString(KEY_FONT_STYLE, config.fontStyle.id)
      .putString(KEY_LANGUAGE, config.language)
      .putBoolean(KEY_SIDEWAYS_RIGHT, config.isSidewaysRight)
      .putString(KEY_TEXT_ALIGN, config.textAlign.id)
      .putFloat(KEY_LINE_SPACING, config.lineSpacing.coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING))
      .putFloat(KEY_LETTER_SPACING, config.letterSpacing.coerceIn(MIN_LETTER_SPACING, MAX_LETTER_SPACING))
      .apply()
  }

  fun hasCustomConfig(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.contains(KEY_TRANSPARENT) ||
      prefs.contains(KEY_FONT_COLOR) ||
      prefs.contains(KEY_COLOR_SLIDER_POS) ||
      prefs.contains(KEY_DATE_STYLE) ||
      prefs.contains(KEY_FONT_STYLE) ||
      prefs.contains(KEY_LANGUAGE) ||
      prefs.contains(KEY_SIDEWAYS_RIGHT) ||
      prefs.contains(KEY_TEXT_ALIGN) ||
      prefs.contains(KEY_LINE_SPACING) ||
      prefs.contains(KEY_LETTER_SPACING)
  }

  fun getComposeFontFamily(fontStyle: HijriWidgetFontStyle): FontFamily {
    return when (fontStyle) {
      HijriWidgetFontStyle.DEFAULT -> FontFamily.SansSerif
      HijriWidgetFontStyle.NOTHING_DOTS -> FontFamily(Font(R.font.doto))
      HijriWidgetFontStyle.CONDENSED -> FontFamily(Font(R.font.oswald))
      HijriWidgetFontStyle.EDITORIAL_SERIF -> FontFamily(Font(R.font.playfair_display))
      HijriWidgetFontStyle.MODERN_TECH -> FontFamily(Font(R.font.space_grotesk))
      HijriWidgetFontStyle.MONO -> FontFamily(Font(R.font.jetbrains_mono))
    }
  }

  fun getTypeface(
    context: Context,
    fontStyle: HijriWidgetFontStyle,
    fallbackBold: Boolean = false
  ): Typeface {
    val fontRes = when (fontStyle) {
      HijriWidgetFontStyle.DEFAULT -> null
      HijriWidgetFontStyle.NOTHING_DOTS -> R.font.doto
      HijriWidgetFontStyle.CONDENSED -> R.font.oswald
      HijriWidgetFontStyle.EDITORIAL_SERIF -> R.font.playfair_display
      HijriWidgetFontStyle.MODERN_TECH -> R.font.space_grotesk
      HijriWidgetFontStyle.MONO -> R.font.jetbrains_mono
    }
    if (fontRes != null) {
      try {
        val tf = ResourcesCompat.getFont(context, fontRes)
        if (tf != null) return tf
      } catch (_: Exception) {
      }
    }
    return Typeface.create("sans-serif", if (fallbackBold) Typeface.BOLD else Typeface.NORMAL)
  }

  fun buildDisplayData(context: Context, lang: String, date: Date = Date()): HijriWidgetDisplayData {
    val adjustment = HijriDateHelper.getAdjustment(context)
    val hijri = HijriDateHelper.getHijriDate(date, adjustment)
    val dayText = AppLanguageHelper.localizeNumbers(hijri.day.toString(), lang)
    val paddedDayText = AppLanguageHelper.localizeNumbers(
      hijri.day.toString().padStart(2, '0'),
      lang
    )
    val monthName = when (lang) {
      AppLanguageHelper.LANG_BN -> hijri.monthNameBn
      AppLanguageHelper.LANG_AR -> hijri.monthNameAr
      else -> hijri.monthNameEn
    }
    val yearNum = AppLanguageHelper.localizeNumbers(hijri.year.toString(), lang)
    val suffix = AppLanguageHelper.getString("day_suffix", lang)
    val yearSuffixText = "$yearNum $suffix"
    val monthYearText = "$monthName $yearSuffixText"
    val fullHijriText = "$dayText $monthName $yearSuffixText"
    val dayMonthText = "$dayText $monthName"
    val dayDashMonthText = "$paddedDayText-$monthName"

    val cal = Calendar.getInstance().apply { time = date }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sun .. 7 = Sat
    val weekdayText = when (lang) {
      AppLanguageHelper.LANG_BN -> when (dayOfWeek) {
        Calendar.SUNDAY -> "রবিবার"
        Calendar.MONDAY -> "সোমবার"
        Calendar.TUESDAY -> "মঙ্গলবার"
        Calendar.WEDNESDAY -> "বুধবার"
        Calendar.THURSDAY -> "বৃহস্পতিবার"
        Calendar.FRIDAY -> "শুক্রবার"
        else -> "শনিবার"
      }
      AppLanguageHelper.LANG_AR -> when (dayOfWeek) {
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الاثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        Calendar.FRIDAY -> "الجمعة"
        else -> "السبت"
      }
      else -> when (dayOfWeek) {
        Calendar.SUNDAY -> "Sunday"
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        else -> "Saturday"
      }
    }
    val weekdayLabels = HijriDateHelper.getWeekdayLabels(lang)
    val shortWeekdayText = weekdayLabels.getOrElse(dayOfWeek - 1) { weekdayText }
    val weekdayHijriMonthYearText = when (lang) {
      AppLanguageHelper.LANG_AR -> "$shortWeekdayText، $monthYearText"
      else -> "$shortWeekdayText, $monthYearText"
    }

    val englishFullText = HijriDateHelper.formatGregorianDate(date, lang)
    val englishCompactText = when (lang) {
      AppLanguageHelper.LANG_BN -> {
        val parts = englishFullText.split(", ")
        parts.getOrNull(1) ?: englishFullText
      }
      AppLanguageHelper.LANG_AR -> {
        val parts = englishFullText.split("، ")
        parts.getOrNull(1) ?: englishFullText
      }
      else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
    }

    // Compute Sun..Sat 7-day Hijri week strip for the current week
    val weekStartCal = (cal.clone() as Calendar).apply {
      add(Calendar.DAY_OF_YEAR, -(dayOfWeek - Calendar.SUNDAY))
    }
    val weekStripDays = (0 until 7).map { offset ->
      val colCal = (weekStartCal.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, offset)
      }
      val colHijri = HijriDateHelper.getHijriDate(colCal.time, adjustment)
      val rawLabel = weekdayLabels.getOrElse(offset) { "" }
      val headerLabel = if (lang == AppLanguageHelper.LANG_EN) {
        rawLabel.uppercase(Locale.US)
      } else {
        rawLabel
      }
      WeekStripDay(
        weekdayLabel = headerLabel,
        hijriDayText = AppLanguageHelper.localizeNumbers(colHijri.day.toString(), lang),
        isToday = colCal.get(Calendar.DAY_OF_WEEK) == dayOfWeek
      )
    }

    return HijriWidgetDisplayData(
      dayText = dayText,
      paddedDayText = paddedDayText,
      monthNameText = monthName,
      yearSuffixText = yearSuffixText,
      monthYearText = monthYearText,
      fullHijriText = fullHijriText,
      dayMonthText = dayMonthText,
      dayDashMonthText = dayDashMonthText,
      weekdayText = weekdayText,
      shortWeekdayText = shortWeekdayText,
      weekdayHijriMonthYearText = weekdayHijriMonthYearText,
      englishFullText = englishFullText,
      englishCompactText = englishCompactText,
      weekStripDays = weekStripDays
    )
  }

  fun getStyleTitle(style: HijriWidgetDateStyle, lang: String): String {
    return when (style) {
      HijriWidgetDateStyle.NORMAL_INLINE -> when (lang) {
        AppLanguageHelper.LANG_BN -> "স্বাভাবিক একই লাইন"
        AppLanguageHelper.LANG_AR -> "عادي في سطر واحد"
        else -> "Classic Inline"
      }
      HijriWidgetDateStyle.HERO_DAY_INLINE -> when (lang) {
        AppLanguageHelper.LANG_BN -> "বড় তারিখ + ছোট মাস"
        AppLanguageHelper.LANG_AR -> "يوم كبير + شهر أصغر"
        else -> "Large Day & Small Month"
      }
      HijriWidgetDateStyle.SPLIT_DAY_LEFT -> when (lang) {
        AppLanguageHelper.LANG_BN -> "বাম পাশে বড় তারিখ"
        AppLanguageHelper.LANG_AR -> "تقسيم جانبي (اليوم يساراً)"
        else -> "Side Split (Left Day)"
      }
      HijriWidgetDateStyle.MONTH_TOP -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মাস উপরে"
        AppLanguageHelper.LANG_AR -> "الشهر في الأعلى"
        else -> "Month on Top"
      }
      HijriWidgetDateStyle.MONTH_BOTTOM -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মাস নিচে"
        AppLanguageHelper.LANG_AR -> "الشهر في الأسفل"
        else -> "Month at Bottom"
      }
      HijriWidgetDateStyle.EDITORIAL_TRIAD -> when (lang) {
        AppLanguageHelper.LANG_BN -> "উপরে বছর + মাঝে মাস"
        AppLanguageHelper.LANG_AR -> "السنة أعلى + اليوم والشهر"
        else -> "Editorial Triad"
      }
      HijriWidgetDateStyle.MERGED_SUBTITLE -> when (lang) {
        AppLanguageHelper.LANG_BN -> "বছর ও ইংরেজি একসাথে"
        AppLanguageHelper.LANG_AR -> "السنة والميلادي معاً"
        else -> "Year & Date Combined"
      }
      HijriWidgetDateStyle.MINIMAL_DAY_MONTH -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মিনিমাল (দিন ও মাস)"
        AppLanguageHelper.LANG_AR -> "بسيط (اليوم والشهر)"
        else -> "Minimal Day & Month"
      }
      HijriWidgetDateStyle.EDITORIAL_SLANTED -> when (lang) {
        AppLanguageHelper.LANG_BN -> "বাঁকানো এডিটোরিয়াল"
        AppLanguageHelper.LANG_AR -> "مائل عصري"
        else -> "Slanted Editorial"
      }
      HijriWidgetDateStyle.VERTICAL_SIDEWAYS -> when (lang) {
        AppLanguageHelper.LANG_BN -> "লম্বালম্বি সাইডওয়েজ"
        AppLanguageHelper.LANG_AR -> "عمودي جانبي"
        else -> "Vertical Sideways"
      }
      HijriWidgetDateStyle.CONDENSED_POSTER -> when (lang) {
        AppLanguageHelper.LANG_BN -> "কনডেন্সড পোস্টার"
        AppLanguageHelper.LANG_AR -> "ملصق مضغوط"
        else -> "Condensed Poster"
      }
      HijriWidgetDateStyle.WEEK_STRIP -> when (lang) {
        AppLanguageHelper.LANG_BN -> "সাপ্তাহিক স্ট্রিপ"
        AppLanguageHelper.LANG_AR -> "شريط الأسبوع"
        else -> "Week Strip"
      }
      HijriWidgetDateStyle.TALL_MINIMALIST -> when (lang) {
        AppLanguageHelper.LANG_BN -> "টল মিনিমালিস্ট"
        AppLanguageHelper.LANG_AR -> "طويل بسيط"
        else -> "Tall Minimalist"
      }
    }
  }

  fun getFontTitle(fontStyle: HijriWidgetFontStyle, lang: String): String {
    return when (fontStyle) {
      HijriWidgetFontStyle.DEFAULT -> when (lang) {
        AppLanguageHelper.LANG_BN -> "ডিফল্ট স্যান্স"
        AppLanguageHelper.LANG_AR -> "افتراضي بسيط"
        else -> "Default Sans"
      }
      HijriWidgetFontStyle.NOTHING_DOTS -> when (lang) {
        AppLanguageHelper.LANG_BN -> "নাথিং ডটস"
        AppLanguageHelper.LANG_AR -> "نقاط ناثينج"
        else -> "Nothing Dots"
      }
      HijriWidgetFontStyle.CONDENSED -> when (lang) {
        AppLanguageHelper.LANG_BN -> "কনডেন্সড"
        AppLanguageHelper.LANG_AR -> "مكثف"
        else -> "Condensed"
      }
      HijriWidgetFontStyle.EDITORIAL_SERIF -> when (lang) {
        AppLanguageHelper.LANG_BN -> "এডিটোরিয়াল সেরিফ"
        AppLanguageHelper.LANG_AR -> "سيريف أنيق"
        else -> "Editorial Serif"
      }
      HijriWidgetFontStyle.MODERN_TECH -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মডার্ন টেক"
        AppLanguageHelper.LANG_AR -> "تقني حديث"
        else -> "Modern Tech"
      }
      HijriWidgetFontStyle.MONO -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মোনো কোড"
        AppLanguageHelper.LANG_AR -> "أحادي المسافة"
        else -> "Mono Code"
      }
    }
  }

  fun getAlignTitle(align: HijriWidgetTextAlign, lang: String): String {
    return when (align) {
      HijriWidgetTextAlign.LEFT -> when (lang) {
        AppLanguageHelper.LANG_BN -> "বাম"
        AppLanguageHelper.LANG_AR -> "يسار"
        else -> "Left"
      }
      HijriWidgetTextAlign.CENTER -> when (lang) {
        AppLanguageHelper.LANG_BN -> "মাঝে"
        AppLanguageHelper.LANG_AR -> "وسط"
        else -> "Center"
      }
      HijriWidgetTextAlign.RIGHT -> when (lang) {
        AppLanguageHelper.LANG_BN -> "ডান"
        AppLanguageHelper.LANG_AR -> "يمين"
        else -> "Right"
      }
    }
  }

  /**
   * Builds a canonical reference display payload using the longest Hijri month and a 2-digit day
   * so widget font sizing stays identical across all months (e.g., Rajab matches Jumada al-Akhirah).
   */
  fun buildReferenceDataForSizing(
    actual: HijriWidgetDisplayData,
    lang: String
  ): HijriWidgetDisplayData {
    val refDay = AppLanguageHelper.localizeNumbers("28", lang)
    val refMonth = when (lang) {
      AppLanguageHelper.LANG_BN -> "জমাদিউল আউয়াল"
      AppLanguageHelper.LANG_AR -> "جمادى الآخرة"
      else -> "Jumada al-Akhirah"
    }
    val refMonthYear = "$refMonth ${actual.yearSuffixText}"
    val refFullHijri = "$refDay $refMonth ${actual.yearSuffixText}"
    val refDayMonth = "$refDay $refMonth"
    val refDayDashMonth = "$refDay-$refMonth"
    val refWeekdayHijriMonthYear = when (lang) {
      AppLanguageHelper.LANG_AR -> "${actual.shortWeekdayText}، $refMonthYear"
      else -> "${actual.shortWeekdayText}, $refMonthYear"
    }
    return actual.copy(
      dayText = refDay,
      paddedDayText = refDay,
      monthNameText = refMonth,
      monthYearText = refMonthYear,
      fullHijriText = refFullHijri,
      dayMonthText = refDayMonth,
      dayDashMonthText = refDayDashMonth,
      weekdayHijriMonthYearText = refWeekdayHijriMonthYear
    )
  }
}
