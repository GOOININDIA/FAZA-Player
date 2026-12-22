package com.example.qr.model

import androidx.compose.runtime.Immutable
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.zxing.BarcodeFormat

enum class QrBarcodeFormat(
    val displayName: String,
    val shortBadge: String,
    val mlKitFormat: Int,
    val zxingFormat: BarcodeFormat,
    val is2D: Boolean,
    val helperHint: String,
    val sampleValue: String
) {
    QR_CODE(
        displayName = "QR Code",
        shortBadge = "QR",
        mlKitFormat = Barcode.FORMAT_QR_CODE,
        zxingFormat = BarcodeFormat.QR_CODE,
        is2D = true,
        helperHint = "Any text, URL, Wi-Fi, contact or JSON",
        sampleValue = "https://example.com"
    ),
    EAN_13(
        displayName = "EAN-13",
        shortBadge = "EAN-13",
        mlKitFormat = Barcode.FORMAT_EAN_13,
        zxingFormat = BarcodeFormat.EAN_13,
        is2D = false,
        helperHint = "12 or 13 numeric digits (13th checksum auto-checked)",
        sampleValue = "5901234123457"
    ),
    EAN_8(
        displayName = "EAN-8",
        shortBadge = "EAN-8",
        mlKitFormat = Barcode.FORMAT_EAN_8,
        zxingFormat = BarcodeFormat.EAN_8,
        is2D = false,
        helperHint = "7 or 8 numeric digits",
        sampleValue = "96385074"
    ),
    UPC_A(
        displayName = "UPC-A",
        shortBadge = "UPC-A",
        mlKitFormat = Barcode.FORMAT_UPC_A,
        zxingFormat = BarcodeFormat.UPC_A,
        is2D = false,
        helperHint = "11 or 12 numeric digits",
        sampleValue = "036000291452"
    ),
    UPC_E(
        displayName = "UPC-E",
        shortBadge = "UPC-E",
        mlKitFormat = Barcode.FORMAT_UPC_E,
        zxingFormat = BarcodeFormat.UPC_E,
        is2D = false,
        helperHint = "7 or 8 digits starting with 0 or 1",
        sampleValue = "04210007"
    ),
    CODE_128(
        displayName = "Code 128",
        shortBadge = "Code 128",
        mlKitFormat = Barcode.FORMAT_CODE_128,
        zxingFormat = BarcodeFormat.CODE_128,
        is2D = false,
        helperHint = "Alphanumeric ASCII text (1–80 chars)",
        sampleValue = "FAZA-128004"
    ),
    CODE_39(
        displayName = "Code 39",
        shortBadge = "Code 39",
        mlKitFormat = Barcode.FORMAT_CODE_39,
        zxingFormat = BarcodeFormat.CODE_39,
        is2D = false,
        helperHint = "Uppercase A–Z, 0–9 and - . $ / + % space",
        sampleValue = "FAZA-39"
    ),
    CODE_93(
        displayName = "Code 93",
        shortBadge = "Code 93",
        mlKitFormat = Barcode.FORMAT_CODE_93,
        zxingFormat = BarcodeFormat.CODE_93,
        is2D = false,
        helperHint = "Uppercase A–Z, 0–9 and - . $ / + % space",
        sampleValue = "FAZA93"
    ),
    CODABAR(
        displayName = "Codabar",
        shortBadge = "Codabar",
        mlKitFormat = Barcode.FORMAT_CODABAR,
        zxingFormat = BarcodeFormat.CODABAR,
        is2D = false,
        helperHint = "Digits 0–9 and - $ : / . + (optional A–D guards)",
        sampleValue = "12345678"
    ),
    ITF(
        displayName = "ITF",
        shortBadge = "ITF",
        mlKitFormat = Barcode.FORMAT_ITF,
        zxingFormat = BarcodeFormat.ITF,
        is2D = false,
        helperHint = "Even count of numeric digits (min 2 digits)",
        sampleValue = "1234567890"
    ),
    PDF417(
        displayName = "PDF417",
        shortBadge = "PDF417",
        mlKitFormat = Barcode.FORMAT_PDF417,
        zxingFormat = BarcodeFormat.PDF_417,
        is2D = true,
        helperHint = "2D stacked text or ID data",
        sampleValue = "FAZA PDF417 PAYLOAD"
    ),
    DATA_MATRIX(
        displayName = "Data Matrix",
        shortBadge = "DataMatrix",
        mlKitFormat = Barcode.FORMAT_DATA_MATRIX,
        zxingFormat = BarcodeFormat.DATA_MATRIX,
        is2D = true,
        helperHint = "Compact ISO-8859-1 text or serial number",
        sampleValue = "DM-FAZA-2026"
    ),
    AZTEC(
        displayName = "Aztec",
        shortBadge = "Aztec",
        mlKitFormat = Barcode.FORMAT_AZTEC,
        zxingFormat = BarcodeFormat.AZTEC,
        is2D = true,
        helperHint = "Compact 2D ticket or text data",
        sampleValue = "FAZA-AZTEC-PASS"
    );

    companion object {
        val barcodeOnlyFormats: List<QrBarcodeFormat> = entries.filter { it != QR_CODE }

        fun fromMlKit(format: Int): QrBarcodeFormat? =
            entries.firstOrNull { it.mlKitFormat == format }

        fun fromStorageName(name: String): QrBarcodeFormat =
            entries.firstOrNull { it.name == name } ?: QR_CODE
    }
}

