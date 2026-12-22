package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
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
import com.example.photos.ResizeSizingMode
import com.example.photos.ResizedPreviewResult
import com.example.photos.ResolutionPreset
import com.example.photos.SavedResizedPhotoResult
import com.example.photos.TargetFileSizeUnit
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FazaSlider
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private const val MAX_BATCH_RESIZE_PHOTOS = 50

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoResizeScreen(
    initialPhotoUri: Uri? = null,
    initialPhotoUris: List<Uri> = emptyList(),
    onPhotoSaved: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    val seededInitialUris = remember(initialPhotoUri, initialPhotoUris) {
        buildList {
            if (initialPhotoUris.isNotEmpty()) {
                addAll(initialPhotoUris)
            } else if (initialPhotoUri != null) {
                add(initialPhotoUri)
            }
        }.distinctBy { it.toString() }.take(MAX_BATCH_RESIZE_PHOTOS)
    }

    var selectedUris by remember(seededInitialUris) { mutableStateOf(seededInitialUris) }
    var inspectedSources by remember { mutableStateOf<List<PhotoSourceInfo>>(emptyList()) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var isLoadingSource by remember { mutableStateOf(seededInitialUris.isNotEmpty()) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val safeActiveIndex = if (inspectedSources.isEmpty()) 0 else activeIndex.coerceIn(0, inspectedSources.lastIndex)
    val sourceInfo: PhotoSourceInfo? = inspectedSources.getOrNull(safeActiveIndex)
    val isBatchMode = inspectedSources.size > 1
    val totalOriginalBytes = remember(inspectedSources) { inspectedSources.sumOf { it.originalSizeBytes } }

    // Shared resize configuration (applies to all selected photos)
    var sizingMode by remember { mutableStateOf(ResizeSizingMode.ORIGINAL) }
    var activePreset by remember { mutableStateOf<ResolutionPreset?>(null) }
    var activeScalePercent by remember { mutableStateOf<Int?>(100) }
    var customWidth by remember { mutableIntStateOf(0) }
    var customHeight by remember { mutableIntStateOf(0) }
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var maintainAspectRatio by remember { mutableStateOf(true) }
    var outputFormat by remember { mutableStateOf(PhotoOutputFormat.JPG) }
    var qualityPercent by remember { mutableIntStateOf(90) }
    var previewTab by remember { mutableStateOf(ResizePreviewTab.RESIZED) }
    var hasInitializedDefaults by remember { mutableStateOf(false) }

    // Custom Target File Size (KB / MB) state
    var targetFileSizeEnabled by remember { mutableStateOf(false) }
    var targetFileSizeInput by remember { mutableStateOf("200") }
    var targetFileSizeUnit by remember { mutableStateOf(TargetFileSizeUnit.KB) }
    val parsedTargetFileSizeBytes: Long? = remember(targetFileSizeInput, targetFileSizeUnit) {
        PhotoResizeEngine.parseTargetFileSizeBytes(targetFileSizeInput, targetFileSizeUnit)
    }
    val activeTargetFileSizeBytes: Long? = if (targetFileSizeEnabled) parsedTargetFileSizeBytes else null

    // Effective target dimensions for the currently previewed photo
    val (targetWidth, targetHeight) = remember(
        sourceInfo,
        sizingMode,
        activePreset,
        activeScalePercent,
        customWidth,
        customHeight,
        maintainAspectRatio
    ) {
        val src = sourceInfo
        if (src == null) 0 to 0
        else PhotoResizeEngine.resolveTargetDimensionsForPhoto(
            source = src,
            sizingMode = sizingMode,
            preset = activePreset,
            scalePercent = activeScalePercent,
            customWidth = customWidth,
            customHeight = customHeight,
            maintainAspectRatio = maintainAspectRatio
        )
    }

    // Background rendering, saving & sharing state
    var previewResult by remember { mutableStateOf<ResizedPreviewResult?>(null) }
    var isRenderingPreview by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var savingProgressCurrent by remember { mutableIntStateOf(0) }
    var savingProgressTotal by remember { mutableIntStateOf(0) }
    var isPreparingShare by remember { mutableStateOf(false) }
    var shareProgressText by remember { mutableStateOf<String?>(null) }
    var savedSingleResult by remember { mutableStateOf<SavedResizedPhotoResult?>(null) }
    var savedBatchResults by remember { mutableStateOf<List<SavedResizedPhotoResult>>(emptyList()) }
    var savedBatchFailedCount by remember { mutableIntStateOf(0) }
    var savedSourceUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showShareSheet by remember { mutableStateOf(false) }

    // Keep track of whether the next picker result should append or replace
    var appendNextPick by remember { mutableStateOf(false) }

    val syncInputsToDimensions: (Int, Int) -> Unit = { w, h ->
        if (w >= PhotoResizeEngine.MIN_DIMENSION_PX) widthInput = w.toString()
        if (h >= PhotoResizeEngine.MIN_DIMENSION_PX) heightInput = h.toString()
    }

    val resetToOriginal: () -> Unit = {
        val src = sourceInfo
        sizingMode = ResizeSizingMode.ORIGINAL
        activePreset = null
        activeScalePercent = 100
        maintainAspectRatio = true
        qualityPercent = 90
        targetFileSizeEnabled = false
        targetFileSizeInput = "200"
        targetFileSizeUnit = TargetFileSizeUnit.KB
        if (src != null) {
            outputFormat = src.detectedFormat
            customWidth = src.originalWidth
            customHeight = src.originalHeight
            syncInputsToDimensions(src.originalWidth, src.originalHeight)
        }
    }

    val invalidateSavedBatch: () -> Unit = {
        if (savedBatchResults.isNotEmpty() || savedSingleResult != null) {
            savedSingleResult = null
            savedBatchResults = emptyList()
            savedBatchFailedCount = 0
            savedSourceUris = emptySet()
        }
    }

    val pickPhotosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_BATCH_RESIZE_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (appendNextPick && selectedUris.isNotEmpty()) {
                val merged = (selectedUris + uris).distinctBy { it.toString() }.take(MAX_BATCH_RESIZE_PHOTOS)
                val addedCount = merged.size - selectedUris.size
                selectedUris = merged
                if (addedCount <= 0) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_resize_batch_already_added),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                invalidateSavedBatch()
            } else {
                selectedUris = uris.distinctBy { it.toString() }.take(MAX_BATCH_RESIZE_PHOTOS)
                activeIndex = 0
                hasInitializedDefaults = false
                previewResult = null
                invalidateSavedBatch()
            }
        }
        appendNextPick = false
    }

    val launchGalleryPicker: (append: Boolean) -> Unit = { append ->
        appendNextPick = append
        runCatching {
            pickPhotosLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val removePhotoAt: (Int) -> Unit = { index ->
        if (index in inspectedSources.indices) {
            val uriToRemove = inspectedSources[index].uri.toString()
            val updatedUris = selectedUris.filterNot { it.toString() == uriToRemove }
            selectedUris = updatedUris
            savedSourceUris = savedSourceUris - uriToRemove
            if (activeIndex >= updatedUris.size) {
                activeIndex = (updatedUris.size - 1).coerceAtLeast(0)
            }
            if (updatedUris.isEmpty()) {
                hasInitializedDefaults = false
                previewResult = null
                invalidateSavedBatch()
            }
        }
    }

    val clearAllPhotos: () -> Unit = {
        selectedUris = emptyList()
        inspectedSources = emptyList()
        activeIndex = 0
        hasInitializedDefaults = false
        previewResult = null
        loadError = null
        invalidateSavedBatch()
    }

    // Inspect any newly added URIs off the main thread while preserving already-inspected metadata
    LaunchedEffect(selectedUris) {
        if (selectedUris.isEmpty()) {
            inspectedSources = emptyList()
            isLoadingSource = false
            loadError = null
            return@LaunchedEffect
        }
        val existingByUri = inspectedSources.associateBy { it.uri.toString() }
        val needsLoading = selectedUris.any { it.toString() !in existingByUri }
        if (needsLoading) {
            isLoadingSource = inspectedSources.isEmpty()
            loadError = null
        }
        var failedCount = 0
        val resolved = buildList {
            for (uri in selectedUris) {
                val cached = existingByUri[uri.toString()]
                if (cached != null) {
                    add(cached)
                } else {
                    val info = PhotoResizeEngine.inspectPhoto(context, uri)
                    if (info != null) add(info) else failedCount++
                }
            }
        }
        inspectedSources = resolved
        if (resolved.isEmpty()) {
            loadError = context.getString(R.string.photo_resize_error_load)
        } else {
            if (failedCount > 0) {
                Toast.makeText(
                    context,
                    context.getString(R.string.photo_resize_batch_skipped_invalid, failedCount),
                    Toast.LENGTH_SHORT
                ).show()
            }
            if (activeIndex > resolved.lastIndex) {
                activeIndex = resolved.lastIndex
            }
            if (!hasInitializedDefaults) {
                val first = resolved.first()
                customWidth = first.originalWidth
                customHeight = first.originalHeight
                syncInputsToDimensions(first.originalWidth, first.originalHeight)
                maintainAspectRatio = true
                outputFormat = first.detectedFormat
                qualityPercent = 90
                sizingMode = ResizeSizingMode.ORIGINAL
                activePreset = null
                activeScalePercent = 100
                targetFileSizeEnabled = false
                targetFileSizeInput = "200"
                targetFileSizeUnit = TargetFileSizeUnit.KB
                hasInitializedDefaults = true
            }
        }
        isLoadingSource = false
    }

    // Keep text inputs synchronized when switching active preview photo in Original / Preset / Percent / Locked Custom modes
    LaunchedEffect(safeActiveIndex, targetWidth, targetHeight) {
        if (sourceInfo != null && sizingMode != ResizeSizingMode.CUSTOM) {
            syncInputsToDimensions(targetWidth, targetHeight)
        }
    }

    // Debounced background preview + exact file size estimation for the active photo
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

    val shareSingleWithOptions: (ShareImageChoice, String) -> Unit = { choice, caption ->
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
                        val existingSaved = savedSingleResult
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

    val shareBatchWithOptions: (ShareImageChoice, String) -> Unit = { choice, caption ->
        if (inspectedSources.isNotEmpty() && !isPreparingShare) {
            scope.launch {
                isPreparingShare = true
                val chooserTitle = context.getString(R.string.photo_resize_batch_share_title, inspectedSources.size)
                val filesToShare = mutableListOf<File>()
                val mimeType: String

                if (choice == ShareImageChoice.ORIGINAL) {
                    mimeType = "image/*"
                    inspectedSources.forEachIndexed { idx, item ->
                        shareProgressText = context.getString(
                            R.string.photo_resize_batch_progress,
                            idx + 1,
                            inspectedSources.size
                        )
                        PhotoResizeEngine.stageOriginalForShare(context, item)?.let { filesToShare.add(it) }
                    }
                } else {
                    mimeType = outputFormat.mimeType
                    val reuseSaved = savedBatchResults.size == inspectedSources.size &&
                        savedBatchResults.all { it.shareFile.exists() && it.mimeType == outputFormat.mimeType }
                    if (reuseSaved) {
                        filesToShare.addAll(savedBatchResults.map { it.shareFile })
                    } else {
                        val shareDir = File(context.cacheDir, "photo_resize_share").apply { if (!exists()) mkdirs() }
                        inspectedSources.forEachIndexed { idx, item ->
                            shareProgressText = context.getString(
                                R.string.photo_resize_batch_progress,
                                idx + 1,
                                inspectedSources.size
                            )
                            val (itemW, itemH) = PhotoResizeEngine.resolveTargetDimensionsForPhoto(
                                source = item,
                                sizingMode = sizingMode,
                                preset = activePreset,
                                scalePercent = activeScalePercent,
                                customWidth = customWidth,
                                customHeight = customHeight,
                                maintainAspectRatio = maintainAspectRatio
                            )
                            val rendered = if (activeTargetFileSizeBytes != null) {
                                PhotoResizeEngine.generatePreviewForTargetSize(
                                    context = context,
                                    source = item,
                                    maxWidth = itemW,
                                    maxHeight = itemH,
                                    format = outputFormat,
                                    targetFileSizeBytes = activeTargetFileSizeBytes
                                )
                            } else {
                                PhotoResizeEngine.generatePreview(
                                    context = context,
                                    source = item,
                                    targetWidth = itemW,
                                    targetHeight = itemH,
                                    format = outputFormat,
                                    quality = qualityPercent
                                )
                            }
                            if (rendered != null && rendered.previewFile.exists()) {
                                val uniqueName = PhotoResizeEngine.buildUniqueOutputFileName(
                                    originalDisplayName = item.displayName,
                                    targetWidth = rendered.width,
                                    targetHeight = rendered.height,
                                    format = outputFormat,
                                    nowMillis = System.currentTimeMillis() + idx
                                )
                                val staged = File(shareDir, uniqueName)
                                rendered.previewFile.copyTo(staged, overwrite = true)
                                filesToShare.add(staged)
                            }
                        }
                    }
                }

                val shareOutcome = PhotoResizeEngine.shareMultipleFilesViaAndroidSharesheet(
                    context = context,
                    files = filesToShare,
                    mimeType = mimeType,
                    caption = caption,
                    chooserTitle = chooserTitle
                )
                isPreparingShare = false
                shareProgressText = null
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
                subtitle = when {
                    isBatchMode -> stringResource(R.string.photo_resize_batch_selected_count, inspectedSources.size)
                    sourceInfo != null -> sourceInfo.displayName
                    else -> stringResource(R.string.photos_resize_desc)
                },
                onBack = onClose,
                backTestTag = "photo_resize_back_button",
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        IconButton(
                            onClick = { launchGalleryPicker(sourceInfo != null) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_resize_pick_another_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(
                                    if (sourceInfo != null) R.string.photo_resize_batch_add_more
                                    else R.string.photo_resize_pick_photos
                                ),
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
                        ) { _ ->
                            Button(
                                onClick = { launchGalleryPicker(false) },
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
                                    text = stringResource(R.string.photo_resize_pick_photos),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                else -> {
                    val src = sourceInfo
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 0. Batch Queue Strip (when multiple photos are selected)
                        if (isBatchMode) {
                            PhotoBatchQueueCard(
                                sources = inspectedSources,
                                activeIndex = safeActiveIndex,
                                savedUris = savedSourceUris,
                                totalOriginalBytes = totalOriginalBytes,
                                onSelectIndex = { newIndex ->
                                    activeIndex = newIndex.coerceIn(0, inspectedSources.lastIndex)
                                    previewResult = null
                                },
                                onRemoveAt = removePhotoAt,
                                onAddMore = { launchGalleryPicker(true) },
                                onClearAll = clearAllPhotos
                            )
                        }

                        // 1. Original / Resized / Compare Preview Card (shows active photo)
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
                                invalidateSavedBatch()
                            },
                            onSizeInputChange = { updated ->
                                targetFileSizeInput = updated
                                if (!targetFileSizeEnabled && updated.isNotBlank()) {
                                    targetFileSizeEnabled = true
                                }
                                invalidateSavedBatch()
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
                                    invalidateSavedBatch()
                                }
                            },
                            onSelectPreset = { preset ->
                                targetFileSizeEnabled = true
                                targetFileSizeUnit = preset.unit
                                targetFileSizeInput = preset.valueText
                                invalidateSavedBatch()
                            }
                        )

                        // 3. Resize Controls Card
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
                                        onClick = {
                                            resetToOriginal()
                                            invalidateSavedBatch()
                                        },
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
                                                    customWidth = clampedW
                                                    customHeight = clampedH
                                                    heightInput = clampedH.toString()
                                                } else {
                                                    val baseH = if (customHeight >= PhotoResizeEngine.MIN_DIMENSION_PX) customHeight else targetHeight
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(parsed, baseH)
                                                    customWidth = clampedW
                                                    customHeight = clampedH
                                                }
                                                sizingMode = ResizeSizingMode.CUSTOM
                                                activePreset = null
                                                activeScalePercent = null
                                                invalidateSavedBatch()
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
                                            onClick = {
                                                maintainAspectRatio = !maintainAspectRatio
                                                invalidateSavedBatch()
                                            },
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
                                                    customWidth = clampedW
                                                    customHeight = clampedH
                                                    widthInput = clampedW.toString()
                                                } else {
                                                    val baseW = if (customWidth >= PhotoResizeEngine.MIN_DIMENSION_PX) customWidth else targetWidth
                                                    val (clampedW, clampedH) = PhotoResizeEngine.clampDimensionsSafely(baseW, parsed)
                                                    customWidth = clampedW
                                                    customHeight = clampedH
                                                }
                                                sizingMode = ResizeSizingMode.CUSTOM
                                                activePreset = null
                                                activeScalePercent = null
                                                invalidateSavedBatch()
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
                                                customWidth = cw
                                                customHeight = ch
                                                syncInputsToDimensions(cw, ch)
                                            }
                                            invalidateSavedBatch()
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
                                            selected = sizingMode == ResizeSizingMode.ORIGINAL,
                                            onClick = {
                                                sizingMode = ResizeSizingMode.ORIGINAL
                                                activePreset = null
                                                activeScalePercent = 100
                                                customWidth = src.originalWidth
                                                customHeight = src.originalHeight
                                                syncInputsToDimensions(src.originalWidth, src.originalHeight)
                                                invalidateSavedBatch()
                                            },
                                            testTag = "photo_resize_preset_original"
                                        )
                                        ResolutionPreset.entries.forEach { preset ->
                                            ResizeOptionChip(
                                                label = preset.label,
                                                selected = sizingMode == ResizeSizingMode.PRESET && activePreset == preset,
                                                onClick = {
                                                    val (w, h) = PhotoResizeEngine.dimensionsForPreset(
                                                        src.originalWidth,
                                                        src.originalHeight,
                                                        preset
                                                    )
                                                    sizingMode = ResizeSizingMode.PRESET
                                                    activePreset = preset
                                                    activeScalePercent = null
                                                    customWidth = w
                                                    customHeight = h
                                                    syncInputsToDimensions(w, h)
                                                    invalidateSavedBatch()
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
                                                selected = (sizingMode == ResizeSizingMode.PERCENT && activeScalePercent == percent) ||
                                                    (percent == 100 && sizingMode == ResizeSizingMode.ORIGINAL),
                                                onClick = {
                                                    val (w, h) = PhotoResizeEngine.dimensionsForPercentage(
                                                        src.originalWidth,
                                                        src.originalHeight,
                                                        percent
                                                    )
                                                    sizingMode = if (percent == 100) ResizeSizingMode.ORIGINAL else ResizeSizingMode.PERCENT
                                                    activeScalePercent = percent
                                                    activePreset = null
                                                    customWidth = w
                                                    customHeight = h
                                                    syncInputsToDimensions(w, h)
                                                    invalidateSavedBatch()
                                                },
                                                testTag = "photo_resize_percent_$percent"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Output Format & Quality Card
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
                                                onClick = {
                                                    outputFormat = fmt
                                                    invalidateSavedBatch()
                                                },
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
                                        onValueChange = {
                                            qualityPercent = it.roundToInt().coerceIn(10, 100)
                                            invalidateSavedBatch()
                                        },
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

                    // Sticky Bottom Bar: Cancel, Share, Save Image / Save All (N) + Batch Progress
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
                                    if (isBatchMode) {
                                        val results = mutableListOf<SavedResizedPhotoResult>()
                                        val savedSet = mutableSetOf<String>()
                                        var failed = 0
                                        savingProgressTotal = inspectedSources.size
                                        savingProgressCurrent = 0

                                        inspectedSources.forEachIndexed { idx, item ->
                                            savingProgressCurrent = idx + 1
                                            val (itemW, itemH) = PhotoResizeEngine.resolveTargetDimensionsForPhoto(
                                                source = item,
                                                sizingMode = sizingMode,
                                                preset = activePreset,
                                                scalePercent = activeScalePercent,
                                                customWidth = customWidth,
                                                customHeight = customHeight,
                                                maintainAspectRatio = maintainAspectRatio
                                            )
                                            val cached = if (idx == safeActiveIndex) previewResult else null
                                            val result = PhotoResizeEngine.saveResizedPhoto(
                                                context = context,
                                                source = item,
                                                targetWidth = itemW,
                                                targetHeight = itemH,
                                                format = outputFormat,
                                                quality = qualityPercent,
                                                cachedPreview = cached,
                                                targetFileSizeBytes = activeTargetFileSizeBytes,
                                                showNotification = false
                                            )
                                            result.onSuccess { saved ->
                                                results.add(saved)
                                                savedSet.add(item.uri.toString())
                                            }.onFailure {
                                                failed++
                                            }
                                        }

                                        isSaving = false
                                        savingProgressCurrent = 0
                                        savingProgressTotal = 0

                                        if (results.isNotEmpty()) {
                                            savedBatchResults = results
                                            savedBatchFailedCount = failed
                                            savedSourceUris = savedSet
                                            PhotoResizeEngine.showBatchSavedNotification(
                                                context = context,
                                                savedCount = results.size,
                                                totalSizeBytes = results.sumOf { it.fileSizeBytes }
                                            )
                                            onPhotoSaved()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.photo_resize_error_save),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } else {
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
                                            savedSingleResult = saved
                                            savedSourceUris = setOf(src.uri.toString())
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
                        }

                        val saveLabel = when {
                            isSaving && isBatchMode && savingProgressTotal > 0 ->
                                stringResource(R.string.photo_resize_batch_progress, savingProgressCurrent, savingProgressTotal)
                            isSaving -> stringResource(R.string.photo_resize_saving)
                            isBatchMode -> stringResource(R.string.photo_resize_batch_save_all, inspectedSources.size)
                            else -> stringResource(R.string.photo_resize_save)
                        }

                        val shareLabel = if (isBatchMode) {
                            stringResource(R.string.photo_resize_batch_share_short, inspectedSources.size)
                        } else {
                            stringResource(R.string.photo_resize_share)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isSaving && isBatchMode && savingProgressTotal > 0) {
                                LinearProgressIndicator(
                                    progress = { (savingProgressCurrent.toFloat() / savingProgressTotal.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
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
                                                text = shareLabel,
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
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.SaveAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = saveLabel,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                                            text = shareLabel,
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
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.SaveAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = saveLabel,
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
        if (isBatchMode) {
            PhotoBatchShareOptionsSheet(
                sources = inspectedSources,
                resizedFormat = outputFormat,
                resizedCountReady = savedBatchResults.size,
                resizedTotalBytes = savedBatchResults.sumOf { it.fileSizeBytes },
                isPreparingShare = isPreparingShare,
                shareProgressText = shareProgressText,
                onDismiss = { showShareSheet = false },
                onConfirmShare = shareBatchWithOptions
            )
        } else {
            PhotoShareOptionsSheet(
                source = currentSource,
                resizedWidth = previewResult?.width ?: targetWidth,
                resizedHeight = previewResult?.height ?: targetHeight,
                resizedFormat = outputFormat,
                resizedSizeBytes = previewResult?.estimatedSizeBytes ?: savedSingleResult?.fileSizeBytes ?: 0L,
                isPreparingShare = isPreparingShare,
                onDismiss = { showShareSheet = false },
                onConfirmShare = shareSingleWithOptions
            )
        }
    }

    val activeSingleSaved = savedSingleResult
    if (activeSingleSaved != null && !showShareSheet && !isBatchMode) {
        PhotoSavedSuccessSheet(
            savedResult = activeSingleSaved,
            onShareNow = { showShareSheet = true },
            onDone = { savedSingleResult = null }
        )
    }

    if (savedBatchResults.isNotEmpty() && !showShareSheet && isBatchMode) {
        PhotoBatchSavedSuccessSheet(
            savedResults = savedBatchResults,
            failedCount = savedBatchFailedCount,
            onShareAll = { showShareSheet = true },
            onDone = {
                savedBatchResults = emptyList()
                savedBatchFailedCount = 0
            }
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
