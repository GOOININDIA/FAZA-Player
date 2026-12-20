package com.example.ui.editor

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.editor.EditorExportQuality
import com.example.editor.EditorExportResolution
import com.example.editor.EditorExportUiState
import com.example.editor.EditorImageEngine
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoSourceInfo
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun FazaEditorExportSheet(
    sourceInfo: PhotoSourceInfo,
    defaultResizeWidth: Int = 0,
    defaultResizeHeight: Int = 0,
    hasAlphaTransparency: Boolean,
    exportState: EditorExportUiState,
    onExport: (
        format: PhotoOutputFormat,
        qualityPercent: Int,
        resolution: EditorExportResolution,
        customW: Int,
        customH: Int,
        preserveOriginal: Boolean
    ) -> Unit,
    onResetExportState: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var format by remember {
        mutableStateOf(
            if (hasAlphaTransparency) PhotoOutputFormat.PNG
            else PhotoOutputFormat.JPG
        )
    }
    var qualityPreset by remember { mutableStateOf(EditorExportQuality.HIGH) }
    var customQuality by remember { mutableIntStateOf(90) }
    var resolution by remember {
        mutableStateOf(
            if (defaultResizeWidth > 0 || defaultResizeHeight > 0) EditorExportResolution.CUSTOM
            else EditorExportResolution.ORIGINAL
        )
    }
    var customWText by remember(sourceInfo.uri, defaultResizeWidth, defaultResizeHeight) {
        mutableStateOf(
            when {
                defaultResizeWidth > 0 -> defaultResizeWidth.toString()
                defaultResizeHeight > 0 -> ""
                else -> sourceInfo.originalWidth.toString()
            }
        )
    }
    var customHText by remember(sourceInfo.uri, defaultResizeWidth, defaultResizeHeight) {
        mutableStateOf(
            when {
                defaultResizeHeight > 0 -> defaultResizeHeight.toString()
                defaultResizeWidth > 0 -> ""
                else -> sourceInfo.originalHeight.toString()
            }
        )
    }
    var preserveOriginal by remember { mutableStateOf(true) }
    var showOverwriteConfirm by remember { mutableStateOf(false) }

    if (showOverwriteConfirm) {
        AlertDialog(
            onDismissRequest = { showOverwriteConfirm = false },
            title = { Text("Overwrite Original Photo?") },
            text = {
                Text(
                    "Turning off Preserve Original will attempt to replace your original file. " +
                        "If Android restricts modifying that album directly, a safe copy will be saved in Pictures/FAZA Player/FAZA Editor."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        preserveOriginal = false
                        showOverwriteConfirm = false
                    }
                ) { Text("Allow Overwrite") }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteConfirm = false }) { Text("Keep Original Safe") }
            }
        )
    }

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color(0xFF13151C),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Export & Save",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${sourceInfo.displayName} • ${sourceInfo.originalWidth}×${sourceInfo.originalHeight}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EA3B5)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close export sheet",
                        tint = Color.White
                    )
                }
            }

            // Format
            Text("Format", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhotoOutputFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = format == fmt,
                        onClick = {
                            format = fmt
                            onResetExportState()
                        },
                        label = { Text(fmt.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Resolution
            Text("Resolution", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorExportResolution.entries.forEach { res ->
                    FilterChip(
                        selected = resolution == res,
                        onClick = {
                            resolution = res
                            onResetExportState()
                        },
                        label = { Text(res.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (resolution == EditorExportResolution.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customWText,
                        onValueChange = { customWText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Width px") },
                        placeholder = { Text("Auto") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customHText,
                        onValueChange = { customHText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Height px") },
                        placeholder = { Text("Auto") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quality
            if (format.supportsQuality) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Image Quality", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text(
                        text = "$customQuality%",
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorExportQuality.entries.forEach { qPreset ->
                        FilterChip(
                            selected = qualityPreset == qPreset && customQuality == qPreset.jpegQuality,
                            onClick = {
                                qualityPreset = qPreset
                                customQuality = qPreset.jpegQuality
                            },
                            label = { Text(qPreset.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                FazaSlider(
                    value = customQuality.toFloat(),
                    onValueChange = { customQuality = it.roundToInt().coerceIn(10, 100) },
                    valueRange = 10f..100f,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Preserve Original Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1D26),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preserve Original Photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (preserveOriginal) {
                                "Saves new copy to Pictures/FAZA Player/FAZA Editor"
                            } else {
                                "Replaces original if permitted by Android storage"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9EA3B5)
                        )
                    }
                    Switch(
                        checked = preserveOriginal,
                        onCheckedChange = { keep ->
                            if (keep) {
                                preserveOriginal = true
                            } else {
                                showOverwriteConfirm = true
                            }
                        }
                    )
                }
            }

            // Progress / Success / Error feedback
            when (exportState) {
                is EditorExportUiState.Exporting -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A1F2E),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${exportState.stepLabel} ${(exportState.progress * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            LinearProgressIndicator(
                                progress = { exportState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                is EditorExportUiState.Success -> {
                    val res = exportState.result
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF132A23),
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Saved",
                                    tint = Color(0xFF22C55E)
                                )
                                Text(
                                    text = "Saved to ${res.folderPath}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                            Text(
                                text = "${res.displayName} • ${res.width}×${res.height} • ${formatFileSize(res.fileSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color(0xFFD1FAE5)
                            )
                            OutlinedButton(
                                onClick = {
                                    EditorImageEngine.shareExportedFile(
                                        context = context,
                                        file = res.shareFile,
                                        mimeType = res.mimeType,
                                        chooserTitle = "Share ${res.displayName}"
                                    ).onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Share failed", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("faza_editor_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Share Edited Photo")
                            }
                        }
                    }
                }
                is EditorExportUiState.Error -> {
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFCA5A5)
                    )
                }
                EditorExportUiState.Idle -> Unit
            }

            Button(
                onClick = {
                    onExport(
                        format,
                        customQuality,
                        resolution,
                        customWText.toIntOrNull() ?: 0,
                        customHText.toIntOrNull() ?: 0,
                        preserveOriginal
                    )
                },
                enabled = exportState !is EditorExportUiState.Exporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("faza_editor_confirm_export_button")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (exportState is EditorExportUiState.Success) "Export Again" else "Save Edited Photo",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
