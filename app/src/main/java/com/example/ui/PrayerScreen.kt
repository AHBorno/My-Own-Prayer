package com.example.ui

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.example.alarm.PrayerNotificationHelper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brightness5
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.CityLocation
import com.example.data.model.ForbiddenTimeItem
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerType
import com.example.data.model.SolarTimes
import com.example.update.AppUpdateManager
import com.example.util.AlertSoundManager
import com.example.util.AppLanguageHelper
import com.example.util.HijriDateHelper
import java.util.Locale
import com.example.util.QiblaHelper
import java.util.Date
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  val onTogglePrayer = remember(viewModel) {
    { prayerName: String, enabled: Boolean ->
      viewModel.togglePrayerNotification(prayerName, enabled)
    }
  }
  val onToggleForbidden = remember(viewModel) {
    { forbiddenName: String, enabled: Boolean ->
      viewModel.toggleForbiddenNotification(forbiddenName, enabled)
    }
  }

  // Side Drawer state
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val coroutineScope = rememberCoroutineScope()

  // Modal dialog states
  var showCityDialog by remember { mutableStateOf(false) }
  var showQiblaCompass by remember { mutableStateOf(false) }
  var showTasbeehDialog by remember { mutableStateOf(false) }
  var showThemeDialog by remember { mutableStateOf(false) }
  var showCustomAlertSoundDialog by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showHijriCalendarDialog by remember { mutableStateOf(false) }
  var showImportantPrayersDialog by remember { mutableStateOf(false) }
  var showFeatureTipsDialog by remember { mutableStateOf(false) }
  var showMosqueFinderDialog by remember { mutableStateOf(false) }
  var showLocalPrayerDialog by remember { mutableStateOf(false) }
  var showCloudSyncDialog by remember { mutableStateOf(false) }

  androidx.compose.runtime.LaunchedEffect(uiState.showTasbeehDialog) {
    if (uiState.showTasbeehDialog) {
      showTasbeehDialog = true
      viewModel.closeTasbeeh()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showMosqueFinderDialog) {
    if (uiState.showMosqueFinderDialog) {
      showMosqueFinderDialog = true
      viewModel.closeMosqueFinder()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showLocalPrayerDialog) {
    if (uiState.showLocalPrayerDialog) {
      showLocalPrayerDialog = true
      viewModel.closeLocalPrayers()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showQiblaDialog) {
    if (uiState.showQiblaDialog) {
      showQiblaCompass = true
      viewModel.closeQibla()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showHijriDialog) {
    if (uiState.showHijriDialog) {
      showHijriCalendarDialog = true
      viewModel.closeHijri()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showImportantPrayersDialog) {
    if (uiState.showImportantPrayersDialog) {
      showImportantPrayersDialog = true
      viewModel.closeImportantPrayers()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showCustomSoundDialog) {
    if (uiState.showCustomSoundDialog) {
      showCustomAlertSoundDialog = true
      viewModel.closeCustomSound()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showLanguageDialog) {
    if (uiState.showLanguageDialog) {
      showLanguageDialog = true
      viewModel.closeLanguage()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showFeatureTipsDialog) {
    if (uiState.showFeatureTipsDialog) {
      showFeatureTipsDialog = true
      viewModel.closeFeatureTips()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showCloudSyncDialog) {
    if (uiState.showCloudSyncDialog) {
      showCloudSyncDialog = true
      viewModel.closeCloudSync()
    }
  }

  androidx.compose.runtime.LaunchedEffect(uiState.showBugReportDialog) {
    if (uiState.showBugReportDialog) {
      viewModel.closeBugReport()
      try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://forms.gle/kCME696PmqznV4LY8")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      } catch (_: Exception) {}
    }
  }

  // Check Location Permission State
  var hasLocationPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
      ) == PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
      ) == PackageManager.PERMISSION_GRANTED
    )
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    hasLocationPermission = fineGranted || coarseGranted
    if (hasLocationPermission) {
      viewModel.detectCurrentLocation()
    }
  }

  // Check Notification Permission (Android 13+ runtime + OS notification toggle + active channel), Exact Alarm, and Battery Unrestricted
  var hasNotificationPermission by remember {
    mutableStateOf(isNotificationsFullyEnabled(context))
  }
  var hasExactAlarmPermission by remember {
    mutableStateOf(isExactAlarmAllowed(context))
  }
  var isBatteryUnrestricted by remember {
    mutableStateOf(isIgnoringBatteryOptimizations(context))
  }
  var isAppStandbyThrottled by remember {
    mutableStateOf(isAppStandbyBucketThrottled(context))
  }
  var isBatteryBannerDismissed by remember {
    mutableStateOf(isBatteryBannerDismissedCurrently(context))
  }
  var hasAttemptedNotificationPrompt by rememberSaveable { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { _ ->
    val enabled = isNotificationsFullyEnabled(context)
    hasNotificationPermission = enabled
    if (enabled) {
      viewModel.rescheduleAlarms()
    }
  }

  fun openAppNotificationSettings() {
    try {
      val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        !PrayerNotificationHelper.isActiveChannelEnabled(context)
      ) {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
          putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          putExtra(Settings.EXTRA_CHANNEL_ID, PrayerNotificationHelper.getActiveChannelId(context))
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
          putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
      } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.parse("package:${context.packageName}")
        }
      }
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    } catch (_: Exception) {
      try {
        context.startActivity(
          Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        )
      } catch (_: Exception) {}
    }
  }

  fun requestOrOpenNotificationSettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val postGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (postGranted && (!NotificationManagerCompat.from(context).areNotificationsEnabled() ||
          !PrayerNotificationHelper.isActiveChannelEnabled(context))) {
        openAppNotificationSettings()
      } else if (!postGranted) {
        val activity = context.findActivity()
        val shouldShowRationale = activity != null &&
          ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (hasAttemptedNotificationPrompt && !shouldShowRationale) {
          openAppNotificationSettings()
        } else {
          hasAttemptedNotificationPrompt = true
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      } else {
        hasNotificationPermission = true
        viewModel.rescheduleAlarms()
      }
    } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled() ||
      !PrayerNotificationHelper.isActiveChannelEnabled(context)) {
      openAppNotificationSettings()
    } else {
      hasNotificationPermission = true
      viewModel.rescheduleAlarms()
    }
  }

  fun openExactAlarmSettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      try {
        context.startActivity(
          Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        )
      } catch (_: Exception) {
        try {
          context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
              data = Uri.parse("package:${context.packageName}")
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun openBatteryOptimizationSettings() {
    try {
      context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.parse("package:${context.packageName}")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    } catch (_: Exception) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        try {
          context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
        } catch (_: Exception) {}
      }
    }
  }

  fun checkLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
  }

  val combinedPermissionsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    hasLocationPermission = fineGranted || coarseGranted
    if (hasLocationPermission) {
      viewModel.detectCurrentLocation()
    }
    val notifEnabled = isNotificationsFullyEnabled(context)
    hasNotificationPermission = notifEnabled
    if (notifEnabled) {
      viewModel.rescheduleAlarms()
    }
  }

  // Refresh permission states on resume (e.g. returning from Android Settings) and reschedule alarms when granted
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val prevNotif = hasNotificationPermission
        val prevExact = hasExactAlarmPermission
        val prevBattery = isBatteryUnrestricted
        val nowNotif = isNotificationsFullyEnabled(context)
        val nowExact = isExactAlarmAllowed(context)
        val nowBattery = isIgnoringBatteryOptimizations(context)
        hasNotificationPermission = nowNotif
        hasExactAlarmPermission = nowExact
        isBatteryUnrestricted = nowBattery
        isAppStandbyThrottled = isAppStandbyBucketThrottled(context)
        isBatteryBannerDismissed = isBatteryBannerDismissedCurrently(context)
        hasLocationPermission = checkLocationPermission()
        viewModel.refreshNotificationPriority()
        if ((!prevNotif && nowNotif) || (!prevExact && nowExact) || (!prevBattery && nowBattery)) {
          viewModel.rescheduleAlarms()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // Observe User Feedback events (testMessage in uiState)
  LaunchedEffect(uiState.testMessage) {
    uiState.testMessage?.let { message ->
      snackbarHostState.showSnackbar(message)
      viewModel.clearTestMessage()
    }
  }

  // Observe auto GPS trigger on first start if permitted
  LaunchedEffect(Unit) {
    if (checkLocationPermission() && uiState.currentCity == CityLocation.DEFAULT_CITY) {
      viewModel.detectCurrentLocation()
    }
  }

  // Show the First Launch Setup Screen on the very first launch of the app
  if (uiState.showFirstLaunchSetup) {
    FirstLaunchSetupScreen(
      uiState = uiState,
      hasLocationPermission = hasLocationPermission,
      hasNotificationPermission = hasNotificationPermission,
      onLanguageSelected = { lang -> viewModel.setLanguage(lang) },
      onThemeSelected = { theme -> viewModel.setTheme(theme) },
      onRequestLocationPermission = {
        if (checkLocationPermission()) {
          hasLocationPermission = true
          viewModel.detectCurrentLocation()
        } else {
          locationPermissionLauncher.launch(
            arrayOf(
              Manifest.permission.ACCESS_FINE_LOCATION,
              Manifest.permission.ACCESS_COARSE_LOCATION
            )
          )
        }
      },
      onRequestNotificationPermission = {
        requestOrOpenNotificationSettings()
      },
      onRequestAllPermissions = {
        val needed = mutableListOf<String>()
        if (!checkLocationPermission()) {
          needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
          needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        } else {
          hasLocationPermission = true
          viewModel.detectCurrentLocation()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          val notifGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
          ) == PackageManager.PERMISSION_GRANTED
          if (!notifGranted) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
          } else {
            hasNotificationPermission = true
          }
        } else {
          hasNotificationPermission = true
        }
        if (needed.isNotEmpty()) {
          combinedPermissionsLauncher.launch(needed.toTypedArray())
        }
      },
      onSignInWithGoogle = {
        context.findActivity()?.let { viewModel.signInWithGoogle(it, fromSetup = true) }
      },
      onCancelSignIn = {
        viewModel.cancelGoogleSignIn()
      },
      onSignOutCloud = {
        viewModel.signOutCloud()
      },
      onResolveConflictUseCloud = {
        viewModel.resolveCloudConflictUseCloud()
      },
      onResolveConflictUseLocal = {
        viewModel.resolveCloudConflictUseLocal()
      },
      onDismissConflict = {
        viewModel.dismissCloudConflict()
      },
      onCompleteSetup = {
        viewModel.completeFirstLaunchSetup()
      }
    )
    return
  }

  // If user navigated to Settings, render the dedicated SettingsScreen interface
  if (uiState.showSettingsScreen) {
    SettingsScreen(
      currentLanguage = uiState.appLanguage,
      currentTheme = uiState.appTheme,
      isDataSaverEnabled = uiState.isDataSaverEnabled,
      notificationPriority = uiState.notificationPriority,
      onLanguageSelected = { lang -> viewModel.setLanguage(lang) },
      onThemeSelected = { theme -> viewModel.setTheme(theme) },
      onDataSaverToggled = { enabled -> viewModel.setDataSaverEnabled(enabled) },
      onNotificationPrioritySelected = { priority -> viewModel.setNotificationPriority(priority) },
      onBack = { viewModel.closeSettings() }
    )
    return
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = true,
    drawerContent = {
      ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 320.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
      ) {
        PrayerSideMenuContent(
          uiState = uiState,
          onOpenCloudSync = {
            coroutineScope.launch { drawerState.close() }
            viewModel.clearCloudSyncError()
            showCloudSyncDialog = true
          },
          onOpenSettings = {
            coroutineScope.launch { drawerState.close() }
            viewModel.openSettings()
          },
          onToggleDataSaver = { enabled ->
            viewModel.setDataSaverEnabled(enabled)
          },
          onOpenLanguage = {
            coroutineScope.launch { drawerState.close() }
            showLanguageDialog = true
          },
          onRefreshSync = {
            coroutineScope.launch { drawerState.close() }
            viewModel.syncToday()
          },
          onOpenCitySelector = {
            coroutineScope.launch { drawerState.close() }
            showCityDialog = true
          },
          onDetectGps = {
            coroutineScope.launch { drawerState.close() }
            if (checkLocationPermission()) {
              viewModel.detectCurrentLocation()
            } else {
              locationPermissionLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION
                )
              )
            }
          },
          onOpenQibla = {
            coroutineScope.launch { drawerState.close() }
            showQiblaCompass = true
          },
          onOpenMosqueFinder = {
            coroutineScope.launch { drawerState.close() }
            showMosqueFinderDialog = true
          },
          onOpenLocalPrayers = {
            coroutineScope.launch { drawerState.close() }
            showLocalPrayerDialog = true
          },
          onOpenHijriCalendar = {
            coroutineScope.launch { drawerState.close() }
            showHijriCalendarDialog = true
          },
          onOpenImportantPrayers = {
            coroutineScope.launch { drawerState.close() }
            showImportantPrayersDialog = true
          },
          onOpenTheme = {
            coroutineScope.launch { drawerState.close() }
            showThemeDialog = true
          },
          onOpenAlertSound = {
            coroutineScope.launch { drawerState.close() }
            showCustomAlertSoundDialog = true
          },
          onOpenTasbeeh = {
            coroutineScope.launch { drawerState.close() }
            showTasbeehDialog = true
          },
          onOpenFeatureTips = {
            coroutineScope.launch { drawerState.close() }
            showFeatureTipsDialog = true
          },
          onCheckUpdates = {
            coroutineScope.launch { drawerState.close() }
            viewModel.checkForAppUpdates(silent = false)
          },
          onReportBug = {
            coroutineScope.launch { drawerState.close() }
            try {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://forms.gle/kCME696PmqznV4LY8")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            } catch (e: Exception) {
              // Fallback
            }
          },
          onTestNotification = {
            coroutineScope.launch { drawerState.close() }
            viewModel.triggerImmediateTestNotification()
          },
          onCloseDrawer = {
            coroutineScope.launch { drawerState.close() }
          }
        )
      }
    }
  ) {
    Scaffold(
      modifier = modifier.fillMaxSize(),
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          modifier = Modifier
            .fillMaxWidth()
            .then(
              if (isLandscape) {
                Modifier.padding(horizontal = 20.dp)
              } else {
                Modifier
              }
            ),
          windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
          ),
          navigationIcon = {
            IconButton(
              onClick = {
                coroutineScope.launch {
                  if (drawerState.isClosed) drawerState.open() else drawerState.close()
                }
              },
              modifier = Modifier
                .size(40.dp)
                .testTag("side_menu_button")
            ) {
              Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = AppLanguageHelper.getString("side_menu", uiState.appLanguage),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
              )
            }
          },
          title = {
            if (isLandscape) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(end = 4.dp)
              ) {
                Text(
                  text = "My Own Prayer", // App Name MUST NEVER CHANGE
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false
                )
                // City Pill in Landscape
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showCityDialog = true }
                    .testTag("city_select_button")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    if (uiState.isDetectingLocation) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = AppLanguageHelper.getString("select_city", uiState.appLanguage),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                      )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = uiState.currentCity.name,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
                AnimatedDateHeader(
                  appLanguage = uiState.appLanguage,
                  hijriAdjustmentDays = uiState.hijriAdjustmentDays,
                  onDateClick = { showHijriCalendarDialog = true }
                )
              }
            } else {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(end = 4.dp)
              ) {
                Text(
                  text = "My Own Prayer", // App Name MUST NEVER CHANGE
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false
                )
                AnimatedDateHeader(
                  appLanguage = uiState.appLanguage,
                  hijriAdjustmentDays = uiState.hijriAdjustmentDays,
                  onDateClick = { showHijriCalendarDialog = true }
                )
              }
            }
          },
          actions = {
            // Offline badge indicator (when disconnected)
            if (!uiState.isOnline) {
              IconButton(
                onClick = {},
                modifier = Modifier
                  .size(36.dp)
                  .testTag("appbar_offline_badge")
              ) {
                Icon(
                  imageVector = Icons.Default.CloudOff,
                  contentDescription = AppLanguageHelper.getString("offline_badge", uiState.appLanguage),
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp)
                )
              }
            }

            // Tasbeeh Counter button (Bright primary color)
            IconButton(
              onClick = { showTasbeehDialog = true },
              modifier = Modifier
                .size(36.dp)
                .testTag("tasbeeh_top_button")
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_tasbeeh),
                contentDescription = AppLanguageHelper.getString("tasbeeh_counter", uiState.appLanguage),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
            }

            Spacer(modifier = Modifier.width(2.dp))

            // Qibla Compass button
            IconButton(
              onClick = { showQiblaCompass = true },
              modifier = Modifier
                .size(36.dp)
                .testTag("qibla_compass_button")
            ) {
              Icon(
                imageVector = Icons.Default.Explore,
                contentDescription = AppLanguageHelper.getString("qibla_compass", uiState.appLanguage),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
            }

            // Account / Cloud Backup button beside compass
            IconButton(
              onClick = { showCloudSyncDialog = true },
              modifier = Modifier
                .size(48.dp)
                .testTag("top_bar_account_button")
            ) {
              val cloudState = uiState.cloudSync
              when {
                cloudState.isAuthBusy || cloudState.isSyncBusy -> {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
                cloudState.isSignedIn -> {
                  Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                      imageVector = Icons.Default.AccountCircle,
                      contentDescription = AppLanguageHelper.getString("cloud_backup_title", uiState.appLanguage),
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp)
                    )
                    if (cloudState.hasPendingOfflineChanges) {
                      Box(
                        modifier = Modifier
                          .size(7.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.tertiary)
                      )
                    }
                  }
                }
                else -> {
                  Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = AppLanguageHelper.getString("cloud_backup_title", uiState.appLanguage),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.width(if (isLandscape) 12.dp else 4.dp))
          }
        )
      }
    ) { paddingValues ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues),
        contentAlignment = Alignment.TopCenter
      ) {
        PullToRefreshBox(
          isRefreshing = uiState.isSyncing,
          onRefresh = { viewModel.syncToday() },
          modifier = Modifier
            .fillMaxSize()
            .testTag("pull_to_refresh_box")
        ) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
          ) {
            val uriHandler = LocalUriHandler.current
            if (isLandscape) {
              val leftListState = rememberLazyListState()
              val rightListState = rememberLazyListState()
              Row(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth()
                  .widthIn(max = 1100.dp)
                  .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                // Left Column (Overview, Banners, Hero Card, Ramadan, Solar Times)
                LazyColumn(
                  state = leftListState,
                  modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
                    .testTag("landscape_left_pane"),
                  contentPadding = PaddingValues(vertical = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                  prayerStatusBannersSection(
                    uiState = uiState,
                    hasLocationPermission = hasLocationPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    hasExactAlarmPermission = hasExactAlarmPermission,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    isAppStandbyThrottled = isAppStandbyThrottled,
                    isBatteryBannerDismissed = isBatteryBannerDismissed,
                    onGrantLocation = {
                      locationPermissionLauncher.launch(
                        arrayOf(
                          Manifest.permission.ACCESS_FINE_LOCATION,
                          Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                      )
                    },
                    onGrantNotification = {
                      requestOrOpenNotificationSettings()
                    },
                    onGrantExactAlarm = {
                      openExactAlarmSettings()
                    },
                    onOpenBatterySettings = {
                      openBatteryOptimizationSettings()
                    },
                    onDismissBatteryBanner = {
                      isBatteryBannerDismissed = true
                      context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putLong("key_battery_opt_banner_dismissed_at", System.currentTimeMillis())
                        .apply()
                    },
                    onOpenUpdateDialog = { viewModel.openUpdateDialog() },
                    onDownloadApk = { url, name ->
                      AppUpdateManager.startApkDownload(context, url, name)
                    },
                    onOpenUri = { url -> uriHandler.openUri(url) }
                  )
                  prayerHeroSection(
                    uiState = uiState,
                    countdownFlow = viewModel.countdownText,
                    onOpenQibla = { showQiblaCompass = true },
                    onOpenCity = { showCityDialog = true }
                  )
                  prayerRamadanSection(
                    uiState = uiState,
                    onToggleSuhoor = { viewModel.toggleSuhoorNotification(it) },
                    onToggleIftar = { viewModel.toggleIftarNotification(it) }
                  )
                  prayerSolarTimesSection(uiState = uiState)
                }

                // Right Column (Obligatory, Voluntary, Forbidden, Battery, Testing, Footer)
                LazyColumn(
                  state = rightListState,
                  modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
                    .testTag("landscape_right_pane"),
                  contentPadding = PaddingValues(vertical = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  prayerObligatorySection(
                    uiState = uiState,
                    onTogglePrayer = onTogglePrayer,
                    onOpenLocalPrayers = { viewModel.openLocalPrayers() }
                  )
                  prayerVoluntarySection(
                    uiState = uiState,
                    onTogglePrayer = onTogglePrayer,
                    onOpenImportantPrayers = { showImportantPrayersDialog = true }
                  )
                  prayerForbiddenSection(
                    uiState = uiState,
                    onToggleForbidden = onToggleForbidden,
                    topGap = 6.dp
                  )
                  prayerBatterySection(
                    uiState = uiState,
                    topGap = 6.dp
                  )
                  prayerTestingSection(
                    uiState = uiState,
                    onTriggerTestNotification = { viewModel.triggerImmediateTestNotification() },
                    onScheduleTestAlarm = { viewModel.scheduleTestAlarm(it) },
                    onTogglePreviewMode = { viewModel.togglePreviewCloseMode() }
                  )
                  prayerFooterSection(
                    uiState = uiState,
                    onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
                    onReportBug = { viewModel.openBugReport() },
                    onSupportWorks = {
                      try {
                        uriHandler.openUri("https://www.supportkori.com/thequransite")
                      } catch (e: Exception) {
                        android.util.Log.e("PrayerScreen", "Error opening support url", e)
                      }
                    },
                    onOpenQuranSite = {
                      uriHandler.openUri("https://thequransite.dpdns.org/")
                    }
                  )
                }
              }
            } else {
              // Portrait mode: centered single column layout
              val portraitListState = rememberLazyListState()
              LazyColumn(
                state = portraitListState,
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth()
                  .widthIn(max = 640.dp)
                  .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                prayerStatusBannersSection(
                  uiState = uiState,
                  hasLocationPermission = hasLocationPermission,
                  hasNotificationPermission = hasNotificationPermission,
                  hasExactAlarmPermission = hasExactAlarmPermission,
                  isBatteryUnrestricted = isBatteryUnrestricted,
                  isAppStandbyThrottled = isAppStandbyThrottled,
                  isBatteryBannerDismissed = isBatteryBannerDismissed,
                  onGrantLocation = {
                    locationPermissionLauncher.launch(
                      arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                      )
                    )
                  },
                  onGrantNotification = {
                    requestOrOpenNotificationSettings()
                  },
                  onGrantExactAlarm = {
                    openExactAlarmSettings()
                  },
                  onOpenBatterySettings = {
                    openBatteryOptimizationSettings()
                  },
                  onDismissBatteryBanner = {
                    isBatteryBannerDismissed = true
                    context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
                      .edit()
                      .putLong("key_battery_opt_banner_dismissed_at", System.currentTimeMillis())
                      .apply()
                  },
                  onOpenUpdateDialog = { viewModel.openUpdateDialog() },
                  onDownloadApk = { url, name ->
                    AppUpdateManager.startApkDownload(context, url, name)
                  },
                  onOpenUri = { url -> uriHandler.openUri(url) }
                )
                prayerHeroSection(
                  uiState = uiState,
                  countdownFlow = viewModel.countdownText,
                  onOpenQibla = { showQiblaCompass = true },
                  onOpenCity = { showCityDialog = true }
                )
                prayerObligatorySection(
                  uiState = uiState,
                  onTogglePrayer = onTogglePrayer,
                  onOpenLocalPrayers = { viewModel.openLocalPrayers() }
                )
                prayerRamadanSection(
                  uiState = uiState,
                  onToggleSuhoor = { viewModel.toggleSuhoorNotification(it) },
                  onToggleIftar = { viewModel.toggleIftarNotification(it) },
                  topGap = 6.dp
                )
                prayerSolarTimesSection(
                  uiState = uiState,
                  topGap = 6.dp
                )
                prayerVoluntarySection(
                  uiState = uiState,
                  onTogglePrayer = onTogglePrayer,
                  onOpenImportantPrayers = { showImportantPrayersDialog = true }
                )
                prayerForbiddenSection(
                  uiState = uiState,
                  onToggleForbidden = onToggleForbidden,
                  topGap = 6.dp
                )
                prayerBatterySection(
                  uiState = uiState,
                  topGap = 6.dp
                )
                prayerTestingSection(
                  uiState = uiState,
                  onTriggerTestNotification = { viewModel.triggerImmediateTestNotification() },
                  onScheduleTestAlarm = { viewModel.scheduleTestAlarm(it) },
                  onTogglePreviewMode = { viewModel.togglePreviewCloseMode() }
                )
                prayerFooterSection(
                  uiState = uiState,
                  onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
                  onReportBug = { viewModel.openBugReport() },
                  onSupportWorks = {
                    try {
                      uriHandler.openUri("https://www.supportkori.com/thequransite")
                    } catch (e: Exception) {
                      android.util.Log.e("PrayerScreen", "Error opening support url", e)
                    }
                  },
                  onOpenQuranSite = {
                    uriHandler.openUri("https://thequransite.dpdns.org/")
                  }
                )
              }
            }
          }
        }
      }
    }
  }

  // Language Selection Dialog
  if (showLanguageDialog) {
    LanguageSelectionDialog(
      currentLanguage = uiState.appLanguage,
      onLanguageSelected = { lang ->
        viewModel.setLanguage(lang)
      },
      onDismiss = { showLanguageDialog = false }
    )
  }

  // Theme Selection Dialog
  if (showThemeDialog) {
    ThemeSelectionDialog(
      currentTheme = uiState.appTheme,
      onThemeSelected = { theme ->
        viewModel.setTheme(theme)
      },
      onDismiss = { showThemeDialog = false },
      appLanguage = uiState.appLanguage
    )
  }

  // Custom Alert Sound Selector Dialog
  if (showCustomAlertSoundDialog) {
    CustomAlertSoundDialog(
      appLanguage = uiState.appLanguage,
      onDismiss = { showCustomAlertSoundDialog = false }
    )
  }

  // Tasbeeh Counter Dialog
  if (showTasbeehDialog) {
    TasbeehDialog(
      appLanguage = uiState.appLanguage,
      onCountsChangedOnDismiss = {
        viewModel.notifyExternalPreferenceChanged()
      },
      onDismiss = {
        showTasbeehDialog = false
        viewModel.closeTasbeeh()
      }
    )
  }

  // Qibla Compass Dialog
  if (showQiblaCompass) {
    QiblaCompassDialog(
      cityLocation = uiState.currentCity,
      appLanguage = uiState.appLanguage,
      onDismiss = { showQiblaCompass = false }
    )
  }

  // City Selector Dialog with GPS Auto-detection option
  if (showCityDialog) {
    CitySelectionDialog(
      currentCity = uiState.currentCity,
      appLanguage = uiState.appLanguage,
      isDetectingLocation = uiState.isDetectingLocation,
      onSelectGps = {
        showCityDialog = false
        if (checkLocationPermission()) {
          viewModel.detectCurrentLocation()
        } else {
          locationPermissionLauncher.launch(
            arrayOf(
              Manifest.permission.ACCESS_FINE_LOCATION,
              Manifest.permission.ACCESS_COARSE_LOCATION
            )
          )
        }
      },
      onSelect = { selectedCity ->
        viewModel.selectCity(selectedCity)
        showCityDialog = false
      },
      onDismiss = { showCityDialog = false }
    )
  }

  // Hijri Calendar Dialog
  if (showHijriCalendarDialog) {
    HijriCalendarDialog(
      appLanguage = uiState.appLanguage,
      currentCity = uiState.currentCity,
      onAdjustmentChanged = {
        viewModel.refreshHijriAdjustment()
      },
      onWidgetConfigSaved = {
        viewModel.notifyExternalPreferenceChanged()
      },
      onDismiss = {
        showHijriCalendarDialog = false
        viewModel.refreshHijriAdjustment()
      }
    )
  }

  // Mosque Finder Dialog (Nearby Mosques, Offline Maps, Widget)
  if (showMosqueFinderDialog) {
    MosqueFinderDialog(
      appLanguage = uiState.appLanguage,
      onDismiss = { showMosqueFinderDialog = false }
    )
  }

  // Local Mosque Prayer Timings Dialog
  if (showLocalPrayerDialog) {
    LocalPrayerTimingsDialog(
      appLanguage = uiState.appLanguage,
      onDismiss = {
        showLocalPrayerDialog = false
        viewModel.closeLocalPrayers()
      },
      onTimingsUpdated = {
        viewModel.refreshLocalPrayers()
      }
    )
  }

  // Important Special Prayers (কিছু গুরুত্বপূর্ণ সালাত)
  if (showImportantPrayersDialog) {
    ImportantPrayersDialog(
      initialLanguage = uiState.appLanguage,
      onDismiss = { showImportantPrayersDialog = false }
    )
  }

  // App Features & Daily Tips Dialog
  if (showFeatureTipsDialog) {
    FeatureTipsDialog(
      currentLanguage = uiState.appLanguage,
      onDismiss = { showFeatureTipsDialog = false },
      onOpenFeature = { featureKey ->
        showFeatureTipsDialog = false
        when (featureKey) {
          "QIBLA" -> showQiblaCompass = true
          "HIJRI", "HIJRI_PRAYER_LOOKUP" -> showHijriCalendarDialog = true
          "IMPORTANT_PRAYERS" -> showImportantPrayersDialog = true
          "TASBEEH" -> showTasbeehDialog = true
          "CUSTOM_SOUND" -> showCustomAlertSoundDialog = true
          "LANGUAGES" -> showLanguageDialog = true
          "LOCAL_PRAYERS" -> showLocalPrayerDialog = true
          "DATA_SAVER" -> viewModel.openSettings()
          "NOTIFICATION_PRIORITY" -> viewModel.openSettings()
          "CLOUD_SYNC" -> showCloudSyncDialog = true
          "BUG_REPORT" -> {
            try {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://forms.gle/kCME696PmqznV4LY8")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            } catch (_: Exception) {}
          }
          "SUPPORT_WORKS" -> {
            try {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.supportkori.com/thequransite")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            } catch (_: Exception) {}
          }
        }
      },
      onTriggerTip = { index ->
        viewModel.triggerFeatureTipByIndex(index)
      },
      onTriggerNextDailyTip = {
        viewModel.triggerNextFeatureTipNotification()
      }
    )
  }

  // Support Popup Dialog
  var showSupportDialog by remember { mutableStateOf(false) }
  LaunchedEffect(uiState.showSupportPopup) {
    if (uiState.showSupportPopup) {
      showSupportDialog = true
    }
  }

  if (showSupportDialog) {
    SupportPopupDialog(
      appLanguage = uiState.appLanguage,
      onSupportWorks = {
        viewModel.supportPopupClicked()
        showSupportDialog = false
      },
      onNotNow = {
        viewModel.dismissSupportPopupNotNow()
        showSupportDialog = false
      },
      onNever = {
        viewModel.dismissSupportPopupNever()
        showSupportDialog = false
      },
      onDismiss = {
        viewModel.dismissSupportPopupNotNow()
        showSupportDialog = false
      }
    )
  }

  // App Update Modal Dialog
  if (uiState.showUpdateDialog && uiState.appUpdateInfo != null) {
    AppUpdateDialog(
      updateInfo = uiState.appUpdateInfo!!,
      onDismiss = { viewModel.dismissUpdateDialog() }
    )
  }

  // Cloud Sync & Google Account Dialog (opened from Side Menu)
  if (showCloudSyncDialog) {
    val localSummary = remember(
      uiState.prayers,
      uiState.voluntaryPrayers,
      uiState.forbiddenTimes,
      showCloudSyncDialog,
      showTasbeehDialog,
      showHijriCalendarDialog,
      uiState.cloudSync.lastCloudSyncMillis,
      uiState.cloudSync.hasPendingOfflineChanges
    ) {
      com.example.cloud.CloudPreferencesRepository(context).buildCurrentLocalSummary()
    }
    CloudSyncAccountDialog(
      appLanguage = uiState.appLanguage,
      cloudSync = uiState.cloudSync,
      localSummary = localSummary,
      isOnline = uiState.isOnline,
      isDataSaverBlocked = uiState.isDataSaverBlocked,
      onSignInWithGoogle = {
        context.findActivity()?.let { viewModel.signInWithGoogle(it, fromSetup = false) }
      },
      onCancelSignIn = {
        viewModel.cancelGoogleSignIn()
      },
      onUploadNow = {
        viewModel.uploadCloudBackupNow()
      },
      onRestoreNow = {
        viewModel.restoreCloudBackupNow()
      },
      onSignOut = {
        viewModel.signOutCloud()
      },
      onDismiss = {
        viewModel.clearCloudSyncError()
        showCloudSyncDialog = false
      }
    )
  }

  // Conflict Resolution Dialog (when local settings already exist & cloud backup exists on sign-in)
  val cloudConflict = uiState.cloudSync.conflictData
  if (cloudConflict != null) {
    CloudBackupConflictDialog(
      appLanguage = uiState.appLanguage,
      conflictData = cloudConflict,
      isBusy = uiState.cloudSync.isSyncBusy,
      errorMessage = uiState.cloudSync.errorMessage,
      onUseCloudBackup = {
        viewModel.resolveCloudConflictUseCloud()
      },
      onUploadCurrentDevice = {
        viewModel.resolveCloudConflictUseLocal()
      },
      onDismiss = {
        viewModel.dismissCloudConflict()
      }
    )
  }
}

// ====================================================================
// SECTION EXTENSIONS FOR ADAPTIVE PORTRAIT & LANDSCAPE DUAL-PANE LAYOUT
// ====================================================================

private fun isNotificationsFullyEnabled(context: Context): Boolean {
  val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
  return runtimeGranted &&
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
    PrayerNotificationHelper.isActiveChannelEnabled(context)
}

private fun isExactAlarmAllowed(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
  val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
  return alarmManager.canScheduleExactAlarms()
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
  val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
  return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun isAppStandbyBucketThrottled(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
  return try {
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
      ?: return false
    usm.appStandbyBucket >= android.app.usage.UsageStatsManager.STANDBY_BUCKET_RARE
  } catch (_: Exception) {
    false
  }
}

private fun isBatteryBannerDismissedCurrently(context: Context): Boolean {
  val prefs = context.getSharedPreferences("prayer_settings_prefs", Context.MODE_PRIVATE)
  val dismissedAt = prefs.getLong("key_battery_opt_banner_dismissed_at", 0L)
  if (dismissedAt <= 0L) return false
  val elapsed = System.currentTimeMillis() - dismissedAt
  return elapsed in 0L until (7L * 24 * 3600 * 1000L)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerStatusBannersSection(
  uiState: PrayerUiState,
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  hasExactAlarmPermission: Boolean,
  isBatteryUnrestricted: Boolean,
  isAppStandbyThrottled: Boolean,
  isBatteryBannerDismissed: Boolean,
  onGrantLocation: () -> Unit,
  onGrantNotification: () -> Unit,
  onGrantExactAlarm: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onDismissBatteryBanner: () -> Unit,
  onOpenUpdateDialog: () -> Unit,
  onDownloadApk: (String, String?) -> Unit,
  onOpenUri: (String) -> Unit
) {
  // Immediate Internet Reconnection Banner
  if (uiState.justUpdatedFromInternet && uiState.isOnline) {
    item(key = "internet_restored_banner") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("internet_restored_banner")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = AppLanguageHelper.getString("internet_restored_updated", uiState.appLanguage),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }
    }
  } else if (!uiState.isOnline) {
    item(key = "offline_status_hint_card") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("offline_status_card")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("offline_mode_badge", uiState.appLanguage),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = AppLanguageHelper.getString("offline_mode_hint", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
          }
        }
      }
    }
  }

  // Location Permission Alert
  if (!hasLocationPermission) {
    item(key = "location_permission_alert") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Location permission alert",
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(32.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("gps_location_access", uiState.appLanguage),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
              text = AppLanguageHelper.getString("gps_permission_desc", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = onGrantLocation,
              modifier = Modifier.testTag("grant_location_permission_button")
            ) {
              Text(AppLanguageHelper.getString("enable_gps_button", uiState.appLanguage))
            }
          }
        }
      }
    }
  }

  // Notification Permission Alert (covers both Android 13+ runtime permission and OS notification toggle)
  if (!hasNotificationPermission) {
    item(key = "notification_permission_alert") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = "Notification alert",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(32.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("notif_permission_needed", uiState.appLanguage),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
              text = AppLanguageHelper.getString("notif_permission_desc", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = onGrantNotification,
              modifier = Modifier.testTag("grant_permission_button")
            ) {
              Text(AppLanguageHelper.getString("grant_permission", uiState.appLanguage))
            }
          }
        }
      }
    }
  }

  // Exact Alarm Permission Alert (Android 12+ if exact alarm access was revoked)
  if (!hasExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    item(key = "exact_alarm_permission_alert") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Exact alarm permission alert",
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(32.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("exact_alarm_permission_needed", uiState.appLanguage),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
              text = AppLanguageHelper.getString("exact_alarm_permission_desc", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = onGrantExactAlarm,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
              ),
              modifier = Modifier.testTag("grant_exact_alarm_button")
            ) {
              Text(AppLanguageHelper.getString("exact_alarm_permission_btn", uiState.appLanguage))
            }
          }
        }
      }
    }
  }

  // Pixel / Android Battery Optimization Alert (zero-permission guidance for App battery usage -> Unrestricted)
  if ((!isBatteryUnrestricted || isAppStandbyThrottled) && !isBatteryBannerDismissed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
    item(key = "battery_optimization_alert") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("battery_optimization_banner")
      ) {
        Row(
          modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 16.dp, end = 8.dp),
          verticalAlignment = Alignment.Top
        ) {
          Icon(
            imageVector = Icons.Default.BatterySaver,
            contentDescription = "Battery optimization alert",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .padding(top = 4.dp)
              .size(28.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = AppLanguageHelper.getString("battery_opt_needed_title", uiState.appLanguage),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
              )
              IconButton(
                onClick = onDismissBatteryBanner,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("dismiss_battery_optimization_button")
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = AppLanguageHelper.getString("dismiss", uiState.appLanguage),
                  tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
              }
            }
            Text(
              text = AppLanguageHelper.getString("battery_opt_needed_desc", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onOpenBatterySettings,
              modifier = Modifier.testTag("open_battery_settings_button")
            ) {
              Text(AppLanguageHelper.getString("battery_opt_allow_btn", uiState.appLanguage))
            }
          }
        }
      }
    }
  }

  // App Update Available Banner
  if (uiState.appUpdateInfo?.hasUpdate == true) {
    val updateInfo = uiState.appUpdateInfo!!
    item(key = "app_update_available_banner") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenUpdateDialog() }
          .testTag("app_update_banner")
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.SystemUpdate,
            contentDescription = "Update available",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(32.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${AppLanguageHelper.getString("update_available_title", uiState.appLanguage)} (v${updateInfo.latestVersionName})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
              text = AppLanguageHelper.getString("update_available_desc", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = {
                  if (updateInfo.apkDownloadUrl != null) {
                    onDownloadApk(updateInfo.apkDownloadUrl, updateInfo.apkFileName)
                  } else {
                    onOpenUri(updateInfo.htmlUrl)
                  }
                },
                modifier = Modifier.testTag("banner_download_update_button")
              ) {
                Text(AppLanguageHelper.getString("update_now", uiState.appLanguage))
              }
              OutlinedButton(onClick = onOpenUpdateDialog) {
                Text(AppLanguageHelper.getString("view_notes", uiState.appLanguage))
              }
            }
          }
        }
      }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerHeroSection(
  uiState: PrayerUiState,
  countdownFlow: StateFlow<String>?,
  onOpenQibla: () -> Unit,
  onOpenCity: () -> Unit = {}
) {
  item(key = "hero_card", contentType = "hero_card") {
    NextPrayerHeroCard(
      currentPrayer = uiState.currentPrayer,
      activeForbiddenTime = uiState.activeForbiddenTime,
      nextPrayer = uiState.nextPrayer,
      isCloseToNextPrayer = uiState.isCloseToNextPrayer,
      countdownText = uiState.countdownText,
      countdownFlow = countdownFlow,
      cityName = uiState.currentCity.displayName,
      cityLocation = uiState.currentCity,
      appLanguage = uiState.appLanguage,
      onOpenQibla = onOpenQibla,
      onOpenCity = onOpenCity
    )
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerRamadanSection(
  uiState: PrayerUiState,
  onToggleSuhoor: (Boolean) -> Unit,
  onToggleIftar: (Boolean) -> Unit,
  topGap: androidx.compose.ui.unit.Dp = 0.dp
) {
  if (uiState.isRamadanSeason || uiState.previewRamadanMode) {
    uiState.ramadanTiming?.let { timing ->
      item(key = "ramadan_iftar_suhoor_section", contentType = "ramadan_card") {
        RamadanIftarSuhoorCard(
          ramadanTiming = timing,
          appLanguage = uiState.appLanguage,
          onToggleSuhoorNotification = onToggleSuhoor,
          onToggleIftarNotification = onToggleIftar,
          modifier = if (topGap > 0.dp) Modifier.padding(top = topGap) else Modifier
        )
      }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerSolarTimesSection(
  uiState: PrayerUiState,
  topGap: androidx.compose.ui.unit.Dp = 0.dp
) {
  item(key = "solar_times_card", contentType = "solar_times_card") {
    SolarTimesCard(
      solarTimes = uiState.solarTimes,
      appLanguage = uiState.appLanguage,
      modifier = if (topGap > 0.dp) Modifier.padding(top = topGap) else Modifier
    )
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerObligatorySection(
  uiState: PrayerUiState,
  onTogglePrayer: (String, Boolean) -> Unit,
  onOpenLocalPrayers: () -> Unit = {}
) {
  item(key = "obligatory_section_header", contentType = "section_header") {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = AppLanguageHelper.getString("obligatory_prayers_title", uiState.appLanguage),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f, fill = false),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = AppLanguageHelper.getString("tap_bell_hint", uiState.appLanguage),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }

  items(
    items = uiState.prayers,
    key = { "obligatory_${it.type.name}" },
    contentType = { "prayer_row" }
  ) { prayerItem ->
    PrayerRowCard(
      prayer = prayerItem,
      appLanguage = uiState.appLanguage,
      onToggleNotification = onTogglePrayer
    )
  }

  item(key = "local_prayer_timings_button", contentType = "action_banner") {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable { onOpenLocalPrayers() }
        .testTag("btn_local_prayer_timings"),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f)
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(38.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                painter = painterResource(id = R.drawable.ic_mosque),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
            }
          }
          Column {
            Text(
              text = AppLanguageHelper.getString("local_prayer_timings", uiState.appLanguage),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = AppLanguageHelper.getString("local_prayer_timings_sub", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerVoluntarySection(
  uiState: PrayerUiState,
  onTogglePrayer: (String, Boolean) -> Unit,
  onOpenImportantPrayers: () -> Unit
) {
  if (uiState.voluntaryPrayers.isNotEmpty()) {
    item(key = "voluntary_section_header", contentType = "section_header") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp)
      ) {
        Text(
          text = AppLanguageHelper.getString("voluntary_prayers_title", uiState.appLanguage),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = AppLanguageHelper.getString("voluntary_prayers_subtitle", uiState.appLanguage),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    items(
      items = uiState.voluntaryPrayers,
      key = { "voluntary_${it.type.name}" },
      contentType = { "prayer_row" }
    ) { prayerItem ->
      PrayerRowCard(
        prayer = prayerItem,
        appLanguage = uiState.appLanguage,
        onToggleNotification = onTogglePrayer
      )
    }

    item(key = "important_prayers_banner", contentType = "action_banner") {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp)
          .clickable { onOpenImportantPrayers() }
          .testTag("home_important_prayers_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        )
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp)
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = AppLanguageHelper.getString("important_prayers", uiState.appLanguage),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = AppLanguageHelper.getString("important_prayers_sub", uiState.appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
          }
        }
      }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerForbiddenSection(
  uiState: PrayerUiState,
  onToggleForbidden: (String, Boolean) -> Unit,
  topGap: androidx.compose.ui.unit.Dp = 0.dp
) {
  item(key = "forbidden_times_card", contentType = "forbidden_card") {
    ForbiddenPrayerTimesCard(
      forbiddenTimes = uiState.forbiddenTimes,
      appLanguage = uiState.appLanguage,
      onToggleNotification = onToggleForbidden,
      modifier = if (topGap > 0.dp) Modifier.padding(top = topGap) else Modifier
    )
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerBatterySection(
  uiState: PrayerUiState,
  topGap: androidx.compose.ui.unit.Dp = 0.dp
) {
  item(key = "battery_architecture_card", contentType = "battery_card") {
    BatteryArchitectureCard(
      syncSource = uiState.syncSource,
      lastSynced = uiState.lastSyncedFormatted,
      appLanguage = uiState.appLanguage,
      modifier = if (topGap > 0.dp) Modifier.padding(top = topGap) else Modifier
    )
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.prayerTestingSection(
  uiState: PrayerUiState,
  onTriggerTestNotification: () -> Unit,
  onScheduleTestAlarm: (Int) -> Unit,
  onTogglePreviewMode: () -> Unit
) {
  item(key = "testing_verification_card", contentType = "testing_card") {
    Card(
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
      ),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = "Test notifications",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = AppLanguageHelper.getString("verify_notif_title", uiState.appLanguage),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = AppLanguageHelper.getString("verify_notif_desc", uiState.appLanguage),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onTriggerTestNotification,
            modifier = Modifier
              .weight(1f)
              .testTag("test_notif_button")
          ) {
            Text(AppLanguageHelper.getString("instant_alert_btn", uiState.appLanguage), fontSize = 13.sp)
          }
          OutlinedButton(
            onClick = { onScheduleTestAlarm(10) },
            modifier = Modifier
              .weight(1f)
              .testTag("test_alarm_button")
          ) {
            Text(AppLanguageHelper.getString("alarm_10s_btn", uiState.appLanguage), fontSize = 13.sp)
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = onTogglePreviewMode,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("test_toggle_preview_mode_button")
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            AppLanguageHelper.getString(
              if (uiState.isPreviewCloseMode) "reset_realtime_mode" else "test_flip_mode",
              uiState.appLanguage
            ),
            fontSize = 13.sp
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.prayerFooterSection(
  uiState: PrayerUiState,
  onCheckUpdates: () -> Unit,
  onReportBug: () -> Unit,
  onSupportWorks: () -> Unit,
  onOpenQuranSite: () -> Unit
) {
  item(key = "footer_attribution") {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 16.dp, bottom = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Button(
        onClick = onSupportWorks,
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFFE11D48),
          contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
        modifier = Modifier
          .padding(bottom = 16.dp)
          .testTag("footer_support_my_works_button")
      ) {
        Icon(
          imageVector = Icons.Default.Favorite,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = AppLanguageHelper.getString("support_my_works", uiState.appLanguage),
          fontWeight = FontWeight.SemiBold,
          fontSize = 14.sp
        )
      }

      Text(
        text = "The Quran Site",
        style = MaterialTheme.typography.bodyMedium.copy(
          textDecoration = TextDecoration.Underline
        ),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .clickable { onOpenQuranSite() }
          .padding(4.dp)
          .testTag("the_quran_site_link")
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "© Ashiqul Haque Borno",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .padding(2.dp)
          .testTag("copyright_text")
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Version ${BuildConfig.VERSION_NAME}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .clickable { onCheckUpdates() }
          .padding(4.dp)
          .testTag("app_version_text")
      )
      Spacer(modifier = Modifier.height(6.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        OutlinedButton(
          onClick = onCheckUpdates,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("check_for_updates_button")
        ) {
          Icon(
            imageVector = Icons.Default.SystemUpdate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = AppLanguageHelper.getString("check_updates", uiState.appLanguage),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        OutlinedButton(
          onClick = onReportBug,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("footer_report_bug_button")
        ) {
          Icon(
            imageVector = Icons.Default.BugReport,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = AppLanguageHelper.getString("report_bug", uiState.appLanguage),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

/**
 * Dialog showing GitHub release update details and download action.
 */
@Composable
fun AppUpdateDialog(
  updateInfo: com.example.update.AppUpdateInfo,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Default.SystemUpdate,
        contentDescription = "App Update",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp)
      )
    },
    title = {
      Text(
        text = "New Update Available: v${updateInfo.latestVersionName}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Current Version: v${updateInfo.currentVersionName}\nLatest Version: v${updateInfo.latestVersionName}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "What's New:",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = updateInfo.releaseNotes.ifBlank { "Performance improvements, fixes, and updates." },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "If Android shows 'Conflict with other version' or 'Package conflicts with an existing package', please uninstall the old app first before installing.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onDismiss()
          if (updateInfo.apkDownloadUrl != null) {
            AppUpdateManager.startApkDownload(
              context,
              updateInfo.apkDownloadUrl,
              updateInfo.apkFileName
            )
          } else {
            uriHandler.openUri(updateInfo.htmlUrl)
          }
        },
        modifier = Modifier.testTag("dialog_update_button")
      ) {
        Text("Download & Install")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Later")
      }
    }
  )
}

/**
 * Interactive Qibla Compass Dialog using live device sensors.
 */
@Composable
fun QiblaCompassDialog(
  cityLocation: CityLocation,
  appLanguage: String = "en",
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val heading by remember(context) {
    QiblaHelper.getCompassHeadingFlow(context)
  }.collectAsState(initial = 0f)

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

  val qiblaBearing = remember(cityLocation) {
    QiblaHelper.calculateQiblaBearing(cityLocation.latitude, cityLocation.longitude)
  }

  val distanceKm = remember(cityLocation) {
    QiblaHelper.calculateDistanceKm(cityLocation.latitude, cityLocation.longitude)
  }

  // Relative angle of Qibla to the device's current heading
  val relativeAngle = ((qiblaBearing - heading + 360f) % 360f)
  val isFacingQibla = relativeAngle in 356f..360f || relativeAngle in 0f..4f

  val animatedBorderColor by animateColorAsState(
    targetValue = if (isFacingQibla) Color(0xFF10B981) else MaterialTheme.colorScheme.outlineVariant,
    label = "compassBorder"
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.widthIn(max = if (isLandscape) 640.dp else 420.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Explore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = AppLanguageHelper.getString("qibla_compass_title", appLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${cityLocation.name}, ${cityLocation.country}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    },
    text = {
      if (isLandscape) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Compass Dial (160dp in landscape)
          Box(
            modifier = Modifier
              .size(160.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
              .border(3.dp, animatedBorderColor, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Canvas(
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(rotationZ = -heading)
            ) {
              val center = Offset(size.width / 2f, size.height / 2f)
              val radius = size.minDimension / 2f - 10.dp.toPx()

              for (i in 0 until 360 step 30) {
                val rad = Math.toRadians(i.toDouble() - 90.0)
                val start = Offset(
                  (center.x + (radius - 6.dp.toPx()) * Math.cos(rad)).toFloat(),
                  (center.y + (radius - 6.dp.toPx()) * Math.sin(rad)).toFloat()
                )
                val end = Offset(
                  (center.x + radius * Math.cos(rad)).toFloat(),
                  (center.y + radius * Math.sin(rad)).toFloat()
                )
                drawLine(
                  color = if (i % 90 == 0) Color.Gray else Color.LightGray,
                  start = start,
                  end = end,
                  strokeWidth = if (i % 90 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                  cap = StrokeCap.Round
                )
              }
            }

            // Qibla direction pointer needle
            Canvas(
              modifier = Modifier
                .size(130.dp)
                .graphicsLayer(rotationZ = relativeAngle)
            ) {
              val center = Offset(size.width / 2f, size.height / 2f)
              val needleLength = size.minDimension / 2f - 6.dp.toPx()

              val pointerPath = Path().apply {
                moveTo(center.x, center.y - needleLength)
                lineTo(center.x - 10.dp.toPx(), center.y + 7.dp.toPx())
                lineTo(center.x, center.y - 3.dp.toPx())
                lineTo(center.x + 10.dp.toPx(), center.y + 7.dp.toPx())
                close()
              }
              drawPath(
                path = pointerPath,
                color = if (isFacingQibla) Color(0xFF10B981) else Color(0xFF059669)
              )

              drawLine(
                color = Color.Gray.copy(alpha = 0.5f),
                start = Offset(center.x, center.y),
                end = Offset(center.x, center.y + needleLength * 0.7f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
              )
            }

            // Center Kaaba Emblem
            Surface(
              shape = CircleShape,
              color = if (isFacingQibla) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(42.dp),
              shadowElevation = 3.dp
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = "Qibla pointer",
                    tint = Color.White,
                    modifier = Modifier
                      .size(18.dp)
                      .rotate(relativeAngle)
                  )
                  Text(
                    text = AppLanguageHelper.getString("kaaba", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          // Right side information & direction
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isFacingQibla) Color(0xFF10B981).copy(alpha = 0.18f)
                     else MaterialTheme.colorScheme.surfaceVariant,
              border = if (isFacingQibla) BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)) else null,
              modifier = Modifier.fillMaxWidth()
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Text(
                  text = if (isFacingQibla) {
                    AppLanguageHelper.getString("facing_qibla", appLanguage)
                  } else {
                    AppLanguageHelper.getString("turn_towards_arrow", appLanguage)
                  },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (isFacingQibla) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = AppLanguageHelper.getString("qibla_angle", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "${AppLanguageHelper.localizeNumbers("${qiblaBearing.toInt()}°", appLanguage)} ${AppLanguageHelper.getString("from_north", appLanguage)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                  )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = AppLanguageHelper.getString("distance_kaaba", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "${AppLanguageHelper.localizeNumbers(distanceKm.toString(), appLanguage)} ${AppLanguageHelper.getString("km", appLanguage)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Text(
              text = AppLanguageHelper.getString("qibla_instructions", appLanguage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 11.sp
            )
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Visual Compass Dial
          Box(
            modifier = Modifier
              .size(230.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
              .border(3.dp, animatedBorderColor, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            // Compass ring markings (N, E, S, W) rotated with device heading
            Canvas(
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(rotationZ = -heading)
            ) {
              val center = Offset(size.width / 2f, size.height / 2f)
              val radius = size.minDimension / 2f - 12.dp.toPx()

              for (i in 0 until 360 step 30) {
                val rad = Math.toRadians(i.toDouble() - 90.0)
                val start = Offset(
                  (center.x + (radius - 8.dp.toPx()) * Math.cos(rad)).toFloat(),
                  (center.y + (radius - 8.dp.toPx()) * Math.sin(rad)).toFloat()
                )
                val end = Offset(
                  (center.x + radius * Math.cos(rad)).toFloat(),
                  (center.y + radius * Math.sin(rad)).toFloat()
                )
                drawLine(
                  color = if (i % 90 == 0) Color.Gray else Color.LightGray,
                  start = start,
                  end = end,
                  strokeWidth = if (i % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                  cap = StrokeCap.Round
                )
              }
            }

            // Qibla direction pointer needle
            Canvas(
              modifier = Modifier
                .size(190.dp)
                .graphicsLayer(rotationZ = relativeAngle)
            ) {
              val center = Offset(size.width / 2f, size.height / 2f)
              val needleLength = size.minDimension / 2f - 8.dp.toPx()

              val pointerPath = Path().apply {
                moveTo(center.x, center.y - needleLength)
                lineTo(center.x - 14.dp.toPx(), center.y + 10.dp.toPx())
                lineTo(center.x, center.y - 4.dp.toPx())
                lineTo(center.x + 14.dp.toPx(), center.y + 10.dp.toPx())
                close()
              }
              drawPath(
                path = pointerPath,
                color = if (isFacingQibla) Color(0xFF10B981) else Color(0xFF059669)
              )

              // Tail of needle
              drawLine(
                color = Color.Gray.copy(alpha = 0.5f),
                start = Offset(center.x, center.y),
                end = Offset(center.x, center.y + needleLength * 0.7f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
              )
            }

            // Center Kaaba Emblem
            Surface(
              shape = CircleShape,
              color = if (isFacingQibla) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(54.dp),
              shadowElevation = 4.dp
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = "Qibla pointer",
                    tint = Color.White,
                    modifier = Modifier
                      .size(22.dp)
                      .rotate(relativeAngle)
                  )
                  Text(
                    text = AppLanguageHelper.getString("kaaba", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Direction Status Banner
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isFacingQibla) Color(0xFF10B981).copy(alpha = 0.18f)
                   else MaterialTheme.colorScheme.surfaceVariant,
            border = if (isFacingQibla) BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)) else null,
            modifier = Modifier.fillMaxWidth()
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
              Text(
                text = if (isFacingQibla) {
                  AppLanguageHelper.getString("facing_qibla", appLanguage)
                } else {
                  AppLanguageHelper.getString("turn_towards_arrow", appLanguage)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (isFacingQibla) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Info Cards (Angle & Distance)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceAround
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = AppLanguageHelper.getString("qibla_angle", appLanguage),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "${AppLanguageHelper.localizeNumbers("${qiblaBearing.toInt()}°", appLanguage)} ${AppLanguageHelper.getString("from_north", appLanguage)}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = AppLanguageHelper.getString("distance_kaaba", appLanguage),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "${AppLanguageHelper.localizeNumbers(distanceKm.toString(), appLanguage)} ${AppLanguageHelper.getString("km", appLanguage)}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = AppLanguageHelper.getString("qibla_instructions", appLanguage),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(AppLanguageHelper.getString("close", appLanguage))
      }
    }
  )
}

/**
 * Dedicated Card for Forbidden Prayer Times in RED THEME.
 */
@Composable
fun ForbiddenPrayerTimesCard(
  forbiddenTimes: List<ForbiddenTimeItem>,
  appLanguage: String = "en",
  onToggleNotification: (String, Boolean) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier
) {
  val surfaceColor = MaterialTheme.colorScheme.surface
  val isDark = remember(surfaceColor) { surfaceColor.luminance() < 0.5f }
  val redContainerBg = if (isDark) Color(0xFF2A0D10) else Color(0xFFFEE2E2)
  val redBorderColor = if (isDark) Color(0xFF7F1D1D) else Color(0xFFF87171)
  val redTitleColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
  val redBodyColor = if (isDark) Color(0xFFFECACA) else Color(0xFF7F1D1D)
  val redActiveBadgeBg = Color(0xFFDC2626)

  val anyActive = remember(forbiddenTimes) { forbiddenTimes.any { it.isActiveNow } }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .border(1.5.dp, redBorderColor, RoundedCornerShape(20.dp)),
    colors = CardDefaults.cardColors(containerColor = redContainerBg),
    shape = RoundedCornerShape(20.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f, fill = false),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Forbidden prayer time warning",
            tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = AppLanguageHelper.getString("forbidden_prayers_title", appLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = redTitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        if (anyActive) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = redActiveBadgeBg
          ) {
            Text(
              text = AppLanguageHelper.getString("prohibited_now", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = AppLanguageHelper.getString("forbidden_prayers_subtitle", appLanguage),
        style = MaterialTheme.typography.bodySmall,
        color = redBodyColor.copy(alpha = 0.9f)
      )

      Spacer(modifier = Modifier.height(12.dp))

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        forbiddenTimes.forEach { item ->
          ForbiddenRow(
            item = item,
            isDark = isDark,
            titleColor = redTitleColor,
            bodyColor = redBodyColor,
            appLanguage = appLanguage,
            onToggleNotification = onToggleNotification
          )
        }
      }
    }
  }
}

@Composable
fun ForbiddenRow(
  item: ForbiddenTimeItem,
  isDark: Boolean,
  titleColor: Color,
  bodyColor: Color,
  appLanguage: String = "en",
  onToggleNotification: (String, Boolean) -> Unit = { _, _ -> }
) {
  val rowBg = if (item.isActiveNow) {
    if (isDark) Color(0xFF4C1D24) else Color(0xFFFECDD3)
  } else {
    if (isDark) Color.Transparent else Color(0x33FFFFFF)
  }

  val localizedName = remember(item.name, appLanguage) { item.getLocalizedName(appLanguage) }
  val localizedDesc = remember(item.name, appLanguage) { item.getLocalizedDescription(appLanguage) }
  val localizedInterval = remember(item.intervalFormatted, appLanguage) {
    AppLanguageHelper.localizeInterval(item.intervalFormatted, appLanguage).replace(" ", "\u00A0")
  }
  val onToggleClick = remember(item.name, item.notificationEnabled, onToggleNotification) {
    { onToggleNotification(item.name, !item.notificationEnabled) }
  }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = rowBg,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          AdaptiveMarqueeText(
            text = localizedName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            modifier = Modifier.weight(1f, fill = false)
          )
          if (item.isActiveNow) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
              shape = RoundedCornerShape(4.dp),
              color = Color(0xFFDC2626)
            ) {
              Text(
                text = AppLanguageHelper.getString("now_badge", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
        AdaptiveMarqueeText(
          text = localizedDesc,
          style = MaterialTheme.typography.bodySmall,
          color = bodyColor.copy(alpha = 0.85f),
          fontSize = 11.sp,
          modifier = Modifier.fillMaxWidth()
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = localizedInterval,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = titleColor,
          maxLines = 1,
          softWrap = false
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
          modifier = Modifier.size(44.dp),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = CircleShape,
            color = if (item.notificationEnabled) {
              Color(0xFFDC2626).copy(alpha = if (isDark) 0.35f else 0.2f)
            } else {
              if (isDark) Color(0x22FFFFFF) else Color(0x1ADC2626)
            },
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .clickable(onClick = onToggleClick)
              .testTag("forbidden_notif_toggle_${item.name.replace(" ", "_").lowercase()}")
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = if (item.notificationEnabled) Icons.Default.Notifications
                              else Icons.Default.NotificationsOff,
                contentDescription = "Toggle notification for ${item.name}",
                tint = if (item.notificationEnabled) {
                  if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                } else {
                  titleColor.copy(alpha = 0.75f)
                },
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Live Sun Location & Celestial Sky Arc Card.
 * Displays real-time sun position along the horizon, elevation angle, solar milestones, and daylight duration.
 * Separates static sky paths (cached via drawWithCache) from the rotating/pulsing sun indicator (isolated graphicsLayer)
 * to keep 120Hz scrolling smooth on low-powered CPUs.
 */
@Composable
fun SolarTimesCard(
  solarTimes: SolarTimes,
  appLanguage: String = "en",
  modifier: Modifier = Modifier
) {
  val sunriseFormatted = remember(solarTimes.sunriseFormatted, appLanguage) {
    AppLanguageHelper.localizeTime(solarTimes.sunriseFormatted, appLanguage)
  }
  val sunsetFormatted = remember(solarTimes.sunsetFormatted, appLanguage) {
    AppLanguageHelper.localizeTime(solarTimes.sunsetFormatted, appLanguage)
  }
  val surfaceColor = MaterialTheme.colorScheme.surface
  val isDark = remember(surfaceColor) { surfaceColor.luminance() < 0.5f }

  val infiniteTransition = rememberInfiniteTransition(label = "solar_pulse")
  val pulseState = infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400),
      repeatMode = RepeatMode.Reverse
    ),
    label = "sun_pulse"
  )
  val sunRotationState = infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(24000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sun_rotation"
  )

  Card(
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      // Header: Title, Subtitle, and Live Sun Status Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = AppLanguageHelper.getString("live_sun_section_title", appLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = if (solarTimes.isSunAboveHorizon) {
              "${AppLanguageHelper.getString("sun_above_horizon", appLanguage)} • ${AppLanguageHelper.getString("sun_altitude", appLanguage)} ${AppLanguageHelper.localizeNumbers("${solarTimes.sunAltitudeAngleDegrees.toInt()}°", appLanguage)}"
            } else {
              AppLanguageHelper.getString("sun_below_horizon", appLanguage)
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (solarTimes.isSunAboveHorizon) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (solarTimes.isSunAboveHorizon) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (solarTimes.isSunAboveHorizon) Color(0xFFD97706) else Color(0xFF94A3B8))
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (solarTimes.isSunAboveHorizon) {
                AppLanguageHelper.getString("sun_up", appLanguage)
              } else {
                AppLanguageHelper.getString("night_time", appLanguage)
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (solarTimes.isSunAboveHorizon) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Live Celestial Arc: Static cached backdrop + hardware-layered zero-alloc animated Sun/Moon
      val progress = solarTimes.currentProgress.coerceIn(0f, 1f)
      val isSunAbove = solarTimes.isSunAboveHorizon
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(125.dp)
      ) {
        // Layer 1: Static sky horizon, dotted arc, filled daylight area, and anchor dots (cached in drawWithCache)
        Spacer(
          modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
              val canvasWidth = size.width
              val canvasHeight = size.height
              val marginH = 34.dp.toPx()
              val horizonY = canvasHeight * 0.74f
              val arcHeight = canvasHeight * 0.58f
              val startX = marginH
              val endX = canvasWidth - marginH
              val spanX = endX - startX

              val horizonDashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
              val arcDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
              val horizonStart = Offset(12.dp.toPx(), horizonY)
              val horizonEnd = Offset(canvasWidth - 12.dp.toPx(), horizonY)
              val horizonColor = if (isDark) Color(0x33FFFFFF) else Color(0x28000000)
              val horizonStrokeW = 1.5.dp.toPx()

              val totalSteps = 60
              val baseArcPath = Path().apply {
                for (i in 0..totalSteps) {
                  val t = i / totalSteps.toFloat()
                  val px = startX + t * spanX
                  val py = horizonY - 4f * arcHeight * t * (1f - t)
                  if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
              }
              val baseArcColor = if (isDark) Color(0x40F59E0B) else Color(0x35F59E0B)
              val baseArcStroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = arcDashEffect,
                cap = StrokeCap.Round
              )

              val fillPath: Path?
              val fillBrush: Brush?
              val activeArcPath: Path?
              val activeArcBrush: Brush?
              val activeArcStroke: Stroke?
              val nightArcPath: Path?
              val nightArcColor = if (isDark) Color(0x2860A5FA) else Color(0x203B82F6)
              val nightArcStroke: Stroke?

              if (isSunAbove) {
                val activeSteps = (progress * totalSteps).toInt().coerceAtLeast(1)
                fillPath = Path().apply {
                  moveTo(startX, horizonY)
                  for (i in 0..activeSteps) {
                    val t = (i / totalSteps.toFloat()).coerceAtMost(progress)
                    val px = startX + t * spanX
                    val py = horizonY - 4f * arcHeight * t * (1f - t)
                    lineTo(px, py)
                  }
                  lineTo(startX + progress * spanX, horizonY)
                  close()
                }
                fillBrush = Brush.verticalGradient(
                  colors = listOf(Color(0x30F59E0B), Color(0x06F59E0B)),
                  startY = horizonY - arcHeight,
                  endY = horizonY
                )
                activeArcPath = Path().apply {
                  moveTo(startX, horizonY)
                  for (i in 1..activeSteps) {
                    val t = (i / totalSteps.toFloat()).coerceAtMost(progress)
                    val px = startX + t * spanX
                    val py = horizonY - 4f * arcHeight * t * (1f - t)
                    lineTo(px, py)
                  }
                }
                activeArcBrush = Brush.horizontalGradient(
                  colors = listOf(Color(0xFFF59E0B), Color(0xFFFBBF24), Color(0xFFFDE047)),
                  startX = startX,
                  endX = endX
                )
                activeArcStroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                nightArcPath = null
                nightArcStroke = null
              } else {
                fillPath = null
                fillBrush = null
                activeArcPath = null
                activeArcBrush = null
                activeArcStroke = null
                val nightArcHeight = canvasHeight * 0.22f
                nightArcPath = Path().apply {
                  for (i in 0..totalSteps) {
                    val t = i / totalSteps.toFloat()
                    val px = startX + t * spanX
                    val py = horizonY + 4f * nightArcHeight * t * (1f - t)
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                  }
                }
                nightArcStroke = Stroke(
                  width = 1.5.dp.toPx(),
                  pathEffect = arcDashEffect,
                  cap = StrokeCap.Round
                )
              }

              val dotRadius = 3.dp.toPx()
              val sunriseDot = Offset(startX, horizonY)
              val sunsetDot = Offset(endX, horizonY)

              onDrawBehind {
                drawLine(
                  color = horizonColor,
                  start = horizonStart,
                  end = horizonEnd,
                  strokeWidth = horizonStrokeW,
                  pathEffect = horizonDashEffect
                )
                drawPath(path = baseArcPath, color = baseArcColor, style = baseArcStroke)
                if (isSunAbove && fillPath != null && fillBrush != null && activeArcPath != null && activeArcBrush != null && activeArcStroke != null) {
                  drawPath(path = fillPath, brush = fillBrush)
                  drawPath(path = activeArcPath, brush = activeArcBrush, style = activeArcStroke)
                } else if (nightArcPath != null && nightArcStroke != null) {
                  drawPath(path = nightArcPath, color = nightArcColor, style = nightArcStroke)
                }
                drawCircle(color = Color(0xFFD97706), radius = dotRadius, center = sunriseDot)
                drawCircle(color = Color(0xFFEA580C), radius = dotRadius, center = sunsetDot)
              }
            }
        )

        // Layer 2: Hardware-isolated Sun/Moon indicator with pre-cached geometry & brushes
        Spacer(
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {}
            .drawWithCache {
              val canvasWidth = size.width
              val canvasHeight = size.height
              val marginH = 34.dp.toPx()
              val horizonY = canvasHeight * 0.74f
              val arcHeight = canvasHeight * 0.58f
              val startX = marginH
              val endX = canvasWidth - marginH
              val spanX = endX - startX

              if (isSunAbove) {
                val sunX = startX + progress * spanX
                val sunY = horizonY - 4f * arcHeight * progress * (1f - progress)
                val sunCenter = Offset(sunX, sunY)

                val diskRadius = 8.5.dp.toPx()
                val auraOuterR = 22.dp.toPx()
                val auraInnerR = 16.dp.toPx()
                val rimRadius = diskRadius + 0.8.dp.toPx()
                val innerSunR = 5.dp.toPx()
                val coreR = 3.dp.toPx()
                val sparkleLen = 4.2.dp.toPx()
                val sparkleStrokeW = 1.2.dp.toPx()

                val rayStartR = diskRadius + 1.2.dp.toPx()
                val majorRayEndR = rayStartR + 8.dp.toPx()
                val minorRayEndR = rayStartR + 5.dp.toPx()
                val majorStrokeW = 2.6.dp.toPx()
                val minorStrokeW = 1.8.dp.toPx()

                val numRays = 12
                val rayStarts = Array(numRays) { Offset.Zero }
                val rayEnds = Array(numRays) { Offset.Zero }
                val rayStrokeWidths = FloatArray(numRays)
                val flarePaths = ArrayList<Path>(6)
                val halfSpreadAngle = (10f * (PI / 180f)).toFloat()
                val flareTipR = diskRadius + 4.5.dp.toPx()

                for (i in 0 until numRays) {
                  val isMajor = i % 2 == 0
                  val angle = i * (2f * PI.toFloat() / numRays)
                  val cosA = cos(angle)
                  val sinA = sin(angle)
                  val endR = if (isMajor) majorRayEndR else minorRayEndR
                  rayStarts[i] = Offset(cosA * rayStartR, sinA * rayStartR)
                  rayEnds[i] = Offset(cosA * endR, sinA * endR)
                  rayStrokeWidths[i] = if (isMajor) majorStrokeW else minorStrokeW

                  if (isMajor) {
                    val leftA = angle - halfSpreadAngle
                    val rightA = angle + halfSpreadAngle
                    flarePaths.add(
                      Path().apply {
                        moveTo(cos(leftA) * diskRadius, sin(leftA) * diskRadius)
                        lineTo(cosA * flareTipR, sinA * flareTipR)
                        lineTo(cos(rightA) * diskRadius, sin(rightA) * diskRadius)
                        close()
                      }
                    )
                  }
                }

                val rayBrush = Brush.radialGradient(
                  colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xCCEA580C)),
                  center = Offset.Zero,
                  radius = majorRayEndR + 4.dp.toPx()
                )
                val sphereBrush = Brush.radialGradient(
                  colors = listOf(Color(0xFFFEF08A), Color(0xFFFBBF24), Color(0xFFF59E0B)),
                  center = Offset(-diskRadius * 0.2f, -diskRadius * 0.2f),
                  radius = diskRadius
                )
                val sparkleStartH = Offset(-sparkleLen, 0f)
                val sparkleEndH = Offset(sparkleLen, 0f)
                val sparkleStartV = Offset(0f, -sparkleLen)
                val sparkleEndV = Offset(0f, sparkleLen)

                onDrawBehind {
                  val pulse = pulseState.value
                  val rot = sunRotationState.value
                  val rayScale = 0.85f + 0.15f * pulse

                  drawCircle(color = Color(0x1EF59E0B), radius = auraOuterR * pulse, center = sunCenter)
                  drawCircle(color = Color(0x35FBBF24), radius = auraInnerR * pulse, center = sunCenter)

                  withTransform({
                    translate(left = sunX, top = sunY)
                    rotate(degrees = rot, pivot = Offset.Zero)
                    scale(scaleX = rayScale, scaleY = rayScale, pivot = Offset.Zero)
                  }) {
                    for (i in 0 until numRays) {
                      drawLine(
                        brush = rayBrush,
                        start = rayStarts[i],
                        end = rayEnds[i],
                        strokeWidth = rayStrokeWidths[i],
                        cap = StrokeCap.Round
                      )
                    }
                    for (i in 0 until flarePaths.size) {
                      drawPath(path = flarePaths[i], color = Color(0xDDF59E0B))
                    }
                  }

                  drawCircle(color = Color(0xFFEA580C), radius = rimRadius, center = sunCenter)
                  withTransform({ translate(left = sunX, top = sunY) }) {
                    drawCircle(brush = sphereBrush, radius = diskRadius, center = Offset.Zero)
                  }
                  drawCircle(color = Color(0xFFFEF9C3), radius = innerSunR, center = sunCenter)
                  drawCircle(color = Color.White, radius = coreR, center = sunCenter)
                  withTransform({ translate(left = sunX, top = sunY) }) {
                    drawLine(color = Color.White, start = sparkleStartH, end = sparkleEndH, strokeWidth = sparkleStrokeW, cap = StrokeCap.Round)
                    drawLine(color = Color.White, start = sparkleStartV, end = sparkleEndV, strokeWidth = sparkleStrokeW, cap = StrokeCap.Round)
                  }
                }
              } else {
                val nightArcHeight = canvasHeight * 0.22f
                val moonX = canvasWidth * 0.5f
                val moonY = horizonY + nightArcHeight * 0.9f
                val moonCenter = Offset(moonX, moonY)
                val moonCutoutCenter = Offset(moonX + 3.2.dp.toPx(), moonY - 2.2.dp.toPx())
                val starCenter = Offset(moonX + 7.dp.toPx(), moonY - 4.dp.toPx())
                val moonGlowR = 12.dp.toPx()
                val moonRadius = 6.5.dp.toPx()
                val starRadius = 1.5.dp.toPx()
                val moonGlowColor = if (isDark) Color(0x3060A5FA) else Color(0x253B82F6)
                val moonBodyColor = if (isDark) Color(0xFFBAE6FD) else Color(0xFF3B82F6)
                val bgSurfaceColor = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
                val starColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFF60A5FA)

                onDrawBehind {
                  val pulse = pulseState.value
                  drawCircle(color = moonGlowColor, radius = moonGlowR * pulse, center = moonCenter)
                  drawCircle(color = moonBodyColor, radius = moonRadius, center = moonCenter)
                  drawCircle(color = bgSurfaceColor, radius = moonRadius * 0.85f, center = moonCutoutCenter)
                  drawCircle(color = starColor, radius = starRadius, center = starCenter)
                }
              }
            }
        )
      }

      // Celestial Milestones: Sunrise and Sunset
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Sunrise Milestone
        Column(
          horizontalAlignment = Alignment.Start
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Brightness5,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = AppLanguageHelper.getString("sunrise", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
          Text(
            text = sunriseFormatted.replace(" ", "\u00A0"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
          )
        }

        // Sunset Milestone
        Column(
          horizontalAlignment = Alignment.End
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.WbTwilight,
              contentDescription = null,
              tint = Color(0xFFEA580C),
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = AppLanguageHelper.getString("sunset", appLanguage),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
          Text(
            text = sunsetFormatted.replace(" ", "\u00A0"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Daylight & Solar Stats Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Total Day Duration
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.weight(1f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(0xFFFEF3C7)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Brightness4,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = AppLanguageHelper.getString("day_length", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = AppLanguageHelper.localizeNumbers(solarTimes.dayDurationFormatted, appLanguage).replace(" ", "\u00A0"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }

        // Remaining Daylight or Night Counter
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.weight(1f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (solarTimes.isSunAboveHorizon) Color(0xFFFFEDD5) else Color(0xFFDBEAFE)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (solarTimes.isSunAboveHorizon) Icons.Filled.WbSunny else Icons.Outlined.Nightlight,
                contentDescription = null,
                tint = if (solarTimes.isSunAboveHorizon) Color(0xFFEA580C) else Color(0xFF2563EB),
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (solarTimes.isSunAboveHorizon) {
                  AppLanguageHelper.getString("daylight_remaining", appLanguage)
                } else {
                  AppLanguageHelper.getString("night_until_sunrise", appLanguage)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = AppLanguageHelper.localizeNumbers(solarTimes.daylightRemainingFormatted, appLanguage).replace(" ", "\u00A0"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun NextPrayerHeroCard(
  currentPrayer: PrayerItem? = null,
  activeForbiddenTime: ForbiddenTimeItem? = null,
  nextPrayer: PrayerItem? = null,
  isCloseToNextPrayer: Boolean = false,
  countdownText: String = "--:--:--",
  countdownFlow: StateFlow<String>? = null,
  cityName: String = "Makkah",
  cityLocation: CityLocation = CityLocation.DEFAULT_CITY,
  appLanguage: String = "en",
  onOpenQibla: () -> Unit = {},
  onOpenCity: () -> Unit = {}
) {
  val qiblaBearing = remember(cityLocation) {
    QiblaHelper.calculateQiblaBearing(cityLocation.latitude, cityLocation.longitude)
  }

  val isForbidden = activeForbiddenTime != null
  val surfaceColor = MaterialTheme.colorScheme.surface
  val isLightTheme = remember(surfaceColor) { surfaceColor.luminance() >= 0.5f }

  // When forbidden: Forbidden time is always prominently on top.
  // Otherwise, when almost close to next prayer: upcoming is on top and current is below.
  val showUpcomingOnTop = !isForbidden && (isCloseToNextPrayer || currentPrayer == null)

  val topPrayer = if (showUpcomingOnTop) nextPrayer else (currentPrayer ?: nextPrayer)
  val bottomPrayer = if (showUpcomingOnTop) currentPrayer else nextPrayer

  val topTag = when {
    isForbidden -> AppLanguageHelper.getString("forbidden_time_tag", appLanguage)
    showUpcomingOnTop -> AppLanguageHelper.getString("upcoming_prayer_tag", appLanguage)
    else -> AppLanguageHelper.getString("current_prayer_tag", appLanguage)
  }

  val topPrayerName = when {
    isForbidden -> activeForbiddenTime!!.getLocalizedName(appLanguage)
    else -> topPrayer?.type?.getLocalizedName(appLanguage) ?: "Prayer"
  }

  val topTimeFormatted = when {
    isForbidden -> AppLanguageHelper.localizeInterval(activeForbiddenTime!!.intervalFormatted, appLanguage)
    topPrayer?.endTimeFormatted != null -> {
      val start = AppLanguageHelper.localizeTime(topPrayer.timeFormatted, appLanguage)
      val end = AppLanguageHelper.localizeTime(topPrayer.endTimeFormatted, appLanguage)
      "$start - $end"
    }
    else -> AppLanguageHelper.localizeTime(topPrayer?.timeFormatted ?: "--:--", appLanguage)
  }

  val topArabicName = when {
    isForbidden -> activeForbiddenTime!!.arabicName
    else -> topPrayer?.type?.arabicName ?: ""
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
  ) {
    Box(
      modifier = Modifier.fillMaxWidth()
    ) {
      HeroPrayerCardMosqueBackground(
        isForbidden = isForbidden,
        isLightTheme = isLightTheme,
        modifier = Modifier.matchParentSize()
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp)
      ) {
        // Top Header Row: Status Tag & City Pill on left, Qibla on right
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          val tagBg = when {
            isForbidden && isLightTheme -> Color(0xD9FFF1F2)
            isForbidden -> Color(0x52EF4444)
            showUpcomingOnTop && isLightTheme -> Color(0xE6FEFCE8)
            showUpcomingOnTop -> Color(0x3DFDE047)
            isLightTheme -> Color.White.copy(alpha = 0.78f)
            else -> Color(0x33FFFFFF)
          }
          val tagTextColor = when {
            isForbidden && isLightTheme -> Color(0xFF991B1B)
            isForbidden -> Color(0xFFFECACA)
            showUpcomingOnTop && isLightTheme -> Color(0xFF854D0E)
            showUpcomingOnTop -> Color(0xFFFDE047)
            isLightTheme -> Color(0xFF0F5132)
            else -> Color(0xFFFEF3C7)
          }

          Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = tagBg,
              border = if (isLightTheme) {
                BorderStroke(
                  0.8.dp,
                  if (isForbidden) Color(0x40EF4444) else Color(0x450F5132)
                )
              } else {
                null
              },
              modifier = Modifier.weight(1f, fill = false)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                if (isForbidden) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isLightTheme) Color(0xFFDC2626) else Color(0xFFFECACA),
                    modifier = Modifier.size(12.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                } else if (showUpcomingOnTop) {
                  Icon(
                    imageVector = Icons.Outlined.Brightness5,
                    contentDescription = null,
                    tint = if (isLightTheme) Color(0xFFD97706) else Color(0xFFFDE047),
                    modifier = Modifier.size(12.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                } else {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(if (isLightTheme) Color(0xFF0F5132) else Color(0xFF86EFAC))
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                }
                AdaptiveMarqueeText(
                  text = topTag,
                  style = MaterialTheme.typography.labelSmall,
                  color = tagTextColor,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp
                )
              }
            }

            // Compact City Pill right next to the tag (unweighted so it is measured first and never hidden)
            val pillBg = when {
              isLightTheme && isForbidden -> Color(0xD9FFF1F2)
              isLightTheme -> Color.White.copy(alpha = 0.82f)
              else -> Color(0x33FFFFFF)
            }
            val pillContentColor = when {
              isLightTheme && isForbidden -> Color(0xFF7F1D1D)
              isLightTheme -> Color(0xFF0F5132)
              else -> Color(0xFFFEF3C7)
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = pillBg,
              border = if (isLightTheme) {
                BorderStroke(
                  0.8.dp,
                  if (isForbidden) Color(0x40EF4444) else Color(0x450F5132)
                )
              } else {
                null
              },
              modifier = Modifier
                .widthIn(max = 135.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpenCity() }
                .testTag("hero_city_button")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.LocationOn,
                  contentDescription = AppLanguageHelper.getString("select_city", appLanguage),
                  tint = pillContentColor,
                  modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                AdaptiveMarqueeText(
                  text = cityName.split(",")[0],
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = pillContentColor,
                  modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                  imageVector = Icons.Default.KeyboardArrowDown,
                  contentDescription = null,
                  tint = pillContentColor,
                  modifier = Modifier.size(13.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.width(6.dp))

          // Quick Qibla button in hero card (right aligned)
          val qiblaBg = when {
            isLightTheme && isForbidden -> Color(0xD9FFF1F2)
            isLightTheme -> Color.White.copy(alpha = 0.82f)
            else -> Color(0x26FFFFFF)
          }
          val qiblaTextColor = when {
            isLightTheme && isForbidden -> Color(0xFF7F1D1D)
            isLightTheme -> Color(0xFF0F5132)
            else -> Color(0xFFFEF3C7)
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = qiblaBg,
            border = if (isLightTheme) {
              BorderStroke(
                0.8.dp,
                if (isForbidden) Color(0x40EF4444) else Color(0x450F5132)
              )
            } else {
              null
            },
            modifier = Modifier.clickable { onOpenQibla() }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Explore,
                contentDescription = "Qibla direction",
                tint = if (isLightTheme) Color(0xFFD97706) else Color(0xFFFDE047),
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "${AppLanguageHelper.getString("qibla", appLanguage)} ${AppLanguageHelper.localizeNumbers("${qiblaBearing.toInt()}°", appLanguage)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = qiblaTextColor,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Prayer Name & Arabic Name
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          AdaptiveMarqueeText(
            text = topPrayerName,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = when {
              isLightTheme && isForbidden -> Color(0xFF7F1D1D)
              isLightTheme -> Color(0xFF022C22)
              else -> Color.White
            },
            modifier = Modifier.weight(1f, fill = false)
          )
          if (topArabicName.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = topArabicName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Normal,
              color = when {
                isLightTheme && isForbidden -> Color(0xFF991B1B)
                isLightTheme -> Color(0xFF0F5132)
                isForbidden -> Color(0xFFFECACA)
                else -> Color(0xCCFEF3C7)
              },
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Text(
          text = topTimeFormatted.replace(" ", "\u00A0"),
          style = MaterialTheme.typography.titleLarge,
          color = when {
            isLightTheme && isForbidden -> Color(0xFFDC2626)
            isLightTheme -> Color(0xFFB45309)
            isForbidden -> Color(0xFFFECACA)
            else -> Color(0xFFFDE047)
          },
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth()
        )

        if (!isForbidden && !showUpcomingOnTop && topPrayer?.type == PrayerType.TAHAJJUD) {
          Spacer(modifier = Modifier.height(3.dp))
          AdaptiveMarqueeText(
            text = "• ${AppLanguageHelper.getString("isha_makruh_hero", appLanguage)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (isLightTheme) Color(0xFFB45309) else Color(0xFFFEF08A),
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
          )
        } else if (!isForbidden && !showUpcomingOnTop && (topPrayer?.type == PrayerType.ISHA || topPrayer?.type == PrayerType.ASR) && topPrayer.isMakruh) {
          Spacer(modifier = Modifier.height(3.dp))
          val isAsrTop = topPrayer.type == PrayerType.ASR
          val locMakruh = if (!topPrayer.makruhTimeFormatted.isNullOrEmpty()) {
            AppLanguageHelper.localizeTime(topPrayer.makruhTimeFormatted, appLanguage)
          } else ""
          val descText = if (locMakruh.isNotEmpty()) {
            val activeKey = if (isAsrTop) "asr_makruh_active_desc" else "isha_makruh_active_desc"
            String.format(Locale.getDefault(), AppLanguageHelper.getString(activeKey, appLanguage), locMakruh)
          } else {
            val fallbackKey = if (isAsrTop) "asr_makruh_desc" else "isha_makruh_desc"
            AppLanguageHelper.getString(fallbackKey, appLanguage)
          }
          AdaptiveMarqueeText(
            text = "• $descText",
            style = MaterialTheme.typography.bodySmall,
            color = if (isLightTheme) Color(0xFFB45309) else Color(0xFFFEF08A),
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
          )
        } else if (!isForbidden && !showUpcomingOnTop && (topPrayer?.type == PrayerType.ISHA || topPrayer?.type == PrayerType.ASR) && topPrayer.isMakruhSoon) {
          Spacer(modifier = Modifier.height(3.dp))
          val isAsrTop = topPrayer.type == PrayerType.ASR
          val locMakruh = if (!topPrayer.makruhTimeFormatted.isNullOrEmpty()) {
            AppLanguageHelper.localizeTime(topPrayer.makruhTimeFormatted, appLanguage)
          } else "--:--"
          val soonHeroKey = if (isAsrTop) "asr_makruh_soon_hero" else "isha_makruh_soon_hero"
          val heroText = String.format(Locale.getDefault(), AppLanguageHelper.getString(soonHeroKey, appLanguage), locMakruh)
          AdaptiveMarqueeText(
            text = heroText,
            style = MaterialTheme.typography.bodySmall,
            color = if (isLightTheme) Color(0xFFC2410C) else Color(0xFFFED7AA),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
          )
        }

        if (isForbidden) {
          if (activeForbiddenTime?.name == "Sunset Transition") {
            Spacer(modifier = Modifier.height(3.dp))
            AdaptiveMarqueeText(
              text = "• ${AppLanguageHelper.getString("asr_makruh_hero", appLanguage)}",
              style = MaterialTheme.typography.bodySmall,
              color = if (isLightTheme) Color(0xFFB45309) else Color(0xFFFEF08A),
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp
            )
          }
          Spacer(modifier = Modifier.height(3.dp))
          AdaptiveMarqueeText(
            text = AppLanguageHelper.getString("prohibited_now_sub", appLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = if (isLightTheme) Color(0xFF991B1B) else Color(0xEEFECACA)
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dynamic placement based on closeness / forbidden status:
        if (isForbidden) {
          // In forbidden time: Show next upcoming prayer & countdown until forbidden time ends / prayer begins
          if (nextPrayer != null) {
            CompactUpcomingPrayerBar(
              prayer = nextPrayer,
              countdownText = countdownText,
              countdownFlow = countdownFlow,
              appLanguage = appLanguage,
              isForbidden = true,
              isLightTheme = isLightTheme
            )
          } else {
            CountdownTimerBar(
              countdownText = countdownText,
              countdownFlow = countdownFlow,
              appLanguage = appLanguage,
              isForbidden = true,
              isLightTheme = isLightTheme
            )
          }
        } else if (showUpcomingOnTop) {
          // Approaching next prayer: Countdown bar is on top, current prayer is smaller below
          CountdownTimerBar(
            countdownText = countdownText,
            countdownFlow = countdownFlow,
            appLanguage = appLanguage,
            isLightTheme = isLightTheme
          )

          if (bottomPrayer != null) {
            Spacer(modifier = Modifier.height(10.dp))
            val isBottomIshaBeforeTahajjud = bottomPrayer.type == PrayerType.ISHA && nextPrayer?.type == PrayerType.TAHAJJUD
            val secondaryStatusText = if (isBottomIshaBeforeTahajjud) {
              AppLanguageHelper.getString("pray_soon", appLanguage)
            } else {
              AppLanguageHelper.getString("ending_soon", appLanguage)
            }
            CompactSecondaryPrayerBar(
              label = AppLanguageHelper.getString("current_prefix", appLanguage).replace(":", "").trim(),
              prayer = bottomPrayer,
              statusText = secondaryStatusText,
              appLanguage = appLanguage,
              isLightTheme = isLightTheme
            )
          }
        } else {
          // Normal: Current prayer is on top, upcoming prayer is moved below and smaller
          if (bottomPrayer != null) {
            CompactUpcomingPrayerBar(
              prayer = bottomPrayer,
              countdownText = countdownText,
              countdownFlow = countdownFlow,
              appLanguage = appLanguage,
              isLightTheme = isLightTheme
            )
          } else {
            CountdownTimerBar(
              countdownText = countdownText,
              countdownFlow = countdownFlow,
              appLanguage = appLanguage,
              isLightTheme = isLightTheme
            )
          }
        }
      }
      HeroPrayerCardEdgeShine(
        isForbidden = isForbidden,
        isLightTheme = isLightTheme,
        cornerRadius = 24.dp,
        modifier = Modifier.matchParentSize()
      )
    }
  }
}

@Composable
private fun CompactUpcomingPrayerBar(
  prayer: PrayerItem,
  countdownText: String,
  countdownFlow: StateFlow<String>? = null,
  appLanguage: String = "en",
  isForbidden: Boolean = false,
  isLightTheme: Boolean = false
) {
  val icon = remember(prayer.type) { getPrayerIcon(prayer.type) }
  val localizedName = remember(prayer.type, appLanguage) { prayer.type.getLocalizedName(appLanguage) }
  val timeDisplay = remember(prayer.timeFormatted, prayer.endTimeFormatted, appLanguage) {
    val start = AppLanguageHelper.localizeTime(prayer.timeFormatted, appLanguage)
    if (!prayer.endTimeFormatted.isNullOrEmpty()) {
      val end = AppLanguageHelper.localizeTime(prayer.endTimeFormatted, appLanguage)
      "$start - $end".replace(" ", "\u00A0")
    } else {
      start.replace(" ", "\u00A0")
    }
  }

  val borderBrush = remember(isForbidden, isLightTheme) {
    val barBorderColors = when {
      isForbidden -> listOf(
        Color(0xFFF87171).copy(alpha = 0.92f),
        Color(0xFFFCA5A5),
        Color(0xFFEF4444).copy(alpha = 0.92f)
      )
      isLightTheme -> listOf(
        Color(0xFF0F5132).copy(alpha = 0.85f),
        Color(0xFF2E7857),
        Color(0xFF0F5132).copy(alpha = 0.85f)
      )
      else -> listOf(
        Color(0xFF34D399).copy(alpha = 0.88f),
        Color(0xFF6EE7B7),
        Color(0xFF10B981).copy(alpha = 0.88f)
      )
    }
    Brush.horizontalGradient(barBorderColors)
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = when {
      isLightTheme -> Color.White.copy(alpha = 0.88f)
      isForbidden -> Color(0x38200408)
      else -> Color(0x3801120C)
    },
    border = BorderStroke(1.8.dp, borderBrush),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(
              when {
                isLightTheme && isForbidden -> Color(0x24EF4444)
                isLightTheme -> Color(0xFFD1E7DD).copy(alpha = 0.85f)
                isForbidden -> Color(0x2EF87171)
                else -> Color(0x2634D399)
              }
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
              isLightTheme && isForbidden -> Color(0xFFDC2626)
              isLightTheme -> Color(0xFFD97706)
              else -> Color(0xFFFDE047)
            },
            modifier = Modifier.size(18.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          val upcomingAnnotated = remember(localizedName, appLanguage, isLightTheme, isForbidden) {
            buildAnnotatedString {
              append(AppLanguageHelper.getString("upcoming_prefix", appLanguage))
              withStyle(
                SpanStyle(
                  fontWeight = FontWeight.Bold,
                  color = when {
                    isLightTheme && isForbidden -> Color(0xFF7F1D1D)
                    isLightTheme -> Color(0xFF022C22)
                    else -> Color.White
                  }
                )
              ) {
                append(localizedName)
              }
            }
          }
          Text(
            text = upcomingAnnotated,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isLightTheme) Color(0xFF0F5132) else Color(0xCCFFFFFF),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = timeDisplay,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = when {
              isLightTheme && isForbidden -> Color(0xFFB91C1C)
              isLightTheme -> Color(0xFFB45309)
              else -> Color(0xFFFDE047)
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isLightTheme) Color.White.copy(alpha = 0.94f) else Color(0x47000000),
        border = BorderStroke(
          1.2.dp,
          when {
            isForbidden -> Color(0x8CF87171)
            isLightTheme -> Color(0x990F5132)
            else -> Color(0x9910B981)
          }
        )
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Outlined.Brightness5,
            contentDescription = null,
            tint = when {
              isLightTheme && isForbidden -> Color(0xFFDC2626)
              isLightTheme -> Color(0xFFD97706)
              else -> Color(0xFFFDE047)
            },
            modifier = Modifier.size(13.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          LiveUpcomingCountdownText(
            countdownFlow = countdownFlow,
            fallbackCountdown = countdownText,
            appLanguage = appLanguage,
            textColor = when {
              isLightTheme && isForbidden -> Color(0xFF991B1B)
              isLightTheme -> Color(0xFFB45309)
              else -> Color(0xFFFDE047)
            }
          )
        }
      }
    }
  }
}

/**
 * Isolated leaf composable for the 1-second countdown badge so ticking every second
 * only recomposes this single Text node rather than the whole UpcomingPrayerBar.
 */
@Composable
private fun LiveUpcomingCountdownText(
  countdownFlow: StateFlow<String>?,
  fallbackCountdown: String,
  appLanguage: String,
  textColor: Color = Color(0xFFFDE047)
) {
  val liveCountdown = countdownFlow?.collectAsStateWithLifecycle()?.value ?: fallbackCountdown
  val localizedCountdown = AppLanguageHelper.localizeCountdown(liveCountdown, appLanguage)
  Text(
    text = "${AppLanguageHelper.getString("in_prefix", appLanguage)}$localizedCountdown",
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.Bold,
    color = textColor,
    letterSpacing = 0.3.sp,
    maxLines = 1,
    softWrap = false
  )
}

@Composable
private fun CompactSecondaryPrayerBar(
  label: String,
  prayer: PrayerItem,
  statusText: String,
  appLanguage: String = "en",
  isLightTheme: Boolean = false
) {
  val icon = remember(prayer.type) { getPrayerIcon(prayer.type) }
  val localizedName = remember(prayer.type, appLanguage) { prayer.type.getLocalizedName(appLanguage) }
  val localizedTime = remember(prayer.timeFormatted, appLanguage) { AppLanguageHelper.localizeTime(prayer.timeFormatted, appLanguage) }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isLightTheme) Color.White.copy(alpha = 0.88f) else Color(0x3801120C),
    border = BorderStroke(1.5.dp, if (isLightTheme) Color(0x990F5132) else Color(0x8534D399)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isLightTheme) Color(0xFFD1E7DD).copy(alpha = 0.85f) else Color(0x26FFFFFF)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isLightTheme) Color(0xFF0F5132) else Color(0xCCFEF3C7),
            modifier = Modifier.size(15.dp)
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        val timeDisplay = if (!prayer.endTimeFormatted.isNullOrEmpty()) {
          val end = AppLanguageHelper.localizeTime(prayer.endTimeFormatted, appLanguage)
          "$localizedTime - $end"
        } else {
          localizedTime
        }
        Text(
          text = buildAnnotatedString {
            append("$label: ")
            withStyle(
              SpanStyle(
                fontWeight = FontWeight.SemiBold,
                color = if (isLightTheme) Color(0xFF022C22) else Color.White
              )
            ) {
              append(localizedName)
            }
            append(" (${timeDisplay.replace(" ", "\u00A0")})")
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (isLightTheme) Color(0xFF0F5132) else Color(0xB3FFFFFF),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(6.dp))

      Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isLightTheme) Color(0xFFD1E7DD).copy(alpha = 0.85f) else Color(0x28FFFFFF)
      ) {
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelSmall,
          color = if (isLightTheme) Color(0xFF0A3622) else Color(0xEEFFFFFF),
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
      }
    }
  }
}

@Composable
private fun CountdownTimerBar(
  countdownText: String,
  countdownFlow: StateFlow<String>? = null,
  appLanguage: String = "en",
  isForbidden: Boolean = false,
  isLightTheme: Boolean = false
) {
  val borderBrush = remember(isForbidden, isLightTheme) {
    val barBorderColors = when {
      isForbidden -> listOf(
        Color(0xFFF87171).copy(alpha = 0.92f),
        Color(0xFFFCA5A5),
        Color(0xFFEF4444).copy(alpha = 0.92f)
      )
      isLightTheme -> listOf(
        Color(0xFF0F5132).copy(alpha = 0.85f),
        Color(0xFF2E7857),
        Color(0xFF0F5132).copy(alpha = 0.85f)
      )
      else -> listOf(
        Color(0xFF34D399).copy(alpha = 0.88f),
        Color(0xFF6EE7B7),
        Color(0xFF10B981).copy(alpha = 0.88f)
      )
    }
    Brush.horizontalGradient(barBorderColors)
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = when {
      isLightTheme -> Color.White.copy(alpha = 0.88f)
      isForbidden -> Color(0x38200408)
      else -> Color(0x3801120C)
    },
    border = BorderStroke(1.8.dp, borderBrush),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = Icons.Outlined.Brightness5,
          contentDescription = null,
          tint = when {
            isLightTheme && isForbidden -> Color(0xFFDC2626)
            isLightTheme -> Color(0xFFD97706)
            else -> Color(0xFFFDE047)
          },
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = AppLanguageHelper.getString("time_remaining", appLanguage),
          style = MaterialTheme.typography.bodyMedium,
          color = when {
            isLightTheme && isForbidden -> Color(0xFF7F1D1D)
            isLightTheme -> Color(0xFF022C22)
            else -> Color(0xE6FFFFFF)
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      LiveTimerBarCountdownText(
        countdownFlow = countdownFlow,
        fallbackCountdown = countdownText,
        appLanguage = appLanguage,
        textColor = when {
          isLightTheme && isForbidden -> Color(0xFF991B1B)
          isLightTheme -> Color(0xFFB45309)
          else -> Color(0xFFFDE047)
        }
      )
    }
  }
}

@Composable
private fun LiveTimerBarCountdownText(
  countdownFlow: StateFlow<String>?,
  fallbackCountdown: String,
  appLanguage: String,
  textColor: Color = Color(0xFFFDE047)
) {
  val liveCountdown = countdownFlow?.collectAsStateWithLifecycle()?.value ?: fallbackCountdown
  val localizedCountdown = AppLanguageHelper.localizeCountdown(liveCountdown, appLanguage)
  Text(
    text = localizedCountdown,
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.Bold,
    color = textColor,
    letterSpacing = 0.5.sp,
    maxLines = 1,
    softWrap = false
  )
}

@Composable
fun BatteryArchitectureCard(
  syncSource: String,
  lastSynced: String,
  appLanguage: String = "en",
  modifier: Modifier = Modifier
) {
  Card(
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant
    ),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.BatterySaver,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = AppLanguageHelper.getString("battery_arch_title", appLanguage),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      ArchitectureBullet(
        title = AppLanguageHelper.getString("battery_bullet_1_title", appLanguage),
        desc = AppLanguageHelper.getString("battery_bullet_1_desc", appLanguage)
      )
      Spacer(modifier = Modifier.height(4.dp))
      ArchitectureBullet(
        title = AppLanguageHelper.getString("battery_bullet_2_title", appLanguage),
        desc = AppLanguageHelper.getString("battery_bullet_2_desc", appLanguage)
      )
      Spacer(modifier = Modifier.height(4.dp))
      ArchitectureBullet(
        title = AppLanguageHelper.getString("battery_bullet_3_title", appLanguage),
        desc = "${AppLanguageHelper.getString("battery_bullet_3_desc", appLanguage)} ($syncSource - $lastSynced)"
      )
      Spacer(modifier = Modifier.height(4.dp))
      ArchitectureBullet(
        title = AppLanguageHelper.getString("battery_bullet_4_title", appLanguage),
        desc = AppLanguageHelper.getString("battery_bullet_4_desc", appLanguage)
      )
    }
  }
}

@Composable
fun ArchitectureBullet(title: String, desc: String) {
  Row(modifier = Modifier.fillMaxWidth()) {
    Icon(
      imageVector = Icons.Default.CheckCircle,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier
        .size(16.dp)
        .padding(top = 2.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = desc,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
      )
    }
  }
}

/**
 * Single-line Text that only attaches Modifier.basicMarquee if the text actually overflows
 * horizontally. Keeps zero MarqueeModifierNode overhead for strings that fit cleanly.
 */
@Composable
private fun AdaptiveMarqueeText(
  text: String,
  style: androidx.compose.ui.text.TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
  fontWeight: FontWeight? = null,
  fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
  letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
  var isOverflowing by remember(text) { mutableStateOf(false) }
  Text(
    text = text,
    style = style,
    color = color,
    fontWeight = fontWeight,
    fontSize = fontSize,
    letterSpacing = letterSpacing,
    maxLines = 1,
    softWrap = false,
    overflow = TextOverflow.Clip,
    onTextLayout = { layoutResult ->
      if (layoutResult.hasVisualOverflow && !isOverflowing) {
        isOverflowing = true
      }
    },
    modifier = if (isOverflowing) {
      modifier.basicMarquee(
        iterations = Int.MAX_VALUE,
        spacing = MarqueeSpacing(12.dp)
      )
    } else {
      modifier
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerRowCard(
  prayer: PrayerItem,
  appLanguage: String = "en",
  onToggleNotification: (String, Boolean) -> Unit = { _, _ -> }
) {
  val isHighlighted = prayer.isNext
  val isCurrent = prayer.isCurrent
  val isPassed = prayer.isPassed && !isHighlighted && !isCurrent

  val cardBg = when {
    isHighlighted -> MaterialTheme.colorScheme.primaryContainer
    isCurrent -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    isPassed -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
    else -> MaterialTheme.colorScheme.surface
  }

  val textColor = when {
    isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
    isCurrent -> MaterialTheme.colorScheme.onSurface
    isPassed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    else -> MaterialTheme.colorScheme.onSurface
  }

  val surfaceColor = MaterialTheme.colorScheme.surface
  val isDarkSurface = remember(surfaceColor) { surfaceColor.luminance() < 0.5f }
  val icon = remember(prayer.type) { getPrayerIcon(prayer.type) }
  val localizedName = remember(prayer.type, appLanguage) { prayer.type.getLocalizedName(appLanguage) }
  val localizedDesc = remember(prayer.type, appLanguage) { prayer.type.getLocalizedDescription(appLanguage) }
  val localizedTime = remember(prayer.timeFormatted, appLanguage) {
    AppLanguageHelper.localizeTime(prayer.timeFormatted, appLanguage).replace(" ", "\u00A0")
  }
  val bottomText = remember(prayer, appLanguage, localizedDesc, isCurrent, isHighlighted, isPassed) {
    val isAsr = prayer.type == PrayerType.ASR
    when {
      prayer.isMakruhSoon && !prayer.makruhTimeFormatted.isNullOrEmpty() -> {
        val locMakruh = AppLanguageHelper.localizeTime(prayer.makruhTimeFormatted, appLanguage)
        val soonDescKey = if (isAsr) "asr_makruh_soon_desc" else "isha_makruh_soon_desc"
        String.format(Locale.getDefault(), AppLanguageHelper.getString(soonDescKey, appLanguage), locMakruh)
      }
      prayer.isMakruh && !prayer.makruhTimeFormatted.isNullOrEmpty() -> {
        val locMakruh = AppLanguageHelper.localizeTime(prayer.makruhTimeFormatted, appLanguage)
        val activeDescKey = if (isAsr) "asr_makruh_active_desc" else "isha_makruh_active_desc"
        String.format(Locale.getDefault(), AppLanguageHelper.getString(activeDescKey, appLanguage), locMakruh)
      }
      prayer.isMakruh -> {
        val descKey = if (isAsr) "asr_makruh_desc" else "isha_makruh_desc"
        AppLanguageHelper.getString(descKey, appLanguage)
      }
      isCurrent -> "${AppLanguageHelper.getString("current_prayer_prefix", appLanguage)}$localizedDesc"
      isHighlighted -> localizedDesc
      isPassed && localizedDesc.isNotEmpty() -> "${AppLanguageHelper.getString("passed_prefix", appLanguage)}$localizedDesc"
      isPassed -> AppLanguageHelper.getString("passed_label", appLanguage)
      localizedDesc.isNotEmpty() -> localizedDesc
      else -> ""
    }
  }
  val onBellClick = remember(prayer.type.displayName, prayer.notificationEnabled, onToggleNotification) {
    { onToggleNotification(prayer.type.displayName, !prayer.notificationEnabled) }
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    border = when {
      isHighlighted -> BorderStroke(2.2.dp, MaterialTheme.colorScheme.primary)
      isCurrent -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
      else -> null
    },
    colors = CardDefaults.cardColors(containerColor = cardBg),
    shape = RoundedCornerShape(16.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 2.dp else 0.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(
            when {
              isHighlighted -> MaterialTheme.colorScheme.primary
              isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = localizedName,
          tint = when {
            isHighlighted -> MaterialTheme.colorScheme.onPrimary
            isCurrent -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.size(18.dp)
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(
        modifier = Modifier.weight(1f)
      ) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = localizedName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isHighlighted || isCurrent) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.CenterVertically)
          )
          if (isHighlighted) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.align(Alignment.CenterVertically)
            ) {
              Text(
                text = AppLanguageHelper.getString("next_badge", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
              )
            }
          } else if (isCurrent) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.align(Alignment.CenterVertically)
            ) {
              Text(
                text = AppLanguageHelper.getString("current_badge", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
              )
            }
          }
          if (prayer.isMakruh) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = Color(0xFFD97706),
              modifier = Modifier.align(Alignment.CenterVertically)
            ) {
              Text(
                text = AppLanguageHelper.getString("makruh_badge", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
              )
            }
          } else if (prayer.isMakruhSoon) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = Color(0xFFEA580C),
              modifier = Modifier.align(Alignment.CenterVertically)
            ) {
              AdaptiveMarqueeText(
                text = AppLanguageHelper.getString("makruh_soon_badge", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
              )
            }
          }
        }

        if (bottomText.isNotEmpty()) {
          AdaptiveMarqueeText(
            text = bottomText,
            style = MaterialTheme.typography.labelSmall,
            color = when {
              prayer.isMakruhSoon -> Color(0xFFEA580C)
              prayer.isMakruh -> Color(0xFFD97706)
              isCurrent -> MaterialTheme.colorScheme.primary
              else -> textColor.copy(alpha = if (isPassed) 0.6f else 0.65f)
            },
            fontWeight = if (prayer.isMakruhSoon || isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(
        horizontalAlignment = Alignment.End
      ) {
        Text(
          text = localizedTime,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = textColor,
          maxLines = 1,
          softWrap = false
        )
        if (!prayer.endTimeFormatted.isNullOrEmpty()) {
          val endStr = remember(prayer.endTimeFormatted, appLanguage) {
            val localizedEndTime = AppLanguageHelper.localizeTime(prayer.endTimeFormatted, appLanguage)
            "${AppLanguageHelper.getString("ends_at_label", appLanguage)} $localizedEndTime".replace(" ", "\u00A0")
          }
          Text(
            text = endStr,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = if (isPassed) 0.55f else 0.75f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
          )
        }
        if (!prayer.localMosqueTimeFormatted.isNullOrEmpty()) {
          val localStr = remember(prayer.localMosqueTimeFormatted, appLanguage) {
            val localizedLocalTime = AppLanguageHelper.localizeTime(prayer.localMosqueTimeFormatted, appLanguage)
            "${AppLanguageHelper.getString("local_mosque_time_prefix", appLanguage)} $localizedLocalTime".replace(" ", "\u00A0")
          }
          Text(
            text = localStr,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = if (isPassed) 0.55f else 0.75f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
          )
        }
        if ((prayer.type == PrayerType.ISHA || prayer.type == PrayerType.ASR) && !prayer.makruhTimeFormatted.isNullOrEmpty() && !isPassed) {
          val isNearOrActive = prayer.isMakruhSoon || prayer.isMakruh
          val makruhStr = remember(prayer.makruhTimeFormatted, appLanguage, isNearOrActive) {
            val localizedMakruhTime = AppLanguageHelper.localizeTime(prayer.makruhTimeFormatted, appLanguage)
            "${if (isNearOrActive) "⚠️ " else ""}${AppLanguageHelper.getString("makruh_time_label", appLanguage)} $localizedMakruhTime".replace(" ", "\u00A0")
          }
          Text(
            text = makruhStr,
            style = MaterialTheme.typography.labelSmall,
            color = when {
              prayer.isMakruhSoon -> Color(0xFFEA580C)
              prayer.isMakruh -> Color(0xFFD97706)
              else -> textColor.copy(alpha = 0.75f)
            },
            fontSize = 10.sp,
            fontWeight = if (isNearOrActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          shape = CircleShape,
          color = if (prayer.notificationEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
          } else {
            if (isDarkSurface) Color(0x24FFFFFF) else Color(0x12000000)
          },
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onBellClick)
            .testTag("prayer_notif_toggle_${prayer.type.name.lowercase()}")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
              imageVector = if (prayer.notificationEnabled) Icons.Default.Notifications
                            else Icons.Default.NotificationsOff,
              contentDescription = "Toggle alert for $localizedName",
              tint = if (prayer.notificationEnabled) MaterialTheme.colorScheme.primary
                     else textColor.copy(alpha = 0.75f),
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
fun CitySelectionDialog(
  currentCity: CityLocation,
  appLanguage: String = "en",
  isDetectingLocation: Boolean = false,
  onSelectGps: () -> Unit,
  onSelect: (CityLocation) -> Unit,
  onDismiss: () -> Unit
) {
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  var searchQuery by remember { mutableStateOf("") }
  val filteredCities = remember(searchQuery) {
    if (searchQuery.isBlank()) {
      CityLocation.PRESET_CITIES
    } else {
      val query = searchQuery.trim().lowercase()
      CityLocation.PRESET_CITIES.filter {
        it.name.lowercase().contains(query) || it.country.lowercase().contains(query)
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    )
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth(if (isLandscape) 0.92f else 0.94f)
        .widthIn(max = if (isLandscape) 780.dp else 460.dp)
        .fillMaxHeight(if (isLandscape) 0.94f else 0.84f)
        .padding(vertical = if (isLandscape) 6.dp else 16.dp)
        .testTag("city_selection_dialog")
    ) {
      @Composable
      fun DialogHeader() {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = AppLanguageHelper.getString("select_location", appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "${AppLanguageHelper.getString("world_cities", appLanguage)} (${AppLanguageHelper.localizeNumbers(filteredCities.size.toString(), appLanguage)})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = AppLanguageHelper.getString("close", appLanguage),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      @Composable
      fun GpsCard() {
        Card(
          onClick = onSelectGps,
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("gps_dialog_item")
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center
            ) {
              if (isDetectingLocation) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              } else {
                Icon(
                  imageVector = Icons.Default.MyLocation,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = AppLanguageHelper.getString("use_gps", appLanguage),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              )
              Text(
                text = if (isDetectingLocation) AppLanguageHelper.getString("detecting_location", appLanguage)
                       else AppLanguageHelper.getString("auto_detect_gps", appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
              )
            }
          }
        }
      }

      @Composable
      fun CitySearchField() {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("city_search_input"),
          placeholder = { Text(AppLanguageHelper.getString("search_cities_placeholder", appLanguage)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = "Search",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(
                  imageVector = Icons.Default.Clear,
                  contentDescription = "Clear search",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
          )
        )
      }

      @Composable
      fun CityList(modifier: Modifier = Modifier) {
        if (filteredCities.isEmpty()) {
          Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = AppLanguageHelper.getString("no_cities_found", appLanguage),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            items(filteredCities, key = { "${it.name}_${it.country}" }) { city ->
              val isSelected = city.name == currentCity.name && city.country == currentCity.country
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                  )
                  .clickable { onSelect(city) }
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = city.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                           else MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = city.country,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
            }
          }
        }
      }

      if (isLandscape) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
        ) {
          DialogHeader()
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Column(
              modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              GpsCard()
              CitySearchField()
            }
            Box(
              modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
            ) {
              CityList()
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
        ) {
          DialogHeader()
          Spacer(modifier = Modifier.height(12.dp))
          GpsCard()
          Spacer(modifier = Modifier.height(10.dp))
          CitySearchField()
          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
          ) {
            CityList()
          }
        }
      }
    }
  }
}

fun getPrayerIcon(type: PrayerType): ImageVector {
  return when (type) {
    PrayerType.FAJR -> Icons.Outlined.WbTwilight
    PrayerType.SUNRISE -> Icons.Outlined.Brightness5
    PrayerType.ISHRAQ -> Icons.Outlined.Brightness5
    PrayerType.DUHA -> Icons.Default.WbSunny
    PrayerType.DHUHR -> Icons.Default.WbSunny
    PrayerType.ASR -> Icons.Outlined.Brightness6
    PrayerType.MAGHRIB -> Icons.Outlined.WbTwilight
    PrayerType.ISHA -> Icons.Outlined.Bedtime
    PrayerType.TAHAJJUD -> Icons.Outlined.Nightlight
  }
}

/**
 * Side menu drawer content providing easy access to Language selection,
 * Refresh prayer times, City selection, GPS, Qibla compass, Theme, and Updates.
 */
@Composable
fun PrayerSideMenuContent(
  uiState: PrayerUiState,
  onOpenCloudSync: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onToggleDataSaver: (Boolean) -> Unit = {},
  onOpenLanguage: () -> Unit,
  onRefreshSync: () -> Unit,
  onOpenCitySelector: () -> Unit,
  onDetectGps: () -> Unit,
  onOpenQibla: () -> Unit,
  onOpenMosqueFinder: () -> Unit = {},
  onOpenLocalPrayers: () -> Unit = {},
  onOpenHijriCalendar: () -> Unit,
  onOpenImportantPrayers: () -> Unit,
  onOpenTheme: () -> Unit,
  onOpenAlertSound: () -> Unit,
  onOpenTasbeeh: () -> Unit,
  onOpenFeatureTips: () -> Unit = {},
  onCheckUpdates: () -> Unit,
  onReportBug: () -> Unit,
  onTestNotification: () -> Unit,
  onCloseDrawer: () -> Unit
) {
  val lang = uiState.appLanguage
  val currentLanguageName = when (lang) {
    "bn" -> "বাংলা (Bengali)"
    "ar" -> "العربية (Arabic)"
    else -> "English"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp)
  ) {
    // Top App Branding & Location Header
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 14.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "My Own Prayer", // App Name MUST NEVER CHANGE
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
          ) {
            Text(
              text = "Beta",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${uiState.currentCity.name}, ${uiState.currentCity.country}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Navigation Menu Items
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

      // 1. Cloud Backup & Google Account Sync
      item(key = "drawer_cloud_sync") {
        val cloudSync = uiState.cloudSync
        NavigationDrawerItem(
          icon = {
            if (cloudSync.isAuthBusy || cloudSync.isSyncBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
              )
            } else {
              Icon(
                imageVector = when {
                  !cloudSync.isSignedIn -> Icons.Default.CloudSync
                  cloudSync.hasPendingOfflineChanges || !uiState.isOnline -> Icons.Default.CloudUpload
                  else -> Icons.Default.CloudDone
                },
                contentDescription = AppLanguageHelper.getString("cloud_backup_title", lang),
                tint = MaterialTheme.colorScheme.primary
              )
            }
          },
          label = {
            Column {
              Text(
                text = AppLanguageHelper.getString("cloud_backup_title", lang),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = when {
                  !cloudSync.isSignedIn -> AppLanguageHelper.getString("cloud_backup_sub", lang)
                  cloudSync.isSyncBusy -> AppLanguageHelper.getString("syncing_cloud", lang)
                  uiState.isDataSaverBlocked && cloudSync.hasPendingOfflineChanges ->
                    AppLanguageHelper.getString("cloud_status_queued_data_saver", lang)
                  uiState.isDataSaverBlocked ->
                    AppLanguageHelper.getString("cloud_status_paused_data_saver", lang)
                  cloudSync.hasPendingOfflineChanges -> AppLanguageHelper.getString("cloud_status_pending", lang)
                  else -> cloudSync.email ?: cloudSync.displayName ?: AppLanguageHelper.getString("cloud_status_synced", lang)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (cloudSync.isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          },
          badge = {
            if (cloudSync.isSignedIn) {
              val isQueuedOrPaused = cloudSync.hasPendingOfflineChanges || uiState.isDataSaverBlocked
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isQueuedOrPaused) {
                  MaterialTheme.colorScheme.tertiaryContainer
                } else {
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                }
              ) {
                Text(
                  text = when {
                    cloudSync.hasPendingOfflineChanges -> "Queued"
                    uiState.isDataSaverBlocked -> "Paused"
                    else -> "Synced"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (isQueuedOrPaused) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.primary
                  },
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          },
          selected = false,
          onClick = onOpenCloudSync,
          modifier = Modifier.testTag("drawer_item_cloud_sync")
        )
      }

      // 2. Refresh Prayers / Sync Now
      item(key = "drawer_refresh") {
        NavigationDrawerItem(
          icon = {
            if (uiState.isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refresh",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          },
          label = {
            Column {
              Text(
                text = AppLanguageHelper.getString("refresh_schedule", lang),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = if (uiState.isSyncing) {
                  AppLanguageHelper.getString("refreshing", lang)
                } else {
                  "${AppLanguageHelper.getString("last_synced", lang)}: ${uiState.lastSyncedFormatted}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          },
          selected = false,
          onClick = onRefreshSync,
          modifier = Modifier.testTag("drawer_item_refresh")
        )
      }

      // 3. Select City
      item(key = "drawer_city") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.LocationOn,
              contentDescription = "Select City",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("select_city", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenCitySelector,
          modifier = Modifier.testTag("drawer_item_city")
        )
      }

      // 4. GPS Auto-Detect Location
      item(key = "drawer_gps") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.MyLocation,
              contentDescription = "GPS Detect",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("detect_gps", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onDetectGps,
          modifier = Modifier.testTag("drawer_item_gps")
        )
      }

      // 5. Qibla Compass
      item(key = "drawer_qibla") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.Explore,
              contentDescription = "Qibla Compass",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("qibla_compass", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenQibla,
          modifier = Modifier.testTag("drawer_item_qibla")
        )
      }

      // Mosque Finder (Nearby Mosques, Offline Maps, Widget)
      item(key = "drawer_mosque_finder") {
        NavigationDrawerItem(
          icon = {
            Icon(
              painter = painterResource(id = R.drawable.ic_mosque),
              contentDescription = "Mosque Finder",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp)
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("mosque_finder", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenMosqueFinder,
          modifier = Modifier.testTag("drawer_item_mosque_finder")
        )
      }

      // Local Mosque Prayer Timings
      item(key = "drawer_local_prayer_timings") {
        NavigationDrawerItem(
          icon = {
            Icon(
              painter = painterResource(id = R.drawable.ic_mosque),
              contentDescription = "Local Prayer Timings",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp)
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("local_prayer_timings", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenLocalPrayers,
          modifier = Modifier.testTag("drawer_item_local_prayers")
        )
      }

      // 6. Hijri Calendar
      item(key = "drawer_hijri_calendar") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = "Hijri Calendar",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("hijri_calendar", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenHijriCalendar,
          modifier = Modifier.testTag("drawer_item_hijri_calendar")
        )
      }

      // 7. Important Special Prayers (কিছু গুরুত্বপূর্ণ সালাত)
      item(key = "drawer_important_prayers") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.MenuBook,
              contentDescription = "Important Prayers",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("important_prayers", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onOpenImportantPrayers,
          modifier = Modifier.testTag("drawer_item_important_prayers")
        )
      }

      // 7. Tasbeeh Counter
      item(key = "drawer_tasbeeh") {
        val tasbeehContext = LocalContext.current
        val currentCount = com.example.util.TasbeehPreferences.getCount(tasbeehContext)
        val currentDhikr = com.example.util.TasbeehPreferences.getCurrentDhikr(tasbeehContext)

        NavigationDrawerItem(
          icon = {
            Icon(
              painter = painterResource(id = R.drawable.ic_tasbeeh),
              contentDescription = "Tasbeeh",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp)
            )
          },
          label = {
            Column {
              Text(
                text = AppLanguageHelper.getString("tasbeeh_counter", lang),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "${currentDhikr.arabic} • $currentCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          },
          badge = {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ) {
              Text(
                text = "$currentCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
              )
            }
          },
          selected = false,
          onClick = onOpenTasbeeh,
          modifier = Modifier.testTag("drawer_item_tasbeeh")
        )
      }

      // 8. Settings (Opens comprehensive Settings dialog directly)
      item(key = "drawer_item_settings") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Settings",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("settings", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = {
            onCloseDrawer()
            onOpenSettings()
          },
          modifier = Modifier.testTag("drawer_item_settings")
        )
      }

      // 7. Check for Updates
      item(key = "drawer_updates") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.SystemUpdate,
              contentDescription = "Check Updates",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("check_updates", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onCheckUpdates,
          modifier = Modifier.testTag("drawer_item_updates")
        )
      }

      // 8. Report a Bug
      item(key = "drawer_report_bug") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.BugReport,
              contentDescription = "Report a bug",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Column {
              Text(
                text = AppLanguageHelper.getString("report_bug", lang),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = AppLanguageHelper.getString("report_bug_sub", lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          },
          selected = false,
          onClick = onReportBug,
          modifier = Modifier.testTag("drawer_item_report_bug")
        )
      }

      // 9. Test Prayer Notification
      item(key = "drawer_test_notif") {
        NavigationDrawerItem(
          icon = {
            Icon(
              imageVector = Icons.Default.Notifications,
              contentDescription = "Test Notification",
              tint = MaterialTheme.colorScheme.primary
            )
          },
          label = {
            Text(
              text = AppLanguageHelper.getString("test_notification", lang),
              style = MaterialTheme.typography.labelLarge
            )
          },
          selected = false,
          onClick = onTestNotification,
          modifier = Modifier.testTag("drawer_item_test_notif")
        )
      }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

    // Side Menu Footer
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = "The Quran Site",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = "v${BuildConfig.VERSION_NAME}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline
      )
    }
  }
}

/**
 * Modal dialog for selecting application language:
 * English, Bengali (বাংলা), or Arabic (العربية).
 * Updates both app UI and notification language dynamically.
 */
@Composable
fun LanguageSelectionDialog(
  currentLanguage: String,
  onLanguageSelected: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val languages = listOf(
    Triple("en", "English", "English"),
    Triple("bn", "বাংলা", "Bengali"),
    Triple("ar", "العربية", "Arabic")
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Default.Translate,
        contentDescription = "Language selection",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp)
      )
    },
    title = {
      Text(
        text = AppLanguageHelper.getString("select_language_title", currentLanguage),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = AppLanguageHelper.getString("language_note", currentLanguage),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 6.dp)
        )

        languages.forEach { (code, nativeName, englishName) ->
          val isSelected = currentLanguage == code
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onLanguageSelected(code)
                onDismiss()
              }
              .testTag("lang_option_$code")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(
                  text = nativeName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                         else MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = englishName,
                  style = MaterialTheme.typography.bodySmall,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                         else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              RadioButton(
                selected = isSelected,
                onClick = {
                  onLanguageSelected(code)
                  onDismiss()
                }
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_language_dialog_button")
      ) {
        Text(AppLanguageHelper.getString("close", currentLanguage))
      }
    }
  )
}

/**
 * Modal dialog for selecting app theme (System default, Light, Dark).
 */
@Composable
fun ThemeSelectionDialog(
  currentTheme: String,
  onThemeSelected: (String) -> Unit,
  onDismiss: () -> Unit,
  appLanguage: String
) {
  val themes = listOf(
    Triple("system", AppLanguageHelper.getString("system_theme", appLanguage), Icons.Default.Palette),
    Triple("light", AppLanguageHelper.getString("light_theme", appLanguage), Icons.Default.LightMode),
    Triple("dark", AppLanguageHelper.getString("dark_theme", appLanguage), Icons.Default.DarkMode)
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Default.Palette,
        contentDescription = "Theme selection",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp)
      )
    },
    title = {
      Text(
        text = AppLanguageHelper.getString("theme", appLanguage),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        themes.forEach { (key, name, icon) ->
          val isSelected = currentTheme == key
          val (originModifier, triggerThemeClick) = rememberThemeButtonOriginAndTrigger(
            themeMode = key,
            onThemeSelected = onThemeSelected,
            afterTrigger = onDismiss
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            modifier = Modifier
              .fillMaxWidth()
              .then(originModifier)
              .clickable { triggerThemeClick() }
              .testTag("theme_option_$key")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                         else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                         else MaterialTheme.colorScheme.onSurface
                )
              }
              RadioButton(
                selected = isSelected,
                onClick = { triggerThemeClick() }
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_theme_dialog_button")
      ) {
        Text(AppLanguageHelper.getString("close", appLanguage))
      }
    }
  )
}

/**
 * Animated date header displaying Gregorian and Hijri dates with smooth vertical transition.
 */
@Composable
private fun AnimatedDateHeader(
  appLanguage: String,
  hijriAdjustmentDays: Int = 2,
  onDateClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showHijri by remember { mutableStateOf(false) }
  val dayKeyFormatter = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US) }
  var currentDayKey by remember { mutableStateOf(dayKeyFormatter.format(Date())) }
  var todayDate by remember { mutableStateOf(Date()) }

  // Periodically flip between Gregorian and Hijri date every 4.5 seconds & catch local 12:00 AM rollover
  LaunchedEffect(Unit) {
    while (true) {
      kotlinx.coroutines.delay(4500)
      val now = Date()
      val newDayKey = dayKeyFormatter.format(now)
      if (newDayKey != currentDayKey) {
        currentDayKey = newDayKey
        todayDate = now
      }
      showHijri = !showHijri
    }
  }

  val gregorianFormatted = remember(appLanguage, currentDayKey) {
    HijriDateHelper.formatGregorianDate(todayDate, appLanguage)
  }
  val hijriFormatted = remember(appLanguage, currentDayKey, hijriAdjustmentDays) {
    val h = HijriDateHelper.getHijriDate(todayDate, hijriAdjustmentDays)
    HijriDateHelper.formatHijriDate(h, appLanguage)
  }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .clickable {
        showHijri = !showHijri
        onDateClick()
      }
      .padding(vertical = 1.dp)
      .testTag("top_date_header_switcher")
  ) {
    AnimatedContent(
      targetState = showHijri,
      transitionSpec = {
        if (targetState) {
          (slideInVertically { height -> height } + fadeIn(animationSpec = tween(450)))
            .togetherWith(slideOutVertically { height -> -height } + fadeOut(animationSpec = tween(450)))
        } else {
          (slideInVertically { height -> -height } + fadeIn(animationSpec = tween(450)))
            .togetherWith(slideOutVertically { height -> height } + fadeOut(animationSpec = tween(450)))
        }
      },
      label = "date_switcher"
    ) { isHijri ->
      Row(
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = if (isHijri) Icons.Default.DarkMode else Icons.Default.CalendarMonth,
          contentDescription = null,
          tint = if (isHijri) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (isHijri) hijriFormatted.removeSuffix(" AH") else gregorianFormatted,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          color = if (isHijri) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (isHijri) FontWeight.SemiBold else FontWeight.Normal,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}
