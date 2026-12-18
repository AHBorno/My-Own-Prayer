package com.example.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalBatterySaverActive
import com.example.util.AppLanguageHelper
import com.example.util.HijriWidgetDateStyle
import com.example.util.HijriWidgetFontStyle
import com.example.util.HijriWidgetPreferences
import com.example.util.HijriWidgetStyleConfig
import com.example.util.HijriWidgetTextAlign
import com.example.util.NothingDotMatrix
import com.example.util.NothingDotText
import com.example.util.WidgetThemeHelper
import com.example.widget.HijriDateWidgetProvider
import java.util.Locale

@Composable
fun HijriWidgetCustomizerDialog(
  appLanguage: String,
  onDismiss: () -> Unit,
  onSaved: () -> Unit = {}
) {
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val maxDialogHeight = if (isLandscape) {
    (configuration.screenHeightDp.dp - 32.dp).coerceIn(300.dp, 420.dp)
  } else {
    (configuration.screenHeightDp.dp - 56.dp).coerceIn(420.dp, 760.dp)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    )
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(if (isLandscape) 0.88f else 0.94f)
        .widthIn(max = if (isLandscape) 720.dp else 480.dp)
        .heightIn(max = maxDialogHeight)
        .padding(vertical = 8.dp)
        .testTag("hijri_widget_customizer_dialog"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
      HijriWidgetCustomizerContent(
        appLanguage = appLanguage,
        onDismiss = onDismiss,
        onSaved = {
          onSaved()
          onDismiss()
        }
      )
    }
  }
}

private fun Modifier.rotateLayoutMinus90(): Modifier = this
  .layout { measurable, constraints ->
    val swapped = Constraints(
      minWidth = constraints.minHeight,
      maxWidth = constraints.maxHeight,
      minHeight = constraints.minWidth,
      maxHeight = constraints.maxWidth
    )
    val placeable = measurable.measure(swapped)
    layout(placeable.height, placeable.width) {
      placeable.place(
        x = -(placeable.width - placeable.height) / 2,
        y = (placeable.width - placeable.height) / 2
      )
    }
  }
  .graphicsLayer { rotationZ = -90f }

private fun Modifier.rotateLayoutPlus90(): Modifier = this
  .layout { measurable, constraints ->
    val swapped = Constraints(
      minWidth = constraints.minHeight,
      maxWidth = constraints.maxHeight,
      minHeight = constraints.minWidth,
      maxHeight = constraints.maxWidth
    )
    val placeable = measurable.measure(swapped)
    layout(placeable.height, placeable.width) {
      placeable.place(
        x = -(placeable.width - placeable.height) / 2,
        y = (placeable.width - placeable.height) / 2
      )
    }
  }
  .graphicsLayer { rotationZ = 90f }

