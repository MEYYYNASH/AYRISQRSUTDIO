package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.SpringEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrPalette
import com.example.update.ApkCompatibilityResult
import com.example.update.ApkUpdateDownloader
import com.example.update.BuildHealthSummary
import com.example.update.RunConclusionKind
import com.example.update.UpdateDownloadState
import com.example.update.UpdateHeroState
import com.example.update.UpdateReleaseItem
import com.example.update.UpdateSheetUiState
import com.example.update.UpdateTab
import com.example.update.WorkflowRunItem
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private data class PendingUpdateConflict(
  val result: ApkCompatibilityResult,
  val apkFile: File,
  val fileName: String,
  val savedToDownloads: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBottomSheet(
  state: UpdateSheetUiState,
  downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
  onSelectTab: (UpdateTab) -> Unit,
  onToggleExpandRelease: (String) -> Unit,
  onRefresh: () -> Unit,
  onStartDownload: (url: String, releaseTag: String, sha256Url: String?) -> Unit = { _, _, _ -> },
  onCancelDownload: () -> Unit = {},
  onResetDownload: () -> Unit = {},
  onShowToast: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scrollState = rememberScrollState()

  val sheetSurfaceColor = if (palette.isDark) Color(0xFF101624) else palette.background
  val cardSurfaceColor = if (palette.isDark) Color(0xFF182032) else palette.card
  var pendingConflict by remember { mutableStateOf<PendingUpdateConflict?>(null) }
  var pendingPermissionReady by remember { mutableStateOf<UpdateDownloadState.ReadyToInstall?>(null) }
  var showPermissionDialog by remember { mutableStateOf(false) }
  var autoTriggeredPath by remember { mutableStateOf<String?>(null) }

  val unknownSourcesLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    val ready = pendingPermissionReady
    pendingPermissionReady = null
    if (ready != null && canRequestPackageInstalls(context)) {
      launchApkInstallerFromFile(context, File(ready.apkFilePath), onShowToast)
    } else if (ready != null) {
      onShowToast("Enable 'Allow from this source' in Settings to install updates.")
    }
  }

  fun beginInstallOrPrompt(ready: UpdateDownloadState.ReadyToInstall, bypassConflict: Boolean = false) {
    val apkFile = File(ready.apkFilePath)
    if (!apkFile.exists()) {
      onShowToast("Downloaded file was removed. Please download again.")
      onResetDownload()
      return
    }
    if (!bypassConflict && (
        ready.compatibility is ApkCompatibilityResult.SignatureMismatch ||
          ready.compatibility is ApkCompatibilityResult.PackageNameMismatch ||
          ready.compatibility is ApkCompatibilityResult.VersionDowngrade
        )
    ) {
      pendingConflict = PendingUpdateConflict(
        result = ready.compatibility,
        apkFile = apkFile,
        fileName = ready.fileName,
        savedToDownloads = ready.savedToDownloads,
      )
      return
    }
    if (!canRequestPackageInstalls(context)) {
      pendingPermissionReady = ready
      showPermissionDialog = true
      return
    }
    launchApkInstallerFromFile(context, apkFile, onShowToast)
  }

  fun triggerReleaseDownload(url: String, releaseTag: String, sha256Url: String?) {
    if (url.isBlank()) return
    val isDirectAsset = url.endsWith(".apk", ignoreCase = true) ||
      url.contains("/releases/download/", ignoreCase = true)
    if (!isDirectAsset) {
      openExternalUrl(context, url)
      onShowToast("Opening release page...")
      return
    }
    autoTriggeredPath = null
    onStartDownload(url, releaseTag, sha256Url)
  }

  LaunchedEffect(downloadState) {
    if (downloadState is UpdateDownloadState.ReadyToInstall && autoTriggeredPath != downloadState.apkFilePath) {
      autoTriggeredPath = downloadState.apkFilePath
      beginInstallOrPrompt(downloadState)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = sheetSurfaceColor,
    scrimColor = Color(0xFF040710).copy(alpha = 0.68f),
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = null,
    modifier = Modifier.testTag("update_bottom_sheet"),
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Sticky top header: grab handle + "Updates" title + round X button
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(sheetSurfaceColor)
          .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(Modifier.height(10.dp))
        Box(
          modifier = Modifier
            .width(40.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(palette.muted.copy(alpha = 0.35f)),
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.updatesTitle,
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("update_sheet_close"),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (palette.isDark) Color(0xFF1E273A) else palette.line.copy(alpha = 0.7f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close updates sheet",
                tint = palette.text.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
        Spacer(Modifier.height(6.dp))
      }

      if (scrollState.value > 4) {
        HorizontalDivider(color = palette.line.copy(alpha = 0.6f), thickness = 1.dp)
      }

      // Scrollable body below sticky header
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        UpdateHeroCard(
          state = state,
          reducedMotion = reducedMotion,
          onDownloadLatest = {
            val url = state.data.latestDownloadUrl ?: return@UpdateHeroCard
            triggerReleaseDownload(
              url = url,
              releaseTag = state.data.latestReleaseTag ?: state.data.latestVersion.orEmpty(),
              sha256Url = state.data.latestSha256Url,
            )
          },
          onCheckForUpdates = onRefresh,
        )

        AnimatedVisibility(
          visible = downloadState !is UpdateDownloadState.Idle,
          enter = expandVertically(tween(if (reducedMotion) 0 else 220)) + fadeIn(tween(if (reducedMotion) 0 else 180)),
          exit = shrinkVertically(tween(if (reducedMotion) 0 else 180)) + fadeOut(tween(if (reducedMotion) 0 else 120)),
        ) {
          UpdateDownloadProgressCard(
            downloadState = downloadState,
            cardColor = cardSurfaceColor,
            onCancel = onCancelDownload,
            onInstall = { ready -> beginInstallOrPrompt(ready) },
            onRetry = { failed -> triggerReleaseDownload(failed.downloadUrl, failed.versionTag, failed.sha256Url) },
            onDismissError = onResetDownload,
          )
        }

        UpdateSegmentedTabs(
          selectedTab = state.selectedTab,
          cardColor = cardSurfaceColor,
          reducedMotion = reducedMotion,
          onSelectTab = onSelectTab,
        )

        AnimatedContent(
          targetState = state.selectedTab,
          transitionSpec = {
            val dur = if (reducedMotion) 0 else 250
            val forward = targetState == UpdateTab.ACTIONS
            val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) { if (forward) 48 else -48 } +
              fadeIn(tween(dur, easing = EaseOutEasing))
            val exit = slideOutHorizontally(tween((dur * 0.65f).toInt(), easing = EaseOutEasing)) { if (forward) -36 else 36 } +
              fadeOut(tween((dur * 0.65f).toInt()))
            enter togetherWith exit
          },
          label = "updateTabCrossfade",
        ) { activeTab ->
          if (activeTab == UpdateTab.RELEASES) {
            ReleasesTabContent(
              isChecking = state.isChecking,
              releases = state.data.releases,
              expandedReleaseId = state.expandedReleaseId,
              cardColor = cardSurfaceColor,
              reducedMotion = reducedMotion,
              onToggleExpand = onToggleExpandRelease,
              onDownloadRelease = { rel ->
                triggerReleaseDownload(
                  url = rel.downloadUrl,
                  releaseTag = rel.tagName,
                  sha256Url = rel.sha256DownloadUrl,
                )
              },
            )
          } else {
            ActionsTabContent(
              isChecking = state.isChecking,
              actionsUnavailable = state.data.actionsUnavailable,
              buildHealth = state.data.buildHealth,
              runs = state.data.workflowRuns,
              cardColor = cardSurfaceColor,
              reducedMotion = reducedMotion,
              onOpenRun = { url -> openExternalUrl(context, url) },
            )
          }
        }

        Spacer(Modifier.height(14.dp))
      }
    }
  }

  if (showPermissionDialog && pendingPermissionReady != null) {
    AlertDialog(
      onDismissRequest = {
        showPermissionDialog = false
        pendingPermissionReady = null
      },
      containerColor = palette.card,
      title = {
        Text(
          text = "Allow app installs",
          color = palette.text,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = "Android requires permission once to install downloaded updates directly from QRStudio. Enable \"Allow from this source\" on the next screen, then return here to finish installing.",
          color = palette.muted,
          fontSize = 13.5.sp,
          lineHeight = 19.sp,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showPermissionDialog = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
              )
              runCatching { unknownSourcesLauncher.launch(settingsIntent) }
                .onFailure { onShowToast("Open Settings > Install unknown apps > QRStudio.") }
            }
          },
          modifier = Modifier.testTag("update_permission_settings_btn"),
        ) {
          Text("Open Settings", color = palette.accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showPermissionDialog = false
            pendingPermissionReady = null
          },
        ) {
          Text(strings.cancel, color = palette.muted)
        }
      },
    )
  }

  pendingConflict?.let { conflict ->
    UpdateConflictDialog(
      conflict = conflict,
      onUninstallCurrent = {
        pendingConflict = null
        val uninstallIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
          context.startActivity(uninstallIntent)
          val msg = if (conflict.savedToDownloads) {
            "After uninstalling, install ${conflict.fileName} from Downloads."
          } else {
            "After uninstalling, download and install ${conflict.fileName} from GitHub Releases."
          }
          onShowToast(msg)
        }.onFailure {
          onShowToast("Uninstall QRStudio first, then open ${conflict.fileName} in Downloads.")
        }
      },
      onInstallAnyway = {
        val file = conflict.apkFile
        val currentReady = downloadState as? UpdateDownloadState.ReadyToInstall
        pendingConflict = null
        if (currentReady != null) {
          beginInstallOrPrompt(currentReady, bypassConflict = true)
        } else {
          launchApkInstallerFromFile(context, file, onShowToast)
        }
      },
      onDismiss = { pendingConflict = null },
    )
  }
}

