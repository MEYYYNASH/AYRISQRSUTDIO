package com.example.model

import android.util.Patterns

data class QrFormState(
  val qrName: String = "",
  // Website / App / File / Social
  val url: String = "",
  // Wi-Fi
  val wifiSsid: String = "",
  val wifiPassword: String = "",
  val wifiSecurity: String = "WPA", // WPA, WEP, nopass
  val wifiHidden: Boolean = false,
  // Text
  val textBody: String = "",
  // Contact vCard 3.0
  val firstName: String = "",
  val lastName: String = "",
  val displayName: String = "",
  val company: String = "",
  val jobTitle: String = "",
  val phone: String = "",
  val secondaryPhone: String = "",
  val email: String = "",
  val address: String = "",
  val notes: String = "",
  // SMS / Email / WhatsApp
  val subject: String = "",
  val message: String = "",
  // Social handle / link
  val socialInput: String = "",
  // Location
  val latitude: String = "",
  val longitude: String = "",
  val locationLabel: String = "",
  // Event (iCalendar)
  val eventTitle: String = "",
  val eventLocation: String = "",
  val startDate: String = "2026-12-01", // yyyy-MM-dd
  val startTime: String = "09:00",      // HH:mm
  val endDate: String = "2026-12-01",
  val endTime: String = "10:00",
  val eventDescription: String = "",
  // Coupon
  val couponCode: String = "",
  val couponOffer: String = "",
  val couponExpiry: String = "",
  // Payment (explicit provider format only)
  val paymentProvider: String = "PAYPAL", // PAYPAL or UPI
  val paymentHandle: String = "",
  val paymentAmount: String = "",
  val paymentNote: String = "",
) {
  fun toJson(): String = SimpleJson.encodeFlatMap(
    linkedMapOf(
      "qrName" to qrName,
      "url" to url,
      "wifiSsid" to wifiSsid,
      "wifiPassword" to wifiPassword,
      "wifiSecurity" to wifiSecurity,
      "wifiHidden" to wifiHidden,
      "textBody" to textBody,
      "firstName" to firstName,
      "lastName" to lastName,
      "displayName" to displayName,
      "company" to company,
      "jobTitle" to jobTitle,
      "phone" to phone,
      "secondaryPhone" to secondaryPhone,
      "email" to email,
      "address" to address,
      "notes" to notes,
      "subject" to subject,
      "message" to message,
      "socialInput" to socialInput,
      "latitude" to latitude,
      "longitude" to longitude,
      "locationLabel" to locationLabel,
      "eventTitle" to eventTitle,
      "eventLocation" to eventLocation,
      "startDate" to startDate,
      "startTime" to startTime,
      "endDate" to endDate,
      "endTime" to endTime,
      "eventDescription" to eventDescription,
      "couponCode" to couponCode,
      "couponOffer" to couponOffer,
      "couponExpiry" to couponExpiry,
      "paymentProvider" to paymentProvider,
      "paymentHandle" to paymentHandle,
      "paymentAmount" to paymentAmount,
      "paymentNote" to paymentNote,
    )
  )

  companion object {
    fun fromJson(json: String?): QrFormState {
      if (json.isNullOrBlank()) return QrFormState()
      return try {
        val m = SimpleJson.decodeFlatMap(json)
        QrFormState(
          qrName = m["qrName"].orEmpty(),
          url = m["url"].orEmpty(),
          wifiSsid = m["wifiSsid"].orEmpty(),
          wifiPassword = m["wifiPassword"].orEmpty(),
          wifiSecurity = m["wifiSecurity"] ?: "WPA",
          wifiHidden = m["wifiHidden"]?.toBooleanStrictOrNull() ?: false,
          textBody = m["textBody"].orEmpty(),
          firstName = m["firstName"].orEmpty(),
          lastName = m["lastName"].orEmpty(),
          displayName = m["displayName"].orEmpty(),
          company = m["company"].orEmpty(),
          jobTitle = m["jobTitle"].orEmpty(),
          phone = m["phone"].orEmpty(),
          secondaryPhone = m["secondaryPhone"].orEmpty(),
          email = m["email"].orEmpty(),
          address = m["address"].orEmpty(),
          notes = m["notes"].orEmpty(),
          subject = m["subject"].orEmpty(),
          message = m["message"].orEmpty(),
          socialInput = m["socialInput"].orEmpty(),
          latitude = m["latitude"].orEmpty(),
          longitude = m["longitude"].orEmpty(),
          locationLabel = m["locationLabel"].orEmpty(),
          eventTitle = m["eventTitle"].orEmpty(),
          eventLocation = m["eventLocation"].orEmpty(),
          startDate = m["startDate"] ?: "2026-12-01",
          startTime = m["startTime"] ?: "09:00",
          endDate = m["endDate"] ?: "2026-12-01",
          endTime = m["endTime"] ?: "10:00",
          eventDescription = m["eventDescription"].orEmpty(),
          couponCode = m["couponCode"].orEmpty(),
          couponOffer = m["couponOffer"].orEmpty(),
          couponExpiry = m["couponExpiry"].orEmpty(),
          paymentProvider = m["paymentProvider"] ?: "PAYPAL",
          paymentHandle = m["paymentHandle"].orEmpty(),
          paymentAmount = m["paymentAmount"].orEmpty(),
          paymentNote = m["paymentNote"].orEmpty(),
        )
      } catch (_: Exception) {
        QrFormState()
      }
    }
  }
}

