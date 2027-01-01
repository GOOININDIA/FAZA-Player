package com.example.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.data.AndroidFazaAiKeyVault
import com.example.ai.data.FazaAiApiClient
import com.example.ai.data.SseParseResult
import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiCredentials
import com.example.ai.model.FazaAiMessage
import com.example.ai.model.FazaAiProvider
import com.example.ai.model.FazaAiRole
import com.example.ai.model.FazaAiUiState
import com.example.calendar.CalendarFilterType
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.ThemeMode
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.FazaPlayerTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class FazaAiFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun apiClient_resolvesEndpointsHeadersAndPayloadsForAllProviders() {
        val openAiCreds = FazaAiCredentials(
            provider = FazaAiProvider.OPENAI,
            apiKey = "sk-test-openai-9999",
            baseUrl = "https://api.openai.com/v1",
            modelId = "gpt-4o-mini"
        )
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            FazaAiApiClient.resolveEndpointUrl(openAiCreds)
        )
        val openAiReq = FazaAiApiClient.buildHttpRequest(
            credentials = openAiCreds,
            systemPrompt = "Be concise",
            historyMessages = listOf(
                FazaAiMessage("1", "s1", FazaAiRole.USER, "Hi", 10L)
            )
        )
        assertEquals("Bearer sk-test-openai-9999", openAiReq.header("Authorization"))

        val geminiCreds = FazaAiCredentials(
            provider = FazaAiProvider.GEMINI,
            apiKey = "AIzaTestGemini1234",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            modelId = "gemini-2.5-flash"
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:streamGenerateContent?alt=sse",
            FazaAiApiClient.resolveEndpointUrl(geminiCreds)
        )
        val geminiReq = FazaAiApiClient.buildHttpRequest(
            credentials = geminiCreds,
            systemPrompt = "Be helpful",
            historyMessages = listOf(
                FazaAiMessage("1", "s1", FazaAiRole.USER, "Hello Gemini", 10L)
            )
        )
        assertEquals("AIzaTestGemini1234", geminiReq.header("x-goog-api-key"))

        val claudeCreds = FazaAiCredentials(
            provider = FazaAiProvider.CLAUDE,
            apiKey = "sk-ant-test-1234",
            baseUrl = "https://api.anthropic.com/v1",
            modelId = "claude-sonnet-4-20250514"
        )
        assertEquals(
            "https://api.anthropic.com/v1/messages",
            FazaAiApiClient.resolveEndpointUrl(claudeCreds)
        )
        val claudeReq = FazaAiApiClient.buildHttpRequest(
            credentials = claudeCreds,
            systemPrompt = "Be crisp",
            historyMessages = listOf(
                FazaAiMessage("1", "s1", FazaAiRole.USER, "Hello Claude", 10L)
            )
        )
        assertEquals("sk-ant-test-1234", claudeReq.header("x-api-key"))
        assertEquals("2023-06-01", claudeReq.header("anthropic-version"))

        val openAiJson = JSONObject(
            FazaAiApiClient.buildRequestJson(
                provider = FazaAiProvider.OPENAI,
                modelId = "gpt-4o-mini",
                systemPrompt = "System",
                historyMessages = listOf(
                    FazaAiMessage("1", "s1", FazaAiRole.USER, "Hello", 10L)
                )
            )
        )
        assertTrue(openAiJson.getBoolean("stream"))
        assertEquals(2, openAiJson.getJSONArray("messages").length())
    }

    @Test
    fun apiClient_parsesSseStreamsAcrossOpenAiGeminiAndClaude() {
        assertEquals(
            SseParseResult.Token("Hello"),
            FazaAiApiClient.parseSseLine(
                FazaAiProvider.OPENAI,
                """data: {"choices":[{"delta":{"content":"Hello"}}]}"""
            )
        )
        assertEquals(
            SseParseResult.Done,
            FazaAiApiClient.parseSseLine(FazaAiProvider.OPENAI, "data: [DONE]")
        )

        assertEquals(
            SseParseResult.Token("World"),
            FazaAiApiClient.parseSseLine(
                FazaAiProvider.GEMINI,
                """data: {"candidates":[{"content":{"parts":[{"text":"World"}]}}]}"""
            )
        )

        assertEquals(
            SseParseResult.Token("!"),
            FazaAiApiClient.parseSseLine(
                FazaAiProvider.CLAUDE,
                """data: {"type":"content_block_delta","delta":{"text":"!"}}"""
            )
        )
        assertEquals(
            SseParseResult.Done,
            FazaAiApiClient.parseSseLine(
                FazaAiProvider.CLAUDE,
                """event: message_stop"""
            )
        )
    }

    @Test
    fun keyVault_savesMasksAndClearsCredentialsSafely() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val vault = AndroidFazaAiKeyVault(context)
        vault.clearApiKey()

        assertFalse(vault.getConnectionInfo().isReady)
        assertNull(vault.readCredentials())

        val info = vault.saveCredentials(
            provider = FazaAiProvider.GEMINI,
            apiKey = "AIzaSySecretKey9876",
            baseUrl = "",
            modelId = ""
        )
        assertTrue(info.isReady)
        assertEquals(FazaAiProvider.GEMINI, info.provider)
        assertEquals("gemini-2.5-flash", info.modelId)
        assertTrue(info.maskedApiKey.contains("••••"))
        assertFalse(info.maskedApiKey.contains("SecretKey"))

        val stored = vault.readCredentials()
        assertNotNull(stored)
        assertEquals("AIzaSySecretKey9876", stored?.apiKey)

        val cleared = vault.clearApiKey()
        assertFalse(cleared.isReady)
        assertNull(vault.readCredentials())
    }

    @Test
    fun workScreen_gatesFazaAiBehindApiKeyThenUnlocksChatInLightAndDarkModes() {
        var uiState by mutableStateOf(FazaAiUiState())

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.LIGHT,
                accentPreset = AccentPreset.ELECTRIC_INDIGO,
                accentColorSource = AccentColorSource.PRESET
            ) {
                WorkScreen(
                    docCount = 0,
                    photoCount = 0,
                    statusCount = 0,
                    calendarFilter = CalendarFilterType.ALL,
                    onOpenFazaDoc = {},
                    onOpenResizePhoto = {},
                    onOpenPrivateVault = {},
                    onOpenPhotos = {},
                    onOpenStatusSaver = {},
                    onOpenUtilityTool = {},
                    fazaAiUiState = uiState,
                    onFazaAiSaveConfig = { provider, apiKey, baseUrl, modelId ->
                        val info = FazaAiConnectionInfo(
                            provider = provider,
                            baseUrl = baseUrl.ifBlank { provider.defaultBaseUrl },
                            modelId = modelId.ifBlank { provider.defaultModelId },
                            hasApiKey = apiKey.isNotBlank(),
                            maskedApiKey = "sk-t••••9999"
                        )
                        uiState = uiState.copy(connectionInfo = info)
                        Result.success(info)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("work_faza_ai_section").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
        composeRule.onNodeWithText("FAZA Ai").assertIsDisplayed()
        composeRule.onNodeWithText("Your Intelligence. Your Creative Universe.").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_setup_gate_card").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_open_setup_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("faza_ai_setup_card").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_api_key_input").assertIsDisplayed()

        // User chooses Gemini, enters an API key, and unlocks chat
        composeRule.onNodeWithTag("faza_ai_provider_gemini").performClick()
        composeRule.onNodeWithTag("faza_ai_api_key_input").performTextInput("AIzaSyTest12345678")
        composeRule.onNodeWithTag("faza_ai_save_key_button").performClick()
        composeRule.waitForIdle()

        assertTrue(uiState.connectionInfo.isReady)
        composeRule.onNodeWithTag("work_faza_ai_new_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_mode_${FazaAiCapabilityMode.CODING.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_message_input").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_send_button").assertIsDisplayed()
    }

    @Test
    fun workScreen_rendersFazaAiInDarkMode() {
        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.DARK,
                accentPreset = AccentPreset.FAZA_CRIMSON,
                accentColorSource = AccentColorSource.PRESET
            ) {
                WorkScreen(
                    docCount = 2,
                    photoCount = 5,
                    statusCount = 1,
                    calendarFilter = CalendarFilterType.ALL,
                    onOpenFazaDoc = {},
                    onOpenResizePhoto = {},
                    onOpenPrivateVault = {},
                    onOpenPhotos = {},
                    onOpenStatusSaver = {},
                    onOpenUtilityTool = {},
                    fazaAiUiState = FazaAiUiState(
                        connectionInfo = FazaAiConnectionInfo(
                            provider = FazaAiProvider.CLAUDE,
                            baseUrl = FazaAiProvider.CLAUDE.defaultBaseUrl,
                            modelId = FazaAiProvider.CLAUDE.defaultModelId,
                            hasApiKey = true,
                            maskedApiKey = "sk-a••••1234"
                        )
                    )
                )
            }
        }

        composeRule.onNodeWithTag("work_faza_ai_section").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_message_input").assertIsDisplayed()
    }
}
