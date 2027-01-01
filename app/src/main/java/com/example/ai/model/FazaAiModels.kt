package com.example.ai.model

import androidx.compose.runtime.Immutable

enum class FazaAiProvider(
    val id: String,
    val displayName: String,
    val vendorName: String,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val suggestedModels: List<String>,
    val keyPlaceholder: String
) {
    OPENAI(
        id = "openai",
        displayName = "ChatGPT",
        vendorName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModelId = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini"),
        keyPlaceholder = "sk-..."
    ),
    GEMINI(
        id = "gemini",
        displayName = "Gemini",
        vendorName = "Google AI",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModelId = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        keyPlaceholder = "AIza..."
    ),
    CLAUDE(
        id = "claude",
        displayName = "Claude",
        vendorName = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModelId = "claude-sonnet-4-20250514",
        suggestedModels = listOf("claude-sonnet-4-20250514", "claude-3-7-sonnet-latest", "claude-3-5-haiku-latest"),
        keyPlaceholder = "sk-ant-..."
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom API",
        vendorName = "OpenAI-Compatible",
        defaultBaseUrl = "",
        defaultModelId = "",
        suggestedModels = listOf("llama-3.3-70b-versatile", "deepseek-chat", "mistral-large-latest"),
        keyPlaceholder = "Enter provider API key"
    );

    companion object {
        fun fromId(id: String?): FazaAiProvider =
            entries.firstOrNull { it.id == id } ?: OPENAI
    }
}

enum class FazaAiRole(val apiValue: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system")
}

enum class FazaAiCapabilityMode(
    val id: String,
    val label: String,
    val shortHint: String,
    val systemPrompt: String,
    val starterPrompts: List<String>
) {
    GENERAL(
        id = "general",
        label = "General",
        shortHint = "Everyday answers & chat",
        systemPrompt = "You are FAZA Ai, an intelligent, friendly, and concise creative assistant inside FAZA Player. Give clear, accurate, well-structured answers.",
        starterPrompts = listOf(
            "What can you help me accomplish today?",
            "Summarize 5 practical habits for deep focus"
        )
    ),
    CREATIVE_WRITING(
        id = "writing",
        label = "Writing",
        shortHint = "Stories, scripts & copy",
        systemPrompt = "You are FAZA Ai in Creative Writing mode. Craft vivid, original prose, scripts, captions, and polished copy tailored to the user's tone.",
        starterPrompts = listOf(
            "Write a compelling 30-second video intro hook",
            "Draft a crisp launch announcement for a media app"
        )
    ),
    CODING(
        id = "coding",
        label = "Coding",
        shortHint = "Code, debug & architecture",
        systemPrompt = "You are FAZA Ai in Coding Assistant mode. Provide clean, idiomatic, production-ready code, clear explanations, and debugging steps.",
        starterPrompts = listOf(
            "Explain Kotlin Flow vs StateFlow with a clean example",
            "Write a safe URL validator helper in Kotlin"
        )
    ),
    RESEARCH(
        id = "research",
        label = "Research",
        shortHint = "Deep dives & explanations",
        systemPrompt = "You are FAZA Ai in Research mode. Break down complex topics into clear takeaways, comparisons, and step-by-step explanations.",
        starterPrompts = listOf(
            "Compare lossless vs lossy audio codecs clearly",
            "Explain how server-sent events streaming works"
        )
    ),
    IDEAS(
        id = "ideas",
        label = "Ideas",
        shortHint = "Brainstorming & concepts",
        systemPrompt = "You are FAZA Ai in Idea Generation mode. Offer diverse, practical, and creative concepts organized cleanly so the user can act quickly.",
        starterPrompts = listOf(
            "Brainstorm 5 creative video editing transitions",
            "Suggest fresh weekend productivity project ideas"
        )
    ),
    PRODUCTIVITY(
        id = "productivity",
        label = "Productivity",
        shortHint = "Plans, checklists & workflows",
        systemPrompt = "You are FAZA Ai in Productivity mode. Turn goals into structured action plans, checklists, schedules, and prioritized next steps.",
        starterPrompts = listOf(
            "Create a 60-minute deep-work sprint checklist",
            "Break a video shoot into a 5-step workflow"
        )
    );

    companion object {
        fun fromId(id: String?): FazaAiCapabilityMode =
            entries.firstOrNull { it.id == id } ?: GENERAL
    }
}

@Immutable
data class FazaAiMessage(
    val id: String,
    val sessionId: String,
    val role: FazaAiRole,
    val content: String,
    val createdAtMs: Long,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val stoppedByUser: Boolean = false
)

@Immutable
data class FazaAiSession(
    val id: String,
    val title: String,
    val modeId: String,
    val updatedAtMs: Long,
    val previewText: String
)

data class FazaAiCredentials(
    val provider: FazaAiProvider,
    val apiKey: String,
    val baseUrl: String,
    val modelId: String
) {
    val effectiveBaseUrl: String
        get() = baseUrl.trim().ifBlank { provider.defaultBaseUrl }

    val effectiveModelId: String
        get() = modelId.trim().ifBlank { provider.defaultModelId }

    val isValid: Boolean
        get() = apiKey.trim().isNotEmpty() &&
            effectiveModelId.isNotEmpty() &&
            (effectiveBaseUrl.startsWith("https://", ignoreCase = true) ||
                effectiveBaseUrl.startsWith("http://", ignoreCase = true))
}

@Immutable
data class FazaAiConnectionInfo(
    val provider: FazaAiProvider = FazaAiProvider.OPENAI,
    val baseUrl: String = FazaAiProvider.OPENAI.defaultBaseUrl,
    val modelId: String = FazaAiProvider.OPENAI.defaultModelId,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = ""
) {
    val isReady: Boolean
        get() = hasApiKey &&
            modelId.isNotBlank() &&
            (baseUrl.startsWith("https://", ignoreCase = true) ||
                baseUrl.startsWith("http://", ignoreCase = true))

    val activeBadgeLabel: String
        get() = if (isReady) {
            "${provider.displayName} • ${modelId.take(18)}"
        } else {
            "Add API Key"
        }
}

@Immutable
data class FazaAiUiState(
    val activeSessionId: String = "",
    val sessions: List<FazaAiSession> = emptyList(),
    val messages: List<FazaAiMessage> = emptyList(),
    val selectedMode: FazaAiCapabilityMode = FazaAiCapabilityMode.GENERAL,
    val connectionInfo: FazaAiConnectionInfo = FazaAiConnectionInfo(),
    val isGenerating: Boolean = false,
    val statusNote: String? = null,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null
)
