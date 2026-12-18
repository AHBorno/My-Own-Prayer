package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.service.NotificationPriorityTileService
import com.example.util.AppLanguageHelper
import com.example.util.LocalPrayerManager
import com.example.util.MosqueFinderHelper
import com.example.util.TasbeehPreferences
import com.example.widget.HijriDateWidgetProvider
import kotlinx.coroutines.launch

private const val SETUP_PAGE_COUNT = 5

/**
 * Sliding First-Launch Setup & Welcome Screen.
 * Shown only on the very first launch of the app with 5 swipeable pages + Next / Back controls:
 * - Page 0: Welcome banner, App Version, & Preferred Language
 * - Page 1: Preferred Theme (System, Light, Dark)
 * - Page 2: Location (GPS) & Notification permissions
 * - Page 3: Optional Google Sign-In & Cloud Backup Sync (with Skip button)
 * - Page 4: Easy-to-use Home Screen Widgets showcase + Get Started
 */
@Composable
fun FirstLaunchSetupScreen(
  uiState: PrayerUiState,
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  onLanguageSelected: (String) -> Unit,
  onThemeSelected: (String) -> Unit,
  onRequestLocationPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRequestAllPermissions: () -> Unit,
  onSignInWithGoogle: () -> Unit = {},
  onCancelSignIn: () -> Unit = {},
  onSignOutCloud: () -> Unit = {},
  onResolveConflictUseCloud: () -> Unit = {},
  onResolveConflictUseLocal: () -> Unit = {},
  onDismissConflict: () -> Unit = {},
  onCompleteSetup: () -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = uiState.appLanguage
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { SETUP_PAGE_COUNT })
  val coroutineScope = rememberCoroutineScope()
  val isLastPage = pagerState.currentPage == SETUP_PAGE_COUNT - 1

  // Hardware/gesture back navigates to previous slide when not on the first page
  BackHandler(enabled = pagerState.currentPage > 0) {
    coroutineScope.launch {
      pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
    }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("first_launch_setup_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    topBar = {
      // Compact Top Header: Welcome Pill, Step Progress Dots, and App Version Badge
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
          .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          // Animated Page Indicator Dots
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("setup_page_indicators")
          ) {
            repeat(SETUP_PAGE_COUNT) { index ->
              val isSelected = pagerState.currentPage == index
              val pillWidth by animateDpAsState(
                targetValue = if (isSelected) 26.dp else 8.dp,
                animationSpec = spring(),
                label = "setup_dot_width"
              )
              val pillColor by animateColorAsState(
                targetValue = if (isSelected) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outlineVariant
                },
                label = "setup_dot_color"
              )
              Box(
                modifier = Modifier
                  .height(8.dp)
                  .width(pillWidth)
                  .clip(CircleShape)
                  .background(pillColor)
                  .clickable {
                    coroutineScope.launch {
                      pagerState.animateScrollToPage(index)
                    }
                  }
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = AppLanguageHelper.localizeNumbers("${pagerState.currentPage + 1}/$SETUP_PAGE_COUNT", lang),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          // Compact App Version Badge always visible in header
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.testTag("setup_app_version_badge")
          ) {
            Text(
              text = "v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }
        }
      }
    },
    bottomBar = {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 640.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (pagerState.currentPage > 0) {
              OutlinedButton(
                onClick = {
                  coroutineScope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                  }
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                  .height(52.dp)
                  .testTag("setup_back_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = AppLanguageHelper.getString("setup_back_btn", lang),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            Button(
              onClick = {
                if (isLastPage) {
                  onCompleteSetup()
                } else {
                  coroutineScope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(SETUP_PAGE_COUNT - 1))
                  }
                }
              },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
              ),
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag(if (isLastPage) "setup_get_started_button" else "setup_next_button")
            ) {
              Text(
                text = AppLanguageHelper.getString(
                  if (isLastPage) "setup_get_started_btn" else "setup_next_btn",
                  lang
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(8.dp))
              Icon(
                imageVector = if (isLastPage) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp)
          .testTag("setup_horizontal_pager")
      ) { page ->
        when (page) {
          0 -> SetupWelcomeAndLanguageSlide(
            lang = lang,
            onLanguageSelected = onLanguageSelected
          )
          1 -> SetupThemeSlide(
            lang = lang,
            currentTheme = uiState.appTheme,
            onThemeSelected = onThemeSelected
          )
          2 -> SetupPermissionsSlide(
            lang = lang,
            uiState = uiState,
            hasLocationPermission = hasLocationPermission,
            hasNotificationPermission = hasNotificationPermission,
            onRequestLocationPermission = onRequestLocationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onRequestAllPermissions = onRequestAllPermissions
          )
          3 -> SetupCloudSyncSlide(
            lang = lang,
            uiState = uiState,
            onSignInWithGoogle = onSignInWithGoogle,
            onCancelSignIn = onCancelSignIn,
            onSignOut = onSignOutCloud,
            onSkip = {
              coroutineScope.launch {
                pagerState.animateScrollToPage(4)
              }
            }
          )
          else -> SetupWidgetsSlide(
            lang = lang
          )
        }
      }
    }
  }

  val conflict = uiState.cloudSync.conflictData
  if (conflict != null) {
    CloudBackupConflictDialog(
      appLanguage = lang,
      conflictData = conflict,
      isBusy = uiState.cloudSync.isSyncBusy,
      onUseCloudBackup = onResolveConflictUseCloud,
      onUploadCurrentDevice = onResolveConflictUseLocal,
      onDismiss = onDismissConflict
    )
  }
}

