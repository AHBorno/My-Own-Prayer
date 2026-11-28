package com.example.ui

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private class EdgeShineSpotPaints(
  val kissShader: RadialGradient,
  val kissPaint: Paint,
  val bloomShader: RadialGradient,
  val bloomPaint: Paint,
  val primaryShader: RadialGradient,
  val primaryPaint: Paint,
  val innerShader: RadialGradient,
  val innerPaint: Paint
)

/**
 * Renders a slow, realistic specular reflection of light gliding smoothly around the
 * polished rounded bezel of the Hero Prayer Card.
 *
 * Precomputes perimeter coordinates into a lookup table and caches native Paint/RadialGradient
 * shaders in drawWithCache inside an isolated graphicsLayer so 120Hz frame ticks allocate zero objects.
 */
@Composable
fun HeroPrayerCardEdgeShine(
  isForbidden: Boolean = false,
  isLightTheme: Boolean = false,
  cornerRadius: Dp = 24.dp,
  modifier: Modifier = Modifier
) {
  val infiniteTransition = rememberInfiniteTransition(label = "hero_card_light_reflection")
  val progressState = infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 18000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "light_reflection_progress"
  )
  key(isForbidden, isLightTheme) {
    Spacer(
      modifier = modifier
        .graphicsLayer {}
        .drawWithCache {
          val forbidden = isForbidden
          val light = isLightTheme
          val w = size.width
          val h = size.height
          if (w <= 0f || h <= 0f) {
            return@drawWithCache onDrawBehind {}
          }

          val outerInset = 1.1.dp.toPx()
          val outerRadiusPx = (cornerRadius.toPx() - outerInset).coerceAtLeast(4f)
          val outerLeft = outerInset
          val outerTop = outerInset
          val outerRight = w - outerInset
          val outerBottom = h - outerInset

          val innerInset = 2.6.dp.toPx()
          val innerRadiusPx = (cornerRadius.toPx() - innerInset).coerceAtLeast(2f)
          val innerLeft = innerInset
          val innerTop = innerInset
          val innerRight = w - innerInset
          val innerBottom = h - innerInset

          val baseRimColor = when {
            forbidden && light -> Color(0xFFEF4444).copy(alpha = 0.55f)
            forbidden -> Color(0xFFEF4444).copy(alpha = 0.42f)
            light -> Color(0xFF0F5132).copy(alpha = 0.62f)
            else -> Color(0xFF10B981).copy(alpha = 0.42f)
          }
          val midEmeraldColor = when {
            forbidden && light -> Color(0xFFEF4444)
            forbidden -> Color(0xFFF87171)
            light -> Color(0xFF146C43)
            else -> Color(0xFF34D399)
          }
          val brightMintColor = when {
            forbidden -> Color(0xFFFCA5A5)
            light -> Color(0xFF7CB89B)
            else -> Color(0xFFA7F3D0)
          }
          val specularCoreColor = when {
            forbidden && light -> Color(0xFFFFF1F2)
            forbidden -> Color(0xFFFFF1F2)
            light -> Color(0xFFFFFFFF)
            else -> Color(0xFFFFFFFF)
          }

        // Precompute rounded-rectangle perimeter points into a fast 128-entry LUT
        val perimeterPath = Path().apply {
          addRoundRect(
            RoundRect(
              rect = Rect(left = outerLeft, top = outerTop, right = outerRight, bottom = outerBottom),
              cornerRadius = CornerRadius(outerRadiusPx, outerRadiusPx)
            )
          )
        }
        val pathMeasure = PathMeasure().apply { setPath(perimeterPath, false) }
        val totalLength = pathMeasure.length
        if (totalLength <= 0f) {
          return@drawWithCache onDrawBehind {}
        }

        val lutSize = 128
        val lutX = FloatArray(lutSize)
        val lutY = FloatArray(lutSize)
        for (i in 0 until lutSize) {
          val pos = pathMeasure.getPosition((i.toFloat() / lutSize) * totalLength)
          lutX[i] = pos.x
          lutY[i] = pos.y
        }

        val reflectionRadius = (w * 0.36f).coerceAtLeast(h * 0.65f)
        val kissRadius = (reflectionRadius * 0.65f).coerceAtLeast(1f)
        val bloomRadius = (reflectionRadius * 0.85f).coerceAtLeast(1f)
        val primaryRadius = reflectionRadius.coerceAtLeast(1f)
        val innerGlowRadius = (reflectionRadius * 0.65f).coerceAtLeast(1f)

        val baseRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 1.4.dp.toPx()
          color = baseRimColor.toArgb()
        }

        val bloomStrokeW = 4.2.dp.toPx()
        val primaryStrokeW = 1.8.dp.toPx()
        val innerStrokeW = 0.8.dp.toPx()

        fun createSpotPaints(intensity: Float): EdgeShineSpotPaints {
          val kissShader = RadialGradient(
            0f, 0f, kissRadius,
            intArrayOf(
              brightMintColor.copy(alpha = 0.11f * intensity).toArgb(),
              midEmeraldColor.copy(alpha = 0.04f * intensity).toArgb(),
              android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0.00f, 0.45f, 1.00f),
            Shader.TileMode.CLAMP
          )
          val kissPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = kissShader
          }

          val bloomShader = RadialGradient(
            0f, 0f, bloomRadius,
            intArrayOf(
              brightMintColor.copy(alpha = 0.48f * intensity).toArgb(),
              midEmeraldColor.copy(alpha = 0.24f * intensity).toArgb(),
              midEmeraldColor.copy(alpha = 0.06f * intensity).toArgb(),
              android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0.00f, 0.38f, 0.75f, 1.00f),
            Shader.TileMode.CLAMP
          )
          val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = bloomStrokeW
            shader = bloomShader
          }

          val primaryShader = RadialGradient(
            0f, 0f, primaryRadius,
            intArrayOf(
              specularCoreColor.copy(alpha = 1.0f * intensity).toArgb(),
              specularCoreColor.copy(alpha = 0.94f * intensity).toArgb(),
              brightMintColor.copy(alpha = 0.86f * intensity).toArgb(),
              midEmeraldColor.copy(alpha = 0.52f * intensity).toArgb(),
              android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0.00f, 0.18f, 0.40f, 0.68f, 1.00f),
            Shader.TileMode.CLAMP
          )
          val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = primaryStrokeW
            shader = primaryShader
          }

          val innerShader = RadialGradient(
            0f, 0f, innerGlowRadius,
            intArrayOf(
              specularCoreColor.copy(alpha = 0.68f * intensity).toArgb(),
              brightMintColor.copy(alpha = 0.32f * intensity).toArgb(),
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0.00f, 0.35f, 0.70f, 1.00f),
            Shader.TileMode.CLAMP
          )
          val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStrokeW
            shader = innerShader
          }

          return EdgeShineSpotPaints(
            kissShader = kissShader,
            kissPaint = kissPaint,
            bloomShader = bloomShader,
            bloomPaint = bloomPaint,
            primaryShader = primaryShader,
            primaryPaint = primaryPaint,
            innerShader = innerShader,
            innerPaint = innerPaint
          )
        }

        val spot1Paints = createSpotPaints(1.0f)
        val spot2Paints = createSpotPaints(0.78f)
        val localMatrix = Matrix()

        onDrawBehind {
          val p1 = progressState.value
          val p2 = (p1 + 0.5f) % 1f
          val nc = drawContext.canvas.nativeCanvas

          // 1. Continuous base bezel
          nc.drawRoundRect(
            outerLeft, outerTop, outerRight, outerBottom,
            outerRadiusPx, outerRadiusPx, baseRimPaint
          )

          fun drawReflectionAt(fraction: Float, paints: EdgeShineSpotPaints) {
            val wrapped = ((fraction % 1f) + 1f) % 1f
            val scaled = wrapped * lutSize
            val idx0 = scaled.toInt() % lutSize
            val idx1 = (idx0 + 1) % lutSize
            val frac = scaled - idx0
            val cx = lutX[idx0] + (lutX[idx1] - lutX[idx0]) * frac
            val cy = lutY[idx0] + (lutY[idx1] - lutY[idx0]) * frac

            localMatrix.setTranslate(cx, cy)
            paints.kissShader.setLocalMatrix(localMatrix)
            paints.bloomShader.setLocalMatrix(localMatrix)
            paints.primaryShader.setLocalMatrix(localMatrix)
            paints.innerShader.setLocalMatrix(localMatrix)

            nc.drawRoundRect(
              outerLeft, outerTop, outerRight, outerBottom,
              outerRadiusPx, outerRadiusPx, paints.kissPaint
            )
            nc.drawRoundRect(
              outerLeft, outerTop, outerRight, outerBottom,
              outerRadiusPx, outerRadiusPx, paints.bloomPaint
            )
            nc.drawRoundRect(
              outerLeft, outerTop, outerRight, outerBottom,
              outerRadiusPx, outerRadiusPx, paints.primaryPaint
            )
            nc.drawRoundRect(
              innerLeft, innerTop, innerRight, innerBottom,
              innerRadiusPx, innerRadiusPx, paints.innerPaint
            )
          }

          drawReflectionAt(p1, spot1Paints)
          drawReflectionAt(p2, spot2Paints)
        }
      }
    )
  }
}

