package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure geometry and state helper for the radial circular theme reveal transition.
 */
object ThemeRevealMath {
  fun shouldAnimateThemeChange(currentTheme: String, newTheme: String): Boolean {
    return !currentTheme.equals(newTheme, ignoreCase = true)
  }

  fun resolveHostLocalOrigin(
    originOnScreen: Offset?,
    hostScreenOffset: Offset,
    hostWidth: Float,
    hostHeight: Float
  ): Offset {
    val safeWidth = hostWidth.coerceAtLeast(1f)
    val safeHeight = hostHeight.coerceAtLeast(1f)
    if (originOnScreen == null) {
      return Offset(safeWidth / 2f, safeHeight / 2f)
    }
    return Offset(
      x = (originOnScreen.x - hostScreenOffset.x).coerceIn(0f, safeWidth),
      y = (originOnScreen.y - hostScreenOffset.y).coerceIn(0f, safeHeight)
    )
  }

  fun computeMaxRadius(origin: Offset, width: Float, height: Float): Float {
    val safeWidth = width.coerceAtLeast(0f)
    val safeHeight = height.coerceAtLeast(0f)
    val dx = max(origin.x, safeWidth - origin.x).coerceAtLeast(0f)
    val dy = max(origin.y, safeHeight - origin.y).coerceAtLeast(0f)
    return hypot(dx, dy)
  }

  fun computeCurrentRadius(
    origin: Offset,
    width: Float,
    height: Float,
    progress: Float
  ): Float {
    val clampedProgress = progress.coerceIn(0f, 1f)
    return computeMaxRadius(origin, width, height) * clampedProgress
  }
}

@Stable
class ThemeRevealController internal constructor(
  private val triggerReveal: (newTheme: String, originOnScreen: Offset?, onCommitTheme: (String) -> Unit) -> Unit
) {
  fun switchTheme(
    newTheme: String,
    originOnScreen: Offset?,
    onCommitTheme: (String) -> Unit
  ) {
    triggerReveal(newTheme, originOnScreen, onCommitTheme)
  }
}

val LocalThemeRevealController = staticCompositionLocalOf<ThemeRevealController?> { null }

private val ThemeRevealEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Wraps a root UI container (such as MainActivity content or a standalone Dialog surface)
 * and renders a Telegram-style circular reveal when a theme button is clicked, so the newly
 * selected theme spreads smoothly outward from the exact button that was pressed.
 */
