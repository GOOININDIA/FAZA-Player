package com.example.ui.player

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.example.R
import com.example.data.model.SubtitleStylePreset
import com.example.ui.components.AutoFitText
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import java.io.File
import java.util.Locale

internal enum class TrackOverlayTab {
    SUBTITLES,
    AUDIO
}

@Immutable
internal data class PlayerTrackOption(
    val id: String,
    val label: String,
    val detail: String?,
    val isSelected: Boolean,
    val trackGroup: TrackGroup,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
internal fun extractTracks(
    tracks: Tracks,
    trackType: Int
): List<PlayerTrackOption> {
    val result = mutableListOf<PlayerTrackOption>()
    var counter = 1
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type != trackType) return@forEachIndexed
        for (trackIdx in 0 until group.length) {
            if (!group.isTrackSupported(trackIdx)) continue
            val format = group.getTrackFormat(trackIdx)
            val label = buildReadableTrackLabel(format, trackType, counter)
            val detail = buildReadableTrackDetail(format, trackType)
            result.add(
                PlayerTrackOption(
                    id = "${trackType}_${groupIdx}_$trackIdx",
                    label = label,
                    detail = detail,
                    isSelected = group.isTrackSelected(trackIdx),
                    trackGroup = group.mediaTrackGroup,
                    trackIndex = trackIdx
                )
            )
            counter++
        }
    }
    return result
}

@OptIn(UnstableApi::class)
private fun buildReadableTrackLabel(format: Format, trackType: Int, index: Int): String {
    val langCode = format.language?.trim().orEmpty()
    val readableLang = if (langCode.isNotEmpty() && !langCode.equals("und", ignoreCase = true)) {
        Locale.forLanguageTag(langCode).getDisplayLanguage(Locale.ENGLISH)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
            .takeIf { it.isNotBlank() }
    } else {
        null
    }
    val rawLabel = format.label?.trim().takeIf { !it.isNullOrBlank() }

    return when {
        readableLang != null && rawLabel != null && !rawLabel.equals(readableLang, ignoreCase = true) ->
            "$readableLang • $rawLabel"
        readableLang != null -> readableLang
        rawLabel != null -> rawLabel
        trackType == C.TRACK_TYPE_AUDIO -> "Audio Track $index"
        else -> "Subtitle Track $index"
    }
}

@OptIn(UnstableApi::class)
private fun buildReadableTrackDetail(format: Format, trackType: Int): String? {
    val parts = mutableListOf<String>()
    if (trackType == C.TRACK_TYPE_AUDIO) {
        when (format.channelCount) {
            1 -> parts.add("Mono")
            2 -> parts.add("Stereo")
            6 -> parts.add("5.1 Surround")
            8 -> parts.add("7.1 Surround")
            in 3..32 -> parts.add("${format.channelCount}ch")
        }
        format.sampleMimeType?.let { mime ->
            val codecName = when {
                mime.contains("atrac3", true) || mime.contains("aa3", true) || mime.contains("oma", true) -> "AA3 / ATRAC3"
                mime.contains("ac4", true) -> "AC-4"
                mime.contains("eac3-joc", true) -> "E-AC-3 Atmos"
                mime.contains("eac3", true) -> "E-AC-3"
                mime.contains("ac3", true) -> "AC-3"
                mime.contains("true-hd", true) || mime.contains("truehd", true) || mime.contains("mlp", true) -> "TrueHD"
                mime.contains("aac", true) || mime.contains("mp4a", true) -> "AAC"
                mime.contains("opus", true) -> "Opus"
                mime.contains("vorbis", true) -> "Vorbis"
                mime.contains("flac", true) -> "FLAC"
                mime.contains("alac", true) -> "ALAC"
                mime.contains("mpeg", true) -> "MP3"
                mime.contains("dts", true) -> "DTS"
                mime.contains("raw", true) || mime.contains("pcm", true) -> "PCM"
                else -> mime.substringAfter('/').uppercase(Locale.US)
            }
            if (codecName.isNotBlank()) parts.add(codecName)
        }
    } else {
        format.sampleMimeType?.let { mime ->
            val fmt = when {
                mime == MimeTypes.APPLICATION_SUBRIP -> "SRT"
                mime == MimeTypes.TEXT_VTT -> "WebVTT"
                mime == MimeTypes.TEXT_SSA -> "ASS / SSA"
                mime == MimeTypes.APPLICATION_TTML -> "TTML"
                mime.contains("cea608", true) || mime.contains("cea708", true) -> "Closed Captions"
                mime.contains("pgs", true) -> "PGS"
                mime.contains("vobsub", true) -> "VobSub"
                else -> mime.substringAfter('/').uppercase(Locale.US)
            }
            if (fmt.isNotBlank()) parts.add(fmt)
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

internal fun resolveSubtitleDisplayName(context: Context, uri: Uri): String {
    var displayName: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (col >= 0) displayName = cursor.getString(col)
            }
        }
    }
    return displayName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "Custom Subtitle"
}