enum class QrContentType(val displayLabel: String) {
    TEXT("Text"),
    URL("Website URL"),
    CONTACT("Contact"),
    PHONE("Phone"),
    EMAIL("Email"),
    SMS("SMS"),
    WIFI("Wi-Fi"),
    LOCATION("Location"),
    PRODUCT("Barcode");

    companion object {
        fun fromStorageName(name: String): QrContentType =
            entries.firstOrNull { it.name == name } ?: TEXT
    }
}

enum class QrGeneratorCategory(val displayName: String) {
    TEXT("Text"),
    URL("Website URL"),
    CONTACT("Contact"),
    PHONE("Phone Number"),
    EMAIL("Email"),
    SMS("SMS"),
    WIFI("Wi-Fi"),
    LOCATION("Location")
}

enum class QrGeneratorMode(val label: String) {
    QR("QR Code"),
    BARCODE("Barcode")
}

enum class WifiSecurityType(val qrToken: String, val label: String) {
    WPA("WPA", "WPA/WPA2/WPA3"),
    WEP("WEP", "WEP"),
    NONE("nopass", "Open (No password)")
}

enum class QrScanSource(val label: String) {
    CAMERA("Camera"),
    GALLERY("Gallery");

    companion object {
        fun fromStorageName(name: String): QrScanSource =
            entries.firstOrNull { it.name == name } ?: CAMERA
    }
}

@Immutable
data class ParsedQrMetadata(
    val contentType: QrContentType,
    val headline: String,
    val detailLines: List<Pair<String, String>> = emptyList(),
    val launchableUrl: String? = null,
    val dialNumber: String? = null,
    val mailtoUri: String? = null,
    val smsUri: String? = null,
    val geoUri: String? = null
)

@Immutable
data class QrHistoryItem(
    val id: Long = 0L,
    val rawValue: String,
    val displayValue: String,
    val format: QrBarcodeFormat,
    val contentType: QrContentType,
    val source: QrScanSource,
    val scannedAtMs: Long
)

@Immutable
data class QrColorPreset(
    val name: String,
    val foregroundArgb: Int,
    val backgroundArgb: Int
)

object QrColorPresets {
    val presets: List<QrColorPreset> = listOf(
        QrColorPreset("Classic Ink", 0xFF0B0E14.toInt(), 0xFFFFFFFF.toInt()),
        QrColorPreset("Deep Ocean", 0xFF0A2463.toInt(), 0xFFF4F8FF.toInt()),
        QrColorPreset("Emerald Dark", 0xFF064E3B.toInt(), 0xFFECFDF5.toInt()),
        QrColorPreset("Royal Violet", 0xFF3B0764.toInt(), 0xFFFAF5FF.toInt()),
        QrColorPreset("Crimson Studio", 0xFF7F1D1D.toInt(), 0xFFFFF5F5.toInt()),
        QrColorPreset("Night Neon", 0xFF67E8F9.toInt(), 0xFF0F172A.toInt())
    )
}
