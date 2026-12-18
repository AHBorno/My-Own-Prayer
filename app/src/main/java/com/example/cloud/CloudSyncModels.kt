package com.example.cloud

import androidx.compose.runtime.Immutable
import com.example.util.AppLanguageHelper
import com.example.util.HijriWidgetDateStyle
import com.example.util.HijriWidgetStyleConfig

@Immutable
data class TasbeehCloudCounts(
  val currentCount: Int = 0,
  val totalCount: Long = 0L,
  val roundCount: Int = 0
)

@Immutable
data class CloudBackupSnapshot(
  val uid: String,
  val email: String,
  val displayName: String,
  val enabledPrayers: Set<String>,
  val enabledForbiddenTimes: Set<String>,
  val localTimings: Map<String, String>,
  val localEnabled: Map<String, Boolean>,
  val localLastUpdatedMillis: Long,
  val updatedAtMillis: Long,
  val createdAtMillis: Long,
  val hijriWidget: HijriWidgetStyleConfig? = null,
  val tasbeeh: TasbeehCloudCounts? = null,
  val lastDeviceId: String = "",
  val lastDeviceName: String = "",
  val overwriteEpoch: Int = 0
)

@Immutable
data class CloudBackupSummary(
  val enabledFardCount: Int = 0,
  val enabledNawafilCount: Int = 0,
  val enabledForbiddenCount: Int = 0,
  val localTimingsCount: Int = 0,
  val localTogglesEnabledCount: Int = 0,
  val tasbeehCount: Int = 0,
  val tasbeehTotal: Long = 0L,
  val tasbeehRounds: Int = 0,
  val deviceName: String = "",
  val updatedAtMillis: Long = 0L,
  val enabledPrayers: Set<String> = emptySet(),
  val enabledForbiddenTimes: Set<String> = emptySet(),
  val localTimings: Map<String, String> = emptyMap(),
  val localEnabled: Map<String, Boolean> = emptyMap()
)

@Immutable
data class CloudSyncConflictData(
  val uid: String,
  val email: String,
  val displayName: String,
  val localSummary: CloudBackupSummary,
  val cloudSummary: CloudBackupSummary,
  val cloudSnapshot: CloudBackupSnapshot
)

@Immutable
data class CloudSyncUiState(
  val isSignedIn: Boolean = false,
  val uid: String? = null,
  val email: String? = null,
  val displayName: String? = null,
  val isAuthBusy: Boolean = false,
  val authStageMessage: String? = null,
  val isSyncBusy: Boolean = false,
  val hasPendingOfflineChanges: Boolean = false,
  val lastCloudSyncMillis: Long = 0L,
  val errorMessage: String? = null,
  val conflictData: CloudSyncConflictData? = null
)

object CloudSyncSchema {
  val FARD_PRAYERS = setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
  val NAWAFIL_PRAYERS = setOf("Ishraq", "Duha", "Tahajjud")
  val ALL_PRAYERS = FARD_PRAYERS + NAWAFIL_PRAYERS
  val ALL_FORBIDDEN_TIMES = setOf(
    "Sunrise Transition",
    "Midday Solar Zenith",
    "Sunset Transition"
  )
  val ALLOWED_WIDGET_STYLES = HijriWidgetDateStyle.entries.map { it.id }.toSet()
  val ALLOWED_WIDGET_LANGUAGES = setOf(
    AppLanguageHelper.LANG_EN,
    AppLanguageHelper.LANG_BN,
    AppLanguageHelper.LANG_AR
  )
  val TIME_24H_REGEX = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

  fun buildSummary(
    enabledPrayers: Set<String>,
    enabledForbiddenTimes: Set<String>,
    localTimings: Map<String, String>,
    localEnabled: Map<String, Boolean>,
    updatedAtMillis: Long,
    tasbeeh: TasbeehCloudCounts? = null,
    deviceName: String = ""
  ): CloudBackupSummary {
    val fardCount = enabledPrayers.count { it in FARD_PRAYERS }
    val nawafilCount = enabledPrayers.count { it in NAWAFIL_PRAYERS }
    val forbiddenCount = enabledForbiddenTimes.count { it in ALL_FORBIDDEN_TIMES }
    val timingsCount = localTimings.count { (k, v) -> k in FARD_PRAYERS && v.isNotBlank() }
    val enabledLocalCount = localTimings.count { (k, v) ->
      k in FARD_PRAYERS && v.isNotBlank() && (localEnabled[k] == true)
    }
    return CloudBackupSummary(
      enabledFardCount = fardCount,
      enabledNawafilCount = nawafilCount,
      enabledForbiddenCount = forbiddenCount,
      localTimingsCount = timingsCount,
      localTogglesEnabledCount = enabledLocalCount,
      tasbeehCount = (tasbeeh?.currentCount ?: 0).coerceAtLeast(0),
      tasbeehTotal = (tasbeeh?.totalCount ?: 0L).coerceAtLeast(0L),
      tasbeehRounds = (tasbeeh?.roundCount ?: 0).coerceAtLeast(0),
      deviceName = deviceName,
      updatedAtMillis = updatedAtMillis,
      enabledPrayers = enabledPrayers,
      enabledForbiddenTimes = enabledForbiddenTimes,
      localTimings = localTimings,
      localEnabled = localEnabled
    )
  }
}
