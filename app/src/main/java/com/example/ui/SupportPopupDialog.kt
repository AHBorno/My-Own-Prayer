package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AppLanguageHelper

@Composable
fun SupportPopupDialog(
  appLanguage: String,
  onSupportWorks: () -> Unit,
  onNotNow: () -> Unit,
  onNever: () -> Unit,
  onDismiss: () -> Unit
) {
  val uriHandler = LocalUriHandler.current

  AlertDialog(
    onDismissRequest = onNotNow,
    icon = {
      Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFFE11D48).copy(alpha = 0.15f),
        modifier = Modifier.size(56.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            tint = Color(0xFFE11D48),
            modifier = Modifier.size(28.dp)
          )
        }
      }
    },
    title = {
      Text(
        text = AppLanguageHelper.getString("support_popup_title", appLanguage),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = AppLanguageHelper.getString("support_popup_desc", appLanguage),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSupportWorks()
          try {
            uriHandler.openUri("https://www.supportkori.com/thequransite")
          } catch (_: Exception) {}
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFFE11D48),
          contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Icon(
          imageVector = Icons.Default.Favorite,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = AppLanguageHelper.getString("support_popup_btn_support", appLanguage),
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp
        )
      }
    },
    dismissButton = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onNotNow,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = AppLanguageHelper.getString("support_popup_btn_not_now", appLanguage),
            fontWeight = FontWeight.SemiBold
          )
        }
        TextButton(
          onClick = onNever,
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = AppLanguageHelper.getString("support_popup_btn_never", appLanguage),
            color = MaterialTheme.colorScheme.outline,
            fontWeight = FontWeight.Medium
          )
        }
      }
    },
    shape = RoundedCornerShape(24.dp)
  )
}
