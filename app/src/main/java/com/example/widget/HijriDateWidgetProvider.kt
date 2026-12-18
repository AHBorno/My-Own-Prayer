package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.TextPaint
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.HijriWidgetDateStyle
import com.example.util.HijriWidgetDisplayData
import com.example.util.HijriWidgetFontStyle
import com.example.util.HijriWidgetPreferences
import com.example.util.HijriWidgetStyleConfig
import com.example.util.HijriWidgetTextAlign
import com.example.util.NothingDotMatrix
import com.example.util.WidgetAppearanceMode
import com.example.util.WidgetThemeHelper
import java.util.Locale
import kotlin.math.roundToInt

class HijriDateWidgetProvider : AppWidgetProvider() {

  companion object {
    const val ACTION_UPDATE_HIJRI_WIDGET = "com.example.widget.HIJRI_DATE_UPDATE_ALL"

    fun updateAllWidgets(context: Context) {
      try {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val thisWidget = ComponentName(context, HijriDateWidgetProvider::class.java)
        val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
        if (allWidgetIds != null && allWidgetIds.isNotEmpty()) {
          for (widgetId in allWidgetIds) {
            updateAppWidget(context, appWidgetManager, widgetId)
          }
        }
      } catch (_: Exception) {
      }
    }

    fun requestPinWidget(context: Context): Boolean {
      return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
          val myProvider = ComponentName(context, HijriDateWidgetProvider::class.java)
          if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
            val successCallback = PendingIntent.getBroadcast(
              context,
              701,
              Intent(context, HijriDateWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_HIJRI_WIDGET
              },
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
          } else {
            false
          }
        } else {
          false
        }
      } catch (_: Exception) {
        false
      }
    }

    private fun withAlpha(argb: Int, alphaFraction: Float): Int {
      val a = (255 * alphaFraction).toInt().coerceIn(0, 255)
      return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    private fun measureWidthAt100Sp(
      text: String,
      isBold: Boolean,
      isMedium: Boolean = false,
      customTypeface: Typeface? = null
    ): Float {
      val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 100f
        typeface = customTypeface ?: when {
          isBold -> Typeface.create("sans-serif", Typeface.BOLD)
          isMedium -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
          else -> Typeface.create("sans-serif", Typeface.NORMAL)
        }
      }
      return paint.measureText(text).coerceAtLeast(1f)
    }

    private fun maxSpForExactWidth(
      availWidthDp: Float,
      fontScale: Float,
      text: String,
      isBold: Boolean,
      isMedium: Boolean = false,
      safety: Float = 0.91f,
      customTypeface: Typeface? = null
    ): Float {
      val widthAt100 = measureWidthAt100Sp(text, isBold, isMedium, customTypeface)
      return (availWidthDp * safety * 100f) / (fontScale.coerceAtLeast(1f) * widthAt100)
    }

    private fun maxStableSpForExactWidth(
      availWidthDp: Float,
      fontScale: Float,
      actualText: String,
      referenceText: String,
      isBold: Boolean,
      isMedium: Boolean = false,
      safety: Float = 0.91f,
      customTypeface: Typeface? = null
    ): Float {
      val actualMax = maxSpForExactWidth(availWidthDp, fontScale, actualText, isBold, isMedium, safety, customTypeface)
      val refMax = maxSpForExactWidth(availWidthDp, fontScale, referenceText, isBold, isMedium, safety, customTypeface)
      return minOf(actualMax, refMax)
    }

    internal fun computeVerticalSidewaysMargins(
      heightPx: Float,
      actualMaxLenPx: Float,
      referenceLine1LenPx: Float
    ): Pair<Float, Float> {
      val spanLen = maxOf(actualMaxLenPx, referenceLine1LenPx)
      val topMarginY = ((heightPx - spanLen) / 2f).coerceAtLeast(heightPx * 0.03f)
      val bottomMarginY = ((heightPx + spanLen) / 2f).coerceAtMost(heightPx * 0.97f)
      return topMarginY to bottomMarginY
    }

    private fun resolveWidgetDimensionsDp(context: Context, options: Bundle?): Pair<Float, Float> {
      val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

      if (options != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        @Suppress("DEPRECATION")
        val sizes: ArrayList<SizeF>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        } else {
          options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        }
        if (!sizes.isNullOrEmpty()) {
          val picked = if (isLandscape) {
            sizes.maxByOrNull { it.width / it.height.coerceAtLeast(1f) }
          } else {
            sizes.minByOrNull { it.width / it.height.coerceAtLeast(1f) }
          }
          if (picked != null && picked.width > 0f && picked.height > 0f) {
            return picked.width to picked.height
          }
        }
      }

      val portraitW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220)?.takeIf { it > 0 } ?: 220
      val portraitH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)?.takeIf { it > 0 } ?: 110
      val landscapeW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280)?.takeIf { it > 0 } ?: 280
      val landscapeH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 72)?.takeIf { it > 0 } ?: 72

      return if (isLandscape) {
        landscapeW.toFloat() to landscapeH.toFloat()
      } else {
        portraitW.toFloat() to portraitH.toFloat()
      }
    }

    private fun makePaint(
      color: Int,
      textSizePx: Float,
      typeface: Typeface,
      fakeBold: Boolean = false,
      align: Paint.Align = Paint.Align.LEFT,
      withShadow: Boolean = true
    ): TextPaint {
      return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        this.color = color
        this.textSize = textSizePx
        this.typeface = typeface
        this.isFakeBoldText = fakeBold
        this.textAlign = align
        if (withShadow) {
          setShadowLayer(2f, 0f, 1.5f, Color.argb(64, 0, 0, 0))
        }
      }
    }

    private fun fitTextSizePx(
      text: String,
      maxWidthPx: Float,
      desiredSizePx: Float,
      minSizePx: Float,
      typeface: Typeface,
      fakeBold: Boolean = false
    ): Float {
      val probe = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        this.isFakeBoldText = fakeBold
        this.textSize = desiredSizePx
      }
      val measured = probe.measureText(text).coerceAtLeast(1f)
      return if (measured <= maxWidthPx) {
        desiredSizePx
      } else {
        (desiredSizePx * (maxWidthPx / measured)).coerceAtLeast(minSizePx)
      }
    }

    private fun renderWidgetCanvasBitmap(
      context: Context,
      config: HijriWidgetStyleConfig,
      data: HijriWidgetDisplayData,
      availWDp: Float,
      availHDp: Float,
      primaryColor: Int,
      secondaryColor: Int
    ): Bitmap {
      val density = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)
      var rawW = (availWDp * density).coerceAtLeast(160f)
      var rawH = (availHDp * density).coerceAtLeast(72f)
      val maxDim = maxOf(rawW, rawH)
      if (maxDim > 1080f) {
        val k = 1080f / maxDim
        rawW *= k
        rawH *= k
      }
      val pixelCount = rawW * rawH
      if (pixelCount > 480_000f) {
        val shrink = kotlin.math.sqrt(480_000f / pixelCount)
        rawW *= shrink
        rawH *= shrink
      }
      val bmpW = rawW.roundToInt().coerceAtLeast(120)
      val bmpH = rawH.roundToInt().coerceAtLeast(56)

      val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = bmpW.toFloat()
      val h = bmpH.toFloat()
      val scale = w / availWDp.coerceAtLeast(1f)

      val baseTypeface = HijriWidgetPreferences.getTypeface(context, config.fontStyle, fallbackBold = false)
      val boldTypeface = HijriWidgetPreferences.getTypeface(context, config.fontStyle, fallbackBold = true)
      val posterTypeface = if (config.fontStyle == HijriWidgetFontStyle.DEFAULT) {
        HijriWidgetPreferences.getTypeface(context, HijriWidgetFontStyle.CONDENSED, fallbackBold = true)
      } else {
        boldTypeface
      }
      val isDefaultFont = config.fontStyle == HijriWidgetFontStyle.DEFAULT
      val isNothingFont = config.fontStyle == HijriWidgetFontStyle.NOTHING_DOTS
      val subtleColor = withAlpha(primaryColor, 0.72f)
      val isEn = config.language == AppLanguageHelper.LANG_EN
      val ref = HijriWidgetPreferences.buildReferenceDataForSizing(data, config.language)
      val letterSpacingEm = config.letterSpacing.coerceIn(
        HijriWidgetPreferences.MIN_LETTER_SPACING,
        HijriWidgetPreferences.MAX_LETTER_SPACING
      )
      val lineSpacingMul = config.lineSpacing.coerceIn(
        HijriWidgetPreferences.MIN_LINE_SPACING,
        HijriWidgetPreferences.MAX_LINE_SPACING
      )
      val canvasAlign = when (config.textAlign) {
        HijriWidgetTextAlign.LEFT -> Paint.Align.LEFT
        HijriWidgetTextAlign.CENTER -> Paint.Align.CENTER
        HijriWidgetTextAlign.RIGHT -> Paint.Align.RIGHT
      }

      fun usesDotMatrix(text: String): Boolean = isNothingFont && NothingDotMatrix.canRenderAllGlyphs(text)

      fun spacedGap(basePx: Float): Float = (basePx * lineSpacingMul).coerceAtLeast(0f)

      fun anchorX(padX: Float = w * 0.04f, rightX: Float = w * 0.96f, centerX: Float = w / 2f): Float {
        return when (config.textAlign) {
          HijriWidgetTextAlign.LEFT -> padX
          HijriWidgetTextAlign.CENTER -> centerX
          HijriWidgetTextAlign.RIGHT -> rightX
        }
      }

      fun blockStartX(blockW: Float, padX: Float = w * 0.04f, rightX: Float = w * 0.96f): Float {
        return when (config.textAlign) {
          HijriWidgetTextAlign.LEFT -> padX
          HijriWidgetTextAlign.CENTER -> ((w - blockW) / 2f).coerceAtLeast(padX * 0.75f)
          HijriWidgetTextAlign.RIGHT -> (rightX - blockW).coerceAtLeast(padX * 0.75f)
        }
      }

      fun styledPaint(
        color: Int,
        textSizePx: Float,
        typeface: Typeface,
        fakeBold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
        withShadow: Boolean = true
      ): TextPaint = makePaint(
        color = color,
        textSizePx = textSizePx,
        typeface = typeface,
        fakeBold = if (isNothingFont) false else fakeBold,
        align = align,
        withShadow = withShadow
      ).apply {
        this.letterSpacing = letterSpacingEm
      }

      fun fitStyledSizePx(
        text: String,
        maxWidthPx: Float,
        desiredSizePx: Float,
        minSizePx: Float,
        typeface: Typeface,
        fakeBold: Boolean = false
      ): Float {
        if (usesDotMatrix(text)) {
          val measured = NothingDotMatrix.measureWidthPx(text, desiredSizePx, letterSpacingEm).coerceAtLeast(1f)
          return if (measured <= maxWidthPx) {
            desiredSizePx
          } else {
            (desiredSizePx * (maxWidthPx / measured)).coerceAtLeast(minSizePx)
          }
        }
        val probe = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          this.typeface = typeface
          this.isFakeBoldText = if (isNothingFont) false else fakeBold
          this.textSize = desiredSizePx
          this.letterSpacing = letterSpacingEm
        }
        val measured = probe.measureText(text).coerceAtLeast(1f)
        return if (measured <= maxWidthPx) {
          desiredSizePx
        } else {
          (desiredSizePx * (maxWidthPx / measured)).coerceAtLeast(minSizePx)
        }
      }

      fun fitStableStyledSizePx(
        actualText: String,
        referenceText: String,
        maxWidthPx: Float,
        desiredSizePx: Float,
        minSizePx: Float,
        typeface: Typeface,
        fakeBold: Boolean = false
      ): Float {
        return minOf(
          fitStyledSizePx(actualText, maxWidthPx, desiredSizePx, minSizePx, typeface, fakeBold),
          fitStyledSizePx(referenceText, maxWidthPx, desiredSizePx, minSizePx, typeface, fakeBold)
        )
      }

      fun measureStyledWidth(text: String, paint: TextPaint): Float {
        return if (usesDotMatrix(text)) {
          NothingDotMatrix.measureWidthPx(text, paint.textSize, letterSpacingEm)
        } else {
          paint.measureText(text)
        }
      }

      fun measureStyledAscent(text: String, paint: TextPaint): Float {
        return if (usesDotMatrix(text)) {
          NothingDotMatrix.capHeightFromTextSize(paint.textSize)
        } else {
          -paint.ascent()
        }
      }

      fun measureStyledDescent(text: String, paint: TextPaint): Float {
        return if (usesDotMatrix(text)) 0f else paint.descent()
      }

      fun drawStyledText(
        text: String,
        x: Float,
        baselineY: Float,
        paint: TextPaint,
        skewX: Float = 0f
      ) {
        if (usesDotMatrix(text)) {
          if (skewX != 0f) {
            canvas.save()
            canvas.translate(x, baselineY)
            canvas.skew(skewX, 0f)
            NothingDotMatrix.drawOnCanvas(
              canvas = canvas,
              text = text,
              x = 0f,
              baselineY = 0f,
              textSizePx = paint.textSize,
              color = paint.color,
              align = paint.textAlign,
              shadowColor = if (config.isTransparent) Color.argb(96, 0, 0, 0) else null,
              letterSpacingEm = letterSpacingEm
            )
            canvas.restore()
          } else {
            NothingDotMatrix.drawOnCanvas(
              canvas = canvas,
              text = text,
              x = x,
              baselineY = baselineY,
              textSizePx = paint.textSize,
              color = paint.color,
              align = paint.textAlign,
              shadowColor = if (config.isTransparent) Color.argb(96, 0, 0, 0) else null,
              letterSpacingEm = letterSpacingEm
            )
          }
        } else {
          canvas.drawText(text, x, baselineY, paint)
        }
      }

      fun drawAlignedLine(
        text: String,
        yBaseline: Float,
        paint: TextPaint,
        padX: Float = w * 0.04f,
        rightX: Float = w * 0.96f
      ) {
        paint.textAlign = canvasAlign
        drawStyledText(text, anchorX(padX, rightX), yBaseline, paint)
      }

      when (config.dateStyle) {
        HijriWidgetDateStyle.NORMAL_INLINE -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var mainSize = fitStableStyledSizePx(data.fullHijriText, ref.fullHijriText, usableW, h * 0.44f, 9f * scale, boldTypeface, !isDefaultFont)
          var subSize = fitStyledSizePx(data.englishFullText, usableW, minOf(h * 0.25f, mainSize * 0.68f), 7.5f * scale, baseTypeface)
          var gap = spacedGap((mainSize * 0.22f).coerceAtLeast(3f * scale))

          var pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = isDefaultFont || config.fontStyle == HijriWidgetFontStyle.CONDENSED)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          val probeTotalH = measureStyledAscent(data.fullHijriText, pMain) + gap +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeTotalH > h * 0.96f) {
            val k = (h * 0.96f) / probeTotalH
            mainSize *= k; subSize *= k; gap *= k
            pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = isDefaultFont || config.fontStyle == HijriWidgetFontStyle.CONDENSED)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }
          val mainH = measureStyledAscent(data.fullHijriText, pMain)
          val subAscent = measureStyledAscent(data.englishFullText, pSub)
          val totalH = mainH + gap + subAscent + measureStyledDescent(data.englishFullText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val mainBaseline = topY + mainH
          drawAlignedLine(data.fullHijriText, mainBaseline, pMain, padX, w - padX)
          drawAlignedLine(data.englishFullText, mainBaseline + gap + subAscent, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.HERO_DAY_INLINE -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          val dayStr = "${data.dayText} "
          val monthStr = data.monthYearText
          val refDayStr = "${ref.dayText} "
          val refMonthStr = ref.monthYearText
          val dayDesired = h * 0.52f
          val monthDesired = dayDesired * 0.58f
          val pDayProbe = styledPaint(primaryColor, dayDesired, boldTypeface, fakeBold = true)
          val pMonthProbe = styledPaint(primaryColor, monthDesired, boldTypeface, fakeBold = true)
          val jointWActual = measureStyledWidth(dayStr, pDayProbe) + measureStyledWidth(monthStr, pMonthProbe)
          val jointWRef = measureStyledWidth(refDayStr, pDayProbe) + measureStyledWidth(refMonthStr, pMonthProbe)
          val jointW = maxOf(jointWActual, jointWRef)
          var factor = if (jointW > usableW) usableW / jointW else 1f
          var subSize = fitStyledSizePx(data.englishFullText, usableW, minOf(h * 0.24f, monthDesired * factor * 0.8f), 7.5f * scale, baseTypeface)
          var gap = spacedGap((subSize * 0.35f).coerceAtLeast(3f * scale))

          var pDay = styledPaint(primaryColor, dayDesired * factor, boldTypeface, fakeBold = true)
          var pMonth = styledPaint(primaryColor, monthDesired * factor, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          val probeTotalH = measureStyledAscent(dayStr, pDay) + gap +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeTotalH > h * 0.96f) {
            val k = (h * 0.96f) / probeTotalH
            factor *= k; subSize *= k; gap *= k
            pDay = styledPaint(primaryColor, dayDesired * factor, boldTypeface, fakeBold = true)
            pMonth = styledPaint(primaryColor, monthDesired * factor, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val dayW = measureStyledWidth(dayStr, pDay)
          val monthW = measureStyledWidth(monthStr, pMonth)
          val rowW = dayW + monthW
          val rowX = blockStartX(rowW, padX, w - padX)
          val topH = measureStyledAscent(dayStr, pDay)
          val subAscent = measureStyledAscent(data.englishFullText, pSub)
          val totalH = topH + gap + subAscent + measureStyledDescent(data.englishFullText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val baselineY = topY + topH
          drawStyledText(dayStr, rowX, baselineY, pDay)
          drawStyledText(monthStr, rowX + dayW, baselineY, pMonth)
          drawAlignedLine(data.englishFullText, baselineY + gap + subAscent, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.SPLIT_DAY_LEFT -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          val daySize = h * 0.66f
          val monthDesired = minOf(h * 0.32f, daySize * 0.48f)
          val pDay = styledPaint(primaryColor, daySize, boldTypeface, fakeBold = true)
          val dayW = measureStyledWidth(data.dayText, pDay)
          val refDayW = measureStyledWidth(ref.dayText, pDay)
          val gapX = (daySize * 0.24f).coerceAtLeast(10f * scale)
          val rightMaxW = (usableW - maxOf(dayW, refDayW) - gapX).coerceAtLeast(w * 0.35f)
          var monthSize = fitStableStyledSizePx(data.monthYearText, ref.monthYearText, rightMaxW, monthDesired, 8f * scale, boldTypeface, true)
          var subSize = fitStyledSizePx(data.englishFullText, rightMaxW, minOf(h * 0.22f, monthSize * 0.78f), 7f * scale, baseTypeface)
          var rightGap = spacedGap((subSize * 0.35f).coerceAtLeast(3f * scale))
          var pMonth = styledPaint(primaryColor, monthSize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeRightH = measureStyledAscent(data.monthYearText, pMonth) + rightGap +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeRightH > h * 0.94f) {
            val k = (h * 0.94f) / probeRightH
            monthSize *= k; subSize *= k; rightGap *= k
            pMonth = styledPaint(primaryColor, monthSize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val rightW = maxOf(measureStyledWidth(data.monthYearText, pMonth), measureStyledWidth(data.englishFullText, pSub))
          val blockW = dayW + gapX + rightW
          val startX = blockStartX(blockW, padX, w - padX)
          val centerY = h / 2f
          val dayBaseline = centerY + (measureStyledAscent(data.dayText, pDay) - measureStyledDescent(data.dayText, pDay)) / 2f
          drawStyledText(data.dayText, startX, dayBaseline, pDay)
          val rightX = startX + dayW + gapX
          val monthAscent = measureStyledAscent(data.monthYearText, pMonth)
          val subAscent = measureStyledAscent(data.englishFullText, pSub)
          val rightH = monthAscent + rightGap + subAscent + measureStyledDescent(data.englishFullText, pSub)
          val rightTop = centerY - rightH / 2f
          val monthBase = rightTop + monthAscent
          drawStyledText(data.monthYearText, rightX, monthBase, pMonth)
          drawStyledText(data.englishFullText, rightX, monthBase + rightGap + subAscent, pSub)
        }

        HijriWidgetDateStyle.MONTH_TOP -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var daySize = fitStableStyledSizePx(data.dayText, ref.dayText, usableW, h * 0.42f, 12f * scale, boldTypeface, true)
          var topSize = fitStableStyledSizePx(data.monthYearText, ref.monthYearText, usableW, minOf(h * 0.22f, daySize * 0.56f), 7.5f * scale, boldTypeface, true)
          var subSize = fitStyledSizePx(data.englishFullText, usableW, minOf(h * 0.18f, topSize * 0.88f), 7f * scale, baseTypeface)
          var g1 = spacedGap((topSize * 0.22f).coerceAtLeast(2.5f * scale))
          var g2 = spacedGap((subSize * 0.26f).coerceAtLeast(2.5f * scale))
          var pTop = styledPaint(primaryColor, topSize, boldTypeface, fakeBold = true)
          var pDay = styledPaint(primaryColor, daySize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeH = measureStyledAscent(data.monthYearText, pTop) + g1 +
            measureStyledAscent(data.dayText, pDay) + g2 +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            daySize *= k; topSize *= k; subSize *= k; g1 *= k; g2 *= k
            pTop = styledPaint(primaryColor, topSize, boldTypeface, fakeBold = true)
            pDay = styledPaint(primaryColor, daySize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val topA = measureStyledAscent(data.monthYearText, pTop)
          val dayA = measureStyledAscent(data.dayText, pDay)
          val subA = measureStyledAscent(data.englishFullText, pSub)
          val totalH = topA + g1 + dayA + g2 + subA + measureStyledDescent(data.englishFullText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val b1 = topY + topA
          val b2 = b1 + g1 + dayA
          val b3 = b2 + g2 + subA
          drawAlignedLine(data.monthYearText, b1, pTop, padX, w - padX)
          drawAlignedLine(data.dayText, b2, pDay, padX, w - padX)
          drawAlignedLine(data.englishFullText, b3, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.MONTH_BOTTOM -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var daySize = fitStableStyledSizePx(data.dayText, ref.dayText, usableW, h * 0.42f, 12f * scale, boldTypeface, true)
          var monthSize = fitStableStyledSizePx(data.monthYearText, ref.monthYearText, usableW, minOf(h * 0.22f, daySize * 0.56f), 7.5f * scale, boldTypeface, true)
          var subSize = fitStyledSizePx(data.englishFullText, usableW, minOf(h * 0.18f, monthSize * 0.88f), 7f * scale, baseTypeface)
          var g1 = spacedGap((monthSize * 0.22f).coerceAtLeast(2.5f * scale))
          var g2 = spacedGap((subSize * 0.26f).coerceAtLeast(2.5f * scale))
          var pDay = styledPaint(primaryColor, daySize, boldTypeface, fakeBold = true)
          var pMonth = styledPaint(primaryColor, monthSize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeH = measureStyledAscent(data.dayText, pDay) + g1 +
            measureStyledAscent(data.monthYearText, pMonth) + g2 +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            daySize *= k; monthSize *= k; subSize *= k; g1 *= k; g2 *= k
            pDay = styledPaint(primaryColor, daySize, boldTypeface, fakeBold = true)
            pMonth = styledPaint(primaryColor, monthSize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val dayA = measureStyledAscent(data.dayText, pDay)
          val monthA = measureStyledAscent(data.monthYearText, pMonth)
          val subA = measureStyledAscent(data.englishFullText, pSub)
          val totalH = dayA + g1 + monthA + g2 + subA + measureStyledDescent(data.englishFullText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val b1 = topY + dayA
          val b2 = b1 + g1 + monthA
          val b3 = b2 + g2 + subA
          drawAlignedLine(data.dayText, b1, pDay, padX, w - padX)
          drawAlignedLine(data.monthYearText, b2, pMonth, padX, w - padX)
          drawAlignedLine(data.englishFullText, b3, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.EDITORIAL_TRIAD -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var mainSize = fitStableStyledSizePx(data.dayMonthText, ref.dayMonthText, usableW, h * 0.36f, 8f * scale, boldTypeface, true)
          var topSize = fitStyledSizePx(data.yearSuffixText, usableW, minOf(h * 0.20f, mainSize * 0.62f), 7f * scale, baseTypeface)
          var subSize = fitStyledSizePx(data.englishFullText, usableW, minOf(h * 0.20f, mainSize * 0.65f), 7f * scale, baseTypeface)
          var g1 = spacedGap((topSize * 0.24f).coerceAtLeast(2.5f * scale))
          var g2 = spacedGap((subSize * 0.28f).coerceAtLeast(2.5f * scale))
          var pTop = styledPaint(secondaryColor, topSize, baseTypeface)
          var pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeH = measureStyledAscent(data.yearSuffixText, pTop) + g1 +
            measureStyledAscent(data.dayMonthText, pMain) + g2 +
            measureStyledAscent(data.englishFullText, pSub) + measureStyledDescent(data.englishFullText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            mainSize *= k; topSize *= k; subSize *= k; g1 *= k; g2 *= k
            pTop = styledPaint(secondaryColor, topSize, baseTypeface)
            pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val topA = measureStyledAscent(data.yearSuffixText, pTop)
          val mainA = measureStyledAscent(data.dayMonthText, pMain)
          val subA = measureStyledAscent(data.englishFullText, pSub)
          val totalH = topA + g1 + mainA + g2 + subA + measureStyledDescent(data.englishFullText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val b1 = topY + topA
          val b2 = b1 + g1 + mainA
          val b3 = b2 + g2 + subA
          drawAlignedLine(data.yearSuffixText, b1, pTop, padX, w - padX)
          drawAlignedLine(data.dayMonthText, b2, pMain, padX, w - padX)
          drawAlignedLine(data.englishFullText, b3, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.MERGED_SUBTITLE -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          val subText = "${data.yearSuffixText} • ${data.englishCompactText}"
          var mainSize = fitStableStyledSizePx(data.dayMonthText, ref.dayMonthText, usableW, h * 0.44f, 8f * scale, boldTypeface, true)
          var subSize = fitStyledSizePx(subText, usableW, minOf(h * 0.25f, mainSize * 0.66f), 7.5f * scale, baseTypeface)
          var gap = spacedGap((subSize * 0.35f).coerceAtLeast(3f * scale))
          var pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeH = measureStyledAscent(data.dayMonthText, pMain) + gap +
            measureStyledAscent(subText, pSub) + measureStyledDescent(subText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            mainSize *= k; subSize *= k; gap *= k
            pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val mainA = measureStyledAscent(data.dayMonthText, pMain)
          val subA = measureStyledAscent(subText, pSub)
          val totalH = mainA + gap + subA + measureStyledDescent(subText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val b1 = topY + mainA
          drawAlignedLine(data.dayMonthText, b1, pMain, padX, w - padX)
          drawAlignedLine(subText, b1 + gap + subA, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.MINIMAL_DAY_MONTH -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var mainSize = fitStableStyledSizePx(data.dayMonthText, ref.dayMonthText, usableW, h * 0.46f, 8f * scale, boldTypeface, true)
          var subSize = fitStyledSizePx(data.englishCompactText, usableW, minOf(h * 0.25f, mainSize * 0.66f), 7.5f * scale, baseTypeface)
          var gap = spacedGap((subSize * 0.35f).coerceAtLeast(3f * scale))
          var pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
          var pSub = styledPaint(secondaryColor, subSize, baseTypeface)

          val probeH = measureStyledAscent(data.dayMonthText, pMain) + gap +
            measureStyledAscent(data.englishCompactText, pSub) + measureStyledDescent(data.englishCompactText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            mainSize *= k; subSize *= k; gap *= k
            pMain = styledPaint(primaryColor, mainSize, boldTypeface, fakeBold = true)
            pSub = styledPaint(secondaryColor, subSize, baseTypeface)
          }

          val mainA = measureStyledAscent(data.dayMonthText, pMain)
          val subA = measureStyledAscent(data.englishCompactText, pSub)
          val totalH = mainA + gap + subA + measureStyledDescent(data.englishCompactText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)
          val b1 = topY + mainA
          drawAlignedLine(data.dayMonthText, b1, pMain, padX, w - padX)
          drawAlignedLine(data.englishCompactText, b1 + gap + subA, pSub, padX, w - padX)
        }

        HijriWidgetDateStyle.EDITORIAL_SLANTED -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var heroSize = fitStableStyledSizePx(data.paddedDayText, ref.paddedDayText, usableW * 0.72f, h * 0.42f, 12f * scale, posterTypeface, true)
          var monthSize = fitStableStyledSizePx(data.monthYearText, ref.monthYearText, usableW, minOf(h * 0.16f, heroSize * 0.45f), 8f * scale, boldTypeface, true)
          var weekSize = fitStyledSizePx(data.weekdayText, usableW, minOf(h * 0.12f, monthSize * 0.78f), 7f * scale, baseTypeface)
          var gregSize = fitStyledSizePx(data.englishCompactText, usableW, minOf(h * 0.105f, monthSize * 0.68f), 6.5f * scale, baseTypeface)
          var barH = (h * 0.022f).coerceIn(2.5f * scale, 6f * scale)
          var barW = minOf(usableW * 0.22f, monthSize * 2.2f).coerceAtLeast(24f * scale)
          var gap1 = spacedGap((monthSize * 0.25f).coerceAtLeast(3f * scale))
          var gap2 = spacedGap((weekSize * 0.22f).coerceAtLeast(2f * scale))
          var gap3 = spacedGap((gregSize * 0.22f).coerceAtLeast(2f * scale))
          var gapBar = spacedGap((gregSize * 0.42f).coerceAtLeast(4f * scale))

          fun buildSlantedPaints(): List<TextPaint> {
            val ph = styledPaint(primaryColor, heroSize, posterTypeface, fakeBold = true).apply {
              if (!usesDotMatrix(data.paddedDayText)) textSkewX = -0.22f
            }
            val pm = styledPaint(primaryColor, monthSize, boldTypeface, fakeBold = true)
            val pw = styledPaint(withAlpha(primaryColor, 0.88f), weekSize, baseTypeface)
            val pg = styledPaint(subtleColor, gregSize, baseTypeface)
            return listOf(ph, pm, pw, pg)
          }

          var paints = buildSlantedPaints()
          val heroFactor = if (usesDotMatrix(data.paddedDayText)) 1.0f else 0.88f
          val probeH = measureStyledAscent(data.paddedDayText, paints[0]) * heroFactor +
            gap1 + measureStyledAscent(data.monthYearText, paints[1]) +
            gap2 + measureStyledAscent(data.weekdayText, paints[2]) +
            gap3 + measureStyledAscent(data.englishCompactText, paints[3]) +
            gapBar + barH
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            heroSize *= k; monthSize *= k; weekSize *= k; gregSize *= k
            gap1 *= k; gap2 *= k; gap3 *= k; gapBar *= k; barH *= k; barW *= k
            paints = buildSlantedPaints()
          }

          val (pHero, pMonth, pWeek, pGreg) = paints
          val pBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F43F5E")
            style = Paint.Style.FILL
          }

          val heroH = measureStyledAscent(data.paddedDayText, pHero) * heroFactor
          val monthA = measureStyledAscent(data.monthYearText, pMonth)
          val weekA = measureStyledAscent(data.weekdayText, pWeek)
          val gregA = measureStyledAscent(data.englishCompactText, pGreg)
          val contentH = heroH + gap1 + monthA + gap2 + weekA + gap3 + gregA + gapBar + barH
          val topY = ((h - contentH) / 2f).coerceAtLeast(0f)

          val heroBaseline = topY + heroH
          val heroX = when (config.textAlign) {
            HijriWidgetTextAlign.LEFT -> padX
            HijriWidgetTextAlign.CENTER -> w / 2f
            HijriWidgetTextAlign.RIGHT -> (w - padX - heroH * 0.16f).coerceAtLeast(padX)
          }
          pHero.textAlign = canvasAlign
          drawStyledText(
            data.paddedDayText,
            heroX,
            heroBaseline,
            pHero,
            skewX = if (usesDotMatrix(data.paddedDayText)) -0.22f else 0f
          )

          val monthY = heroBaseline + gap1 + monthA
          drawAlignedLine(data.monthYearText, monthY, pMonth, padX, w - padX)

          val weekY = monthY + gap2 + weekA
          drawAlignedLine(data.weekdayText, weekY, pWeek, padX, w - padX)

          val gregY = weekY + gap3 + gregA
          drawAlignedLine(data.englishCompactText, gregY, pGreg, padX, w - padX)

          val barTop = gregY + gapBar
          val barX = blockStartX(barW, padX, w - padX)
          val rect = RectF(barX, barTop, barX + barW, barTop + barH)
          canvas.drawRoundRect(rect, barH / 2f, barH / 2f, pBar)
        }

        HijriWidgetDateStyle.VERTICAL_SIDEWAYS -> {
          val line1 = if (isEn) data.dayDashMonthText.uppercase(Locale.US) else data.dayDashMonthText
          val refLine1 = if (isEn) ref.dayDashMonthText.uppercase(Locale.US) else ref.dayDashMonthText
          val line2 = data.englishCompactText
          val line3 = if (isEn) {
            "${data.shortWeekdayText.uppercase(Locale.US)} • ${data.yearSuffixText.uppercase(Locale.US)}"
          } else {
            "${data.shortWeekdayText} • ${data.yearSuffixText}"
          }

          val maxLenPx = h * 0.94f
          var s1 = fitStableStyledSizePx(line1, refLine1, maxLenPx, minOf(h * 0.26f, w * 0.36f), 8f * scale, posterTypeface, true)
          var s2 = fitStyledSizePx(line2, maxLenPx, s1 * 0.64f, 6.5f * scale, baseTypeface)
          var s3 = fitStyledSizePx(line3, maxLenPx, s1 * 0.84f, 7f * scale, posterTypeface, true)
          var stackGap = spacedGap((s1 * 0.16f).coerceAtLeast(2.5f * scale))

          val rawDepth = s1 + stackGap + s2 + stackGap + s3 + 4f * scale
          if (rawDepth > w * 0.92f) {
            val shrink = (w * 0.92f) / rawDepth
            s1 *= shrink
            s2 *= shrink
            s3 *= shrink
            stackGap *= shrink
          }

          val p1 = styledPaint(primaryColor, s1, posterTypeface, fakeBold = true, align = canvasAlign)
          val p2 = styledPaint(secondaryColor, s2, baseTypeface, align = canvasAlign)
          val p3 = styledPaint(primaryColor, s3, posterTypeface, fakeBold = true, align = canvasAlign)

          val actualRenderedLen = maxOf(
            measureStyledWidth(line1, p1),
            measureStyledWidth(line2, p2),
            measureStyledWidth(line3, p3)
          )
          val refLine1Len = measureStyledWidth(refLine1, p1)
          val maxRenderedLen = maxOf(actualRenderedLen, refLine1Len)
          val (topMarginY, bottomMarginY) = computeVerticalSidewaysMargins(
            heightPx = h,
            actualMaxLenPx = actualRenderedLen,
            referenceLine1LenPx = refLine1Len
          )
          val lineAnchorX = when (config.textAlign) {
            HijriWidgetTextAlign.LEFT -> 0f
            HijriWidgetTextAlign.CENTER -> maxRenderedLen / 2f
            HijriWidgetTextAlign.RIGHT -> maxRenderedLen
          }
          val y1 = measureStyledAscent(line1, p1)
          val y2 = y1 + measureStyledDescent(line1, p1) + stackGap + measureStyledAscent(line2, p2)
          val y3 = y2 + measureStyledDescent(line2, p2) + stackGap + measureStyledAscent(line3, p3)

          canvas.save()
          if (config.isSidewaysRight) {
            canvas.translate(w - 2f * scale, topMarginY)
            canvas.rotate(90f)
          } else {
            canvas.translate(2f * scale, bottomMarginY)
            canvas.rotate(-90f)
          }
          drawStyledText(line1, lineAnchorX, y1, p1)
          drawStyledText(line2, lineAnchorX, y2, p2)
          drawStyledText(line3, lineAnchorX, y3, p3)
          canvas.restore()
        }

        HijriWidgetDateStyle.CONDENSED_POSTER -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          val weekText = if (isEn) data.shortWeekdayText.uppercase(Locale.US) else data.shortWeekdayText
          val gregText = if (isEn) data.englishCompactText.uppercase(Locale.US) else data.englishCompactText
          val monthYearText = if (isEn) data.monthYearText.uppercase(Locale.US) else data.monthYearText
          val refMonthYearText = if (isEn) ref.monthYearText.uppercase(Locale.US) else ref.monthYearText

          var heroSize = fitStableStyledSizePx(data.paddedDayText, ref.paddedDayText, usableW * 0.46f, h * 0.56f, 14f * scale, posterTypeface, true)
          var pHero = styledPaint(primaryColor, heroSize, posterTypeface, fakeBold = true)
          var heroW = measureStyledWidth(data.paddedDayText, pHero)
          val refHeroW = measureStyledWidth(ref.paddedDayText, pHero)
          var gapX = (heroSize * 0.20f).coerceAtLeast(8f * scale)
          val rightAvail = (usableW - maxOf(heroW, refHeroW) - gapX).coerceAtLeast(usableW * 0.35f)

          var weekSize = fitStyledSizePx(weekText, rightAvail, heroSize * 0.45f, 8f * scale, posterTypeface, true)
          var gregSize = fitStyledSizePx(gregText, rightAvail, heroSize * 0.28f, 6.5f * scale, posterTypeface)
          var bottomSize = fitStableStyledSizePx(monthYearText, refMonthYearText, usableW, h * 0.23f, 8f * scale, posterTypeface, true)

          var rightGap = spacedGap((gregSize * 0.22f).coerceAtLeast(2f * scale))
          var gapRow = spacedGap((bottomSize * 0.25f).coerceAtLeast(3f * scale))

          var pWeek = styledPaint(primaryColor, weekSize, posterTypeface, fakeBold = true)
          var pGreg = styledPaint(secondaryColor, gregSize, posterTypeface)
          var pBottom = styledPaint(primaryColor, bottomSize, posterTypeface, fakeBold = true)

          val heroFactor = if (usesDotMatrix(data.paddedDayText)) 1.0f else 0.88f
          val probeH = measureStyledAscent(data.paddedDayText, pHero) * heroFactor +
            gapRow + measureStyledAscent(monthYearText, pBottom) + measureStyledDescent(monthYearText, pBottom)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            heroSize *= k; weekSize *= k; gregSize *= k; bottomSize *= k
            gapX *= k; rightGap *= k; gapRow *= k
            pHero = styledPaint(primaryColor, heroSize, posterTypeface, fakeBold = true)
            pWeek = styledPaint(primaryColor, weekSize, posterTypeface, fakeBold = true)
            pGreg = styledPaint(secondaryColor, gregSize, posterTypeface)
            pBottom = styledPaint(primaryColor, bottomSize, posterTypeface, fakeBold = true)
            heroW = measureStyledWidth(data.paddedDayText, pHero)
          }

          val weekW = measureStyledWidth(weekText, pWeek)
          val gregW = measureStyledWidth(gregText, pGreg)
          val topRowW = heroW + gapX + maxOf(weekW, gregW)
          val topRowStart = blockStartX(topRowW, padX, w - padX)

          val heroVisH = measureStyledAscent(data.paddedDayText, pHero) * heroFactor
          val bottomA = measureStyledAscent(monthYearText, pBottom)
          val totalH = heroVisH + gapRow + bottomA + measureStyledDescent(monthYearText, pBottom)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)

          val heroBaseline = topY + heroVisH
          drawStyledText(data.paddedDayText, topRowStart, heroBaseline, pHero)

          val rightX = topRowStart + heroW + gapX
          val weekA = measureStyledAscent(weekText, pWeek)
          val gregA = measureStyledAscent(gregText, pGreg)
          val rightBlockH = weekA + rightGap + gregA
          val rightTop = topY + (heroVisH - rightBlockH) / 2f
          val weekBase = rightTop + weekA
          drawStyledText(weekText, rightX, weekBase, pWeek)
          drawStyledText(gregText, rightX, weekBase + rightGap + gregA, pGreg)

          drawAlignedLine(monthYearText, heroBaseline + gapRow + bottomA, pBottom, padX, w - padX)
        }

        HijriWidgetDateStyle.WEEK_STRIP -> {
          val padX = w * 0.02f
          val usableW = w * 0.96f

          var headerMonthSize = fitStableStyledSizePx(data.monthNameText, ref.monthNameText, usableW * 0.54f, h * 0.22f, 8f * scale, boldTypeface, true)
          var headerYearSize = headerMonthSize * 0.65f
          var headerLeftSize = fitStyledSizePx(data.englishCompactText, usableW * 0.36f, minOf(h * 0.14f, headerMonthSize * 0.68f), 6.5f * scale, baseTypeface)

          val colW = usableW / 7f
          val baseDowSize = minOf(h * 0.15f, colW * 0.29f).coerceAtLeast(6.5f * scale)
          val baseNumSize = minOf(h * 0.23f, colW * 0.42f).coerceAtLeast(7.5f * scale)
          var dayHeaderSize = data.weekStripDays.minOfOrNull {
            fitStyledSizePx(it.weekdayLabel, colW * 0.84f, baseDowSize, 5.5f * scale, boldTypeface, true)
          } ?: baseDowSize
          var dayNumSize = data.weekStripDays.minOfOrNull {
            fitStyledSizePx(it.hijriDayText, colW * 0.78f, baseNumSize, 6.5f * scale, boldTypeface, true)
          } ?: baseNumSize

          var rowGap1 = spacedGap((dayHeaderSize * 0.70f).coerceAtLeast(5f * scale))
          var rowGap2 = spacedGap((dayNumSize * 0.45f).coerceAtLeast(4f * scale))
          var pillPadV = (dayNumSize * 0.24f).coerceAtLeast(2.5f * scale)

          var pHeaderMonth = styledPaint(primaryColor, headerMonthSize, boldTypeface, fakeBold = true, align = Paint.Align.RIGHT)
          var headerA = measureStyledAscent(data.monthNameText, pHeaderMonth)
          val probeH = headerA + rowGap1 + dayHeaderSize + rowGap2 + dayNumSize + pillPadV * 2f
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            headerMonthSize *= k; headerYearSize *= k; headerLeftSize *= k
            dayHeaderSize *= k; dayNumSize *= k; rowGap1 *= k; rowGap2 *= k; pillPadV *= k
            pHeaderMonth = styledPaint(primaryColor, headerMonthSize, boldTypeface, fakeBold = true, align = Paint.Align.RIGHT)
            headerA = measureStyledAscent(data.monthNameText, pHeaderMonth)
          }

          val pHeaderYear = styledPaint(secondaryColor, headerYearSize, baseTypeface, align = Paint.Align.RIGHT)
          val pHeaderLeft = styledPaint(secondaryColor, headerLeftSize, baseTypeface, align = Paint.Align.LEFT)

          val contentH = headerA + rowGap1 + dayHeaderSize + rowGap2 + dayNumSize + pillPadV * 2f
          val topY = ((h - contentH) / 2f).coerceAtLeast(0f)

          val headerBaseline = topY + headerA
          drawStyledText(data.englishCompactText, padX, headerBaseline, pHeaderLeft)

          val yearW = measureStyledWidth(data.yearSuffixText, pHeaderYear)
          drawStyledText(data.yearSuffixText, padX + usableW, headerBaseline, pHeaderYear)
          drawStyledText(data.monthNameText, padX + usableW - yearW - 4f * scale, headerBaseline, pHeaderMonth)

          val weekdayBaseline = headerBaseline + rowGap1 + dayHeaderSize
          val numBaseline = weekdayBaseline + rowGap2 + pillPadV + dayNumSize * 0.88f

          val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = (dayNumSize * 0.11f).coerceIn(1.5f, 3.5f * scale)
          }

          data.weekStripDays.forEachIndexed { idx, dayItem ->
            val colLeft = padX + colW * idx
            val colRight = colLeft + colW
            val colAnchorX = when (config.textAlign) {
              HijriWidgetTextAlign.LEFT -> colLeft + colW * 0.14f
              HijriWidgetTextAlign.CENTER -> colLeft + colW * 0.5f
              HijriWidgetTextAlign.RIGHT -> colRight - colW * 0.14f
            }
            val colorForCol = if (dayItem.isToday) primaryColor else secondaryColor
            val pDow = styledPaint(colorForCol, dayHeaderSize, boldTypeface, fakeBold = true, align = canvasAlign)
            val pNum = styledPaint(colorForCol, dayNumSize, if (dayItem.isToday) boldTypeface else baseTypeface, fakeBold = dayItem.isToday, align = canvasAlign)

            drawStyledText(dayItem.weekdayLabel, colAnchorX, weekdayBaseline, pDow)
            drawStyledText(dayItem.hijriDayText, colAnchorX, numBaseline, pNum)

            if (dayItem.isToday) {
              val renderedNumW = measureStyledWidth(dayItem.hijriDayText, pNum)
              val pillCenterX = when (config.textAlign) {
                HijriWidgetTextAlign.LEFT -> colAnchorX + renderedNumW / 2f
                HijriWidgetTextAlign.CENTER -> colAnchorX
                HijriWidgetTextAlign.RIGHT -> colAnchorX - renderedNumW / 2f
              }
              val pillHalfW = minOf(colW * 0.44f, maxOf(renderedNumW * 0.78f, dayNumSize * 1.05f))
              val pillTop = numBaseline - dayNumSize * 0.88f - pillPadV
              val pillBottom = numBaseline + pillPadV * 0.9f
              val rect = RectF(pillCenterX - pillHalfW, pillTop, pillCenterX + pillHalfW, pillBottom)
              val r = rect.height() / 2f
              canvas.drawRoundRect(rect, r, r, pillStroke)
            }
          }
        }

        HijriWidgetDateStyle.TALL_MINIMALIST -> {
          val padX = w * 0.04f
          val usableW = w * 0.92f
          var heroSize = fitStableStyledSizePx(data.paddedDayText, ref.paddedDayText, usableW * 0.85f, h * 0.60f, 14f * scale, posterTypeface, true)
          var subSize = fitStableStyledSizePx(data.weekdayHijriMonthYearText, ref.weekdayHijriMonthYearText, usableW, minOf(h * 0.21f, heroSize * 0.38f), 7.5f * scale, posterTypeface, true)
          var gap = spacedGap((subSize * 0.35f).coerceAtLeast(4f * scale))

          var pHero = styledPaint(primaryColor, heroSize, posterTypeface, fakeBold = true)
          var pSub = styledPaint(primaryColor, subSize, posterTypeface, fakeBold = true)

          val heroFactor = if (usesDotMatrix(data.paddedDayText)) 1.0f else 0.88f
          val probeH = measureStyledAscent(data.paddedDayText, pHero) * heroFactor + gap +
            measureStyledAscent(data.weekdayHijriMonthYearText, pSub) + measureStyledDescent(data.weekdayHijriMonthYearText, pSub)
          if (probeH > h * 0.96f) {
            val k = (h * 0.96f) / probeH
            heroSize *= k; subSize *= k; gap *= k
            pHero = styledPaint(primaryColor, heroSize, posterTypeface, fakeBold = true)
            pSub = styledPaint(primaryColor, subSize, posterTypeface, fakeBold = true)
          }

          val heroVisH = measureStyledAscent(data.paddedDayText, pHero) * heroFactor
          val subA = measureStyledAscent(data.weekdayHijriMonthYearText, pSub)
          val totalH = heroVisH + gap + subA + measureStyledDescent(data.weekdayHijriMonthYearText, pSub)
          val topY = ((h - totalH) / 2f).coerceAtLeast(0f)

          val heroBaseline = topY + heroVisH
          drawAlignedLine(data.paddedDayText, heroBaseline, pHero, padX, w - padX)
          drawAlignedLine(data.weekdayHijriMonthYearText, heroBaseline + gap + subA, pSub, padX, w - padX)
        }
      }

      return bitmap
    }

    fun updateAppWidget(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetId: Int,
      optionsOverride: Bundle? = null
    ) {
      val views = RemoteViews(context.packageName, R.layout.widget_hijri_date)
      val config = HijriWidgetPreferences.getConfig(context)
      val data = HijriWidgetPreferences.buildDisplayData(context, config.language)

      val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
      val (widgetW, widgetH) = resolveWidgetDimensionsDp(context, options)

      val padH = 12f
      val padV = 12f
      val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
      val availW = (widgetW - padH * 2f).coerceAtLeast(80f)
      val availH = ((widgetH - padV * 2f) / fontScale).coerceAtLeast(36f)

      val appearanceMode = WidgetThemeHelper.resolveWidgetAppearance(context)
      val primaryColor = if (!config.isTransparent && appearanceMode == WidgetAppearanceMode.LIGHT) {
        WidgetThemeHelper.ensureContrastOnWhite(config.fontColorArgb)
      } else {
        config.fontColorArgb
      }
      val secondaryColor = withAlpha(
        primaryColor,
        if (config.fontStyle == HijriWidgetFontStyle.NOTHING_DOTS) 0.94f else 0.85f
      )

      // Apply transparent, white light card, pure OLED black card, or dark emerald gradient card
      if (config.isTransparent) {
        views.setInt(R.id.hijri_widget_root, "setBackgroundResource", 0)
        views.setInt(R.id.hijri_widget_root, "setBackgroundColor", Color.TRANSPARENT)
      } else {
        val bgRes = when (appearanceMode) {
          WidgetAppearanceMode.LIGHT -> R.drawable.hijri_widget_background_light
          WidgetAppearanceMode.DARK_OLED_BLACK -> R.drawable.hijri_widget_background_oled
          WidgetAppearanceMode.DARK_NORMAL -> R.drawable.hijri_widget_background
        }
        views.setInt(R.id.hijri_widget_root, "setBackgroundResource", bgRes)
      }

      val density = context.resources.displayMetrics.density
      val pad12Px = (12f * density).roundToInt()
      val isVerticalSideways = config.dateStyle == HijriWidgetDateStyle.VERTICAL_SIDEWAYS
      if (isVerticalSideways) {
        val edgePadPx = if (config.isTransparent) (2f * density).roundToInt() else (8f * density).roundToInt()
        val vertPadPx = if (config.isTransparent) (4f * density).roundToInt() else pad12Px
        if (config.isSidewaysRight) {
          views.setViewPadding(R.id.hijri_widget_root, pad12Px, vertPadPx, edgePadPx, vertPadPx)
        } else {
          views.setViewPadding(R.id.hijri_widget_root, edgePadPx, vertPadPx, pad12Px, vertPadPx)
        }
      } else {
        views.setViewPadding(R.id.hijri_widget_root, pad12Px, pad12Px, pad12Px, pad12Px)
      }

      val usesCanvasRender = config.fontStyle != HijriWidgetFontStyle.DEFAULT ||
        config.textAlign != HijriWidgetTextAlign.CENTER ||
        kotlin.math.abs(config.lineSpacing - HijriWidgetPreferences.DEFAULT_LINE_SPACING) > 0.005f ||
        kotlin.math.abs(config.letterSpacing - HijriWidgetPreferences.DEFAULT_LETTER_SPACING) > 0.005f ||
        config.dateStyle in setOf(
          HijriWidgetDateStyle.EDITORIAL_SLANTED,
          HijriWidgetDateStyle.VERTICAL_SIDEWAYS,
          HijriWidgetDateStyle.CONDENSED_POSTER,
          HijriWidgetDateStyle.WEEK_STRIP,
          HijriWidgetDateStyle.TALL_MINIMALIST
        )

      if (usesCanvasRender) {
        views.setViewVisibility(R.id.hijri_stack_container, View.GONE)
        views.setViewVisibility(R.id.hijri_split_container, View.GONE)

        val targetImageId = when {
          isVerticalSideways && config.isSidewaysRight -> {
            views.setViewVisibility(R.id.hijri_canvas_render_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_start_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_end_view, View.VISIBLE)
            R.id.hijri_canvas_render_end_view
          }
          isVerticalSideways -> {
            views.setViewVisibility(R.id.hijri_canvas_render_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_end_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_start_view, View.VISIBLE)
            R.id.hijri_canvas_render_start_view
          }
          else -> {
            views.setViewVisibility(R.id.hijri_canvas_render_start_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_end_view, View.GONE)
            views.setViewVisibility(R.id.hijri_canvas_render_view, View.VISIBLE)
            R.id.hijri_canvas_render_view
          }
        }

        val edgeAvailW = if (isVerticalSideways) {
          (widgetW - if (config.isTransparent) 14f else 20f).coerceAtLeast(80f)
        } else {
          availW
        }
        val edgeAvailH = if (isVerticalSideways && config.isTransparent) {
          (widgetH - 8f).coerceAtLeast(36f)
        } else {
          (widgetH - padV * 2f).coerceAtLeast(36f)
        }

        val bitmap = renderWidgetCanvasBitmap(
          context = context,
          config = config,
          data = data,
          availWDp = edgeAvailW,
          availHDp = edgeAvailH,
          primaryColor = primaryColor,
          secondaryColor = secondaryColor
        )
        views.setImageViewBitmap(targetImageId, bitmap)
        views.setContentDescription(
          targetImageId,
          "${data.fullHijriText}, ${data.englishFullText}"
        )
      } else {
        views.setViewVisibility(R.id.hijri_canvas_render_view, View.GONE)
        views.setViewVisibility(R.id.hijri_canvas_render_start_view, View.GONE)
        views.setViewVisibility(R.id.hijri_canvas_render_end_view, View.GONE)
        // Reset all optional slots before configuring active native style
        views.setViewVisibility(R.id.hijri_stack_container, View.VISIBLE)
        views.setViewVisibility(R.id.hijri_split_container, View.GONE)
        views.setViewVisibility(R.id.hijri_top_line, View.GONE)
        views.setViewVisibility(R.id.hijri_center_row, View.VISIBLE)
        views.setViewVisibility(R.id.hijri_center_day, View.GONE)
        views.setViewVisibility(R.id.hijri_center_inline, View.VISIBLE)
        views.setViewVisibility(R.id.hijri_bottom_hijri_line, View.GONE)
        views.setViewVisibility(R.id.hijri_english_date, View.VISIBLE)

        val ref = HijriWidgetPreferences.buildReferenceDataForSizing(data, config.language)
        when (config.dateStyle) {
          HijriWidgetDateStyle.NORMAL_INLINE -> {
            val mainText = data.fullHijriText
            val engText = data.englishFullText
            val mainSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, mainText, ref.fullHijriText, isBold = true),
              availH * 0.44f,
              72f
            ).coerceAtLeast(8f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              mainSp * 0.72f,
              availH * 0.25f,
              44f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_center_inline, mainText)
            views.setTextViewTextSize(R.id.hijri_center_inline, TypedValue.COMPLEX_UNIT_SP, mainSp)
            views.setTextColor(R.id.hijri_center_inline, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.HERO_DAY_INLINE -> {
            views.setViewVisibility(R.id.hijri_center_day, View.VISIBLE)
            val dayText = "${data.dayText} "
            val monthText = data.monthYearText
            val engText = data.englishFullText

            val dayRatio = 1.73f
            val dayW100 = measureWidthAt100Sp(dayText, isBold = true)
            val monthW100 = measureWidthAt100Sp(monthText, isBold = true)
            val refDayW100 = measureWidthAt100Sp("${ref.dayText} ", isBold = true)
            val refMonthW100 = measureWidthAt100Sp(ref.monthYearText, isBold = true)
            val denomW = maxOf(dayW100 * dayRatio + monthW100, refDayW100 * dayRatio + refMonthW100)
            val jointMonthSp = (availW * 0.90f * 100f) / (fontScale * denomW).coerceAtLeast(1f)

            val monthSp = minOf(
              jointMonthSp,
              availH * 0.34f,
              52f
            ).coerceAtLeast(8f)
            val daySp = minOf(
              monthSp * dayRatio,
              availH * 0.52f,
              88f
            ).coerceAtLeast(12f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              monthSp * 0.80f,
              availH * 0.23f,
              38f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_center_day, dayText)
            views.setTextViewTextSize(R.id.hijri_center_day, TypedValue.COMPLEX_UNIT_SP, daySp)
            views.setTextColor(R.id.hijri_center_day, primaryColor)

            views.setTextViewText(R.id.hijri_center_inline, monthText)
            views.setTextViewTextSize(R.id.hijri_center_inline, TypedValue.COMPLEX_UNIT_SP, monthSp)
            views.setTextColor(R.id.hijri_center_inline, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.SPLIT_DAY_LEFT -> {
            views.setViewVisibility(R.id.hijri_stack_container, View.GONE)
            views.setViewVisibility(R.id.hijri_split_container, View.VISIBLE)

            val dayText = data.dayText
            val monthText = data.monthYearText
            val engText = data.englishFullText

            val dayRatio = 2.13f
            val dayW100 = measureWidthAt100Sp(dayText, isBold = true)
            val monthW100 = measureWidthAt100Sp(monthText, isBold = true)
            val refDayW100 = measureWidthAt100Sp(ref.dayText, isBold = true)
            val refMonthW100 = measureWidthAt100Sp(ref.monthYearText, isBold = true)
            val contentW = (availW - 14f).coerceAtLeast(60f)
            val denomW = maxOf(dayW100 * dayRatio + monthW100, refDayW100 * dayRatio + refMonthW100)
            val jointMonthSp = (contentW * 0.90f * 100f) / (fontScale * denomW).coerceAtLeast(1f)

            val monthSp = minOf(
              jointMonthSp,
              availH * 0.34f,
              52f
            ).coerceAtLeast(8f)
            val daySp = minOf(
              monthSp * dayRatio,
              availH * 0.60f,
              96f
            ).coerceAtLeast(14f)
            val dayRenderedDp = (daySp * fontScale * maxOf(dayW100, refDayW100)) / 100f
            val rightAvailW = (availW - dayRenderedDp - 14f).coerceAtLeast(48f)
            val engSp = minOf(
              maxSpForExactWidth(rightAvailW, fontScale, engText, isBold = false, isMedium = true),
              monthSp * 0.78f,
              availH * 0.24f,
              38f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_split_day, dayText)
            views.setTextViewTextSize(R.id.hijri_split_day, TypedValue.COMPLEX_UNIT_SP, daySp)
            views.setTextColor(R.id.hijri_split_day, primaryColor)

            views.setTextViewText(R.id.hijri_split_month_year, monthText)
            views.setTextViewTextSize(R.id.hijri_split_month_year, TypedValue.COMPLEX_UNIT_SP, monthSp)
            views.setTextColor(R.id.hijri_split_month_year, primaryColor)

            views.setTextViewText(R.id.hijri_split_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_split_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_split_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.MONTH_TOP -> {
            views.setViewVisibility(R.id.hijri_top_line, View.VISIBLE)
            views.setViewVisibility(R.id.hijri_center_day, View.VISIBLE)
            views.setViewVisibility(R.id.hijri_center_inline, View.GONE)

            val topMonthText = data.monthYearText
            val dayText = data.dayText
            val engText = data.englishFullText

            val daySp = minOf(
              maxStableSpForExactWidth(availW, fontScale, dayText, ref.dayText, isBold = true),
              availH * 0.40f,
              88f
            ).coerceAtLeast(12f)
            val topSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, topMonthText, ref.monthYearText, isBold = false, isMedium = true),
              availH * 0.21f,
              daySp * 0.56f,
              44f
            ).coerceAtLeast(8f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              topSp * 0.88f,
              availH * 0.18f,
              34f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_top_line, topMonthText)
            views.setTextViewTextSize(R.id.hijri_top_line, TypedValue.COMPLEX_UNIT_SP, topSp)
            views.setTextColor(R.id.hijri_top_line, primaryColor)

            views.setTextViewText(R.id.hijri_center_day, dayText)
            views.setTextViewTextSize(R.id.hijri_center_day, TypedValue.COMPLEX_UNIT_SP, daySp)
            views.setTextColor(R.id.hijri_center_day, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.MONTH_BOTTOM -> {
            views.setViewVisibility(R.id.hijri_center_day, View.VISIBLE)
            views.setViewVisibility(R.id.hijri_center_inline, View.GONE)
            views.setViewVisibility(R.id.hijri_bottom_hijri_line, View.VISIBLE)

            val dayText = data.dayText
            val bottomMonthText = data.monthYearText
            val engText = data.englishFullText

            val daySp = minOf(
              maxStableSpForExactWidth(availW, fontScale, dayText, ref.dayText, isBold = true),
              availH * 0.40f,
              88f
            ).coerceAtLeast(12f)
            val monthSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, bottomMonthText, ref.monthYearText, isBold = false, isMedium = true),
              availH * 0.21f,
              daySp * 0.56f,
              44f
            ).coerceAtLeast(8f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              monthSp * 0.88f,
              availH * 0.18f,
              34f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_center_day, dayText)
            views.setTextViewTextSize(R.id.hijri_center_day, TypedValue.COMPLEX_UNIT_SP, daySp)
            views.setTextColor(R.id.hijri_center_day, primaryColor)

            views.setTextViewText(R.id.hijri_bottom_hijri_line, bottomMonthText)
            views.setTextViewTextSize(R.id.hijri_bottom_hijri_line, TypedValue.COMPLEX_UNIT_SP, monthSp)
            views.setTextColor(R.id.hijri_bottom_hijri_line, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.EDITORIAL_TRIAD -> {
            views.setViewVisibility(R.id.hijri_top_line, View.VISIBLE)
            val yearText = data.yearSuffixText
            val mainText = data.dayMonthText
            val engText = data.englishFullText

            val mainSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, mainText, ref.dayMonthText, isBold = true),
              availH * 0.36f,
              68f
            ).coerceAtLeast(8f)
            val topSp = minOf(
              maxSpForExactWidth(availW, fontScale, yearText, isBold = false, isMedium = true),
              mainSp * 0.62f,
              availH * 0.20f,
              38f
            ).coerceAtLeast(7.5f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              mainSp * 0.65f,
              availH * 0.20f,
              38f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_top_line, yearText)
            views.setTextViewTextSize(R.id.hijri_top_line, TypedValue.COMPLEX_UNIT_SP, topSp)
            views.setTextColor(R.id.hijri_top_line, secondaryColor)

            views.setTextViewText(R.id.hijri_center_inline, mainText)
            views.setTextViewTextSize(R.id.hijri_center_inline, TypedValue.COMPLEX_UNIT_SP, mainSp)
            views.setTextColor(R.id.hijri_center_inline, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.MERGED_SUBTITLE -> {
            val mainText = data.dayMonthText
            val subText = "${data.yearSuffixText} • ${data.englishCompactText}"

            val mainSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, mainText, ref.dayMonthText, isBold = true),
              availH * 0.42f,
              72f
            ).coerceAtLeast(8f)
            val subSp = minOf(
              maxSpForExactWidth(availW, fontScale, subText, isBold = false, isMedium = true),
              mainSp * 0.66f,
              availH * 0.25f,
              44f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_center_inline, mainText)
            views.setTextViewTextSize(R.id.hijri_center_inline, TypedValue.COMPLEX_UNIT_SP, mainSp)
            views.setTextColor(R.id.hijri_center_inline, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, subText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, subSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          HijriWidgetDateStyle.MINIMAL_DAY_MONTH -> {
            val mainText = data.dayMonthText
            val engText = data.englishCompactText

            val mainSp = minOf(
              maxStableSpForExactWidth(availW, fontScale, mainText, ref.dayMonthText, isBold = true),
              availH * 0.44f,
              76f
            ).coerceAtLeast(8f)
            val engSp = minOf(
              maxSpForExactWidth(availW, fontScale, engText, isBold = false, isMedium = true),
              mainSp * 0.66f,
              availH * 0.25f,
              44f
            ).coerceAtLeast(7.5f)

            views.setTextViewText(R.id.hijri_center_inline, mainText)
            views.setTextViewTextSize(R.id.hijri_center_inline, TypedValue.COMPLEX_UNIT_SP, mainSp)
            views.setTextColor(R.id.hijri_center_inline, primaryColor)

            views.setTextViewText(R.id.hijri_english_date, engText)
            views.setTextViewTextSize(R.id.hijri_english_date, TypedValue.COMPLEX_UNIT_SP, engSp)
            views.setTextColor(R.id.hijri_english_date, secondaryColor)
          }

          else -> Unit
        }
      }

      // Single-tap opens Hijri Calendar inside the app
      val openHijriIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("SOURCE", "HIJRI_DATE_WIDGET")
        putExtra("FEATURE_KEY", "HIJRI")
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        appWidgetId * 100 + 23,
        openHijriIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      views.setOnClickPendingIntent(R.id.hijri_widget_root, pendingIntent)

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    for (appWidgetId in appWidgetIds) {
      updateAppWidget(context, appWidgetManager, appWidgetId)
    }
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    updateAppWidget(context, appWidgetManager, appWidgetId, newOptions)
  }

  override fun onReceive(context: Context, intent: Intent?) {
    super.onReceive(context, intent)
    if (intent?.action == ACTION_UPDATE_HIJRI_WIDGET ||
      intent?.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
    ) {
      updateAllWidgets(context)
    }
  }
}