@Composable
private fun SetupWelcomeAndLanguageSlide(
  lang: String,
  onLanguageSelected: (String) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Hero Welcome Banner + App Version
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isLightTheme = remember(surfaceColor) { surfaceColor.luminance() >= 0.5f }
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (isLightTheme) Color.White else Color(0xFF031F16)
      ),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_hero_card")
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        HeroPrayerCardMosqueBackground(
          isForbidden = false,
          isLightTheme = isLightTheme,
          modifier = Modifier.matchParentSize()
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = if (isLightTheme) {
              Color(0x12000000)
            } else {
              Color(0xFF065F46).copy(alpha = 0.85f)
            },
            border = BorderStroke(
              1.dp,
              if (isLightTheme) {
                Color(0xFF10B981).copy(alpha = 0.50f)
              } else {
                Color(0xFF34D399).copy(alpha = 0.5f)
              }
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_mosque),
                contentDescription = null,
                tint = if (isLightTheme) Color(0xFF059669) else Color(0xFF6EE7B7),
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = AppLanguageHelper.getString("setup_welcome_badge", lang),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLightTheme) Color(0xFF0F172A) else Color(0xFFECFDF5)
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Text(
            text = "My Own Prayer",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (isLightTheme) Color(0xFF0F172A) else Color.White
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = AppLanguageHelper.getString("setup_welcome_subtitle", lang),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isLightTheme) Color(0xFF334155) else Color(0xFFD1FAE5),
            lineHeight = 20.sp
          )
        }
      }
    }

    // Step 1: Preferred Language Selector
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_language_card")
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        SetupSlideHeader(
          icon = Icons.Default.Translate,
          title = AppLanguageHelper.getString("setup_step_1_title", lang),
          subtitle = AppLanguageHelper.getString("setup_step_1_sub", lang)
        )

        Spacer(modifier = Modifier.height(14.dp))

        val languages = listOf(
          Triple(AppLanguageHelper.LANG_EN, "English", "English"),
          Triple(AppLanguageHelper.LANG_BN, "বাংলা", "Bengali"),
          Triple(AppLanguageHelper.LANG_AR, "العربية", "Arabic")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          languages.forEach { (code, title, sub) ->
            val isSelected = lang == code
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surface
              },
              border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onLanguageSelected(code) }
                .testTag("setup_lang_$code")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    }
                  )
                  Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    }
                  )
                }

                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(15.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SetupThemeSlide(
  lang: String,
  currentTheme: String,
  onThemeSelected: (String) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_theme_card")
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        SetupSlideHeader(
          icon = Icons.Default.Palette,
          title = AppLanguageHelper.getString("setup_step_2_title", lang),
          subtitle = AppLanguageHelper.getString("setup_step_2_sub", lang)
        )

        Spacer(modifier = Modifier.height(16.dp))

        val themes = listOf(
          Triple(
            "system",
            AppLanguageHelper.getString("system_theme", lang),
            Pair(AppLanguageHelper.getString("setup_theme_system_desc", lang), Icons.Default.SettingsBrightness)
          ),
          Triple(
            "light",
            AppLanguageHelper.getString("light_theme", lang),
            Pair(AppLanguageHelper.getString("setup_theme_light_desc", lang), Icons.Default.LightMode)
          ),
          Triple(
            "dark",
            AppLanguageHelper.getString("dark_theme", lang),
            Pair(AppLanguageHelper.getString("setup_theme_dark_desc", lang), Icons.Default.DarkMode)
          )
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          themes.forEach { (mode, title, descAndIcon) ->
            val (desc, icon) = descAndIcon
            val isSelected = currentTheme == mode
            val (originModifier, triggerThemeClick) = rememberThemeButtonOriginAndTrigger(
              themeMode = mode,
              onThemeSelected = onThemeSelected
            )
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surface
              },
              border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .then(originModifier)
                .clip(RoundedCornerShape(16.dp))
                .clickable { triggerThemeClick() }
                .testTag("setup_theme_$mode")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      when (mode) {
                        "dark" -> Color(0xFF0F172A)
                        "light" -> Color(0xFFF8FAFC)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                      }
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when (mode) {
                      "dark" -> Color(0xFF34D399)
                      "light" -> Color(0xFFD97706)
                      else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(24.dp)
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    }
                  )
                  Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(15.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SetupPermissionsSlide(
  lang: String,
  uiState: PrayerUiState,
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  onRequestLocationPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRequestAllPermissions: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_permissions_card")
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        SetupSlideHeader(
          icon = Icons.Default.MyLocation,
          title = AppLanguageHelper.getString("setup_step_3_title", lang),
          subtitle = AppLanguageHelper.getString("setup_step_3_sub", lang)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. Location Permission Row
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            1.dp,
            if (hasLocationPermission) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                if (uiState.isDetectingLocation) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                  )
                } else {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = AppLanguageHelper.getString("setup_loc_perm_title", lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = AppLanguageHelper.getString("setup_loc_perm_desc", lang),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasLocationPermission) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "📍 ${uiState.currentCity.name}, ${uiState.currentCity.country}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (hasLocationPermission) {
              PermissionGrantedChip(lang = lang)
            } else {
              Button(
                onClick = onRequestLocationPermission,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("setup_allow_location_btn")
              ) {
                Text(
                  text = AppLanguageHelper.getString("setup_allow_btn", lang),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Notification Permission Row
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            1.dp,
            if (hasNotificationPermission) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = AppLanguageHelper.getString("setup_notif_perm_title", lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = AppLanguageHelper.getString("setup_notif_perm_desc", lang),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (hasNotificationPermission) {
              PermissionGrantedChip(lang = lang)
            } else {
              Button(
                onClick = onRequestNotificationPermission,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("setup_allow_notification_btn")
              ) {
                Text(
                  text = AppLanguageHelper.getString("setup_allow_btn", lang),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        if (!hasLocationPermission && !hasNotificationPermission) {
          Spacer(modifier = Modifier.height(14.dp))
          OutlinedButton(
            onClick = onRequestAllPermissions,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("setup_allow_all_permissions_btn")
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = AppLanguageHelper.getString("setup_allow_all_perms", lang),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SetupCloudSyncSlide(
  lang: String,
  uiState: PrayerUiState,
  onSignInWithGoogle: () -> Unit,
  onCancelSignIn: () -> Unit,
  onSignOut: () -> Unit,
  onSkip: () -> Unit
) {
  val cloudSync = uiState.cloudSync
  val busy = cloudSync.isAuthBusy || cloudSync.isSyncBusy

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_cloud_sync_card")
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        SetupSlideHeader(
          icon = Icons.Default.CloudSync,
          title = AppLanguageHelper.getString("setup_cloud_title", lang),
          subtitle = AppLanguageHelper.getString("setup_cloud_sub", lang)
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = AppLanguageHelper.getString("setup_cloud_what_syncs", lang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 19.sp,
            modifier = Modifier.padding(14.dp)
          )
        }

        if (!cloudSync.errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = cloudSync.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            }
          }
        }

        if (!cloudSync.isSignedIn) {
          Button(
            onClick = onSignInWithGoogle,
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("setup_google_sign_in_button")
          ) {
            if (busy) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = if (cloudSync.isAuthBusy) {
                  cloudSync.authStageMessage?.takeIf { it.isNotBlank() }
                    ?: AppLanguageHelper.getString("signing_in", lang)
                } else {
                  AppLanguageHelper.getString("syncing_cloud", lang)
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            } else {
              Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = AppLanguageHelper.getString("google_sign_in_btn", lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (cloudSync.isAuthBusy) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
              MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
              1.dp,
              if (cloudSync.isAuthBusy) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("setup_sign_in_background_hint")
          ) {
            Text(
              text = AppLanguageHelper.getString("sign_in_background_hint", lang),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = if (cloudSync.isAuthBusy) FontWeight.SemiBold else FontWeight.Normal,
              color = if (cloudSync.isAuthBusy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 18.sp,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
          }

          if (cloudSync.isAuthBusy) {
            TextButton(
              onClick = onCancelSignIn,
              modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .height(48.dp)
                .testTag("setup_cancel_sign_in_button")
            ) {
              Text(
                text = AppLanguageHelper.getString("cancel_btn", lang),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          OutlinedButton(
            onClick = onSkip,
            enabled = true,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("setup_skip_login_button")
          ) {
            Text(
              text = AppLanguageHelper.getString("skip_login_btn", lang),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.CloudDone,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cloudSync.displayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                  if (!cloudSync.email.isNullOrBlank()) {
                    Text(
                      text = cloudSync.email,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                  }
                }
              }

              Text(
                text = if (cloudSync.isSyncBusy) {
                  AppLanguageHelper.getString("syncing_cloud", lang)
                } else {
                  AppLanguageHelper.getString("cloud_status_synced", lang)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
              )

              TextButton(
                onClick = onSignOut,
                enabled = !busy,
                modifier = Modifier
                  .align(Alignment.End)
                  .height(48.dp)
                  .testTag("setup_cloud_sign_out_btn")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Logout,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = AppLanguageHelper.getString("cloud_sign_out", lang),
                  color = MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SetupWidgetsSlide(
  lang: String
) {
  val context = LocalContext.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("setup_widgets_card")
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        SetupSlideHeader(
          icon = Icons.Default.Widgets,
          title = AppLanguageHelper.getString("setup_step_5_title", lang),
          subtitle = AppLanguageHelper.getString("setup_step_4_sub", lang)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Widget 1: Local Mosque Timings Widget
        SetupWidgetShowcaseCard(
          iconRes = R.drawable.ic_mosque,
          title = AppLanguageHelper.getString("setup_widget_1_title", lang),
          description = AppLanguageHelper.getString("setup_widget_1_desc", lang),
          buttonText = AppLanguageHelper.getString("add_widget", lang),
          testTag = "setup_add_local_prayer_widget_btn",
          onAddWidget = {
            val pinned = LocalPrayerManager.requestPinWidget(context)
            val msgKey = if (pinned) "widget_added_success" else "local_widget_manual_guide"
            Toast.makeText(
              context,
              AppLanguageHelper.getString(msgKey, lang),
              Toast.LENGTH_LONG
            ).show()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Widget 2: Digital Tasbeeh Counter Widget
        SetupWidgetShowcaseCard(
          iconRes = R.drawable.ic_tasbeeh,
          title = AppLanguageHelper.getString("setup_widget_2_title", lang),
          description = AppLanguageHelper.getString("setup_widget_2_desc", lang),
          buttonText = AppLanguageHelper.getString("add_widget", lang),
          testTag = "setup_add_tasbeeh_widget_btn",
          onAddWidget = {
            val pinned = TasbeehPreferences.requestPinWidget(context)
            val msgKey = if (pinned) "widget_added_success" else "widget_manual_guide"
            Toast.makeText(
              context,
              AppLanguageHelper.getString(msgKey, lang),
              Toast.LENGTH_LONG
            ).show()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Widget 3: Nearby Mosque Finder Widget
        SetupWidgetShowcaseCard(
          iconRes = R.drawable.ic_mosque,
          title = AppLanguageHelper.getString("setup_widget_3_title", lang),
          description = AppLanguageHelper.getString("setup_widget_3_desc", lang),
          buttonText = AppLanguageHelper.getString("add_widget", lang),
          testTag = "setup_add_mosque_finder_widget_btn",
          onAddWidget = {
            val pinned = MosqueFinderHelper.pinMosqueFinderWidget(context)
            val msgKey = if (pinned) "mosque_widget_pinned_success" else "widget_manual_guide"
            Toast.makeText(
              context,
              AppLanguageHelper.getString(msgKey, lang),
              Toast.LENGTH_LONG
            ).show()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Widget 4: Customizable Hijri Date Widget
        SetupWidgetShowcaseCard(
          iconRes = R.drawable.ic_hijri_calendar,
          title = AppLanguageHelper.getString("setup_widget_4_title", lang),
          description = AppLanguageHelper.getString("setup_widget_4_desc", lang),
          buttonText = AppLanguageHelper.getString("add_widget", lang),
          testTag = "setup_add_hijri_widget_btn",
          onAddWidget = {
            val pinned = HijriDateWidgetProvider.requestPinWidget(context)
            val msgKey = if (pinned) "widget_added_success" else "hijri_widget_manual_guide"
            Toast.makeText(
              context,
              AppLanguageHelper.getString(msgKey, lang),
              Toast.LENGTH_LONG
            ).show()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Settings Panel Tile: Notification Priority
        SetupWidgetShowcaseCard(
          iconRes = R.drawable.ic_qs_priority_high,
          title = AppLanguageHelper.getString("setup_qs_tile_title", lang),
          description = AppLanguageHelper.getString("setup_qs_tile_desc", lang),
          buttonText = AppLanguageHelper.getString("setup_add_qs_tile_btn", lang),
          testTag = "setup_add_qs_tile_btn",
          buttonIcon = Icons.Default.NotificationsActive,
          onAddWidget = {
            NotificationPriorityTileService.requestAddTile(context, lang)
          }
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = AppLanguageHelper.getString("setup_widget_how_to_tip", lang),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Medium,
          lineHeight = 18.sp
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SetupSlideHeader(
  icon: ImageVector,
  title: String,
  subtitle: String
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(40.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp)
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun PermissionGrantedChip(lang: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.primaryContainer
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = AppLanguageHelper.getString("setup_perm_granted", lang),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}

@Composable
private fun SetupWidgetShowcaseCard(
  iconRes: Int,
  title: String,
  description: String,
  buttonText: String,
  testTag: String,
  buttonIcon: ImageVector = Icons.Default.Widgets,
  onAddWidget: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 18.sp
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onAddWidget,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag(testTag)
      ) {
        Icon(
          imageVector = buttonIcon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = buttonText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 2
        )
      }
    }
  }
}