@Composable
fun HijriWidgetCustomizerContent(
  appLanguage: String,
  modifier: Modifier = Modifier,
  onDismiss: () -> Unit,
  onSaved: (HijriWidgetStyleConfig) -> Unit
) {
  val context = LocalContext.current
  val initialConfig = remember { HijriWidgetPreferences.getConfig(context) }

  var isTransparent by remember { mutableStateOf(initialConfig.isTransparent) }
  var sliderPos by remember { mutableFloatStateOf(initialConfig.colorSliderPosition) }
  var fontColorArgb by remember { mutableStateOf(initialConfig.fontColorArgb) }
  var selectedStyle by remember { mutableStateOf(initialConfig.dateStyle) }
  var selectedFont by remember { mutableStateOf(initialConfig.fontStyle) }
  var selectedWidgetLang by remember { mutableStateOf(initialConfig.language) }
  var isSidewaysRight by remember { mutableStateOf(initialConfig.isSidewaysRight) }
  var selectedAlign by remember { mutableStateOf(initialConfig.textAlign) }
  var lineSpacing by remember { mutableFloatStateOf(initialConfig.lineSpacing) }
  var letterSpacing by remember { mutableFloatStateOf(initialConfig.letterSpacing) }
  var previewDarkWallpaper by remember { mutableStateOf(true) }

  val currentConfig = HijriWidgetStyleConfig(
    isTransparent = isTransparent,
    fontColorArgb = fontColorArgb,
    colorSliderPosition = sliderPos,
    dateStyle = selectedStyle,
    fontStyle = selectedFont,
    language = selectedWidgetLang,
    isSidewaysRight = isSidewaysRight,
    textAlign = selectedAlign,
    lineSpacing = lineSpacing,
    letterSpacing = letterSpacing
  )

  val displayData = remember(selectedWidgetLang) {
    HijriWidgetPreferences.buildDisplayData(context, selectedWidgetLang)
  }

  val baseFontFamily = remember(selectedFont) {
    HijriWidgetPreferences.getComposeFontFamily(selectedFont)
  }
  val posterFontFamily = remember(selectedFont) {
    if (selectedFont == HijriWidgetFontStyle.DEFAULT) {
      HijriWidgetPreferences.getComposeFontFamily(HijriWidgetFontStyle.CONDENSED)
    } else {
      HijriWidgetPreferences.getComposeFontFamily(selectedFont)
    }
  }

  val isLandscapeConfig = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

  @Composable
  fun HeaderSection() {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = AppLanguageHelper.getString("hijri_widget_customizer_title", appLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = AppLanguageHelper.getString("hijri_widget_customizer_sub", appLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(48.dp)
          .testTag("hijri_widget_customizer_close_btn")
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = AppLanguageHelper.getString("close_button", appLanguage),
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }

  @Composable
  fun LivePreviewSection() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = AppLanguageHelper.getString("hijri_widget_preview_label", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { previewDarkWallpaper = !previewDarkWallpaper }
            .testTag("hijri_widget_wallpaper_toggle")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = if (previewDarkWallpaper) Icons.Default.DarkMode else Icons.Default.LightMode,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = AppLanguageHelper.getString("hijri_widget_wallpaper_toggle", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      val wallpaperBrush = if (previewDarkWallpaper) {
        Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F172A), Color(0xFF1E293B)))
      } else {
        Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFFF1F5F9), Color(0xFFDCFCE7)))
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 104.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(wallpaperBrush)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
          .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        val isBatterySaver = LocalBatterySaverActive.current
        val isAppDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val effectiveFontArgb = if (!isTransparent && !isAppDark) {
          WidgetThemeHelper.ensureContrastOnWhite(fontColorArgb)
        } else {
          fontColorArgb
        }
        val textColor = Color(effectiveFontArgb)
        val secondaryTextColor = textColor.copy(
          alpha = if (selectedFont == HijriWidgetFontStyle.NOTHING_DOTS) 0.94f else 0.82f
        )

        val isSideways = selectedStyle == HijriWidgetDateStyle.VERTICAL_SIDEWAYS
        val widgetContainerModifier = if (isTransparent) {
          Modifier
            .fillMaxWidth()
            .padding(
              start = if (isSideways && !isSidewaysRight) 0.dp else 12.dp,
              end = if (isSideways && isSidewaysRight) 0.dp else 12.dp,
              top = 10.dp,
              bottom = 10.dp
            )
        } else {
          val cardBrush = when {
            !isAppDark -> SolidColor(Color.White)
            isBatterySaver -> SolidColor(Color.Black)
            else -> Brush.linearGradient(
              listOf(
                Color(0xFF0E2720),
                Color(0xFF0D1C22),
                Color(0xFF0A131D)
              )
            )
          }
          val borderColor = when {
            !isAppDark -> Color(0xFFCBD5E1)
            isBatterySaver -> Color(0x4010B981)
            else -> Color(0x5510B981)
          }
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBrush)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(
              start = if (isSideways && !isSidewaysRight) 10.dp else 16.dp,
              end = if (isSideways && isSidewaysRight) 10.dp else 16.dp,
              top = 14.dp,
              bottom = 14.dp
            )
        }

        val previewColAlign = when (selectedAlign) {
          HijriWidgetTextAlign.LEFT -> Alignment.Start
          HijriWidgetTextAlign.CENTER -> Alignment.CenterHorizontally
          HijriWidgetTextAlign.RIGHT -> Alignment.End
        }
        val previewRowArr = when (selectedAlign) {
          HijriWidgetTextAlign.LEFT -> Arrangement.Start
          HijriWidgetTextAlign.CENTER -> Arrangement.Center
          HijriWidgetTextAlign.RIGHT -> Arrangement.End
        }
        val previewTextAlign = when (selectedAlign) {
          HijriWidgetTextAlign.LEFT -> TextAlign.Start
          HijriWidgetTextAlign.CENTER -> TextAlign.Center
          HijriWidgetTextAlign.RIGHT -> TextAlign.End
        }
        val previewBoxAlign = when (selectedAlign) {
          HijriWidgetTextAlign.LEFT -> Alignment.CenterStart
          HijriWidgetTextAlign.CENTER -> Alignment.Center
          HijriWidgetTextAlign.RIGHT -> Alignment.CenterEnd
        }
        fun spacedDp(baseDp: Float): Dp = (baseDp * lineSpacing + (lineSpacing - 1f) * 4f).coerceAtLeast(0f).dp

        Box(
          modifier = widgetContainerModifier,
          contentAlignment = Alignment.Center
        ) {
          when (selectedStyle) {
            HijriWidgetDateStyle.NORMAL_INLINE -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.fullHijriText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 17.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(3f)))
                HijriPreviewLabel(
                  text = displayData.englishFullText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.HERO_DAY_INLINE -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = previewRowArr
                ) {
                  HijriPreviewLabel(
                    text = "${displayData.dayText} ",
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 26.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacingEm = letterSpacing
                  )
                  HijriPreviewLabel(
                    text = displayData.monthYearText,
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 15.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacingEm = letterSpacing
                  )
                }
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.englishFullText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.SPLIT_DAY_LEFT -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = previewRowArr
              ) {
                HijriPreviewLabel(
                  text = displayData.dayText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 32.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.Center) {
                  HijriPreviewLabel(
                    text = displayData.monthYearText,
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 15.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacingEm = letterSpacing
                  )
                  Spacer(modifier = Modifier.height(spacedDp(2f)))
                  HijriPreviewLabel(
                    text = displayData.englishFullText,
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 10.5.sp,
                    color = secondaryTextColor,
                    letterSpacingEm = letterSpacing
                  )
                }
              }
            }

            HijriWidgetDateStyle.MONTH_TOP -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.monthYearText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 12.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.dayText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 26.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.englishFullText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 10.5.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.MONTH_BOTTOM -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.dayText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 26.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.monthYearText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 12.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.englishFullText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 10.5.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.EDITORIAL_TRIAD -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.yearSuffixText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.sp,
                  color = secondaryTextColor,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.dayMonthText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 18.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = displayData.englishFullText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 10.5.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.MERGED_SUBTITLE -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.dayMonthText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 18.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(3f)))
                HijriPreviewLabel(
                  text = "${displayData.yearSuffixText} • ${displayData.englishCompactText}",
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.MINIMAL_DAY_MONTH -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.dayMonthText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 19.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(3f)))
                HijriPreviewLabel(
                  text = displayData.englishCompactText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.sp,
                  color = secondaryTextColor,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.EDITORIAL_SLANTED -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                Box(
                  modifier = Modifier
                    .padding(end = 12.dp)
                    .drawWithContent {
                      val nc = drawContext.canvas.nativeCanvas
                      nc.save()
                      nc.skew(-0.20f, 0f)
                      nc.translate(size.height * 0.20f, 0f)
                      drawContent()
                      nc.restore()
                    }
                ) {
                  HijriPreviewLabel(
                    text = displayData.paddedDayText,
                    fontStyle = selectedFont,
                    fontFamily = posterFontFamily,
                    fontSize = 44.sp,
                    lineHeight = 44.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = previewTextAlign,
                    letterSpacingEm = letterSpacing
                  )
                }
                Spacer(modifier = Modifier.height(spacedDp(4f)))
                HijriPreviewLabel(
                  text = displayData.monthYearText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 15.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(1.5f)))
                HijriPreviewLabel(
                  text = displayData.weekdayText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 11.5.sp,
                  color = textColor.copy(alpha = 0.88f),
                  fontWeight = FontWeight.Medium,
                  textAlign = previewTextAlign,
                  maxLines = 1,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(1.5f)))
                HijriPreviewLabel(
                  text = displayData.englishCompactText,
                  fontStyle = selectedFont,
                  fontFamily = baseFontFamily,
                  fontSize = 10.sp,
                  color = textColor.copy(alpha = 0.72f),
                  textAlign = previewTextAlign,
                  maxLines = 1,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(6f)))
                Box(
                  modifier = Modifier
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF43F5E))
                )
              }
            }

            HijriWidgetDateStyle.VERTICAL_SIDEWAYS -> {
              val isEn = selectedWidgetLang == AppLanguageHelper.LANG_EN
              val topLine = if (isEn) {
                displayData.dayDashMonthText.uppercase(Locale.US)
              } else {
                displayData.dayDashMonthText
              }
              val bottomLine = if (isEn) {
                "${displayData.shortWeekdayText.uppercase(Locale.US)} • ${displayData.yearSuffixText.uppercase(Locale.US)}"
              } else {
                "${displayData.shortWeekdayText} • ${displayData.yearSuffixText}"
              }

              Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = if (isSidewaysRight) Alignment.CenterEnd else Alignment.CenterStart
              ) {
                Column(
                  modifier = if (isSidewaysRight) {
                    Modifier.rotateLayoutPlus90()
                  } else {
                    Modifier.rotateLayoutMinus90()
                  },
                  horizontalAlignment = previewColAlign
                ) {
                  HijriPreviewLabel(
                    text = topLine,
                    fontStyle = selectedFont,
                    fontFamily = posterFontFamily,
                    fontSize = 15.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = previewTextAlign,
                    maxLines = 1,
                    softWrap = false,
                    letterSpacingEm = letterSpacing
                  )
                  Spacer(modifier = Modifier.height(spacedDp(1.5f)))
                  HijriPreviewLabel(
                    text = displayData.englishCompactText,
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 10.sp,
                    color = secondaryTextColor,
                    fontWeight = FontWeight.Medium,
                    textAlign = previewTextAlign,
                    maxLines = 1,
                    softWrap = false,
                    letterSpacingEm = letterSpacing
                  )
                  Spacer(modifier = Modifier.height(spacedDp(1.5f)))
                  HijriPreviewLabel(
                    text = bottomLine,
                    fontStyle = selectedFont,
                    fontFamily = posterFontFamily,
                    fontSize = 13.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = previewTextAlign,
                    maxLines = 1,
                    softWrap = false,
                    letterSpacingEm = letterSpacing
                  )
                }
              }
            }

            HijriWidgetDateStyle.CONDENSED_POSTER -> {
              val isEn = selectedWidgetLang == AppLanguageHelper.LANG_EN
              val weekUpper = if (isEn) {
                displayData.shortWeekdayText.uppercase(Locale.US)
              } else {
                displayData.shortWeekdayText
              }
              val gregUpper = if (isEn) {
                displayData.englishCompactText.uppercase(Locale.US)
              } else {
                displayData.englishCompactText
              }
              val monthYearUpper = if (isEn) {
                displayData.monthYearText.uppercase(Locale.US)
              } else {
                displayData.monthYearText
              }

              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = previewRowArr
                ) {
                  HijriPreviewLabel(
                    text = displayData.paddedDayText,
                    fontStyle = selectedFont,
                    fontFamily = posterFontFamily,
                    fontSize = 42.sp,
                    lineHeight = 42.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacingEm = letterSpacing
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(verticalArrangement = Arrangement.Center) {
                    HijriPreviewLabel(
                      text = weekUpper,
                      fontStyle = selectedFont,
                      fontFamily = posterFontFamily,
                      fontSize = 19.sp,
                      lineHeight = 20.sp,
                      color = textColor,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      letterSpacingEm = letterSpacing
                    )
                    Spacer(modifier = Modifier.height(spacedDp(1.5f)))
                    HijriPreviewLabel(
                      text = gregUpper,
                      fontStyle = selectedFont,
                      fontFamily = posterFontFamily,
                      fontSize = 11.5.sp,
                      color = secondaryTextColor,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      letterSpacingEm = letterSpacing
                    )
                  }
                }
                Spacer(modifier = Modifier.height(spacedDp(2f)))
                HijriPreviewLabel(
                  text = monthYearUpper,
                  fontStyle = selectedFont,
                  fontFamily = posterFontFamily,
                  fontSize = 15.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  letterSpacingEm = letterSpacing
                )
              }
            }

            HijriWidgetDateStyle.WEEK_STRIP -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacedDp(6f))
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Bottom
                ) {
                  HijriPreviewLabel(
                    text = displayData.englishCompactText,
                    fontStyle = selectedFont,
                    fontFamily = baseFontFamily,
                    fontSize = 10.sp,
                    color = secondaryTextColor,
                    maxLines = 1,
                    letterSpacingEm = letterSpacing
                  )
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    HijriPreviewLabel(
                      text = displayData.monthNameText,
                      fontStyle = selectedFont,
                      fontFamily = baseFontFamily,
                      fontSize = 15.sp,
                      color = textColor,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      letterSpacingEm = letterSpacing
                    )
                    HijriPreviewLabel(
                      text = displayData.yearSuffixText,
                      fontStyle = selectedFont,
                      fontFamily = baseFontFamily,
                      fontSize = 9.5.sp,
                      color = secondaryTextColor,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      modifier = Modifier.padding(bottom = 1.dp),
                      letterSpacingEm = letterSpacing
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                  displayData.weekStripDays.forEach { dayItem ->
                    Column(
                      modifier = Modifier.weight(1f),
                      horizontalAlignment = previewColAlign,
                      verticalArrangement = Arrangement.spacedBy(spacedDp(4f))
                    ) {
                      HijriPreviewLabel(
                        text = dayItem.weekdayLabel,
                        fontStyle = selectedFont,
                        fontFamily = baseFontFamily,
                        fontSize = 9.sp,
                        color = if (dayItem.isToday) textColor else secondaryTextColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = previewTextAlign,
                        maxLines = 1,
                        letterSpacingEm = letterSpacing
                      )
                      Box(
                        modifier = Modifier
                          .then(
                            if (dayItem.isToday) {
                              Modifier.border(1.5.dp, textColor, RoundedCornerShape(50))
                            } else {
                              Modifier
                            }
                          )
                          .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = previewBoxAlign
                      ) {
                        HijriPreviewLabel(
                          text = dayItem.hijriDayText,
                          fontStyle = selectedFont,
                          fontFamily = baseFontFamily,
                          fontSize = 12.sp,
                          color = if (dayItem.isToday) textColor else secondaryTextColor,
                          fontWeight = if (dayItem.isToday) FontWeight.Bold else FontWeight.Medium,
                          textAlign = previewTextAlign,
                          maxLines = 1,
                          letterSpacingEm = letterSpacing
                        )
                      }
                    }
                  }
                }
              }
            }

            HijriWidgetDateStyle.TALL_MINIMALIST -> {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = previewColAlign
              ) {
                HijriPreviewLabel(
                  text = displayData.paddedDayText,
                  fontStyle = selectedFont,
                  fontFamily = posterFontFamily,
                  fontSize = 46.sp,
                  lineHeight = 46.sp,
                  color = textColor,
                  fontWeight = FontWeight.Bold,
                  textAlign = previewTextAlign,
                  letterSpacingEm = letterSpacing
                )
                Spacer(modifier = Modifier.height(spacedDp(4f)))
                HijriPreviewLabel(
                  text = displayData.weekdayHijriMonthYearText,
                  fontStyle = selectedFont,
                  fontFamily = posterFontFamily,
                  fontSize = 14.sp,
                  color = textColor,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = previewTextAlign,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  letterSpacingEm = letterSpacing
                )
              }
            }
          }
        }
      }
    }
  }

  @Composable
  fun ControlsBody() {
    // 3. Transparent Background Toggle
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      modifier = Modifier
        .fillMaxWidth()
        .clickable { isTransparent = !isTransparent }
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = AppLanguageHelper.getString("hijri_widget_transparent_label", appLanguage),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = AppLanguageHelper.getString("hijri_widget_transparent_desc", appLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
          checked = isTransparent,
          onCheckedChange = { isTransparent = it },
          modifier = Modifier.testTag("hijri_widget_transparent_switch")
        )
      }
    }

    // 4. Single Font Color Selection Slider
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = AppLanguageHelper.getString("hijri_widget_font_color_label", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(fontColorArgb))
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
      }

      SingleColorSelectionSlider(
        position = sliderPos,
        selectedColor = Color(fontColorArgb),
        onPositionChange = { newPos ->
          sliderPos = newPos
          fontColorArgb = HijriWidgetPreferences.colorFromSliderPosition(newPos)
        }
      )
    }

    // 5. Date Layout Styles (13 styles in balanced 2-column grid)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = AppLanguageHelper.getString("hijri_widget_layout_style_label", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      val styles = HijriWidgetDateStyle.entries
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        styles.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            pair.forEach { style ->
              val isSelected = selectedStyle == style
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 52.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { selectedStyle = style }
                  .testTag("hijri_widget_style_${style.id}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = HijriWidgetPreferences.getStyleTitle(style, appLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  if (isSelected) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    if (selectedStyle == HijriWidgetDateStyle.VERTICAL_SIDEWAYS) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = AppLanguageHelper.getString("widget_sideways_edge_label", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )

        val edgeOptions = listOf(
          false to AppLanguageHelper.getString("widget_sideways_left_edge", appLanguage),
          true to AppLanguageHelper.getString("widget_sideways_right_edge", appLanguage)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          edgeOptions.forEach { (rightSide, label) ->
            val isSelected = isSidewaysRight == rightSide
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { isSidewaysRight = rightSide }
                .testTag(if (rightSide) "hijri_widget_sideways_right" else "hijri_widget_sideways_left")
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }

    // 6. Font Style Selector (below Layout Style selector, each card previews its font)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = AppLanguageHelper.getString("hijri_widget_font_style_label", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      val fonts = HijriWidgetFontStyle.entries
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fonts.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            pair.forEach { font ->
              val isSelected = selectedFont == font
              val previewFontFamily = remember(font) {
                HijriWidgetPreferences.getComposeFontFamily(font)
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 52.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { selectedFont = font }
                  .testTag("hijri_widget_font_${font.id}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  HijriPreviewLabel(
                    text = HijriWidgetPreferences.getFontTitle(font, appLanguage),
                    fontStyle = font,
                    fontFamily = previewFontFamily,
                    fontSize = 13.sp,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  if (isSelected) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    // 6b. Font Alignment (Left / Center / Right)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = AppLanguageHelper.getString("hijri_widget_text_align_label", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      val alignOptions = listOf(
        Triple(HijriWidgetTextAlign.LEFT, Icons.Default.FormatAlignLeft, "left"),
        Triple(HijriWidgetTextAlign.CENTER, Icons.Default.FormatAlignCenter, "center"),
        Triple(HijriWidgetTextAlign.RIGHT, Icons.Default.FormatAlignRight, "right")
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        alignOptions.forEach { (alignOpt, iconVec, tagSuffix) ->
          val isSelected = selectedAlign == alignOpt
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { selectedAlign = alignOpt }
              .testTag("hijri_widget_align_$tagSuffix")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = iconVec,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = HijriWidgetPreferences.getAlignTitle(alignOpt, appLanguage),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    // 6c. Line Spacing & Letter Spacing Sliders
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = AppLanguageHelper.getString("hijri_widget_line_spacing_label", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = String.format(Locale.US, "%.2fx", lineSpacing),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
          )
          if (kotlin.math.abs(lineSpacing - HijriWidgetPreferences.DEFAULT_LINE_SPACING) > 0.01f) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { lineSpacing = HijriWidgetPreferences.DEFAULT_LINE_SPACING }
                .testTag("hijri_widget_line_spacing_reset")
            ) {
              Text(
                text = AppLanguageHelper.getString("hijri_widget_spacing_reset", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
      }
      Slider(
        value = lineSpacing,
        onValueChange = { lineSpacing = it.coerceIn(HijriWidgetPreferences.MIN_LINE_SPACING, HijriWidgetPreferences.MAX_LINE_SPACING) },
        valueRange = HijriWidgetPreferences.MIN_LINE_SPACING..HijriWidgetPreferences.MAX_LINE_SPACING,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hijri_widget_line_spacing_slider")
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = AppLanguageHelper.getString("hijri_widget_letter_spacing_label", appLanguage),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = String.format(Locale.US, "%+.2f em", letterSpacing),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
          )
          if (kotlin.math.abs(letterSpacing - HijriWidgetPreferences.DEFAULT_LETTER_SPACING) > 0.005f) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { letterSpacing = HijriWidgetPreferences.DEFAULT_LETTER_SPACING }
                .testTag("hijri_widget_letter_spacing_reset")
            ) {
              Text(
                text = AppLanguageHelper.getString("hijri_widget_spacing_reset", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
      }
      Slider(
        value = letterSpacing,
        onValueChange = { letterSpacing = it.coerceIn(HijriWidgetPreferences.MIN_LETTER_SPACING, HijriWidgetPreferences.MAX_LETTER_SPACING) },
        valueRange = HijriWidgetPreferences.MIN_LETTER_SPACING..HijriWidgetPreferences.MAX_LETTER_SPACING,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hijri_widget_letter_spacing_slider")
      )
    }

    // 7. Independent Widget Language Selector
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = AppLanguageHelper.getString("hijri_widget_language_label", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      val langOptions = listOf(
        AppLanguageHelper.LANG_EN to "English",
        AppLanguageHelper.LANG_BN to "বাংলা",
        AppLanguageHelper.LANG_AR to "العربية"
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        langOptions.forEach { (code, label) ->
          val isSelected = selectedWidgetLang == code
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { selectedWidgetLang = code }
              .testTag("hijri_widget_lang_$code")
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }
    }
  }

  @Composable
  fun SaveButton() {
    // 8. Full-Width Save & Apply Button (pinned and never cut off)
    Button(
      onClick = {
        HijriWidgetPreferences.saveConfig(context, currentConfig)
        HijriDateWidgetProvider.updateAllWidgets(context)
        Toast.makeText(
          context,
          AppLanguageHelper.getString("hijri_widget_saved_msg", appLanguage),
          Toast.LENGTH_SHORT
        ).show()
        onSaved(currentConfig)
      },
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .testTag("hijri_widget_save_btn"),
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
      Icon(
        imageVector = Icons.Default.CalendarMonth,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = AppLanguageHelper.getString("hijri_widget_save_apply", appLanguage),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 2
      )
    }
  }

  if (isLandscapeConfig) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      HeaderSection()
      LivePreviewSection()
      ControlsBody()
      SaveButton()
    }
  } else {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      HeaderSection()
      LivePreviewSection()
      Column(
        modifier = Modifier
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        ControlsBody()
      }
      SaveButton()
    }
  }
}

@Composable
private fun HijriPreviewLabel(
  text: String,
  fontStyle: HijriWidgetFontStyle,
  fontFamily: FontFamily?,
  fontSize: TextUnit,
  color: Color,
  modifier: Modifier = Modifier,
  fontWeight: FontWeight = FontWeight.Normal,
  lineHeight: TextUnit = TextUnit.Unspecified,
  textAlign: TextAlign = TextAlign.Start,
  maxLines: Int = Int.MAX_VALUE,
  softWrap: Boolean = true,
  overflow: TextOverflow = TextOverflow.Clip,
  letterSpacingEm: Float = 0f
) {
  if (fontStyle == HijriWidgetFontStyle.NOTHING_DOTS && NothingDotMatrix.canRenderAllGlyphs(text)) {
    NothingDotText(
      text = text,
      fontSize = fontSize,
      color = color,
      modifier = modifier,
      textAlign = textAlign,
      letterSpacingEm = letterSpacingEm
    )
  } else {
    Text(
      text = text,
      color = color,
      fontFamily = fontFamily,
      fontSize = fontSize,
      lineHeight = lineHeight,
      fontWeight = fontWeight,
      textAlign = textAlign,
      letterSpacing = letterSpacingEm.em,
      maxLines = maxLines,
      softWrap = softWrap,
      overflow = overflow,
      modifier = modifier
    )
  }
}

@Composable
private fun SingleColorSelectionSlider(
  position: Float,
  selectedColor: Color,
  onPositionChange: (Float) -> Unit
) {
  var barWidthPx by remember { mutableFloatStateOf(1f) }
  val stopColors = remember {
    HijriWidgetPreferences.COLOR_SLIDER_STOPS.map { Color(it.second) }
  }
  val outlineColor = MaterialTheme.colorScheme.outline

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
      .pointerInput(Unit) {
        detectTapGestures { offset ->
          val newPos = (offset.x / barWidthPx).coerceIn(0f, 1f)
          onPositionChange(newPos)
        }
      }
      .pointerInput(Unit) {
        detectHorizontalDragGestures { change, _ ->
          change.consume()
          val newPos = (change.position.x / barWidthPx).coerceIn(0f, 1f)
          onPositionChange(newPos)
        }
      }
      .testTag("hijri_widget_color_slider"),
    contentAlignment = Alignment.Center
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(22.dp)
    ) {
      val radius = size.height / 2f
      drawRoundRect(
        brush = Brush.horizontalGradient(colors = stopColors),
        cornerRadius = CornerRadius(radius, radius)
      )
      drawRoundRect(
        color = outlineColor.copy(alpha = 0.45f),
        cornerRadius = CornerRadius(radius, radius),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
      )

      val thumbX = (position.coerceIn(0f, 1f) * (size.width - size.height)) + radius
      val center = Offset(thumbX, radius)
      drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = radius + 5f, center = center)
      drawCircle(color = Color.White, radius = radius + 3f, center = center)
      drawCircle(color = selectedColor, radius = radius - 1.5f, center = center)
    }
  }
}
