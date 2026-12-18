package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cloud.CloudPreferencesRepository
import com.example.cloud.GoogleAuthManager
import com.example.repository.PrayerRepository
import com.example.ui.HijriWidgetCustomizerContent
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppLanguageHelper
import com.example.util.DataSaverManager
import com.example.util.NetworkConnectivityMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Launched when a user holds (long-presses) the Hijri Date widget and taps the system Reconfigure /
 * Customize button (Android 12+) or initially configures the widget from the system launcher.
 */
class HijriWidgetConfigActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val appWidgetId = intent?.extras?.getInt(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID
    ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    val cancelIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    setResult(Activity.RESULT_CANCELED, cancelIntent)

    val repo = PrayerRepository(this)
    val savedTheme = repo.getAppTheme()
    val appLang = AppLanguageHelper.getSavedLanguage(this)

    setContent {
      val systemDark = isSystemInDarkTheme()
      val isDark = when (savedTheme) {
        "light" -> false
        "dark" -> true
        else -> systemDark
      }

      MyApplicationTheme(darkTheme = isDark) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(16.dp),
            contentAlignment = Alignment.Center
          ) {
            Card(
              modifier = Modifier.widthIn(max = 560.dp),
              shape = RoundedCornerShape(24.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
              HijriWidgetCustomizerContent(
                appLanguage = appLang,
                onDismiss = { finish() },
                onSaved = {
                  if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val manager = AppWidgetManager.getInstance(this@HijriWidgetConfigActivity)
                    HijriDateWidgetProvider.updateAppWidget(
                      this@HijriWidgetConfigActivity,
                      manager,
                      appWidgetId
                    )
                  }
                  HijriDateWidgetProvider.updateAllWidgets(this@HijriWidgetConfigActivity)

                  val appContext = applicationContext
                  val cloudRepo = CloudPreferencesRepository(appContext)
                  val user = GoogleAuthManager.getCurrentUser()
                  cloudRepo.markLocalPreferenceModified(isSignedIn = user != null)
                  if (user != null) {
                    com.example.cloud.CloudSyncCoordinator.scheduleBackgroundCompletionOnClose(
                      context = appContext,
                      syncActiveInUi = true
                    )
                  }

                  val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                  setResult(Activity.RESULT_OK, resultValue)
                  finish()
                }
              )
            }
          }
        }
      }
    }
  }
}
