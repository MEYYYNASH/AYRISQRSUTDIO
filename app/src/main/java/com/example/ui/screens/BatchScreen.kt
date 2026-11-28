package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInTemplates
import com.example.model.QrDesignConfig
import com.example.model.QrPixelStyle
import com.example.qr.BatchRowItem
import com.example.qr.ExportResult
import com.example.qr.QrExporter
import com.example.ui.BatchUiState
import com.example.ui.components.QrMotion
import com.example.ui.components.QrSharedKeys
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.QrThumbnail
import com.example.ui.components.qrPressFeedback
import com.example.ui.components.qrSharedBounds
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette

@Composable
fun BatchScreen(
  state: BatchUiState,
  onPickCsvUri: (android.net.Uri, String) -> Unit,
  onLoadSample: () -> Unit,
  onSelectColumns: (contentCol: Int, nameCol: Int?) -> Unit,
  onUpdateSharedDesign: (QrDesignConfig) -> Unit,
  onUpdateRowDesign: (rowNumber: Int, QrDesignConfig?) -> Unit,
  onExportZip: ((ExportResult) -> Unit) -> Unit,
  onExportPdf: ((ExportResult) -> Unit) -> Unit,
  onExportCsv: ((ExportResult) -> Unit) -> Unit,
  onSaveFileToUri: (sourcePath: String, targetUri: android.net.Uri) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = qrPalette
  val strings = appStrings
  val context = LocalContext.current

  var customizingRow by remember { mutableStateOf<BatchRowItem?>(null) }
  var pendingSavePath by remember { mutableStateOf<String?>(null) }

  val csvPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val name = uri.lastPathSegment?.substringAfterLast("/") ?: "batch.csv"
      onPickCsvUri(uri, name)
    }
  }

  val saveDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("*/*"),
  ) { targetUri ->
    val src = pendingSavePath
    if (targetUri != null && src != null) {
      onSaveFileToUri(src, targetUri)
    }
    pendingSavePath = null
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    val reducedMotion = isReducedMotion
    Row(
      modifier = Modifier
        .qrSharedBounds(QrSharedKeys.OVERLAY_BATCH)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
      }
      Text(strings.batch, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
      if (state.isBusy) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = palette.accent, strokeWidth = 2.5.dp)
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Import Card
      item {
        QrStaggeredReveal(index = 0) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = palette.card,
          border = qrCardBorder(),
          modifier = Modifier.fillMaxWidth().qrCardElevation(RoundedCornerShape(20.dp), 8.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = if (state.fileName.isBlank()) "Import CSV file" else "Loaded: ${state.fileName}",
              color = palette.text,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier
                  .weight(1f)
                  .height(44.dp)
                  .clip(CircleShape)
                  .background(palette.accent)
                  .qrPressFeedback {
                    csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                  }
                  .testTag("batch_import_csv"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Choose CSV", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
              }
              Row(
                modifier = Modifier
                  .height(44.dp)
                  .clip(CircleShape)
                  .background(palette.background)
                  .qrPressFeedback(onLoadSample)
                  .padding(horizontal = 16.dp)
                  .testTag("batch_load_sample"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Sample CSV", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
              }
            }

            state.table?.let { table ->
              Text("QR content column", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(table.headers.size) { idx ->
                  val active = state.contentColIndex == idx
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .background(if (active) palette.island else palette.background)
                      .clickable { onSelectColumns(idx, state.nameColIndex) }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(table.headers[idx], color = if (active) Color.White else palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }

              Text("Filename / label column", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  val active = state.nameColIndex == null
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .background(if (active) palette.island else palette.background)
                      .clickable { onSelectColumns(state.contentColIndex, null) }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text("Auto", color = if (active) Color.White else palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
                items(table.headers.size) { idx ->
                  val active = state.nameColIndex == idx
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .background(if (active) palette.island else palette.background)
                      .clickable { onSelectColumns(state.contentColIndex, idx) }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(table.headers[idx], color = if (active) Color.White else palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
        }
        }
      }

      item(key = "batch_status_crossfade") {
        AnimatedContent(
          targetState = state.items.isNotEmpty(),
          transitionSpec = { QrMotion.crossfadeSpec(reducedMotion) },
          label = "batchLoadedCrossfade",
        ) { hasItems ->
          if (!hasItems) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = palette.card,
              border = qrCardBorder(),
              modifier = Modifier.fillMaxWidth().qrCardElevation(RoundedCornerShape(20.dp), 5.dp),
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                  text = "Choose a CSV file or load the sample to generate and export QR codes in bulk.",
                  color = palette.muted,
                  fontSize = 13.5.sp,
                )
              }
            }
          } else {
            Spacer(Modifier.height(0.dp))
          }
        }
      }

      if (state.items.isNotEmpty()) {
        // Shared design quick picker
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier.fillMaxWidth().qrCardElevation(RoundedCornerShape(20.dp), 6.dp),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Shared batch style", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BuiltInTemplates.all, key = { it.id }) { tpl ->
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .background(palette.background)
                      .clickable { onUpdateSharedDesign(tpl.design) }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(tpl.name, color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
        }

        // Export actions
        item {
          val validCount = state.items.count { it.isValid }
          val errorCount = state.items.size - validCount
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier.fillMaxWidth().qrCardElevation(RoundedCornerShape(20.dp), 8.dp),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "$validCount valid • $errorCount invalid rows",
                color = if (errorCount > 0) palette.warning else palette.success,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BatchExportBtn(
                  icon = Icons.Rounded.FolderZip,
                  label = "ZIP",
                  onClick = {
                    onExportZip { res ->
                      res.shareUri?.let { QrExporter.shareUri(context, it, "application/zip", "Share Batch ZIP") }
                    }
                  },
                  modifier = Modifier.weight(1f),
                )
                BatchExportBtn(
                  icon = Icons.Rounded.PictureAsPdf,
                  label = "PDF",
                  onClick = {
                    onExportPdf { res ->
                      res.shareUri?.let { QrExporter.shareUri(context, it, "application/pdf", "Share Batch PDF") }
                    }
                  },
                  modifier = Modifier.weight(1f),
                )
                BatchExportBtn(
                  icon = Icons.Rounded.TableChart,
                  label = "CSV",
                  onClick = {
                    onExportCsv { res ->
                      res.shareUri?.let { QrExporter.shareUri(context, it, "text/csv", "Share Filenames CSV") }
                    }
                  },
                  modifier = Modifier.weight(1f),
                )
              }
              state.lastResult?.takeIf { it.success && it.filePath != null }?.let { res ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.background)
                    .clickable {
                      pendingSavePath = res.filePath
                      val ext = res.filePath?.substringAfterLast(".") ?: "zip"
                      saveDocumentLauncher.launch("qrstudio_batch.$ext")
                    }
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Save last export to Files", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // All parsed rows (never silently skip invalid rows!)
        items(state.items, key = { it.rowNumber }) { row ->
          val effDesign = row.designOverride ?: state.sharedDesign
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .animateItem()
              .fillMaxWidth()
              .qrCardElevation(RoundedCornerShape(18.dp), 5.dp),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              if (row.isValid) {
                QrThumbnail(payload = row.content, design = effDesign, size = 46.dp)
              } else {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.danger.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.ErrorOutline, contentDescription = "Invalid row", tint = palette.danger, modifier = Modifier.size(22.dp))
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Row ${row.rowNumber}: ${row.name}", color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (row.isValid) {
                  Text(row.content, color = palette.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                  Text(row.error ?: "Invalid row", color = palette.danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
              }
              if (row.isValid) {
                IconButton(onClick = { customizingRow = row }) {
                  Icon(Icons.Rounded.Tune, contentDescription = "Customize row", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Valid", tint = palette.success, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }

  customizingRow?.let { row ->
    val current = row.designOverride ?: state.sharedDesign
    AlertDialog(
      onDismissRequest = { customizingRow = null },
      containerColor = palette.card,
      title = { Text("Style row ${row.rowNumber}", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pixel style", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(QrPixelStyle.entries) { style ->
              val sel = current.pixelStyle == style
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (sel) palette.accent else palette.background)
                  .clickable {
                    onUpdateRowDesign(row.rowNumber, current.copy(pixelStyle = style))
                    customizingRow = row.copy(designOverride = current.copy(pixelStyle = style))
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(style.label, color = if (sel) Color.White else palette.text, fontSize = 12.sp)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { customizingRow = null }) { Text("Done", color = palette.accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = {
          onUpdateRowDesign(row.rowNumber, null)
          customizingRow = null
        }) { Text("Reset to shared", color = palette.muted) }
      },
    )
  }
}

@Composable
private fun BatchExportBtn(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Row(
    modifier = modifier
      .height(42.dp)
      .clip(CircleShape)
      .background(palette.accent)
      .qrPressFeedback(onClick),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(5.dp))
    Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
  }
}
