package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

enum class QrType(
  val labelEn: String,
  val labelKm: String,
  val icon: ImageVector,
) {
  WEBSITE("Website", "គេហទំព័រ", Icons.Rounded.Language),
  WIFI("Wi-Fi", "វ៉ាយហ្វាយ", Icons.Rounded.Wifi),
  TEXT("Text", "អត្ថបទ", Icons.Rounded.TextFields),
  CONTACT("Contact", "ទំនាក់ទំនង", Icons.Rounded.Contacts),
  PHONE("Phone", "ទូរស័ព្ទ", Icons.Rounded.Call),
  SMS("SMS", "សារ SMS", Icons.Rounded.Sms),
  EMAIL("Email", "អ៊ីមែល", Icons.Rounded.Email),
  WHATSAPP("WhatsApp", "WhatsApp", Icons.Rounded.Chat),
  TELEGRAM("Telegram", "Telegram", Icons.Rounded.Send),
  LOCATION("Location", "ទីតាំង", Icons.Rounded.LocationOn),
  EVENT("Event", "ព្រឹត្តិការណ៍", Icons.Rounded.CalendarMonth),
  FACEBOOK("Facebook", "Facebook", Icons.Rounded.Public),
  INSTAGRAM("Instagram", "Instagram", Icons.Rounded.PhotoCamera),
  TIKTOK("TikTok", "TikTok", Icons.Rounded.VideoLibrary),
  YOUTUBE("YouTube", "YouTube", Icons.Rounded.PlayCircle),
  LINKEDIN("LinkedIn", "LinkedIn", Icons.Rounded.Work),
  X_TWITTER("X", "X", Icons.Rounded.AlternateEmail),
  APP("App", "កម្មវិធី", Icons.Rounded.Apps),
  FILE("File", "ឯកសារ", Icons.Rounded.FolderOpen),
  COUPON("Coupon", "គូប៉ុង", Icons.Rounded.ConfirmationNumber),
  PAYMENT("Payment", "ការទូទាត់", Icons.Rounded.Payments);

  fun label(isKhmer: Boolean): String = if (isKhmer) labelKm else labelEn

  companion object {
    fun fromName(name: String): QrType = entries.firstOrNull { it.name == name } ?: TEXT
  }
}