@Composable
private fun UpdateDownloadProgressCard(
  downloadState: UpdateDownloadState,
  cardColor: Color,
  onCancel: () -> Unit,
  onInstall: (UpdateDownloadState.ReadyToInstall) -> Unit,
  onRetry: (UpdateDownloadState.Failed) -> Unit,
  onDismissError: () -> Unit,
) {
  val palette = qrPalette

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = cardColor,
    border = qrCardBorder(),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("update_download_progress_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      when (downloadState) {
        is UpdateDownloadState.Preparing -> {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Preparing ${downloadState.fileName}\u2026",
              color = palette.text,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onCancel, modifier = Modifier.testTag("update_cancel_download_btn")) {
              Text("Cancel", color = palette.muted, fontWeight = FontWeight.SemiBold)
            }
          }
          LinearProgressIndicator(
            color = palette.accent,
            trackColor = palette.line,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape),
          )
        }

        is UpdateDownloadState.Downloading -> {
          val fraction = downloadState.progressFraction
          val pctLabel = fraction?.let { "${(it * 100).toInt()}%" } ?: "Downloading"
          val sizeLabel = if (downloadState.totalBytes > 0L) {
            "${ApkUpdateDownloader.formatBytes(downloadState.downloadedBytes)} / ${ApkUpdateDownloader.formatBytes(downloadState.totalBytes)}"
          } else {
            ApkUpdateDownloader.formatBytes(downloadState.downloadedBytes)
          }
          val speedLabel = if (downloadState.speedBytesPerSec > 0L) {
            " \u00b7 ${ApkUpdateDownloader.formatBytes(downloadState.speedBytesPerSec)}/s"
          } else {
            ""
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Downloading ${downloadState.fileName}",
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "$pctLabel \u00b7 $sizeLabel$speedLabel",
                color = palette.muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
              )
            }
            TextButton(onClick = onCancel, modifier = Modifier.testTag("update_cancel_download_btn")) {
              Text("Cancel", color = palette.danger, fontWeight = FontWeight.SemiBold)
            }
          }
          if (fraction != null) {
            LinearProgressIndicator(
              progress = { fraction },
              color = palette.accent,
              trackColor = palette.line,
              modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
            )
          } else {
            LinearProgressIndicator(
              color = palette.accent,
              trackColor = palette.line,
              modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
            )
          }
        }

        is UpdateDownloadState.Verifying -> {
          Text(
            text = "Verifying ${downloadState.fileName}\u2026",
            color = palette.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          )
          LinearProgressIndicator(
            color = palette.accent,
            trackColor = palette.line,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape),
          )
        }

        is UpdateDownloadState.ReadyToInstall -> {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Ready to install ${downloadState.fileName}",
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val sub = buildString {
                if (downloadState.sha256Verified) append("SHA-256 verified \u00b7 ")
                append(
                  when (downloadState.compatibility) {
                    is ApkCompatibilityResult.Compatible -> "Signature & package matched"
                    is ApkCompatibilityResult.SignatureMismatch -> "Different signing key detected"
                    is ApkCompatibilityResult.PackageNameMismatch -> "Different package ID detected"
                    is ApkCompatibilityResult.VersionDowngrade -> "Older build version detected"
                    is ApkCompatibilityResult.Unverified -> "Package ready"
                  },
                )
              }
              Text(
                text = sub,
                color = palette.muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          Button(
            onClick = { onInstall(downloadState) },
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = Color.White,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("update_install_ready_button"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Install update", fontSize = 14.sp, fontWeight = FontWeight.Bold)
          }
        }

        is UpdateDownloadState.Failed -> {
          Text(
            text = downloadState.message,
            color = palette.danger,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onRetry(downloadState) },
              colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("update_retry_download_btn"),
            ) {
              Text("Retry download", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
            TextButton(onClick = onDismissError) {
              Text("Dismiss", color = palette.muted)
            }
          }
        }

        UpdateDownloadState.Idle -> Unit
      }
    }
  }
}

