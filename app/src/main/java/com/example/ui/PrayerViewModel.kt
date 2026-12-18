package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.PrayerAlarmScheduler
import com.example.cloud.CloudFetchResult
import com.example.cloud.CloudPreferencesRepository
import com.example.cloud.CloudPushResult
import com.example.cloud.CloudSyncConflictData
import com.example.cloud.CloudSyncCoordinator
import com.example.cloud.CloudSyncSchema
import com.example.cloud.CloudSyncUiState
import com.example.cloud.GoogleAuthManager
import com.example.cloud.GoogleSignInOutcome
import com.example.worker.CloudSyncCompletionWorker
import com.google.firebase.firestore.ListenerRegistration
import com.example.data.local.PrayerEntity
import com.example.data.model.CityLocation
import com.example.data.model.ForbiddenTimeItem
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerType
import com.example.data.model.SolarTimes
import com.example.repository.PrayerRepository
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import com.example.util.AppLanguageHelper
import com.example.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class PrayerUiState(
  val prayers: List<PrayerItem> = emptyList(),
  val voluntaryPrayers: List<PrayerItem> = emptyList(),
  val solarTimes: SolarTimes = SolarTimes(),
  val forbiddenTimes: List<ForbiddenTimeItem> = emptyList(),
  val currentPrayer: PrayerItem? = null,
  val activeForbiddenTime: ForbiddenTimeItem? = null,
  val nextPrayer: PrayerItem? = null,
  val isCloseToNextPrayer: Boolean = false,
  val isPreviewCloseMode: Boolean = false,
  val countdownText: String = "--:--:--",
  val currentCity: CityLocation = CityLocation.DEFAULT_CITY,
  val syncSource: String = "Google & Aladhan Cloud API",
  val lastSyncedFormatted: String = "Today",
  val isSyncing: Boolean = false,
  val isDetectingLocation: Boolean = false,
  val testMessage: String? = null,
  val isBatteryOptimizedMode: Boolean = true,
  val isOnline: Boolean = true,
  val justUpdatedFromInternet: Boolean = false,
  val isRamadanSeason: Boolean = false,
  val previewRamadanMode: Boolean = false,
  val ramadanTiming: com.example.data.model.RamadanTiming? = null,
  val appUpdateInfo: AppUpdateInfo? = null,
  val isCheckingUpdate: Boolean = false,
  val showUpdateDialog: Boolean = false,
  val showTasbeehDialog: Boolean = false,
  val showQiblaDialog: Boolean = false,
  val showHijriDialog: Boolean = false,
  val showImportantPrayersDialog: Boolean = false,
  val showCustomSoundDialog: Boolean = false,
  val showLanguageDialog: Boolean = false,
  val showBugReportDialog: Boolean = false,
  val showFeatureTipsDialog: Boolean = false,
  val showMosqueFinderDialog: Boolean = false,
  val showLocalPrayerDialog: Boolean = false,
  val showCloudSyncDialog: Boolean = false,
  val appLanguage: String = "en",
  val appTheme: String = "system",
  val isDataSaverEnabled: Boolean = false,
  val isDataSaverBlocked: Boolean = false,
  val notificationPriority: String = "high",
  val hijriAdjustmentDays: Int = 2,
  val isHijriAutoAdjustment: Boolean = true,
  val showFirstLaunchSetup: Boolean = false,
  val showSupportPopup: Boolean = false,
  val showSettingsScreen: Boolean = false,
  val cloudSync: CloudSyncUiState = CloudSyncUiState()
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = PrayerRepository(application)
  private val cloudRepository = CloudPreferencesRepository(application)
  private val localMutationVersion = AtomicLong(0L)
  private var cloudSnapshotListener: ListenerRegistration? = null
  private var listeningCloudUid: String? = null
  private var activeCloudJob: Job? = null
  @Volatile
  private var isUiBackgrounded: Boolean = false
  @Volatile
  private var lastRemoteOverwriteCheckMillis: Long = 0L

  private val _uiState = MutableStateFlow(
    PrayerUiState(
      appLanguage = repository.getAppLanguage(),
      appTheme = repository.getAppTheme(),
      isDataSaverEnabled = repository.isDataSaverEnabled(),
      isDataSaverBlocked = com.example.util.DataSaverManager.isBlockedByDataSaver(application),
      notificationPriority = repository.getNotificationPriority(),
      isOnline = com.example.util.NetworkConnectivityMonitor.isOnlineNow(application),
      previewRamadanMode = repository.isPreviewRamadanMode(),
      showFirstLaunchSetup = !repository.hasCompletedFirstLaunchSetup()
    )
  )
  val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

  fun completeFirstLaunchSetup() {
    repository.setFirstLaunchSetupCompleted(true)
    _uiState.update { it.copy(showFirstLaunchSetup = false) }
  }

  fun dismissSupportPopupNotNow() {
    repository.snoozeSupportPopup()
    _uiState.update { it.copy(showSupportPopup = false) }
  }

  fun dismissSupportPopupNever() {
    repository.disableSupportPopupForever()
    _uiState.update { it.copy(showSupportPopup = false) }
  }

  fun supportPopupClicked() {
    repository.snoozeSupportPopup()
    _uiState.update { it.copy(showSupportPopup = false) }
  }

  fun openFirstLaunchSetup() {
    _uiState.update { it.copy(showFirstLaunchSetup = true) }
  }

  fun openTasbeeh() {
    _uiState.update { it.copy(showTasbeehDialog = true) }
  }

  fun closeTasbeeh() {
    _uiState.update { it.copy(showTasbeehDialog = false) }
  }

  fun openMosqueFinder() {
    _uiState.update { it.copy(showMosqueFinderDialog = true) }
  }

  fun closeMosqueFinder() {
    _uiState.update { it.copy(showMosqueFinderDialog = false) }
  }

  fun openSettings() {
    _uiState.update { it.copy(showSettingsScreen = true) }
  }

  fun closeSettings() {
    _uiState.update { it.copy(showSettingsScreen = false) }
  }

  fun openLocalPrayers() {
    _uiState.update { it.copy(showLocalPrayerDialog = true) }
  }

  fun closeLocalPrayers() {
    _uiState.update { it.copy(showLocalPrayerDialog = false) }
  }

  fun refreshLocalPrayers() {
    localCacheDirty = true
    currentEntity?.let { updatePrayerList(it) }
    markLocalPrefsModifiedAndSync()
  }

  fun openQibla() {
    _uiState.update { it.copy(showQiblaDialog = true) }
  }

  fun closeQibla() {
    _uiState.update { it.copy(showQiblaDialog = false) }
  }

  fun openHijri() {
    _uiState.update { it.copy(showHijriDialog = true) }
  }

  fun closeHijri() {
    _uiState.update { it.copy(showHijriDialog = false) }
  }

  fun openImportantPrayers() {
    _uiState.update { it.copy(showImportantPrayersDialog = true) }
  }

  fun closeImportantPrayers() {
    _uiState.update { it.copy(showImportantPrayersDialog = false) }
  }

  fun openCustomSound() {
    _uiState.update { it.copy(showCustomSoundDialog = true) }
  }

  fun closeCustomSound() {
    _uiState.update { it.copy(showCustomSoundDialog = false) }
  }

  fun openLanguage() {
    _uiState.update { it.copy(showLanguageDialog = true) }
  }

  fun closeLanguage() {
    _uiState.update { it.copy(showLanguageDialog = false) }
  }

  fun openBugReport() {
    _uiState.update { it.copy(showBugReportDialog = true) }
  }

  fun closeBugReport() {
    _uiState.update { it.copy(showBugReportDialog = false) }
  }

  fun openFeatureTips() {
    _uiState.update { it.copy(showFeatureTipsDialog = true) }
  }

  fun closeFeatureTips() {
    _uiState.update { it.copy(showFeatureTipsDialog = false) }
  }

  fun openCloudSync() {
    _uiState.update { it.copy(showCloudSyncDialog = true) }
  }

  fun closeCloudSync() {
    _uiState.update { it.copy(showCloudSyncDialog = false) }
  }

  fun triggerNextFeatureTipNotification() {
    val tip = com.example.util.FeatureNotificationHelper.sendNextFeatureTipNow(getApplication())
    val lang = _uiState.value.appLanguage
    val title = when (lang) {
      com.example.util.AppLanguageHelper.LANG_BN -> tip.titleBn
      com.example.util.AppLanguageHelper.LANG_AR -> tip.titleAr
      else -> tip.titleEn
    }
    _uiState.update {
      it.copy(testMessage = "Feature Tip pushed: $title")
    }
  }

  fun triggerFeatureTipByIndex(index: Int) {
    com.example.util.FeatureNotificationHelper.showFeatureNotification(getApplication(), index, forceShow = true)
    val tip = com.example.util.FeatureNotificationHelper.FEATURES[index % com.example.util.FeatureNotificationHelper.FEATURES.size]
    val lang = _uiState.value.appLanguage
    val title = when (lang) {
      com.example.util.AppLanguageHelper.LANG_BN -> tip.titleBn
      com.example.util.AppLanguageHelper.LANG_AR -> tip.titleAr
      else -> tip.titleEn
    }
    _uiState.update {
      it.copy(testMessage = "Pushed: $title")
    }
  }

  private val _countdownText = MutableStateFlow("--:--:--")
  val countdownText: StateFlow<String> = _countdownText.asStateFlow()

  private var currentEntity: PrayerEntity? = null
  private var syncJob: Job? = null
  private var signInJob: Job? = null

  private val todayDateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private var cachedEnabledPrayers: Set<String>? = null
  private var cachedEnabledForbidden: Set<String>? = null
  private var cachedLocalTimes: Map<String, String?> = emptyMap()
  private var cachedLocalEnabled: Map<String, Boolean> = emptyMap()
  private var localCacheDirty: Boolean = true
  private var cachedRamadanKey: String = ""
  private var cachedRamadanMinute: Long = -1L
  private var cachedIsRamadan: Boolean = false

  init {
    val savedCity = repository.getSelectedCity()
    val initialHijriAdj = com.example.util.HijriDateHelper.getAdjustment(application)
    val initialIsAuto = com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(application)
    val shouldSupport = if (_uiState.value.showFirstLaunchSetup) {
      false
    } else {
      repository.shouldShowSupportPopup()
    }
    if (shouldSupport) {
      repository.recordSupportPopupShown()
    }
    _uiState.update {
      it.copy(
        currentCity = savedCity,
        appLanguage = repository.getAppLanguage(),
        appTheme = repository.getAppTheme(),
        previewRamadanMode = repository.isPreviewRamadanMode(),
        hijriAdjustmentDays = initialHijriAdj,
        isHijriAutoAdjustment = initialIsAuto,
        showSupportPopup = shouldSupport
      )
    }

    // Automatically sync live moon sighting / solar-sweep adjustment for saved city
    viewModelScope.launch {
      val prevAdj = _uiState.value.hijriAdjustmentDays
      val syncedAdj = com.example.util.HijriDateHelper.syncAutoAdjustment(
        context = application,
        city = savedCity.name,
        country = savedCity.country,
        latitude = savedCity.latitude,
        longitude = savedCity.longitude,
        timeZoneId = savedCity.timeZoneId
      )
      _uiState.update {
        it.copy(
          hijriAdjustmentDays = syncedAdj,
          isHijriAutoAdjustment = com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(application)
        )
      }
      if (syncedAdj != prevAdj) {
        currentEntity?.let { updatePrayerList(it) }
        PrayerAlarmScheduler.scheduleUpcomingAlarms(application)
        com.example.widget.HijriDateWidgetProvider.updateAllWidgets(application)
      }
    }

    // Observe Room database for today's prayer times
    viewModelScope.launch {
      repository.getTodayPrayerTimes().collect { entity ->
        if (entity != null && isValidPrayerEntity(entity)) {
          currentEntity = entity
          updatePrayerList(entity)
        } else if (currentEntity == null && syncJob?.isActive != true) {
          syncToday(savedCity)
        }
      }
    }

    // Observe real-time network connectivity & Data Saver transitions
    viewModelScope.launch {
      com.example.util.NetworkConnectivityMonitor.isOnline.collect { online ->
        val blocked = com.example.util.DataSaverManager.isBlockedByDataSaver(getApplication())
        if (CloudSyncCoordinator.isAppInForeground) {
          cloudRepository.syncFirestoreNetworkWithDataSaver()
          if (blocked) {
            detachForegroundCloudListener()
          } else {
            GoogleAuthManager.getCurrentUser()?.let { attachForegroundCloudListener(it.uid) }
          }
        }
        _uiState.update { it.copy(isOnline = online, isDataSaverBlocked = blocked) }
      }
    }
    viewModelScope.launch {
      com.example.util.NetworkConnectivityMonitor.networkStateVersion.collect {
        val online = com.example.util.NetworkConnectivityMonitor.isOnlineNow(getApplication())
        val blocked = com.example.util.DataSaverManager.isBlockedByDataSaver(getApplication())
        if (CloudSyncCoordinator.isAppInForeground) {
          cloudRepository.syncFirestoreNetworkWithDataSaver()
        }
        _uiState.update { it.copy(isOnline = online, isDataSaverBlocked = blocked) }
      }
    }

    // Immediately update prayer timings and flush queued cloud sync when allowed internet returns (e.g. Wi-Fi)
    viewModelScope.launch {
      com.example.util.NetworkConnectivityMonitor.internetRestoredEvents.collect {
        if (!com.example.util.DataSaverManager.isBlockedByDataSaver(getApplication())) {
          if (CloudSyncCoordinator.isAppInForeground) {
            cloudRepository.syncFirestoreNetworkWithDataSaver()
          }
          val city = _uiState.value.currentCity
          syncToday(city = city, fromInternetRestored = true)
          if (CloudSyncCoordinator.isAppInForeground) {
            GoogleAuthManager.getCurrentUser()?.let { attachForegroundCloudListener(it.uid) }
            checkRemoteOverwriteAndSync(forceRemoteCheck = true)
          }
        }
      }
    }

    CloudSyncCoordinator.setAppInForeground(true)
    refreshCloudAuthState()
    loadCloudFilesOnAppOpen(forceRemoteCheck = true)
    viewModelScope.launch(Dispatchers.IO) {
      cloudRepository.warmUp(connectNetwork = !com.example.util.DataSaverManager.isBlockedByDataSaver(application))
      GoogleAuthManager.warmUp(getApplication())
    }

    // Start 1-second ticker for live countdown, solar transitions, forbidden times, and local midnight rollover
    viewModelScope.launch {
      val localDayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      var lastLocalDayKey = localDayFmt.format(Date())
      while (true) {
        val city = _uiState.value.currentCity
        val now = Date()
        val localDayKey = localDayFmt.format(now)
        if (localDayKey != lastLocalDayKey) {
          lastLocalDayKey = localDayKey
          viewModelScope.launch {
            val prevAdj = _uiState.value.hijriAdjustmentDays
            if (com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(application)) {
              val syncedAdj = com.example.util.HijriDateHelper.syncAutoAdjustment(
                context = application,
                city = city.name,
                country = city.country,
                force = true,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.timeZoneId
              )
              _uiState.update {
                it.copy(
                  hijriAdjustmentDays = syncedAdj,
                  isHijriAutoAdjustment = true
                )
              }
              if (syncedAdj != prevAdj) {
                currentEntity?.let { updatePrayerList(it) }
                PrayerAlarmScheduler.scheduleUpcomingAlarms(application)
              }
            } else {
              refreshHijriAdjustment()
            }
            com.example.widget.HijriDateWidgetProvider.updateAllWidgets(application)
          }
        }
        val cityTz = java.util.TimeZone.getTimeZone(city.timeZoneId)
        todayDateFormatter.timeZone = cityTz
        val todayStr = todayDateFormatter.format(now)
        val entity = currentEntity
        if (entity != null) {
          if (entity.date != todayStr && syncJob?.isActive != true) {
            syncToday(city)
          } else {
            updatePrayerList(entity)
          }
        }
        delay(1000)
      }
    }
  }

  fun onAppForeground() {
    val app = getApplication<Application>()
    val returningFromBackground = isUiBackgrounded
    isUiBackgrounded = false
    CloudSyncCoordinator.setAppInForeground(true)

    com.example.util.NetworkConnectivityMonitor.checkConnectivityNow(app)
    val onlineNow = com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
    val dataSaverBlocked = com.example.util.DataSaverManager.isBlockedByDataSaver(app)
    cloudRepository.syncFirestoreNetworkWithDataSaver()
    _uiState.update {
      it.copy(
        isOnline = onlineNow,
        isDataSaverBlocked = dataSaverBlocked
      )
    }
    val city = _uiState.value.currentCity
    viewModelScope.launch {
      val prevAdj = _uiState.value.hijriAdjustmentDays
      if (com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(app)) {
        val syncedAdj = com.example.util.HijriDateHelper.syncAutoAdjustment(
          context = app,
          city = city.name,
          country = city.country,
          latitude = city.latitude,
          longitude = city.longitude,
          timeZoneId = city.timeZoneId
        )
        _uiState.update {
          it.copy(
            hijriAdjustmentDays = syncedAdj,
            isHijriAutoAdjustment = true
          )
        }
        if (syncedAdj != prevAdj) {
          currentEntity?.let { updatePrayerList(it) }
          PrayerAlarmScheduler.scheduleUpcomingAlarms(app)
        }
      } else {
        refreshHijriAdjustment()
      }
      com.example.util.WidgetThemeHelper.updateAllAppWidgets(app)
    }
    AppUpdateManager.deliverPendingUpdateNotificationIfWindowOpen(app)
    refreshCloudAuthState()
    loadCloudFilesOnAppOpen(forceRemoteCheck = returningFromBackground)
  }

  fun onAppBackground() {
    isUiBackgrounded = true
    CloudSyncCoordinator.setAppInForeground(false)
    detachForegroundCloudListener()
    val syncActiveInUi = _uiState.value.cloudSync.isSyncBusy || activeCloudJob?.isActive == true
    CloudSyncCoordinator.scheduleBackgroundCompletionOnClose(
      context = getApplication(),
      syncActiveInUi = syncActiveInUi
    )
  }

  override fun onCleared() {
    super.onCleared()
    onAppBackground()
  }

  private fun refreshCloudAuthState() {
    val user = GoogleAuthManager.getCurrentUser()
    _uiState.update { state ->
      state.copy(
        cloudSync = state.cloudSync.copy(
          isSignedIn = user != null,
          uid = user?.uid,
          email = user?.email,
          displayName = user?.displayName,
          hasPendingOfflineChanges = cloudRepository.hasPendingCloudUpload(),
          lastCloudSyncMillis = cloudRepository.getLastCloudSyncMillis()
        )
      )
    }
  }

  fun notifyExternalPreferenceChanged() {
    markLocalPrefsModifiedAndSync()
  }

  private fun markLocalPrefsModifiedAndSync() {
    localMutationVersion.incrementAndGet()
    val isSignedIn = GoogleAuthManager.getCurrentUser() != null
    cloudRepository.markLocalPreferenceModified(isSignedIn = isSignedIn)
    if (isSignedIn) {
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            conflictData = null,
            hasPendingOfflineChanges = true
          )
        )
      }
      scheduleOrQueueCloudPush()
    }
  }

  private fun scheduleOrQueueCloudPush() {
    if (GoogleAuthManager.getCurrentUser() == null) return
    if (_uiState.value.cloudSync.conflictData != null) return
    flushPendingCloudUploadIfReady()
  }

  private fun loadCloudFilesOnAppOpen(forceRemoteCheck: Boolean) {
    val app = getApplication<Application>()
    val user = GoogleAuthManager.getCurrentUser() ?: run {
      detachForegroundCloudListener()
      return
    }
    if (signInJob?.isActive == true) return
    if (_uiState.value.cloudSync.conflictData != null) return

    viewModelScope.launch {
      // 1. Load cached cloud backup from Firestore's local disk cache instantaneously (<10ms)
      when (val cached = cloudRepository.fetchCachedCloudBackup(user.uid)) {
        is CloudFetchResult.Found -> {
          handleIncomingCloudSnapshot(cached.snapshot, fromCache = true)
        }
        else -> Unit
      }

      // 2. Attach foreground-only live snapshot listener if app is foregrounded & network permitted
      if (CloudSyncCoordinator.isAppInForeground && !com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
        attachForegroundCloudListener(user.uid)
      }

      // 3. Reconcile remote overwrites and flush any pending uploads
      checkRemoteOverwriteAndSync(forceRemoteCheck = forceRemoteCheck)
    }
  }

  private fun attachForegroundCloudListener(uid: String) {
    if (uid.isBlank()) return
    if (!CloudSyncCoordinator.isAppInForeground) return
    if (listeningCloudUid == uid && cloudSnapshotListener != null) return
    detachForegroundCloudListener()
    listeningCloudUid = uid
    cloudSnapshotListener = cloudRepository.observeCloudBackup(uid) { result ->
      when (result) {
        is CloudFetchResult.Found -> {
          viewModelScope.launch {
            handleIncomingCloudSnapshot(result.snapshot, fromCache = false)
          }
        }
        else -> Unit
      }
    }
  }

  private fun detachForegroundCloudListener() {
    cloudSnapshotListener?.remove()
    cloudSnapshotListener = null
    listeningCloudUid = null
  }

  private suspend fun handleIncomingCloudSnapshot(
    snapshot: com.example.cloud.CloudBackupSnapshot,
    fromCache: Boolean
  ) {
    if (signInJob?.isActive == true) return
    if (_uiState.value.cloudSync.conflictData != null) return
    CloudSyncCoordinator.syncMutex.withLock {
      if (_uiState.value.cloudSync.conflictData != null) return@withLock
      if (cloudRepository.shouldReplaceLocalWithRemoteOverwrite(snapshot)) {
        cloudRepository.clearPendingCloudUpload()
        applyCloudSnapshotAndRefresh(snapshot)
        CloudSyncCompletionWorker.cancel(getApplication())
        if (!fromCache) {
          _uiState.update { state ->
            state.copy(
              testMessage = AppLanguageHelper.getString("cloud_restored_msg", state.appLanguage)
            )
          }
        }
      } else if (!cloudRepository.hasPendingCloudSyncWork() &&
        snapshot.updatedAtMillis > _uiState.value.cloudSync.lastCloudSyncMillis
      ) {
        _uiState.update { state ->
          state.copy(
            cloudSync = state.cloudSync.copy(
              lastCloudSyncMillis = snapshot.updatedAtMillis
            )
          )
        }
      }
    }
  }

  /**
   * Runs when the user opens/resumes the app or regains connectivity:
   * 1. First checks Firestore whether another logged-in device explicitly overwrote the cloud
   *    backup (`overwriteEpoch` > local applied epoch from a different `deviceId`).
   * 2. If so, discards stale local pending edits and replaces everything locally from cloud.
   * 3. Otherwise, flushes any pending offline local changes upward.
   */
  private fun checkRemoteOverwriteAndSync(forceRemoteCheck: Boolean) {
    val app = getApplication<Application>()
    GoogleAuthManager.getCurrentUser() ?: return
    if (signInJob?.isActive == true) return
    if (_uiState.value.cloudSync.conflictData != null) return
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app) ||
      !com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
    ) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      if (cloudRepository.hasPendingCloudSyncWork()) {
        _uiState.update { state ->
          state.copy(
            cloudSync = state.cloudSync.copy(
              isSyncBusy = false,
              hasPendingOfflineChanges = true
            )
          )
        }
      }
      return
    }

    val now = System.currentTimeMillis()
    if (!forceRemoteCheck && (now - lastRemoteOverwriteCheckMillis) < 3_000L) {
      if (cloudRepository.hasPendingCloudSyncWork()) {
        flushPendingCloudUploadIfReady()
      }
      return
    }
    lastRemoteOverwriteCheckMillis = now

    activeCloudJob = CloudSyncCoordinator.backgroundScope.launch {
      CloudSyncCoordinator.syncMutex.withLock {
        val activeUser = GoogleAuthManager.getCurrentUser() ?: return@withLock
        if (_uiState.value.cloudSync.conflictData != null) return@withLock
        if (com.example.util.DataSaverManager.isBlockedByDataSaver(app) ||
          !com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
        ) {
          cloudRepository.syncFirestoreNetworkWithDataSaver()
          return@withLock
        }
        cloudRepository.syncFirestoreNetworkWithDataSaver()

        if (cloudRepository.hasPendingCloudRestore()) {
          when (val restoreResult = cloudRepository.fetchCloudBackup(activeUser.uid)) {
            is CloudFetchResult.Found -> {
              applyCloudSnapshotAndRefresh(restoreResult.snapshot)
              CloudSyncCompletionWorker.cancel(app)
              return@withLock
            }
            is CloudFetchResult.NotFound -> {
              cloudRepository.clearPendingCloudRestore()
            }
            is CloudFetchResult.Error -> {
              return@withLock
            }
          }
        }

        when (val fetchResult = cloudRepository.fetchCloudBackup(activeUser.uid)) {
          is CloudFetchResult.Found -> {
            val snapshot = fetchResult.snapshot
            if (cloudRepository.shouldReplaceLocalWithRemoteOverwrite(snapshot)) {
              cloudRepository.clearPendingCloudUpload()
              applyCloudSnapshotAndRefresh(snapshot)
              CloudSyncCompletionWorker.cancel(app)
              _uiState.update { state ->
                state.copy(
                  testMessage = AppLanguageHelper.getString("cloud_restored_msg", state.appLanguage)
                )
              }
              return@withLock
            } else if (!cloudRepository.hasPendingCloudSyncWork() &&
              snapshot.updatedAtMillis > _uiState.value.cloudSync.lastCloudSyncMillis
            ) {
              _uiState.update { state ->
                state.copy(
                  cloudSync = state.cloudSync.copy(
                    lastCloudSyncMillis = snapshot.updatedAtMillis
                  )
                )
              }
            }
          }
          is CloudFetchResult.NotFound -> {
            // Nothing in cloud yet; proceed to flush if pending edits exist
          }
          is CloudFetchResult.Error -> {
            // Avoid overwriting cloud if fetch failed (e.g. transient offline/network blip)
            return@withLock
          }
        }

        flushPendingCloudUploadLocked()
      }
      if (!cloudRepository.hasPendingCloudSyncWork()) {
        CloudSyncCompletionWorker.cancel(app)
      }
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(app)
    }
  }

  fun flushPendingCloudUploadIfReady() {
    val app = getApplication<Application>()
    GoogleAuthManager.getCurrentUser() ?: return
    if (!cloudRepository.hasPendingCloudUpload()) return
    if (_uiState.value.cloudSync.conflictData != null) return
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app) ||
      !com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
    ) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            isSyncBusy = false,
            hasPendingOfflineChanges = true
          )
        )
      }
      return
    }

    activeCloudJob = CloudSyncCoordinator.backgroundScope.launch {
      CloudSyncCoordinator.syncMutex.withLock {
        flushPendingCloudUploadLocked()
      }
      if (!cloudRepository.hasPendingCloudSyncWork()) {
        CloudSyncCompletionWorker.cancel(app)
      }
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(app)
    }
  }

  private suspend fun flushPendingCloudUploadLocked() {
    val app = getApplication<Application>()
    while (cloudRepository.hasPendingCloudUpload() &&
      _uiState.value.cloudSync.conflictData == null &&
      !com.example.util.DataSaverManager.isBlockedByDataSaver(app) &&
      com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
    ) {
      val activeUser = GoogleAuthManager.getCurrentUser() ?: break
      val versionBeforePush = localMutationVersion.get()
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            isSyncBusy = true,
            errorMessage = null
          )
        )
      }
      when (
        val result = cloudRepository.pushLocalPreferences(
          uid = activeUser.uid,
          email = activeUser.email,
          displayName = activeUser.displayName,
          bumpOverwriteEpoch = cloudRepository.getPendingUploadBumpOverwriteEpoch(),
          minBaseEpoch = cloudRepository.getPendingUploadMinBaseEpoch()
        )
      ) {
        is CloudPushResult.Success -> {
          if (localMutationVersion.get() != versionBeforePush) {
            cloudRepository.markLocalPreferenceModified(isSignedIn = true)
          } else {
            CloudSyncCompletionWorker.cancel(app)
          }
          val stillPending = cloudRepository.hasPendingCloudUpload()
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSignedIn = true,
                uid = activeUser.uid,
                email = activeUser.email,
                displayName = activeUser.displayName,
                isSyncBusy = false,
                hasPendingOfflineChanges = stillPending,
                lastCloudSyncMillis = result.syncedAtMillis,
                errorMessage = null
              )
            )
          }
        }
        is CloudPushResult.Error -> {
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                hasPendingOfflineChanges = cloudRepository.hasPendingCloudUpload(),
                errorMessage = result.message
              )
            )
          }
          break
        }
      }
    }
  }

  fun cancelGoogleSignIn() {
    signInJob?.cancel()
    signInJob = null
    _uiState.update { state ->
      state.copy(
        cloudSync = state.cloudSync.copy(
          isAuthBusy = false,
          authStageMessage = null
        )
      )
    }
  }

  fun signInWithGoogle(activity: Activity, fromSetup: Boolean = false) {
    val app = getApplication<Application>()
    val lang = _uiState.value.appLanguage
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            isAuthBusy = false,
            authStageMessage = null,
            errorMessage = AppLanguageHelper.getString("data_saver_cloud_sync_queued", lang)
          )
        )
      }
      return
    }
    if (!com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)) {
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            isAuthBusy = false,
            authStageMessage = null,
            errorMessage = AppLanguageHelper.getString("cloud_requires_internet", lang)
          )
        )
      }
      return
    }

    if (signInJob?.isActive == true) {
      return
    }

    signInJob = viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            isAuthBusy = true,
            authStageMessage = AppLanguageHelper.getString("auth_stage_google_sheet", state.appLanguage),
            errorMessage = null
          )
        )
      }

      try {
        val outcome = GoogleAuthManager.signInWithGoogle(
          activity = activity,
          onAccountPicked = { pickedName, pickedEmail ->
            val label = pickedName?.takeIf { it.isNotBlank() } ?: pickedEmail?.takeIf { it.isNotBlank() }
            val connectingText = if (label != null) {
              "${AppLanguageHelper.getString("auth_stage_connecting", _uiState.value.appLanguage)} ($label)"
            } else {
              AppLanguageHelper.getString("auth_stage_connecting", _uiState.value.appLanguage)
            }
            _uiState.update { state ->
              state.copy(
                cloudSync = state.cloudSync.copy(
                  authStageMessage = connectingText
                )
              )
            }
          }
        )

        when (outcome) {
          is GoogleSignInOutcome.Cancelled -> {
            _uiState.update { state ->
              state.copy(
                cloudSync = state.cloudSync.copy(
                  isAuthBusy = false,
                  authStageMessage = null
                )
              )
            }
          }
          is GoogleSignInOutcome.Error -> {
            _uiState.update { state ->
              state.copy(
                testMessage = outcome.message,
                cloudSync = state.cloudSync.copy(
                  isAuthBusy = false,
                  authStageMessage = null,
                  errorMessage = outcome.message
                )
              )
            }
          }
          is GoogleSignInOutcome.Success -> {
            val user = outcome.user
            val signedInInSetup = fromSetup || _uiState.value.showFirstLaunchSetup
            cloudRepository.clearPendingCloudUpload()
            _uiState.update { state ->
              state.copy(
                cloudSync = state.cloudSync.copy(
                  isSignedIn = true,
                  uid = user.uid,
                  email = user.email,
                  displayName = user.displayName,
                  isAuthBusy = false,
                  authStageMessage = null,
                  isSyncBusy = true,
                  hasPendingOfflineChanges = false,
                  errorMessage = null
                )
              )
            }

            // Complete the single sign-in cloud check/sync even if user closed the dialog or navigated
            withContext(NonCancellable) {
              when (val fetchResult = cloudRepository.fetchCloudBackup(user.uid)) {
                is CloudFetchResult.Found -> {
                  val snapshot = fetchResult.snapshot
                  if (signedInInSetup) {
                    // Signed in from setup screen: automatically download everything from cloud
                    applyCloudSnapshotAndRefresh(snapshot)
                    attachForegroundCloudListener(user.uid)
                    _uiState.update { state ->
                      state.copy(
                        testMessage = AppLanguageHelper.getString("cloud_restored_msg", state.appLanguage)
                      )
                    }
                  } else {
                    // Signed in after setup: do not automatically download at first, ask whether to download or upload
                    val localSummary = cloudRepository.buildCurrentLocalSummary()
                    val cloudSummary = CloudSyncSchema.buildSummary(
                      enabledPrayers = snapshot.enabledPrayers,
                      enabledForbiddenTimes = snapshot.enabledForbiddenTimes,
                      localTimings = snapshot.localTimings,
                      localEnabled = snapshot.localEnabled,
                      updatedAtMillis = snapshot.updatedAtMillis,
                      tasbeeh = snapshot.tasbeeh,
                      deviceName = snapshot.lastDeviceName
                    )
                    _uiState.update { state ->
                      state.copy(
                        testMessage = AppLanguageHelper.getString("cloud_signed_in_msg", state.appLanguage),
                        cloudSync = state.cloudSync.copy(
                          isSyncBusy = false,
                          hasPendingOfflineChanges = false,
                          conflictData = CloudSyncConflictData(
                            uid = user.uid,
                            email = user.email ?: "",
                            displayName = user.displayName ?: "",
                            localSummary = localSummary,
                            cloudSummary = cloudSummary,
                            cloudSnapshot = snapshot
                          )
                        )
                      )
                    }
                  }
                }
                is CloudFetchResult.NotFound -> {
                  // No cloud backup exists yet: do nothing on initial sign-in.
                  // When the user changes any toggle or timing afterward, it will immediately upload.
                  _uiState.update { state ->
                    state.copy(
                      testMessage = AppLanguageHelper.getString("cloud_signed_in_msg", state.appLanguage),
                      cloudSync = state.cloudSync.copy(
                        isSyncBusy = false,
                        hasPendingOfflineChanges = false,
                        errorMessage = null
                      )
                    )
                  }
                }
                is CloudFetchResult.Error -> {
                  _uiState.update { state ->
                    state.copy(
                      testMessage = fetchResult.message,
                      cloudSync = state.cloudSync.copy(
                        isSyncBusy = false,
                        errorMessage = fetchResult.message
                      )
                    )
                  }
                }
              }
            }
          }
        }
      } finally {
        signInJob = null
        _uiState.update { state ->
          if (state.cloudSync.isAuthBusy || state.cloudSync.authStageMessage != null) {
            state.copy(
              cloudSync = state.cloudSync.copy(
                isAuthBusy = false,
                authStageMessage = null
              )
            )
          } else {
            state
          }
        }
      }
    }
  }

  fun resolveCloudConflictUseCloud() {
    val conflict = _uiState.value.cloudSync.conflictData ?: return
    applyCloudSnapshotAndRefresh(conflict.cloudSnapshot)
    _uiState.update { state ->
      state.copy(
        testMessage = AppLanguageHelper.getString("cloud_restored_msg", state.appLanguage),
        cloudSync = state.cloudSync.copy(conflictData = null, errorMessage = null)
      )
    }
  }

  fun resolveCloudConflictUseLocal() {
    val app = getApplication<Application>()
    val user = GoogleAuthManager.getCurrentUser()
    val conflict = _uiState.value.cloudSync.conflictData ?: return
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      cloudRepository.markLocalPreferenceModified(isSignedIn = true)
      val msg = AppLanguageHelper.getString("data_saver_cloud_sync_queued", _uiState.value.appLanguage)
      _uiState.update { state ->
        state.copy(
          testMessage = msg,
          cloudSync = state.cloudSync.copy(
            isSyncBusy = false,
            hasPendingOfflineChanges = true,
            errorMessage = msg
          )
        )
      }
      return
    }
    if (!com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)) {
      cloudRepository.markLocalPreferenceModified(isSignedIn = true)
      val msg = AppLanguageHelper.getString("cloud_requires_internet", _uiState.value.appLanguage)
      _uiState.update { state ->
        state.copy(
          testMessage = msg,
          cloudSync = state.cloudSync.copy(
            isSyncBusy = false,
            hasPendingOfflineChanges = true,
            errorMessage = msg
          )
        )
      }
      return
    }

    val uid = user?.uid ?: conflict.uid
    val email = user?.email ?: conflict.email
    val displayName = user?.displayName ?: conflict.displayName

    _uiState.update { state ->
      state.copy(
        cloudSync = state.cloudSync.copy(
          conflictData = null,
          isSyncBusy = true,
          errorMessage = null
        )
      )
    }

    cloudRepository.markPendingCloudUpload(
      bumpOverwriteEpoch = true,
      minBaseEpoch = conflict.cloudSnapshot.overwriteEpoch,
      uid = uid
    )
    attachForegroundCloudListener(uid)
    activeCloudJob = CloudSyncCoordinator.backgroundScope.launch {
      val result = CloudSyncCoordinator.syncMutex.withLock {
        cloudRepository.pushLocalPreferences(
          uid = uid,
          email = email,
          displayName = displayName,
          bumpOverwriteEpoch = true,
          minBaseEpoch = conflict.cloudSnapshot.overwriteEpoch
        )
      }
      when (result) {
        is CloudPushResult.Success -> {
          if (!cloudRepository.hasPendingCloudSyncWork()) {
            CloudSyncCompletionWorker.cancel(app)
          }
          _uiState.update { state ->
            state.copy(
              testMessage = AppLanguageHelper.getString("cloud_uploaded_msg", state.appLanguage),
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                hasPendingOfflineChanges = false,
                lastCloudSyncMillis = result.syncedAtMillis,
                errorMessage = null
              )
            )
          }
        }
        is CloudPushResult.Error -> {
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                hasPendingOfflineChanges = cloudRepository.hasPendingCloudUpload(),
                errorMessage = result.message
              )
            )
          }
        }
      }
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(app)
    }
  }

  fun dismissCloudConflict() {
    _uiState.update { state ->
      state.copy(cloudSync = state.cloudSync.copy(conflictData = null))
    }
  }

  fun uploadCloudBackupNow() {
    val app = getApplication<Application>()
    val user = GoogleAuthManager.getCurrentUser() ?: return
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      cloudRepository.markPendingCloudUpload(uid = user.uid)
      val msg = AppLanguageHelper.getString("data_saver_cloud_sync_queued", _uiState.value.appLanguage)
      _uiState.update { state ->
        state.copy(
          testMessage = msg,
          cloudSync = state.cloudSync.copy(
            isSyncBusy = false,
            hasPendingOfflineChanges = true,
            errorMessage = msg
          )
        )
      }
      return
    }
    if (!com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)) {
      cloudRepository.markPendingCloudUpload(uid = user.uid)
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            hasPendingOfflineChanges = true,
            errorMessage = AppLanguageHelper.getString("cloud_requires_internet", state.appLanguage)
          )
        )
      }
      return
    }
    cloudRepository.markPendingCloudUpload(uid = user.uid)
    activeCloudJob = CloudSyncCoordinator.backgroundScope.launch {
      _uiState.update { state ->
        state.copy(cloudSync = state.cloudSync.copy(isSyncBusy = true, errorMessage = null))
      }
      val result = CloudSyncCoordinator.syncMutex.withLock {
        cloudRepository.pushLocalPreferences(
          uid = user.uid,
          email = user.email,
          displayName = user.displayName,
          bumpOverwriteEpoch = cloudRepository.getPendingUploadBumpOverwriteEpoch(),
          minBaseEpoch = cloudRepository.getPendingUploadMinBaseEpoch()
        )
      }
      when (result) {
        is CloudPushResult.Success -> {
          if (!cloudRepository.hasPendingCloudSyncWork()) {
            CloudSyncCompletionWorker.cancel(app)
          }
          _uiState.update { state ->
            state.copy(
              testMessage = AppLanguageHelper.getString("cloud_uploaded_msg", state.appLanguage),
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                hasPendingOfflineChanges = false,
                lastCloudSyncMillis = result.syncedAtMillis,
                errorMessage = null
              )
            )
          }
        }
        is CloudPushResult.Error -> {
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                hasPendingOfflineChanges = cloudRepository.hasPendingCloudUpload(),
                errorMessage = result.message
              )
            )
          }
        }
      }
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(app)
    }
  }

  fun restoreCloudBackupNow() {
    val app = getApplication<Application>()
    val user = GoogleAuthManager.getCurrentUser() ?: return
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
      cloudRepository.syncFirestoreNetworkWithDataSaver()
      val msg = AppLanguageHelper.getString("data_saver_cloud_restore_blocked", _uiState.value.appLanguage)
      _uiState.update { state ->
        state.copy(
          testMessage = msg,
          cloudSync = state.cloudSync.copy(
            isSyncBusy = false,
            errorMessage = msg
          )
        )
      }
      return
    }
    if (!com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)) {
      _uiState.update { state ->
        state.copy(
          cloudSync = state.cloudSync.copy(
            errorMessage = AppLanguageHelper.getString("cloud_requires_internet", state.appLanguage)
          )
        )
      }
      return
    }
    cloudRepository.markPendingCloudRestore(uid = user.uid)
    activeCloudJob = CloudSyncCoordinator.backgroundScope.launch {
      _uiState.update { state ->
        state.copy(cloudSync = state.cloudSync.copy(isSyncBusy = true, errorMessage = null))
      }
      val fetchResult = CloudSyncCoordinator.syncMutex.withLock {
        cloudRepository.fetchCloudBackup(user.uid).also { res ->
          if (res is CloudFetchResult.Found) {
            applyCloudSnapshotAndRefresh(res.snapshot)
            CloudSyncCompletionWorker.cancel(app)
          } else if (res is CloudFetchResult.NotFound) {
            cloudRepository.clearPendingCloudRestore()
            CloudSyncCompletionWorker.cancel(app)
          }
        }
      }
      when (fetchResult) {
        is CloudFetchResult.Found -> {
          _uiState.update { state ->
            state.copy(
              testMessage = AppLanguageHelper.getString("cloud_restored_msg", state.appLanguage)
            )
          }
        }
        is CloudFetchResult.NotFound -> {
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                errorMessage = "No backup found in the cloud for this account yet."
              )
            )
          }
        }
        is CloudFetchResult.Error -> {
          _uiState.update { state ->
            state.copy(
              cloudSync = state.cloudSync.copy(
                isSyncBusy = false,
                errorMessage = fetchResult.message
              )
            )
          }
        }
      }
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(app)
    }
  }

  fun signOutCloud() {
    viewModelScope.launch {
      detachForegroundCloudListener()
      CloudSyncCompletionWorker.cancel(getApplication())
      _uiState.update { state ->
        state.copy(cloudSync = state.cloudSync.copy(isAuthBusy = true, errorMessage = null))
      }
      GoogleAuthManager.signOut(getApplication())
      cloudRepository.clearSessionSyncTracking()
      CloudSyncCoordinator.putFirestoreToSleepIfBackgrounded(getApplication())
      _uiState.update { state ->
        state.copy(cloudSync = CloudSyncUiState())
      }
    }
  }

  fun clearCloudSyncError() {
    _uiState.update { state ->
      state.copy(cloudSync = state.cloudSync.copy(errorMessage = null))
    }
  }

  private fun applyCloudSnapshotAndRefresh(snapshot: com.example.cloud.CloudBackupSnapshot) {
    val syncedAt = cloudRepository.applyCloudBackupLocally(snapshot)
    cachedEnabledPrayers = null
    cachedEnabledForbidden = null
    localCacheDirty = true
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        context = getApplication(),
        prayerEntity = entity,
        enabledPrayers = getEnabledPrayersCached(),
        enabledForbidden = getEnabledForbiddenCached()
      )
      updatePrayerList(entity)
    }
    viewModelScope.launch {
      PrayerAlarmScheduler.scheduleLocalPrayerAlarms(getApplication())
      PrayerAlarmScheduler.scheduleUpcomingAlarms(getApplication(), explicitEntity = currentEntity)
    }
    _uiState.update { state ->
      state.copy(
        cloudSync = state.cloudSync.copy(
          isSignedIn = true,
          uid = snapshot.uid,
          email = snapshot.email.ifBlank { state.cloudSync.email },
          displayName = snapshot.displayName.ifBlank { state.cloudSync.displayName },
          isSyncBusy = false,
          hasPendingOfflineChanges = false,
          lastCloudSyncMillis = syncedAt,
          conflictData = null,
          errorMessage = null
        )
      )
    }
  }

  fun checkForAppUpdates(silent: Boolean = false) {
    val app = getApplication<Application>()
    if (com.example.util.DataSaverManager.isBlockedByDataSaver(app)) {
      _uiState.update { state ->
        state.copy(
          isCheckingUpdate = false,
          testMessage = if (!silent) {
            AppLanguageHelper.getString("data_saver_update_blocked", state.appLanguage)
          } else {
            state.testMessage
          }
        )
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isCheckingUpdate = true) }
      try {
        val updateInfo = AppUpdateManager.checkForUpdates(getApplication())
        _uiState.update {
          it.copy(
            appUpdateInfo = updateInfo,
            showUpdateDialog = updateInfo.hasUpdate
          )
        }
        if (updateInfo.hasUpdate) {
          AppUpdateManager.cacheUpdateInfo(getApplication(), updateInfo)
          AppUpdateManager.clearPendingUpdateNotification(getApplication())
        } else if (!silent) {
          val feedbackText = if (updateInfo.errorMessage != null) {
            updateInfo.errorMessage
          } else {
            "You have the latest version (v${updateInfo.currentVersionName})"
          }
          _uiState.update {
            it.copy(testMessage = feedbackText)
          }
        }
      } catch (e: Exception) {
        if (!silent) {
          _uiState.update {
            it.copy(testMessage = "Update check failed: ${e.message}")
          }
        }
      } finally {
        _uiState.update { it.copy(isCheckingUpdate = false) }
      }
    }
  }

  fun openUpdateDialogFromNotification() {
    val cached = AppUpdateManager.getCachedOrPendingUpdateInfo(getApplication())
    if (cached != null && cached.hasUpdate) {
      _uiState.update {
        it.copy(
          appUpdateInfo = cached,
          showUpdateDialog = true
        )
      }
    } else if (_uiState.value.appUpdateInfo?.hasUpdate == true) {
      _uiState.update { it.copy(showUpdateDialog = true) }
    } else {
      checkForAppUpdates(silent = false)
    }
  }

  fun dismissUpdateDialog() {
    _uiState.update { it.copy(showUpdateDialog = false) }
  }

  fun openUpdateDialog() {
    _uiState.update { it.copy(showUpdateDialog = true) }
  }

  fun setLanguage(lang: String) {
    repository.setAppLanguage(lang)
    com.example.util.AppLanguageHelper.setLanguage(getApplication(), lang)
    _uiState.update { it.copy(appLanguage = lang) }
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        getApplication(),
        entity,
        repository.getEnabledPrayers(),
        repository.getEnabledForbiddenTimes()
      )
      updatePrayerList(entity)
    }
  }

  fun setTheme(theme: String) {
    repository.setAppTheme(theme)
    _uiState.update { it.copy(appTheme = theme) }
    com.example.util.WidgetThemeHelper.updateAllAppWidgets(getApplication())
  }

  fun setDataSaverEnabled(enabled: Boolean) {
    val app = getApplication<Application>()
    repository.setDataSaverEnabled(enabled)
    cloudRepository.syncFirestoreNetworkWithDataSaver()
    com.example.util.NetworkConnectivityMonitor.checkConnectivityNow(app)
    val onlineNow = com.example.util.NetworkConnectivityMonitor.isOnlineNow(app)
    val blockedNow = com.example.util.DataSaverManager.isBlockedByDataSaver(app)
    _uiState.update { state ->
      state.copy(
        isDataSaverEnabled = enabled,
        isDataSaverBlocked = blockedNow,
        isOnline = onlineNow,
        cloudSync = if (blockedNow) {
          state.cloudSync.copy(
            isSyncBusy = false,
            hasPendingOfflineChanges = cloudRepository.hasPendingCloudUpload()
          )
        } else {
          state.cloudSync.copy(errorMessage = null)
        }
      )
    }
    if (onlineNow && !blockedNow) {
      checkRemoteOverwriteAndSync(forceRemoteCheck = true)
    }
  }

  fun setNotificationPriority(priority: String) {
    repository.setNotificationPriority(priority)
    _uiState.update { it.copy(notificationPriority = priority) }
  }

  fun refreshNotificationPriority() {
    val saved = repository.getNotificationPriority()
    if (_uiState.value.notificationPriority != saved) {
      _uiState.update { it.copy(notificationPriority = saved) }
    }
  }

  fun triggerTestNotification(prayerName: String = "Maghrib") {
    repository.triggerImmediateTestNotification(prayerName)
    val msg = com.example.util.AppLanguageHelper.getString("test_notification_sent", _uiState.value.appLanguage)
    _uiState.update { it.copy(testMessage = msg) }
  }

  fun syncToday(
    city: CityLocation = _uiState.value.currentCity,
    fromInternetRestored: Boolean = false
  ) {
    val canonicalCity = com.example.data.model.PresetCities.canonicalize(city)
    if (syncJob?.isActive == true && !fromInternetRestored && canonicalCity == _uiState.value.currentCity) {
      return
    }
    syncJob = viewModelScope.launch {
      _uiState.update { it.copy(isSyncing = true, currentCity = canonicalCity) }
      try {
        val isOnlineNow = com.example.util.NetworkConnectivityMonitor.isOnlineNow(getApplication())
        _uiState.update { it.copy(isOnline = isOnlineNow) }
        val result = repository.syncPrayerTimes(canonicalCity)
        currentEntity = result
        updatePrayerList(result)
        refreshHijriAdjustment()

        // Only show "Internet connected / updated from cloud" banner if:
        // 1. Device is ACTUALLY online right now (verified via NetworkConnectivityMonitor with validated capability)
        // 2. AND this sync was triggered by an internet restoration event (fromInternetRestored)
        // 3. AND the timings were actually fetched live from Cloud API in this sync!
        val actuallyFetchedFromCloud = result.syncSource.contains("Cloud API") && isOnlineNow
        if (fromInternetRestored && actuallyFetchedFromCloud) {
          val bannerMsg = com.example.util.AppLanguageHelper.getString("internet_restored_updated", _uiState.value.appLanguage)
          _uiState.update {
            it.copy(
              testMessage = bannerMsg,
              justUpdatedFromInternet = true
            )
          }
          viewModelScope.launch {
            delay(4500)
            _uiState.update { it.copy(justUpdatedFromInternet = false) }
          }
        } else {
          // If not live cloud sync, ensure justUpdatedFromInternet remains false
          _uiState.update { it.copy(justUpdatedFromInternet = false) }
        }
      } catch (_: Exception) {
        // Fallback handled internally
        com.example.util.NetworkConnectivityMonitor.notifyOffline()
        _uiState.update {
          it.copy(
            isOnline = false,
            justUpdatedFromInternet = false
          )
        }
      } finally {
        _uiState.update { it.copy(isSyncing = false) }
      }
    }
  }

  fun detectCurrentLocation() {
    viewModelScope.launch {
      _uiState.update { it.copy(isDetectingLocation = true) }
      try {
        val rawDetected = LocationHelper.getCurrentCityLocation(getApplication())
        val detected = rawDetected?.let { com.example.data.model.PresetCities.canonicalize(it) }
        if (detected != null) {
          _uiState.update {
            it.copy(
              testMessage = "Location detected: ${detected.name}, ${detected.country}"
            )
          }
          syncToday(detected)
        } else {
          _uiState.update {
            it.copy(testMessage = "Unable to get current GPS location. Ensure location is enabled.")
          }
        }
      } catch (e: Exception) {
        _uiState.update {
          it.copy(testMessage = "Location detection failed: ${e.message}")
        }
      } finally {
        _uiState.update { it.copy(isDetectingLocation = false) }
      }
    }
  }

  fun selectCity(city: CityLocation) {
    val canonicalCity = com.example.data.model.PresetCities.canonicalize(city)
    syncToday(canonicalCity)
    viewModelScope.launch {
      val prevAdj = _uiState.value.hijriAdjustmentDays
      val syncedAdj = com.example.util.HijriDateHelper.syncAutoAdjustment(
        context = getApplication(),
        city = canonicalCity.name,
        country = canonicalCity.country,
        force = true,
        latitude = canonicalCity.latitude,
        longitude = canonicalCity.longitude,
        timeZoneId = canonicalCity.timeZoneId
      )
      _uiState.update {
        it.copy(
          hijriAdjustmentDays = syncedAdj,
          isHijriAutoAdjustment = com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(getApplication())
        )
      }
      if (syncedAdj != prevAdj) {
        currentEntity?.let { updatePrayerList(it) }
        PrayerAlarmScheduler.scheduleUpcomingAlarms(getApplication())
        com.example.widget.HijriDateWidgetProvider.updateAllWidgets(getApplication())
      }
    }
  }

  fun refreshHijriAdjustment() {
    val context = getApplication<Application>()
    val prevAdj = _uiState.value.hijriAdjustmentDays
    val newAdj = com.example.util.HijriDateHelper.getAdjustment(context)
    val newAuto = com.example.util.HijriDateHelper.isAutoAdjustmentEnabled(context)
    _uiState.update {
      it.copy(
        hijriAdjustmentDays = newAdj,
        isHijriAutoAdjustment = newAuto
      )
    }
    if (newAdj != prevAdj) {
      currentEntity?.let { updatePrayerList(it) }
      viewModelScope.launch {
        PrayerAlarmScheduler.scheduleUpcomingAlarms(context)
      }
      com.example.widget.HijriDateWidgetProvider.updateAllWidgets(context)
    }
  }

  fun hasRequestedInitialPermissions(): Boolean {
    return repository.hasRequestedInitialPermissions()
  }

  fun setInitialPermissionsRequested(requested: Boolean) {
    repository.setInitialPermissionsRequested(requested)
  }

  fun rescheduleAlarms() {
    viewModelScope.launch {
      PrayerAlarmScheduler.scheduleUpcomingAlarms(
        context = getApplication(),
        explicitEntity = currentEntity
      )
    }
  }

  fun togglePrayerNotification(prayerName: String, enabled: Boolean) {
    repository.setPrayerNotificationEnabled(prayerName, enabled)
    cachedEnabledPrayers = null
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        context = getApplication(),
        prayerEntity = entity,
        enabledPrayers = getEnabledPrayersCached(),
        enabledForbidden = getEnabledForbiddenCached()
      )
      updatePrayerList(entity)
    }
    markLocalPrefsModifiedAndSync()
  }

  fun toggleForbiddenNotification(forbiddenName: String, enabled: Boolean) {
    repository.setForbiddenTimeNotificationEnabled(forbiddenName, enabled)
    cachedEnabledForbidden = null
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        context = getApplication(),
        prayerEntity = entity,
        enabledPrayers = getEnabledPrayersCached(),
        enabledForbidden = getEnabledForbiddenCached()
      )
      updatePrayerList(entity)
    }
    markLocalPrefsModifiedAndSync()
  }

  private fun getEnabledPrayersCached(): Set<String> {
    return cachedEnabledPrayers ?: repository.getEnabledPrayers().also { cachedEnabledPrayers = it }
  }

  private fun getEnabledForbiddenCached(): Set<String> {
    return cachedEnabledForbidden ?: repository.getEnabledForbiddenTimes().also { cachedEnabledForbidden = it }
  }

  private fun ensureLocalPrayerCache() {
    if (!localCacheDirty) return
    val app = getApplication<Application>()
    val timesMap = HashMap<String, String?>(8)
    val enabledMap = HashMap<String, Boolean>(8)
    for (name in com.example.util.LocalPrayerManager.SUPPORTED_PRAYERS) {
      timesMap[name] = com.example.util.LocalPrayerManager.getLocalTimeFormatted(app, name)
      enabledMap[name] = com.example.util.LocalPrayerManager.isReminderEnabled(app, name)
    }
    cachedLocalTimes = timesMap
    cachedLocalEnabled = enabledMap
    localCacheDirty = false
  }

  fun triggerImmediateTestNotification() {
    val nextName = _uiState.value.nextPrayer?.type?.displayName ?: "Prayer"
    repository.triggerImmediateTestNotification(nextName)
    _uiState.update {
      it.copy(testMessage = "Notification pushed! Check your system notification shade.")
    }
  }

  fun scheduleTestAlarm(seconds: Int = 10) {
    repository.scheduleTestAlarm(seconds)
    _uiState.update {
      it.copy(testMessage = "Exact Alarm scheduled in $seconds seconds! Lock phone or leave the app to test waking up.")
    }
  }

  fun clearTestMessage() {
    _uiState.update { it.copy(testMessage = null) }
  }

  private data class RawPrayerInfo(
    val type: PrayerType,
    val timeMillis: Long,
    val endMillis: Long,
    val formatted12h: String,
    val endFormatted12h: String
  )

  private data class ForbiddenInterval(
    val name: String,
    val arabicName: String = "",
    val bengaliName: String = "",
    val intervalFormatted: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long
  )

  private data class CachedDaySchedule(
    val entityKey: String,
    val obligatory: List<RawPrayerInfo>,
    val voluntary: List<RawPrayerInfo>,
    val fullTimeline: List<RawPrayerInfo>,
    val solar: SolarTimes,
    val forbiddenIntervals: List<ForbiddenInterval>,
    val lastSyncFormatted: String,
    val sunriseMillis: Long,
    val dhuhrMillis: Long,
    val asrMillis: Long,
    val maghribMillis: Long,
    val ishaMillis: Long,
    val fajrMillis: Long,
    val ishraqMillis: Long,
    val duhaMillis: Long,
    val middayZenithMillis: Long,
    val sunsetTransitionMillis: Long,
    val tahajjudEarlyMillis: Long,
    val tahajjudTonightMillis: Long,
    val midnightEarlyMillis: Long,
    val midnightTonightMillis: Long,
    val tomorrowFajrMillis: Long,
    val ishaFormatted12h: String,
    val fajrFormatted12h: String,
    val midnightTonightFormatted: String,
    val sunsetTransitionFormatted: String,
    val tahajjudEarlyFormatted: String
  )

  private var cachedDaySchedule: CachedDaySchedule? = null

  private fun getOrCreateCachedSchedule(entity: PrayerEntity): CachedDaySchedule {
    val city = _uiState.value.currentCity
    val cityTz = java.util.TimeZone.getTimeZone(city.timeZoneId)
    todayDateFormatter.timeZone = cityTz
    val todayDateInCity = todayDateFormatter.format(Date())

    val key = "${entity.date}_${entity.city}_${entity.country}_${entity.lastSyncedAt}_${city.timeZoneId}_$todayDateInCity"
    val existing = cachedDaySchedule
    if (existing != null && existing.entityKey == key) {
      return existing
    }

    val todayDate = todayDateInCity
    val fajrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.fajr, cityTz)
    val sunriseMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.sunrise, cityTz)
    val dhuhrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.dhuhr, cityTz)
    val asrMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.asr, cityTz)
    val maghribMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.maghrib, cityTz)
    val ishaMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, entity.isha, cityTz)

    val voluntaryTimes = PrayerAlarmScheduler.computeVoluntaryTimes(entity, cityTz)
    val ishraqMillis = sunriseMillis + (15 * 60 * 1000L)
    val duhaMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(todayDate, voluntaryTimes.duha, cityTz)
    val middayZenithMillis = dhuhrMillis - (5 * 60 * 1000L)
    val sunsetTransitionMillis = maghribMillis - (15 * 60 * 1000L)

    // Tonight: Night is from Maghrib to tomorrow Fajr
    val tomorrowFajrMillis = fajrMillis + (24 * 3600 * 1000L)
    val nightDurationTonight = (tomorrowFajrMillis - maghribMillis).coerceAtLeast(6 * 3600 * 1000L)
    val midnightTonightMillis = maghribMillis + (nightDurationTonight / 2) // Midpoint of night (Islamic Midnight)
    val tahajjudTonightMillis = tomorrowFajrMillis - (nightDurationTonight / 3) // Last third of night

    // Early Morning: Night is from yesterday Maghrib to today Fajr
    val yesterdayMaghribMillis = maghribMillis - (24 * 3600 * 1000L)
    val nightDurationEarly = (fajrMillis - yesterdayMaghribMillis).coerceAtLeast(6 * 3600 * 1000L)
    val midnightEarlyMorningMillis = yesterdayMaghribMillis + (nightDurationEarly / 2)
    val tahajjudEarlyMorningMillis = fajrMillis - (nightDurationEarly / 3)

    val fajrFormatted12h = format12h(entity.fajr)
    val ishaFormatted12h = format12h(entity.isha)
    val midnightTonightFormatted = formatMillis12h(midnightTonightMillis, cityTz)
    val tahajjudEarlyFormatted = formatMillis12h(tahajjudEarlyMorningMillis, cityTz)
    val sunriseFormatted12h = format12h(entity.sunrise)
    val dhuhrFormatted12h = format12h(entity.dhuhr)
    val asrFormatted12h = format12h(entity.asr)
    val maghribFormatted12h = format12h(entity.maghrib)
    val sunsetTransitionFormatted = formatMillis12h(sunsetTransitionMillis, cityTz)
    val middayZenithFormatted = formatMillis12h(middayZenithMillis, cityTz)
    val duhaFormatted = format12h(voluntaryTimes.duha)
    val ishraqFormatted = format12h(voluntaryTimes.ishraq)
    val tahajjudTonightFormatted = format12h(voluntaryTimes.tahajjud)

    val rawObligatory = listOf(
      RawPrayerInfo(PrayerType.FAJR, fajrMillis, sunriseMillis, fajrFormatted12h, sunriseFormatted12h),
      RawPrayerInfo(PrayerType.DHUHR, dhuhrMillis, asrMillis, dhuhrFormatted12h, asrFormatted12h),
      RawPrayerInfo(PrayerType.ASR, asrMillis, maghribMillis, asrFormatted12h, maghribFormatted12h),
      RawPrayerInfo(PrayerType.MAGHRIB, maghribMillis, ishaMillis, maghribFormatted12h, ishaFormatted12h),
      RawPrayerInfo(PrayerType.ISHA, ishaMillis, tomorrowFajrMillis, ishaFormatted12h, fajrFormatted12h)
    )

    val rawVoluntary = listOf(
      RawPrayerInfo(PrayerType.ISHRAQ, ishraqMillis, duhaMillis, ishraqFormatted, duhaFormatted),
      RawPrayerInfo(PrayerType.DUHA, duhaMillis, middayZenithMillis, duhaFormatted, middayZenithFormatted),
      RawPrayerInfo(PrayerType.TAHAJJUD, tahajjudTonightMillis, tomorrowFajrMillis, tahajjudTonightFormatted, fajrFormatted12h)
    )

    val fullTimeline = listOf(
      RawPrayerInfo(PrayerType.TAHAJJUD, tahajjudEarlyMorningMillis, fajrMillis, tahajjudEarlyFormatted, fajrFormatted12h),
      RawPrayerInfo(PrayerType.FAJR, fajrMillis, sunriseMillis, fajrFormatted12h, sunriseFormatted12h),
      RawPrayerInfo(PrayerType.ISHRAQ, ishraqMillis, duhaMillis, ishraqFormatted, duhaFormatted),
      RawPrayerInfo(PrayerType.DUHA, duhaMillis, middayZenithMillis, duhaFormatted, middayZenithFormatted),
      RawPrayerInfo(PrayerType.DHUHR, dhuhrMillis, asrMillis, dhuhrFormatted12h, asrFormatted12h),
      RawPrayerInfo(PrayerType.ASR, asrMillis, maghribMillis, asrFormatted12h, maghribFormatted12h),
      RawPrayerInfo(PrayerType.MAGHRIB, maghribMillis, ishaMillis, maghribFormatted12h, ishaFormatted12h),
      RawPrayerInfo(PrayerType.ISHA, ishaMillis, tomorrowFajrMillis, ishaFormatted12h, fajrFormatted12h),
      RawPrayerInfo(PrayerType.TAHAJJUD, tahajjudTonightMillis, tomorrowFajrMillis, tahajjudTonightFormatted, fajrFormatted12h),
      RawPrayerInfo(PrayerType.FAJR, tomorrowFajrMillis, tomorrowFajrMillis + (sunriseMillis - fajrMillis), fajrFormatted12h, sunriseFormatted12h)
    )

    val dayDurationMillis = (maghribMillis - sunriseMillis).coerceAtLeast(0L)
    val dayHours = dayDurationMillis / (3600 * 1000L)
    val dayMins = (dayDurationMillis % (3600 * 1000L)) / (60 * 1000L)
    val dayDurationStr = "${dayHours}h ${dayMins}m"

    val solar = SolarTimes(
      sunriseFormatted = sunriseFormatted12h,
      sunsetFormatted = maghribFormatted12h,
      sunriseMillis = sunriseMillis,
      sunsetMillis = maghribMillis,
      solarNoonFormatted = dhuhrFormatted12h,
      solarNoonMillis = dhuhrMillis,
      dayDurationFormatted = dayDurationStr
    )

    val forbidden = listOf(
      ForbiddenInterval(
        name = "Sunrise Transition",
        arabicName = "شروق الشمس",
        bengaliName = "সূর্যোদয় বিরতি",
        intervalFormatted = "$sunriseFormatted12h - $ishraqFormatted",
        description = "From sunrise until the sun has risen above the horizon (~15 mins)",
        startMillis = sunriseMillis,
        endMillis = sunriseMillis + (15 * 60 * 1000L)
      ),
      ForbiddenInterval(
        name = "Midday Solar Zenith",
        arabicName = "استواء الشمس",
        bengaliName = "দ্বিপ্রহরের সূর্য চূড়া",
        intervalFormatted = "$middayZenithFormatted - $dhuhrFormatted12h",
        description = "When the sun is at its exact zenith until it declines into Dhuhr (~5 mins)",
        startMillis = dhuhrMillis - (5 * 60 * 1000L),
        endMillis = dhuhrMillis
      ),
      ForbiddenInterval(
        name = "Sunset Transition",
        arabicName = "غروب الشمس",
        bengaliName = "সূর্যাস্ত বিরতি",
        intervalFormatted = "$sunsetTransitionFormatted - $maghribFormatted12h",
        description = "When the sun pales and sets into the horizon before Maghrib (~15 mins)",
        startMillis = maghribMillis - (15 * 60 * 1000L),
        endMillis = maghribMillis
      )
    )

    val lastSyncFormatted = formatTimestamp(entity.lastSyncedAt)

    val built = CachedDaySchedule(
      entityKey = key,
      obligatory = rawObligatory,
      voluntary = rawVoluntary,
      fullTimeline = fullTimeline,
      solar = solar,
      forbiddenIntervals = forbidden,
      lastSyncFormatted = lastSyncFormatted,
      sunriseMillis = sunriseMillis,
      dhuhrMillis = dhuhrMillis,
      asrMillis = asrMillis,
      maghribMillis = maghribMillis,
      ishaMillis = ishaMillis,
      fajrMillis = fajrMillis,
      ishraqMillis = ishraqMillis,
      duhaMillis = duhaMillis,
      middayZenithMillis = middayZenithMillis,
      sunsetTransitionMillis = sunsetTransitionMillis,
      tahajjudEarlyMillis = tahajjudEarlyMorningMillis,
      tahajjudTonightMillis = tahajjudTonightMillis,
      midnightEarlyMillis = midnightEarlyMorningMillis,
      midnightTonightMillis = midnightTonightMillis,
      tomorrowFajrMillis = tomorrowFajrMillis,
      ishaFormatted12h = ishaFormatted12h,
      fajrFormatted12h = fajrFormatted12h,
      midnightTonightFormatted = midnightTonightFormatted,
      sunsetTransitionFormatted = sunsetTransitionFormatted,
      tahajjudEarlyFormatted = tahajjudEarlyFormatted
    )
    cachedDaySchedule = built
    return built
  }

  private fun updatePrayerList(entity: PrayerEntity) {
    val cached = getOrCreateCachedSchedule(entity)
    val enabledSet = getEnabledPrayersCached()
    val enabledForbiddenSet = getEnabledForbiddenCached()
    ensureLocalPrayerCache()
    val now = System.currentTimeMillis()

    // 1. Determine Current Prayer (among ALL obligatory and voluntary prayers)
    val currentRaw: RawPrayerInfo? = when {
      // If currently in early morning Tahajjud window (last third of night until Fajr)
      now in cached.tahajjudEarlyMillis until cached.fajrMillis -> {
        cached.fullTimeline.firstOrNull { it.type == PrayerType.TAHAJJUD && now in it.timeMillis until it.endMillis }
      }
      // If before early morning Tahajjud, it's still yesterday's Isha time ending at today's Fajr
      now < cached.tahajjudEarlyMillis -> {
        val yesterdayIshaMillis = cached.ishaMillis - (24 * 3600 * 1000L)
        RawPrayerInfo(PrayerType.ISHA, yesterdayIshaMillis, cached.fajrMillis, cached.ishaFormatted12h, cached.fajrFormatted12h)
      }
      // If currently in tonight's Tahajjud window (last third of night until tomorrow's Fajr)
      now in cached.tahajjudTonightMillis until cached.tomorrowFajrMillis -> {
        cached.fullTimeline.firstOrNull { it.type == PrayerType.TAHAJJUD && now in it.timeMillis until it.endMillis }
      }
      // If currently in tonight's Isha window (from Isha start until Tahajjud starts at last third)
      now in cached.ishaMillis until cached.tahajjudTonightMillis -> {
        RawPrayerInfo(PrayerType.ISHA, cached.ishaMillis, cached.tomorrowFajrMillis, cached.ishaFormatted12h, cached.fajrFormatted12h)
      }
      else -> {
        // Find if now is inside any prayer's active window [startMillis .. endMillis)
        cached.fullTimeline.firstOrNull { now >= it.timeMillis && now < it.endMillis }
      }
    }

    // Isha is Makruh starting at Islamic midnight all the way until Fajr (including during Tahajjud)
    val isIshaMakruhNow = (now in cached.midnightEarlyMillis until cached.fajrMillis) ||
      (now in cached.midnightTonightMillis until cached.tomorrowFajrMillis)

    // Makruh soon: when inside Isha window and within 45 minutes before Islamic midnight, or in test preview mode
    val isIshaMakruhSoon = !isIshaMakruhNow && (
      (now in cached.ishaMillis until cached.midnightTonightMillis && (cached.midnightTonightMillis - now) <= 45 * 60 * 1000L) ||
      _uiState.value.isPreviewCloseMode
    )

    // Asr is Makruh during Sunset Transition (~15 minutes before Maghrib until Maghrib)
    val isAsrMakruhNow = now in cached.sunsetTransitionMillis until cached.maghribMillis

    // Makruh soon for Asr: when inside Asr window and within 30 minutes before Sunset Transition, or in test preview mode
    val isAsrMakruhSoon = !isAsrMakruhNow && (
      (now in cached.asrMillis until cached.sunsetTransitionMillis && (cached.sunsetTransitionMillis - now) <= 30 * 60 * 1000L) ||
      _uiState.value.isPreviewCloseMode
    )

    val currentItem: PrayerItem? = currentRaw?.let { raw ->
      val isIsha = raw.type == PrayerType.ISHA
      val isAsr = raw.type == PrayerType.ASR
      val isMakruh = (isIsha && isIshaMakruhNow) || (isAsr && isAsrMakruhNow)
      val isMakruhSoon = (isIsha && isIshaMakruhSoon) || (isAsr && isAsrMakruhSoon)
      PrayerItem(
        type = raw.type,
        timeFormatted = raw.formatted12h,
        timeMillis = raw.timeMillis,
        endTimeFormatted = raw.endFormatted12h,
        endTimeMillis = raw.endMillis,
        isPassed = false,
        isCurrent = true,
        isNext = false,
        isMakruh = isMakruh,
        isMakruhSoon = isMakruhSoon,
        makruhTimeFormatted = when {
          isIsha -> cached.midnightTonightFormatted
          isAsr -> cached.sunsetTransitionFormatted
          else -> null
        },
        makruhTimeMillis = when {
          isIsha -> cached.midnightTonightMillis
          isAsr -> cached.sunsetTransitionMillis
          else -> null
        },
        notificationEnabled = enabledSet.contains(raw.type.displayName)
      )
    }

    // 2. Determine Next Upcoming Prayer (among ALL obligatory and voluntary prayers)
    val nextRaw: RawPrayerInfo? = cached.fullTimeline.firstOrNull { it.timeMillis > now }
    val nextItem: PrayerItem? = nextRaw?.let { raw ->
      val isIsha = raw.type == PrayerType.ISHA
      val isAsr = raw.type == PrayerType.ASR
      val isMakruh = (isIsha && isIshaMakruhNow) || (isAsr && isAsrMakruhNow)
      val isMakruhSoon = (isIsha && isIshaMakruhSoon) || (isAsr && isAsrMakruhSoon)
      PrayerItem(
        type = raw.type,
        timeFormatted = raw.formatted12h,
        timeMillis = raw.timeMillis,
        endTimeFormatted = raw.endFormatted12h,
        endTimeMillis = raw.endMillis,
        isPassed = false,
        isCurrent = false,
        isNext = true,
        isMakruh = isMakruh,
        isMakruhSoon = isMakruhSoon,
        makruhTimeFormatted = when {
          isIsha -> cached.midnightTonightFormatted
          isAsr -> cached.sunsetTransitionFormatted
          else -> null
        },
        makruhTimeMillis = when {
          isIsha -> cached.midnightTonightMillis
          isAsr -> cached.sunsetTransitionMillis
          else -> null
        },
        notificationEnabled = enabledSet.contains(raw.type.displayName)
      )
    }

    val minDiff = if (nextRaw != null) nextRaw.timeMillis - now else 0L

    val updatedForbidden = cached.forbiddenIntervals.map { interval ->
      ForbiddenTimeItem(
        name = interval.name,
        arabicName = interval.arabicName,
        bengaliName = interval.bengaliName,
        intervalFormatted = interval.intervalFormatted,
        description = interval.description,
        startMillis = interval.startMillis,
        endMillis = interval.endMillis,
        isActiveNow = now in interval.startMillis..interval.endMillis,
        notificationEnabled = enabledForbiddenSet.contains(interval.name)
      )
    }

    val activeForbidden = updatedForbidden.firstOrNull { it.isActiveNow }
    val effectiveCurrentItem: PrayerItem? = if (activeForbidden != null) null else currentItem

    // Determine next upcoming obligatory prayer
    val nextObligatoryRaw = cached.obligatory.firstOrNull { it.timeMillis > now } ?: cached.obligatory.firstOrNull()

    // 3. Map Obligatory Prayers list for UI
    val updatedObligatory = cached.obligatory.map { raw ->
      val isCurrent = effectiveCurrentItem?.type == raw.type
      val isNext = (nextItem?.type == raw.type) || (nextObligatoryRaw?.type == raw.type && !isCurrent)
      val isPassed = when {
        now < raw.timeMillis || isCurrent || isNext -> false
        // Tonight's Isha NEVER passes until tomorrow's Fajr starts!
        raw.type == PrayerType.ISHA -> now >= cached.tomorrowFajrMillis
        raw.type == PrayerType.FAJR -> now >= cached.sunriseMillis // Fajr ends strictly at sunrise!
        // Asr remains valid (in Makruh time during Sunset Transition) until Maghrib starts!
        raw.type == PrayerType.ASR -> now >= cached.maghribMillis
        else -> now >= raw.endMillis
      }
      val isIsha = raw.type == PrayerType.ISHA
      val isAsr = raw.type == PrayerType.ASR
      val isMakruh = (isIsha && isIshaMakruhNow) || (isAsr && isAsrMakruhNow)
      val isMakruhSoon = (isIsha && isIshaMakruhSoon) || (isAsr && isAsrMakruhSoon)
      val localTime = cachedLocalTimes[raw.type.displayName]
      val localEnabled = cachedLocalEnabled[raw.type.displayName] ?: false

      PrayerItem(
        type = raw.type,
        timeFormatted = raw.formatted12h,
        timeMillis = raw.timeMillis,
        endTimeFormatted = raw.endFormatted12h,
        endTimeMillis = raw.endMillis,
        isPassed = isPassed,
        isCurrent = isCurrent,
        isNext = isNext,
        isMakruh = isMakruh,
        isMakruhSoon = isMakruhSoon,
        makruhTimeFormatted = when {
          isIsha -> cached.midnightTonightFormatted
          isAsr -> cached.sunsetTransitionFormatted
          else -> null
        },
        makruhTimeMillis = when {
          isIsha -> cached.midnightTonightMillis
          isAsr -> cached.sunsetTransitionMillis
          else -> null
        },
        notificationEnabled = enabledSet.contains(raw.type.displayName),
        localMosqueTimeFormatted = localTime,
        localMosqueEnabled = localEnabled
      )
    }

    // 4. Map Voluntary / Sunnah Prayers list for UI
    val updatedVoluntary = cached.voluntary.map { raw ->
      val isTahajjud = raw.type == PrayerType.TAHAJJUD
      val displayMillis = if (isTahajjud && now < cached.fajrMillis) cached.tahajjudEarlyMillis else raw.timeMillis
      val displayEndMillis = if (isTahajjud && now < cached.fajrMillis) cached.fajrMillis else raw.endMillis
      val displayFormatted = if (isTahajjud && now < cached.fajrMillis) cached.tahajjudEarlyFormatted else raw.formatted12h
      val displayEndFormatted = if (isTahajjud && now < cached.fajrMillis) cached.fajrFormatted12h else raw.endFormatted12h

      val isCurrent = effectiveCurrentItem?.type == raw.type
      val isNext = nextItem?.type == raw.type
      val isPassed = if (now < displayMillis || isCurrent || isNext) {
        false
      } else {
        when (raw.type) {
          PrayerType.ISHRAQ -> now >= cached.duhaMillis
          PrayerType.DUHA -> now >= cached.middayZenithMillis // Duha ends at midday solar zenith!
          PrayerType.TAHAJJUD -> if (now < cached.fajrMillis) now >= cached.fajrMillis else now >= cached.tomorrowFajrMillis
          else -> now >= displayEndMillis
        }
      }

      PrayerItem(
        type = raw.type,
        timeFormatted = displayFormatted,
        timeMillis = displayMillis,
        endTimeFormatted = displayEndFormatted,
        endTimeMillis = displayEndMillis,
        isPassed = isPassed,
        isCurrent = isCurrent,
        isNext = isNext,
        notificationEnabled = enabledSet.contains(raw.type.displayName)
      )
    }

    val countdownStr = if (minDiff in 1 until Long.MAX_VALUE) {
      formatCountdown(minDiff)
    } else {
      "--:--:--"
    }

    // Is almost close to next prayer (e.g. within 30 minutes)
    val isCloseToNextReal = minDiff in 1..(30 * 60 * 1000L)
    val isCloseToNext = _uiState.value.isPreviewCloseMode || isCloseToNextReal

    // Compute dynamic live sun location, progress, and daylight metrics
    val isSunAboveHorizon = now in cached.sunriseMillis..cached.maghribMillis
    val currentProgress = when {
      now < cached.sunriseMillis -> -1f
      now > cached.maghribMillis -> 1.5f
      cached.maghribMillis > cached.sunriseMillis -> {
        ((now - cached.sunriseMillis).toDouble() / (cached.maghribMillis - cached.sunriseMillis)).toFloat().coerceIn(0f, 1f)
      }
      else -> 0f
    }
    val daylightRemainingFormatted = if (isSunAboveHorizon) {
      val diff = (cached.maghribMillis - now).coerceAtLeast(0L)
      val hrs = diff / (3600 * 1000L)
      val mins = (diff % (3600 * 1000L)) / (60 * 1000L)
      "${hrs}h ${mins}m"
    } else {
      val nextSunrise = if (now < cached.sunriseMillis) cached.sunriseMillis else cached.sunriseMillis + (24 * 3600 * 1000L)
      val diff = (nextSunrise - now).coerceAtLeast(0L)
      val hrs = diff / (3600 * 1000L)
      val mins = (diff % (3600 * 1000L)) / (60 * 1000L)
      "${hrs}h ${mins}m"
    }
    val approxSunAltitude = if (isSunAboveHorizon) {
      (kotlin.math.sin(currentProgress.toDouble() * Math.PI) * 65.0).toFloat().coerceIn(0f, 90f)
    } else {
      0f
    }

    val current = _uiState.value
    val prevSolar = current.solarTimes
    // Throttle SolarTimes UI emissions to meaningful visual / minute transitions so 120Hz scrolling is never interrupted
    val solarUnchanged = prevSolar.sunriseFormatted == cached.solar.sunriseFormatted &&
      prevSolar.sunsetFormatted == cached.solar.sunsetFormatted &&
      prevSolar.isSunAboveHorizon == isSunAboveHorizon &&
      prevSolar.daylightRemainingFormatted == daylightRemainingFormatted &&
      prevSolar.sunAltitudeAngleDegrees.toInt() == approxSunAltitude.toInt() &&
      kotlin.math.abs(prevSolar.currentProgress - currentProgress) < 0.002f

    val targetSolarTimes = if (solarUnchanged) {
      prevSolar
    } else {
      cached.solar.copy(
        currentProgress = currentProgress,
        isSunAboveHorizon = isSunAboveHorizon,
        sunAltitudeAngleDegrees = approxSunAltitude,
        daylightRemainingFormatted = daylightRemainingFormatted
      )
    }

    val listsUnchanged = current.prayers == updatedObligatory &&
        current.voluntaryPrayers == updatedVoluntary &&
        current.forbiddenTimes == updatedForbidden &&
        current.activeForbiddenTime == activeForbidden &&
        current.currentPrayer?.type == effectiveCurrentItem?.type &&
        current.currentPrayer?.timeMillis == effectiveCurrentItem?.timeMillis &&
        current.nextPrayer?.type == nextItem?.type &&
        current.nextPrayer?.timeMillis == nextItem?.timeMillis &&
        current.isCloseToNextPrayer == isCloseToNext &&
        current.lastSyncedFormatted == cached.lastSyncFormatted &&
        current.syncSource == entity.syncSource &&
        solarUnchanged

    // Always drive live 1-second countdown via dedicated flow so PrayerScreen doesn't recompose every second
    _countdownText.value = countdownStr

    val previousRamadanSeason = current.isRamadanSeason
    val minuteBucket = now / 60_000L
    val ramadanKey = "${entity.date}_${entity.lastSyncedAt}_${current.hijriAdjustmentDays}_${current.previewRamadanMode}"
    val isRamadan = if (minuteBucket == cachedRamadanMinute && ramadanKey == cachedRamadanKey) {
      cachedIsRamadan
    } else {
      com.example.util.RamadanHelper.isRamadanActive(
        context = getApplication(),
        prayerEntity = entity,
        now = now,
        forcePreview = current.previewRamadanMode
      ).also {
        cachedRamadanMinute = minuteBucket
        cachedRamadanKey = ramadanKey
        cachedIsRamadan = it
      }
    }

    if (previousRamadanSeason && !isRamadan) {
      checkAndPushEidMubarakOnDisappearance(entity, now)
    }

    val ramadanTiming = if (isRamadan) {
      com.example.util.RamadanHelper.computeRamadanTiming(
        context = getApplication(),
        prayerEntity = entity,
        now = now,
        forcePreview = current.previewRamadanMode,
        suhoorEnabled = repository.isSuhoorNotificationEnabled(),
        iftarEnabled = repository.isIftarNotificationEnabled()
      )
    } else null

    val ramadanUnchanged = current.isRamadanSeason == isRamadan && current.ramadanTiming == ramadanTiming
    if (listsUnchanged && ramadanUnchanged) {
      return
    }

    _uiState.update {
      if (!listsUnchanged) {
        it.copy(
          prayers = updatedObligatory,
          voluntaryPrayers = updatedVoluntary,
          solarTimes = targetSolarTimes,
          forbiddenTimes = updatedForbidden,
          currentPrayer = effectiveCurrentItem,
          activeForbiddenTime = activeForbidden,
          nextPrayer = nextItem,
          isCloseToNextPrayer = isCloseToNext,
          countdownText = countdownStr,
          syncSource = entity.syncSource,
          lastSyncedFormatted = cached.lastSyncFormatted,
          isRamadanSeason = isRamadan,
          ramadanTiming = ramadanTiming
        )
      } else {
        it.copy(
          isRamadanSeason = isRamadan,
          ramadanTiming = ramadanTiming,
          solarTimes = targetSolarTimes
        )
      }
    }
  }

  fun toggleSuhoorNotification(enabled: Boolean) {
    repository.setSuhoorNotificationEnabled(enabled)
    _uiState.update { it.copy(ramadanTiming = it.ramadanTiming?.copy(suhoorNotificationEnabled = enabled)) }
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        context = getApplication(),
        prayerEntity = entity,
        enabledPrayers = repository.getEnabledPrayers(),
        enabledForbidden = repository.getEnabledForbiddenTimes()
      )
    }
  }

  fun toggleIftarNotification(enabled: Boolean) {
    repository.setIftarNotificationEnabled(enabled)
    _uiState.update { it.copy(ramadanTiming = it.ramadanTiming?.copy(iftarNotificationEnabled = enabled)) }
    currentEntity?.let { entity ->
      PrayerAlarmScheduler.scheduleAlarmsForToday(
        context = getApplication(),
        prayerEntity = entity,
        enabledPrayers = repository.getEnabledPrayers(),
        enabledForbidden = repository.getEnabledForbiddenTimes()
      )
    }
  }

  fun togglePreviewRamadanMode() {
    val newMode = !_uiState.value.previewRamadanMode
    repository.setPreviewRamadanMode(newMode)
    _uiState.update { it.copy(previewRamadanMode = newMode) }
    currentEntity?.let { updatePrayerList(it) }
  }

  fun triggerTestSuhoorNotification() {
    val time = currentEntity?.fajr ?: "04:30"
    com.example.alarm.PrayerNotificationHelper.showRamadanNotification(
      context = getApplication(),
      eventType = "SUHOOR_SOON",
      timeFormatted = com.example.util.RamadanHelper.format12h(time)
    )
    _uiState.update { it.copy(testMessage = "Suhoor end soon alert pushed to notification shade!") }
  }

  fun triggerTestIftarNotification() {
    val time = currentEntity?.maghrib ?: "18:15"
    com.example.alarm.PrayerNotificationHelper.showRamadanNotification(
      context = getApplication(),
      eventType = "IFTAR_SOON",
      timeFormatted = com.example.util.RamadanHelper.format12h(time)
    )
    _uiState.update { it.copy(testMessage = "Iftar soon alert pushed to notification shade!") }
  }

  fun scheduleTestRamadanAlarm(delaySeconds: Int = 10, eventType: String = "SUHOOR_SOON") {
    PrayerAlarmScheduler.scheduleTestRamadanAlarm(getApplication(), delaySeconds, eventType)
    _uiState.update {
      it.copy(
        testMessage = "Exact $eventType alarm set! Lock screen or close app to test ($delaySeconds sec)"
      )
    }
  }

  fun togglePreviewCloseMode() {
    val newMode = !_uiState.value.isPreviewCloseMode
    _uiState.update { it.copy(isPreviewCloseMode = newMode) }
    currentEntity?.let { updatePrayerList(it) }
  }

  private fun format12h(time24: String): String {
    return try {
      val clean = time24.trim().split(" ")[0]
      val parts = clean.split(":")
      val hour = parts[0].toInt()
      val min = parts[1].toInt()
      val isPm = hour >= 12
      val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
      }
      String.format(Locale.US, "%02d:%02d\u00A0%s", h12, min, if (isPm) "PM" else "AM")
    } catch (_: Exception) {
      time24
    }
  }

  private fun formatMillis12h(millis: Long, timeZone: java.util.TimeZone): String {
    val sdf = SimpleDateFormat("hh:mm\u00A0a", Locale.US).apply {
      this.timeZone = timeZone
    }
    return sdf.format(Date(millis))
  }

  private fun formatCountdown(diffMillis: Long): String {
    val totalSec = diffMillis / 1000
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
  }

  private fun formatTimestamp(millis: Long): String {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    return "Today at " + sdf.format(Date(millis))
  }

  private fun isValidPrayerEntity(entity: PrayerEntity): Boolean {
    return try {
      val fHour = entity.fajr.trim().split(" ")[0].split(":")[0].toInt()
      val mHour = entity.maghrib.trim().split(" ")[0].split(":")[0].toInt()
      // Fajr must be early morning (2am-8am) and Maghrib in afternoon/evening (3pm-10pm)
      fHour in 2..9 && mHour in 15..22
    } catch (_: Exception) {
      false
    }
  }

  private fun checkAndPushEidMubarakOnDisappearance(entity: PrayerEntity, now: Long) {
    val context = getApplication<Application>()
    val adjustment = com.example.util.HijriDateHelper.getAdjustment(context)
    val todayDate = Date(now)
    val todayHijri = com.example.util.HijriDateHelper.getHijriDate(todayDate, adjustment)

    val prefs = context.getSharedPreferences("ramadan_prefs", Context.MODE_PRIVATE)
    val lastNotifiedYear = prefs.getInt("key_eid_mubarak_notified_year", 0)

    val isLastDay = com.example.util.HijriDateHelper.isLastDayOfRamadan(todayDate, adjustment)
    val isFirstShawwal = todayHijri.month == 10 && todayHijri.day == 1
    val cityTz = java.util.TimeZone.getTimeZone(_uiState.value.currentCity.timeZoneId)

    if (lastNotifiedYear != todayHijri.year) {
      if (isFirstShawwal) {
        val morningMillis = PrayerAlarmScheduler.computeEidAlAdhaMorningMillis(entity.date, entity.sunrise, cityTz)
        if (now >= morningMillis) {
          com.example.alarm.PrayerNotificationHelper.showEidMubarakNotification(context)
          prefs.edit().putInt("key_eid_mubarak_notified_year", todayHijri.year).apply()
        }
      } else if (isLastDay) {
        val iftarMillis = PrayerAlarmScheduler.parsePrayerTimeToMillis(entity.date, entity.maghrib, cityTz)
        if (now >= iftarMillis) {
          com.example.alarm.PrayerNotificationHelper.showEidMubarakNotification(context)
          prefs.edit().putInt("key_eid_mubarak_notified_year", todayHijri.year).apply()
        }
      }
    }
  }

  fun triggerTestEidMubarakNotification() {
    com.example.alarm.PrayerNotificationHelper.showEidMubarakNotification(getApplication())
  }
}
