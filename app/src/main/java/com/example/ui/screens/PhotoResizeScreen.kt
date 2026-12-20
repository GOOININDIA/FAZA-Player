package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.photos.PHOTO_SCALE_PERCENTAGES
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.PhotoSourceInfo
import com.example.photos.ResizedPreviewResult
import com.example.photos.ResolutionPreset
import com.example.photos.SavedResizedPhotoResult
import com.example.photos.TargetFileSizeUnit
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoResizeScreen(
    initialPhotoUri: Uri?,
    onPhotoSaved: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var activeUri by remember(initialPhotoUri) { mutableStateOf(initialPhotoUri) }
    var sourceInfo by remember { mutableStateOf<PhotoSourceInfo?>(null) }
    var isLoadingSource by remember { mutableStateOf(initialPhotoUri != null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    // Resize state
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var targetWidth by remember { mutableIntStateOf(0) }
    var targetHeight by remember { mutableIntStateOf(0) }
    var maintainAspectRatio by remember { mutableStateOf(true) }
    var outputFormat by remember { mutableStateOf(PhotoOutputFormat.JPG) }
    var qualityPercent by remember { mutableIntStateOf(90) }
    var activePresetLabel by remember { mutableStateOf<String?>("Original") }
    var activeScalePercent by remember { mutableStateOf<Int?>(100) }
    var previewTab by remember { mutableStateOf(ResizePreviewTab.RESIZED) }

    // Custom Target File Size (KB / MB) state
    var targetFileSizeEnabled by remember { mutableStateOf(false) }
    var targetFileSizeInput by remember { mutableStateOf("200") }
    var targetFileSizeUnit by remember { mutableStateOf(TargetFileSizeUnit.KB) }
    val parsedTargetFileSizeBytes: Long? = remember(targetFileSizeInput, targetFileSizeUnit) {
        PhotoResizeEngine.parseTargetFileSizeBytes(targetFileSizeInput, targetFileSizeUnit)
    }
    val activeTargetFileSizeBytes: Long? = if (targetFileSizeEnabled) parsedTargetFileSizeBytes else null

    // Background rendering, saving & sharing state
    var previewResult by remember { mutableStateOf<ResizedPreviewResult?>(null) }
    var isRenderingPreview by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isPreparingShare by remember { mutableStateOf(false) }
    var savedResult by remember { mutableStateOf<SavedResizedPhotoResult?>(null) }
    var showShareSheet by remember { mutableStateOf(false) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            activeUri = uri
            savedResult = null
            previewResult = null
        }
    }

    val launchGalleryPicker: () -> Unit = {
        runCatching {
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val resetToOriginal: () -> Unit = {
        sourceInfo?.let { src ->
            targetWidth = src.originalWidth
            targetHeight = src.originalHeight
            widthInput = src.originalWidth.toString()
            heightInput = src.originalHeight.toString()
            maintainAspectRatio = true
            outputFormat = src.detectedFormat
            qualityPercent = 90
            activePresetLabel = "Original"
            activeScalePercent = 100
            targetFileSizeEnabled = false
            targetFileSizeInput = "200"
            targetFileSizeUnit = TargetFileSizeUnit.KB
        }
    }

    // Inspect photo metadata off the main thread whenever activeUri changes
    LaunchedEffect(activeUri) {
        val uri = activeUri
        if (uri == null) {
            sourceInfo = null
            isLoadingSource = false
            loadError = null
            return@LaunchedEffect
        }
        isLoadingSource = true
        loadError = null
        previewResult = null
        val inspected = PhotoResizeEngine.inspectPhoto(context, uri)
        if (inspected == null) {
            sourceInfo = null
            loadError = context.getString(R.string.photo_resize_error_load)
        } else {
            sourceInfo = inspected
            targetWidth = inspected.originalWidth
            targetHeight = inspected.originalHeight
            widthInput = inspected.originalWidth.toString()
            heightInput = inspected.originalHeight.toString()
            maintainAspectRatio = true
            outputFormat = inspected.detectedFormat
            qualityPercent = 90
            activePresetLabel = "Original"
            activeScalePercent = 100
            targetFileSizeEnabled = false
            targetFileSizeInput = "200"
            targetFileSizeUnit = TargetFileSizeUnit.KB
        }
        isLoadingSource = false
    }

    // Debounced background preview + exact file size estimation (supports both manual & KB/MB target size)
    LaunchedEffect(
        sourceInfo,
        targetWidth,
        targetHeight,
        outputFormat,
        qualityPercent,
        targetFileSizeEnabled,
        activeTargetFileSizeBytes
    ) {
        val src = sourceInfo ?: return@LaunchedEffect
        if (targetWidth < PhotoResizeEngine.MIN_DIMENSION_PX || targetHeight < PhotoResizeEngine.MIN_DIMENSION_PX) {
            return@LaunchedEffect
        }
        if (targetFileSizeEnabled && activeTargetFileSizeBytes == null) {
            isRenderingPreview = false
            return@LaunchedEffect
        }
        isRenderingPreview = true
        delay(if (activeTargetFileSizeBytes != null) 300 else 220)
        val generated = if (activeTargetFileSizeBytes != null) {
            PhotoResizeEngine.generatePreviewForTargetSize(
                context = context,
                source = src,
                maxWidth = targetWidth,
                maxHeight = targetHeight,
                format = outputFormat,
                targetFileSizeBytes = activeTargetFileSizeBytes
            )
        } else {
            PhotoResizeEngine.generatePreview(
                context = context,
                source = src,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                format = outputFormat,
                quality = qualityPercent
            )
        }
        previewResult = generated
        isRenderingPreview = false
    }

    val shareWithOptions: (ShareImageChoice, String) -> Unit = { choice, caption ->
        val src = sourceInfo
        if (src != null && !isPreparingShare) {
            scope.launch {
                isPreparingShare = true
                val chooserTitle = context.getString(R.string.photo_resize_share_chooser_title)
                val shareOutcome = when (choice) {
                    ShareImageChoice.ORIGINAL -> {
                        val origFile = PhotoResizeEngine.stageOriginalForShare(context, src)
                        if (origFile != null) {
                            PhotoResizeEngine.shareFileViaAndroidSharesheet(
                                context = context,
                                file = origFile,
                                mimeType = src.mimeType.ifBlank { src.detectedFormat.mimeType },
                                caption = caption,
                                chooserTitle = chooserTitle
                            )
                        } else {
                            Result.failure(IllegalStateException("Could not stage original photo"))
                        }
                    }

                    ShareImageChoice.RESIZED -> {
                        val effectiveW = previewResult?.width ?: targetWidth
                        val effectiveH = previewResult?.height ?: targetHeight
                        val existingSaved = savedResult
                        val useSavedFile = existingSaved != null &&
                            existingSaved.width == effectiveW &&
                            existingSaved.height == effectiveH &&
                            existingSaved.mimeType == outputFormat.mimeType &&
                            existingSaved.shareFile.exists() &&
                            (activeTargetFileSizeBytes == null ||
                                existingSaved.fileSizeBytes <= activeTargetFileSizeBytes)

                        val fileToShare = if (useSavedFile) {
                            existingSaved.shareFile
                        } else {
                            val currentPreview = previewResult
                            val previewMatches = currentPreview != null &&
                                currentPreview.format == outputFormat &&
                                currentPreview.targetFileSizeBytes == activeTargetFileSizeBytes &&
                                currentPreview.previewFile.exists() &&
                                (activeTargetFileSizeBytes != null ||
                                    (currentPreview.width == targetWidth &&
                                        currentPreview.height == targetHeight &&
                                        currentPreview.quality == (if (outputFormat.supportsQuality) qualityPercent else 100)))
                            if (previewMatches) {
                                currentPreview.previewFile
                            } else if (activeTargetFileSizeBytes != null) {
                                PhotoResizeEngine.generatePreviewForTargetSize(
                                    context = context,
                                    source = src,
                                    maxWidth = targetWidth,
                                    maxHeight = targetHeight,
                                    format = outputFormat,
                                    targetFileSizeBytes = activeTargetFileSizeBytes
                                )?.previewFile
                            } else {
                                PhotoResizeEngine.generatePreview(
                                    context = context,
                                    source = src,
                                    targetWidth = targetWidth,
                                    targetHeight = targetHeight,
                                    format = outputFormat,
                                    quality = qualityPercent
                                )?.previewFile
                            }
                        }

                        if (fileToShare != null && fileToShare.exists()) {
                            PhotoResizeEngine.shareFileViaAndroidSharesheet(
                                context = context,
                                file = fileToShare,
                                mimeType = outputFormat.mimeType,
                                caption = caption,
                                chooserTitle = chooserTitle
                            )
                        } else {
                            Result.failure(IllegalStateException("Could not prepare resized photo"))
                        }
                    }
                }
                isPreparingShare = false
                if (shareOutcome.isSuccess) {
                    showShareSheet = false
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_resize_error_share),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackDenseControls = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.photo_resize_screen_title),
                subtitle = sourceInfo?.displayName ?: stringResource(R.string.photos_resize_desc),
                onBack = onClose,
                backTestTag = "photo_resize_back_button",
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        IconButton(
                            onClick = launchGalleryPicker,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_resize_pick_another_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.photo_resize_pick_another),
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (sourceInfo != null) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            IconButton(
                                onClick = resetToOriginal,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("photo_resize_header_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.photo_resize_reset),
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            )

            when {
                isLoadingSource -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FazaLoadingScanScreen(
                            scanContext = FazaScanContext.PHOTO_RESIZE,
                            fullScreen = false,
                            testTag = "photo_resize_loading_state"
                        )
                    }
                }

                sourceInfo == null -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(metrics.horizontalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveEmptyStateCard(
                            tone = BentoTone.SKY_BLUE,
                            organicShape = BentoOrganicShape.SOFT_HEXAGON,
                            icon = Icons.Rounded.PhotoSizeSelectLarge,
                            badgeLabel = "Offline Studio",
                            title = stringResource(R.string.photo_resize_pick_prompt_title),
                            description = loadError ?: stringResource(R.string.photo_resize_pick_prompt_desc)
                        ) { palette ->
                            Button(
                                onClick = launchGalleryPicker,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("photo_resize_empty_pick_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.photo_resize_pick_another),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                else -> {
                    val src = sourceInfo!!
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Original / Resized / Compare Preview Card
                        PhotoPreviewComparisonCard(
                            source = src,
                            preview = previewResult,
                            targetWidth = targetWidth,
                            targetHeight = targetHeight,
                            outputFormat = outputFormat,
                            isRenderingPreview = isRenderingPreview,
                            activeTab = previewTab,
                            onSelectTab = { previewTab = it }
                        )

                        // 2. Custom File Size (KB / MB) Card
                        PhotoTargetFileSizeCard(
                            enabled = targetFileSizeEnabled,
                            sizeInput = targetFileSizeInput,
                            unit = targetFileSizeUnit,
                            parsedTargetBytes = parsedTargetFileSizeBytes,
                            outputFormat = outputFormat,
                            preview = previewResult,
                            isRenderingPreview = isRenderingPreview,
                            onToggleEnabled = { enabled ->
                                targetFileSizeEnabled = enabled
                                if (enabled && targetFileSizeInput.isBlank()) {
                                    targetFileSizeInput = if (targetFileSizeUnit == TargetFileSizeUnit.KB) "200" else "1"
                                }
                            },
                            onSizeInputChange = { updated ->
                                targetFileSizeInput = updated
                                if (!targetFileSizeEnabled && updated.isNotBlank()) {
                                    targetFileSizeEnabled = true
                                }
                            },
                            onUnitChange = { newUnit ->
                                if (newUnit != targetFileSizeUnit) {
                                    val previousBytes = PhotoResizeEngine.parseTargetFileSizeBytes(
                                        targetFileSizeInput,
                                        targetFileSizeUnit
                                    )
                                    targetFileSizeUnit = newUnit
                                    targetFileSizeInput = if (previousBytes != null) {
                                        PhotoResizeEngine.formatValueForUnit(previousBytes, newUnit)
                                    } else {
                                        if (newUnit == TargetFileSizeUnit.KB) "200" else "1"
                                    }
                                }
                            },
                            onSelectPreset = { preset ->
                                targetFileSizeEnabled = true
                                targetFileSizeUnit = preset.unit
                                targetFileSizeInput = preset.valueText
                            }
                        )

                        // 2. Resize Controls Card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.photo_resize_dimensions_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                    Surface(
                                        onClick = resetToOriginal,
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.surfaceContainerLow,
                                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_resize_reset_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.photo_resize_reset),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.primary
                                            )
                                        }
                                    }
                                }

                                // Custom Width × Height + Lock/Unlock Button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = widthInput,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(5)
                                            widthInput = digits
                                            val parsed = digits.toIntOrNull()
                                            if (parsed != null && parsed >= PhotoResizeEngine.MIN_DIMENSION_PX) {
                                                if (maintainAspectRatio) {
                                                    val linkedH = PhotoResizeEngine.heightForLockedWidth(
                                                        parsed,
                                                        src.originalWidth,
                                                        src.originalHeight
                                                    )
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(parsed, linkedH)
                                                    targetWidth = clampedW
                                                    targetHeight = clampedH
                                                    heightInput = clampedH.toString()
                                                } else {
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(parsed, targetHeight)
                                                    targetWidth = clampedW
                                                    targetHeight = clampedH
                                                }
                                                activePresetLabel = null
                                                activeScalePercent = null
                                            }
                                        },
                                        label = { Text(stringResource(R.string.photo_resize_width_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("photo_resize_width_input")
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = if (maintainAspectRatio) cs.primaryContainer else cs.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (maintainAspectRatio) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant
                                        )
                                    ) {
                                        IconButton(
                                            onClick = { maintainAspectRatio = !maintainAspectRatio },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("photo_resize_aspect_lock_button")
                                        ) {
                                            Icon(
                                                imageVector = if (maintainAspectRatio) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = stringResource(
                                                    if (maintainAspectRatio) R.string.photo_resize_lock_desc
                                                    else R.string.photo_resize_unlock_desc
                                                ),
                                                tint = if (maintainAspectRatio) cs.primary else cs.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = heightInput,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(5)
                                            heightInput = digits
                                            val parsed = digits.toIntOrNull()
                                            if (parsed != null && parsed >= PhotoResizeEngine.MIN_DIMENSION_PX) {
                                                if (maintainAspectRatio) {
                                                    val linkedW = PhotoResizeEngine.widthForLockedHeight(
                                                        parsed,
                                                        src.originalWidth,
                                                        src.originalHeight
                                                    )
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(linkedW, parsed)
                                                    targetWidth = clampedW
                                                    targetHeight = clampedH
                                                    widthInput = clampedW.toString()
                                                } else {
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(targetWidth, parsed)
                                                    targetWidth = clampedW
                                                    targetHeight = clampedH
                                                }
                                                activePresetLabel = null
                                                activeScalePercent = null
                                            }
                                        },
                                        label = { Text(stringResource(R.string.photo_resize_height_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("photo_resize_height_input")
                                    )
                                }

                                // Maintain Aspect Ratio Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.photo_resize_aspect_ratio_title),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = stringResource(
                                                if (maintainAspectRatio) R.string.photo_resize_aspect_locked
                                                else R.string.photo_resize_aspect_unlocked
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = maintainAspectRatio,
                                        onCheckedChange = { locked ->
                                            maintainAspectRatio = locked
                                            if (locked && targetWidth >= PhotoResizeEngine.MIN_DIMENSION_PX) {
                                                val syncedH = PhotoResizeEngine.heightForLockedWidth(
                                                    targetWidth,
                                                    src.originalWidth,
                                                    src.originalHeight
                                                )
                                                val (cw, ch) = PhotoResizeEngine.clampDimensionsSafely(targetWidth, syncedH)
                                                targetWidth = cw
                                                targetHeight = ch
                                                widthInput = cw.toString()
                                                heightInput = ch.toString()
                                            }
                                        },
                                        modifier = Modifier.testTag("photo_resize_aspect_switch")
                                    )
                                }

                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                                // Preset Resolutions (Original, 480p, 720p, 1080p, 2K, 4K)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.photo_resize_presets_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ResizeOptionChip(
                                            label = stringResource(R.string.photo_resize_original_size),
                                            selected = activePresetLabel == "Original",
                                            onClick = {
                                                targetWidth = src.originalWidth
                                                targetHeight = src.originalHeight
                                                widthInput = src.originalWidth.toString()
                                                heightInput = src.originalHeight.toString()
                                                activePresetLabel = "Original"
                                                activeScalePercent = 100
                                            },
                                            testTag = "photo_resize_preset_original"
                                        )
                                        ResolutionPreset.entries.forEach { preset ->
                                            ResizeOptionChip(
                                                label = preset.label,
                                                selected = activePresetLabel == preset.label,
                                                onClick = {
                                                    val (w, h) = PhotoResizeEngine.dimensionsForPreset(
                                                        src.originalWidth,
                                                        src.originalHeight,
                                                        preset
                                                    )
                                                    targetWidth = w
                                                    targetHeight = h
                                                    widthInput = w.toString()
                                                    heightInput = h.toString()
                                                    activePresetLabel = preset.label
                                                    activeScalePercent = null
                                                },
                                                testTag = "photo_resize_preset_${preset.label.lowercase()}"
                                            )
                                        }
                                    }
                                }

                                // Percentage Resizing (25%, 50%, 75%, 100%, 150%, 200%)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.photo_resize_percentage_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PHOTO_SCALE_PERCENTAGES.forEach { percent ->
                                            ResizeOptionChip(
                                                label = "$percent%",
                                                selected = activeScalePercent == percent,
                                                onClick = {
                                                    val (w, h) = PhotoResizeEngine.dimensionsForPercentage(
                                                        src.originalWidth,
                                                        src.originalHeight,
                                                        percent
                                                    )
                                                    targetWidth = w
                                                    targetHeight = h
                                                    widthInput = w.toString()
                                                    heightInput = h.toString()
                                                    activeScalePercent = percent
                                                    activePresetLabel = if (percent == 100) "Original" else null
                                                },
                                                testTag = "photo_resize_percent_$percent"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Output Format & Quality Card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.photo_resize_format_quality_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )

                                // Output Format (JPG, PNG, WebP)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.photo_resize_output_format_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PhotoOutputFormat.entries.forEach { fmt ->
                                            val selected = outputFormat == fmt
                                            Surface(
                                                onClick = { outputFormat = fmt },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) cs.primary else cs.surfaceContainerLow,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("photo_resize_format_${fmt.name.lowercase()}")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = fmt.label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) cs.onPrimary else cs.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Quality Adjustment Slider (10%–100%)
                                val isAutoQuality = activeTargetFileSizeBytes != null && outputFormat.supportsQuality
                                val effectiveQuality = if (isAutoQuality) {
                                    previewResult?.quality ?: qualityPercent
                                } else {
                                    qualityPercent
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.photo_resize_quality_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = cs.primaryContainer,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        ) {
                                            Text(
                                                text = when {
                                                    !outputFormat.supportsQuality -> "100% Lossless"
                                                    isAutoQuality -> stringResource(
                                                        R.string.photo_resize_quality_auto_badge,
                                                        effectiveQuality
                                                    )
                                                    else -> "$qualityPercent%"
                                                },
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    FazaSlider(
                                        value = effectiveQuality.toFloat(),
                                        onValueChange = { qualityPercent = it.roundToInt().coerceIn(10, 100) },
                                        valueRange = 10f..100f,
                                        enabled = outputFormat.supportsQuality && !isAutoQuality,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("photo_resize_quality_slider")
                                    )
                                    if (!outputFormat.supportsQuality) {
                                        Text(
                                            text = stringResource(R.string.photo_resize_png_lossless_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    } else if (isAutoQuality) {
                                        Text(
                                            text = stringResource(R.string.photo_resize_quality_auto_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.photo_resize_saved_folder_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Sticky Bottom Bar: Cancel, Share, Save Image
                    Surface(
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val onSaveClick: () -> Unit = {
                            if (!isSaving) {
                                scope.launch {
                                    isSaving = true
                                    val result = PhotoResizeEngine.saveResizedPhoto(
                                        context = context,
                                        source = src,
                                        targetWidth = targetWidth,
                                        targetHeight = targetHeight,
                                        format = outputFormat,
                                        quality = qualityPercent,
                                        cachedPreview = previewResult,
                                        targetFileSizeBytes = activeTargetFileSizeBytes
                                    )
                                    isSaving = false
                                    result.onSuccess { saved ->
                                        savedResult = saved
                                        onPhotoSaved()
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.photo_resize_error_save),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }

                        if (stackDenseControls) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = onClose,
                                        enabled = !isSaving,
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_resize_cancel_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.photo_resize_cancel),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { showShareSheet = true },
                                        enabled = !isSaving && !isPreparingShare,
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_resize_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.photo_resize_share),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Button(
                                    onClick = onSaveClick,
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_resize_save_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = cs.onPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.photo_resize_saving),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SaveAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.photo_resize_save),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onClose,
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_resize_cancel_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.photo_resize_cancel),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { showShareSheet = true },
                                    enabled = !isSaving && !isPreparingShare,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_resize_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.photo_resize_share),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = onSaveClick,
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_resize_save_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = cs.onPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.photo_resize_saving),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SaveAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.photo_resize_save),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

    val currentSource = sourceInfo
    if (showShareSheet && currentSource != null) {
        PhotoShareOptionsSheet(
            source = currentSource,
            resizedWidth = previewResult?.width ?: targetWidth,
            resizedHeight = previewResult?.height ?: targetHeight,
            resizedFormat = outputFormat,
            resizedSizeBytes = previewResult?.estimatedSizeBytes ?: savedResult?.fileSizeBytes ?: 0L,
            isPreparingShare = isPreparingShare,
            onDismiss = { showShareSheet = false },
            onConfirmShare = shareWithOptions
        )
    }

    val activeSaved = savedResult
    if (activeSaved != null && !showShareSheet) {
        PhotoSavedSuccessSheet(
            savedResult = activeSaved,
            onShareNow = { showShareSheet = true },
            onDone = { savedResult = null }
        )
    }
}

@Composable
private fun ResizeOptionChip(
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
