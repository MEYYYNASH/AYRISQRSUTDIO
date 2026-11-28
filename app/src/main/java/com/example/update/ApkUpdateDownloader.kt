package com.example.update

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class UpdateDownloadState {
  data object Idle : UpdateDownloadState()

  data class Preparing(
    val versionTag: String,
    val fileName: String,
  ) : UpdateDownloadState()

  data class Downloading(
    val versionTag: String,
    val fileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
  ) : UpdateDownloadState() {
    val progressFraction: Float?
      get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
  }

  data class Verifying(
    val versionTag: String,
    val fileName: String,
  ) : UpdateDownloadState()

  data class ReadyToInstall(
    val versionTag: String,
    val fileName: String,
    val apkFilePath: String,
    val compatibility: ApkCompatibilityResult,
    val sha256Verified: Boolean,
    val savedToDownloads: Boolean = false,
  ) : UpdateDownloadState()

  data class Failed(
    val versionTag: String,
    val downloadUrl: String,
    val sha256Url: String?,
    val message: String,
  ) : UpdateDownloadState()
}

object ApkUpdateDownloader {
  private val downloadClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun buildApkFileName(releaseTag: String): String {
    val normalized = releaseTag.trim()
      .replace(Regex("[^A-Za-z0-9._-]"), "")
      .ifBlank { "update" }
    val withPrefix = if (normalized.startsWith("v", ignoreCase = true) || normalized == "update") {
      normalized
    } else {
      "v$normalized"
    }
    return "QRStudio-$withPrefix.apk"
  }

