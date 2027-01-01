package com.example.ai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiProvider
import com.example.ai.model.FazaAiSession
import com.example.ai.model.FazaAiUiState
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
fun FazaAiWorkSectionCard(
    uiState: FazaAiUiState,
    onSaveApiConfig: (FazaAiProvider, String, String, String) -> Result<FazaAiConnectionInfo>,
    onClearApiKey: () -> Unit,
    onSelectMode: (FazaAiCapabilityMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onNewChat: () -> Unit,
    onClearConversation: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onExpandFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    var showProviderSheet by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }

    val cardBorder = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF22D3EE).copy(alpha = if (isDark) 0.58f else 0.45f),
                Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.58f else 0.42f),
                Color(0xFFF472B6).copy(alpha = if (isDark) 0.50f else 0.36f),
                Color(0xFFFCD34D).copy(alpha = if (isDark) 0.45f else 0.32f)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("work_faza_ai_section"),
        shape = RoundedCornerShape(26.dp),
        color = if (isDark) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        border = BorderStroke(1.3.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FazaAiBrandHeader(
                isThinking = uiState.isGenerating,
                statusBadgeLabel = uiState.connectionInfo.activeBadgeLabel,
                isReady = uiState.connectionInfo.isReady,
                emblemSize = 72.dp,
                onBadgeClick = { showProviderSheet = true },
                onEmblemClick = {
                    if (uiState.connectionInfo.isReady) onExpandFullScreen() else showProviderSheet = true
                }
            )

            if (!uiState.connectionInfo.isReady) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faza_ai_setup_gate_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add any AI API Key first (ChatGPT, Gemini, Claude, or Custom API) to unlock FAZA Ai.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OutfitFontFamily),
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showProviderSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = cs.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("faza_ai_open_setup_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add AI API Key",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onPrimary,
                                        modifier = Modifier.padding(start = 8.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            FazaAiMiniActionPill(
                                icon = Icons.Rounded.OpenInFull,
                                label = "Studio",
                                onClick = onExpandFullScreen,
                                testTag = "work_faza_ai_expand"
                            )
                        }
                    }
                }
            } else {
                // Quick Chat Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FazaAiMiniActionPill(
                        icon = Icons.Rounded.AddComment,
                        label = "New Chat",
                        onClick = onNewChat,
                        testTag = "work_faza_ai_new_chat"
                    )
                    FazaAiMiniActionPill(
                        icon = Icons.Rounded.History,
                        label = "History (${uiState.sessions.size})",
                        onClick = { showHistorySheet = true },
                        testTag = "work_faza_ai_history"
                    )
                    FazaAiMiniActionPill(
                        icon = Icons.Rounded.Key,
                        label = "API Key",
                        onClick = { showProviderSheet = true },
                        testTag = "work_faza_ai_api_key"
                    )
                    if (uiState.messages.isNotEmpty()) {
                        FazaAiMiniActionPill(
                            icon = Icons.Rounded.DeleteSweep,
                            label = "Clear",
                            onClick = onClearConversation,
                            testTag = "work_faza_ai_clear"
                        )
                    }
                    FazaAiMiniActionPill(
                        icon = Icons.Rounded.OpenInFull,
                        label = "Full View",
                        onClick = onExpandFullScreen,
                        testTag = "work_faza_ai_expand"
                    )
                }

                FazaAiCapabilityChipsRow(
                    selectedMode = uiState.selectedMode,
                    onSelectMode = onSelectMode
                )

                if (uiState.messages.isEmpty()) {
                    FazaAiStarterPromptsColumn(
                        mode = uiState.selectedMode,
                        onPickPrompt = { prompt ->
                            draftPrompt = ""
                            onSendMessage(prompt)
                        }
                    )
                } else {
                    val previewMessages = remember(uiState.messages) {
                        uiState.messages.takeLast(6)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.messages.size > previewMessages.size) {
                            Surface(
                                onClick = onExpandFullScreen,
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "View all ${uiState.messages.size} messages in Full Studio",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary
                                    )
                                }
                            }
                        }
                        previewMessages.forEach { msg ->
                            FazaAiMessageBubble(
                                message = msg,
                                statusNote = uiState.statusNote
                            )
                        }
                    }
                }

                FazaAiErrorBanner(
                    errorMessage = uiState.errorMessage,
                    canRetry = !uiState.lastFailedPrompt.isNullOrBlank(),
                    onRetry = onRetry,
                    onDismiss = onDismissError
                )

                FazaAiComposerBar(
                    inputText = draftPrompt,
                    onInputChange = { draftPrompt = it },
                    isGenerating = uiState.isGenerating,
                    enabled = true,
                    placeholder = "Ask FAZA Ai (${uiState.selectedMode.label})…",
                    onSend = {
                        val toSend = draftPrompt.trim()
                        if (toSend.isNotEmpty()) {
                            draftPrompt = ""
                            onSendMessage(toSend)
                        }
                    },
                    onStop = onStopGeneration
                )
            }
        }
    }

    if (showProviderSheet) {
        FazaAiProviderConfigSheet(
            connectionInfo = uiState.connectionInfo,
            onSaveConfig = onSaveApiConfig,
            onClearKey = onClearApiKey,
            onDismiss = { showProviderSheet = false }
        )
    }

    if (showHistorySheet) {
        FazaAiHistorySheet(
            sessions = uiState.sessions,
            activeSessionId = uiState.activeSessionId,
            onSelectSession = {
                onSelectSession(it)
                showHistorySheet = false
            },
            onDeleteSession = onDeleteSession,
            onNewChat = {
                onNewChat()
                showHistorySheet = false
            },
            onDismiss = { showHistorySheet = false }
        )
    }
}

