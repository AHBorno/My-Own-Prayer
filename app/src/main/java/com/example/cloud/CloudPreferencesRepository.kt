package com.example.cloud

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.util.Log
import com.example.R
import com.example.repository.PrayerRepository
import com.example.util.AppLanguageHelper
import com.example.util.DataSaverManager
import com.example.util.HijriWidgetDateStyle
import com.example.util.HijriWidgetFontStyle
import com.example.util.HijriWidgetPreferences
import com.example.util.HijriWidgetStyleConfig
import com.example.util.HijriWidgetTextAlign
import com.example.util.LocalPrayerManager
import com.example.util.TasbeehPreferences
import com.example.widget.HijriDateWidgetProvider
import com.example.widget.LocalPrayerWidgetProvider
import com.example.widget.TasbeehWidgetProvider
import java.util.Locale
import java.util.UUID
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface CloudFetchResult {
  data class Found(val snapshot: CloudBackupSnapshot) : CloudFetchResult
  data object NotFound : CloudFetchResult
  data class Error(val message: String) : CloudFetchResult
}

sealed interface CloudPushResult {
  data class Success(val syncedAtMillis: Long) : CloudPushResult
  data class Error(val message: String) : CloudPushResult
}

class CloudPreferencesRepository(private val context: Context) {

  companion object {
    private const val TAG = "CloudPrefsRepo"
    private const val PREFS_NAME = "cloud_sync_prefs"
    private const val KEY_HAS_LOCAL_USER_CHANGES = "key_has_local_user_changes"
    private const val KEY_PENDING_CLOUD_UPLOAD = "key_pending_cloud_upload"
    private const val KEY_PENDING_UPLOAD_BUMP_EPOCH = "key_pending_upload_bump_epoch"
    private const val KEY_PENDING_UPLOAD_MIN_EPOCH = "key_pending_upload_min_epoch"
    private const val KEY_PENDING_CLOUD_RESTORE = "key_pending_cloud_restore"
    private const val KEY_PENDING_CLOUD_UID = "key_pending_cloud_uid"
    private const val KEY_LAST_SYNCED_UID = "key_last_synced_uid"
    private const val KEY_KNOWN_REMOTE_DOC_UID = "key_known_remote_doc_uid"
    private const val KEY_LAST_CLOUD_SYNC_MILLIS = "key_last_cloud_sync_millis"
    private const val KEY_DEVICE_ID = "key_device_id"
    private const val KEY_LOCAL_APPLIED_OVERWRITE_EPOCH = "key_local_applied_overwrite_epoch"
    private const val COLLECTION_USERS = "users"
  }

  private val cloudPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val prayerRepository = PrayerRepository(context)

  private fun getFirestore(ensureNetwork: Boolean = true): FirebaseFirestore {
    val dbId = context.getString(R.string.firestore_database_id)
    val firestore = FirebaseFirestore.getInstance(dbId)
    try {
      val settings = com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
        .setPersistenceEnabled(true)
        .build()
      firestore.firestoreSettings = settings
    } catch (_: Exception) {
      // Settings already applied
    }
    if (ensureNetwork) {
      try {
        if (DataSaverManager.isBlockedByDataSaver(context)) {
          firestore.disableNetwork()
        } else {
          firestore.enableNetwork()
        }
      } catch (_: Exception) {}
    }
    return firestore
  }

  fun syncFirestoreNetworkWithDataSaver() {
    try {
      val dbId = context.getString(R.string.firestore_database_id)
      val firestore = FirebaseFirestore.getInstance(dbId)
      if (DataSaverManager.isBlockedByDataSaver(context)) {
        firestore.disableNetwork()
      } else {
        firestore.enableNetwork()
      }
    } catch (_: Exception) {}
  }

  /**
   * Puts Firestore's network channel to sleep so no idle background sockets or streams remain active
   * once the app closes or finishes a background sync.
   */
  fun putFirestoreToSleep() {
    try {
      val dbId = context.getString(R.string.firestore_database_id)
      FirebaseFirestore.getInstance(dbId).disableNetwork()
    } catch (_: Exception) {}
  }

