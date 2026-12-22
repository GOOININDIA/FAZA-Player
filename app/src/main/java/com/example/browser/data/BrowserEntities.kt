package com.example.browser.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.browser.model.BrowserBookmarkItem
import com.example.browser.model.BrowserDownloadItem
import com.example.browser.model.BrowserHistoryItem
import com.example.browser.model.DownloadStatus

@Entity(tableName = "browser_bookmarks")
data class BrowserBookmarkEntity(
    @PrimaryKey
    val url: String,
    val title: String,
    val createdAtMs: Long
) {
    fun toModel(): BrowserBookmarkItem = BrowserBookmarkItem(
        url = url,
        title = title,
        createdAtMs = createdAtMs
    )
}

@Entity(tableName = "browser_history")
data class BrowserHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val url: String,
    val title: String,
    val visitedAtMs: Long
) {
    fun toModel(): BrowserHistoryItem = BrowserHistoryItem(
        id = id,
        url = url,
        title = title,
        visitedAtMs = visitedAtMs
    )
}

@Entity(tableName = "browser_downloads")
data class BrowserDownloadEntity(
    @PrimaryKey
    val id: String,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val statusName: String,
    val localUriString: String?,
    val stagingPath: String?,
    val displayFolder: String,
    val errorMessage: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): BrowserDownloadItem = BrowserDownloadItem(
        id = id,
        url = url,
        fileName = fileName,
        mimeType = mimeType,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        status = DownloadStatus.fromName(statusName),
        localUriString = localUriString,
        stagingPath = stagingPath,
        displayFolder = displayFolder,
        errorMessage = errorMessage,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(item: BrowserDownloadItem): BrowserDownloadEntity = BrowserDownloadEntity(
            id = item.id,
            url = item.url,
            fileName = item.fileName,
            mimeType = item.mimeType,
            totalBytes = item.totalBytes,
            downloadedBytes = item.downloadedBytes,
            statusName = item.status.name,
            localUriString = item.localUriString,
            stagingPath = item.stagingPath,
            displayFolder = item.displayFolder,
            errorMessage = item.errorMessage,
            createdAtMs = item.createdAtMs,
            updatedAtMs = item.updatedAtMs
        )
    }
}

@Entity(tableName = "browser_ad_block_rules")
data class BrowserAdBlockRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val typeName: String,
    val pattern: String,
    val targetDomain: String,
    val enabled: Boolean,
    val createdAtMs: Long
) {
    fun toModel(): com.example.browser.model.BrowserCustomBlockRule =
        com.example.browser.model.BrowserCustomBlockRule(
            id = id,
            type = com.example.browser.model.AdBlockRuleType.fromName(typeName),
            pattern = pattern,
            targetDomain = targetDomain,
            enabled = enabled,
            createdAtMs = createdAtMs
        )

    companion object {
        fun fromModel(rule: com.example.browser.model.BrowserCustomBlockRule): BrowserAdBlockRuleEntity =
            BrowserAdBlockRuleEntity(
                id = rule.id,
                typeName = rule.type.name,
                pattern = rule.pattern,
                targetDomain = rule.targetDomain,
                enabled = rule.enabled,
                createdAtMs = rule.createdAtMs
            )
    }
}
