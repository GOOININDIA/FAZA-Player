package com.example.qr.data

import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrContentType
import com.example.qr.model.QrHistoryItem
import com.example.qr.model.QrScanSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QrHistoryRepository @Inject constructor(
    private val dao: QrHistoryDao
) {
    fun observeHistory(): Flow<List<QrHistoryItem>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun recordScan(
        rawValue: String,
        displayValue: String,
        format: QrBarcodeFormat,
        contentType: QrContentType,
        source: QrScanSource,
        scannedAtMs: Long = System.currentTimeMillis()
    ): Long {
        return dao.insert(
            QrHistoryEntity(
                rawValue = rawValue,
                displayValue = displayValue,
                formatName = format.name,
                contentTypeName = contentType.name,
                sourceName = source.name,
                scannedAtMs = scannedAtMs
            )
        )
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }
}
