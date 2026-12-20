package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.photos.FileSizePreset
import com.example.photos.PHOTO_TARGET_SIZE_PRESETS
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.ResizedPreviewResult
import com.example.photos.TargetFileSizeUnit
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoTargetFileSizeCard(
    enabled: Boolean,
    sizeInput: String,
    unit: TargetFileSizeUnit,
    parsedTargetBytes: Long?,
    outputFormat: PhotoOutputFormat,
    preview: ResizedPreviewResult?,
    isRenderingPreview: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSizeInputChange: (String) -> Unit,
    onUnitChange: (TargetFileSizeUnit) -> Unit,
    onSelectPreset: (FileSizePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackUnitToggle = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with icon + title + toggle switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (enabled) cs.primaryContainer else cs.surfaceContainerLow,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Compress,
                                contentDescription = null,
                                tint = if (enabled) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_resize_target_size_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.photo_resize_target_size_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("photo_resize_target_size_switch")
                )
            }

            // Quick KB / MB Presets (always 1-tap accessible; tapping any chip enables target size mode)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.photo_resize_target_size_presets_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PHOTO_TARGET_SIZE_PRESETS.forEach { preset ->
                        val presetSelected = enabled &&
                            unit == preset.unit &&
                            sizeInput.trim() == preset.valueText
                        TargetSizePresetChip(
                            label = preset.label,
                            selected = presetSelected,
                            onClick = { onSelectPreset(preset) },
                            testTag = "photo_resize_target_preset_${preset.valueText}_${preset.unit.label.lowercase()}"
                        )
                    }
                }
            }

            // Expanded Custom KB / MB Input + Unit Switcher + Live Fit Status
            AnimatedVisibility(
                visible = enabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val unitSwitcher: @Composable () -> Unit = {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TargetFileSizeUnit.entries.forEach { option ->
                                    val selected = unit == option
                                    Surface(
                                        onClick = { onUnitChange(option) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) cs.primary else cs.surfaceContainerLow,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_resize_unit_${option.label.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = option.label,
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (stackUnitToggle) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = sizeInput,
                                onValueChange = { raw ->
                                    onSizeInputChange(PhotoResizeEngine.sanitizeFileSizeInput(raw))
                                },
                                label = { Text(stringResource(R.string.photo_resize_target_size_input_label)) },
                                placeholder = { Text(stringResource(R.string.photo_resize_target_size_input_hint)) },
                                suffix = {
                                    Text(
                                        text = unit.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                },
                                singleLine = true,
                                isError = sizeInput.isNotBlank() && parsedTargetBytes == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("photo_resize_target_size_input")
                            )
                            unitSwitcher()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = sizeInput,
                                onValueChange = { raw ->
                                    onSizeInputChange(PhotoResizeEngine.sanitizeFileSizeInput(raw))
                                },
                                label = { Text(stringResource(R.string.photo_resize_target_size_input_label)) },
                                placeholder = { Text(stringResource(R.string.photo_resize_target_size_input_hint)) },
                                suffix = {
                                    Text(
                                        text = unit.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                },
                                singleLine = true,
                                isError = sizeInput.isNotBlank() && parsedTargetBytes == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("photo_resize_target_size_input")
                            )
                            unitSwitcher()
                        }
                    }

                    // Live Fit Result / Feedback Banner
                    when {
                        parsedTargetBytes == null -> {
                            Text(
                                text = stringResource(R.string.photo_resize_target_size_invalid),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        isRenderingPreview -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerLow,
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = cs.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.photo_resize_target_size_optimizing,
                                            PhotoResizeEngine.formatReadableBytes(parsedTargetBytes)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        preview != null && preview.targetFileSizeBytes == parsedTargetBytes -> {
                            val reached = preview.reachedTargetFileSize
                            val actualText = PhotoResizeEngine.formatReadableBytes(preview.estimatedSizeBytes)
                            val targetText = PhotoResizeEngine.formatReadableBytes(parsedTargetBytes)
                            val statusText = if (reached) {
                                if (outputFormat.supportsQuality) {
                                    stringResource(
                                        R.string.photo_resize_target_size_fitted_with_quality,
                                        actualText,
                                        targetText,
                                        preview.width,
                                        preview.height,
                                        preview.quality
                                    )
                                } else {
                                    stringResource(
                                        R.string.photo_resize_target_size_fitted,
                                        actualText,
                                        targetText,
                                        preview.width,
                                        preview.height
                                    )
                                }
                            } else {
                                stringResource(
                                    R.string.photo_resize_target_size_smallest,
                                    actualText,
                                    targetText
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (reached) LiveStatusGreen.copy(alpha = 0.14f) else cs.tertiaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (reached) LiveStatusGreen.copy(alpha = 0.4f) else cs.tertiary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("photo_resize_target_size_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (reached) LiveStatusGreen else cs.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = statusText,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (reached) LiveStatusGreen else cs.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (!outputFormat.supportsQuality) {
                        Text(
                            text = stringResource(R.string.photo_resize_target_size_png_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TargetSizePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) cs.primary else cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onPrimary else cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
