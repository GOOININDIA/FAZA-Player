package com.example.ui.screens

import android.media.MediaCodecList
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomAudioCodecProfile
import com.example.data.model.CustomVideoCodecProfile
import com.example.data.model.DecoderMode
import com.example.data.model.HwSettings
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

private enum class CustomCodecTarget {
    VIDEO,
    AUDIO
}

private data class DeviceDecoderDescriptor(
    val name: String,
    val isHardware: Boolean,
    val formatsLabel: String
)

private fun queryDeviceDecoders(isVideo: Boolean): List<DeviceDecoderDescriptor> {
    val mimePrefix = if (isVideo) "video/" else "audio/"
    return runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .asSequence()
            .filter { !it.isEncoder }
            .mapNotNull { info ->
                val matchingTypes = info.supportedTypes.filter {
                    it.startsWith(mimePrefix, ignoreCase = true)
                }
                if (matchingTypes.isEmpty()) return@mapNotNull null
                val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    val lower = info.name.lowercase()
                    !lower.startsWith("omx.google.") && !lower.startsWith("c2.android.")
                }
                val shortFormats = matchingTypes
                    .map { mime ->
                        mime.substringAfter('/')
                            .removePrefix("x-vnd.on2.")
                            .removePrefix("vnd.")
                            .replace("avc", "H.264", ignoreCase = true)
                            .replace("hevc", "HEVC", ignoreCase = true)
                            .replace("av01", "AV1", ignoreCase = true)
                            .replace("mp4a-latm", "AAC", ignoreCase = true)
                            .replace("mpeg", "MP3", ignoreCase = true)
                            .uppercase()
                    }
                    .distinct()
                    .take(3)
                    .joinToString(" · ")
                DeviceDecoderDescriptor(
                    name = info.name,
                    isHardware = isHw,
                    formatsLabel = shortFormats
                )
            }
            .distinctBy { it.name }
            .sortedWith(compareByDescending<DeviceDecoderDescriptor> { it.isHardware }.thenBy { it.name })
            .take(18)
            .toList()
    }.getOrDefault(emptyList())
}