@Composable
fun FazaAiScreen(
    uiState: FazaAiUiState,
    onSaveApiConfig: (FazaAiProvider, String, String, String) -> Result<FazaAiConnectionInfo>,
    onClearApiKey: () -> Unit,
    onSelectMode: (FazaAiCapabilityMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onNewChat: () -> Unit,
    onClearConversation: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val cs = MaterialTheme.colorScheme
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    var showProviderSheet by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.content?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
            .testTag("faza_ai_fullscreen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
        ) {
            // Top Studio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Work",
                        tint = cs.onBackground
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    FazaAiBrandHeader(
                        isThinking = uiState.isGenerating,
                        statusBadgeLabel = uiState.connectionInfo.activeBadgeLabel,
                        isReady = uiState.connectionInfo.isReady,
                        emblemSize = 54.dp,
                        onBadgeClick = { showProviderSheet = true },
                        onEmblemClick = { showProviderSheet = true }
                    )
                }
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Conversation history",
                        tint = cs.onBackground
                    )
                }
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = "New chat",
                        tint = cs.onBackground
                    )
                }
                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearConversation,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = cs.onBackground
                        )
                    }
                }
            }

            if (uiState.connectionInfo.isReady) {
                FazaAiCapabilityChipsRow(
                    selectedMode = uiState.selectedMode,
                    onSelectMode = onSelectMode,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

            if (!uiState.connectionInfo.isReady) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    item {
                        FazaAiApiKeySetupCard(
                            connectionInfo = uiState.connectionInfo,
                            onSaveConfig = onSaveApiConfig
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.messages.isEmpty()) {
                        item {
                            FazaAiStarterPromptsColumn(
                                mode = uiState.selectedMode,
                                onPickPrompt = { prompt ->
                                    draftPrompt = ""
                                    onSendMessage(prompt)
                                }
                            )
                        }
                    } else {
                        items(uiState.messages, key = { it.id }) { msg ->
                            FazaAiMessageBubble(
                                message = msg,
                                statusNote = uiState.statusNote
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FazaAiErrorBanner(
                        errorMessage = uiState.errorMessage,
                        canRetry = !uiState.lastFailedPrompt.isNullOrBlank(),
                        onRetry = onRetry,
                        onDismiss = onDismissError
                    )
                    FazaAiComposerBar(
                        inputText = draftPrompt,
                        onInputChange = { draftPrompt = it },
                        isGenerating = uiState.isGenerating,
                        enabled = true,
                        placeholder = "Ask FAZA Ai (${uiState.selectedMode.label})…",
                        onSend = {
                            val toSend = draftPrompt.trim()
                            if (toSend.isNotEmpty()) {
                                draftPrompt = ""
                                onSendMessage(toSend)
                            }
                        },
                        onStop = onStopGeneration
                    )
                }
            }
        }
    }

    if (showProviderSheet) {
        FazaAiProviderConfigSheet(
            connectionInfo = uiState.connectionInfo,
            onSaveConfig = onSaveApiConfig,
            onClearKey = onClearApiKey,
            onDismiss = { showProviderSheet = false }
        )
    }

    if (showHistorySheet) {
        FazaAiHistorySheet(
            sessions = uiState.sessions,
            activeSessionId = uiState.activeSessionId,
            onSelectSession = {
                onSelectSession(it)
                showHistorySheet = false
            },
            onDeleteSession = onDeleteSession,
            onNewChat = {
                onNewChat()
                showHistorySheet = false
            },
            onDismiss = { showHistorySheet = false }
        )
    }
}

@Composable
private fun FazaAiMiniActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = cs.onSurface,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FazaAiHistorySheet(
    sessions: List<FazaAiSession>,
    activeSessionId: String,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNewChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FAZA Ai Conversations",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = cs.onSurface
                )
                FazaAiMiniActionPill(
                    icon = Icons.Rounded.AddComment,
                    label = "New Chat",
                    onClick = onNewChat,
                    testTag = "faza_ai_history_new_chat"
                )
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isActive = session.id == activeSessionId
                    Surface(
                        onClick = { onSelectSession(session.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) cs.primary.copy(alpha = 0.7f) else cs.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = session.previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete conversation",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
