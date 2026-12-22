package com.example.qr.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrContentType
import com.example.qr.model.QrHistoryItem
import com.example.qr.model.QrScanSource

@Entity(tableName = "qr_scan_history")
data class QrHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val rawValue: String,
    val displayValue: String,
    val formatName: String,
    val contentTypeName: String,
    val sourceName: String,
    val scannedAtMs: Long
) {
    fun toDomain(): QrHistoryItem = QrHistoryItem(
        id = id,
        rawValue = rawValue,
        displayValue = displayValue,
        format = QrBarcodeFormat.fromStorageName(formatName),
        contentType = QrContentType.fromStorageName(contentTypeName),
        source = QrScanSource.fromStorageName(sourceName),
        scannedAtMs = scannedAtMs
    )
}
