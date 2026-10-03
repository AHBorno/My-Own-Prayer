package com.example.ui

import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.util.AppLanguageHelper
import com.example.util.MosqueFinderHelper

@Composable
fun MosqueFinderDialog(
  appLanguage: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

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
        // Top Header Banner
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
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  painter = painterResource(id = R.drawable.ic_mosque),
                  contentDescription = null,
                  tint = Color(0xFFFDE047),
                  modifier = Modifier.size(26.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = AppLanguageHelper.getString("mosque_finder", appLanguage),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
                Text(
                  text = AppLanguageHelper.getString("mosque_finder_sub", appLanguage),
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

        // Content Action Cards
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // 1. Find Nearby Mosques Card
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              ),
              border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              )
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.LocationOn,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = AppLanguageHelper.getString("find_nearby_mosques", appLanguage),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = "Google Maps • Live Search",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = AppLanguageHelper.getString("find_nearby_mosques_sub", appLanguage),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                  onClick = {
                    MosqueFinderHelper.openNearbyMosques(context)
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_nearby_mosques_maps"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                  ),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Directions,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = AppLanguageHelper.getString("open_in_maps", appLanguage),
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          // 2. Download Offline Maps Card
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              ),
              border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
              )
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.CloudDownload,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = AppLanguageHelper.getString("download_offline_maps", appLanguage),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = when (appLanguage) {
                        "bn" -> "ইন্টারনেট ছাড়া ব্যবহার করুন"
                        "ar" -> "الاستخدام بدون اتصال بالإنترنت"
                        else -> "Works Offline & While Traveling"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.secondary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = AppLanguageHelper.getString("download_offline_maps_sub", appLanguage),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Step-by-step guidance box - Bright & High Contrast
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                  border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier = Modifier
                          .size(24.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = "★",
                          color = MaterialTheme.colorScheme.onPrimary,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold
                        )
                      }
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = when (appLanguage) {
                          "bn" -> "অফলাইন ম্যাপ ডাউনলোডের ৩টি সহজ ধাপ:"
                          "ar" -> "٣ خطوات سهلة لتنزيل الخرائط للاستخدام بدون إنترنت:"
                          else -> "3 Easy Steps to Download Offline Maps:"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                      )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val steps = when (appLanguage) {
                      "bn" -> listOf(
                        "১. নিচের 'ম্যাপ খুলুন' বাটনে চাপ দিয়ে Google Maps খুলুন।",
                        "২. উপরে ডানপাশে আপনার প্রোফাইল ছবিতে ট্যাপ করে 'Offline maps' নির্বাচন করুন।",
                        "৩. 'SELECT YOUR OWN MAP' এ চাপ দিয়ে আপনার এলাকা চিহ্নিত করে Download করুন।"
                      )
                      "ar" -> listOf(
                        "١. اضغط على زر 'فتح تطبيق الخرائط' أدناه لفتح خرائط Google.",
                        "٢. اضغط على صورة ملفك الشخصي أعلى الشاشة ثم اختر 'الخرائط المتوفرة بلا اتصال'.",
                        "٣. اختر 'تحديد خريطتك' ثم حدد مدينتك واضغط تنزيل."
                      )
                      else -> listOf(
                        "1. Tap 'Open Maps' below to launch Google Maps.",
                        "2. Tap your profile picture at top-right ➜ select 'Offline maps'.",
                        "3. Tap 'SELECT YOUR OWN MAP', select your city area, and tap Download."
                      )
                    }

                    steps.forEach { stepText ->
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.Top
                      ) {
                        Text(
                          text = stepText,
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          fontWeight = FontWeight.Medium,
                          lineHeight = 20.sp
                        )
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                  onClick = {
                    MosqueFinderHelper.openOfflineMaps(context)
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_offline_maps_section"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                  ),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = AppLanguageHelper.getString("open_maps", appLanguage),
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          // 3. Mosque Finder Home Screen Widget Card
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
              ),
              border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
              )
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.Widgets,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.tertiary,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = AppLanguageHelper.getString("add_mosque_widget", appLanguage),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = when (appLanguage) {
                        "bn" -> "১-ক্লিকে ম্যাপে কাছের মসজিদ সন্ধান"
                        "ar" -> "البحث عن المساجد بنقرة واحدة من الشاشة الرئيسية"
                        else -> "1-Tap Home Screen Instant Finder"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.tertiary,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = AppLanguageHelper.getString("add_mosque_widget_sub", appLanguage),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                  onClick = {
                    val pinned = MosqueFinderHelper.pinMosqueFinderWidget(context)
                    if (pinned) {
                      Toast.makeText(
                        context,
                        AppLanguageHelper.getString("mosque_widget_pinned_success", appLanguage),
                        Toast.LENGTH_LONG
                      ).show()
                    } else {
                      Toast.makeText(
                        context,
                        AppLanguageHelper.getString("widget_manual_guide", appLanguage),
                        Toast.LENGTH_LONG
                      ).show()
                    }
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_pin_mosque_widget"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                  ),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = AppLanguageHelper.getString("add_widget_btn", appLanguage),
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
