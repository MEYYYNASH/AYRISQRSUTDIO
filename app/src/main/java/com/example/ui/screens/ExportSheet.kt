package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qr.ExportFormat
import com.example.qr.ExportResult
import com.example.qr.PdfPaperSize
import com.example.qr.QrEngine
import com.example.qr.QrExporter
import com.example.qr.QrMatrix
import com.example.ui.ExportSheetState
import com.example.ui.components.QrCodePreviewCard
import com.example.ui.components.QrExportStyleCustomizer
import com.example.ui.components.ReadabilityStatusBanner
import com.example.ui.components.qrPressFeedback
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.appStrings
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
  state: ExportSheetState,
  language: AppLanguage,
  onUpdateConfig: ((ExportSheetState) -> ExportSheetState) -> Unit,
  onSaveToGallery: () -> Unit,
  onExportToCache: ((ExportResult) -> Unit) -> Unit,
  onSaveToSafUri: (sourcePath: String, targetUri: android.net.Uri) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = qrPalette
  val strings = appStrings
  val context = LocalContext.current
  val isKhmer = language == AppLanguage.KHMER
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var pendingSourcePath by remember { mutableStateOf<String?>(null) }
  var customResText by remember(state.pngSizePx) { mutableStateOf(state.pngSizePx.toString()) }
  var customPdfWidthText by remember(state.pdfWidthPt) { mutableStateOf(state.pdfWidthPt.toString()) }
  var customPdfHeightText by remember(state.pdfHeightPt) { mutableStateOf(state.pdfHeightPt.toString()) }

  val effectivePreviewDesign = remember(state.design, state.transparentBg) {
    state.design.copy(transparentBackground = state.transparentBg)
  }
  val previewMatrix by produceState<QrMatrix?>(
    initialValue = null,
    key1 = state.payload,
    key2 = effectivePreviewDesign.effectiveErrorCorrectionIsHigh,
  ) {
    val safePayload = state.payload.ifBlank { "https://qrstudio.app" }
    value = withContext(Dispatchers.Default) {
      QrEngine.encode(safePayload, effectivePreviewDesign.effectiveErrorCorrectionIsHigh)
    }
  }

  val saveFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(state.format.mimeType),
  ) { uri ->
    val src = pendingSourcePath
    if (uri != null && src != null) {
      onSaveToSafUri(src, uri)
    }
    pendingSourcePath = null
  }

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
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(strings.export, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

      // Live Pre-Export QR Preview
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = qrCardBorder(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("export_live_preview"),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          QrCodePreviewCard(
            matrix = previewMatrix,
            design = effectivePreviewDesign,
            maxQrWidth = 152.dp,
          )
        }
      }

      // Pre-Export Foreground/Background Colors & Frame Patterns Customizer
      QrExportStyleCustomizer(
        design = state.design,
        initialDesign = state.initialDesign,
        transparentBackground = state.transparentBg,
        isKhmer = isKhmer,
        onUpdateDesign = { transform ->
          onUpdateConfig { current ->
            val updated = transform(current.design)
            current.copy(
              design = updated,
              transparentBg = updated.transparentBackground,
            )
          }
        },
        onTransparentBackgroundChange = { transparent ->
          onUpdateConfig { current ->
            current.copy(
              transparentBg = transparent,
              design = current.design.copy(transparentBackground = transparent),
            )
          }
        },
        onReset = {
          onUpdateConfig { current ->
            current.copy(
              design = current.initialDesign,
              transparentBg = current.initialDesign.transparentBackground,
            )
          }
        },
      )

      // Format Segmented Control
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(palette.background)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ExportFormat.entries.forEach { fmt ->
          val active = state.format == fmt
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) palette.island else Color.Transparent)
              .clickable { onUpdateConfig { it.copy(format = fmt) } }
              .testTag("export_format_${fmt.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(fmt.label, color = if (active) Color.White else palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      when (state.format) {
        ExportFormat.PNG -> {
          Text("Resolution (px)", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(512, 1024, 2048, 4096).forEach { res ->
              val active = state.pngSizePx == res
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (active) palette.accent else palette.background)
                  .clickable { onUpdateConfig { it.copy(pngSizePx = res) } },
                contentAlignment = Alignment.Center,
              ) {
                Text("${res}", color = if (active) Color.White else palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          QrLabeledInput(
            label = "Custom dimension (px)",
            required = false,
            value = customResText,
            onValueChange = { raw ->
              val clean = raw.filter { it.isDigit() }.take(4)
              customResText = clean
              clean.toIntOrNull()?.takeIf { it in 128..4096 }?.let { v ->
                onUpdateConfig { it.copy(pngSizePx = v) }
              }
            },
            placeholder = "1024",
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Transparent background", color = palette.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(
              checked = state.transparentBg,
              onCheckedChange = { on ->
                onUpdateConfig {
                  it.copy(
                    transparentBg = on,
                    design = it.design.copy(transparentBackground = on),
                  )
                }
              },
              colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
              modifier = Modifier.testTag("export_transparent_switch"),
            )
          }
        }

        ExportFormat.SVG -> {
          Text(
            text = "Exports crisp vector XML preserving module shapes, corner eyes, gradients, frames, and captions for print and design tools.",
            color = palette.muted,
            fontSize = 13.sp,
          )
        }

        ExportFormat.PDF -> {
          Text("Paper size", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfPaperSize.entries.forEach { paper ->
              val active = state.pdfPaperLabel == paper.label
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (active) palette.accent else palette.background)
                  .clickable {
                    onUpdateConfig {
                      it.copy(
                        pdfPaperLabel = paper.label,
                        pdfWidthPt = paper.widthPt,
                        pdfHeightPt = paper.heightPt,
                      )
                    }
                  },
                contentAlignment = Alignment.Center,
              ) {
                Text(paper.label, color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          if (state.pdfPaperLabel == PdfPaperSize.CUSTOM.label) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              QrLabeledInput(
                label = "Width (pt)",
                required = false,
                value = customPdfWidthText,
                onValueChange = { raw ->
                  val clean = raw.filter { it.isDigit() }.take(4)
                  customPdfWidthText = clean
                  clean.toIntOrNull()?.takeIf { it in 200..2000 }?.let { w ->
                    onUpdateConfig { it.copy(pdfWidthPt = w) }
                  }
                },
                placeholder = "595",
                modifier = Modifier.weight(1f),
              )
              QrLabeledInput(
                label = "Height (pt)",
                required = false,
                value = customPdfHeightText,
                onValueChange = { raw ->
                  val clean = raw.filter { it.isDigit() }.take(4)
                  customPdfHeightText = clean
                  clean.toIntOrNull()?.takeIf { it in 200..2000 }?.let { h ->
                    onUpdateConfig { it.copy(pdfHeightPt = h) }
                  }
                },
                placeholder = "842",
                modifier = Modifier.weight(1f),
              )
            }
          }
          Text("QR codes per page", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 4, 6, 9).forEach { count ->
              val active = state.pdfCodesPerPage == count
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (active) palette.accent else palette.background)
                  .clickable { onUpdateConfig { it.copy(pdfCodesPerPage = count) } },
                contentAlignment = Alignment.Center,
              ) {
                Text("$count", color = if (active) Color.White else palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      if (state.isExporting) {
        LinearProgressIndicator(
          progress = { state.progress },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
          color = palette.accent,
          trackColor = palette.line,
        )
      }

      state.result?.let { res ->
        if (res.success) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(palette.success.copy(alpha = 0.12f))
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Created ${res.filePath}", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
          }
          res.readabilityReport?.let { report ->
            ReadabilityStatusBanner(report = report, isKhmer = isKhmer)
          }
        }
      }

      // Action buttons
      if (state.format == ExportFormat.PNG) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .qrPressFeedback(onSaveToGallery)
            .testTag("export_save_gallery"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Save to Gallery", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .clip(CircleShape)
            .background(palette.background)
            .qrPressFeedback {
              onExportToCache { res ->
                res.filePath?.let { path ->
                  pendingSourcePath = path
                  val safeBase = state.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "qrstudio_qr" }
                  saveFileLauncher.launch("$safeBase.${state.format.extension}")
                }
              }
            }
            .testTag("export_save_files"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = palette.text, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Save to Files", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }

        Row(
          modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .clip(CircleShape)
            .background(if (state.format == ExportFormat.PNG) palette.background else palette.accent)
            .qrPressFeedback {
              onExportToCache { res ->
                res.shareUri?.let { uri ->
                  QrExporter.shareUri(context, uri, state.format.mimeType, "Share ${state.format.label}")
                }
              }
            }
            .testTag("export_share"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          val fg = if (state.format == ExportFormat.PNG) palette.text else Color.White
          Icon(Icons.Rounded.Share, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.share, color = fg, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
