package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PrayerScreen
import com.example.ui.PrayerViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.update.AppUpdateManager
import com.example.util.AlertSoundManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: PrayerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AlertSoundManager.stopSound()
    enableHighRefreshRate()
    enableEdgeToEdge()

    // Handle launch intent from widget or notification once outside Compose
    handleFeatureIntent(intent, viewModel)

    // Automatically clean up previously downloaded update APKs to reclaim disk space
    CoroutineScope(Dispatchers.IO).launch {
      AppUpdateManager.cleanUpOldApkFiles(applicationContext)
    }

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDark = when (uiState.appTheme) {
        "light" -> false
        "dark" -> true
        else -> systemDark
      }

      DisposableEffect(isDark) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(
            lightScrim = android.graphics.Color.TRANSPARENT,
            darkScrim = android.graphics.Color.TRANSPARENT,
            detectDarkMode = { isDark }
          ),
          navigationBarStyle = SystemBarStyle.auto(
            lightScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
            darkScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b),
            detectDarkMode = { isDark }
          )
        )
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
        onDispose {}
      }

      MyApplicationTheme(darkTheme = isDark) {
        Surface(modifier = Modifier.fillMaxSize()) {
          PrayerScreen(viewModel = viewModel)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    AlertSoundManager.stopSound()
    handleFeatureIntent(intent, viewModel)
  }

  private fun handleFeatureIntent(intent: Intent?, viewModel: PrayerViewModel) {
    if (intent == null) return
    val source = intent.getStringExtra("SOURCE")
    val featureKey = intent.getStringExtra("FEATURE_KEY")
    val openLocalPrayers = intent.getBooleanExtra("OPEN_LOCAL_PRAYERS", false)

    if (source == null && featureKey == null && !openLocalPrayers) return

    // CRITICAL: Consume and clear intent extras immediately so that
    // subsequent Activity restores, configuration changes, or recompositions
    // NEVER re-trigger one-shot feature intents or cause infinite dialog loops!
    intent.removeExtra("SOURCE")
    intent.removeExtra("FEATURE_KEY")
    intent.removeExtra("OPEN_LOCAL_PRAYERS")

    if (openLocalPrayers || source == "LOCAL_PRAYER_NOTIFICATION" || featureKey == "LOCAL_PRAYERS") {
      viewModel.openLocalPrayers()
    } else if (source == "TASBEEH" || featureKey == "TASBEEH") {
      viewModel.openTasbeeh()
    } else if (source == "FEATURE_TIP" || featureKey != null) {
      when (featureKey) {
        "QIBLA" -> viewModel.openQibla()
        "HIJRI" -> viewModel.openHijri()
        "IMPORTANT_PRAYERS" -> viewModel.openImportantPrayers()
        "CUSTOM_SOUND" -> viewModel.openCustomSound()
        "LANGUAGES" -> viewModel.openLanguage()
        "BUG_REPORT" -> viewModel.openBugReport()
        "DATA_SAVER" -> viewModel.openSettings()
        "NOTIFICATION_PRIORITY" -> viewModel.openSettings()
        "TASBEEH" -> viewModel.openTasbeeh()
        "SUPPORT_WORKS" -> {
          try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.supportkori.com/thequransite")).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(browserIntent)
          } catch (_: Exception) {}
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    // Resume any pending install if user was prompted for unknown sources permission
    AppUpdateManager.resumePendingInstallIfAny(this)
  }

  /**
   * Requests the display panel's highest native refresh rate (e.g. 90Hz, 120Hz, 144Hz)
   * on devices with high-refresh screens to ensure buttery-smooth scrolling, animations,
   * and gestures without device-specific 60Hz throttling.
   */
  private fun enableHighRefreshRate() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val currentDisplay = display
        val currentMode = currentDisplay?.mode
        val supported = currentDisplay?.supportedModes
        val maxMode = if (currentMode != null && supported != null) {
          supported
            .filter {
              it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: supported.maxByOrNull { it.refreshRate }
        } else {
          supported?.maxByOrNull { it.refreshRate }
        }
        if (maxMode != null) {
          val params = window.attributes
          params.preferredDisplayModeId = maxMode.modeId
          window.attributes = params
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        @Suppress("DEPRECATION")
        val defaultDisplay = window.windowManager.defaultDisplay
        @Suppress("DEPRECATION")
        val currentMode = defaultDisplay.mode
        @Suppress("DEPRECATION")
        val modes = defaultDisplay.supportedModes
        val maxMode = modes
          ?.filter {
            it.physicalWidth == currentMode.physicalWidth &&
              it.physicalHeight == currentMode.physicalHeight
          }
          ?.maxByOrNull { it.refreshRate }
          ?: modes?.maxByOrNull { it.refreshRate }
        if (maxMode != null) {
          val params = window.attributes
          params.preferredDisplayModeId = maxMode.modeId
          window.attributes = params
        }
      }
    } catch (_: Exception) {
      // Graceful fallback on devices that restrict display mode override
    }
  }
}

