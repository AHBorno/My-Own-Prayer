package com.example.util

import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import java.util.Locale

/**
 * Pure 5x7 circular dot-matrix glyph renderer modeled after classic Nothing OS display typography.
 * Draws crisp individual circular dots on a uniform integer grid without fake-bold smearing.
 */
object NothingDotMatrix {

  private const val ROWS = 7
  private const val CHAR_GAP_COLS = 1.20f
  private const val SPACE_COLS = 2.75f
  private const val DOT_RADIUS_RATIO = 0.45f
  private const val GRID_HEIGHT_RATIO = 6.90f // 6 pitch steps + 2 * 0.45 dot radius
  const val ASCENT_FACTOR = 0.88f

  private val GLYPHS: Map<Char, Array<String>> = mapOf(
    'A' to arrayOf("..#..", ".#.#.", "#...#", "#...#", "#####", "#...#", "#...#"),
    'B' to arrayOf("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
    'C' to arrayOf(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."),
    'D' to arrayOf("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
    'E' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
    'F' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
    'G' to arrayOf(".###.", "#...#", "#....", "#..##", "#...#", "#...#", ".###."),
    'H' to arrayOf("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'I' to arrayOf("###", ".#.", ".#.", ".#.", ".#.", ".#.", "###"),
    'J' to arrayOf("..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."),
    'K' to arrayOf("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
    'L' to arrayOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
    'M' to arrayOf("#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"),
    'N' to arrayOf("#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"),
    'O' to arrayOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'P' to arrayOf("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
    'Q' to arrayOf(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
    'R' to arrayOf("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
    'S' to arrayOf(".###.", "#...#", "#....", ".###.", "....#", "#...#", ".###."),
    'T' to arrayOf("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
    'U' to arrayOf("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'V' to arrayOf("#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."),
    'W' to arrayOf("#...#", "#...#", "#...#", "#...#", "#.#.#", "##.##", "#...#"),
    'X' to arrayOf("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
    'Y' to arrayOf("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
    'Z' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"),

    '0' to arrayOf(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
    '1' to arrayOf(".#.", "##.", ".#.", ".#.", ".#.", ".#.", "###"),
    '2' to arrayOf(".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"),
    '3' to arrayOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    '4' to arrayOf("#...#", "#...#", "#...#", "#####", "....#", "....#", "....#"),
    '5' to arrayOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to arrayOf(".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    '8' to arrayOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to arrayOf(".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."),

    '-' to arrayOf("...", "...", "...", "###", "...", "...", "..."),
    ',' to arrayOf("..", "..", "..", "..", "..", ".#", "#."),
    '.' to arrayOf(".", ".", ".", ".", ".", ".", "#"),
    ':' to arrayOf(".", ".", "#", ".", ".", "#", "."),
    '\'' to arrayOf("#", "#", ".", ".", ".", ".", "."),
    '’' to arrayOf("#", "#", ".", ".", ".", ".", "."),
    '`' to arrayOf("#", "#", ".", ".", ".", ".", "."),
    '/' to arrayOf("..#", "..#", ".#.", ".#.", ".#.", "#..", "#.."),
    '+' to arrayOf("...", "...", ".#.", "###", ".#.", "...", "..."),
    '•' to arrayOf("..", "..", "##", "##", "..", "..", ".."),
    '·' to arrayOf("..", "..", "##", "##", "..", "..", ".."),
    '°' to arrayOf("##", "##", "..", "..", "..", "..", ".."),
    '(' to arrayOf(".#", "#.", "#.", "#.", "#.", "#.", ".#"),
    ')' to arrayOf("#.", ".#", ".#", ".#", ".#", ".#", "#."),
    '&' to arrayOf(".##..", "#..#.", "#.#..", ".#...", "#.#.#", "#..#.", ".##.#")
  )

  internal fun glyphFor(ch: Char): Array<String>? = GLYPHS[ch]

  fun canRenderAllGlyphs(text: String): Boolean {
    if (text.isEmpty()) return true
    val upper = text.uppercase(Locale.US)
    for (ch in upper) {
      if (ch == ' ' || ch == '\t') continue
      if (!GLYPHS.containsKey(ch)) return false
    }
    return true
  }

  private fun charGapCols(letterSpacingEm: Float): Float =
    (CHAR_GAP_COLS + letterSpacingEm * 8.5f).coerceAtLeast(0.45f)

  private fun spaceCols(letterSpacingEm: Float): Float =
    (SPACE_COLS + letterSpacingEm * 9.5f).coerceAtLeast(1.5f)

  private fun totalColumns(text: String, letterSpacingEm: Float = 0f): Float {
    val upper = text.uppercase(Locale.US)
    val charGap = charGapCols(letterSpacingEm)
    val spaceW = spaceCols(letterSpacingEm)
    var cols = 0f
    var prevWasDrawable = false
    for (ch in upper) {
      if (ch == ' ' || ch == '\t') {
        cols += spaceW
        prevWasDrawable = false
        continue
      }
      val glyph = GLYPHS[ch] ?: continue
      if (prevWasDrawable) {
        cols += charGap
      }
      val glyphW = glyph[0].length
      cols += (glyphW - 1) + (DOT_RADIUS_RATIO * 2f)
      prevWasDrawable = true
    }
    return cols.coerceAtLeast(0f)
  }

  fun capHeightFromTextSize(textSizePx: Float): Float = (textSizePx * ASCENT_FACTOR).coerceAtLeast(1f)

  fun measureWidthPx(text: String, textSizePx: Float, letterSpacingEm: Float = 0f): Float {
    val capH = capHeightFromTextSize(textSizePx)
    val pitch = capH / GRID_HEIGHT_RATIO
    return totalColumns(text, letterSpacingEm) * pitch
  }

  fun drawOnCanvas(
    canvas: Canvas,
    text: String,
    x: Float,
    baselineY: Float,
    textSizePx: Float,
    color: Int,
    align: Paint.Align = Paint.Align.LEFT,
    shadowColor: Int? = null,
    letterSpacingEm: Float = 0f
  ) {
    val capH = capHeightFromTextSize(textSizePx)
    val pitch = capH / GRID_HEIGHT_RATIO
    val radius = (pitch * DOT_RADIUS_RATIO).coerceAtLeast(0.75f)
    val widthPx = totalColumns(text, letterSpacingEm) * pitch
    val charGap = charGapCols(letterSpacingEm)
    val spaceW = spaceCols(letterSpacingEm)

    val startX = when (align) {
      Paint.Align.CENTER -> x - widthPx / 2f
      Paint.Align.RIGHT -> x - widthPx
      Paint.Align.LEFT -> x
    }
    // Place bottom row center just above baselineY
    val topCenterY = baselineY - radius - (ROWS - 1) * pitch

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      style = Paint.Style.FILL
      if (shadowColor != null) {
        setShadowLayer((radius * 0.45f).coerceIn(0.6f, 1.8f), 0f, (radius * 0.45f).coerceIn(0.5f, 1.5f), shadowColor)
      }
    }

    val upper = text.uppercase(Locale.US)
    var cursorCols = 0f
    var prevWasDrawable = false

    for (ch in upper) {
      if (ch == ' ' || ch == '\t') {
        cursorCols += spaceW
        prevWasDrawable = false
        continue
      }
      val glyph = GLYPHS[ch] ?: continue
      if (prevWasDrawable) {
        cursorCols += charGap
      }
      val glyphStartCenterX = startX + (cursorCols + DOT_RADIUS_RATIO) * pitch
      for (rowIdx in 0 until ROWS) {
        val row = glyph[rowIdx]
        val cy = topCenterY + rowIdx * pitch
        for (colIdx in row.indices) {
          if (row[colIdx] == '#') {
            val cx = glyphStartCenterX + colIdx * pitch
            canvas.drawCircle(cx, cy, radius, dotPaint)
          }
        }
      }
      cursorCols += (glyph[0].length - 1) + (DOT_RADIUS_RATIO * 2f)
      prevWasDrawable = true
    }
  }
}

@Composable
fun NothingDotText(
  text: String,
  fontSize: TextUnit,
  color: Color,
  modifier: Modifier = Modifier,
  textAlign: TextAlign = TextAlign.Start,
  letterSpacingEm: Float = 0f
) {
  val density = LocalDensity.current
  val fontPx = with(density) { fontSize.toPx() }
  val capH = NothingDotMatrix.capHeightFromTextSize(fontPx)
  val naturalW = NothingDotMatrix.measureWidthPx(text, fontPx, letterSpacingEm).coerceAtLeast(1f)
  val padPx = (capH * 0.08f).coerceAtLeast(1f)
  val widthDp = with(density) { (naturalW + padPx * 2f).toDp() }
  val heightDp = with(density) { (capH + padPx * 2f).toDp() }

  val charGap = (1.20f + letterSpacingEm * 8.5f).coerceAtLeast(0.45f)
  val spaceW = (2.75f + letterSpacingEm * 9.5f).coerceAtLeast(1.5f)

  Canvas(
    modifier = modifier.size(width = widthDp, height = heightDp)
  ) {
    val availW = (size.width - padPx * 2f).coerceAtLeast(1f)
    val scale = if (naturalW > 0f && availW < naturalW) {
      (availW / naturalW).coerceIn(0.35f, 1f)
    } else {
      1f
    }
    val effectiveTextSize = fontPx * scale
    val effectiveCapH = NothingDotMatrix.capHeightFromTextSize(effectiveTextSize)
    val effectiveW = NothingDotMatrix.measureWidthPx(text, effectiveTextSize, letterSpacingEm)
    val startX = when (textAlign) {
      TextAlign.Center -> (size.width - effectiveW) / 2f
      TextAlign.End, TextAlign.Right -> (size.width - effectiveW - padPx * scale).coerceAtLeast(0f)
      else -> padPx * scale
    }
    val pitch = effectiveCapH / 6.90f
    val radius = (pitch * 0.45f).coerceAtLeast(0.75f)
    val topCenterY = (size.height - (6f * pitch + 2f * radius)) / 2f + radius

    val upper = text.uppercase(Locale.US)
    var cursorCols = 0f
    var prevWasDrawable = false
    for (ch in upper) {
      if (ch == ' ' || ch == '\t') {
        cursorCols += spaceW
        prevWasDrawable = false
        continue
      }
      val glyph = NothingDotMatrix.glyphFor(ch) ?: continue
      if (prevWasDrawable) {
        cursorCols += charGap
      }
      val glyphStartCenterX = startX + (cursorCols + 0.45f) * pitch
      for (rowIdx in 0 until 7) {
        val row = glyph[rowIdx]
        val cy = topCenterY + rowIdx * pitch
        for (colIdx in row.indices) {
          if (row[colIdx] == '#') {
            val cx = glyphStartCenterX + colIdx * pitch
            drawCircle(
              color = color,
              radius = radius,
              center = Offset(cx, cy)
            )
          }
        }
      }
      cursorCols += (glyph[0].length - 1) + 0.90f
      prevWasDrawable = true
    }
  }
}
