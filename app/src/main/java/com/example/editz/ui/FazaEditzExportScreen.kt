package com.example.editz.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editz.billing.ProFeatures
import com.example.editz.model.EditzProject
import com.example.editz.model.ExportFormat
import com.example.editz.model.ExportResolution
import com.example.editz.viewmodel.EditzExportViewModel
import com.example.ui.components.FazaSlider
import com.example.ui.components.FreshSubScreenHeader

@Composable
fun FazaEditzExportScreen(
    project: EditzProject,
    viewModel: EditzExportViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isProUnlocked by viewModel.isProUnlocked.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    LaunchedEffect(project.id, project.updatedAtMs) {
        viewModel.prepareProject(project)
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        FreshSubScreenHeader(
            title = "Export & Share",
            subtitle = "Save to gallery or share your FAZA Editz creation",
            onBack = onBack,
            backTestTag = "editz_export_back"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Preview Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = state.previewBitmap
                    if (state.isPreparing || bmp == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = cs.primary)
                        }
                    } else {
                        val img = remember(bmp) { bmp.asImageBitmap() }
                        val ratio = (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                            .coerceIn(0.4f, 2.5f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                bitmap = img,
                                contentDescription = "Export preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = "Preview: ${state.outputWidth} × ${state.outputHeight} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Format Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Format",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportFormat.entries.forEach { format ->
                            FilterChip(
                                selected = state.config.format == format,
                                onClick = { viewModel.updateFormat(format) },
                                label = { Text(format.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("editz_export_format_${format.name.lowercase()}")
                            )
                        }
                    }

                    if (state.config.format == ExportFormat.JPG) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("JPEG Quality", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Text("${state.config.quality}%", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        }
                        FazaSlider(
                            value = state.config.quality.toFloat(),
                            onValueChange = { viewModel.updateQuality(it.toInt()) },
                            valueRange = 10f..100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editz_export_quality_slider")
                        )
                    } else {
                        Text(
                            text = "PNG exports with lossless compression and full transparency support.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            // Resolution Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Resolution",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportResolution.entries.forEach { res ->
                            val locked = res.isProOnly && ProFeatures.ENABLE_PRO_GATING && !isProUnlocked
                            FilterChip(
                                selected = state.config.resolution == res,
                                onClick = { if (!locked) viewModel.updateResolution(res) },
                                enabled = !locked,
                                label = { Text(res.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("editz_export_res_${res.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            state.savedGalleryResult?.let { saved ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved to Gallery",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = saved.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Bottom Export & Share Actions
        Surface(
            color = cs.surfaceContainer,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        viewModel.createShareUri { shareUri, mime ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = mime
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share FAZA Editz Image"))
                        }
                    },
                    enabled = !state.isExporting && !state.isPreparing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editz_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }

                Button(
                    onClick = viewModel::saveToGallery,
                    enabled = !state.isExporting && !state.isPreparing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editz_save_gallery_button")
                ) {
                    if (state.isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Gallery")
                    }
                }
            }
        }
    }
}
