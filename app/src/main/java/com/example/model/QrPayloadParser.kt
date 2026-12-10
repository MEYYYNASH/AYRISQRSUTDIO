package com.example.model

import java.net.URI

data class SuspiciousUrlAnalysis(
  val isSuspicious: Boolean,
  val reasons: List<String>,
)

data class ParsedQrContent(
  val detectedType: QrType,
  val rawPayload: String,
  val title: String,
  val summaryLines: List<Pair<String, String>>,
  val urlAnalysis: SuspiciousUrlAnalysis? = null,
  val wifiSsid: String? = null,
  val wifiPassword: String? = null,
  val wifiSecurity: String? = null,
  val phoneNumber: String? = null,
  val smsMessage: String? = null,
  val emailAddress: String? = null,
  val emailSubject: String? = null,
  val emailBody: String? = null,
  val contactName: String? = null,
  val contactPhone: String? = null,
  val contactEmail: String? = null,
  val contactOrg: String? = null,
  val geoLat: Double? = null,
  val geoLng: Double? = null,
)

object QrPayloadParser {
  private val shortenerHosts = setOf(
    "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
    "rb.gy", "cutt.ly", "shorturl.at", "tiny.cc", "rebrand.ly"
  )

  fun parse(raw: String): ParsedQrContent {
    val trimmed = raw.trim()
    return try {
      when {
        trimmed.startsWith("WIFI:", ignoreCase = true) -> parseWifi(trimmed)
        trimmed.startsWith("BEGIN:VCARD", ignoreCase = true) -> parseVCard(trimmed)
        trimmed.startsWith("BEGIN:VCALENDAR", ignoreCase = true) -> parseEvent(trimmed)
        trimmed.startsWith("tel:", ignoreCase = true) -> {
          val num = trimmed.substring(4).trim()
          ParsedQrContent(
            detectedType = QrType.PHONE,
            rawPayload = trimmed,
            title = num.ifEmpty { "Phone" },
            summaryLines = listOf("Phone" to num),
            phoneNumber = num,
          )
        }
        trimmed.startsWith("SMSTO:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true) -> {
          val body = trimmed.substringAfter(":")
          val num = body.substringBefore(":")
          val msg = body.substringAfter(":", "")
          ParsedQrContent(
            detectedType = QrType.SMS,
            rawPayload = trimmed,
            title = num.ifEmpty { "SMS" },
            summaryLines = buildList {
              add("Phone" to num)
              if (msg.isNotEmpty()) add("Message" to msg)
            },
            phoneNumber = num,
            smsMessage = msg,
          )
        }
        trimmed.startsWith("mailto:", ignoreCase = true) -> parseMailto(trimmed)
        trimmed.startsWith("geo:", ignoreCase = true) -> parseGeo(trimmed)
        trimmed.startsWith("upi://", ignoreCase = true) -> ParsedQrContent(
          detectedType = QrType.PAYMENT,
          rawPayload = trimmed,
          title = "UPI Payment",
          summaryLines = listOf("Payment URI" to trimmed),
        )
        trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> {
          parseWebUrl(trimmed)
        }
        else -> fallbackTextContent(trimmed)
      }
    } catch (_: Throwable) {
      fallbackTextContent(trimmed)
    }
  }

  private fun fallbackTextContent(trimmed: String): ParsedQrContent = ParsedQrContent(
    detectedType = QrType.TEXT,
    rawPayload = trimmed,
    title = trimmed.lineSequence().firstOrNull()?.take(36).orEmpty().ifEmpty { "Text" },
    summaryLines = listOf("Content" to trimmed.ifEmpty { "(Empty)" }),
  )

