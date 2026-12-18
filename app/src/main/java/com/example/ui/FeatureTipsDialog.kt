package com.example.ui

import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.AppLanguageHelper
import com.example.util.FeatureNotificationHelper
import com.example.util.FeatureTip

@Composable
fun FeatureTipsDialog(
  currentLanguage: String,
  onDismiss: () -> Unit,
  onOpenFeature: (String) -> Unit,
  onTriggerTip: (Int) -> Unit,
  onTriggerNextDailyTip: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  var tipsEnabled by remember {
    mutableStateOf(FeatureNotificationHelper.isTipsEnabled(context))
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
      modifier = modifier
        .fillMaxWidth(if (isLandscape) 0.85f else 0.95f)
        .widthIn(max = 560.dp)
        .fillMaxHeight(if (isLandscape) 0.94f else 0.90f)
        .clip(RoundedCornerShape(24.dp)),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  Color(0xFF064E3B),
                  Color(0xFF047857),
                  Color(0xFF059669)
                )
              )
            )
            .padding(horizontal = 20.dp, vertical = if (isLandscape) 10.dp else 20.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.TipsAndUpdates,
                  contentDescription = null,
                  tint = Color(0xFFFDE047),
                  modifier = Modifier.size(24.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = when (currentLanguage) {
                    AppLanguageHelper.LANG_BN -> "অ্যাপ ফিচার ও নোটিফিকেশন"
                    AppLanguageHelper.LANG_AR -> "ميزات التطبيق وإشعاراته اليومية"
                    else -> "App Features & Daily Tips"
                  },
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
                val totalFeatures = FeatureNotificationHelper.FEATURES.size
                val localizedCount = AppLanguageHelper.localizeNumbers(totalFeatures.toString(), currentLanguage)
                Text(
                  text = when (currentLanguage) {
                    AppLanguageHelper.LANG_BN -> "প্রতিদিন ১টি ফিচার নোটিফিকেশন • মোট ${localizedCount}টি ফিচার"
                    AppLanguageHelper.LANG_AR -> "إشعار يومي بميزة من ميزات التطبيق ($localizedCount ميزة)"
                    else -> "1 notification per day • $totalFeatures unique features"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFD1FAE5)
                )
              }
            }

            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }

        // Tips Daily Toggle & Quick Actions
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          ),
          shape = RoundedCornerShape(16.dp)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = when (currentLanguage) {
                    AppLanguageHelper.LANG_BN -> "দৈনিক ফিচার ডিসকভারি নোটিফিকেশন"
                    AppLanguageHelper.LANG_AR -> "تفعيل التنبيه اليومي بميزات التطبيق"
                    else -> "Daily Feature Discovery Tips"
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                  text = when (currentLanguage) {
                    AppLanguageHelper.LANG_BN -> "প্রতিদিন দুপুর ২টায় একটি করে ফিচারের নোটিফিকেশন পাবেন"
                    AppLanguageHelper.LANG_AR -> "إشعار يومي في الساعة ٢ ظهراً لاكتشاف التطبيق"
                    else -> "Sent once daily at 2:00 PM to help you get the most out of the app"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Switch(
                checked = tipsEnabled,
                onCheckedChange = { isChecked ->
                  tipsEnabled = isChecked
                  FeatureNotificationHelper.setTipsEnabled(context, isChecked)
                  Toast.makeText(
                    context,
                    if (isChecked) "Daily feature tips enabled" else "Daily feature tips disabled",
                    Toast.LENGTH_SHORT
                  ).show()
                },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = MaterialTheme.colorScheme.primary,
                  checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                )
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
              onClick = onTriggerNextDailyTip,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("send_next_feature_tip_btn"),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
              ),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = when (currentLanguage) {
                  AppLanguageHelper.LANG_BN -> "পরবর্তী ফিচার নোটিফিকেশন এখনই পাঠান"
                  AppLanguageHelper.LANG_AR -> "إرسال الإشعار التالي الآن للتجربة"
                  else -> "Send Next Daily Feature Tip Now"
                },
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // List of 7 Features
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          itemsIndexed(FeatureNotificationHelper.FEATURES) { index, tip ->
            FeatureTipCard(
              index = index,
              tip = tip,
              lang = currentLanguage,
              onOpenFeature = { onOpenFeature(tip.featureKey) },
              onSendNotification = { onTriggerTip(index) }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FeatureTipCard(
  index: Int,
  tip: FeatureTip,
  lang: String,
  onOpenFeature: () -> Unit,
  onSendNotification: () -> Unit,
  modifier: Modifier = Modifier
) {
  val title = when (lang) {
    AppLanguageHelper.LANG_BN -> tip.titleBn
    AppLanguageHelper.LANG_AR -> tip.titleAr
    else -> tip.titleEn
  }

  val body = when (lang) {
    AppLanguageHelper.LANG_BN -> tip.bodyBn
    AppLanguageHelper.LANG_AR -> tip.bodyAr
    else -> tip.bodyEn
  }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ),
    border = androidx.compose.foundation.BorderStroke(
      1.dp,
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = tip.iconEmoji,
              fontSize = 20.sp
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Day ${index + 1} Tip",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 20.sp
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onSendNotification,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = when (lang) {
              AppLanguageHelper.LANG_BN -> "নোটিফিকেশন টেস্ট"
              AppLanguageHelper.LANG_AR -> "تجربة الإشعار"
              else -> "Test Notification"
            },
            style = MaterialTheme.typography.labelMedium
          )
        }

        Button(
          onClick = onOpenFeature,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (tip.featureKey == "SUPPORT_WORKS") Color(0xFFE11D48) else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (tip.featureKey == "SUPPORT_WORKS") Color.White else MaterialTheme.colorScheme.onSecondaryContainer
          )
        ) {
          Text(
            text = if (tip.featureKey == "SUPPORT_WORKS") {
              when (lang) {
                AppLanguageHelper.LANG_BN -> "সাপোর্ট করুন"
                AppLanguageHelper.LANG_AR -> "ادعمنا الآن"
                else -> "Support Now"
              }
            } else {
              when (lang) {
                AppLanguageHelper.LANG_BN -> "ফিচারটি খুলুন"
                AppLanguageHelper.LANG_AR -> "فتح الميزة"
                else -> "Open Feature"
              }
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = if (tip.featureKey == "SUPPORT_WORKS") Icons.Default.Favorite else Icons.Default.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(14.dp)
          )
        }
      }
    }
  }
}
