package com.example

import com.example.model.BuiltInTemplates
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
import com.example.model.QrFrameStyle
import com.example.model.QrLogoPreset
import com.example.model.QrPayloadEncoder
import com.example.model.QrPayloadParser
import com.example.model.QrPixelStyle
import com.example.model.QrType
import com.example.qr.BatchQrProcessor
import com.example.qr.QrEngine
import com.example.qr.QrExporter
import com.example.qr.QrMatrix
import com.example.qr.QrReadabilityChecker
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.KhmerStrings
import com.example.ui.theme.QrThemes
import com.example.update.ApkCompatibilityChecker
import com.example.update.ApkCompatibilityResult
import com.example.update.ApkPackageInfo
import com.example.update.ApkUpdateDownloader
import com.example.update.GitHubApiResult
import com.example.update.GitHubUpdateRepository
import com.example.update.GitHubUpdateService
import com.example.update.ReleaseAsset
import com.example.update.RunConclusionKind
import com.example.update.UpdateConfig
import com.example.update.UpdateHeroState
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrEngineAndExportTest {

  private fun decodeMatrix(matrix: QrMatrix): String {
    val quiet = 4
    val scale = 4
    val scaledW = (matrix.size + quiet * 2) * scale
    val pixels = IntArray(scaledW * scaledW) { idx ->
      val px = (idx % scaledW) / scale - quiet
      val py = (idx / scaledW) / scale - quiet
      val isDark = px in 0 until matrix.size && py in 0 until matrix.size && matrix.get(px, py)
      if (isDark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    val source = RGBLuminanceSource(scaledW, scaledW, pixels)
    val hints = mapOf(DecodeHintType.CHARACTER_SET to "UTF-8", DecodeHintType.TRY_HARDER to true)
    return MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
  }

  @Test
  fun `all 21 qr types encode valid payloads and decode identically including khmer utf8`() {
    val cases = listOf(
      QrType.WEBSITE to QrFormState(url = "example.com/menu"),
      QrType.WIFI to QrFormState(wifiSsid = "Cafe;WiFi", wifiPassword = "pass:123", wifiSecurity = "WPA", wifiHidden = true),
      QrType.TEXT to QrFormState(textBody = "សួស្តី QRStudio Khmer UTF-8 Test"),
      QrType.CONTACT to QrFormState(firstName = "Sokha", lastName = "Chan", phone = "+85512345678", email = "sokha@example.com"),
      QrType.PHONE to QrFormState(phone = "+85512345678"),
      QrType.SMS to QrFormState(phone = "+85512345678", message = "Hello"),
      QrType.EMAIL to QrFormState(email = "hello@qrstudio.app", subject = "Hi", message = "Body"),
      QrType.WHATSAPP to QrFormState(phone = "85512345678", message = "Order #1"),
      QrType.TELEGRAM to QrFormState(socialInput = "@qrstudio"),
      QrType.LOCATION to QrFormState(latitude = "11.5564", longitude = "104.9282", locationLabel = "Phnom Penh"),
      QrType.EVENT to QrFormState(eventTitle = "Launch", startDate = "2026-12-01", startTime = "09:00", endDate = "2026-12-01", endTime = "10:00"),
      QrType.FACEBOOK to QrFormState(socialInput = "qrstudio"),
      QrType.INSTAGRAM to QrFormState(socialInput = "qrstudio"),
      QrType.TIKTOK to QrFormState(socialInput = "qrstudio"),
      QrType.YOUTUBE to QrFormState(socialInput = "qrstudio"),
      QrType.LINKEDIN to QrFormState(socialInput = "qrstudio"),
      QrType.X_TWITTER to QrFormState(socialInput = "qrstudio"),
      QrType.APP to QrFormState(url = "https://play.google.com/store/apps/details?id=com.example"),
      QrType.FILE to QrFormState(url = "https://example.com/file.pdf"),
      QrType.COUPON to QrFormState(couponCode = "SAVE20", couponOffer = "20% Off"),
      QrType.PAYMENT to QrFormState(paymentProvider = "PAYPAL", paymentHandle = "qrstudio", paymentAmount = "10.00"),
    )

    cases.forEach { (type, form) ->
      val encoded = QrPayloadEncoder.encodeAndValidate(type, form)
      assertTrue("Expected valid payload for $type, got errors: ${encoded.fieldErrors}", encoded.isValid)
      val matrix = QrEngine.encode(encoded.payload, highErrorCorrection = false)
      assertNotNull("Matrix null for $type", matrix)
      val decoded = decodeMatrix(matrix!!)
      assertEquals("Round-trip mismatch for $type", encoded.payload, decoded)
    }
  }

  @Test
  fun `design configuration serializes cleanly and keeps underlying payload separate`() {
    val design = QrDesignConfig(
      foregroundColor = 0xFF1E3A8A,
      backgroundColor = 0xFFEAF0FF,
      pixelStyle = QrPixelStyle.ROUNDED,
      logoPreset = QrLogoPreset.STAR,
      captionText = "Scan to visit",
      gradientEnabled = true,
    )
    assertTrue(design.effectiveErrorCorrectionIsHigh)
    val restored = QrDesignConfig.fromJson(design.toJson())
    assertEquals(design, restored)

    val payload = "https://qrstudio.app/khmer/សួស្តី"
    val matrix = QrEngine.encode(payload, restored.effectiveErrorCorrectionIsHigh)!!
    assertEquals(payload, decodeMatrix(matrix))
  }

  @Test
  fun `invalid inputs and event end before start are rejected`() {
    val badUrl = QrPayloadEncoder.encodeAndValidate(QrType.WEBSITE, QrFormState(url = "not a url"))
    assertFalse(badUrl.isValid)
    assertTrue(badUrl.fieldErrors.containsKey("url"))

    val badEvent = QrPayloadEncoder.encodeAndValidate(
      QrType.EVENT,
      QrFormState(
        eventTitle = "Test",
        startDate = "2026-12-05",
        startTime = "14:00",
        endDate = "2026-12-05",
        endTime = "12:00",
      ),
    )
    assertFalse(badEvent.isValid)
    assertTrue(badEvent.fieldErrors.containsKey("endDate"))
  }

  @Test
  fun `suspicious url patterns are flagged and parsed types match`() {
    val shortener = QrPayloadParser.parse("https://bit.ly/3xyz")
    assertTrue(shortener.urlAnalysis?.isSuspicious == true)

    val httpIp = QrPayloadParser.parse("http://192.168.1.10/login")
    assertTrue(httpIp.urlAnalysis?.isSuspicious == true)

    val clean = QrPayloadParser.parse("https://developer.android.com/jetpack")
    assertFalse(clean.urlAnalysis?.isSuspicious == true)

    val wifi = QrPayloadParser.parse("WIFI:T:WPA;S:Cafe\\;Guest;P:secret123;;")
    assertEquals(QrType.WIFI, wifi.detectedType)
    assertEquals("Cafe;Guest", wifi.wifiSsid)
    assertEquals("secret123", wifi.wifiPassword)
  }

  @Test
  fun `batch csv parsing keeps invalid rows with errors and svg builder produces valid svg`() {
    val csv = "\uFEFFurl,name\n\"https://example.com/a,b\",Alpha\n,MissingURL\nhttps://example.com/c,Gamma"
    val table = BatchQrProcessor.parseCsv(csv)
    assertEquals(3, table.rows.size)

    val items = BatchQrProcessor.buildBatchItems(table, 0, 1)
    assertEquals(3, items.size)
    assertTrue(items[0].isValid)
    assertFalse(items[1].isValid)
    assertNotNull(items[1].error)
    assertTrue(items[2].isValid)

    val matrix = QrEngine.encode("https://qrstudio.app", false)!!
    val svg = QrExporter.buildSvgString(matrix, BuiltInTemplates.all.first().design, 1024)
    assertTrue(svg.contains("<svg"))
    assertTrue(svg.contains("Scan to visit"))
  }

  @Test
  fun `all six themes and khmer strings are populated`() {
    assertEquals(6, QrThemes.all.size)
    assertEquals(5, BuiltInTemplates.all.size)
    assertTrue(KhmerStrings.tabHome.isNotBlank())
    assertTrue(EnglishStrings.tabHome.isNotBlank())
  }

  @Test
  fun `update service compares versions picks apk asset and parses github json`() {
    assertEquals("1.1.6", UpdateConfig.CURRENT_VERSION)
    assertEquals(10, UpdateConfig.CURRENT_VERSION_CODE)
    assertEquals("MEYYYNASH/AYRISQRSUTDIO", UpdateConfig.DEFAULT_REPO)
    assertTrue(GitHubUpdateService.compareVersions("v1.2.0", "1.1.6") > 0)
    assertEquals(0, GitHubUpdateService.compareVersions("v1.1.6", "1.1.6"))
    assertTrue(GitHubUpdateService.compareVersions("1.1.5", "1.1.6") < 0)

    val (apkUrl, apkSize) = GitHubUpdateService.pickBestDownloadUrlAndSize(
      assets = listOf(
        ReleaseAsset("notes.txt", "https://example.com/notes.txt", 1024L),
        ReleaseAsset("qrstudio-v1.2.0.apk", "https://example.com/app.apk", 18_000_000L),
      ),
      fallbackHtmlUrl = "https://github.com/owner/repo/releases/tag/v1.2.0",
    )
    assertEquals("https://example.com/app.apk", apkUrl)
    assertEquals(18_000_000L, apkSize)

    val (fallbackUrl, fallbackSize) = GitHubUpdateService.pickBestDownloadUrlAndSize(
      assets = emptyList(),
      fallbackHtmlUrl = "https://github.com/owner/repo/releases/tag/v1.2.0",
    )
    assertEquals("https://github.com/owner/repo/releases/tag/v1.2.0", fallbackUrl)
    assertEquals(null, fallbackSize)

    val releasesJson = """
      [
        {
          "id": 10,
          "tag_name": "v1.2.0",
          "name": "QRStudio v1.2.0",
          "draft": true,
          "prerelease": false,
          "published_at": "2026-11-27T10:00:00Z",
          "html_url": "https://github.com/o/r/releases/tag/v1.2.0",
          "body": "- Draft item",
          "assets": []
        },
        {
          "id": 11,
          "tag_name": "v1.1.0",
          "name": "QRStudio v1.1.0",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-11-26T10:00:00Z",
          "html_url": "https://github.com/o/r/releases/tag/v1.1.0",
          "body": "### Highlights\n- **Fast** APK build",
          "assets": [
            {"name": "app.apk", "browser_download_url": "https://dl/app.apk", "size": 10485760}
          ]
        }
      ]
    """.trimIndent()
    assertTrue(GitHubUpdateService.compareVersions("1.1.0-beta.1", "1.1.0") < 0)
    assertTrue(GitHubUpdateService.compareVersions("1.1.0-beta.2", "1.1.0-beta.1") > 0)
    assertEquals(
      "MEYYYNASH/AYRISQRSUTDIO",
      GitHubUpdateRepository.normalizeRepoSlug("https://www.github.com/MEYYYNASH/AYRISQRSUTDIO/releases"),
    )

    val parsedReleases = GitHubUpdateService.parseReleasesJson(releasesJson, "1.0.1")
    assertEquals(1, parsedReleases.size)
    assertEquals("v1.1.0", parsedReleases.first().displayVersion)
    assertTrue(parsedReleases.first().isLatest)
    assertEquals("https://dl/app.apk", parsedReleases.first().downloadUrl)
    assertEquals("10.0 MB", parsedReleases.first().downloadSizeLabel)
  }

  @Test
  fun `okhttp github update repository parses releases runs and rate limits for v1_0_1`() = runBlocking {
    val jsonMediaType = "application/json".toMediaType()
    val nowMs = 1_795_834_400_000L

    val successClient = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val path = chain.request().url.encodedPath
        val body = when {
          path.endsWith("/releases") -> """
            [
              {
                "id": 99,
                "tag_name": "v1.0.2",
                "name": "QRStudio v1.0.2",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-11-27T18:00:00Z",
                "html_url": "https://github.com/MEYYYNASH/AYRISQR/releases/tag/v1.0.2",
                "body": "- Improved update checker",
                "assets": [
                  {"name": "app-debug.apk", "browser_download_url": "https://dl/app-debug.apk", "size": 12582912}
                ]
              },
              {
                "id": 98,
                "tag_name": "v1.0.1",
                "name": "QRStudio v1.0.1",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-11-26T18:00:00Z",
                "html_url": "https://github.com/MEYYYNASH/AYRISQR/releases/tag/v1.0.1",
                "body": "- Base build",
                "assets": []
              }
            ]
          """.trimIndent()
          path.endsWith("/actions/runs") -> """
            {
              "workflow_runs": [
                {
                  "id": 501,
                  "display_title": "Release v1.0.2",
                  "name": "Build APK & Release",
                  "run_number": 12,
                  "head_branch": "main",
                  "status": "completed",
                  "conclusion": "success",
                  "updated_at": "2026-11-27T17:55:00Z",
                  "html_url": "https://github.com/MEYYYNASH/AYRISQR/actions/runs/501"
                }
              ]
            }
          """.trimIndent()
          else -> "{}"
        }
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .header("X-RateLimit-Remaining", "58")
          .body(body.toResponseBody(jsonMediaType))
          .build()
      }
      .build()

    val repoHelper = GitHubUpdateRepository(client = successClient)
    val sheetData = repoHelper.checkForUpdates(
      installedVersion = "1.0.1",
      repo = "MEYYYNASH/AYRISQRSUTDIO",
      nowEpochMs = nowMs,
    )
    assertEquals(UpdateHeroState.UPDATE_AVAILABLE, sheetData.heroState)
    assertEquals("v1.0.1", sheetData.installedVersion)
    assertEquals("v1.0.2", sheetData.latestVersion)
    assertEquals("https://dl/app-debug.apk", sheetData.latestDownloadUrl)
    assertEquals(2, sheetData.releases.size)
    assertTrue(sheetData.releases[1].isInstalled)
    assertEquals(1, sheetData.workflowRuns.size)
    assertEquals(1, sheetData.buildHealth.passedCount)
    assertFalse(sheetData.actionsUnavailable)

    val rateLimitClient = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val path = chain.request().url.encodedPath
        if (path.endsWith("/releases")) {
          Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(403)
            .message("Forbidden")
            .header("X-RateLimit-Remaining", "0")
            .header("X-RateLimit-Reset", ((nowMs / 1000L) + 600L).toString())
            .body("""{"message":"API rate limit exceeded"}""".toResponseBody(jsonMediaType))
            .build()
        } else {
          Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .header("Retry-After", "120")
            .body("{}".toResponseBody(jsonMediaType))
            .build()
        }
      }
      .build()

    val rateLimitedRepo = GitHubUpdateRepository(client = rateLimitClient)
    val rateLimitedReleases = rateLimitedRepo.fetchReleases("MEYYYNASH/AYRISQRSUTDIO", nowEpochMs = nowMs)
    assertTrue(rateLimitedReleases is GitHubApiResult.RateLimited)
    val limitedSheet = rateLimitedRepo.checkForUpdates("1.0.1", "MEYYYNASH/AYRISQRSUTDIO", nowEpochMs = nowMs)
    assertEquals(UpdateHeroState.ERROR, limitedSheet.heroState)
    assertTrue(limitedSheet.statusMessage.contains("rate limit", ignoreCase = true))

    val retryRuns = rateLimitedRepo.fetchWorkflowRuns("MEYYYNASH/AYRISQRSUTDIO", nowEpochMs = nowMs)
    assertTrue(retryRuns is GitHubApiResult.RateLimited)
    assertTrue((retryRuns as GitHubApiResult.RateLimited).message.contains("2m"))

    var capturedAuthHeader: String? = null
    val privateRepoClient = OkHttpClient.Builder()
      .addInterceptor { chain ->
        capturedAuthHeader = chain.request().header("Authorization")
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(404)
          .message("Not Found")
          .body("""{"message":"Not Found"}""".toResponseBody(jsonMediaType))
          .build()
      }
      .build()

    val privateRepoHelper = GitHubUpdateRepository(client = privateRepoClient)
    val notFoundSheet = privateRepoHelper.checkForUpdates(
      installedVersion = "1.1.2",
      repo = "MEYYYNASH/AYRISQRSUTDIO",
      nowEpochMs = nowMs,
      githubToken = "",
    )
    assertEquals(UpdateHeroState.ERROR, notFoundSheet.heroState)
    assertTrue(notFoundSheet.isPrivateOrNotFoundError)
    assertTrue(notFoundSheet.statusMessage.contains("MEYYYNASH/AYRISQRSUTDIO"))
    assertFalse(notFoundSheet.statusMessage.contains("Source", ignoreCase = true))
    assertEquals(null, capturedAuthHeader)

    privateRepoHelper.checkForUpdates(
      installedVersion = "1.1.2",
      repo = "MEYYYNASH/AYRISQRSUTDIO",
      nowEpochMs = nowMs,
      githubToken = "ghp_test_token_123",
    )
    assertEquals("Bearer ghp_test_token_123", capturedAuthHeader)
  }

  @Test
  fun `apk compatibility checker detects compatible upgrades signature mismatches package mismatches and downgrades`() {
    val installed = ApkPackageInfo(
      packageName = "com.aistudio.qrstudio.kxmqvr",
      versionName = "1.1.1",
      versionCode = 5L,
      signingCertSha256 = "AA:BB:CC:DD:EE:FF:00:11:22:33",
    )

    val matchingUpgrade = installed.copy(versionName = "1.1.2", versionCode = 6L)
    assertTrue(
      ApkCompatibilityChecker.evaluateCompatibility(installed, matchingUpgrade) is ApkCompatibilityResult.Compatible,
    )

    val wrongSignature = matchingUpgrade.copy(signingCertSha256 = "99:88:77:66:55:44:33:22:11:00")
    assertTrue(
      ApkCompatibilityChecker.evaluateCompatibility(installed, wrongSignature) is ApkCompatibilityResult.SignatureMismatch,
    )

    val wrongPackage = matchingUpgrade.copy(packageName = "com.example.other")
    assertTrue(
      ApkCompatibilityChecker.evaluateCompatibility(installed, wrongPackage) is ApkCompatibilityResult.PackageNameMismatch,
    )

    val downgrade = installed.copy(versionName = "1.1.0", versionCode = 4L)
    assertTrue(
      ApkCompatibilityChecker.evaluateCompatibility(installed, downgrade) is ApkCompatibilityResult.VersionDowngrade,
    )

    val sameVersionReinstall = installed.copy(versionName = "1.1.2", versionCode = 6L)
    assertTrue(
      ApkCompatibilityChecker.evaluateCompatibility(sameVersionReinstall, sameVersionReinstall) is ApkCompatibilityResult.Compatible,
    )
  }

  @Test
  fun `asset picker prioritizes versioned QRStudio apk and matches build track`() {
    val mixedAssets = listOf(
      ReleaseAsset("app-release.apk", "https://dl/app-release.apk", 40_000_000L),
      ReleaseAsset("app-debug.apk", "https://dl/app-debug.apk", 42_000_000L),
      ReleaseAsset("QRStudio-v1.1.6.apk", "https://dl/QRStudio-v1.1.6.apk", 44_000_000L),
      ReleaseAsset("QRStudio-v1.1.6.apk.sha256", "https://dl/QRStudio-v1.1.6.apk.sha256", 86L),
    )
    val picked = GitHubUpdateService.pickBestAsset(mixedAssets, preferDebug = true, preferredTag = "v1.1.6")
    assertEquals("QRStudio-v1.1.6.apk", picked?.name)

    val ayrisAssets = listOf(
      ReleaseAsset("app-release.apk", "https://dl/app-release.apk", 40_000_000L),
      ReleaseAsset("AYRISQRSUTDIO-v1.1.6.apk", "https://dl/AYRISQRSUTDIO-v1.1.6.apk", 40_000_000L),
      ReleaseAsset("AYRISQRSUTDIO-v1.1.6.apk.sha256", "https://dl/AYRISQRSUTDIO-v1.1.6.apk.sha256", 92L),
      ReleaseAsset("output-metadata.json", "https://dl/output-metadata.json", 400L),
      ReleaseAsset("version.json", "https://dl/version.json", 512L),
    )
    assertEquals("AYRISQRSUTDIO-v1.1.6.apk", GitHubUpdateService.pickBestAsset(ayrisAssets, preferredTag = "v1.1.6")?.name)

    val legacyAssets = listOf(
      ReleaseAsset("app-release.apk", "https://dl/app-release.apk", 40_000_000L),
      ReleaseAsset("app-debug.apk", "https://dl/app-debug.apk", 42_000_000L),
    )
    assertEquals("app-debug.apk", GitHubUpdateService.pickBestAsset(legacyAssets, preferDebug = true)?.name)
    assertEquals("app-release.apk", GitHubUpdateService.pickBestAsset(legacyAssets, preferDebug = false)?.name)

    assertEquals("QRStudio-v1.1.6.apk", ApkUpdateDownloader.buildApkFileName("1.1.6"))
    assertEquals("QRStudio-v1.1.6.apk", ApkUpdateDownloader.buildApkFileName("v1.1.6"))
    assertEquals(
      "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      ApkUpdateDownloader.parseExpectedSha256(
        "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF  QRStudio-v1.1.6.apk\n",
      ),
    )
  }

  @Test
  fun `all frame patterns and foreground background colors serialize and export to svg`() {
    val matrix = QrEngine.encode("https://qrstudio.app/v113", highErrorCorrection = false)!!
    assertEquals(7, QrFrameStyle.entries.size)
    assertTrue(QrDesignConfig.ColorPairPresets.size >= 6)
    assertTrue(QrDesignConfig.BackgroundSwatchColors.size >= 12)

    QrFrameStyle.entries.forEach { style ->
      val cfg = QrDesignConfig(
        foregroundColor = 0xFF1E3A8A,
        backgroundColor = 0xFFECFDF5,
        frameStyle = style,
        frameColor = 0xFF2563EB,
        frameThicknessDp = 4f,
        captionText = if (style == QrFrameStyle.SCAN_BADGE) "SCAN NOW" else "",
      )
      assertEquals(cfg, QrDesignConfig.fromJson(cfg.toJson()))
      val svg = QrExporter.buildSvgString(matrix, cfg, 1024)
      assertTrue("SVG missing root for $style", svg.contains("<svg"))
      assertTrue("SVG missing fg hex for $style", svg.contains("#1E3A8A"))
      assertTrue("SVG missing bg hex for $style", svg.contains("#ECFDF5"))
      when (style) {
        QrFrameStyle.DASHED -> assertTrue(svg.contains("stroke-dasharray="))
        QrFrameStyle.CORNERS -> assertTrue(svg.contains("<path d=\"M "))
        QrFrameStyle.SCAN_BADGE -> assertTrue(svg.contains("SCAN NOW"))
        QrFrameStyle.DOUBLE -> assertTrue(svg.split("stroke=\"#2563EB\"").size >= 3)
        else -> Unit
      }
    }
  }

  @Test
  fun `yuv camera fallback decodes standard inverted strided and khmer qr codes`() {
    val payload = "https://qrstudio.app/scan/សួស្តី-1.1.4"
    val matrix = QrEngine.encode(payload, highErrorCorrection = true)!!
    val quiet = 4
    val scale = 6
    val width = (matrix.size + quiet * 2) * scale
    val height = width
    val rowStride = width + 16 // Simulate CameraX hardware stride padding

    fun buildYPlane(inverted: Boolean): ByteArray {
      val bytes = ByteArray(rowStride * height)
      for (y in 0 until height) {
        for (x in 0 until width) {
          val mx = x / scale - quiet
          val my = y / scale - quiet
          val isDark = mx in 0 until matrix.size && my in 0 until matrix.size && matrix.get(mx, my)
          val luma = if (isDark != inverted) 16 else 240
          bytes[y * rowStride + x] = luma.toByte()
        }
      }
      return bytes
    }

    val standardDecoded = QrEngine.decodeYuvFrame(
      yPlane = buildYPlane(inverted = false),
      width = width,
      height = height,
      rowStride = rowStride,
      tryInverted = true,
    )
    assertEquals(listOf(payload), standardDecoded)

    val invertedDecoded = QrEngine.decodeYuvFrame(
      yPlane = buildYPlane(inverted = true),
      width = width,
      height = height,
      rowStride = rowStride,
      tryInverted = true,
    )
    assertEquals(listOf(payload), invertedDecoded)
  }

  @Test
  fun `history payload parser handles lowercase wifi long escaped passwords and malformed payloads safely`() {
    val longPassword = "a\\;b\\:c\\\\d".repeat(600)
    val lowercaseWifi = QrPayloadParser.parse("wifi:T:WPA;S:Studio\\;Guest;P:$longPassword;;")
    assertEquals(QrType.WIFI, lowercaseWifi.detectedType)
    assertEquals("Studio;Guest", lowercaseWifi.wifiSsid)
    assertEquals("a;b:c\\d".repeat(600), lowercaseWifi.wifiPassword)

    val emptyParsed = QrPayloadParser.parse("")
    assertEquals(QrType.TEXT, emptyParsed.detectedType)
    assertTrue(emptyParsed.title.isNotBlank())

    val malformedUrl = QrPayloadParser.parse("http://[bad::host:99999/%ZZ")
    assertNotNull(malformedUrl)
    assertTrue(malformedUrl.title.isNotBlank())

    val malformedGeo = QrPayloadParser.parse("geo:not,a,coord")
    assertNotNull(malformedGeo)
    assertTrue(malformedGeo.title.isNotBlank())
  }
}