  fun warmUp(connectNetwork: Boolean = false) {
    try {
      getFirestore(ensureNetwork = connectNetwork)
    } catch (e: Exception) {
      Log.d(TAG, "Firestore warmup note: ${e.message}")
    }
  }

  private fun ensureBaselineInitialized() {
    if (cloudPrefs.contains(KEY_HAS_LOCAL_USER_CHANGES)) return
    val tasbeehSnap = TasbeehPreferences.getCountSnapshot(context)
    val legacyHasChanges = LocalPrayerManager.hasAnyLocalTimingSet(context) ||
      prayerRepository.hasExplicitPrayerNotificationPreference() ||
      prayerRepository.hasExplicitForbiddenNotificationPreference() ||
      HijriWidgetPreferences.hasCustomConfig(context) ||
      tasbeehSnap.currentCount > 0 ||
      tasbeehSnap.totalCount > 0L ||
      tasbeehSnap.roundCount > 0
    cloudPrefs.edit()
      .putBoolean(KEY_HAS_LOCAL_USER_CHANGES, legacyHasChanges)
      .apply()
  }

  fun hasLocalUserChanges(): Boolean {
    ensureBaselineInitialized()
    return cloudPrefs.getBoolean(KEY_HAS_LOCAL_USER_CHANGES, false)
  }

  fun hasPendingCloudUpload(): Boolean {
    return cloudPrefs.getBoolean(KEY_PENDING_CLOUD_UPLOAD, false)
  }

  fun getLastSyncedUid(): String? {
    return cloudPrefs.getString(KEY_LAST_SYNCED_UID, null)
  }

  fun getLastCloudSyncMillis(): Long {
    return cloudPrefs.getLong(KEY_LAST_CLOUD_SYNC_MILLIS, 0L)
  }

  fun getLocalDeviceId(): String {
    val existing = cloudPrefs.getString(KEY_DEVICE_ID, null)
    if (!existing.isNullOrBlank()) return existing
    val generated = UUID.randomUUID().toString().take(128)
    cloudPrefs.edit().putString(KEY_DEVICE_ID, generated).apply()
    return generated
  }