@Composable
private fun UpdateConflictDialog(
  conflict: PendingUpdateConflict,
  onUninstallCurrent: () -> Unit,
  onInstallAnyway: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings

  val downloadsNote = if (conflict.savedToDownloads) {
    "A copy of ${conflict.fileName} has been saved in your Downloads folder so you can tap it right after uninstalling."
  } else {
    "After uninstalling, install ${conflict.fileName} from your Downloads folder or GitHub Releases."
  }

  val (title, details) = when (val res = conflict.result) {
    is ApkCompatibilityResult.SignatureMismatch -> {
      "Signing key mismatch" to
        "The downloaded update (v${res.candidate.versionName}) was signed with a different certificate than your installed build (v${res.installed.versionName}).\n\n" +
        "Installed key: ${res.installed.shortFingerprint()}\n" +
        "Update key: ${res.candidate.shortFingerprint()}\n\n" +
        "Android cannot overwrite an app signed with a different key. Uninstall this build once, then install ${conflict.fileName}. $downloadsNote All future updates from GitHub will then install directly inside the app."
    }
    is ApkCompatibilityResult.PackageNameMismatch -> {
      "Different package ID" to
        "The downloaded APK (${res.candidate.packageName}) does not match the installed app (${res.installed.packageName}). It will install as a separate app rather than updating QRStudio."
    }
    is ApkCompatibilityResult.VersionDowngrade -> {
      "Older build version" to
        "The downloaded APK (v${res.candidate.versionName}, build ${res.candidate.versionCode}) is older than the currently installed build (v${res.installed.versionName}, build ${res.installed.versionCode}). Android blocks version downgrades unless the current build is uninstalled first."
    }
    else -> {
      "Update package conflict" to
        "Android may reject installing ${conflict.fileName} over the current build. $downloadsNote"
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.card,
    title = {
      Text(
        text = title,
        color = palette.text,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = details,
        color = palette.muted,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
      )
    },
    confirmButton = {
      TextButton(
        onClick = onUninstallCurrent,
        modifier = Modifier.testTag("update_conflict_uninstall_btn"),
      ) {
        Text("Uninstall current", color = palette.danger, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      Row {
        TextButton(
          onClick = onInstallAnyway,
          modifier = Modifier.testTag("update_conflict_install_anyway_btn"),
        ) {
          Text("Install anyway", color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onDismiss) {
          Text(strings.cancel, color = palette.muted)
        }
      }
    },
  )
}

@Composable
private fun UpdateHeroCard(
  state: UpdateSheetUiState,
  reducedMotion: Boolean,
  onDownloadLatest: () -> Unit,
  onCheckForUpdates: () -> Unit,
) {
  val data = state.data
  val palette = qrPalette

  val (startColor, endColor, actionTint) = when (data.heroState) {
    UpdateHeroState.UP_TO_DATE -> Triple(Color(0xFF16A34A), Color(0xFF14532D), Color(0xFF15803D))
    UpdateHeroState.ERROR -> Triple(Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFB91C1C))
    UpdateHeroState.CHECKING, UpdateHeroState.UPDATE_AVAILABLE -> {
      val accent = palette.accent
      Triple(accent, blendColor(accent, Color(0xFF172554), 0.45f), accent)
    }
  }

  val animatedStart by animateColorAsState(startColor, tween(if (reducedMotion) 0 else 420), label = "heroStart")
  val animatedEnd by animateColorAsState(endColor, tween(if (reducedMotion) 0 else 420), label = "heroEnd")

  val infinite = rememberInfiniteTransition(label = "heroAnim")
  val shiftFrac by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
    label = "gradShift",
  )
  val floatY by infinite.animateFloat(
    initialValue = -6f,
    targetValue = 8f,
    animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "circleFloat",
  )
  val spinAngle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
    label = "checkingSpin",
  )
  val pulseAlpha by infinite.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "pulseAlpha",
  )
  val downloadPulseScale by infinite.animateFloat(
    initialValue = 1f,
    targetValue = 1.028f,
    animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "downloadPulse",
  )
  val barSlide by infinite.animateFloat(
    initialValue = -0.35f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Restart),
    label = "topProgressSlide",
  )

  val effectiveShift = if (reducedMotion) 0.2f else shiftFrac
  val effectiveFloat = if (reducedMotion) 0f else floatY

  // Spring pop when hero state changes
  var popToggle by remember(data.heroState) { mutableStateOf(false) }
  LaunchedEffect(data.heroState) {
    popToggle = false
    delay(16)
    popToggle = true
  }
  val iconScale by animateFloatAsState(
    targetValue = if (popToggle) 1f else 0.78f,
    animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.55f, stiffness = 360f),
    label = "iconPop",
  )

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(
        brush = Brush.linearGradient(
          colors = listOf(animatedStart, animatedEnd),
          start = Offset(0f, effectiveShift * 120f),
          end = Offset(900f, 650f - effectiveShift * 140f),
        ),
      ),
  ) {
    // Two soft floating translucent decorative circles
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 34.dp, y = (-26).dp + effectiveFloat.dp)
        .size(165.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.11f)),
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(x = 46.dp, y = 44.dp - effectiveFloat.dp)
        .size(120.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.08f)),
    )

    // Thin top indeterminate bar while checking
    if (data.heroState == UpdateHeroState.CHECKING) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .align(Alignment.TopCenter)
          .background(Color.White.copy(alpha = 0.18f)),
      ) {
        val barWidth = maxWidth * 0.35f
        val xOff = maxWidth * barSlide
        Box(
          modifier = Modifier
            .offset(x = xOff)
            .width(barWidth)
            .fillMaxHeight()
            .background(Color.White),
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(52.dp)
            .scale(iconScale)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.20f))
            .then(
              if (data.heroState == UpdateHeroState.CHECKING && !reducedMotion) {
                Modifier.border(
                  width = 2.dp,
                  color = Color.White.copy(alpha = pulseAlpha * 0.7f),
                  shape = RoundedCornerShape(16.dp),
                )
              } else Modifier,
            ),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = data.heroState,
            transitionSpec = {
              val dur = if (reducedMotion) 0 else 220
              (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.85f)) togetherWith
                (fadeOut(tween(dur / 2)) + scaleOut(tween(dur / 2), targetScale = 0.85f))
            },
            label = "heroIconSwap",
          ) { hero ->
            val iconVector = when (hero) {
              UpdateHeroState.CHECKING -> Icons.Rounded.Refresh
              UpdateHeroState.UPDATE_AVAILABLE -> Icons.Rounded.Download
              UpdateHeroState.UP_TO_DATE -> Icons.Rounded.Check
              UpdateHeroState.ERROR -> Icons.Rounded.ErrorOutline
            }
            Icon(
              imageVector = iconVector,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier
                .size(26.dp)
                .rotate(if (hero == UpdateHeroState.CHECKING && !reducedMotion) spinAngle else 0f),
            )
          }
        }

        Column {
          Text(
            text = "INSTALLED",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
          )
          Text(
            text = data.installedVersion,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
          )
        }
      }

      AnimatedContent(
        targetState = data.statusMessage,
        transitionSpec = {
          val dur = if (reducedMotion) 0 else 220
          fadeIn(tween(dur)) togetherWith fadeOut(tween(dur / 2))
        },
        label = "heroStatusSwap",
      ) { message ->
        Text(
          text = message,
          color = Color.White,
          fontSize = 14.5.sp,
          lineHeight = 20.sp,
          fontWeight = FontWeight.Medium,
        )
      }

      if (data.lastCheckedLabel.isNotBlank()) {
        Text(
          text = data.lastCheckedLabel,
          color = Color.White.copy(alpha = 0.78f),
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
        )
      }

      if (data.buildPillLabel.isNotBlank()) {
        val dotColor = when (data.buildPillKind) {
          RunConclusionKind.PASSED -> Color(0xFF4ADE80)
          RunConclusionKind.FAILED -> Color(0xFFF87171)
          RunConclusionKind.RUNNING -> Color(0xFFFACC15)
          RunConclusionKind.OTHER -> Color(0xFFCBD5E1)
        }
        val dotAlpha = if (data.buildPillKind == RunConclusionKind.RUNNING && !reducedMotion) pulseAlpha else 1f
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .alpha(dotAlpha)
              .clip(CircleShape)
              .background(dotColor),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = data.buildPillLabel,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(Modifier.height(2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (data.heroState == UpdateHeroState.UPDATE_AVAILABLE) {
          Button(
            onClick = onDownloadLatest,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = actionTint,
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .scale(if (reducedMotion) 1f else downloadPulseScale)
              .testTag("update_download_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "Download update",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        val isChecking = data.heroState == UpdateHeroState.CHECKING
        Button(
          onClick = onCheckForUpdates,
          enabled = !isChecking,
          colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = actionTint,
            disabledContainerColor = Color.White.copy(alpha = 0.78f),
            disabledContentColor = actionTint.copy(alpha = 0.7f),
          ),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("update_check_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier
              .size(18.dp)
              .rotate(if (isChecking && !reducedMotion) spinAngle else 0f),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = when {
              isChecking -> "Checking\u2026"
              state.hasCheckedOnce -> "Check again"
              else -> "Check for updates"
            },
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun UpdateSegmentedTabs(
  selectedTab: UpdateTab,
  cardColor: Color,
  reducedMotion: Boolean,
  onSelectTab: (UpdateTab) -> Unit,
) {
  val palette = qrPalette
  val pillColor = if (palette.isDark) Color(0xFF232C42) else Color.White

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(if (palette.isDark) Color(0xFF141B2B) else palette.line.copy(alpha = 0.55f))
      .then(if (palette.isDark) Modifier.border(1.dp, palette.line.copy(alpha = 0.7f), RoundedCornerShape(16.dp)) else Modifier)
      .padding(4.dp),
  ) {
    val tabWidth = maxWidth / 2
    val indicatorOffset by animateDpAsState(
      targetValue = if (selectedTab == UpdateTab.RELEASES) 0.dp else tabWidth,
      animationSpec = if (reducedMotion) tween(0) else tween(260, easing = SpringEasing),
      label = "tabSlide",
    )

    Box(
      modifier = Modifier
        .offset(x = indicatorOffset)
        .width(tabWidth)
        .height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(pillColor),
    )

    Row(modifier = Modifier.fillMaxWidth()) {
      listOf(
        Triple(UpdateTab.RELEASES, "Releases", Icons.Rounded.RocketLaunch),
        Triple(UpdateTab.ACTIONS, "Actions", Icons.Rounded.Bolt),
      ).forEach { (tab, label, icon) ->
        val active = selectedTab == tab
        Row(
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelectTab(tab) }
            .testTag("update_tab_${tab.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) palette.text else palette.muted,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(7.dp))
          Text(
            text = label,
            color = if (active) palette.text else palette.muted,
            fontSize = 14.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun ReleasesTabContent(
  isChecking: Boolean,
  releases: List<UpdateReleaseItem>,
  expandedReleaseId: String?,
  cardColor: Color,
  reducedMotion: Boolean,
  onToggleExpand: (String) -> Unit,
  onDownloadRelease: (UpdateReleaseItem) -> Unit,
) {
  val palette = qrPalette

  if (isChecking && releases.isEmpty()) {
    ShimmerSkeletonList(cardColor = cardColor, count = 3, reducedMotion = reducedMotion)
    return
  }

  if (releases.isEmpty()) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = cardColor,
      border = qrCardBorder(),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "No releases published yet.",
        color = palette.muted,
        fontSize = 14.sp,
        modifier = Modifier.padding(18.dp),
      )
    }
    return
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "ALL VERSIONS",
      color = palette.muted,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.1.sp,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )

    releases.forEachIndexed { idx, rel ->
      var visible by remember(rel.id) { mutableStateOf(reducedMotion) }
      LaunchedEffect(rel.id) {
        if (!reducedMotion) {
          delay(idx * 45L)
          visible = true
        }
      }
      val alphaAnim by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing),
        label = "relFade",
      )

      val isExpanded = expandedReleaseId == rel.id
      val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "relChevron",
      )

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = qrCardBorder(),
        modifier = Modifier
          .fillMaxWidth()
          .alpha(alphaAnim)
          .clip(RoundedCornerShape(18.dp))
          .clickable { onToggleExpand(rel.id) }
          .testTag("release_row_${rel.tagName}"),
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = rel.displayVersion,
              color = palette.text,
              fontSize = 15.5.sp,
              fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.width(8.dp))
            if (rel.isLatest) {
              ReleaseBadge(
                label = "Latest",
                bgColor = palette.accent.copy(alpha = 0.22f),
                textColor = if (palette.isDark) Color(0xFF60A5FA) else palette.accent,
              )
              Spacer(Modifier.width(6.dp))
            }
            if (rel.isInstalled) {
              ReleaseBadge(
                label = "Installed",
                bgColor = Color(0xFF16A34A).copy(alpha = 0.22f),
                textColor = if (palette.isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
              )
              Spacer(Modifier.width(6.dp))
            }
            if (rel.isPreRelease) {
              ReleaseBadge(
                label = "Pre-release",
                bgColor = Color(0xFFF59E0B).copy(alpha = 0.22f),
                textColor = if (palette.isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
              )
            }
            Spacer(Modifier.weight(1f))
            Text(
              text = rel.publishedAtLabel,
              color = palette.muted,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Rounded.ExpandMore,
              contentDescription = if (isExpanded) "Collapse release" else "Expand release",
              tint = palette.muted,
              modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation),
            )
          }

          AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(tween(if (reducedMotion) 0 else 220)) + fadeIn(tween(if (reducedMotion) 0 else 180)),
            exit = shrinkVertically(tween(if (reducedMotion) 0 else 180)) + fadeOut(tween(if (reducedMotion) 0 else 120)),
          ) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
              if (rel.isLatest && rel.bodyMarkdown.isNotBlank()) {
                MarkdownReleaseNotes(rel.bodyMarkdown)
                Spacer(Modifier.height(12.dp))
              } else if (!rel.isLatest && rel.bodyMarkdown.isNotBlank()) {
                val summaryLine = rel.bodyMarkdown
                  .lineSequence()
                  .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("#").trim() }
                  .firstOrNull { it.isNotBlank() }
                if (!summaryLine.isNullOrBlank()) {
                  Text(
                    text = summaryLine,
                    color = palette.muted,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(10.dp))
                }
              }

              val sizeSuffix = rel.downloadSizeLabel?.let { " \u00b7 $it" }.orEmpty()
              Button(
                onClick = { onDownloadRelease(rel) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = palette.accent,
                  contentColor = Color.White,
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("release_download_${rel.tagName}"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Download ${rel.displayVersion}$sizeSuffix",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReleaseBadge(
  label: String,
  bgColor: Color,
  textColor: Color,
) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .background(bgColor)
      .padding(horizontal = 9.dp, vertical = 3.dp),
  ) {
    Text(
      text = label,
      color = textColor,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun MarkdownReleaseNotes(markdown: String) {
  val palette = qrPalette
  val lines = markdown.lines()
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    lines.forEach { raw ->
      val line = raw.trim()
      when {
        line.isEmpty() -> Unit
        line.startsWith("#") -> {
          val headingText = line.trimStart('#').trim()
          Text(
            text = parseInlineMarkdown(headingText, palette.text, palette.accent),
            color = palette.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 2.dp),
          )
        }
        line.startsWith("- ") || line.startsWith("* ") -> {
          val itemText = line.drop(2).trim()
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "\u2022",
              color = palette.accent,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = parseInlineMarkdown(itemText, palette.text, palette.accent),
              color = palette.muted,
              fontSize = 13.5.sp,
              lineHeight = 19.sp,
            )
          }
        }
        else -> {
          Text(
            text = parseInlineMarkdown(line, palette.text, palette.accent),
            color = palette.muted,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
          )
        }
      }
    }
  }
}

private fun parseInlineMarkdown(
  text: String,
  boldColor: Color,
  codeColor: Color,
): AnnotatedString = buildAnnotatedString {
  var i = 0
  val n = text.length
  while (i < n) {
    when {
      text.startsWith("**", i) -> {
        val end = text.indexOf("**", i + 2)
        if (end > i + 2) {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
            append(text.substring(i + 2, end))
          }
          i = end + 2
        } else {
          append(text[i++])
        }
      }
      text[i] == '`' -> {
        val end = text.indexOf('`', i + 1)
        if (end > i + 1) {
          withStyle(
            SpanStyle(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.SemiBold,
              color = codeColor,
              background = codeColor.copy(alpha = 0.14f),
            ),
          ) {
            append(" ${text.substring(i + 1, end)} ")
          }
          i = end + 1
        } else {
          append(text[i++])
        }
      }
      else -> append(text[i++])
    }
  }
}

@Composable
private fun ActionsTabContent(
  isChecking: Boolean,
  actionsUnavailable: Boolean,
  buildHealth: BuildHealthSummary,
  runs: List<WorkflowRunItem>,
  cardColor: Color,
  reducedMotion: Boolean,
  onOpenRun: (String) -> Unit,
) {
  val palette = qrPalette

  if (isChecking && runs.isEmpty()) {
    ShimmerSkeletonList(cardColor = cardColor, count = 4, reducedMotion = reducedMotion)
    return
  }

  if (actionsUnavailable) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = cardColor,
      border = qrCardBorder(),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "GitHub Actions history is unavailable.",
        color = palette.muted,
        fontSize = 14.sp,
        modifier = Modifier.padding(18.dp),
      )
    }
    return
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (buildHealth.totalCount > 0) {
      BuildHealthCard(health = buildHealth, cardColor = cardColor)
    }

    runs.forEach { run ->
      WorkflowRunRow(
        run = run,
        cardColor = cardColor,
        reducedMotion = reducedMotion,
        onClick = { if (run.htmlUrl.isNotBlank()) onOpenRun(run.htmlUrl) },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildHealthCard(
  health: BuildHealthSummary,
  cardColor: Color,
) {
  val palette = qrPalette
  val passGreen = Color(0xFF22C55E)
  val failRed = Color(0xFFEF4444)
  val runAmber = Color(0xFFF59E0B)
  val skipGray = Color(0xFF64748B)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardColor,
    border = qrCardBorder(),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Build health",
          color = palette.text,
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "${health.passedCount} of ${health.totalCount} passed",
          color = palette.muted,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Medium,
        )
      }

      // Segmented bar of thin rounded pills (oldest -> newest)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        health.segmentsOldestToNewest.forEach { kind ->
          val segColor = when (kind) {
            RunConclusionKind.PASSED -> passGreen
            RunConclusionKind.FAILED -> failRed
            RunConclusionKind.RUNNING -> runAmber
            RunConclusionKind.OTHER -> skipGray
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .height(8.dp)
              .clip(CircleShape)
              .background(segColor),
          )
        }
      }

      // Dot legend showing non-zero counts
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (health.passedCount > 0) {
          LegendDotItem(passGreen, "${health.passedCount} Passed")
        }
        if (health.failedCount > 0) {
          LegendDotItem(failRed, "${health.failedCount} Failed")
        }
        if (health.runningCount > 0) {
          LegendDotItem(runAmber, "${health.runningCount} Running")
        }
        if (health.skippedCount > 0) {
          LegendDotItem(skipGray, "${health.skippedCount} Skipped")
        }
      }
    }
  }
}

