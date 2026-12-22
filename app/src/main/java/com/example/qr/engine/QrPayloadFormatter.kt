package com.example.qr.engine

import com.example.qr.model.ParsedQrMetadata
import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrContentType
import com.example.qr.model.WifiSecurityType
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface PayloadBuildResult {
    data class Valid(val payload: String) : PayloadBuildResult
    data class Invalid(val reason: String) : PayloadBuildResult
}

object QrPayloadFormatter {

    fun buildTextPayload(text: String): PayloadBuildResult {
        val trimmed = text.trim()
        return if (trimmed.isEmpty()) {
            PayloadBuildResult.Invalid("Enter text to generate a QR code")
        } else {
            PayloadBuildResult.Valid(trimmed)
        }
    }

    fun buildUrlPayload(url: String): PayloadBuildResult {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            return PayloadBuildResult.Invalid("Enter a website URL")
        }
        val normalized = if (
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val hostPart = normalized.substringAfter("://").substringBefore("/").substringBefore("?")
        if (hostPart.isBlank() || !hostPart.contains('.')) {
            return PayloadBuildResult.Invalid("Enter a valid domain such as https://example.com")
        }
        return PayloadBuildResult.Valid(normalized)
    }

    fun buildContactPayload(
        name: String,
        phone: String,
        email: String,
        organization: String
    ): PayloadBuildResult {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        val cleanEmail = email.trim()
        val cleanOrg = organization.trim()
        if (cleanName.isEmpty() && cleanPhone.isEmpty() && cleanEmail.isEmpty()) {
            return PayloadBuildResult.Invalid("Enter at least a contact name, phone, or email")
        }
        val vcard = buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            if (cleanName.isNotEmpty()) appendLine("FN:${escapeVCard(cleanName)}")
            if (cleanOrg.isNotEmpty()) appendLine("ORG:${escapeVCard(cleanOrg)}")
            if (cleanPhone.isNotEmpty()) appendLine("TEL;TYPE=CELL:${escapeVCard(cleanPhone)}")
            if (cleanEmail.isNotEmpty()) appendLine("EMAIL:${escapeVCard(cleanEmail)}")
            append("END:VCARD")
        }
        return PayloadBuildResult.Valid(vcard)
    }

    fun buildPhonePayload(phone: String): PayloadBuildResult {
        val cleaned = phone.trim().filter { it.isDigit() || it == '+' || it == '-' || it == ' ' }
        val digitsCount = cleaned.count { it.isDigit() }
        if (digitsCount < 3) {
            return PayloadBuildResult.Invalid("Enter a valid phone number")
        }
        return PayloadBuildResult.Valid("tel:${cleaned.replace(" ", "")}")
    }

    fun buildEmailPayload(
        address: String,
        subject: String,
        body: String
    ): PayloadBuildResult {
        val cleanAddress = address.trim()
        if (!cleanAddress.contains('@') || !cleanAddress.substringAfter('@').contains('.')) {
            return PayloadBuildResult.Invalid("Enter a valid email address")
        }
        val params = mutableListOf<String>()
        if (subject.trim().isNotEmpty()) {
            params += "subject=${urlEncode(subject.trim())}"
        }
        if (body.trim().isNotEmpty()) {
            params += "body=${urlEncode(body.trim())}"
        }
        val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        return PayloadBuildResult.Valid("mailto:$cleanAddress$query")
    }

    fun buildSmsPayload(phone: String, message: String): PayloadBuildResult {
        val cleaned = phone.trim().replace(" ", "")
        if (cleaned.count { it.isDigit() } < 3) {
            return PayloadBuildResult.Invalid("Enter a valid recipient phone number")
        }
        val cleanMsg = message.trim()
        return PayloadBuildResult.Valid("smsto:$cleaned:$cleanMsg")
    }

    fun buildWifiPayload(
        ssid: String,
        password: String,
        security: WifiSecurityType,
        hidden: Boolean
    ): PayloadBuildResult {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) {
            return PayloadBuildResult.Invalid("Enter a Wi-Fi network name (SSID)")
        }
        if (security != WifiSecurityType.NONE && password.isEmpty()) {
            return PayloadBuildResult.Invalid("Enter the Wi-Fi password or select Open security")
        }
        val escapedSsid = escapeWifiField(cleanSsid)
        val escapedPass = if (security == WifiSecurityType.NONE) "" else escapeWifiField(password)
        val hiddenFlag = if (hidden) "true" else "false"
        return PayloadBuildResult.Valid(
            "WIFI:T:${security.qrToken};S:$escapedSsid;P:$escapedPass;H:$hiddenFlag;;"
        )
    }

    fun buildLocationPayload(latitude: String, longitude: String, label: String): PayloadBuildResult {
        val lat = latitude.trim().toDoubleOrNull()
        val lng = longitude.trim().toDoubleOrNull()
        if (lat == null || lat !in -90.0..90.0) {
            return PayloadBuildResult.Invalid("Latitude must be between -90 and 90")
        }
        if (lng == null || lng !in -180.0..180.0) {
            return PayloadBuildResult.Invalid("Longitude must be between -180 and 180")
        }
        val cleanLabel = label.trim()
        val uri = if (cleanLabel.isEmpty()) {
            "geo:$lat,$lng"
        } else {
            "geo:$lat,$lng?q=$lat,$lng(${urlEncode(cleanLabel)})"
        }
        return PayloadBuildResult.Valid(uri)
    }

    fun validateBarcodeInput(format: QrBarcodeFormat, rawInput: String): PayloadBuildResult {
        val input = rawInput.trim()
        if (input.isEmpty()) {
            return PayloadBuildResult.Invalid("Enter a value for ${format.displayName}")
        }
        return when (format) {
            QrBarcodeFormat.QR_CODE -> PayloadBuildResult.Valid(input)
            QrBarcodeFormat.EAN_13 -> validateGtinDigits(
                input = input,
                shortLen = 12,
                fullLen = 13,
                formatName = format.displayName
            )
            QrBarcodeFormat.EAN_8 -> validateGtinDigits(
                input = input,
                shortLen = 7,
                fullLen = 8,
                formatName = format.displayName
            )
            QrBarcodeFormat.UPC_A -> validateGtinDigits(
                input = input,
                shortLen = 11,
                fullLen = 12,
                formatName = format.displayName
            )
            QrBarcodeFormat.UPC_E -> {
                if (!input.all { it.isDigit() } || (input.length != 7 && input.length != 8)) {
                    PayloadBuildResult.Invalid("UPC-E requires 7 or 8 numeric digits")
                } else if (input.first() != '0' && input.first() != '1') {
                    PayloadBuildResult.Invalid("UPC-E must start with 0 or 1")
                } else if (input.length == 8) {
                    val expanded = expandUpcEForCheckDigit(input)
                    if (expanded != null && computeUpcEanCheckDigit(expanded.dropLast(1)) != (input.last() - '0')) {
                        PayloadBuildResult.Invalid("UPC-E 8th check digit is invalid")
                    } else {
                        PayloadBuildResult.Valid(input)
                    }
                } else {
                    PayloadBuildResult.Valid(input)
                }
            }
            QrBarcodeFormat.CODE_128 -> {
                if (input.length > 80 || input.any { it.code < 32 || it.code > 126 }) {
                    PayloadBuildResult.Invalid("Code 128 supports 1–80 standard printable ASCII characters")
                } else {
                    PayloadBuildResult.Valid(input)
                }
            }
            QrBarcodeFormat.CODE_39, QrBarcodeFormat.CODE_93 -> {
                val normalized = input.uppercase()
                val allowed = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
                if (normalized.any { it !in allowed }) {
                    PayloadBuildResult.Invalid("${format.displayName} supports A–Z, 0–9 and - . $ / + % space")
                } else {
                    PayloadBuildResult.Valid(normalized)
                }
            }
            QrBarcodeFormat.CODABAR -> {
                val upper = input.uppercase()
                val guards = setOf('A', 'B', 'C', 'D')
                val bodyAllowed = "0123456789-$:/.+"
                val hasStartGuard = upper.first() in guards
                val hasEndGuard = upper.last() in guards
                val body = when {
                    hasStartGuard && hasEndGuard && upper.length >= 3 -> upper.substring(1, upper.length - 1)
                    !hasStartGuard && !hasEndGuard -> upper
                    else -> return PayloadBuildResult.Invalid("Codabar guards (A–D) must appear at both ends or neither")
                }
                if (body.isEmpty() || body.any { it !in bodyAllowed }) {
                    PayloadBuildResult.Invalid("Codabar allows digits 0–9 and - $ : / . +")
                } else {
                    PayloadBuildResult.Valid(upper)
                }
            }
            QrBarcodeFormat.ITF -> {
                if (!input.all { it.isDigit() } || input.length < 2 || input.length % 2 != 0) {
                    PayloadBuildResult.Invalid("ITF requires an even number of digits (at least 2)")
                } else {
                    PayloadBuildResult.Valid(input)
                }
            }
            QrBarcodeFormat.PDF417, QrBarcodeFormat.AZTEC -> PayloadBuildResult.Valid(input)
            QrBarcodeFormat.DATA_MATRIX -> {
                if (input.any { it.code > 255 }) {
                    PayloadBuildResult.Invalid("Data Matrix supports standard Latin/ASCII characters")
                } else {
                    PayloadBuildResult.Valid(input)
                }
            }
        }
    }

    fun parseScannedValue(
        rawValue: String,
        format: QrBarcodeFormat
    ): ParsedQrMetadata {
        val trimmed = rawValue.trim()
        if (!format.is2D && format != QrBarcodeFormat.QR_CODE) {
            return ParsedQrMetadata(
                contentType = QrContentType.PRODUCT,
                headline = trimmed,
                detailLines = listOf("Format" to format.displayName, "Code" to trimmed)
            )
        }

        // Wi-Fi: WIFI:T:WPA;S:MyWifi;P:pass;H:false;;
        if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
            val fields = parseWifiFields(trimmed)
            val ssid = fields["S"].orEmpty().ifBlank { "Wi-Fi Network" }
            val sec = fields["T"].orEmpty().ifBlank { "WPA" }
            val pass = fields["P"].orEmpty()
            val details = buildList {
                add("Network (SSID)" to ssid)
                add("Security" to sec)
                if (pass.isNotEmpty()) add("Password" to pass)
                fields["H"]?.let { if (it.equals("true", ignoreCase = true)) add("Visibility" to "Hidden") }
            }
            return ParsedQrMetadata(
                contentType = QrContentType.WIFI,
                headline = ssid,
                detailLines = details
            )
        }

        // vCard
        if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true)) {
            val lines = trimmed.lines()
            var fn = ""
            var org = ""
            var tel = ""
            var email = ""
            lines.forEach { line ->
                val upper = line.uppercase()
                when {
                    upper.startsWith("FN:") -> fn = line.substringAfter(':')
                    upper.startsWith("N:") && fn.isEmpty() -> fn = line.substringAfter(':').replace(';', ' ').trim()
                    upper.startsWith("ORG:") -> org = line.substringAfter(':')
                    upper.startsWith("TEL") && line.contains(':') -> if (tel.isEmpty()) tel = line.substringAfter(':')
                    upper.startsWith("EMAIL") && line.contains(':') -> if (email.isEmpty()) email = line.substringAfter(':')
                }
            }
            val details = buildList {
                if (fn.isNotEmpty()) add("Name" to fn)
                if (org.isNotEmpty()) add("Organization" to org)
                if (tel.isNotEmpty()) add("Phone" to tel)
                if (email.isNotEmpty()) add("Email" to email)
            }
            return ParsedQrMetadata(
                contentType = QrContentType.CONTACT,
                headline = fn.ifBlank { tel.ifBlank { "Contact Card" } },
                detailLines = details,
                dialNumber = tel.takeIf { it.isNotBlank() },
                mailtoUri = email.takeIf { it.isNotBlank() }?.let { "mailto:$it" }
            )
        }

        // HTTP/HTTPS URL
        val lower = trimmed.lowercase()
        if (lower.startsWith("https://") || lower.startsWith("http://") || looksLikeBareDomainUrl(trimmed)) {
            val normalized = if (lower.startsWith("http://") || lower.startsWith("https://")) trimmed else "https://$trimmed"
            return ParsedQrMetadata(
                contentType = QrContentType.URL,
                headline = normalized,
                detailLines = listOf("Website" to normalized),
                launchableUrl = normalized
            )
        }

        // Phone tel:
        if (lower.startsWith("tel:")) {
            val number = trimmed.substringAfter(':')
            return ParsedQrMetadata(
                contentType = QrContentType.PHONE,
                headline = number,
                detailLines = listOf("Phone Number" to number),
                dialNumber = number
            )
        }

        // Email mailto: or MATMSG:
        if (lower.startsWith("mailto:")) {
            val address = trimmed.substringAfter(':').substringBefore('?')
            return ParsedQrMetadata(
                contentType = QrContentType.EMAIL,
                headline = address.ifBlank { trimmed },
                detailLines = listOf("Email" to address.ifBlank { trimmed }),
                mailtoUri = trimmed
            )
        }

        // SMS smsto: / sms:
        if (lower.startsWith("smsto:") || lower.startsWith("sms:")) {
            val bodyAfterScheme = trimmed.substringAfter(':')
            val number = bodyAfterScheme.substringBefore(':')
            val msg = bodyAfterScheme.substringAfter(':', "")
            val details = buildList {
                add("Recipient" to number)
                if (msg.isNotBlank()) add("Message" to msg)
            }
            return ParsedQrMetadata(
                contentType = QrContentType.SMS,
                headline = number,
                detailLines = details,
                smsUri = "smsto:$number"
            )
        }

        // Geo location geo:
        if (lower.startsWith("geo:")) {
            val coords = trimmed.substringAfter(':').substringBefore('?')
            return ParsedQrMetadata(
                contentType = QrContentType.LOCATION,
                headline = coords,
                detailLines = listOf("Coordinates" to coords),
                geoUri = trimmed
            )
        }

        // Plain phone number heuristic
        if (trimmed.matches(Regex("^\\+?[0-9][0-9\\s-]{5,18}$"))) {
            return ParsedQrMetadata(
                contentType = QrContentType.PHONE,
                headline = trimmed,
                detailLines = listOf("Phone Number" to trimmed),
                dialNumber = trimmed.replace(" ", "")
            )
        }

        return ParsedQrMetadata(
            contentType = QrContentType.TEXT,
            headline = trimmed,
            detailLines = listOf("Content" to trimmed)
        )
    }

    fun computeUpcEanCheckDigit(digitsWithoutCheck: String): Int {
        var sum = 0
        val reversed = digitsWithoutCheck.reversed()
        for (i in reversed.indices) {
            val d = reversed[i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        return (10 - (sum % 10)) % 10
    }

    private fun validateGtinDigits(
        input: String,
        shortLen: Int,
        fullLen: Int,
        formatName: String
    ): PayloadBuildResult {
        if (!input.all { it.isDigit() } || (input.length != shortLen && input.length != fullLen)) {
            return PayloadBuildResult.Invalid("$formatName requires $shortLen or $fullLen numeric digits")
        }
        if (input.length == fullLen) {
            val expected = computeUpcEanCheckDigit(input.dropLast(1))
            val actual = input.last() - '0'
            if (expected != actual) {
                return PayloadBuildResult.Invalid(
                    "$formatName check digit should be $expected (got $actual)"
                )
            }
        }
        return PayloadBuildResult.Valid(input)
    }

    private fun expandUpcEForCheckDigit(upce: String): String? {
        if (upce.length != 8) return null
        val ns = upce[0]
        val d1 = upce[1]
        val d2 = upce[2]
        val d3 = upce[3]
        val d4 = upce[4]
        val d5 = upce[5]
        val d6 = upce[6]
        val check = upce[7]
        val body = when (d6) {
            '0', '1', '2' -> "$ns$d1$d2${d6}0000$d3$d4$d5"
            '3' -> "$ns$d1$d2${d3}00000$d4$d5"
            '4' -> "$ns$d1$d2$d3${d4}00000$d5"
            else -> "$ns$d1$d2$d3$d4${d5}0000$d6"
        }
        return "$body$check"
    }

    private fun looksLikeBareDomainUrl(text: String): Boolean {
        if (text.contains(' ') || text.contains('@')) return false
        return text.matches(Regex("^(www\\.)?[A-Za-z0-9-]+\\.[A-Za-z]{2,}(/.*)?$"))
    }

    private fun parseWifiFields(raw: String): Map<String, String> {
        val body = raw.substringAfter("WIFI:", "")
        val result = mutableMapOf<String, String>()
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (ch in body) {
            if (escaped) {
                current.append(ch)
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == ';') {
                if (current.isNotEmpty()) {
                    tokens += current.toString()
                    current.clear()
                }
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) tokens += current.toString()
        tokens.forEach { token ->
            val key = token.substringBefore(':').uppercase()
            val value = token.substringAfter(':', "")
            if (key.isNotEmpty()) result[key] = value
        }
        return result
    }

    private fun escapeWifiField(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")

    private fun escapeVCard(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
