package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.UserPreferences
import com.example.qr.ExportFormat
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.ThemeAppearanceMode
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette
import com.example.update.UpdateConfig

@Composable
fun SettingsScreen(
  preferences: UserPreferences,
  storageBytes: Long,
  updateAvailable: Boolean,
  onOpenThemeSheet: () -> Unit,
  onSetAppearanceMode: (ThemeAppearanceMode) -> Unit,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetVibration: (Boolean) -> Unit,
  onSetSound: (Boolean) -> Unit,
  onSetFrontCamera: (Boolean) -> Unit,
  onSetDefaultExportFormat: (ExportFormat) -> Unit,
  onSetDefaultExportResolution: (Int) -> Unit,
  onClearExportCache: () -> Unit,
  onClearScanned: () -> Unit,
  onClearCreated: () -> Unit,
  onClearAllData: () -> Unit,
  onOpenUpdateSheet: () -> Unit,
  onSetGithubSource: (repo: String, token: String) -> Unit,
  onReplayOnboarding: () -> Unit = {},
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val isKhmer = preferences.language == AppLanguage.KHMER

  var showLicensesDialog by remember { mutableStateOf(false) }
  var showClearAllConfirm by remember { mutableStateOf(false) }
  var showRepoDialog by remember { mutableStateOf(false) }
  var repoInput by remember(preferences.githubRepo) { mutableStateOf(preferences.githubRepo) }
  var tokenInput by remember(preferences.githubToken) { mutableStateOf(preferences.githubToken) }
  var showToken by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .qrSharedBounds(QrSharedKeys.OVERLAY_SETTINGS),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
      }
      Text(strings.settings, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }

    LazyColumn(
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Appearance
      item {
        QrStaggeredReveal(index = 0) {
        SettingsCard(title = strings.appearance) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(palette.background)
              .qrPressFeedback(onOpenThemeSheet)
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(strings.chooseTheme, color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
              text = preferences.selectedThemeId?.let { if (isKhmer) it.displayNameKm else it.displayName } ?: "Auto",
              color = palette.accent,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeAppearanceMode.entries.forEach { mode ->
              val active = preferences.appearanceMode == mode
              val bg by animateColorAsState(
                targetValue = if (active) palette.island else palette.background,
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
                label = "appearanceBg",
              )
              val fg by animateColorAsState(
                targetValue = if (active) Color.White else palette.text,
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
                label = "appearanceFg",
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(bg)
                  .qrPressFeedback { onSetAppearanceMode(mode) },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (isKhmer) mode.labelKm else mode.label,
                  color = fg,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
        }
      }

      // Language
      item {
        QrStaggeredReveal(index = 1) {
        SettingsCard(title = strings.language) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { lang ->
              val active = preferences.language == lang
              val bg by animateColorAsState(
                targetValue = if (active) palette.accent else palette.background,
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
                label = "langBg",
              )
              val fg by animateColorAsState(
                targetValue = if (active) Color.White else palette.text,
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
                label = "langFg",
              )
              Row(
                modifier = Modifier
                  .weight(1f)
                  .height(42.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(bg)
                  .qrPressFeedback { onSetLanguage(lang) }
                  .testTag("lang_${lang.code}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = if (active) Color.White else palette.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(lang.displayName, color = fg, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
        }
      }

      // Scanner
      item {
        QrStaggeredReveal(index = 2) {
        SettingsCard(title = strings.scannerSettings) {
          SettingsToggleRow("Scan vibration", preferences.scannerVibration, onSetVibration)
          SettingsToggleRow("Scan sound", preferences.scannerSound, onSetSound)
          SettingsToggleRow("Default to front camera", preferences.defaultFrontCamera, onSetFrontCamera)
        }
        }
      }

      // Export defaults
      item {
        SettingsCard(title = strings.exportSettings) {
          Text("Default format", color = palette.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormat.entries.forEach { fmt ->
              val active = preferences.defaultExportFormat == fmt
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (active) palette.accent else palette.background)
                  .clickable { onSetDefaultExportFormat(fmt) },
                contentAlignment = Alignment.Center,
              ) {
                Text(fmt.label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          Spacer(Modifier.height(10.dp))
          Text("Default PNG resolution", color = palette.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(512, 1024, 2048, 4096).forEach { res ->
              val active = preferences.defaultExportResolution == res
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (active) palette.island else palette.background)
                  .clickable { onSetDefaultExportResolution(res) },
                contentAlignment = Alignment.Center,
              ) {
                Text("$res", color = if (active) Color.White else palette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Storage & Privacy
      item {
        SettingsCard(title = "${strings.storage} & ${strings.privacy}") {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.offlinePrivacyNote, color = palette.muted, fontSize = 12.5.sp)
          }
          Spacer(Modifier.height(10.dp))
          val kb = (storageBytes / 1024.0)
          Text(
            text = "Local database & export cache: ${String.format("%.1f KB", kb)}",
            color = palette.text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsActionRow("Clear export cache", palette.text, onClearExportCache)
            SettingsActionRow("Clear scanned history", palette.text, onClearScanned)
            SettingsActionRow("Clear generated history", palette.text, onClearCreated)
            SettingsActionRow("Clear all local data", palette.danger) { showClearAllConfirm = true }
          }
        }
      }

      // Update Checker
      item {
        SettingsCard(title = strings.updateChecker) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Current version: v${UpdateConfig.CURRENT_VERSION}",
              color = palette.text,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
            if (updateAvailable) {
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(palette.accent.copy(alpha = 0.16f))
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text("Update ready", color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = buildString {
              val repoLabel = preferences.githubRepo.ifBlank { UpdateConfig.DEFAULT_REPO }
              append("Source: $repoLabel")
              if (preferences.githubToken.isNotBlank()) {
                append(" • Token configured")
              }
            },
            color = palette.muted,
            fontSize = 12.5.sp,
          )
          Spacer(Modifier.height(12.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier
                .clip(CircleShape)
                .background(palette.accent)
                .qrPressFeedback(onOpenUpdateSheet)
                .padding(horizontal = 18.dp, vertical = 11.dp)
                .testTag("settings_check_updates_button"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(strings.checkForUpdates, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(
              onClick = {
                repoInput = preferences.githubRepo
                tokenInput = preferences.githubToken
                showToken = false
                showRepoDialog = true
              },
              modifier = Modifier.testTag("settings_configure_source_button"),
            ) {
              Text("Source", color = palette.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      // About
      item {
        QrStaggeredReveal(index = 4) {
        SettingsCard(title = strings.about) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column {
              Text("QRStudio — QR Code Creator & Scanner", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Version ${UpdateConfig.CURRENT_VERSION} • Offline-First Android Toolkit", color = palette.muted, fontSize = 12.5.sp)
            }
          }
          Spacer(Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showLicensesDialog = true }) {
              Text("Open-source licenses", color = palette.accent, fontWeight = FontWeight.Bold)
            }
            TextButton(
              onClick = onReplayOnboarding,
              modifier = Modifier.testTag("settings_replay_onboarding"),
            ) {
              Text("Replay intro", color = palette.muted, fontWeight = FontWeight.SemiBold)
            }
          }
        }
        }
      }
    }
  }

  if (showLicensesDialog) {
    AlertDialog(
      onDismissRequest = { showLicensesDialog = false },
      containerColor = palette.card,
      title = { Text("Open-source licenses", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "• ZXing Core (Apache License 2.0)\n" +
            "• AndroidX Jetpack Compose, Room, CameraX, DataStore (Apache License 2.0)\n" +
            "• Google ML Kit Barcode Scanning (Google APIs Terms)\n" +
            "• Inter & Noto Sans Khmer Fonts (SIL Open Font License 1.1)",
          color = palette.muted,
          fontSize = 13.sp,
        )
      },
      confirmButton = {
        TextButton(onClick = { showLicensesDialog = false }) { Text("Close", color = palette.accent) }
      },
    )
  }

  if (showRepoDialog) {
    AlertDialog(
      onDismissRequest = { showRepoDialog = false },
      containerColor = palette.card,
      title = { Text("Update source", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Enter a GitHub repository (owner/name) or leave blank for ${UpdateConfig.DEFAULT_REPO}. Add a Personal Access Token if the repository is private.",
            color = palette.muted,
            fontSize = 13.sp,
          )
          OutlinedTextField(
            value = repoInput,
            onValueChange = { repoInput = it },
            singleLine = true,
            label = { Text("Repository", fontSize = 12.sp) },
            placeholder = { Text(UpdateConfig.DEFAULT_REPO, fontSize = 13.sp, color = palette.muted) },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.accent,
              unfocusedBorderColor = palette.line,
              focusedTextColor = palette.text,
              unfocusedTextColor = palette.text,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("settings_github_repo_input"),
          )
          OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            singleLine = true,
            label = { Text("GitHub token (private repos)", fontSize = 12.sp) },
            placeholder = { Text("ghp_... or github_pat_...", fontSize = 13.sp, color = palette.muted) },
            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              TextButton(onClick = { showToken = !showToken }) {
                Text(if (showToken) strings.hide else strings.show, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.accent,
              unfocusedBorderColor = palette.line,
              focusedTextColor = palette.text,
              unfocusedTextColor = palette.text,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("settings_github_token_input"),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onSetGithubSource(repoInput, tokenInput)
            showRepoDialog = false
          },
          modifier = Modifier.testTag("settings_save_repo_button"),
        ) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showRepoDialog = false }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }

  if (showClearAllConfirm) {
    AlertDialog(
      onDismissRequest = { showClearAllConfirm = false },
      containerColor = palette.card,
      title = { Text("Clear all local data?", color = palette.text, fontWeight = FontWeight.Bold) },
      text = { Text("This deletes all created QR codes, scanned records, collections, and custom templates.", color = palette.muted) },
      confirmButton = {
        TextButton(onClick = {
          onClearAllData()
          showClearAllConfirm = false
        }) { Text("Clear all", color = palette.danger, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showClearAllConfirm = false }) { Text(strings.cancel, color = palette.muted) }
      },
    )
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  val palette = qrPalette
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = Modifier.fillMaxWidth().qrCardElevation(RoundedCornerShape(20.dp), 6.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}

@Composable
private fun SettingsToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val palette = qrPalette
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, color = palette.text, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
    )
  }
}

@Composable
private fun SettingsActionRow(
  label: String,
  color: Color,
  onClick: () -> Unit,
) {
  val palette = qrPalette
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(palette.background)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(10.dp))
    Text(label, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
  }
}