/**
 * Renders the nocturnal emerald mosque, glowing dome aura, crescent moon, starry sky,
 * and sweeping translucent emerald waves inspired by The Quran Site Virtual Card design.
 *
 * Pre-renders the complex vector artwork once into an offscreen ImageBitmap via drawWithCache
 * so scrolling across 90Hz/120Hz/144Hz displays incurs zero per-frame Path/Brush CPU work.
 */
@Composable
fun HeroPrayerCardMosqueBackground(
  isForbidden: Boolean = false,
  isLightTheme: Boolean = false,
  modifier: Modifier = Modifier
) {
  key(isForbidden, isLightTheme) {
    Spacer(
      modifier = modifier.drawWithCache {
        val forbidden = isForbidden
        val light = isLightTheme
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
          return@drawWithCache onDrawBehind {}
        }

        val wInt = w.toInt().coerceAtLeast(1)
        val hInt = h.toInt().coerceAtLeast(1)
        val cachedBitmap = ImageBitmap(wInt, hInt)
        val offscreenCanvas = Canvas(cachedBitmap)
        val drawScope = CanvasDrawScope()

        drawScope.draw(
          density = this,
          layoutDirection = layoutDirection,
          canvas = offscreenCanvas,
          size = Size(wInt.toFloat(), hInt.toFloat())
        ) {
          val cw = size.width
          val ch = size.height

          // 1. Sky background gradient
          if (light) {
            val skyGradient = if (forbidden) {
              Brush.linearGradient(
                colors = listOf(
                  Color(0xFFFFFFFF),
                  Color(0xFFFFF5F6),
                  Color(0xFFFECDD3),
                  Color(0xFFFCA5A5)
                ),
                start = Offset(cw * 0.08f, ch * 0.15f),
                end = Offset(cw, ch * 0.45f)
              )
            } else {
              Brush.linearGradient(
                colors = listOf(
                  Color(0xFFF8FBF9),
                  Color(0xFFE3F1EA),
                  Color(0xFFAAD2BE),
                  Color(0xFF4D9473)
                ),
                start = Offset(cw * 0.10f, ch * 0.18f),
                end = Offset(cw, ch * 0.42f)
              )
            }
            drawRect(brush = skyGradient)

            // Soft sunlit top-left mist keeping prayer typography clean and legible
            val sunGlowCenter = Offset(cw * 0.20f, ch * 0.25f)
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  Color.White.copy(alpha = 0.80f),
                  Color.White.copy(alpha = 0.34f),
                  Color.Transparent
                ),
                center = sunGlowCenter,
                radius = cw * 0.48f
              ),
              center = sunGlowCenter,
              radius = cw * 0.48f
            )

            // Soft diagonal cream cloud streak toward the crescent moon
            val mistStreak = Path().apply {
              moveTo(cw * 0.26f, ch * 0.48f)
              cubicTo(cw * 0.46f, ch * 0.36f, cw * 0.58f, ch * 0.18f, cw * 0.78f, ch * 0.06f)
              lineTo(cw * 0.84f, ch * 0.14f)
              cubicTo(cw * 0.65f, ch * 0.28f, cw * 0.50f, ch * 0.44f, cw * 0.30f, ch * 0.58f)
              close()
            }
            drawPath(
              path = mistStreak,
              brush = Brush.horizontalGradient(
                colors = listOf(
                  Color.White.copy(alpha = 0.32f),
                  Color.White.copy(alpha = 0.22f),
                  Color.Transparent
                ),
                startX = cw * 0.25f,
                endX = cw * 0.85f
              )
            )
          } else {
            val darkBgColors = if (forbidden) {
              listOf(
                Color(0xFF2B060B),
                Color(0xFF3F0A12),
                Color(0xFF1F0407)
              )
            } else {
              listOf(
                Color(0xFF031F16),
                Color(0xFF052B1F),
                Color(0xFF021710)
              )
            }
            drawRect(
              brush = Brush.linearGradient(
                colors = darkBgColors,
                start = Offset(0f, 0f),
                end = Offset(cw, ch)
              )
            )
          }

          val primaryGlowColor = when {
            forbidden && light -> Color(0xFFEF4444)
            forbidden -> Color(0xFFF87171)
            else -> Color(0xFF10B981)
          }
          val brightAccentColor = when {
            forbidden && light -> Color(0xFFFCA5A5)
            forbidden -> Color(0xFFFCA5A5)
            light -> Color(0xFF7CB89B)
            else -> Color(0xFF34D399)
          }
          val secondaryGlowColor = when {
            forbidden -> Color(0xFFDC2626)
            else -> Color(0xFF059669)
          }

          // Distant misty rolling hills in light theme behind the mosque
          if (light) {
            val farHillPath = Path().apply {
              moveTo(0f, ch * 0.56f)
              cubicTo(cw * 0.14f, ch * 0.48f, cw * 0.28f, ch * 0.64f, cw * 0.44f, ch * 0.58f)
              cubicTo(cw * 0.58f, ch * 0.52f, cw * 0.72f, ch * 0.44f, cw, ch * 0.52f)
              lineTo(cw, ch)
              lineTo(0f, ch)
              close()
            }
            drawPath(
              path = farHillPath,
              brush = Brush.verticalGradient(
                colors = if (forbidden) {
                  listOf(
                    Color(0xFFFCA5A5).copy(alpha = 0.26f),
                    Color(0xFFFECACA).copy(alpha = 0.14f),
                    Color.Transparent
                  )
                } else {
                  listOf(
                    Color(0xFF5FA383).copy(alpha = 0.44f),
                    Color(0xFF93C5AD).copy(alpha = 0.24f),
                    Color.Transparent
                  )
                },
                startY = ch * 0.44f,
                endY = ch * 0.85f
              )
            )

            val midHillPath = Path().apply {
              moveTo(0f, ch * 0.66f)
              cubicTo(cw * 0.20f, ch * 0.68f, cw * 0.35f, ch * 0.78f, cw * 0.54f, ch * 0.68f)
              cubicTo(cw * 0.70f, ch * 0.58f, cw * 0.86f, ch * 0.62f, cw, ch * 0.66f)
              lineTo(cw, ch)
              lineTo(0f, ch)
              close()
            }
            drawPath(
              path = midHillPath,
              brush = Brush.verticalGradient(
                colors = if (forbidden) {
                  listOf(
                    Color(0xFFF87171).copy(alpha = 0.22f),
                    Color.Transparent
                  )
                } else {
                  listOf(
                    Color(0xFF2E7857).copy(alpha = 0.36f),
                    Color.Transparent
                  )
                },
                startY = ch * 0.58f,
                endY = ch * 0.90f
              )
            )
          }

          // 2. Starry night sky (dark) or 4-pointed emerald sparkle stars (light)
          drawNightStars(cw, ch, isLightTheme = light, isForbidden = forbidden)

          // 3. Crescent moon in the upper-right sky
          drawSkyCrescentMoon(
            center = Offset(cw * 0.76f, ch * 0.25f),
            radius = (ch * 0.088f).coerceIn(14f, 34f),
            isLightTheme = light,
            isForbidden = forbidden
          )

          // 4. Radial aura behind the mosque domes (bottom-right)
          val glowCenter = Offset(cw * 0.83f, ch * 0.62f)
          val glowRadius = (cw * 0.34f).coerceAtLeast(ch * 0.55f)
          if (!light) {
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  brightAccentColor.copy(alpha = 0.52f),
                  primaryGlowColor.copy(alpha = 0.30f),
                  secondaryGlowColor.copy(alpha = 0.12f),
                  Color.Transparent
                ),
                center = glowCenter,
                radius = glowRadius
              ),
              center = glowCenter,
              radius = glowRadius
            )

            // Secondary soft ambient glow on the bottom-left wave crest
            val leftWaveGlowCenter = Offset(cw * 0.14f, ch * 0.84f)
            val leftWaveGlowRadius = cw * 0.32f
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  primaryGlowColor.copy(alpha = 0.28f),
                  secondaryGlowColor.copy(alpha = 0.10f),
                  Color.Transparent
                ),
                center = leftWaveGlowCenter,
                radius = leftWaveGlowRadius
              ),
              center = leftWaveGlowCenter,
              radius = leftWaveGlowRadius
            )
          }

          // 5. Mosque Silhouette (7-dome & tall minaret complex on the right side)
          val mosqueBrush = when {
            light && forbidden -> Brush.verticalGradient(
              colors = listOf(
                Color(0xFFDC2626),
                Color(0xFFB91C1C),
                Color(0xFF991B1B)
              ),
              startY = ch * 0.30f,
              endY = ch * 0.88f
            )
            light -> Brush.verticalGradient(
              colors = listOf(
                Color(0xFF0A3622),
                Color(0xFF0F5132),
                Color(0xFF146C43)
              ),
              startY = ch * 0.30f,
              endY = ch * 0.88f
            )
            forbidden -> Brush.verticalGradient(
              colors = listOf(Color(0xFF1C0306), Color(0xFF1C0306))
            )
            else -> Brush.verticalGradient(
              colors = listOf(Color(0xFF021810), Color(0xFF021810))
            )
          }

          drawMosqueComplexSilhouette(
            w = cw,
            h = ch,
            baseY = ch * 0.80f,
            startX = cw * 0.63f,
            endX = cw * 0.992f,
            scaleY = 1.0f,
            silhouetteBrush = mosqueBrush,
            silhouetteOutlineColor = null,
            crescentColor = if (light) Color.White else brightAccentColor,
            windowGlowColor = when {
              light && forbidden -> Color(0xFFFEF2F2)
              light -> Color(0xFFD1E7DD)
              else -> primaryGlowColor.copy(alpha = 0.45f)
            },
            isLightTheme = light,
            isForbidden = forbidden
          )

          // 6. Flowing waves across the bottom with luminous crest lines
          drawBottomFlowingWaves(
            w = cw,
            h = ch,
            primaryGlowColor = primaryGlowColor,
            brightAccentColor = brightAccentColor,
            secondaryGlowColor = secondaryGlowColor,
            bottomWaveFillColor = Color(0xFF021A12).copy(alpha = 0.85f),
            alphaMultiplier = 1.0f,
            isLightTheme = light,
            isForbidden = forbidden
          )
        }
        cachedBitmap.prepareToDraw()

        onDrawBehind {
          drawImage(cachedBitmap)
        }
      }
    )
  }
}

