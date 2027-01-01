package com.example.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.data.FazaAiApiClient
import com.example.ai.data.FazaAiApiException
import com.example.ai.data.FazaAiCredentialStore
import com.example.ai.data.FazaAiDao
import com.example.ai.data.FazaAiMessageEntity
import com.example.ai.data.FazaAiMissingKeyException
import com.example.ai.data.FazaAiSessionEntity
import com.example.ai.data.FazaAiStreamEvent
import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiMessage
import com.example.ai.model.FazaAiProvider
import com.example.ai.model.FazaAiRole
import com.example.ai.model.FazaAiSession
import com.example.ai.model.FazaAiUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FazaAiViewModel @Inject constructor(
    private val dao: FazaAiDao,
    private val credentialStore: FazaAiCredentialStore,
    private val apiClient: FazaAiApiClient
) : ViewModel() {

    private val activeSessionIdFlow = MutableStateFlow("")
    private val selectedModeFlow = MutableStateFlow(FazaAiCapabilityMode.GENERAL)
    private val connectionInfoFlow = MutableStateFlow(credentialStore.getConnectionInfo())
    private val streamingMessageFlow = MutableStateFlow<FazaAiMessage?>(null)
    private val generationStateFlow = MutableStateFlow(GenerationUiFlags())

    private val _uiState = MutableStateFlow(
        FazaAiUiState(connectionInfo = connectionInfoFlow.value)
    )
    val uiState: StateFlow<FazaAiUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null

    private data class GenerationUiFlags(
        val isGenerating: Boolean = false,
        val statusNote: String? = null,
        val errorMessage: String? = null,
        val lastFailedPrompt: String? = null
    )

    init {
        viewModelScope.launch {
            val latest = dao.getLatestSession()
            if (latest != null) {
                activeSessionIdFlow.value = latest.id
                selectedModeFlow.value = FazaAiCapabilityMode.fromId(latest.modeId)
            } else {
                createAndSelectSession(FazaAiCapabilityMode.GENERAL)
            }
        }

        val activeMessagesFlow = activeSessionIdFlow.flatMapLatest { sessionId ->
            if (sessionId.isBlank()) flowOf(emptyList()) else dao.observeMessages(sessionId)
        }

        viewModelScope.launch {
            val metaFlow = combine(
                selectedModeFlow,
                connectionInfoFlow,
                streamingMessageFlow,
                generationStateFlow
            ) { mode, connInfo, streamingMsg, flags ->
                MetaSnapshot(mode, connInfo, streamingMsg, flags)
            }

            combine(
                dao.observeSessions(),
                activeSessionIdFlow,
                activeMessagesFlow,
                metaFlow
            ) { sessionEntities, activeId, dbMessages, meta ->
                val mappedDb = dbMessages.map { it.toDomain() }
                val mergedMessages = if (meta.streamingMsg != null && meta.streamingMsg.sessionId == activeId) {
                    mappedDb.filterNot { it.id == meta.streamingMsg.id } + meta.streamingMsg
                } else {
                    mappedDb
                }
                FazaAiUiState(
                    activeSessionId = activeId,
                    sessions = sessionEntities.map { it.toDomain() },
                    messages = mergedMessages,
                    selectedMode = meta.mode,
                    connectionInfo = meta.connectionInfo,
                    isGenerating = meta.flags.isGenerating,
                    statusNote = meta.flags.statusNote,
                    errorMessage = meta.flags.errorMessage,
                    lastFailedPrompt = meta.flags.lastFailedPrompt
                )
            }.collect { nextState ->
                _uiState.value = nextState
            }
        }
    }

    private data class MetaSnapshot(
        val mode: FazaAiCapabilityMode,
        val connectionInfo: FazaAiConnectionInfo,
        val streamingMsg: FazaAiMessage?,
        val flags: GenerationUiFlags
    )

    fun saveApiConfiguration(
        provider: FazaAiProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ): Result<FazaAiConnectionInfo> {
        val cleanedKey = apiKey.trim()
        val effectiveKey = if (cleanedKey.isNotEmpty()) {
            cleanedKey
        } else {
            // Allow updating provider/model while keeping existing saved key if user didn't retype it
            val existing = credentialStore.readCredentials()
            if (existing != null && existing.provider == provider) existing.apiKey else ""
        }
        val effectiveUrl = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
        val effectiveModel = modelId.trim().ifBlank { provider.defaultModelId }

        if (effectiveKey.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your ${provider.displayName} API key."))
        }
        if (!effectiveUrl.startsWith("https://", ignoreCase = true) && !effectiveUrl.startsWith("http://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Enter a valid API base URL starting with https://."))
        }
        if (effectiveModel.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a model ID."))
        }

        val updated = credentialStore.saveCredentials(
            provider = provider,
            apiKey = effectiveKey,
            baseUrl = effectiveUrl,
            modelId = effectiveModel
        )
        connectionInfoFlow.value = updated
        generationStateFlow.update { it.copy(errorMessage = null) }
        return Result.success(updated)
    }

    fun clearApiKey() {
        stopGeneration()
        connectionInfoFlow.value = credentialStore.clearApiKey()
        generationStateFlow.value = GenerationUiFlags()
    }

    fun selectMode(mode: FazaAiCapabilityMode) {
        selectedModeFlow.value = mode
        val currentId = activeSessionIdFlow.value
        if (currentId.isNotBlank()) {
            viewModelScope.launch {
                val existing = _uiState.value.sessions.firstOrNull { it.id == currentId }
                if (existing != null) {
                    dao.upsertSession(
                        FazaAiSessionEntity(
                            id = existing.id,
                            title = existing.title,
                            modeId = mode.id,
                            updatedAtMs = existing.updatedAtMs,
                            previewText = existing.previewText
                        )
                    )
                }
            }
        }
    }

    fun selectSession(sessionId: String) {
        if (sessionId.isBlank() || sessionId == activeSessionIdFlow.value) return
        stopGeneration()
        activeSessionIdFlow.value = sessionId
        val target = _uiState.value.sessions.firstOrNull { it.id == sessionId }
        if (target != null) {
            selectedModeFlow.value = FazaAiCapabilityMode.fromId(target.modeId)
        }
        generationStateFlow.value = GenerationUiFlags()
    }

    fun startNewChat() {
        stopGeneration()
        viewModelScope.launch {
            createAndSelectSession(selectedModeFlow.value)
        }
    }

    fun clearConversation() {
        stopGeneration()
        val sessionId = activeSessionIdFlow.value
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            dao.clearSessionMessages(sessionId)
            val currentMode = selectedModeFlow.value
            dao.upsertSession(
                FazaAiSessionEntity(
                    id = sessionId,
                    title = "New Conversation",
                    modeId = currentMode.id,
                    updatedAtMs = System.currentTimeMillis(),
                    previewText = "Your Intelligence. Your Creative Universe."
                )
            )
            generationStateFlow.value = GenerationUiFlags()
        }
    }

    fun deleteSession(sessionId: String) {
        if (sessionId == activeSessionIdFlow.value) {
            stopGeneration()
        }
        viewModelScope.launch {
            dao.deleteSession(sessionId)
            if (activeSessionIdFlow.value == sessionId) {
                val latest = dao.getLatestSession()
                if (latest != null) {
                    activeSessionIdFlow.value = latest.id
                    selectedModeFlow.value = FazaAiCapabilityMode.fromId(latest.modeId)
                } else {
                    createAndSelectSession(selectedModeFlow.value)
                }
            }
        }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || generationStateFlow.value.isGenerating) return

        val credentials = credentialStore.readCredentials()
        if (credentials == null || !credentials.isValid) {
            generationStateFlow.update {
                it.copy(errorMessage = "Please add an AI API key first (ChatGPT, Gemini, Claude, or Custom API).")
            }
            return
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val sessionId = ensureActiveSession()
            val mode = selectedModeFlow.value
            val now = System.currentTimeMillis()

            val userMsg = FazaAiMessageEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = FazaAiRole.USER.apiValue,
                content = prompt,
                createdAtMs = now
            )
            val priorHistory = _uiState.value.messages.filter { it.sessionId == sessionId }
            val sessionTitle = if (priorHistory.none { it.role == FazaAiRole.USER }) {
                prompt.take(44).let { if (prompt.length > 44) "$it…" else it }
            } else {
                _uiState.value.sessions.firstOrNull { it.id == sessionId }?.title ?: "FAZA Ai Chat"
            }

            dao.upsertSession(
                FazaAiSessionEntity(
                    id = sessionId,
                    title = sessionTitle,
                    modeId = mode.id,
                    updatedAtMs = now,
                    previewText = prompt.take(80)
                )
            )
            dao.upsertMessage(userMsg)

            streamAssistantResponse(
                credentials = credentials,
                sessionId = sessionId,
                sessionTitle = sessionTitle,
                mode = mode,
                assistantId = UUID.randomUUID().toString(),
                assistantCreatedAt = now + 1L,
                requestHistory = priorHistory + userMsg.toDomain(),
                retryPrompt = prompt
            )
        }
    }

    fun retryLastPrompt() {
        val failedPrompt = generationStateFlow.value.lastFailedPrompt ?: return
        if (generationStateFlow.value.isGenerating) return

        val credentials = credentialStore.readCredentials()
        if (credentials == null || !credentials.isValid) {
            generationStateFlow.update {
                it.copy(errorMessage = "Please add an AI API key first.")
            }
            return
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val sessionId = ensureActiveSession()
            val mode = selectedModeFlow.value
            val existingMessages = _uiState.value.messages.filter { it.sessionId == sessionId && !it.isError }
            val historyWithUser = if (existingMessages.lastOrNull()?.role == FazaAiRole.USER &&
                existingMessages.lastOrNull()?.content == failedPrompt
            ) {
                existingMessages
            } else {
                val now = System.currentTimeMillis()
                val userMsg = FazaAiMessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    role = FazaAiRole.USER.apiValue,
                    content = failedPrompt,
                    createdAtMs = now
                )
                dao.upsertMessage(userMsg)
                existingMessages + userMsg.toDomain()
            }

            val title = _uiState.value.sessions.firstOrNull { it.id == sessionId }?.title ?: failedPrompt.take(44)
            streamAssistantResponse(
                credentials = credentials,
                sessionId = sessionId,
                sessionTitle = title,
                mode = mode,
                assistantId = UUID.randomUUID().toString(),
                assistantCreatedAt = System.currentTimeMillis(),
                requestHistory = historyWithUser,
                retryPrompt = failedPrompt
            )
        }
    }

    fun stopGeneration() {
        val job = activeGenerationJob ?: return
        val currentStream = streamingMessageFlow.value
        job.cancel()
        activeGenerationJob = null
        streamingMessageFlow.value = null
        generationStateFlow.update {
            it.copy(isGenerating = false, statusNote = null)
        }
        if (currentStream != null && currentStream.content.isNotBlank()) {
            viewModelScope.launch {
                dao.upsertMessage(
                    FazaAiMessageEntity(
                        id = currentStream.id,
                        sessionId = currentStream.sessionId,
                        role = FazaAiRole.ASSISTANT.apiValue,
                        content = currentStream.content,
                        createdAtMs = currentStream.createdAtMs,
                        stoppedByUser = true
                    )
                )
            }
        }
    }

    fun dismissError() {
        generationStateFlow.update { it.copy(errorMessage = null) }
    }

    private suspend fun streamAssistantResponse(
        credentials: com.example.ai.model.FazaAiCredentials,
        sessionId: String,
        sessionTitle: String,
        mode: FazaAiCapabilityMode,
        assistantId: String,
        assistantCreatedAt: Long,
        requestHistory: List<FazaAiMessage>,
        retryPrompt: String
    ) {
        generationStateFlow.value = GenerationUiFlags(
            isGenerating = true,
            statusNote = "Connecting to ${credentials.provider.displayName}…",
            errorMessage = null,
            lastFailedPrompt = null
        )

        val accumulated = StringBuilder()
        streamingMessageFlow.value = FazaAiMessage(
            id = assistantId,
            sessionId = sessionId,
            role = FazaAiRole.ASSISTANT,
            content = "",
            createdAtMs = assistantCreatedAt,
            isStreaming = true
        )

        try {
            apiClient.streamChatCompletion(
                credentials = credentials,
                mode = mode,
                historyMessages = requestHistory
            ).collect { event ->
                when (event) {
                    is FazaAiStreamEvent.Status -> {
                        generationStateFlow.update { it.copy(statusNote = event.message) }
                    }
                    is FazaAiStreamEvent.Delta -> {
                        accumulated.append(event.textChunk)
                        generationStateFlow.update { it.copy(statusNote = null) }
                        streamingMessageFlow.value = FazaAiMessage(
                            id = assistantId,
                            sessionId = sessionId,
                            role = FazaAiRole.ASSISTANT,
                            content = accumulated.toString(),
                            createdAtMs = assistantCreatedAt,
                            isStreaming = true
                        )
                    }
                    is FazaAiStreamEvent.Completed -> Unit
                }
            }

            val finalContent = accumulated.toString().trimEnd()
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(isGenerating = false)

            if (finalContent.isNotEmpty()) {
                dao.upsertMessage(
                    FazaAiMessageEntity(
                        id = assistantId,
                        sessionId = sessionId,
                        role = FazaAiRole.ASSISTANT.apiValue,
                        content = finalContent,
                        createdAtMs = assistantCreatedAt
                    )
                )
                dao.upsertSession(
                    FazaAiSessionEntity(
                        id = sessionId,
                        title = sessionTitle,
                        modeId = mode.id,
                        updatedAtMs = System.currentTimeMillis(),
                        previewText = finalContent.take(80)
                    )
                )
            }
        } catch (cancel: CancellationException) {
            val partial = accumulated.toString().trimEnd()
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(isGenerating = false)
            if (partial.isNotEmpty()) {
                dao.upsertMessage(
                    FazaAiMessageEntity(
                        id = assistantId,
                        sessionId = sessionId,
                        role = FazaAiRole.ASSISTANT.apiValue,
                        content = partial,
                        createdAtMs = assistantCreatedAt,
                        stoppedByUser = true
                    )
                )
            }
            throw cancel
        } catch (missing: FazaAiMissingKeyException) {
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(
                isGenerating = false,
                errorMessage = missing.message,
                lastFailedPrompt = retryPrompt
            )
        } catch (apiError: FazaAiApiException) {
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(
                isGenerating = false,
                errorMessage = apiError.message,
                lastFailedPrompt = retryPrompt
            )
        } catch (ioError: IOException) {
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(
                isGenerating = false,
                errorMessage = ioError.message?.takeIf { it.isNotBlank() }
                    ?: "Network error contacting ${credentials.provider.displayName}.",
                lastFailedPrompt = retryPrompt
            )
        } catch (unexpected: Exception) {
            streamingMessageFlow.value = null
            generationStateFlow.value = GenerationUiFlags(
                isGenerating = false,
                errorMessage = unexpected.message?.takeIf { it.isNotBlank() }
                    ?: "Unexpected error during FAZA Ai response.",
                lastFailedPrompt = retryPrompt
            )
        } finally {
            activeGenerationJob = null
        }
    }

    private suspend fun ensureActiveSession(): String {
        val current = activeSessionIdFlow.value
        if (current.isNotBlank()) return current
        return createAndSelectSession(selectedModeFlow.value)
    }

    private suspend fun createAndSelectSession(mode: FazaAiCapabilityMode): String {
        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertSession(
            FazaAiSessionEntity(
                id = newId,
                title = "New Conversation",
                modeId = mode.id,
                updatedAtMs = now,
                previewText = "Your Intelligence. Your Creative Universe."
            )
        )
        activeSessionIdFlow.value = newId
        generationStateFlow.value = GenerationUiFlags()
        return newId
    }

    private fun FazaAiSessionEntity.toDomain(): FazaAiSession = FazaAiSession(
        id = id,
        title = title,
        modeId = modeId,
        updatedAtMs = updatedAtMs,
        previewText = previewText
    )

    private fun FazaAiMessageEntity.toDomain(): FazaAiMessage = FazaAiMessage(
        id = id,
        sessionId = sessionId,
        role = when (role) {
            FazaAiRole.USER.apiValue -> FazaAiRole.USER
            FazaAiRole.SYSTEM.apiValue -> FazaAiRole.SYSTEM
            else -> FazaAiRole.ASSISTANT
        },
        content = content,
        createdAtMs = createdAtMs,
        isError = isError,
        stoppedByUser = stoppedByUser
    )
}
