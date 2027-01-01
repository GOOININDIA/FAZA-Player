package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ai.ui.FazaAiCloudEmblem
import com.example.data.model.UpdateInfo
import com.example.data.repository.UpdateRepository
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import com.example.util.ApkDownloadState

private val UpdateCyan = Color(0xFF22D3EE)
private val UpdateViolet = Color(0xFF8B5CF6)
private val UpdatePink = Color(0xFFF472B6)
private val UpdateGold = Color(0xFFFCD34D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateAvailablePopupDialog(
    updateInfo: UpdateInfo,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onDownloadNow: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onLater: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val latestLabel = UpdateRepository.formatVersionLabel(updateInfo.latestVersionName)
    val currentLabel = UpdateRepository.formatVersionLabel(updateInfo.currentVersionName)
    val isDownloading = apkDownloadState is ApkDownloadState.Downloading
    var manualPulse by remember { mutableStateOf(false) }

    val outerBorder = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                UpdateCyan.copy(alpha = if (isDark) 0.62f else 0.48f),
                UpdateViolet.copy(alpha = if (isDark) 0.62f else 0.48f),
                UpdatePink.copy(alpha = if (isDark) 0.54f else 0.40f),
                UpdateGold.copy(alpha = if (isDark) 0.48f else 0.34f)
            )
        )
    }

    val headerBackdrop = remember(isDark, cs.surfaceContainerHigh, cs.surfaceContainerLowest) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    UpdateViolet.copy(alpha = 0.24f),
                    UpdateCyan.copy(alpha = 0.14f),
                    cs.surfaceContainerHigh
                )
            } else {
                listOf(
                    Color(0xFFECFEFF),
                    Color(0xFFF3E8FF),
                    cs.surfaceContainerLowest
                )
            }
        )
    }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .testTag("update_available_popup_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = cs.surface,
            border = BorderStroke(1.3.dp, outerBorder),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Banner with Animated Iridescent Cloud Emblem
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_popup_emblem_header"),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, outerBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBackdrop)
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FazaAiCloudEmblem(
                                    size = 72.dp,
                                    isThinking = isDownloading || manualPulse,
                                    showParticles = true,
                                    onClick = { manualPulse = !manualPulse }
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.github_update_popup_title),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = BoldHeadingFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = 26.sp
                                        ),
                                        color = cs.onSurface,
                                        softWrap = true
                                    )
                                    Text(
                                        text = "A new FAZA Player release is ready on GitHub (${updateInfo.repositoryName}).",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = OutfitFontFamily,
                                            lineHeight = 18.sp
                                        ),
                                        color = cs.onSurfaceVariant,
                                        softWrap = true
                                    )
                                }
                                IconButton(
                                    onClick = onLater,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("update_popup_close_button")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cs.surfaceContainerHighest.copy(alpha = 0.85f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Close update popup",
                                                tint = cs.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.primaryContainer,
                                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = "$currentLabel → $latestLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = SplineSansMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onPrimaryContainer,
                                        softWrap = true,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                if (updateInfo.releaseDate.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.secondaryContainer
                                    ) {
                                        Text(
                                            text = updateInfo.releaseDate,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                                            color = cs.onSecondaryContainer,
                                            softWrap = true,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (!updateInfo.apkAssetName.isNullOrBlank()) {
                                    val sizeText = UpdateRepository.formatFileSize(updateInfo.apkSizeBytes)
                                    val apkLabel = if (sizeText.isNotBlank()) {
                                        "APK: ${updateInfo.apkAssetName} ($sizeText)"
                                    } else {
                                        "APK: ${updateInfo.apkAssetName}"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.tertiaryContainer
                                    ) {
                                        Text(
                                            text = apkLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = cs.onTertiaryContainer,
                                            softWrap = true,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                // Full Scrollable Release Information (zero truncated or hidden text)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .testTag("update_popup_scroll_body"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (apkDownloadState !is ApkDownloadState.Idle) {
                        DirectDownloadProgressCard(
                            downloadState = apkDownloadState,
                            onCancel = onCancelDownload,
                            onOpenDownloads = onOpenDownloads,
                            onRetry = onDownloadNow,
                            showActionButtons = false
                        )
                    }

                    val notesText = updateInfo.releaseNotes.ifBlank {
                        updateInfo.statusMessage
                    }
                    if (updateInfo.releaseTitle.isNotBlank() || notesText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.72f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.github_update_release_notes_title),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.primary,
                                        softWrap = true
                                    )
                                }
                                if (updateInfo.releaseTitle.isNotBlank()) {
                                    Text(
                                        text = updateInfo.releaseTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = BoldHeadingFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 20.sp
                                        ),
                                        color = cs.onSurface,
                                        softWrap = true
                                    )
                                }
                                if (notesText.isNotBlank()) {
                                    Text(
                                        text = notesText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            lineHeight = 21.sp
                                        ),
                                        color = cs.onSurfaceVariant,
                                        softWrap = true
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-width / Responsive Action Row with >= 48.dp Touch Targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (apkDownloadState) {
                        is ApkDownloadState.Downloading -> {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_cancel_download_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.github_update_cancel_download),
                                    softWrap = true
                                )
                            }
                            Button(
                                onClick = onLater,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_update_background_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.github_update_background),
                                    softWrap = true
                                )
                            }
                        }

                        is ApkDownloadState.Completed -> {
                            OutlinedButton(
                                onClick = onLater,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_update_later_button")
                            ) {
                                Text(text = "Done", softWrap = true)
                            }
                            Button(
                                onClick = {
                                    onOpenDownloads()
                                    onLater()
                                },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_open_downloads_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.github_update_open_downloads),
                                    softWrap = true
                                )
                            }
                        }

                        is ApkDownloadState.Failed -> {
                            OutlinedButton(
                                onClick = onLater,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_update_later_button")
                            ) {
                                Text(text = "Later", softWrap = true)
                            }
                            Button(
                                onClick = onDownloadNow,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_retry_download_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.github_update_retry_download),
                                    softWrap = true
                                )
                            }
                        }

                        ApkDownloadState.Idle -> {
                            OutlinedButton(
                                onClick = onLater,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_update_later_button")
                            ) {
                                Text(text = "Later", softWrap = true)
                            }
                            Button(
                                onClick = onDownloadNow,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("popup_update_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (updateInfo.apkDownloadUrl != null) {
                                        stringResource(R.string.github_update_download_now)
                                    } else {
                                        "Open GitHub"
                                    },
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