  fun getFriendlyDeviceName(): String {
    val manufacturer = (Build.MANUFACTURER ?: "").trim()
    val model = (Build.MODEL ?: "").trim()
    val combined = when {
      model.isBlank() && manufacturer.isBlank() -> "Android Device"
      model.isBlank() -> manufacturer
      manufacturer.isBlank() -> model
      model.startsWith(manufacturer, ignoreCase = true) -> model
      else -> {
        val capMfg = manufacturer.replaceFirstChar {
          if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        "$capMfg $model"
      }
    }
    return combined.take(100).ifBlank { "Android Device" }
  }

  fun getLocalAppliedOverwriteEpoch(): Int {
    return cloudPrefs.getInt(KEY_LOCAL_APPLIED_OVERWRITE_EPOCH, 0).coerceAtLeast(0)
  }

  fun shouldReplaceLocalWithRemoteOverwrite(snapshot: CloudBackupSnapshot): Boolean {
    val localEpoch = getLocalAppliedOverwriteEpoch()
    val localDeviceId = getLocalDeviceId()
    return snapshot.overwriteEpoch > localEpoch &&
      snapshot.lastDeviceId.isNotBlank() &&
      snapshot.lastDeviceId != localDeviceId
  }

  /**
   * Called whenever the user modifies any Fard/Nawafil toggle, Forbidden time toggle,
   * or Local Mosque timing / reminder toggle.
   */
  fun markLocalPreferenceModified(isSignedIn: Boolean) {
    cloudPrefs.edit().apply {
      if (!isSignedIn) {
        putBoolean(KEY_HAS_LOCAL_USER_CHANGES, true)
      } else {
        putBoolean(KEY_PENDING_CLOUD_UPLOAD, true)
      }
      apply()
    }
  }

  fun markPendingCloudUpload(
    bumpOverwriteEpoch: Boolean = false,
    minBaseEpoch: Int = 0,
    uid: String? = null
  ) {
    cloudPrefs.edit().apply {
      putBoolean(KEY_PENDING_CLOUD_UPLOAD, true)
      if (bumpOverwriteEpoch) {
        putBoolean(KEY_PENDING_UPLOAD_BUMP_EPOCH, true)
      }
      if (minBaseEpoch > 0) {
        val currentMin = cloudPrefs.getInt(KEY_PENDING_UPLOAD_MIN_EPOCH, 0)
        putInt(KEY_PENDING_UPLOAD_MIN_EPOCH, maxOf(currentMin, minBaseEpoch))
      }
      if (!uid.isNullOrBlank()) {
        putString(KEY_PENDING_CLOUD_UID, uid)
      }
      apply()
    }
  }

  fun getPendingUploadBumpOverwriteEpoch(): Boolean {
    return cloudPrefs.getBoolean(KEY_PENDING_UPLOAD_BUMP_EPOCH, false)
  }

  fun getPendingUploadMinBaseEpoch(): Int {
    return cloudPrefs.getInt(KEY_PENDING_UPLOAD_MIN_EPOCH, 0).coerceAtLeast(0)
  }

  fun markPendingCloudRestore(uid: String? = null) {
    cloudPrefs.edit().apply {
      putBoolean(KEY_PENDING_CLOUD_RESTORE, true)
      if (!uid.isNullOrBlank()) {
        putString(KEY_PENDING_CLOUD_UID, uid)
      }
      apply()
    }
  }

  fun clearPendingCloudRestore() {
    cloudPrefs.edit()
      .remove(KEY_PENDING_CLOUD_RESTORE)
      .apply()
  }

  fun hasPendingCloudRestore(): Boolean {
    return cloudPrefs.getBoolean(KEY_PENDING_CLOUD_RESTORE, false)
  }

  fun getPendingCloudUid(): String? {
    return cloudPrefs.getString(KEY_PENDING_CLOUD_UID, null)
  }

  fun hasPendingCloudSyncWork(): Boolean {
    return hasPendingCloudUpload() || hasPendingCloudRestore()
  }

  fun clearPendingCloudUpload() {
    cloudPrefs.edit()
      .remove(KEY_PENDING_CLOUD_UPLOAD)
      .remove(KEY_PENDING_UPLOAD_BUMP_EPOCH)
      .remove(KEY_PENDING_UPLOAD_MIN_EPOCH)
      .apply()
  }

  fun clearSessionSyncTracking() {
    cloudPrefs.edit()
      .remove(KEY_LAST_SYNCED_UID)
      .remove(KEY_KNOWN_REMOTE_DOC_UID)
      .remove(KEY_PENDING_CLOUD_UPLOAD)
      .remove(KEY_PENDING_UPLOAD_BUMP_EPOCH)
      .remove(KEY_PENDING_UPLOAD_MIN_EPOCH)
      .remove(KEY_PENDING_CLOUD_RESTORE)
      .remove(KEY_PENDING_CLOUD_UID)
      .remove(KEY_LOCAL_APPLIED_OVERWRITE_EPOCH)
      .apply()
  }

  fun buildCurrentLocalSummary(): CloudBackupSummary {
    val enabledPrayers = prayerRepository.getEnabledPrayers()
      .filter { it in CloudSyncSchema.ALL_PRAYERS }
      .toSet()
    val enabledForbidden = prayerRepository.getEnabledForbiddenTimes()
      .filter { it in CloudSyncSchema.ALL_FORBIDDEN_TIMES }
      .toSet()
    val localTimings = mutableMapOf<String, String>()
    val localEnabled = mutableMapOf<String, Boolean>()
    for (prayer in LocalPrayerManager.SUPPORTED_PRAYERS) {
      val hhmm = LocalPrayerManager.getLocalTimeHHmm(context, prayer)
      if (!hhmm.isNullOrBlank() && CloudSyncSchema.TIME_24H_REGEX.matches(hhmm)) {
        localTimings[prayer] = hhmm
        localEnabled[prayer] = LocalPrayerManager.isReminderEnabled(context, prayer)
      } else {
        localEnabled[prayer] = false
      }
    }
    val localUpdatedAt = LocalPrayerManager.getLastUpdatedTime(context)
    val tasbeehSnap = TasbeehPreferences.getCountSnapshot(context)
    return CloudSyncSchema.buildSummary(
      enabledPrayers = enabledPrayers,
      enabledForbiddenTimes = enabledForbidden,
      localTimings = localTimings,
      localEnabled = localEnabled,
      updatedAtMillis = localUpdatedAt,
      tasbeeh = TasbeehCloudCounts(
        currentCount = tasbeehSnap.currentCount,
        totalCount = tasbeehSnap.totalCount,
        roundCount = tasbeehSnap.roundCount
      ),
      deviceName = getFriendlyDeviceName()
    )
  }

  /**
   * Reads the locally cached cloud document instantly from Firestore's on-disk SQLite cache
   * without waiting for any network round-trip.
   */
  suspend fun fetchCachedCloudBackup(uid: String): CloudFetchResult = withContext(Dispatchers.IO) {
    if (uid.isBlank()) return@withContext CloudFetchResult.NotFound
    try {
      val doc = getFirestore()
        .collection(COLLECTION_USERS)
        .document(uid)
        .get(Source.CACHE)
        .await()

      if (!doc.exists()) {
        CloudFetchResult.NotFound
      } else {
        cloudPrefs.edit().putString(KEY_KNOWN_REMOTE_DOC_UID, uid).apply()
        val snapshot = parseSnapshot(doc, uid)
        if (snapshot == null) {
          CloudFetchResult.NotFound
        } else {
          CloudFetchResult.Found(snapshot)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      CloudFetchResult.NotFound
    }
  }

  /**
   * Attaches a foreground-only Firestore listener that emits the cached snapshot immediately
   * and pushes live server updates as soon as Firestore connects. Caller MUST remove the returned
   * [ListenerRegistration] when the app leaves the foreground.
   */
  fun observeCloudBackup(
    uid: String,
    onSnapshot: (CloudFetchResult) -> Unit
  ): ListenerRegistration? {
    if (uid.isBlank()) return null
    if (DataSaverManager.isBlockedByDataSaver(context)) {
      syncFirestoreNetworkWithDataSaver()
      return null
    }
    val path = "$COLLECTION_USERS/$uid"
    return try {
      getFirestore()
        .collection(COLLECTION_USERS)
        .document(uid)
        .addSnapshotListener(MetadataChanges.EXCLUDE) { doc, error ->
          if (error != null) {
            handleFirestoreError(error, "listen", path)
            onSnapshot(CloudFetchResult.Error(userFriendlyFirestoreMessage(error)))
            return@addSnapshotListener
          }
          if (doc == null) return@addSnapshotListener
          if (!doc.exists()) {
            if (!doc.metadata.isFromCache) {
              cloudPrefs.edit().remove(KEY_KNOWN_REMOTE_DOC_UID).apply()
              onSnapshot(CloudFetchResult.NotFound)
            }
          } else {
            cloudPrefs.edit().putString(KEY_KNOWN_REMOTE_DOC_UID, uid).apply()
            val snapshot = parseSnapshot(doc, uid)
            if (snapshot != null) {
              onSnapshot(CloudFetchResult.Found(snapshot))
            }
          }
        }
    } catch (e: Exception) {
      Log.w(TAG, "Unable to attach foreground cloud backup listener: ${e.message}")
      null
    }
  }

  suspend fun fetchCloudBackup(uid: String): CloudFetchResult = withContext(Dispatchers.IO) {
    if (uid.isBlank()) return@withContext CloudFetchResult.NotFound
    if (DataSaverManager.isBlockedByDataSaver(context)) {
      syncFirestoreNetworkWithDataSaver()
      return@withContext CloudFetchResult.Error(DataSaverManager.getCloudSyncQueuedMessage(context))
    }
    val path = "$COLLECTION_USERS/$uid"
    try {
      val doc = getFirestore()
        .collection(COLLECTION_USERS)
        .document(uid)
        .get(Source.SERVER)
        .await()

      if (!doc.exists()) {
        cloudPrefs.edit().remove(KEY_KNOWN_REMOTE_DOC_UID).apply()
        CloudFetchResult.NotFound
      } else {
        cloudPrefs.edit().putString(KEY_KNOWN_REMOTE_DOC_UID, uid).apply()
        val snapshot = parseSnapshot(doc, uid)
        if (snapshot == null) {
          CloudFetchResult.Error("Cloud backup format could not be parsed.")
        } else {
          CloudFetchResult.Found(snapshot)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, "get", path)
      CloudFetchResult.Error(userFriendlyFirestoreMessage(e))
    }
  }

  suspend fun pushLocalPreferences(
    uid: String,
    email: String?,
    displayName: String?,
    bumpOverwriteEpoch: Boolean = false,
    minBaseEpoch: Int = 0
  ): CloudPushResult = withContext(Dispatchers.IO) {
    if (DataSaverManager.isBlockedByDataSaver(context)) {
      syncFirestoreNetworkWithDataSaver()
      markLocalPreferenceModified(isSignedIn = true)
      return@withContext CloudPushResult.Error(DataSaverManager.getCloudSyncQueuedMessage(context))
    }
    val path = "$COLLECTION_USERS/$uid"
    val safeEmail = (email ?: "").take(254)
    val safeName = (displayName ?: "").take(120)
    val localDeviceId = getLocalDeviceId()
    val localDeviceName = getFriendlyDeviceName()
    val currentEpoch = getLocalAppliedOverwriteEpoch()
    val targetEpoch = if (bumpOverwriteEpoch) {
      maxOf(currentEpoch, minBaseEpoch.coerceAtLeast(0)) + 1
    } else {
      maxOf(currentEpoch, minBaseEpoch.coerceAtLeast(0), 1)
    }
    val summary = buildCurrentLocalSummary()
    val localLastUpdated = LocalPrayerManager.getLastUpdatedTime(context).coerceAtLeast(0L)
    val widgetConfig = HijriWidgetPreferences.getConfig(context)
    val safeWidgetLang = widgetConfig.language
      .takeIf { it in CloudSyncSchema.ALLOWED_WIDGET_LANGUAGES }
      ?: AppLanguageHelper.LANG_EN
    val hijriWidgetMap = hashMapOf<String, Any>(
      "transparent" to widgetConfig.isTransparent,
      "fontColorArgb" to widgetConfig.fontColorArgb,
      "colorSliderPosition" to widgetConfig.colorSliderPosition.coerceIn(0f, 1f).toDouble(),
      "dateStyle" to widgetConfig.dateStyle.id,
      "fontStyle" to widgetConfig.fontStyle.id,
      "language" to safeWidgetLang,
      "sidewaysRight" to widgetConfig.isSidewaysRight,
      "textAlign" to widgetConfig.textAlign.id,
      "lineSpacing" to widgetConfig.lineSpacing.coerceIn(
        HijriWidgetPreferences.MIN_LINE_SPACING,
        HijriWidgetPreferences.MAX_LINE_SPACING
      ).toDouble(),
      "letterSpacing" to widgetConfig.letterSpacing.coerceIn(
        HijriWidgetPreferences.MIN_LETTER_SPACING,
        HijriWidgetPreferences.MAX_LETTER_SPACING
      ).toDouble()
    )
    val tasbeehSnap = TasbeehPreferences.getCountSnapshot(context)
    val tasbeehMap = hashMapOf<String, Any>(
      "currentCount" to tasbeehSnap.currentCount.coerceIn(0, 1_000_000),
      "totalCount" to tasbeehSnap.totalCount.coerceIn(0L, 1_000_000_000L),
      "roundCount" to tasbeehSnap.roundCount.coerceIn(0, 1_000_000)
    )

    var operation = "write"
    try {
      val docRef = getFirestore().collection(COLLECTION_USERS).document(uid)
      val knownRemoteDoc = cloudPrefs.getString(KEY_KNOWN_REMOTE_DOC_UID, null) == uid

      val updatePayload = hashMapOf<String, Any>(
        "email" to safeEmail,
        "displayName" to safeName,
        "enabledPrayers" to summary.enabledPrayers.toList(),
        "enabledForbiddenTimes" to summary.enabledForbiddenTimes.toList(),
        "localTimings" to summary.localTimings,
        "localEnabled" to summary.localEnabled,
        "localLastUpdatedMillis" to localLastUpdated,
        "hijriWidget" to hijriWidgetMap,
        "tasbeeh" to tasbeehMap,
        "lastDeviceId" to localDeviceId,
        "lastDeviceName" to localDeviceName,
        "overwriteEpoch" to targetEpoch,
        "updatedAt" to FieldValue.serverTimestamp()
      )

      var updatedDirectly = false
      if (knownRemoteDoc) {
        operation = "update"
        try {
          docRef.update(updatePayload).await()
          updatedDirectly = true
        } catch (e: FirebaseFirestoreException) {
          if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
            cloudPrefs.edit().remove(KEY_KNOWN_REMOTE_DOC_UID).apply()
          } else {
            throw e
          }
        }
      }

      if (!updatedDirectly) {
        val existingDoc = docRef.get(Source.SERVER).await()
        if (!existingDoc.exists()) {
          operation = "create"
          val createPayload = hashMapOf<String, Any>(
            "uid" to uid,
            "email" to safeEmail,
            "displayName" to safeName,
            "enabledPrayers" to summary.enabledPrayers.toList(),
            "enabledForbiddenTimes" to summary.enabledForbiddenTimes.toList(),
            "localTimings" to summary.localTimings,
            "localEnabled" to summary.localEnabled,
            "localLastUpdatedMillis" to localLastUpdated,
            "hijriWidget" to hijriWidgetMap,
            "tasbeeh" to tasbeehMap,
            "lastDeviceId" to localDeviceId,
            "lastDeviceName" to localDeviceName,
            "overwriteEpoch" to targetEpoch,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
          docRef.set(createPayload).await()
        } else {
          operation = "update"
          docRef.update(updatePayload).await()
        }
      }

      val now = System.currentTimeMillis()
      cloudPrefs.edit()
        .putBoolean(KEY_HAS_LOCAL_USER_CHANGES, false)
        .putBoolean(KEY_PENDING_CLOUD_UPLOAD, false)
        .remove(KEY_PENDING_UPLOAD_BUMP_EPOCH)
        .remove(KEY_PENDING_UPLOAD_MIN_EPOCH)
        .remove(KEY_PENDING_CLOUD_UID)
        .putString(KEY_LAST_SYNCED_UID, uid)
        .putString(KEY_KNOWN_REMOTE_DOC_UID, uid)
        .putLong(KEY_LAST_CLOUD_SYNC_MILLIS, now)
        .putInt(KEY_LOCAL_APPLIED_OVERWRITE_EPOCH, targetEpoch)
        .apply()

      Log.d(TAG, "Successfully synced preferences ($operation) for uid=$uid epoch=$targetEpoch")
      CloudPushResult.Success(now)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, operation, path)
      CloudPushResult.Error(userFriendlyFirestoreMessage(e))
    }
  }

  fun applyCloudBackupLocally(snapshot: CloudBackupSnapshot): Long {
    prayerRepository.applySyncedNotificationPreferences(
      enabledPrayers = snapshot.enabledPrayers,
      enabledForbiddenTimes = snapshot.enabledForbiddenTimes
    )
    LocalPrayerManager.applySyncedLocalTimings(
      context = context,
      timings = snapshot.localTimings,
      enabledMap = snapshot.localEnabled,
      lastUpdatedMillis = snapshot.localLastUpdatedMillis
    )
    LocalPrayerWidgetProvider.updateAllWidgets(context)
    snapshot.hijriWidget?.let { widgetConfig ->
      HijriWidgetPreferences.saveConfig(context, widgetConfig)
      HijriDateWidgetProvider.updateAllWidgets(context)
    }
    snapshot.tasbeeh?.let { counts ->
      TasbeehPreferences.applySyncedCounts(
        context = context,
        currentCount = counts.currentCount,
        totalCount = counts.totalCount,
        roundCount = counts.roundCount
      )
      TasbeehWidgetProvider.updateAllWidgets(context)
    }

    val syncedAt = if (snapshot.updatedAtMillis > 0L) snapshot.updatedAtMillis else System.currentTimeMillis()
    cloudPrefs.edit()
      .putBoolean(KEY_HAS_LOCAL_USER_CHANGES, false)
      .putBoolean(KEY_PENDING_CLOUD_UPLOAD, false)
      .remove(KEY_PENDING_UPLOAD_BUMP_EPOCH)
      .remove(KEY_PENDING_UPLOAD_MIN_EPOCH)
      .remove(KEY_PENDING_CLOUD_RESTORE)
      .remove(KEY_PENDING_CLOUD_UID)
      .putString(KEY_LAST_SYNCED_UID, snapshot.uid)
      .putString(KEY_KNOWN_REMOTE_DOC_UID, snapshot.uid)
      .putLong(KEY_LAST_CLOUD_SYNC_MILLIS, syncedAt)
      .putInt(KEY_LOCAL_APPLIED_OVERWRITE_EPOCH, snapshot.overwriteEpoch.coerceAtLeast(0))
      .apply()
    return syncedAt
  }

  private fun parseSnapshot(doc: DocumentSnapshot, expectedUid: String): CloudBackupSnapshot? {
    return try {
      val uid = doc.getString("uid") ?: expectedUid
      val email = doc.getString("email") ?: ""
      val displayName = doc.getString("displayName") ?: ""

      val rawPrayers = doc.get("enabledPrayers") as? List<*>
      val enabledPrayers = rawPrayers
        ?.mapNotNull { it as? String }
        ?.filter { it in CloudSyncSchema.ALL_PRAYERS }
        ?.toSet()
        ?: emptySet()

      val rawForbidden = doc.get("enabledForbiddenTimes") as? List<*>
      val enabledForbidden = rawForbidden
        ?.mapNotNull { it as? String }
        ?.filter { it in CloudSyncSchema.ALL_FORBIDDEN_TIMES }
        ?.toSet()
        ?: emptySet()

      val rawTimings = doc.get("localTimings") as? Map<*, *>
      val localTimings = mutableMapOf<String, String>()
      rawTimings?.forEach { (k, v) ->
        val key = k as? String
        val valStr = v as? String
        if (key in CloudSyncSchema.FARD_PRAYERS && valStr != null && CloudSyncSchema.TIME_24H_REGEX.matches(valStr)) {
          localTimings[key!!] = valStr
        }
      }

      val rawLocalEnabled = doc.get("localEnabled") as? Map<*, *>
      val localEnabled = mutableMapOf<String, Boolean>()
      for (prayer in LocalPrayerManager.SUPPORTED_PRAYERS) {
        val rawBool = rawLocalEnabled?.get(prayer) as? Boolean
        val hasTime = localTimings.containsKey(prayer)
        localEnabled[prayer] = hasTime && (rawBool ?: true)
      }

      val localLastUpdated = (doc.getLong("localLastUpdatedMillis") ?: 0L).coerceAtLeast(0L)
      val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time ?: localLastUpdated
      val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: updatedAt

      val rawWidget = doc.get("hijriWidget") as? Map<*, *>
      val hijriWidget = if (rawWidget != null) {
        val transparent = rawWidget["transparent"] as? Boolean ?: false
        val fontColorArgb = (rawWidget["fontColorArgb"] as? Number)?.toInt() ?: Color.WHITE
        val sliderPos = ((rawWidget["colorSliderPosition"] as? Number)?.toDouble() ?: 0.0)
          .toFloat()
          .coerceIn(0f, 1f)
        val dateStyle = HijriWidgetDateStyle.fromId(rawWidget["dateStyle"] as? String)
        val fontStyle = HijriWidgetFontStyle.fromId(rawWidget["fontStyle"] as? String)
        val widgetLang = (rawWidget["language"] as? String)
          ?.takeIf { it in CloudSyncSchema.ALLOWED_WIDGET_LANGUAGES }
          ?: AppLanguageHelper.LANG_EN
        val sidewaysRight = rawWidget["sidewaysRight"] as? Boolean ?: false
        val textAlign = HijriWidgetTextAlign.fromId(rawWidget["textAlign"] as? String)
        val lineSpacing = ((rawWidget["lineSpacing"] as? Number)?.toDouble()
          ?: HijriWidgetPreferences.DEFAULT_LINE_SPACING.toDouble())
          .toFloat()
          .coerceIn(HijriWidgetPreferences.MIN_LINE_SPACING, HijriWidgetPreferences.MAX_LINE_SPACING)
        val letterSpacing = ((rawWidget["letterSpacing"] as? Number)?.toDouble()
          ?: HijriWidgetPreferences.DEFAULT_LETTER_SPACING.toDouble())
          .toFloat()
          .coerceIn(HijriWidgetPreferences.MIN_LETTER_SPACING, HijriWidgetPreferences.MAX_LETTER_SPACING)
        HijriWidgetStyleConfig(
          isTransparent = transparent,
          fontColorArgb = fontColorArgb,
          colorSliderPosition = sliderPos,
          dateStyle = dateStyle,
          fontStyle = fontStyle,
          language = widgetLang,
          isSidewaysRight = sidewaysRight,
          textAlign = textAlign,
          lineSpacing = lineSpacing,
          letterSpacing = letterSpacing
        )
      } else {
        null
      }

      val rawTasbeeh = doc.get("tasbeeh") as? Map<*, *>
      val tasbeeh = if (rawTasbeeh != null) {
        TasbeehCloudCounts(
          currentCount = ((rawTasbeeh["currentCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 1_000_000),
          totalCount = ((rawTasbeeh["totalCount"] as? Number)?.toLong() ?: 0L).coerceIn(0L, 1_000_000_000L),
          roundCount = ((rawTasbeeh["roundCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 1_000_000)
        )
      } else {
        null
      }

      val lastDeviceId = (doc.getString("lastDeviceId") ?: "").take(128)
      val lastDeviceName = (doc.getString("lastDeviceName") ?: "").take(100)
      val overwriteEpoch = ((doc.get("overwriteEpoch") as? Number)?.toInt() ?: 0).coerceAtLeast(0)

      CloudBackupSnapshot(
        uid = uid,
        email = email,
        displayName = displayName,
        enabledPrayers = enabledPrayers,
        enabledForbiddenTimes = enabledForbidden,
        localTimings = localTimings,
        localEnabled = localEnabled,
        localLastUpdatedMillis = localLastUpdated,
        updatedAtMillis = updatedAt,
        createdAtMillis = createdAt,
        hijriWidget = hijriWidget,
        tasbeeh = tasbeeh,
        lastDeviceId = lastDeviceId,
        lastDeviceName = lastDeviceName,
        overwriteEpoch = overwriteEpoch
      )
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing cloud backup document", e)
      null
    }
  }

  private fun userFriendlyFirestoreMessage(e: Exception): String {
    return if (e is FirebaseFirestoreException) {
      when (e.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
          "Network unavailable. Changes stay saved locally and will sync automatically when online."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
          "Permission denied while accessing your cloud backup."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
          "Please sign in again to sync with the cloud."
        else -> e.localizedMessage ?: "Cloud sync failed."
      }
    } else {
      e.localizedMessage ?: "Cloud sync failed."
    }
  }

  private fun handleFirestoreError(
    exception: Exception,
    operationType: String,
    path: String?
  ) {
    val auth = try {
      FirebaseAuth.getInstance()
    } catch (_: Exception) {
      null
    }
    val currentUser = auth?.currentUser
    val payload = org.json.JSONObject().apply {
      put("error", exception.localizedMessage ?: exception.message ?: exception.toString())
      put("operationType", operationType)
      put("path", path ?: org.json.JSONObject.NULL)
      put(
        "authInfo",
        org.json.JSONObject().apply {
          put("userId", currentUser?.uid ?: org.json.JSONObject.NULL)
          put("email", currentUser?.email ?: org.json.JSONObject.NULL)
          put("emailVerified", currentUser?.isEmailVerified ?: false)
          put("isAnonymous", currentUser?.isAnonymous ?: false)
          put(
            "providerInfo",
            org.json.JSONArray().apply {
              currentUser?.providerData?.forEach { info ->
                put(
                  org.json.JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: org.json.JSONObject.NULL)
                    put("email", info.email ?: org.json.JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: org.json.JSONObject.NULL)
                  }
                )
              }
            }
          )
        }
      )
    }
    Log.e("FirestoreError", "Firestore Error: $payload", exception)
  }
}
