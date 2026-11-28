package com.example.qr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.model.QrDesignConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class CsvTable(
  val headers: List<String>,
  val rows: List<List<String>>,
)

data class BatchRowItem(
  val rowNumber: Int,
  val name: String,
  val content: String,
  val isValid: Boolean,
  val error: String?,
  val designOverride: QrDesignConfig? = null,
)

object BatchQrProcessor {
  fun parseCsv(rawText: String): CsvTable {
    val clean = rawText.removePrefix("\uFEFF")
    val parsedRows = mutableListOf<List<String>>()
    val currentRow = mutableListOf<String>()
    val currentField = StringBuilder()
    var inQuotes = false
    var i = 0

    while (i < clean.length) {
      val ch = clean[i]
      if (inQuotes) {
        if (ch == '"') {
          if (i + 1 < clean.length && clean[i + 1] == '"') {
            currentField.append('"')
            i++
          } else {
            inQuotes = false
          }
        } else {
          currentField.append(ch)
        }
      } else {
        when (ch) {
          '"' -> inQuotes = true
          ',' -> {
            currentRow.add(currentField.toString().trim())
            currentField.clear()
          }
          '\n' -> {
            currentRow.add(currentField.toString().trim())
            currentField.clear()
            if (currentRow.any { it.isNotEmpty() }) parsedRows.add(currentRow.toList())
            currentRow.clear()
          }
          '\r' -> Unit
          else -> currentField.append(ch)
        }
      }
      i++
    }
    if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
      currentRow.add(currentField.toString().trim())
      if (currentRow.any { it.isNotEmpty() }) parsedRows.add(currentRow.toList())
    }

