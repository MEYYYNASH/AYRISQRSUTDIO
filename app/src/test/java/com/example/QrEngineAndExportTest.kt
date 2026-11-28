package com.example

import com.example.model.BuiltInTemplates
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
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
    assertEquals("1.0.1", UpdateConfig.CURRENT_VERSION)
    assertTrue(GitHubUpdateService.compareVersions("v1.2.0", "1.0.1") > 0)
    assertEquals(0, GitHubUpdateService.compareVersions("v1.0.1", "1.0.1"))
    assertTrue(GitHubUpdateService.compareVersions("1.0.0", "1.0.1") < 0)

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
    val parsedReleases = GitHubUpdateService.parseReleasesJson(releasesJson, "1.0.1")
    assertEquals(1, parsedReleases.size)
    assertEquals("v1.1.0", parsedReleases.first().displayVersion)
    assertTrue(parsedReleases.first().isLatest)
    assertEquals("https://dl/app.apk", parsedReleases.first().downloadUrl)
    assertEquals("10.0 MB", parsedReleases.first().downloadSizeLabel)

    val demo = GitHubUpdateService.buildDemoData(installedVersion = "1.0.1")
    assertEquals(UpdateHeroState.UPDATE_AVAILABLE, demo.heroState)
    assertEquals(3, demo.releases.size)
    assertEquals(8, demo.workflowRuns.size)
    assertEquals(5, demo.buildHealth.passedCount)
    assertEquals(1, demo.buildHealth.failedCount)
    assertEquals(RunConclusionKind.RUNNING, demo.buildPillKind)

    val upToDateDemo = GitHubUpdateService.buildDemoData(installedVersion = "1.2.0")
    assertEquals(UpdateHeroState.UP_TO_DATE, upToDateDemo.heroState)
  }
}