private fun DrawScope.drawFourPointStar(
  center: Offset,
  outerRadius: Float,
  color: Color
) {
  val inner = outerRadius * 0.24f
  val path = Path().apply {
    moveTo(center.x, center.y - outerRadius)
    quadraticTo(center.x + inner * 0.45f, center.y - inner * 0.45f, center.x + outerRadius, center.y)
    quadraticTo(center.x + inner * 0.45f, center.y + inner * 0.45f, center.x, center.y + outerRadius)
    quadraticTo(center.x - inner * 0.45f, center.y + inner * 0.45f, center.x - outerRadius, center.y)
    quadraticTo(center.x - inner * 0.45f, center.y - inner * 0.45f, center.x, center.y - outerRadius)
    close()
  }
  drawPath(path = path, color = color)
}

private fun DrawScope.drawNightStars(
  w: Float,
  h: Float,
  isLightTheme: Boolean,
  isForbidden: Boolean
) {
  if (isLightTheme) {
    // 4-pointed emerald (or crimson in forbidden) sparkle stars clustered on upper-right sky
    val sparkles = listOf(
      Triple(0.715f, 0.09f, 5.2f),
      Triple(0.665f, 0.24f, 4.6f),
      Triple(0.835f, 0.22f, 5.4f),
      Triple(0.915f, 0.13f, 6.2f),
      Triple(0.930f, 0.29f, 6.0f),
      Triple(0.865f, 0.37f, 4.8f),
      Triple(0.745f, 0.43f, 5.0f),
      Triple(0.900f, 0.46f, 4.4f),
      Triple(0.610f, 0.47f, 3.8f)
    )
    val starColor = if (isForbidden) {
      Color(0xFFE11D48).copy(alpha = 0.78f)
    } else {
      Color(0xFF0F5132).copy(alpha = 0.88f)
    }
    val d = density.coerceAtLeast(1f) * 0.58f
    for ((rx, ry, sizeDp) in sparkles) {
      drawFourPointStar(
        center = Offset(w * rx, h * ry),
        outerRadius = sizeDp * d,
        color = starColor
      )
    }
    return
  }

  // Nocturnal starfield for Dark Theme
  val stars = listOf(
    Triple(0.052f, 0.24f, 1.4f),
    Triple(0.128f, 0.31f, 1.7f),
    Triple(0.075f, 0.48f, 1.8f),
    Triple(0.055f, 0.54f, 1.2f),
    Triple(0.390f, 0.79f, 1.4f),
    Triple(0.585f, 0.14f, 1.4f),
    Triple(0.715f, 0.11f, 1.6f),
    Triple(0.700f, 0.26f, 1.2f),
    Triple(0.825f, 0.22f, 1.9f),
    Triple(0.930f, 0.32f, 2.1f),
    Triple(0.895f, 0.47f, 1.5f),
    Triple(0.755f, 0.58f, 1.4f),
    Triple(0.685f, 0.72f, 1.3f)
  )

  val haloColor = Color(0xFFA7F3D0).copy(alpha = 0.24f)
  val coreColor = Color(0xFFFEFCE8).copy(alpha = 0.88f)

  for ((rx, ry, radiusDp) in stars) {
    val center = Offset(w * rx, h * ry)
    val r = radiusDp * density.coerceAtLeast(1f) * 0.65f
    drawCircle(
      color = haloColor,
      radius = r * 2.8f,
      center = center
    )
    drawCircle(
      color = coreColor,
      radius = r,
      center = center
    )
  }
}

