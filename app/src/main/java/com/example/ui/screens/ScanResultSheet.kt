package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ParsedQrContent
import com.example.model.QrType
import com.example.ui.components.qrPressFeedback
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.appStrings
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanResultSheet(
  result: ParsedQrContent,
  language: AppLanguage,
  onSaveResult: () -> Unit,
  onToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val context = LocalContext.current
  val isKhmer = language == AppLanguage.KHMER
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = palette.card,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 8.dp)
          .size(width = 40.dp, height = 5.dp)
          .clip(CircleShape)
          .background(palette.line),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Type Header
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(result.detectedType.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = result.detectedType.label(isKhmer),
            color = palette.accent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = result.title,
            color = palette.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }

      // Suspicious URL Warning (without claiming link is safe or unsafe)
      if (result.urlAnalysis?.isSuspicious == true) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.warning.copy(alpha = 0.14f))
            .border(1.dp, palette.warning.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.suspiciousUrlTitle, color = palette.warning, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          }
          Text(strings.suspiciousUrlDesc, color = palette.text.copy(alpha = 0.9f), fontSize = 12.5.sp)
          result.urlAnalysis.reasons.forEach { reason ->
            Text("• $reason", color = palette.text.copy(alpha = 0.8f), fontSize = 12.sp)
          }
        }
      }

      // Parsed Details Card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.background,
        border = qrCardBorder(),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          result.summaryLines.forEach { (k, v) ->
            Column {
              Text(k, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
              Text(v, color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            }
          }
          if (result.summaryLines.size > 1 || result.summaryLines.firstOrNull()?.second != result.rawPayload) {
            Spacer(Modifier.height(4.dp))
            Text("Raw payload", color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            val previewPayload = if (result.rawPayload.length > 1500) {
              result.rawPayload.take(1500) + "…"
            } else {
              result.rawPayload
            }
            Text(previewPayload, color = palette.muted, fontSize = 12.sp)
          }
        }
      }

      // Primary contextual action(s)
      when (result.detectedType) {
        QrType.WEBSITE, QrType.APP, QrType.FILE,
        QrType.FACEBOOK, QrType.INSTAGRAM, QrType.TIKTOK,
        QrType.YOUTUBE, QrType.LINKEDIN, QrType.X_TWITTER,
        QrType.WHATSAPP, QrType.TELEGRAM, QrType.PAYMENT -> {
          ResultActionButton(
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            label = if (result.detectedType == QrType.PAYMENT) "Open payment link" else "Open link",
            isPrimary = true,
            onClick = {
              try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.rawPayload)))
              } catch (_: Exception) {
                onToast("No app found to open this link")
              }
            },
            modifier = Modifier.testTag("result_open_url"),
          )
        }

        QrType.WIFI -> {
          ResultActionButton(
            icon = Icons.Rounded.Wifi,
            label = "Connect / Open Wi-Fi Settings",
            isPrimary = true,
            onClick = {
              val pass = result.wifiPassword.orEmpty()
              if (pass.isNotEmpty()) {
                copyText(context, "Wi-Fi Password", pass)
              }
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !result.wifiSsid.isNullOrBlank()) {
                try {
                  val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
                  val builder = WifiNetworkSuggestion.Builder().setSsid(result.wifiSsid)
                  if (pass.isNotEmpty()) builder.setWpa2Passphrase(pass)
                  wifiManager.addNetworkSuggestions(listOf(builder.build()))
                } catch (_: Exception) {
                }
              }
              try {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                onToast(if (pass.isNotEmpty()) "Password copied — select ${result.wifiSsid}" else "Opening Wi-Fi settings")
              } catch (_: Exception) {
                onToast("Password copied")
              }
            },
          )
        }

        QrType.CONTACT -> {
          ResultActionButton(
            icon = Icons.Rounded.PersonAdd,
            label = "Save to Contacts",
            isPrimary = true,
            onClick = {
              val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                result.contactName?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
                result.contactPhone?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
                result.contactEmail?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
                result.contactOrg?.let { putExtra(ContactsContract.Intents.Insert.COMPANY, it) }
              }
              try {
                context.startActivity(intent)
              } catch (_: Exception) {
                onToast("Contacts app unavailable")
              }
            },
          )
        }

        QrType.PHONE -> {
          ResultActionButton(
            icon = Icons.Rounded.Call,
            label = "Dial ${result.phoneNumber.orEmpty()}",
            isPrimary = true,
            onClick = {
              try {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${result.phoneNumber.orEmpty()}")))
              } catch (_: Exception) {
                onToast("Phone app unavailable")
              }
            },
          )
        }

        QrType.SMS -> {
          ResultActionButton(
            icon = Icons.Rounded.Sms,
            label = "Open Messaging App",
            isPrimary = true,
            onClick = {
              val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${result.phoneNumber.orEmpty()}")).apply {
                putExtra("sms_body", result.smsMessage.orEmpty())
              }
              try {
                context.startActivity(intent)
              } catch (_: Exception) {
                onToast("Messaging app unavailable")
              }
            },
          )
        }

        QrType.EMAIL -> {
          ResultActionButton(
            icon = Icons.Rounded.Email,
            label = "Open Email App",
            isPrimary = true,
            onClick = {
              try {
                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(result.rawPayload)))
              } catch (_: Exception) {
                onToast("Email app unavailable")
              }
            },
          )
        }

        QrType.LOCATION -> {
          ResultActionButton(
            icon = Icons.Rounded.LocationOn,
            label = "Open in Maps",
            isPrimary = true,
            onClick = {
              try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.rawPayload)))
              } catch (_: Exception) {
                onToast("Maps app unavailable")
              }
            },
          )
        }

        else -> Unit
      }

      // Secondary row: Copy, Share, Save
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ResultActionButton(
          icon = Icons.Rounded.ContentCopy,
          label = strings.copy,
          isPrimary = false,
          onClick = {
            copyText(context, "QR Content", result.rawPayload)
            onToast("Copied to clipboard")
          },
          modifier = Modifier.weight(1f),
        )
        ResultActionButton(
          icon = Icons.Rounded.Share,
          label = strings.share,
          isPrimary = false,
          onClick = {
            try {
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, result.rawPayload)
              }
              val chooser = Intent.createChooser(intent, strings.share)
              if (context !is android.app.Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(chooser)
            } catch (_: Exception) {
              onToast("No app found to share content")
            }
          },
          modifier = Modifier.weight(1f),
        )
        ResultActionButton(
          icon = Icons.Rounded.BookmarkAdd,
          label = strings.saveToHistory,
          isPrimary = false,
          onClick = onSaveResult,
          modifier = Modifier.weight(1f).testTag("result_save_btn"),
        )
      }
    }
  }
}

@Composable
private fun ResultActionButton(
  icon: ImageVector,
  label: String,
  isPrimary: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(46.dp)
      .clip(CircleShape)
      .background(if (isPrimary) palette.accent else palette.background)
      .qrPressFeedback(onClick)
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = null, tint = if (isPrimary) Color.White else palette.text, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(6.dp))
    Text(
      text = label,
      color = if (isPrimary) Color.White else palette.text,
      fontSize = 13.5.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

fun copyText(context: Context, label: String, text: String) {
  try {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
  } catch (_: Exception) {
  }
}