internal fun inferSubtitleMimeType(fileName: String, contentType: String?): String {
    val lower = fileName.lowercase(Locale.US)
    val mimeLower = contentType?.lowercase(Locale.US).orEmpty()
    return when {
        lower.endsWith(".vtt") || lower.endsWith(".webvtt") || mimeLower.contains("vtt") ->
            MimeTypes.TEXT_VTT
        lower.endsWith(".ass") || lower.endsWith(".ssa") || mimeLower.contains("ssa") || mimeLower.contains("ass") ->
            MimeTypes.TEXT_SSA
        lower.endsWith(".ttml") || lower.endsWith(".xml") || lower.endsWith(".dfxp") || mimeLower.contains("ttml") ->
            MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

internal fun copySubtitleToCache(context: Context, sourceUri: Uri, fileName: String): File? {
    return runCatching {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        val destFile = File(context.cacheDir, "faza_sub_${System.currentTimeMillis()}_$safeName")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (destFile.exists() && destFile.length() > 0L) destFile else null
    }.getOrNull()
}

@OptIn(UnstableApi::class)
internal fun applySubtitleStyle(
    subtitleView: SubtitleView?,
    style: SubtitleStylePreset,
    textSizeSp: Float = 18f
) {
    if (subtitleView == null) return
    val captionStyle = when (style) {
        SubtitleStylePreset.TRANSPARENT -> CaptionStyleCompat(
            android.graphics.Color.WHITE,
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            android.graphics.Color.BLACK,
            Typeface.DEFAULT_BOLD
        )
        SubtitleStylePreset.DROP_SHADOW -> CaptionStyleCompat(
            android.graphics.Color.WHITE,
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
            0xE6000000.toInt(),
            Typeface.DEFAULT_BOLD
        )
        SubtitleStylePreset.YELLOW_CINEMA -> CaptionStyleCompat(
            0xFFFFD84D.toInt(),
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            android.graphics.Color.BLACK,
            Typeface.DEFAULT_BOLD
        )
        SubtitleStylePreset.TRANSLUCENT_BOX -> CaptionStyleCompat(
            android.graphics.Color.WHITE,
            0x8A000000.toInt(),
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_NONE,
            android.graphics.Color.TRANSPARENT,
            Typeface.DEFAULT
        )
        SubtitleStylePreset.CLASSIC_BLACK -> CaptionStyleCompat(
            android.graphics.Color.WHITE,
            0xDE000000.toInt(),
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
            android.graphics.Color.BLACK,
            Typeface.DEFAULT
        )
        SubtitleStylePreset.HIGH_CONTRAST -> CaptionStyleCompat(
            0xFFFFFF00.toInt(),
            0xF0000000.toInt(),
            android.graphics.Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_NONE,
            android.graphics.Color.TRANSPARENT,
            Typeface.DEFAULT_BOLD
        )
    }
    subtitleView.setApplyEmbeddedStyles(false)
    subtitleView.setApplyEmbeddedFontSizes(false)
    subtitleView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
    subtitleView.setBottomPaddingFraction(0.025f)
    subtitleView.setStyle(captionStyle)
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrackSelectionOverlay(
    activeTab: TrackOverlayTab?,
    subtitlesEnabled: Boolean,
    selectedSubtitleStyle: SubtitleStylePreset,
    subtitleTracks: List<PlayerTrackOption>,
    audioTracks: List<PlayerTrackOption>,
    onSwitchTab: (TrackOverlayTab) -> Unit,
    onToggleSubtitlesEnabled: (Boolean) -> Unit,
    onSelectSubtitleStyle: (SubtitleStylePreset) -> Unit,
    onSelectSubtitleTrack: (PlayerTrackOption) -> Unit,
    onPickCustomSubtitle: () -> Unit,
    onSelectAudioTrack: (PlayerTrackOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = activeTab != null,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        val currentTab = activeTab ?: TrackOverlayTab.SUBTITLES
        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                )
                .displayCutoutPadding()
        ) {
            val metrics = remember(maxWidth, maxHeight) {
                computeAdaptivePlayerMetrics(maxWidth, maxHeight)
            }
            val overlayBottomPadding = if (metrics.isCompactHeight) {
                14.dp
            } else {
                metrics.speedOverlayBottomPadding
            }
            val cardMaxHeight = (maxHeight - overlayBottomPadding - 16.dp).coerceAtLeast(210.dp)
            val cardMaxWidth = when {
                metrics.isTablet -> 480.dp
                metrics.isLandscape -> 440.dp
                else -> 400.dp
            }
            val bodyScrollState = rememberScrollState()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = metrics.hudHorizontalPadding,
                        end = metrics.hudHorizontalPadding,
                        top = 12.dp,
                        bottom = overlayBottomPadding
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(
                                animationSpec = tween(200),
                                initialOffsetY = { it / 3 }
                            ) + scaleIn(
                                animationSpec = tween(200),
                                initialScale = 0.95f
                            ),
                            exit = slideOutVertically(
                                animationSpec = tween(150),
                                targetOffsetY = { it / 3 }
                            ) + scaleOut(
                                animationSpec = tween(150),
                                targetScale = 0.95f
                            )
                        )
                        .fillMaxWidth()
                        .widthIn(max = cardMaxWidth)
                        .heightIn(max = cardMaxHeight)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {}
                        )
                        .testTag("player_track_overlay"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Pinned Header + Tab Switcher (Subtitles / Audio)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TrackTabPill(
                                    label = stringResource(R.string.player_subtitles_tab),
                                    icon = Icons.Rounded.ClosedCaption,
                                    selected = currentTab == TrackOverlayTab.SUBTITLES,
                                    onClick = { onSwitchTab(TrackOverlayTab.SUBTITLES) },
                                    testTag = "track_tab_subtitles"
                                )
                                TrackTabPill(
                                    label = stringResource(R.string.player_audio_tab),
                                    icon = Icons.Rounded.Audiotrack,
                                    selected = currentTab == TrackOverlayTab.AUDIO,
                                    onClick = { onSwitchTab(TrackOverlayTab.AUDIO) },
                                    testTag = "track_tab_audio"
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("player_track_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_track_close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Scrollable Body so landscape and small screens never clip controls or tracks
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(bodyScrollState)
                        ) {
                            TabPopUpContent(
                                targetState = currentTab,
                                modifier = Modifier.fillMaxWidth(),
                                label = "player_track_tab_pop_up"
                            ) { activeTrackTab ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                            if (activeTrackTab == TrackOverlayTab.SUBTITLES) {
                                // Subtitles On / Off Toggle Row
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (subtitlesEnabled) {
                                                    stringResource(R.string.player_subtitles_on)
                                                } else {
                                                    stringResource(R.string.player_subtitles_off)
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (subtitleTracks.isEmpty()) {
                                                    "Add an .srt, .vtt, or .ass file below"
                                                } else {
                                                    "${subtitleTracks.size} subtitle track(s) available"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = subtitlesEnabled,
                                            onCheckedChange = onToggleSubtitlesEnabled,
                                            modifier = Modifier.testTag("player_subtitles_switch")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Optional Subtitle Style Selector (Transparent background + optional styles)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.player_subtitle_style_heading),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.player_subtitle_style_optional),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    AutoFitText(
                                        text = selectedSubtitleStyle.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        minVisualSizeDp = 7.5.dp
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("player_subtitle_style_row"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(horizontal = 1.dp)
                                ) {
                                    items(SubtitleStylePreset.entries, key = { it.name }) { preset ->
                                        SubtitleStyleOptionCard(
                                            preset = preset,
                                            selected = selectedSubtitleStyle == preset,
                                            onClick = { onSelectSubtitleStyle(preset) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (subtitleTracks.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        subtitleTracks.forEach { track ->
                                            TrackSelectionRow(
                                                label = track.label,
                                                detail = track.detail,
                                                selected = subtitlesEnabled && track.isSelected,
                                                onClick = { onSelectSubtitleTrack(track) },
                                                testTag = "subtitle_track_${track.id}"
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Button(
                                    onClick = onPickCustomSubtitle,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("player_add_custom_subtitle_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.player_add_custom_subtitle),
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                // Audio Language Selection Tab
                                if (audioTracks.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No selectable audio tracks found in this video.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.player_audio_language_heading),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        audioTracks.forEach { track ->
                                            TrackSelectionRow(
                                                label = track.label,
                                                detail = track.detail,
                                                selected = track.isSelected,
                                                onClick = { onSelectAudioTrack(track) },
                                                testTag = "audio_track_${track.id}"
                                            )
                                        }
                                    }
                                }
                            }
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
        },
        modifier = Modifier
            .tabPopScale(selected = selected)
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                minVisualSizeDp = 8.dp
            )
        }
    }
}

@Composable
private fun TrackSelectionRow(
    label: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (selected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (!detail.isNullOrBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitleStyleOptionCard(
    preset: SubtitleStylePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val previewBg = when (preset) {
        SubtitleStylePreset.TRANSPARENT,
        SubtitleStylePreset.DROP_SHADOW,
        SubtitleStylePreset.YELLOW_CINEMA -> Color.Transparent
        SubtitleStylePreset.TRANSLUCENT_BOX -> Color.Black.copy(alpha = 0.56f)
        SubtitleStylePreset.CLASSIC_BLACK -> Color.Black.copy(alpha = 0.88f)
        SubtitleStylePreset.HIGH_CONTRAST -> Color.Black.copy(alpha = 0.95f)
    }
    val previewTextColor = when (preset) {
        SubtitleStylePreset.YELLOW_CINEMA -> Color(0xFFFFD84D)
        SubtitleStylePreset.HIGH_CONTRAST -> Color(0xFFFFFF00)
        else -> Color.White
    }
    val previewShadow = when (preset) {
        SubtitleStylePreset.TRANSPARENT,
        SubtitleStylePreset.YELLOW_CINEMA -> Shadow(
            color = Color.Black,
            offset = Offset(0f, 0f),
            blurRadius = 5f
        )
        SubtitleStylePreset.DROP_SHADOW,
        SubtitleStylePreset.CLASSIC_BLACK -> Shadow(
            color = Color.Black.copy(alpha = 0.95f),
            offset = Offset(1.5f, 2f),
            blurRadius = 4f
        )
        else -> null
    }
    val previewWeight = when (preset) {
        SubtitleStylePreset.TRANSPARENT,
        SubtitleStylePreset.DROP_SHADOW,
        SubtitleStylePreset.YELLOW_CINEMA,
        SubtitleStylePreset.HIGH_CONTRAST -> FontWeight.Bold
        else -> FontWeight.Medium
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .widthIn(min = 82.dp)
            .heightIn(min = 48.dp)
            .testTag("subtitle_style_${preset.name.lowercase(Locale.US)}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF2B3445),
                                Color(0xFF475468),
                                Color(0xFF232B38)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(previewBg)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aa",
                        style = TextStyle(
                            color = previewTextColor,
                            fontSize = 13.sp,
                            fontWeight = previewWeight,
                            shadow = previewShadow
                        ),
                        maxLines = 1
                    )
                }
            }
            AutoFitText(
                text = preset.label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = OutfitFontFamily,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                minVisualSizeDp = 7.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