private fun DrawScope.drawSkyCrescentMoon(
  center: Offset,
  radius: Float,
  isLightTheme: Boolean,
  isForbidden: Boolean
) {
  val outerMoon = Path().apply {
    addOval(Rect(center = center, radius = radius))
  }
  val innerCutout = Path().apply {
    addOval(
      Rect(
        center = Offset(center.x + radius * 0.36f, center.y - radius * 0.24f),
        radius = radius * 0.88f
      )
    )
  }
  val crescentPath = Path().apply {
    op(outerMoon, innerCutout, PathOperation.Difference)
  }

  drawPath(
    path = crescentPath,
    brush = Brush.linearGradient(
      colors = when {
        isLightTheme && isForbidden -> listOf(Color(0xFFFCA5A5), Color(0xFFF87171))
        isLightTheme -> listOf(Color(0xFF198754), Color(0xFF0F5132))
        else -> listOf(Color(0xFFFFFBEB), Color(0xFFFEF08A))
      },
      start = Offset(center.x - radius, center.y - radius),
      end = Offset(center.x + radius, center.y + radius)
    )
  )
}

private fun DrawScope.drawMosqueComplexSilhouette(
  w: Float,
  h: Float,
  baseY: Float,
  startX: Float,
  endX: Float,
  scaleY: Float,
  silhouetteBrush: Brush,
  silhouetteOutlineColor: Color?,
  crescentColor: Color,
  windowGlowColor: Color,
  isLightTheme: Boolean = false,
  isForbidden: Boolean = false
) {
  val spanW = endX - startX
  if (spanW <= 0f) return
  val unitH = h * 0.48f * scaleY

  fun mx(fraction: Float): Float = startX + spanW * fraction
  fun my(fractionAboveBase: Float): Float = baseY - unitH * fractionAboveBase

  val mosquePath = Path()

  // Base foundation block extending down into the waves
  mosquePath.addRect(
    Rect(
      left = mx(0.00f),
      top = my(0.10f),
      right = mx(1.00f),
      bottom = h * 0.96f
    )
  )
  // Stepped upper roof platform under central domes
  mosquePath.addRect(
    Rect(
      left = mx(0.22f),
      top = my(0.18f),
      right = mx(0.82f),
      bottom = my(0.08f)
    )
  )

  // 1. Far-left small dome (0.01 .. 0.11)
  addOnionDomeToPath(
    path = mosquePath,
    centerX = mx(0.06f),
    baseY = my(0.10f),
    domeWidth = spanW * 0.095f,
    domeHeight = unitH * 0.14f,
    spireHeight = unitH * 0.06f
  )

  // 2. Second from left: Raised cupola pavilion with arched windows (0.12 .. 0.22)
  val cupolaLeft = mx(0.13f)
  val cupolaRight = mx(0.21f)
  val cupolaTop = my(0.28f)
  mosquePath.addRect(
    Rect(left = cupolaLeft, top = cupolaTop, right = cupolaRight, bottom = my(0.10f))
  )
  // Cornice ledge
  mosquePath.addRect(
    Rect(
      left = cupolaLeft - spanW * 0.008f,
      top = cupolaTop,
      right = cupolaRight + spanW * 0.008f,
      bottom = cupolaTop + unitH * 0.02f
    )
  )
  addOnionDomeToPath(
    path = mosquePath,
    centerX = (cupolaLeft + cupolaRight) * 0.5f,
    baseY = cupolaTop,
    domeWidth = (cupolaRight - cupolaLeft) * 0.92f,
    domeHeight = unitH * 0.14f,
    spireHeight = unitH * 0.08f
  )

  // 3. Third from left: Medium onion dome (0.23 .. 0.36)
  addOnionDomeToPath(
    path = mosquePath,
    centerX = mx(0.295f),
    baseY = my(0.18f),
    domeWidth = spanW * 0.135f,
    domeHeight = unitH * 0.21f,
    spireHeight = unitH * 0.09f
  )

  // 4. Centerpiece: Grand Main Onion Dome (0.37 .. 0.68)
  val mainDomeCenterX = mx(0.525f)
  val mainDomeBaseY = my(0.18f)
  val mainDomeWidth = spanW * 0.30f
  val mainDomeHeight = unitH * 0.42f
  val mainDomePeakY = mainDomeBaseY - mainDomeHeight

  addOnionDomeToPath(
    path = mosquePath,
    centerX = mainDomeCenterX,
    baseY = mainDomeBaseY,
    domeWidth = mainDomeWidth,
    domeHeight = mainDomeHeight,
    spireHeight = unitH * 0.11f
  )

  // 5. Right of main dome: Secondary onion dome (0.68 .. 0.79)
  addOnionDomeToPath(
    path = mosquePath,
    centerX = mx(0.735f),
    baseY = my(0.16f),
    domeWidth = spanW * 0.11f,
    domeHeight = unitH * 0.17f,
    spireHeight = unitH * 0.07f
  )

  // 6. Tall Multi-Tiered Minaret Tower (0.80 .. 0.90)
  val minCenterX = mx(0.85f)
  val minHalfW = spanW * 0.034f
  // Lower shaft
  mosquePath.addRect(
    Rect(
      left = minCenterX - minHalfW,
      top = my(0.46f),
      right = minCenterX + minHalfW,
      bottom = my(0.10f)
    )
  )
  // First balcony (sherefe)
  mosquePath.addRect(
    Rect(
      left = minCenterX - minHalfW * 1.45f,
      top = my(0.485f),
      right = minCenterX + minHalfW * 1.45f,
      bottom = my(0.455f)
    )
  )
  // Middle shaft
  mosquePath.addRect(
    Rect(
      left = minCenterX - minHalfW * 0.85f,
      top = my(0.64f),
      right = minCenterX + minHalfW * 0.85f,
      bottom = my(0.485f)
    )
  )
  // Second balcony
  mosquePath.addRect(
    Rect(
      left = minCenterX - minHalfW * 1.32f,
      top = my(0.665f),
      right = minCenterX + minHalfW * 1.32f,
      bottom = my(0.635f)
    )
  )
  // Upper lantern section
  mosquePath.addRect(
    Rect(
      left = minCenterX - minHalfW * 0.72f,
      top = my(0.77f),
      right = minCenterX + minHalfW * 0.72f,
      bottom = my(0.665f)
    )
  )
  // Minaret dome & tall spire
  addOnionDomeToPath(
    path = mosquePath,
    centerX = minCenterX,
    baseY = my(0.77f),
    domeWidth = minHalfW * 1.55f,
    domeHeight = unitH * 0.10f,
    spireHeight = unitH * 0.11f
  )

  // 7. Far-right small dome (0.90 .. 0.99)
  addOnionDomeToPath(
    path = mosquePath,
    centerX = mx(0.945f),
    baseY = my(0.12f),
    domeWidth = spanW * 0.09f,
    domeHeight = unitH * 0.14f,
    spireHeight = unitH * 0.06f
  )

  // Draw the unified mosque silhouette
  drawPath(
    path = mosquePath,
    brush = silhouetteBrush
  )
  if (silhouetteOutlineColor != null) {
    drawPath(
      path = mosquePath,
      color = silhouetteOutlineColor,
      style = Stroke(width = 0.9.dp.toPx())
    )
  }

  // Draw the glowing vertical arched windows inside Cupola #2 and Minaret #6
  val cupolaWinW = (cupolaRight - cupolaLeft) * 0.18f
  val cupolaWinH = unitH * 0.08f
  val cupolaWinTop = my(0.23f)
  val cupolaCenter = (cupolaLeft + cupolaRight) * 0.5f
  drawRoundRect(
    color = windowGlowColor,
    topLeft = Offset(cupolaCenter - cupolaWinW * 1.35f, cupolaWinTop),
    size = Size(cupolaWinW, cupolaWinH),
    cornerRadius = CornerRadius(cupolaWinW, cupolaWinW)
  )
  drawRoundRect(
    color = windowGlowColor,
    topLeft = Offset(cupolaCenter + cupolaWinW * 0.35f, cupolaWinTop),
    size = Size(cupolaWinW, cupolaWinH),
    cornerRadius = CornerRadius(cupolaWinW, cupolaWinW)
  )

  val minWinW = minHalfW * 0.36f
  val minWinH = unitH * 0.065f
  val minWinTop = my(0.745f)
  drawRoundRect(
    color = windowGlowColor,
    topLeft = Offset(minCenterX - minWinW * 1.35f, minWinTop),
    size = Size(minWinW, minWinH),
    cornerRadius = CornerRadius(minWinW, minWinW)
  )
  drawRoundRect(
    color = windowGlowColor,
    topLeft = Offset(minCenterX + minWinW * 0.35f, minWinTop),
    size = Size(minWinW, minWinH),
    cornerRadius = CornerRadius(minWinW, minWinH)
  )

  // Warm glowing colonnade arches under the grand pavilion in Light Theme (matching reference art)
  if (isLightTheme) {
    val arcadeCenterY = my(0.03f)
    val arcadeGlowColor = if (isForbidden) {
      Color(0xFFFCA5A5).copy(alpha = 0.55f)
    } else {
      Color(0xFFD9F99D).copy(alpha = 0.52f)
    }
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          windowGlowColor.copy(alpha = 0.90f),
          arcadeGlowColor,
          Color.Transparent
        ),
        center = Offset(mainDomeCenterX, arcadeCenterY),
        radius = mainDomeWidth * 0.72f
      ),
      center = Offset(mainDomeCenterX, arcadeCenterY),
      radius = mainDomeWidth * 0.72f
    )
    val archW = mainDomeWidth * 0.21f
    val archH = unitH * 0.13f
    val archTop = my(0.075f)
    for (offsetIdx in -1..1) {
      val ax = mainDomeCenterX + offsetIdx * (archW * 1.38f) - archW * 0.5f
      drawRoundRect(
        color = windowGlowColor,
        topLeft = Offset(ax, archTop),
        size = Size(archW, archH),
        cornerRadius = CornerRadius(archW * 0.5f, archW * 0.5f)
      )
    }
    // Left arched window under secondary medium dome #3
    val leftArchW = spanW * 0.048f
    val leftArchH = unitH * 0.105f
    drawRoundRect(
      color = windowGlowColor,
      topLeft = Offset(mx(0.295f) - leftArchW * 0.5f, my(0.08f)),
      size = Size(leftArchW, leftArchH),
      cornerRadius = CornerRadius(leftArchW * 0.5f, leftArchW * 0.5f)
    )
  }

  // Draw the Crescent Moon atop the Main Grand Dome spire
  val finialTopY = mainDomePeakY - unitH * 0.11f
  val crescentRadius = (spanW * 0.032f).coerceAtLeast(4.5f)
  val crescentCenter = Offset(mainDomeCenterX, finialTopY - crescentRadius * 0.55f)

  val domeOuterCrescent = Path().apply {
    addOval(Rect(center = crescentCenter, radius = crescentRadius))
  }
  val domeInnerCutout = Path().apply {
    addOval(
      Rect(
        center = Offset(
          crescentCenter.x + crescentRadius * 0.28f,
          crescentCenter.y - crescentRadius * 0.32f
        ),
        radius = crescentRadius * 0.85f
      )
    )
  }
  val domeCrescentPath = Path().apply {
    op(domeOuterCrescent, domeInnerCutout, PathOperation.Difference)
  }
  drawPath(
    path = domeCrescentPath,
    color = crescentColor
  )
}