@Composable
private fun LegendDotItem(dotColor: Color, text: String) {
  val palette = qrPalette
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(dotColor),
    )
    Spacer(Modifier.width(6.dp))
    Text(
      text = text,
      color = palette.muted,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun WorkflowRunRow(
  run: WorkflowRunItem,
  cardColor: Color,
  reducedMotion: Boolean,
  onClick: () -> Unit,
) {
  val palette = qrPalette
  val tint = when (run.conclusionKind) {
    RunConclusionKind.PASSED -> Color(0xFF22C55E)
    RunConclusionKind.FAILED -> Color(0xFFEF4444)
    RunConclusionKind.RUNNING -> Color(0xFFF59E0B)
    RunConclusionKind.OTHER -> Color(0xFF94A3B8)
  }
  val icon = when (run.conclusionKind) {
    RunConclusionKind.PASSED -> Icons.Rounded.Check
    RunConclusionKind.FAILED -> Icons.Rounded.Close
    RunConclusionKind.RUNNING -> Icons.Rounded.Refresh
    RunConclusionKind.OTHER -> Icons.Rounded.PauseCircleOutline
  }

  val infinite = rememberInfiniteTransition(label = "runSpin")
  val spin by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
    label = "runSpinAngle",
  )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardColor,
    border = qrCardBorder(),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("action_run_${run.runNumber}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = run.statusLabel,
          tint = tint,
          modifier = Modifier
            .size(20.dp)
            .rotate(if (run.conclusionKind == RunConclusionKind.RUNNING && !reducedMotion) spin else 0f),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = run.title,
          color = palette.text,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = "${run.workflowName} \u00b7 #${run.runNumber} \u00b7 ${run.branch}",
          color = palette.muted,
          fontSize = 12.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = run.statusLabel,
          color = tint,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = run.relativeTimeLabel,
          color = palette.muted,
          fontSize = 12.sp,
        )
      }
    }
  }
}

