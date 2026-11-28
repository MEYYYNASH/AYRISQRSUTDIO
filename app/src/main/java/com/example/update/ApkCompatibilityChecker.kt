package com.example.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class ApkPackageInfo(
  val packageName: String,
  val versionName: String,
  val versionCode: Long,
  val signingCertSha256: String?,
) {
  fun shortFingerprint(): String {
    val clean = signingCertSha256?.replace(":", "").orEmpty()
    if (clean.length < 12) return clean.ifBlank { "Unknown" }
    val first = clean.take(8).chunked(2).joinToString(":")
    val last = clean.takeLast(4).chunked(2).joinToString(":")
    return "$first\u2026$last"
  }
}

sealed class ApkCompatibilityResult {
  data class Compatible(
    val installed: ApkPackageInfo,
    val candidate: ApkPackageInfo,
  ) : ApkCompatibilityResult()

  data class PackageNameMismatch(
    val installed: ApkPackageInfo,
    val candidate: ApkPackageInfo,
  ) : ApkCompatibilityResult()

  data class SignatureMismatch(
    val installed: ApkPackageInfo,
    val candidate: ApkPackageInfo,
  ) : ApkCompatibilityResult()

  data class VersionDowngrade(
    val installed: ApkPackageInfo,
    val candidate: ApkPackageInfo,
  ) : ApkCompatibilityResult()

  data class Unverified(
    val reason: String,
  ) : ApkCompatibilityResult()
}

object ApkCompatibilityChecker {

  fun evaluateCompatibility(
    installed: ApkPackageInfo,
    candidate: ApkPackageInfo,
  ): ApkCompatibilityResult {
    if (installed.packageName != candidate.packageName) {
      return ApkCompatibilityResult.PackageNameMismatch(installed, candidate)
    }
    if (!installed.signingCertSha256.isNullOrBlank() &&
      !candidate.signingCertSha256.isNullOrBlank() &&
      !installed.signingCertSha256.equals(candidate.signingCertSha256, ignoreCase = true)
    ) {
      return ApkCompatibilityResult.SignatureMismatch(installed, candidate)
    }
    if (candidate.versionCode < installed.versionCode) {
      return ApkCompatibilityResult.VersionDowngrade(installed, candidate)
    }
    return ApkCompatibilityResult.Compatible(installed, candidate)
  }

  fun getInstalledAppInfo(context: Context): ApkPackageInfo {
    val pm = context.packageManager
    val pkg = context.packageName
    return runCatching {
      val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(
          pkg,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
      }
      extractPackageInfo(info)
    }.getOrElse {
      ApkPackageInfo(
        packageName = pkg,
        versionName = UpdateConfig.CURRENT_VERSION,
        versionCode = UpdateConfig.CURRENT_VERSION_CODE.toLong(),
        signingCertSha256 = null,
      )
    }
  }

  fun inspectApkFile(
    context: Context,
    apkFile: File,
  ): ApkCompatibilityResult {
    val installed = getInstalledAppInfo(context)
    return try {
      if (!apkFile.exists() || apkFile.length() == 0L) {
        return ApkCompatibilityResult.Unverified("Downloaded APK file is missing or empty.")
      }
      val pm = context.packageManager
      val archiveInfo = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageArchiveInfo(
          apkFile.absolutePath,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
      }) ?: return ApkCompatibilityResult.Unverified("Downloaded file is not a valid Android APK.")

      val candidate = extractPackageInfo(archiveInfo)
      evaluateCompatibility(installed, candidate)
    } catch (e: Exception) {
      ApkCompatibilityResult.Unverified(e.message ?: "Verification skipped.")
    }
  }

  fun inspectDownloadedApk(
    context: Context,
    downloadedUri: Uri,
  ): ApkCompatibilityResult {
    val tempDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val tempFile = File(tempDir, "verify_update_${System.currentTimeMillis()}.apk")
    return try {
      val copied = context.contentResolver.openInputStream(downloadedUri)?.use { input ->
        tempFile.outputStream().use { output ->
          input.copyTo(output)
        }
        true
      } ?: false
      if (!copied || !tempFile.exists() || tempFile.length() == 0L) {
        return ApkCompatibilityResult.Unverified("Could not read downloaded APK for verification.")
      }
      inspectApkFile(context, tempFile)
    } catch (e: Exception) {
      ApkCompatibilityResult.Unverified(e.message ?: "Verification skipped.")
    } finally {
      runCatching { tempFile.delete() }
    }
  }

  private fun extractPackageInfo(info: PackageInfo): ApkPackageInfo {
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      info.longVersionCode
    } else {
      @Suppress("DEPRECATION")
      info.versionCode.toLong()
    }
    val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val signingInfo = info.signingInfo
      val sigs = when {
        signingInfo == null -> null
        signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
        else -> signingInfo.signingCertificateHistory
      }
      sigs?.firstOrNull()?.toByteArray()
    } else {
      @Suppress("DEPRECATION")
      info.signatures?.firstOrNull()?.toByteArray()
    }

    return ApkPackageInfo(
      packageName = info.packageName.orEmpty(),
      versionName = info.versionName.orEmpty().ifBlank { "0.0.0" },
      versionCode = code,
      signingCertSha256 = certBytes?.let { sha256Hex(it) },
    )
  }

  fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
  }
}