private fun addOnionDomeToPath(
  path: Path,
  centerX: Float,
  baseY: Float,
  domeWidth: Float,
  domeHeight: Float,
  spireHeight: Float
) {
  val halfW = domeWidth * 0.5f
  val peakY = baseY - domeHeight

  // Drum base under the dome
  path.addRect(
    Rect(
      left = centerX - halfW * 0.88f,
      top = baseY - domeHeight * 0.15f,
      right = centerX + halfW * 0.88f,
      bottom = baseY + domeHeight * 0.10f
    )
  )

  // Ogee / Onion dome curve
  val domeCurve = Path().apply {
    moveTo(centerX - halfW * 0.88f, baseY)
    cubicTo(
      centerX - halfW * 1.12f, baseY - domeHeight * 0.48f,
      centerX - halfW * 0.35f, baseY - domeHeight * 0.82f,
      centerX, peakY
    )
    cubicTo(
      centerX + halfW * 0.35f, baseY - domeHeight * 0.82f,
      centerX + halfW * 1.12f, baseY - domeHeight * 0.48f,
      centerX + halfW * 0.88f, baseY
    )
    close()
  }
  path.addPath(domeCurve)

  // Finial spire mast
  if (spireHeight > 0f) {
    val spireHalfW = (domeWidth * 0.022f).coerceAtLeast(1f)
    path.addRect(
      Rect(
        left = centerX - spireHalfW,
        top = peakY - spireHeight,
        right = centerX + spireHalfW,
        bottom = peakY + 2f
      )
    )
    // Finial decorative orb
    path.addOval(
      Rect(
        center = Offset(centerX, peakY - spireHeight * 0.42f),
        radius = (spireHalfW * 2.2f).coerceAtLeast(1.8f)
      )
    )
  }
}