@Composable
private fun ShimmerSkeletonList(
  cardColor: Color,
  count: Int,
  reducedMotion: Boolean,
) {
  val palette = qrPalette
  val infinite = rememberInfiniteTransition(label = "shimmer")
  val alpha by infinite.animateFloat(
    initialValue = 0.28f,
    targetValue = 0.65f,
    animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "shimmerAlpha",
  )
  val effectiveAlpha = if (reducedMotion) 0.4f else alpha

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    repeat(count) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = qrCardBorder(),
        modifier = Modifier
          .fillMaxWidth()
          .height(60.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .width(88.dp)
              .height(14.dp)
              .clip(CircleShape)
              .background(palette.muted.copy(alpha = effectiveAlpha)),
          )
          Spacer(Modifier.weight(1f))
          Box(
            modifier = Modifier
              .width(64.dp)
              .height(12.dp)
              .clip(CircleShape)
              .background(palette.muted.copy(alpha = effectiveAlpha * 0.7f)),
          )
        }
      }
    }
  }
}

private fun blendColor(a: Color, b: Color, fraction: Float): Color {
  val f = fraction.coerceIn(0f, 1f)
  return Color(
    red = a.red + (b.red - a.red) * f,
    green = a.green + (b.green - a.green) * f,
    blue = a.blue + (b.blue - a.blue) * f,
    alpha = 1f,
  )
}

private fun openExternalUrl(context: Context, url: String) {
  if (url.isBlank()) return
  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  runCatching { context.startActivity(intent) }
}

private fun canRequestPackageInstalls(context: Context): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    context.packageManager.canRequestPackageInstalls()
  } else {
    true
  }
}

private fun launchApkInstallerFromFile(
  context: Context,
  apkFile: File,
  onShowToast: (String) -> Unit,
) {
  runCatching {
    val uri = ApkUpdateDownloader.getInstallUri(context, apkFile)
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(installIntent)
    onShowToast("Opening Package Installer...")
  }.onFailure {
    onShowToast("Could not open Package Installer. Check install permissions.")
  }
}