  fun getInstallUri(context: Context, apkFile: File): Uri {
    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile,
    )
  }

  fun parseExpectedSha256(rawText: String): String? {
    val match = Regex("\\b([A-Fa-f0-9]{64})\\b").find(rawText) ?: return null
    return match.groupValues[1].lowercase(Locale.US)
  }

  suspend fun downloadAndVerifyApk(
    context: Context,
    downloadUrl: String,
    releaseTag: String,
    sha256Url: String? = null,
    onProgress: (UpdateDownloadState) -> Unit,
  ): UpdateDownloadState = withContext(Dispatchers.IO) {
    val fileName = buildApkFileName(releaseTag)
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val targetFile = File(updatesDir, fileName)
    val tempFile = File(updatesDir, "$fileName.part")

    onProgress(UpdateDownloadState.Preparing(releaseTag, fileName))

    // Remove older cached APK files so update cache stays lean
    updatesDir.listFiles()?.forEach { existing ->
      if (existing.name != targetFile.name && existing.name != tempFile.name) {
        runCatching { existing.delete() }
      }
    }

    try {
      val request = Request.Builder()
        .url(downloadUrl)
        .get()
        .header("User-Agent", "QRStudio-Android/${UpdateConfig.CURRENT_VERSION}")
        .header("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
        .build()

      val call = downloadClient.newCall(request)
      val response = call.execute()
      response.use { res ->
        if (!res.isSuccessful) {
          return@withContext UpdateDownloadState.Failed(
            versionTag = releaseTag,
            downloadUrl = downloadUrl,
            sha256Url = sha256Url,
            message = "Download failed (HTTP ${res.code}). Please try again.",
          )
        }
        val body = res.body ?: return@withContext UpdateDownloadState.Failed(
          versionTag = releaseTag,
          downloadUrl = downloadUrl,
          sha256Url = sha256Url,
          message = "Empty download response from GitHub.",
        )

        val totalBytes = body.contentLength()
        var downloaded = 0L
        var lastEmitTime = System.currentTimeMillis()
        var lastEmitBytes = 0L
        var speedBps = 0L

        if (tempFile.exists()) tempFile.delete()
        body.byteStream().use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
              currentCoroutineContext().ensureActive()
              val read = input.read(buffer)
              if (read < 0) break
              output.write(buffer, 0, read)
              downloaded += read
              val now = System.currentTimeMillis()
              val dt = now - lastEmitTime
              if (dt >= 220L || (totalBytes > 0L && downloaded >= totalBytes)) {
                if (dt > 0L) {
                  speedBps = ((downloaded - lastEmitBytes) * 1000L) / dt
                }
                lastEmitTime = now
                lastEmitBytes = downloaded
                onProgress(
                  UpdateDownloadState.Downloading(
                    versionTag = releaseTag,
                    fileName = fileName,
                    downloadedBytes = downloaded,
                    totalBytes = totalBytes,
                    speedBytesPerSec = speedBps.coerceAtLeast(0L),
                  ),
                )
              }
            }
            output.flush()
          }
        }
      }

      if (!tempFile.exists() || tempFile.length() == 0L) {
        return@withContext UpdateDownloadState.Failed(
          versionTag = releaseTag,
          downloadUrl = downloadUrl,
          sha256Url = sha256Url,
          message = "Downloaded APK file was empty.",
        )
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }

      onProgress(UpdateDownloadState.Verifying(releaseTag, fileName))

      var shaVerified = false
      if (!sha256Url.isNullOrBlank()) {
        val expectedHash = fetchExpectedSha256(sha256Url)
        if (expectedHash != null) {
          val actualHash = computeFileSha256(targetFile)
          if (!actualHash.equals(expectedHash, ignoreCase = true)) {
            runCatching { targetFile.delete() }
            return@withContext UpdateDownloadState.Failed(
              versionTag = releaseTag,
              downloadUrl = downloadUrl,
              sha256Url = sha256Url,
              message = "Checksum verification failed. The downloaded file may be corrupted.",
            )
          }
          shaVerified = true
        }
      }

      val compat = ApkCompatibilityChecker.inspectApkFile(context, targetFile)
      val savedToDownloads = when (compat) {
        is ApkCompatibilityResult.SignatureMismatch,
        is ApkCompatibilityResult.PackageNameMismatch,
        is ApkCompatibilityResult.VersionDowngrade,
        -> saveApkCopyToDownloads(context, targetFile, fileName)
        else -> false
      }

      val ready = UpdateDownloadState.ReadyToInstall(
        versionTag = releaseTag,
        fileName = fileName,
        apkFilePath = targetFile.absolutePath,
        compatibility = compat,
        sha256Verified = shaVerified,
        savedToDownloads = savedToDownloads,
      )
      onProgress(ready)
      ready
    } catch (ce: CancellationException) {
      runCatching { tempFile.delete() }
      throw ce
    } catch (e: Exception) {
      runCatching { tempFile.delete() }
      UpdateDownloadState.Failed(
        versionTag = releaseTag,
        downloadUrl = downloadUrl,
        sha256Url = sha256Url,
        message = e.message?.takeIf { it.isNotBlank() } ?: "Could not download update package.",
      )
    }
  }

  private fun fetchExpectedSha256(url: String): String? {
    return runCatching {
      val req = Request.Builder()
        .url(url)
        .get()
        .header("User-Agent", "QRStudio-Android/${UpdateConfig.CURRENT_VERSION}")
        .build()
      downloadClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful) return@use null
        parseExpectedSha256(res.body?.string().orEmpty())
      }
    }.getOrNull()
  }

  private fun computeFileSha256(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buf = ByteArray(16 * 1024)
      while (true) {
        val n = input.read(buf)
        if (n < 0) break
        md.update(buf, 0, n)
      }
    }
    return md.digest().joinToString("") { b -> String.format(Locale.US, "%02x", b) }
  }

  fun saveApkCopyToDownloads(context: Context, sourceFile: File, fileName: String): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, fileName)
          put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
          FileInputStream(sourceFile).use { input -> input.copyTo(out) }
        } ?: return false
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
      } else {
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        val dest = File(dir, fileName)
        sourceFile.copyTo(dest, overwrite = true)
        true
      }
    }.getOrDefault(false)
  }

  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
      String.format(Locale.US, "%.1f MB", mb)
    } else {
      String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
  }
}