data class ValidationResult(
  val isValid: Boolean,
  val fieldErrors: Map<String, String>,
  val payload: String,
  val suggestedTitle: String,
)

object QrPayloadEncoder {
  private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

  fun encodeAndValidate(type: QrType, form: QrFormState): ValidationResult {
    val errors = linkedMapOf<String, String>()
    var payload = ""
    var suggestedTitle = form.qrName.trim()

    when (type) {
      QrType.WEBSITE, QrType.APP, QrType.FILE -> {
        val raw = form.url.trim()
        if (raw.isEmpty()) {
          errors["url"] = "URL is required"
        } else {
          val normalized = normalizeUrl(raw)
          if (!isValidWebUrl(normalized)) {
            errors["url"] = "Enter a valid web address (e.g. https://example.com)"
          } else {
            payload = normalized
            if (suggestedTitle.isEmpty()) {
              suggestedTitle = normalized.removePrefix("https://").removePrefix("http://").take(32)
            }
          }
        }
      }

      QrType.WIFI -> {
        val ssid = form.wifiSsid.trim()
        if (ssid.isEmpty()) errors["wifiSsid"] = "Network name (SSID) is required"
        if (form.wifiSecurity != "nopass" && form.wifiPassword.isEmpty()) {
          errors["wifiPassword"] = "Password is required for secured networks"
        }
        if (errors.isEmpty()) {
          val sec = when (form.wifiSecurity) {
            "WEP" -> "WEP"
            "nopass" -> "nopass"
            else -> "WPA"
          }
          val passPart = if (sec == "nopass") "" else escapeWifi(form.wifiPassword)
          val hiddenPart = if (form.wifiHidden) "H:true;" else ""
          payload = "WIFI:T:$sec;S:${escapeWifi(ssid)};P:$passPart;$hiddenPart;"
          if (suggestedTitle.isEmpty()) suggestedTitle = ssid
        }
      }

      QrType.TEXT -> {
        val body = form.textBody.trim()
        if (body.isEmpty()) {
          errors["textBody"] = "Text content is required"
        } else {
          payload = body
          if (suggestedTitle.isEmpty()) suggestedTitle = body.lineSequence().firstOrNull()?.take(28).orEmpty()
        }
      }

      QrType.CONTACT -> {
        val fn = form.firstName.trim()
        val ln = form.lastName.trim()
        val disp = form.displayName.trim()
        val phone = form.phone.trim()
        val email = form.email.trim()
        val web = form.url.trim()

        if (fn.isEmpty() && disp.isEmpty()) {
          errors["firstName"] = "First name or display name is required"
        }
        if (phone.isEmpty()) {
          errors["phone"] = "Phone number is required"
        } else if (!isValidPhone(phone)) {
          errors["phone"] = "Enter a valid phone number"
        }
        if (form.secondaryPhone.trim().isNotEmpty() && !isValidPhone(form.secondaryPhone.trim())) {
          errors["secondaryPhone"] = "Enter a valid secondary phone"
        }
        if (email.isNotEmpty() && !isValidEmail(email)) {
          errors["email"] = "Enter a valid email address"
        }
        if (web.isNotEmpty() && !isValidWebUrl(normalizeUrl(web))) {
          errors["url"] = "Enter a valid website URL"
        }

        if (errors.isEmpty()) {
          val fullName = disp.ifEmpty { listOf(fn, ln).filter { it.isNotEmpty() }.joinToString(" ") }
          val sb = StringBuilder()
          sb.appendLine("BEGIN:VCARD")
          sb.appendLine("VERSION:3.0")
          sb.appendLine("N:${escapeVCard(ln)};${escapeVCard(fn)};;;")
          sb.appendLine("FN:${escapeVCard(fullName)}")
          if (form.company.trim().isNotEmpty()) sb.appendLine("ORG:${escapeVCard(form.company.trim())}")
          if (form.jobTitle.trim().isNotEmpty()) sb.appendLine("TITLE:${escapeVCard(form.jobTitle.trim())}")
          sb.appendLine("TEL;TYPE=CELL:${phone.filter { it.isDigit() || it == '+' }}")
          if (form.secondaryPhone.trim().isNotEmpty()) {
            sb.appendLine("TEL;TYPE=WORK:${form.secondaryPhone.trim().filter { it.isDigit() || it == '+' }}")
          }
          if (email.isNotEmpty()) sb.appendLine("EMAIL:${escapeVCard(email)}")
          if (web.isNotEmpty()) sb.appendLine("URL:${normalizeUrl(web)}")
          if (form.address.trim().isNotEmpty()) sb.appendLine("ADR:;;${escapeVCard(form.address.trim())};;;;")
          if (form.notes.trim().isNotEmpty()) sb.appendLine("NOTE:${escapeVCard(form.notes.trim())}")
          sb.append("END:VCARD")
          payload = sb.toString()
          if (suggestedTitle.isEmpty()) suggestedTitle = fullName
        }
      }

      QrType.PHONE -> {
        val phone = form.phone.trim()
        if (phone.isEmpty()) {
          errors["phone"] = "Phone number is required"
        } else if (!isValidPhone(phone)) {
          errors["phone"] = "Enter a valid phone number (at least 4 digits)"
        } else {
          val clean = phone.filter { it.isDigit() || it == '+' }
          payload = "tel:$clean"
          if (suggestedTitle.isEmpty()) suggestedTitle = phone
        }
      }

      QrType.SMS -> {
        val phone = form.phone.trim()
        if (phone.isEmpty()) {
          errors["phone"] = "Phone number is required"
        } else if (!isValidPhone(phone)) {
          errors["phone"] = "Enter a valid phone number"
        } else {
          val clean = phone.filter { it.isDigit() || it == '+' }
          payload = "SMSTO:$clean:${form.message.trim()}"
          if (suggestedTitle.isEmpty()) suggestedTitle = "SMS $phone"
        }
      }

      QrType.EMAIL -> {
        val email = form.email.trim()
        if (email.isEmpty()) {
          errors["email"] = "Email address is required"
        } else if (!isValidEmail(email)) {
          errors["email"] = "Enter a valid email address"
        } else {
          val params = buildList {
            if (form.subject.trim().isNotEmpty()) add("subject=${urlEncode(form.subject.trim())}")
            if (form.message.trim().isNotEmpty()) add("body=${urlEncode(form.message.trim())}")
          }
          payload = if (params.isEmpty()) "mailto:$email" else "mailto:$email?${params.joinToString("&")}"
          if (suggestedTitle.isEmpty()) suggestedTitle = email
        }
      }

      QrType.WHATSAPP -> {
        val phone = form.phone.trim()
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 6) {
          errors["phone"] = "Enter international phone digits (e.g. 85512345678)"
        } else {
          val msg = form.message.trim()
          payload = if (msg.isEmpty()) {
            "https://wa.me/$digits"
          } else {
            "https://wa.me/$digits?text=${urlEncode(msg)}"
          }
          if (suggestedTitle.isEmpty()) suggestedTitle = "WhatsApp +$digits"
        }
      }

      QrType.TELEGRAM -> {
        val raw = form.socialInput.trim()
        if (raw.isEmpty()) {
          errors["socialInput"] = "Telegram username or link is required"
        } else {
          val cleaned = raw.removePrefix("@")
            .removePrefix("https://t.me/")
            .removePrefix("http://t.me/")
            .removePrefix("t.me/")
            .trim('/')
          if (cleaned.length < 3 || cleaned.contains(" ")) {
            errors["socialInput"] = "Enter a valid Telegram username or t.me link"
          } else {
            payload = "https://t.me/$cleaned"
            if (suggestedTitle.isEmpty()) suggestedTitle = "@$cleaned"
          }
        }
      }

      QrType.LOCATION -> {
        val lat = form.latitude.trim().toDoubleOrNull()
        val lng = form.longitude.trim().toDoubleOrNull()
        val mapUrl = form.url.trim()
        if (lat == null || lat !in -90.0..90.0) {
          errors["latitude"] = "Latitude must be between -90 and 90"
        }
        if (lng == null || lng !in -180.0..180.0) {
          errors["longitude"] = "Longitude must be between -180 and 180"
        }
        if (mapUrl.isNotEmpty() && !isValidWebUrl(normalizeUrl(mapUrl))) {
          errors["url"] = "Enter a valid map URL"
        }
        if (errors.isEmpty() && lat != null && lng != null) {
          val label = form.locationLabel.trim()
          payload = if (label.isNotEmpty()) {
            "geo:$lat,$lng?q=$lat,$lng(${urlEncode(label)})"
          } else {
            "geo:$lat,$lng"
          }
          if (suggestedTitle.isEmpty()) suggestedTitle = label.ifEmpty { "$lat, $lng" }
        }
      }

      QrType.EVENT -> {
        val title = form.eventTitle.trim()
        if (title.isEmpty()) errors["eventTitle"] = "Event title is required"
        val startStamp = parseEventDateTime(form.startDate, form.startTime)
        val endStamp = parseEventDateTime(form.endDate, form.endTime)
        if (startStamp == null) errors["startDate"] = "Valid start date & time required"
        if (endStamp == null) {
          errors["endDate"] = "Valid end date & time required"
        } else if (startStamp != null && endStamp < startStamp) {
          errors["endDate"] = "End time must be after start time"
        }
        if (errors.isEmpty() && startStamp != null && endStamp != null) {
          val sb = StringBuilder()
          sb.appendLine("BEGIN:VCALENDAR")
          sb.appendLine("VERSION:2.0")
          sb.appendLine("PRODID:-//QRStudio//Offline//EN")
          sb.appendLine("BEGIN:VEVENT")
          sb.appendLine("SUMMARY:${escapeIcs(title)}")
          sb.appendLine("DTSTART:${formatIcsStamp(form.startDate, form.startTime)}")
          sb.appendLine("DTEND:${formatIcsStamp(form.endDate, form.endTime)}")
          if (form.eventLocation.trim().isNotEmpty()) {
            sb.appendLine("LOCATION:${escapeIcs(form.eventLocation.trim())}")
          }
          if (form.eventDescription.trim().isNotEmpty()) {
            sb.appendLine("DESCRIPTION:${escapeIcs(form.eventDescription.trim())}")
          }
          sb.appendLine("END:VEVENT")
          sb.append("END:VCALENDAR")
          payload = sb.toString()
          if (suggestedTitle.isEmpty()) suggestedTitle = title
        }
      }

      QrType.FACEBOOK, QrType.INSTAGRAM, QrType.TIKTOK, QrType.YOUTUBE, QrType.LINKEDIN, QrType.X_TWITTER -> {
        val raw = form.socialInput.trim()
        if (raw.isEmpty()) {
          errors["socialInput"] = "${type.labelEn} handle or link is required"
        } else {
          val resolved = resolveSocialUrl(type, raw)
          if (!isValidWebUrl(resolved)) {
            errors["socialInput"] = "Enter a valid ${type.labelEn} link or username"
          } else {
            payload = resolved
            if (suggestedTitle.isEmpty()) suggestedTitle = "${type.labelEn} • ${raw.removePrefix("@").take(22)}"
          }
        }
      }

      QrType.COUPON -> {
        val code = form.couponCode.trim()
        val offer = form.couponOffer.trim()
        if (code.isEmpty()) errors["couponCode"] = "Coupon code is required"
        if (offer.isEmpty()) errors["couponOffer"] = "Offer summary is required"
        if (form.url.trim().isNotEmpty() && !isValidWebUrl(normalizeUrl(form.url.trim()))) {
          errors["url"] = "Enter a valid store URL"
        }
        if (errors.isEmpty()) {
          payload = buildString {
            append("COUPON: ").append(code)
            append(" | ").append(offer)
            if (form.couponExpiry.trim().isNotEmpty()) append(" | Exp: ").append(form.couponExpiry.trim())
            if (form.url.trim().isNotEmpty()) append(" | ").append(normalizeUrl(form.url.trim()))
          }
          if (suggestedTitle.isEmpty()) suggestedTitle = "$code • $offer".take(32)
        }
      }

      QrType.PAYMENT -> {
        val handle = form.paymentHandle.trim()
        val amount = form.paymentAmount.trim()
        if (handle.isEmpty()) {
          errors["paymentHandle"] = if (form.paymentProvider == "UPI") "UPI ID is required" else "PayPal.me username is required"
        }
        if (amount.isNotEmpty() && (amount.toDoubleOrNull() == null || amount.toDouble() <= 0.0)) {
          errors["paymentAmount"] = "Amount must be greater than 0"
        }
        if (errors.isEmpty()) {
          if (form.paymentProvider == "UPI") {
            if (!handle.contains("@")) {
              errors["paymentHandle"] = "UPI ID must look like name@bank"
            } else {
              val params = buildList {
                add("pa=${urlEncode(handle)}")
                if (amount.isNotEmpty()) add("am=$amount")
                add("cu=INR")
                if (form.paymentNote.trim().isNotEmpty()) add("tn=${urlEncode(form.paymentNote.trim())}")
              }
              payload = "upi://pay?${params.joinToString("&")}"
              if (suggestedTitle.isEmpty()) suggestedTitle = "UPI $handle"
            }
          } else {
            val cleanUser = handle.removePrefix("https://paypal.me/").removePrefix("paypal.me/").trim('/')
            if (cleanUser.contains(" ") || cleanUser.length < 2) {
              errors["paymentHandle"] = "Enter a valid PayPal.me handle"
            } else {
              payload = if (amount.isNotEmpty()) "https://paypal.me/$cleanUser/$amount" else "https://paypal.me/$cleanUser"
              if (suggestedTitle.isEmpty()) suggestedTitle = "PayPal $cleanUser"
            }
          }
        }
      }
    }

