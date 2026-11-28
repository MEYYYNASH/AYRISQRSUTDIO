package com.example.update

import java.io.File
import java.security.MessageDigest

object ApkChecksumVerifier {
  fun computeSha256(file: File): String? {
    if (!file.exists()) return null
    return runCatching {
      val digest = MessageDigest.getInstance("SHA-256")
      file.inputStream().use { input ->
        val buffer = ByteArray(8192)
        var read = input.read(buffer)
        while (read != -1) {
          digest.update(buffer, 0, read)
          read = input.read(buffer)
        }
      }
      digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
  }

  fun verify(apkFile: File, expectedChecksum: String?): Boolean {
    if (expectedChecksum.isNullOrBlank()) return true
    val computed = computeSha256(apkFile) ?: return false
    return computed.equals(expectedChecksum.trim(), ignoreCase = true)
  }
}
