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
import com.example.ui.ThemeRevealHost
import com.example.ui.theme.MyApplicationTheme
import com.example.update.AppUpdateManager
import com.example.util.AlertSoundManager
import com.example.util.FeatureLaunchIntentHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: PrayerViewModel by viewModels()
  private var startedWithFeatureIntent: Boolean = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AlertSoundManager.stopSound()
    enableHighRefreshRate()
    enableEdgeToEdge()

    // Handle launch intent from widget or notification strictly once on fresh creation
    handleFeatureIntent(
      intent = intent,
      viewModel = viewModel,
      isSavedInstanceStateRestored = savedInstanceState != null
    )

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
            darkScrim = android.graphics.Color.TRANSPARENT,
            detectDarkMode = { isDark }
          )
        )
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
        onDispose {}
      }

      ThemeRevealHost(
        currentTheme = uiState.appTheme,
        modifier = Modifier.fillMaxSize()
      ) {
        MyApplicationTheme(darkTheme = isDark) {
          Surface(modifier = Modifier.fillMaxSize()) {
            PrayerScreen(viewModel = viewModel)
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    AlertSoundManager.stopSound()
    if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
      startedWithFeatureIntent = false
    }
    handleFeatureIntent(
      intent = intent,
      viewModel = viewModel,
      isSavedInstanceStateRestored = false
    )
  }

  override fun finish() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP &&
      isTaskRoot &&
      startedWithFeatureIntent &&
      !isChangingConfigurations
    ) {
      startedWithFeatureIntent = false
      finishAndRemoveTask()
    } else {
      super.finish()
    }
  }

  private fun handleFeatureIntent(
    intent: Intent?,
    viewModel: PrayerViewModel,
    isSavedInstanceStateRestored: Boolean
  ) {
    if (intent == null) return
    val hasPayload = FeatureLaunchIntentHelper.hasFeaturePayload(intent)
    if (!hasPayload) {
      setIntent(intent)
      return
    }

    val eventId = intent.getStringExtra(FeatureLaunchIntentHelper.EXTRA_EVENT_ID)
    val shouldProcess = FeatureLaunchIntentHelper.shouldProcessFeatureIntent(
      isSavedInstanceStateRestored = isSavedInstanceStateRestored,
      flags = intent.flags,
      action = intent.action,
      categories = intent.categories,
      hasFeaturePayload = true,
      eventId = eventId,
      isEventConsumed = { id -> FeatureLaunchIntentHelper.isEventConsumed(applicationContext, id) }
    )

    if (!shouldProcess) {
      FeatureLaunchIntentHelper.clearFeatureExtras(intent)
      setIntent(FeatureLaunchIntentHelper.createCleanLauncherIntent(this))
      return
    }

    if (intent.action != Intent.ACTION_MAIN) {
      startedWithFeatureIntent = true
    }
    if (!eventId.isNullOrBlank()) {
      FeatureLaunchIntentHelper.markEventConsumed(applicationContext, eventId)
    }

    val source = intent.getStringExtra(FeatureLaunchIntentHelper.EXTRA_SOURCE)
    val featureKey = intent.getStringExtra(FeatureLaunchIntentHelper.EXTRA_FEATURE_KEY)
    val openLocalPrayers = intent.getBooleanExtra(FeatureLaunchIntentHelper.EXTRA_OPEN_LOCAL_PRAYERS, false)
    val showUpdateDialog = intent.getBooleanExtra(FeatureLaunchIntentHelper.EXTRA_SHOW_UPDATE_DIALOG, false)

    // Strip all feature extras and replace stored Activity intent with a clean launcher intent
    FeatureLaunchIntentHelper.clearFeatureExtras(intent)
    setIntent(FeatureLaunchIntentHelper.createCleanLauncherIntent(this))

    if (showUpdateDialog) {
      viewModel.openUpdateDialogFromNotification()
    } else if (openLocalPrayers || source == "LOCAL_PRAYER_NOTIFICATION" || featureKey == "LOCAL_PRAYERS") {
      viewModel.openLocalPrayers()
    } else if (source == "TASBEEH" || featureKey == "TASBEEH") {
      viewModel.openTasbeeh()
    } else if (source == "FEATURE_TIP" || featureKey != null) {
      when (featureKey) {
        "QIBLA" -> viewModel.openQibla()
        "HIJRI", "HIJRI_PRAYER_LOOKUP" -> viewModel.openHijri()
        "IMPORTANT_PRAYERS" -> viewModel.openImportantPrayers()
        "CUSTOM_SOUND" -> viewModel.openCustomSound()
        "LANGUAGES" -> viewModel.openLanguage()
        "BUG_REPORT" -> viewModel.openBugReport()
        "DATA_SAVER" -> viewModel.openSettings()
        "NOTIFICATION_PRIORITY" -> viewModel.openSettings()
        "TASBEEH" -> viewModel.openTasbeeh()
        "CLOUD_SYNC" -> viewModel.openCloudSync()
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
    viewModel.onAppForeground()
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      viewModel.onAppBackground()
    }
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