@Composable
fun ThemeRevealHost(
  currentTheme: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val coroutineScope: CoroutineScope = rememberCoroutineScope()
  val rootView = LocalView.current
  val graphicsLayer = rememberGraphicsLayer()
  val latestCurrentTheme by rememberUpdatedState(currentTheme)

  var rootSize by remember { mutableStateOf(IntSize.Zero) }
  var hostScreenOffset by remember { mutableStateOf(Offset.Zero) }
  var frozenSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
  var revealOriginLocal by remember { mutableStateOf(Offset.Zero) }
  var revealTargetTheme by remember { mutableStateOf(currentTheme) }
  var isAnimating by remember { mutableStateOf(false) }
  var activeRevealJob by remember { mutableStateOf<Job?>(null) }
  var revealGeneration by remember { mutableStateOf(0) }
  val revealProgress = remember { Animatable(0f) }

  val controller = remember(coroutineScope, rootView, graphicsLayer) {
    ThemeRevealController { newTheme, originOnScreen, onCommitTheme ->
      if (!ThemeRevealMath.shouldAnimateThemeChange(latestCurrentTheme, newTheme)) {
        onCommitTheme(newTheme)
        return@ThemeRevealController
      }

      activeRevealJob?.cancel()
      val myGen = ++revealGeneration
      activeRevealJob = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
        val canCapture = rootSize.width > 0 &&
          rootSize.height > 0 &&
          graphicsLayer.size.width > 0 &&
          graphicsLayer.size.height > 0

        val snapshot = if (canCapture) {
          try {
            graphicsLayer.toImageBitmap()
          } catch (_: Throwable) {
            null
          }
        } else {
          null
        }

        if (snapshot == null) {
          if (revealGeneration == myGen) {
            isAnimating = false
            frozenSnapshot = null
          }
          onCommitTheme(newTheme)
          return@launch
        }

        val localOrigin = ThemeRevealMath.resolveHostLocalOrigin(
          originOnScreen = originOnScreen,
          hostScreenOffset = hostScreenOffset,
          hostWidth = rootSize.width.toFloat(),
          hostHeight = rootSize.height.toFloat()
        )

        revealOriginLocal = localOrigin
        revealTargetTheme = newTheme
        frozenSnapshot = snapshot
        revealProgress.snapTo(0f)
        isAnimating = true

        // Apply the new theme immediately underneath the frozen old-theme snapshot.
        onCommitTheme(newTheme)

        try {
          // Wait one frame so the newly-themed subtree is composed & laid out before expanding.
          withFrameNanos { }
          revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
              durationMillis = 520,
              easing = ThemeRevealEasing
            )
          )
        } finally {
          if (revealGeneration == myGen) {
            isAnimating = false
            frozenSnapshot = null
            revealProgress.snapTo(0f)
          }
        }
      }
    }
  }

  CompositionLocalProvider(LocalThemeRevealController provides controller) {
    Box(
      propagateMinConstraints = true,
      modifier = modifier
        .onGloballyPositioned { coords ->
          rootSize = coords.size
          if (coords.isAttached) {
            val winPos = coords.positionInWindow()
            val viewLoc = IntArray(2)
            rootView.getLocationOnScreen(viewLoc)
            hostScreenOffset = Offset(
              x = viewLoc[0] + winPos.x,
              y = viewLoc[1] + winPos.y
            )
          }
        }
    ) {
      // Live themed content recorded into graphicsLayer on every draw pass
      Box(
        modifier = Modifier
          .drawWithContent {
            graphicsLayer.record {
              this@drawWithContent.drawContent()
            }
            drawLayer(graphicsLayer)
          }
      ) {
        content()
      }

      // Old-theme snapshot overlay with an expanding circular cutout spreading from the button
      val snapshot = frozenSnapshot
      if (isAnimating && snapshot != null) {
        val waveAccent = when (revealTargetTheme.lowercase()) {
          "dark" -> Color(0xFF34D399)
          "light" -> Color(0xFFF59E0B)
          else -> Color(0xFF10B981)
        }

        Canvas(
          modifier = Modifier
            .matchParentSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
          val progress = revealProgress.value.coerceIn(0f, 1f)
          val currentRadius = ThemeRevealMath.computeCurrentRadius(
            origin = revealOriginLocal,
            width = size.width,
            height = size.height,
            progress = progress
          )

          drawImage(
            image = snapshot,
            dstSize = IntSize(
              width = size.width.roundToInt().coerceAtLeast(1),
              height = size.height.roundToInt().coerceAtLeast(1)
            )
          )

          if (currentRadius > 0.5f) {
            drawCircle(
              color = Color.Transparent,
              radius = currentRadius,
              center = revealOriginLocal,
              blendMode = BlendMode.Clear
            )

            // Soft luminous ripple frontier as the new theme expands
            val fadeAlpha = (1f - progress).coerceIn(0f, 1f)
            if (fadeAlpha > 0.01f) {
              drawCircle(
                color = waveAccent.copy(alpha = 0.24f * fadeAlpha),
                radius = currentRadius,
                center = revealOriginLocal,
                style = Stroke(width = 14.dp.toPx())
              )
              drawCircle(
                color = waveAccent.copy(alpha = 0.65f * fadeAlpha),
                radius = currentRadius,
                center = revealOriginLocal,
                style = Stroke(width = 2.5.dp.toPx())
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Provides a position-tracking [Modifier] and click trigger for any theme option button so
 * tapping it triggers a radial reveal expanding outward from that exact button's center.
 */
@Composable
fun rememberThemeButtonOriginAndTrigger(
  themeMode: String,
  onThemeSelected: (String) -> Unit,
  afterTrigger: (() -> Unit)? = null
): Pair<Modifier, () -> Unit> {
  val controller = LocalThemeRevealController.current
  val view = LocalView.current
  val haptic = LocalHapticFeedback.current
  val screenCenterState = remember(themeMode) { mutableStateOf<Offset?>(null) }
  val latestOnThemeSelected by rememberUpdatedState(onThemeSelected)
  val latestAfterTrigger by rememberUpdatedState(afterTrigger)

  val trackingModifier = Modifier.onGloballyPositioned { coords ->
    if (coords.isAttached) {
      val centerInWindow = coords.boundsInWindow().center
      val viewLoc = IntArray(2)
      view.getLocationOnScreen(viewLoc)
      screenCenterState.value = Offset(
        x = viewLoc[0] + centerInWindow.x,
        y = viewLoc[1] + centerInWindow.y
      )
    }
  }

  val onClick: () -> Unit = {
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    val origin = screenCenterState.value
    if (controller != null) {
      controller.switchTheme(
        newTheme = themeMode,
        originOnScreen = origin,
        onCommitTheme = latestOnThemeSelected
      )
    } else {
      latestOnThemeSelected(themeMode)
    }
    latestAfterTrigger?.invoke()
  }

  return trackingModifier to onClick
}