  private fun parseWifi(raw: String): ParsedQrContent {
    val ssid = extractWifiField(raw, "S")
    val pass = extractWifiField(raw, "P")
    val type = extractWifiField(raw, "T").ifEmpty { "WPA" }
    val hidden = extractWifiField(raw, "H").equals("true", ignoreCase = true)
    return ParsedQrContent(
      detectedType = QrType.WIFI,
      rawPayload = raw,
      title = ssid.ifEmpty { "Wi-Fi Network" },
      summaryLines = buildList {
        add("Network (SSID)" to ssid)
        add("Security" to if (type == "nopass") "Open" else type)
        if (pass.isNotEmpty()) add("Password" to pass)
        if (hidden) add("Visibility" to "Hidden network")
      },
      wifiSsid = ssid,
      wifiPassword = pass,
      wifiSecurity = type,
    )
  }

  private fun extractWifiField(raw: String, key: String): String {
    val body = if (raw.startsWith("WIFI:", ignoreCase = true)) raw.substring(5) else raw
    val keyPrefix = "$key:"
    var i = 0
    val len = body.length
    while (i < len) {
      val atStart = i == 0 || body[i - 1] == ';'
      if (atStart && body.regionMatches(i, keyPrefix, 0, keyPrefix.length, ignoreCase = true)) {
        i += keyPrefix.length
        val sb = StringBuilder()
        while (i < len) {
          val c = body[i]
          if (c == '\\' && i + 1 < len) {
            sb.append(body[i + 1])
            i += 2
          } else if (c == ';') {
            break
          } else {
            sb.append(c)
            i++
          }
        }
        return sb.toString()
      }
      // Advance to the next unescaped ';'
      while (i < len) {
        val c = body[i]
        if (c == '\\' && i + 1 < len) {
          i += 2
        } else if (c == ';') {
          i++
          break
        } else {
          i++
        }
      }
    }
    return ""
  }

  private fun parseVCard(raw: String): ParsedQrContent {
    val lines = raw.lines()
    fun field(prefix: String): String =
      lines.firstOrNull { it.uppercase().startsWith(prefix) }
        ?.substringAfter(":", "")
        ?.replace("\\n", "\n")
        ?.replace("\\;", ";")
        ?.replace("\\,", ",")
        ?.trim()
        .orEmpty()

    val fn = field("FN").ifEmpty { field("N").replace(";", " ").trim() }
    val tel = field("TEL")
    val email = field("EMAIL")
    val org = field("ORG")
    val url = field("URL")
    return ParsedQrContent(
      detectedType = QrType.CONTACT,
      rawPayload = raw,
      title = fn.ifEmpty { "Contact Card" },
      summaryLines = buildList {
        if (fn.isNotEmpty()) add("Name" to fn)
        if (org.isNotEmpty()) add("Organization" to org)
        if (tel.isNotEmpty()) add("Phone" to tel)
        if (email.isNotEmpty()) add("Email" to email)
        if (url.isNotEmpty()) add("Website" to url)
      },
      contactName = fn,
      contactPhone = tel,
      contactEmail = email,
      contactOrg = org,
    )
  }

  private fun parseEvent(raw: String): ParsedQrContent {
    val lines = raw.lines()
    fun field(key: String): String =
      lines.firstOrNull { it.uppercase().startsWith("$key:") }?.substringAfter(":")?.trim().orEmpty()

    val summary = field("SUMMARY").ifEmpty { "Calendar Event" }
    val location = field("LOCATION")
    val start = field("DTSTART")
    val end = field("DTEND")
    return ParsedQrContent(
      detectedType = QrType.EVENT,
      rawPayload = raw,
      title = summary,
      summaryLines = buildList {
        add("Event" to summary)
        if (start.isNotEmpty()) add("Starts" to start)
        if (end.isNotEmpty()) add("Ends" to end)
        if (location.isNotEmpty()) add("Location" to location)
      },
    )
  }

  private fun parseMailto(raw: String): ParsedQrContent {
    val after = raw.substring(7)
    val addr = after.substringBefore("?")
    val query = after.substringAfter("?", "")
    val subject = Regex("subject=([^&]+)").find(query)?.groupValues?.getOrNull(1)?.let { decodeUrl(it) }.orEmpty()
    val body = Regex("body=([^&]+)").find(query)?.groupValues?.getOrNull(1)?.let { decodeUrl(it) }.orEmpty()
    return ParsedQrContent(
      detectedType = QrType.EMAIL,
      rawPayload = raw,
      title = addr,
      summaryLines = buildList {
        add("Email" to addr)
        if (subject.isNotEmpty()) add("Subject" to subject)
        if (body.isNotEmpty()) add("Message" to body)
      },
      emailAddress = addr,
      emailSubject = subject,
      emailBody = body,
    )
  }