private fun DrawScope.drawBottomFlowingWaves(
  w: Float,
  h: Float,
  primaryGlowColor: Color,
  brightAccentColor: Color,
  secondaryGlowColor: Color,
  bottomWaveFillColor: Color,
  alphaMultiplier: Float,
  isLightTheme: Boolean = false,
  isForbidden: Boolean = false
) {
  if (isLightTheme) {
    val d = density.coerceAtLeast(1f)
    // Hill Wave 1 (back mint wave dipping gently across left -> center -> rising beneath mosque)
    val backWavePath = Path().apply {
      moveTo(0f, h * 0.63f)
      cubicTo(w * 0.16f, h * 0.67f, w * 0.28f, h * 0.87f, w * 0.45f, h * 0.87f)
      cubicTo(w * 0.62f, h * 0.87f, w * 0.78f, h * 0.74f, w, h * 0.76f)
      lineTo(w, h)
      lineTo(0f, h)
      close()
    }
    drawPath(
      path = backWavePath,
      brush = Brush.verticalGradient(
        colors = if (isForbidden) {
          listOf(
            Color(0xFFFCA5A5).copy(alpha = 0.75f),
            Color(0xFFF87171).copy(alpha = 0.88f),
            Color(0xFFEF4444).copy(alpha = 0.94f)
          )
        } else {
          listOf(
            Color(0xFF5FA383).copy(alpha = 0.82f),
            Color(0xFF287352).copy(alpha = 0.90f),
            Color(0xFF146C43).copy(alpha = 0.95f)
          )
        },
        startY = h * 0.62f,
        endY = h
      )
    )

    // Back wave luminous white-mint crest ribbon
    val backWaveCrest = Path().apply {
      moveTo(0f, h * 0.63f)
      cubicTo(w * 0.16f, h * 0.67f, w * 0.28f, h * 0.87f, w * 0.45f, h * 0.87f)
      cubicTo(w * 0.62f, h * 0.87f, w * 0.78f, h * 0.74f, w, h * 0.76f)
    }
    drawPath(
      path = backWaveCrest,
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.92f),
          Color.White.copy(alpha = 0.72f),
          Color.White.copy(alpha = 0.90f),
          Color.White.copy(alpha = 0.75f)
        )
      ),
      style = Stroke(width = 1.6f * d, cap = StrokeCap.Round)
    )

    // Secondary soft inner cross-ribbon (like the delicate diagonal light sweep in reference art)
    val crossRibbon = Path().apply {
      moveTo(0f, h * 0.71f)
      cubicTo(w * 0.24f, h * 0.86f, w * 0.68f, h * 0.78f, w, h * 0.95f)
    }
    drawPath(
      path = crossRibbon,
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.28f),
          Color.White.copy(alpha = 0.45f),
          Color.White.copy(alpha = 0.20f)
        )
      ),
      style = Stroke(width = 1.1f * d, cap = StrokeCap.Round)
    )

    // Hill Wave 2 (foreground rich emerald sweep rising under the mosque base)
    val frontWavePath = Path().apply {
      moveTo(w * 0.26f, h)
      cubicTo(w * 0.46f, h * 0.93f, w * 0.72f, h * 0.78f, w * 0.89f, h * 0.74f)
      cubicTo(w * 0.94f, h * 0.73f, w * 0.98f, h * 0.74f, w, h * 0.75f)
      lineTo(w, h)
      close()
    }
    drawPath(
      path = frontWavePath,
      brush = Brush.linearGradient(
        colors = if (isForbidden) {
          listOf(
            Color(0xFFF87171).copy(alpha = 0.82f),
            Color(0xFFEF4444).copy(alpha = 0.92f),
            Color(0xFFDC2626).copy(alpha = 0.96f)
          )
        } else {
          listOf(
            Color(0xFF146C43).copy(alpha = 0.88f),
            Color(0xFF0F5132).copy(alpha = 0.95f),
            Color(0xFF0A3622).copy(alpha = 0.98f)
          )
        },
        start = Offset(w * 0.30f, h * 0.75f),
        end = Offset(w, h)
      )
    )

    // Foreground wave crisp white crest highlight
    val frontWaveCrest = Path().apply {
      moveTo(w * 0.26f, h)
      cubicTo(w * 0.46f, h * 0.93f, w * 0.72f, h * 0.78f, w * 0.89f, h * 0.74f)
      cubicTo(w * 0.94f, h * 0.73f, w * 0.98f, h * 0.74f, w, h * 0.75f)
    }
    drawPath(
      path = frontWaveCrest,
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.45f),
          Color.White.copy(alpha = 0.95f),
          Color.White.copy(alpha = 0.78f)
        ),
        startX = w * 0.26f,
        endX = w
      ),
      style = Stroke(width = 1.6f * d, cap = StrokeCap.Round)
    )
    return
  }

  // Nocturnal waves for Dark Theme
  // Wave 1: Upper sweeping ribbon wave from left to right
  val wave1Fill = Path().apply {
    moveTo(0f, h * 0.73f)
    cubicTo(
      w * 0.18f, h * 0.74f,
      w * 0.28f, h * 0.94f,
      w * 0.44f, h * 0.92f
    )
    cubicTo(
      w * 0.58f, h * 0.90f,
      w * 0.64f, h * 0.80f,
      w * 0.78f, h * 0.84f
    )
    cubicTo(
      w * 0.88f, h * 0.87f,
      w * 0.95f, h * 0.92f,
      w, h * 0.94f
    )
    lineTo(w, h)
    lineTo(0f, h)
    close()
  }

  drawPath(
    path = wave1Fill,
    brush = Brush.verticalGradient(
      colors = listOf(
        primaryGlowColor.copy(alpha = 0.24f * alphaMultiplier),
        secondaryGlowColor.copy(alpha = 0.08f * alphaMultiplier),
        Color.Transparent
      ),
      startY = h * 0.72f,
      endY = h
    )
  )

  val wave1Crest = Path().apply {
    moveTo(0f, h * 0.73f)
    cubicTo(
      w * 0.18f, h * 0.74f,
      w * 0.28f, h * 0.94f,
      w * 0.44f, h * 0.92f
    )
    cubicTo(
      w * 0.58f, h * 0.90f,
      w * 0.64f, h * 0.80f,
      w * 0.78f, h * 0.84f
    )
    cubicTo(
      w * 0.88f, h * 0.87f,
      w * 0.95f, h * 0.92f,
      w, h * 0.94f
    )
  }

  drawPath(
    path = wave1Crest,
    brush = Brush.horizontalGradient(
      colors = listOf(
        brightAccentColor.copy(alpha = 0.45f * alphaMultiplier),
        primaryGlowColor.copy(alpha = 0.65f * alphaMultiplier),
        brightAccentColor.copy(alpha = 0.75f * alphaMultiplier),
        primaryGlowColor.copy(alpha = 0.30f * alphaMultiplier)
      )
    ),
    style = Stroke(width = 1.6f * density.coerceAtLeast(1f), cap = StrokeCap.Round)
  )

  // Wave 2: Foreground luminous emerald wave starting from left
  val wave2Fill = Path().apply {
    moveTo(0f, h * 0.78f)
    cubicTo(
      w * 0.15f, h * 0.81f,
      w * 0.24f, h * 0.95f,
      w * 0.38f, h * 0.93f
    )
    cubicTo(
      w * 0.52f, h * 0.91f,
      w * 0.62f, h * 0.82f,
      w * 0.76f, h * 0.86f
    )
    cubicTo(
      w * 0.86f, h * 0.89f,
      w * 0.93f, h * 0.94f,
      w, h * 0.96f
    )
    lineTo(w, h)
    lineTo(0f, h)
    close()
  }

  drawPath(
    path = wave2Fill,
    brush = Brush.horizontalGradient(
      colors = listOf(
        brightAccentColor.copy(alpha = 0.28f * alphaMultiplier),
        primaryGlowColor.copy(alpha = 0.18f * alphaMultiplier),
        secondaryGlowColor.copy(alpha = 0.12f * alphaMultiplier)
      )
    )
  )

  val wave2Crest = Path().apply {
    moveTo(0f, h * 0.78f)
    cubicTo(
      w * 0.15f, h * 0.81f,
      w * 0.24f, h * 0.95f,
      w * 0.38f, h * 0.93f
    )
    cubicTo(
      w * 0.52f, h * 0.91f,
      w * 0.62f, h * 0.82f,
      w * 0.76f, h * 0.86f
    )
    cubicTo(
      w * 0.86f, h * 0.89f,
      w * 0.93f, h * 0.94f,
      w, h * 0.96f
    )
  }

  drawPath(
    path = wave2Crest,
    brush = Brush.horizontalGradient(
      colors = listOf(
        brightAccentColor.copy(alpha = 0.88f * alphaMultiplier),
        primaryGlowColor.copy(alpha = 0.75f * alphaMultiplier),
        brightAccentColor.copy(alpha = 0.55f * alphaMultiplier),
        Color.Transparent
      )
    ),
    style = Stroke(width = 2.0f * density.coerceAtLeast(1f), cap = StrokeCap.Round)
  )

  // Wave 3: Right-side overlapping wave sweeping up in front of the mosque base
  val wave3Fill = Path().apply {
    moveTo(w * 0.45f, h)
    cubicTo(
      w * 0.60f, h * 0.94f,
      w * 0.74f, h * 0.86f,
      w * 0.86f, h * 0.81f
    )
    cubicTo(
      w * 0.92f, h * 0.79f,
      w * 0.97f, h * 0.79f,
      w, h * 0.80f
    )
    lineTo(w, h)
    close()
  }

  drawPath(
    path = wave3Fill,
    brush = Brush.verticalGradient(
      colors = listOf(
        brightAccentColor.copy(alpha = 0.26f * alphaMultiplier),
        bottomWaveFillColor
      ),
      startY = h * 0.78f,
      endY = h
    )
  )

  val wave3Crest = Path().apply {
    moveTo(w * 0.48f, h * 0.98f)
    cubicTo(
      w * 0.62f, h * 0.93f,
      w * 0.75f, h * 0.85f,
      w * 0.86f, h * 0.81f
    )
    cubicTo(
      w * 0.92f, h * 0.79f,
      w * 0.97f, h * 0.79f,
      w, h * 0.80f
    )
  }

  drawPath(
    path = wave3Crest,
    brush = Brush.horizontalGradient(
      colors = listOf(
        Color.Transparent,
        brightAccentColor.copy(alpha = 0.85f * alphaMultiplier),
        primaryGlowColor.copy(alpha = 0.70f * alphaMultiplier)
      ),
      startX = w * 0.48f,
      endX = w
    ),
    style = Stroke(width = 1.6f * density.coerceAtLeast(1f), cap = StrokeCap.Round)
  )
}
