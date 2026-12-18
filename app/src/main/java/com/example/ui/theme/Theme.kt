package com.example.ui.theme

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.WidgetThemeHelper

val LocalBatterySaverActive = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = EmeraldPrimaryContainerDark,
  onPrimaryContainer = EmeraldOnPrimaryContainerDark,
  secondary = GoldSecondaryDark,
  onSecondary = GoldOnSecondaryDark,
  secondaryContainer = GoldSecondaryContainerDark,
  onSecondaryContainer = GoldOnSecondaryContainerDark,
  surface = SurfaceDark,
  surfaceVariant = SurfaceVariantDark,
  onSurface = OnSurfaceDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  background = SurfaceDark,
  onBackground = OnSurfaceDark
)

private val OledDarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = Color(0xFF043B2C),
  onPrimaryContainer = EmeraldOnPrimaryContainerDark,
  secondary = GoldSecondaryDark,
  onSecondary = GoldOnSecondaryDark,
  secondaryContainer = GoldSecondaryContainerDark,
  onSecondaryContainer = GoldOnSecondaryContainerDark,
  surface = Color.Black,
  surfaceDim = Color.Black,
  surfaceBright = Color(0xFF0A0F0D),
  surfaceContainerLowest = Color.Black,
  surfaceContainerLow = Color.Black,
  surfaceContainer = Color.Black,
  surfaceContainerHigh = Color.Black,
  surfaceContainerHighest = Color(0xFF0A100E),
  surfaceVariant = Color(0xFF0D1512),
  onSurface = OnSurfaceDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  background = Color.Black,
  onBackground = OnSurfaceDark,
  outlineVariant = Color(0xFF1F2D27)
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimaryLight,
  onPrimary = EmeraldOnPrimaryLight,
  primaryContainer = EmeraldPrimaryContainerLight,
  onPrimaryContainer = EmeraldOnPrimaryContainerLight,
  secondary = GoldSecondaryLight,
  onSecondary = GoldOnSecondaryLight,
  secondaryContainer = GoldSecondaryContainerLight,
  onSecondaryContainer = GoldOnSecondaryContainerLight,
  surface = SurfaceLight,
  surfaceVariant = SurfaceVariantLight,
  onSurface = OnSurfaceLight,
  onSurfaceVariant = OnSurfaceVariantLight,
  background = Color(0xFFF1F5F9),
  onBackground = OnSurfaceLight
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Use intentional emerald & gold palette
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var isBatterySaver by remember(context) {
    mutableStateOf(WidgetThemeHelper.isBatterySaverEnabled(context))
  }

  DisposableEffect(context, lifecycleOwner) {
    val syncState: (Boolean) -> Unit = { refreshWidgets ->
      val active = WidgetThemeHelper.isBatterySaverEnabled(context)
      if (isBatterySaver != active) {
        isBatterySaver = active
        if (refreshWidgets) {
          WidgetThemeHelper.updateAllAppWidgets(context)
        }
      }
    }

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
          syncState(true)
        }
      }
    }

    val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        syncState(true)
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      try {
        context.unregisterReceiver(receiver)
      } catch (_: Exception) {
      }
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
    }
  }

  var lastSyncedAppearance by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }
  LaunchedEffect(darkTheme, isBatterySaver) {
    val current = darkTheme to isBatterySaver
    if (lastSyncedAppearance != null && lastSyncedAppearance != current) {
      WidgetThemeHelper.updateAllAppWidgets(context)
    }
    lastSyncedAppearance = current
  }

  val colorScheme = when {
    darkTheme && isBatterySaver -> OledDarkColorScheme
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = view.context.findActivity()?.window
      if (window != null) {
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.isAppearanceLightStatusBars = !darkTheme
        insetsController.isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(LocalBatterySaverActive provides isBatterySaver) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content
    )
  }
}