  private fun parseGeo(raw: String): ParsedQrContent {
    val coords = raw.substring(4).substringBefore("?").split(",")
    val lat = coords.getOrNull(0)?.toDoubleOrNull()
    val lng = coords.getOrNull(1)?.toDoubleOrNull()
    return ParsedQrContent(
      detectedType = QrType.LOCATION,
      rawPayload = raw,
      title = if (lat != null && lng != null) "$lat, $lng" else "Location",
      summaryLines = listOf("Coordinates" to raw.substring(4)),
      geoLat = lat,
      geoLng = lng,
    )
  }

  private fun parseWebUrl(raw: String): ParsedQrContent {
    val lower = raw.lowercase()
    val detectedType = when {
      "wa.me/" in lower || "api.whatsapp.com" in lower -> QrType.WHATSAPP
      "t.me/" in lower -> QrType.TELEGRAM
      "facebook.com" in lower || "fb.com" in lower -> QrType.FACEBOOK
      "instagram.com" in lower -> QrType.INSTAGRAM
      "tiktok.com" in lower -> QrType.TIKTOK
      "youtube.com" in lower || "youtu.be" in lower -> QrType.YOUTUBE
      "linkedin.com" in lower -> QrType.LINKEDIN
      "x.com/" in lower || "twitter.com" in lower -> QrType.X_TWITTER
      "paypal.me/" in lower -> QrType.PAYMENT
      else -> QrType.WEBSITE
    }
    val analysis = analyzeUrl(raw)
    return ParsedQrContent(
      detectedType = detectedType,
      rawPayload = raw,
      title = raw.removePrefix("https://").removePrefix("http://").take(40),
      summaryLines = listOf("URL" to raw),
      urlAnalysis = analysis,
    )
  }

  fun analyzeUrl(url: String): SuspiciousUrlAnalysis {
    val reasons = mutableListOf<String>()
    val lower = url.lowercase()
    val uri = try { URI(url) } catch (_: Exception) { null }
    val host = uri?.host?.lowercase().orEmpty()

    if (lower.startsWith("http://")) {
      reasons.add("Uses unencrypted HTTP instead of HTTPS")
    }
    if (host in shortenerHosts || shortenerHosts.any { host.endsWith(".$it") }) {
      reasons.add("Shortened link hides final destination ($host)")
    }
    if (uri?.userInfo != null || "@" in rawAuthority(url)) {
      reasons.add("Contains '@' in address authority (possible deceptive domain)")
    }
    if (host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))) {
      reasons.add("Points directly to a numeric IP address ($host)")
    }
    if (host.contains("xn--")) {
      reasons.add("Uses Punycode internationalized domain (possible lookalike characters)")
    } else if (host.any { it.code > 127 }) {
      reasons.add("Contains non-ASCII characters in domain (possible homoglyph lookalike)")
    }
    if (lower.endsWith(".apk") || lower.endsWith(".exe") || lower.endsWith(".bat") || lower.endsWith(".msi")) {
      reasons.add("Links directly to a downloadable executable file")
    }
    if (uri != null && uri.port != -1 && uri.port != 80 && uri.port != 443) {
      reasons.add("Uses non-standard network port (:${uri.port})")
    }

    return SuspiciousUrlAnalysis(
      isSuspicious = reasons.isNotEmpty(),
      reasons = reasons,
    )
  }

  private fun rawAuthority(url: String): String =
    url.substringAfter("://", url).substringBefore("/")

  private fun decodeUrl(v: String): String = try {
    java.net.URLDecoder.decode(v, "UTF-8")
  } catch (_: Exception) {
    v
  }
}
