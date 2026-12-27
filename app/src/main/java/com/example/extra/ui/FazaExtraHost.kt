package com.example.extra.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.extra.model.ExtraActiveScreen
import com.example.extra.viewmodel.FazaExtraViewModel

@Composable
fun FazaExtraHost(
    viewModel: FazaExtraViewModel,
    onBackToWork: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    BackHandler {
        when {
            state.isBusy -> viewModel.cancelActiveTask()
            state.screen != ExtraActiveScreen.Dashboard -> viewModel.backToDashboard()
            else -> onBackToWork()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "faza_extra_screen_transition"
            ) { screen ->
                when (screen) {
                    ExtraActiveScreen.Dashboard -> FazaExtraDashboardScreen(
                        state = state,
                        recentDocuments = viewModel.filteredRecentDocuments(state),
                        onBackToWork = onBackToWork,
                        onOpenTool = viewModel::openTool,
                        onCreateNewExcel = viewModel::createNewWorkbook,
                        onOpenExcelUri = viewModel::openExcelUri,
                        onCreateNewWord = viewModel::createNewWordDoc,
                        onOpenWordUri = viewModel::openWordUri,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onSortOptionChange = viewModel::setSortOption,
                        onOpenRecent = viewModel::openRecentDocument,
                        onRenameRecent = viewModel::renameRecentDocument,
                        onShareRecent = viewModel::shareRecentDocument,
                        onDownloadRecent = viewModel::downloadRecentDocument,
                        onDeleteRecent = viewModel::deleteRecentDocument
                    )

                    is ExtraActiveScreen.Converter -> FazaExtraConvertersScreen(
                        tool = screen.tool,
                        state = state,
                        viewModel = viewModel,
                        onBack = viewModel::backToDashboard
                    )

                    ExtraActiveScreen.ExcelEditor -> FazaExtraExcelEditorScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = viewModel::backToDashboard
                    )

                    ExtraActiveScreen.WordEditor -> FazaExtraWordEditorScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = viewModel::backToDashboard
                    )
                }
            }

            // Busy progress overlay
            if (state.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        tonalElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Processing Offline",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.progressLabel.ifBlank { "Working on your document…" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { state.progress.coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${(state.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = viewModel::cancelActiveTask,
                                    modifier = Modifier.testTag("extra_cancel_job_button")
                                ) {
                                    Text("Cancel")
                                }
                            }
                            Spacer(modifier = Modifier.height(0.dp))
                        }
                    }
                }
            }
        }
    }
}
