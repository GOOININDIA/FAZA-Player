package com.example.ai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiProvider
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

@Composable
fun FazaAiApiKeySetupCard(
    connectionInfo: FazaAiConnectionInfo,
    onSaveConfig: (FazaAiProvider, String, String, String) -> Result<FazaAiConnectionInfo>,
    modifier: Modifier = Modifier,
    onSavedSuccess: (() -> Unit)? = null,
    onClearKey: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    var selectedProvider by rememberSaveable { mutableStateOf(connectionInfo.provider) }
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var modelInput by rememberSaveable { mutableStateOf(connectionInfo.modelId.ifBlank { connectionInfo.provider.defaultModelId }) }
    var baseUrlInput by rememberSaveable { mutableStateOf(connectionInfo.baseUrl.ifBlank { connectionInfo.provider.defaultBaseUrl }) }
    var showKey by rememberSaveable { mutableStateOf(false) }
    var showCustomEndpoint by rememberSaveable { mutableStateOf(connectionInfo.provider == FazaAiProvider.CUSTOM) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val cardBorder = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF22D3EE).copy(alpha = if (isDark) 0.55f else 0.45f),
                Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.55f else 0.42f),
                Color(0xFFF472B6).copy(alpha = if (isDark) 0.48f else 0.36f)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("faza_ai_setup_card"),
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = "API Key setup",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (connectionInfo.isReady) {
                            "Update Your AI API Key"
                        } else {
                            "Add an AI API Key to Start"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = cs.onSurface,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Connect ChatGPT, Gemini, Claude, or any OpenAI-compatible API. Stored AES-256 encrypted on your device.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OutfitFontFamily),
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (connectionInfo.hasApiKey && connectionInfo.provider == selectedProvider) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF10B981).copy(alpha = if (isDark) 0.16f else 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Saved ${connectionInfo.provider.displayName} key: ${connectionInfo.maskedApiKey}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SplineSansMonoFamily),
                            color = cs.onSurface,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Provider Selector Pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Select AI Provider",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FazaAiProvider.entries.forEach { provider ->
                        val selected = selectedProvider == provider
                        Surface(
                            onClick = {
                                selectedProvider = provider
                                modelInput = provider.defaultModelId
                                baseUrlInput = provider.defaultBaseUrl
                                showCustomEndpoint = provider == FazaAiProvider.CUSTOM
                                validationError = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("faza_ai_provider_${provider.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = provider.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = provider.vendorName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selected) cs.onPrimary.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // API Key Input
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = {
                    apiKeyInput = it
                    validationError = null
                },
                label = {
                    Text("${selectedProvider.displayName} API Key")
                },
                placeholder = {
                    Text(
                        if (connectionInfo.hasApiKey && connectionInfo.provider == selectedProvider) {
                            "Leave blank to keep saved key, or paste new key"
                        } else {
                            selectedProvider.keyPlaceholder
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showKey = !showKey },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Hide API key" else "Show API key"
                        )
                    }
                },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("faza_ai_api_key_input")
            )

            // Model ID & Suggested Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = modelInput,
                    onValueChange = {
                        modelInput = it
                        validationError = null
                    },
                    label = { Text("Model ID") },
                    placeholder = {
                        Text(selectedProvider.defaultModelId.ifBlank { "e.g. llama-3.3-70b-versatile" })
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faza_ai_model_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedProvider.suggestedModels.forEach { suggested ->
                        val isChosen = modelInput.trim() == suggested
                        Surface(
                            onClick = { modelInput = suggested },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isChosen) cs.secondaryContainer else cs.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) cs.primary.copy(alpha = 0.65f) else cs.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = suggested,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = SplineSansMonoFamily),
                                    color = if (isChosen) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Custom Endpoint URL (Always open for Custom API, collapsible for standard providers)
            if (selectedProvider != FazaAiProvider.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showCustomEndpoint = !showCustomEndpoint },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (showCustomEndpoint) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Custom Endpoint URL (Optional)",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = selectedProvider == FazaAiProvider.CUSTOM || showCustomEndpoint) {
                OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = {
                        baseUrlInput = it
                        validationError = null
                    },
                    label = { Text("API Base URL") },
                    placeholder = {
                        Text(selectedProvider.defaultBaseUrl.ifBlank { "https://api.example.com/v1" })
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faza_ai_base_url_input")
                )
            }

            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.errorContainer
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 2,
                        softWrap = true
                    )
                }
            }

            Button(
                onClick = {
                    val res = onSaveConfig(
                        selectedProvider,
                        apiKeyInput,
                        baseUrlInput,
                        modelInput
                    )
                    res.onSuccess {
                        validationError = null
                        apiKeyInput = ""
                        onSavedSuccess?.invoke()
                    }.onFailure { err ->
                        validationError = err.message ?: "Unable to save API configuration."
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("faza_ai_save_key_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (connectionInfo.isReady) "Save API Settings" else "Save Key & Unlock FAZA Ai",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (connectionInfo.hasApiKey && onClearKey != null) {
                OutlinedButton(
                    onClick = {
                        onClearKey()
                        onSavedSuccess?.invoke()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("faza_ai_clear_key_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = cs.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Remove Saved API Key",
                        color = cs.error,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FazaAiProviderConfigSheet(
    connectionInfo: FazaAiConnectionInfo,
    onSaveConfig: (FazaAiProvider, String, String, String) -> Result<FazaAiConnectionInfo>,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "FAZA Ai Provider & API Key",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = BoldHeadingFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            FazaAiApiKeySetupCard(
                connectionInfo = connectionInfo,
                onSaveConfig = onSaveConfig,
                onSavedSuccess = onDismiss,
                onClearKey = onClearKey
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