    return ValidationResult(
      isValid = errors.isEmpty() && payload.isNotEmpty(),
      fieldErrors = errors,
      payload = payload,
      suggestedTitle = suggestedTitle.ifEmpty { type.labelEn },
    )
  }

  fun normalizeUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
      trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
      else -> "https://$trimmed"
    }
  }

  fun isValidWebUrl(url: String): Boolean {
    if (url.isBlank() || url.contains(" ")) return false
    return try {
      Patterns.WEB_URL.matcher(url).matches() ||
        url.matches(Regex("^https?://[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(/.*)?$"))
    } catch (_: Exception) {
      url.matches(Regex("^https?://[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(/.*)?$"))
    }
  }

  fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

  fun isValidPhone(phone: String): Boolean {
    val digits = phone.count { it.isDigit() }
    return digits >= 4 && phone.all { it.isDigit() || it in "+-() ." }
  }

  private fun resolveSocialUrl(type: QrType, raw: String): String {
    if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
      return raw
    }
    if (raw.contains(".") && !raw.startsWith("@")) {
      return normalizeUrl(raw)
    }
    val handle = raw.removePrefix("@").trim('/')
    return when (type) {
      QrType.FACEBOOK -> "https://facebook.com/$handle"
      QrType.INSTAGRAM -> "https://instagram.com/$handle"
      QrType.TIKTOK -> "https://tiktok.com/@$handle"
      QrType.YOUTUBE -> "https://youtube.com/@$handle"
      QrType.LINKEDIN -> "https://linkedin.com/in/$handle"
      QrType.X_TWITTER -> "https://x.com/$handle"
      else -> normalizeUrl(raw)
    }
  }

  fun escapeWifi(input: String): String =
    input.replace("\\", "\\\\")
      .replace(";", "\\;")
      .replace(",", "\\,")
      .replace(":", "\\:")
      .replace("\"", "\\\"")

  fun escapeVCard(input: String): String =
    input.replace("\\", "\\\\")
      .replace("\n", "\\n")
      .replace(";", "\\;")
      .replace(",", "\\,")

  fun escapeIcs(input: String): String =
    input.replace("\\", "\\\\")
      .replace("\n", "\\n")
      .replace(";", "\\;")
      .replace(",", "\\,")

  private fun urlEncode(value: String): String =
    java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

  private fun parseEventDateTime(date: String, time: String): Long? {
    val d = date.split("-")
    val t = time.split(":")
    if (d.size != 3 || t.size != 2) return null
    val y = d[0].toLongOrNull() ?: return null
    val m = d[1].toLongOrNull() ?: return null
    val day = d[2].toLongOrNull() ?: return null
    val h = t[0].toLongOrNull() ?: return null
    val min = t[1].toLongOrNull() ?: return null
    if (m !in 1..12 || day !in 1..31 || h !in 0..23 || min !in 0..59) return null
    return (((y * 100 + m) * 100 + day) * 100 + h) * 100 + min
  }

  private fun formatIcsStamp(date: String, time: String): String {
    val cleanDate = date.replace("-", "")
    val cleanTime = time.replace(":", "") + "00"
    return "${cleanDate}T$cleanTime"
  }
}
