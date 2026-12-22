package com.example.editz.ui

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editz.model.EditzLayer
import com.example.editz.model.EditzProject
import com.example.editz.model.EditzProjectSummary
import com.example.editz.model.EditzToolTab
import com.example.editz.viewmodel.EditzEditorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FazaEditzEditorScreen(
    viewModel: EditzEditorViewModel,
    onOpenExport: (EditzProject) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.flushAutoSave()
        onBack()
    }

    val basePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importBasePhoto(uri)
        }
    }

    val layerImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addImageLayer(uri)
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(
                color = cs.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val compactHeader = maxWidth < 460.dp

                    val titleBlock: @Composable (Modifier) -> Unit = { mod ->
                        Column(modifier = mod) {
                            Text(
                                text = "FAZA Editz",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (state.project.hasMedia) {
                                    "Auto-saved • ${state.project.layers.size} layer(s)"
                                } else {
                                    "Photo Studio"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    val exportButton: @Composable () -> Unit = {
                        FilledTonalButton(
                            onClick = {
                                viewModel.flushAutoSave()
                                onOpenExport(state.project)
                            },
                            enabled = state.project.hasMedia,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("editz_export_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val secondaryActions: @Composable () -> Unit = {
                        IconButton(
                            onClick = { viewModel.setShowProjectsSheet(true) },
                            modifier = Modifier.testTag("editz_projects_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Saved Projects")
                        }

                        IconButton(
                            onClick = {
                                basePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("editz_import_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Import Photo")
                        }

                        IconButton(
                            onClick = viewModel::undo,
                            enabled = state.canUndo,
                            modifier = Modifier.testTag("editz_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                        }

                        IconButton(
                            onClick = viewModel::redo,
                            enabled = state.canRedo,
                            modifier = Modifier.testTag("editz_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                        }
                    }

                    if (compactHeader) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        viewModel.flushAutoSave()
                                        onBack()
                                    },
                                    modifier = Modifier.testTag("editz_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Work"
                                    )
                                }
                                titleBlock(Modifier.weight(1f))
                                exportButton()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                secondaryActions()
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.flushAutoSave()
                                    onBack()
                                },
                                modifier = Modifier.testTag("editz_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Work"
                                )
                            }
                            titleBlock(Modifier.weight(1f))
                            secondaryActions()
                            exportButton()
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (state.project.hasMedia) {
                Surface(
                    color = cs.surfaceContainer,
                    tonalElevation = 3.dp,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Active Tool Panel
                        when (state.activeTool) {
                            EditzToolTab.LAYERS -> LayersToolPanel(
                                layers = state.project.layers,
                                selectedLayerId = state.selectedLayerId,
                                onSelectLayer = viewModel::selectLayer,
                                onAddImageLayer = {
                                    layerImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onToggleVisible = viewModel::toggleLayerVisibility,
                                onToggleLock = viewModel::toggleLayerLock,
                                onMoveUp = viewModel::moveLayerUp,
                                onMoveDown = viewModel::moveLayerDown,
                                onDelete = viewModel::deleteLayer,
                                onSetOpacity = viewModel::setLayerOpacity,
                                onSetBlendMode = viewModel::setLayerBlendMode
                            )

                            EditzToolTab.ADJUST -> AdjustmentsToolPanel(
                                adjustments = state.project.adjustments,
                                onUpdateAdjustments = viewModel::updateAdjustments,
                                onReset = viewModel::resetAdjustments
                            )

                            EditzToolTab.FILTERS -> FiltersToolPanel(
                                filterStack = state.project.filterStack,
                                thumbnails = state.filterThumbnails,
                                onToggleFilter = viewModel::toggleFilterInStack,
                                onSetFilterIntensity = viewModel::setFilterIntensity,
                                onRemoveFilter = viewModel::removeFilter,
                                onMoveFilterUp = viewModel::moveFilterUp,
                                onClearFilters = viewModel::clearFilters
                            )

                            EditzToolTab.CROP -> CropToolPanel(
                                crop = state.project.cropTransform,
                                onSelectAspectRatio = viewModel::setCropAspectRatio,
                                onRotate90 = viewModel::rotate90,
                                onFlipH = viewModel::toggleFlipHorizontal,
                                onFlipV = viewModel::toggleFlipVertical,
                                onReset = viewModel::resetCropTransform
                            )

                            EditzToolTab.TEXT -> TextToolPanel(
                                selectedTextLayer = state.selectedLayer as? EditzLayer.TextLayer,
                                onAddTextLayer = { viewModel.addTextLayer() },
                                onUpdateTextLayer = viewModel::updateTextLayer
                            )

                            EditzToolTab.STICKERS -> StickersAndShapesToolPanel(
                                selectedShapeLayer = state.selectedLayer as? EditzLayer.ShapeLayer,
                                selectedStickerLayer = state.selectedLayer as? EditzLayer.StickerLayer,
                                onAddSticker = viewModel::addStickerLayer,
                                onUpdateStickerTint = viewModel::updateStickerTint,
                                onAddShape = viewModel::addShapeLayer,
                                onUpdateShape = viewModel::updateShapeLayer
                            )
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                        // Bottom Tool Switcher Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditzToolTab.entries.forEach { tab ->
                                val isSelected = state.activeTool == tab
                                val icon = when (tab) {
                                    EditzToolTab.LAYERS -> Icons.Rounded.Layers
                                    EditzToolTab.ADJUST -> Icons.Rounded.Tune
                                    EditzToolTab.FILTERS -> Icons.Rounded.AutoFixHigh
                                    EditzToolTab.CROP -> Icons.Rounded.Crop
                                    EditzToolTab.TEXT -> Icons.Rounded.TextFields
                                    EditzToolTab.STICKERS -> Icons.Rounded.EmojiEmotions
                                }
                                Surface(
                                    onClick = { viewModel.selectTool(tab) },
                                    shape = CircleShape,
                                    color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (isSelected) BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)) else null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("editz_tool_${tab.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(cs.background)
        ) {
            EditzCanvasStage(
                project = state.project,
                previewBitmap = state.previewBitmap,
                cropSourceBitmap = state.cropSourceBitmap,
                activeTool = state.activeTool,
                selectedLayer = state.selectedLayer,
                isRenderingPreview = state.isRenderingPreview,
                onPickPhoto = {
                    basePhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onCreateBlankCanvas = viewModel::createBlankProject,
                onTransformSelectedLayer = viewModel::transformSelectedLayer,
                onUpdateCropRect = viewModel::updateCropRect,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (state.showProjectsSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setShowProjectsSheet(false) },
            containerColor = cs.surfaceContainerLow
        ) {
            ProjectsSheetContent(
                projects = savedProjects,
                currentProjectId = state.project.id,
                onNewPhoto = {
                    viewModel.setShowProjectsSheet(false)
                    basePhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onNewBlank = viewModel::createBlankProject,
                onOpenProject = viewModel::openSavedProject,
                onDeleteProject = viewModel::deleteSavedProject
            )
        }
    }
}

@Composable
private fun ProjectsSheetContent(
    projects: List<EditzProjectSummary>,
    currentProjectId: String,
    onNewPhoto: () -> Unit,
    onNewBlank: () -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Auto-Saved Projects",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onNewBlank) { Text("Blank") }
                Button(onClick = onNewPhoto) { Text("Pick Photo") }
            }
        }

        if (projects.isEmpty()) {
            Text(
                text = "No saved projects yet. Pick a photo to start editing.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(projects, key = { it.id }) { item ->
                    val isCurrent = item.id == currentProjectId
                    Surface(
                        onClick = { onOpenProject(item.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerHigh,
                        border = if (isCurrent) BorderStroke(1.5.dp, cs.primary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCurrent) "${item.title} (Active)" else item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "${item.layerCount} layer(s) • ${formatter.format(Date(item.updatedAtMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteProject(item.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete project",
                                    tint = cs.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