    if (parsedRows.isEmpty()) return CsvTable(emptyList(), emptyList())
    val headers = parsedRows.first().mapIndexed { idx, h -> h.ifBlank { "Column ${idx + 1}" } }
    val dataRows = parsedRows.drop(1).map { row ->
      List(headers.size) { idx -> row.getOrElse(idx) { "" } }
    }
    return CsvTable(headers = headers, rows = dataRows)
  }

  fun buildBatchItems(
    table: CsvTable,
    contentColIndex: Int,
    nameColIndex: Int?,
  ): List<BatchRowItem> {
    return table.rows.mapIndexed { idx, row ->
      val content = row.getOrElse(contentColIndex) { "" }.trim()
      val rawName = if (nameColIndex != null) row.getOrElse(nameColIndex) { "" }.trim() else ""
      val resolvedName = rawName.ifBlank { "qr_row_${idx + 1}" }
      val error = when {
        content.isBlank() -> "Missing QR content in selected column"
        content.toByteArray(Charsets.UTF_8).size > 2953 -> "Content exceeds maximum QR UTF-8 byte length (2953)"
        QrEngine.encode(content, false) == null -> "Unable to encode row content into QR matrix"
        else -> null
      }
      BatchRowItem(
        rowNumber = idx + 1,
        name = resolvedName,
        content = content,
        isValid = error == null,
        error = error,
      )
    }
  }

  suspend fun exportZipAndManifest(
    context: Context,
    items: List<BatchRowItem>,
    sharedDesign: QrDesignConfig,
    resolutionPx: Int = 1024,
  ): ExportResult = withContext(Dispatchers.IO) {
    val validItems = items.filter { it.isValid }
    if (validItems.isEmpty()) {
      return@withContext ExportResult(false, errorMessage = "No valid rows to export.")
    }
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val zipFile = File(dir, "qrstudio_batch_${System.currentTimeMillis()}.zip")
    val manifestRows = mutableListOf("row,name,filename,content,status")

    try {
      ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
        val usedNames = mutableSetOf<String>()
        validItems.forEach { item ->
          val design = item.designOverride ?: sharedDesign
          val matrix = QrEngine.encode(item.content, design.effectiveErrorCorrectionIsHigh)
          if (matrix != null) {
            val base = item.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "qr_${item.rowNumber}" }
            var unique = "$base.png"
            var suffix = 1
            while (!usedNames.add(unique)) {
              unique = "${base}_${suffix++}.png"
            }
            val bmp = QrBitmapRenderer.renderBitmap(matrix, design, resolutionPx, context)
            zos.putNextEntry(ZipEntry(unique))
            bmp.compress(Bitmap.CompressFormat.PNG, 100, zos)
            zos.closeEntry()
            bmp.recycle()
            manifestRows.add("${item.rowNumber},\"${item.name.replace("\"", "\"\"")}\",\"$unique\",\"${item.content.replace("\"", "\"\"")}\",OK")
          }
        }
        zos.putNextEntry(ZipEntry("manifest.csv"))
        zos.write(manifestRows.joinToString("\n").toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
      val uri = androidx.core.content.FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", zipFile
      )
      ExportResult(success = true, filePath = zipFile.absolutePath, shareUri = uri)
    } catch (e: Exception) {
      ExportResult(false, errorMessage = e.localizedMessage ?: "Batch ZIP export failed.")
    }
  }

  suspend fun exportBatchPdf(
    context: Context,
    items: List<BatchRowItem>,
    sharedDesign: QrDesignConfig,
    codesPerPage: Int = 6,
  ): ExportResult = withContext(Dispatchers.IO) {
    val validItems = items.filter { it.isValid }
    if (validItems.isEmpty()) {
      return@withContext ExportResult(false, errorMessage = "No valid rows to export.")
    }
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val pdfFile = File(dir, "qrstudio_batch_${System.currentTimeMillis()}.pdf")
    val bitmaps = mutableListOf<Pair<String, Bitmap>>()
    try {
      validItems.forEach { item ->
        val design = item.designOverride ?: sharedDesign
        val matrix = QrEngine.encode(item.content, design.effectiveErrorCorrectionIsHigh)
        if (matrix != null) {
          bitmaps.add(item.name to QrBitmapRenderer.renderBitmap(matrix, design, 768, context))
        }
      }
      QrExporter.writePdfGrid(
        items = bitmaps,
        pageWidthPt = PdfPaperSize.A4.widthPt,
        pageHeightPt = PdfPaperSize.A4.heightPt,
        marginPt = 32,
        codesPerPage = codesPerPage,
        output = FileOutputStream(pdfFile),
      )
      bitmaps.forEach { it.second.recycle() }
      val uri = androidx.core.content.FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", pdfFile
      )
      ExportResult(success = true, filePath = pdfFile.absolutePath, shareUri = uri)
    } catch (e: Exception) {
      bitmaps.forEach { it.second.recycle() }
      ExportResult(false, errorMessage = e.localizedMessage ?: "Batch PDF export failed.")
    }
  }

  suspend fun exportFilenameCsv(
    context: Context,
    items: List<BatchRowItem>,
  ): ExportResult = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val csvFile = File(dir, "qrstudio_filenames_${System.currentTimeMillis()}.csv")
    return@withContext try {
      val lines = buildList {
        add("row,name,filename,status,error")
        items.forEach { item ->
          val base = item.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "qr_${item.rowNumber}" }
          val filename = if (item.isValid) "$base.png" else ""
          val status = if (item.isValid) "VALID" else "INVALID"
          val err = item.error?.replace("\"", "\"\"").orEmpty()
          add("${item.rowNumber},\"${item.name.replace("\"", "\"\"")}\",\"$filename\",$status,\"$err\"")
        }
      }
      csvFile.writeText(lines.joinToString("\n"), Charsets.UTF_8)
      val uri = androidx.core.content.FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", csvFile
      )
      ExportResult(success = true, filePath = csvFile.absolutePath, shareUri = uri)
    } catch (e: Exception) {
      ExportResult(false, errorMessage = e.localizedMessage ?: "CSV manifest export failed.")
    }
  }

  fun readCsvFromUri(context: Context, uri: Uri): String? {
    return try {
      context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    } catch (_: Exception) {
      null
    }
  }
}