@Composable
fun HwEngineScreen(
    hwSettings: HwSettings,
    onUpdateHwSettings: (HwSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var customCodecTab by rememberSaveable { mutableStateOf(CustomCodecTarget.VIDEO) }
    val deviceVideoDecoders = remember { queryDeviceDecoders(isVideo = true) }
    val deviceAudioDecoders = remember { queryDeviceDecoders(isVideo = false) }

    val decoderShortLabel = when (hwSettings.decoderMode) {
        DecoderMode.AUTO -> "Auto"
        DecoderMode.HARDWARE -> "HW+"
        DecoderMode.SOFTWARE -> "SW"
    }
    val decoderSummary = when (hwSettings.decoderMode) {
        DecoderMode.AUTO -> "Auto Smart Decoding"
        DecoderMode.HARDWARE -> "Hardware MediaCodec (HW+)"
        DecoderMode.SOFTWARE -> "Software FFmpeg (SW)"
    }
    val decoderSubtitle = when (hwSettings.decoderMode) {
        DecoderMode.AUTO -> "Automatically chooses the best hardware or software codec per video"
        DecoderMode.HARDWARE -> "GPU-accelerated decoding for smooth, battery-efficient playback"
        DecoderMode.SOFTWARE -> "CPU-based decoding for maximum codec & format compatibility"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth, maxHeight)
        val stackControls = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
        ) {
            FreshSubScreenHeader(
                title = "HW Engine",
                subtitle = "MediaCodec acceleration, custom codecs & frame rate",
                onBack = onBack,
                backTestTag = "hw_engine_back_button",
                badgeText = if (hwSettings.customCodecEnabled) "Custom" else decoderShortLabel
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Active Engine Overview Hero Card (Ice Cyan FreshActionCard)
                item(key = "hw_engine_hero") {
                    FreshActionCard(
                        tone = BentoTone.ICE_CYAN,
                        icon = Icons.Rounded.Bolt,
                        title = decoderSummary,
                        subtitle = if (hwSettings.customCodecEnabled) {
                            "Custom Codec active • Video: ${hwSettings.customVideoCodecProfile.shortLabel} · Audio: ${hwSettings.customAudioCodecProfile.shortLabel}"
                        } else {
                            decoderSubtitle
                        },
                        circularIconBadge = true,
                        trailingBadgeText = decoderShortLabel,
                        showChevron = false,
                        onClick = null
                    )
                }

                // 2. Decoder Mode Selection Card
                item(key = "hw_engine_decoder_mode") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Decoder Mode")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "DECODER",
                                        fontFamily = SplineSansMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Pick how FAZA Player decodes video & high-bitrate streams",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (stackControls) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            DecoderModeTile(
                                                label = "Auto",
                                                icon = Icons.Rounded.AutoAwesome,
                                                selected = hwSettings.decoderMode == DecoderMode.AUTO,
                                                onClick = {
                                                    onUpdateHwSettings(
                                                        hwSettings.copy(
                                                            decoderMode = DecoderMode.AUTO,
                                                            hardwareAcceleration = true
                                                        )
                                                    )
                                                },
                                                testTag = "decoder_mode_auto",
                                                modifier = Modifier.weight(1f)
                                            )
                                            DecoderModeTile(
                                                label = "HW+",
                                                icon = Icons.Rounded.Bolt,
                                                selected = hwSettings.decoderMode == DecoderMode.HARDWARE,
                                                onClick = {
                                                    onUpdateHwSettings(
                                                        hwSettings.copy(
                                                            decoderMode = DecoderMode.HARDWARE,
                                                            hardwareAcceleration = true
                                                        )
                                                    )
                                                },
                                                testTag = "decoder_mode_hardware",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        DecoderModeTile(
                                            label = "SW",
                                            icon = Icons.Rounded.Memory,
                                            selected = hwSettings.decoderMode == DecoderMode.SOFTWARE,
                                            onClick = {
                                                onUpdateHwSettings(
                                                    hwSettings.copy(
                                                        decoderMode = DecoderMode.SOFTWARE,
                                                        hardwareAcceleration = false
                                                    )
                                                )
                                            },
                                            testTag = "decoder_mode_software",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DecoderModeTile(
                                            label = "Auto",
                                            icon = Icons.Rounded.AutoAwesome,
                                            selected = hwSettings.decoderMode == DecoderMode.AUTO,
                                            onClick = {
                                                onUpdateHwSettings(
                                                    hwSettings.copy(
                                                        decoderMode = DecoderMode.AUTO,
                                                        hardwareAcceleration = true
                                                    )
                                                )
                                            },
                                            testTag = "decoder_mode_auto",
                                            modifier = Modifier.weight(1f)
                                        )
                                        DecoderModeTile(
                                            label = "HW+",
                                            icon = Icons.Rounded.Bolt,
                                            selected = hwSettings.decoderMode == DecoderMode.HARDWARE,
                                            onClick = {
                                                onUpdateHwSettings(
                                                    hwSettings.copy(
                                                        decoderMode = DecoderMode.HARDWARE,
                                                        hardwareAcceleration = true
                                                    )
                                                )
                                            },
                                            testTag = "decoder_mode_hardware",
                                            modifier = Modifier.weight(1f)
                                        )
                                        DecoderModeTile(
                                            label = "SW",
                                            icon = Icons.Rounded.Memory,
                                            selected = hwSettings.decoderMode == DecoderMode.SOFTWARE,
                                            onClick = {
                                                onUpdateHwSettings(
                                                    hwSettings.copy(
                                                        decoderMode = DecoderMode.SOFTWARE,
                                                        hardwareAcceleration = false
                                                    )
                                                )
                                            },
                                            testTag = "decoder_mode_software",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Custom Codec Studio (Audio & Video)
                item(key = "hw_engine_custom_codec") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Custom Codec (Video & Audio)")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Code,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Custom Codec",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Configure custom decoders separately for video & audio",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (hwSettings.customCodecEnabled) {
                                        IconButton(
                                            onClick = {
                                                onUpdateHwSettings(
                                                    hwSettings.copy(
                                                        customVideoCodecProfile = CustomVideoCodecProfile.DEFAULT,
                                                        customAudioCodecProfile = CustomAudioCodecProfile.DEFAULT,
                                                        customVideoDecoderName = "",
                                                        customAudioDecoderName = ""
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("hw_custom_codec_reset_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = "Reset custom codec settings",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                HwEngineToggleRow(
                                    title = "Enable Custom Codec",
                                    subtitle = "Override default MediaCodec & FFmpeg routing for video or audio",
                                    checked = hwSettings.customCodecEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateHwSettings(hwSettings.copy(customCodecEnabled = enabled))
                                    },
                                    testTag = "hw_custom_codec_toggle"
                                )

                                AnimatedVisibility(
                                    visible = hwSettings.customCodecEnabled,
                                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )

                                        // Video / Audio Segmented Switcher
                                        Surface(
                                            shape = RoundedCornerShape(if (stackControls) 20.dp else 999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            AdaptiveSplitOrStack(
                                                shouldStack = stackControls,
                                                spacing = 6.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(4.dp),
                                                first = {
                                                    CustomCodecTargetTab(
                                                        label = "Video Codec",
                                                        icon = Icons.Rounded.Videocam,
                                                        selected = customCodecTab == CustomCodecTarget.VIDEO,
                                                        onClick = { customCodecTab = CustomCodecTarget.VIDEO },
                                                        testTag = "hw_custom_codec_tab_video",
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                },
                                                second = {
                                                    CustomCodecTargetTab(
                                                        label = "Audio Codec",
                                                        icon = Icons.Rounded.Audiotrack,
                                                        selected = customCodecTab == CustomCodecTarget.AUDIO,
                                                        onClick = { customCodecTab = CustomCodecTarget.AUDIO },
                                                        testTag = "hw_custom_codec_tab_audio",
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            )
                                        }

                                        if (customCodecTab == CustomCodecTarget.VIDEO) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "VIDEO DECODER PROFILE",
                                                    fontFamily = SplineSansMonoFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 0.6.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                CustomVideoCodecProfile.entries.forEach { profile ->
                                                    CodecProfileOptionRow(
                                                        title = profile.label,
                                                        subtitle = profile.description,
                                                        selected = hwSettings.customVideoCodecProfile == profile,
                                                        onClick = {
                                                            onUpdateHwSettings(
                                                                hwSettings.copy(customVideoCodecProfile = profile)
                                                            )
                                                        },
                                                        testTag = "hw_video_profile_${profile.name.lowercase()}"
                                                    )
                                                }

                                                if (hwSettings.customVideoCodecProfile == CustomVideoCodecProfile.CUSTOM_CODEC_NAME) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    CustomDecoderOverridePicker(
                                                        label = "Custom Video Decoder Name",
                                                        placeholder = "e.g. c2.qti.avc.decoder or c2.android.hevc.decoder",
                                                        value = hwSettings.customVideoDecoderName,
                                                        onValueChange = { name ->
                                                            onUpdateHwSettings(
                                                                hwSettings.copy(customVideoDecoderName = name)
                                                            )
                                                        },
                                                        decoders = deviceVideoDecoders,
                                                        inputTestTag = "hw_custom_video_decoder_input"
                                                    )
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "AUDIO DECODER PROFILE",
                                                    fontFamily = SplineSansMonoFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 0.6.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                CustomAudioCodecProfile.entries.forEach { profile ->
                                                    CodecProfileOptionRow(
                                                        title = profile.label,
                                                        subtitle = profile.description,
                                                        selected = hwSettings.customAudioCodecProfile == profile,
                                                        onClick = {
                                                            onUpdateHwSettings(
                                                                hwSettings.copy(customAudioCodecProfile = profile)
                                                            )
                                                        },
                                                        testTag = "hw_audio_profile_${profile.name.lowercase()}"
                                                    )
                                                }

                                                if (hwSettings.customAudioCodecProfile == CustomAudioCodecProfile.CUSTOM_CODEC_NAME) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    CustomDecoderOverridePicker(
                                                        label = "Custom Audio Decoder Name",
                                                        placeholder = "e.g. c2.android.aac.decoder or c2.android.opus.decoder",
                                                        value = hwSettings.customAudioDecoderName,
                                                        onValueChange = { name ->
                                                            onUpdateHwSettings(
                                                                hwSettings.copy(customAudioDecoderName = name)
                                                            )
                                                        },
                                                        decoders = deviceAudioDecoders,
                                                        inputTestTag = "hw_custom_audio_decoder_input"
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

                // 4. Playback Pipeline Options Card
                item(key = "hw_engine_pipeline_options") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Playback Optimizations")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HwEngineToggleRow(
                                    title = "Software Fallback",
                                    subtitle = "Automatically switch to SW decoding if a codec fails",
                                    checked = hwSettings.enableDecoderFallback,
                                    onCheckedChange = {
                                        onUpdateHwSettings(hwSettings.copy(enableDecoderFallback = it))
                                    },
                                    testTag = "hw_software_fallback_toggle"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                HwEngineToggleRow(
                                    title = "Tunneled Playback",
                                    subtitle = "Lower latency for smooth 1080p & 4K playback",
                                    checked = hwSettings.tunneledPlayback,
                                    onCheckedChange = {
                                        onUpdateHwSettings(hwSettings.copy(tunneledPlayback = it))
                                    },
                                    testTag = "hw_tunneled_playback_toggle"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                HwEngineToggleRow(
                                    title = "Match Frame Rate",
                                    subtitle = "Sync display refresh rate to video frame rate",
                                    checked = hwSettings.matchFrameRate,
                                    onCheckedChange = {
                                        onUpdateHwSettings(hwSettings.copy(matchFrameRate = it))
                                    },
                                    testTag = "hw_match_frame_rate_toggle"
                                )
                            }
                        }
                    }
                }

                item(key = "hw_engine_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CustomCodecTargetTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
        label = "custom_codec_tab_bg_$label"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 150),
        label = "custom_codec_tab_fg_$label"
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        AutoFitText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            minVisualSizeDp = 8.dp
        )
    }
}

@Composable
private fun CodecProfileOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomDecoderOverridePicker(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    decoders: List<DeviceDecoderDescriptor>,
    inputTestTag: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { AutoFitText(text = placeholder, minVisualSizeDp = 8.dp, modifier = Modifier.fillMaxWidth()) },
            singleLine = true,
            trailingIcon = if (value.isNotEmpty()) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear custom codec"
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTestTag)
        )

        if (decoders.isNotEmpty()) {
            Text(
                text = "AVAILABLE ON THIS DEVICE (${decoders.size})",
                fontFamily = SplineSansMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                decoders.forEach { decoder ->
                    val isPicked = value.equals(decoder.name, ignoreCase = true)
                    Surface(
                        onClick = { onValueChange(decoder.name) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPicked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isPicked) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoFitText(
                                    text = decoder.name,
                                    fontFamily = SplineSansMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    minVisualSizeDp = 7.5.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (decoder.formatsLabel.isNotBlank()) {
                                    AutoFitText(
                                        text = decoder.formatsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minVisualSizeDp = 7.5.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (decoder.isHardware) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = if (decoder.isHardware) "HW" else "SW",
                                    fontFamily = SplineSansMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (decoder.isHardware) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DecoderModeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 160),
        label = "decoder_tile_bg_$label"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 160),
        label = "decoder_tile_content_$label"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .tabPopScale(selected = selected)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                minVisualSizeDp = 8.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HwEngineToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(durationMillis = 140),
        label = "hw_toggle_track_$title"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 140),
        label = "hw_toggle_thumb_$title"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hw_toggle_offset_$title"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .semantics {
                stateDescription = if (checked) "On" else "Off"
            }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
