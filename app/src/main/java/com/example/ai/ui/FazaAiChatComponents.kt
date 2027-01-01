package com.example.ai.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiMessage
import com.example.ai.model.FazaAiRole
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

@Composable
fun FazaAiCapabilityChipsRow(
    selectedMode: FazaAiCapabilityMode,
    onSelectMode: (FazaAiCapabilityMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FazaAiCapabilityMode.entries.forEach { mode ->
            val selected = selectedMode == mode
            Surface(
                onClick = { onSelectMode(mode) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) cs.primary else cs.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("faza_ai_mode_${mode.id}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) cs.onPrimary else cs.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun FazaAiStarterPromptsColumn(
    mode: FazaAiCapabilityMode,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "${mode.label} • ${mode.shortHint}",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
            color = cs.onSurfaceVariant,
            maxLines = 2,
            softWrap = true
        )
        mode.starterPrompts.forEach { prompt ->
            Surface(
                onClick = { onPickPrompt(prompt) },
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) cs.surfaceContainerHigh.copy(alpha = 0.8f) else cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OutfitFontFamily),
                        color = cs.onSurface,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun FazaAiMessageBubble(
    message: FazaAiMessage,
    statusNote: String? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val isUser = message.role == FazaAiRole.USER
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val cursorTransition = rememberInfiniteTransition(label = "stream_cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_blink"
    )

    val assistantBorder = remember(isDark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF22D3EE).copy(alpha = if (isDark) 0.42f else 0.35f),
                Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.42f else 0.35f),
                Color(0xFFF472B6).copy(alpha = if (isDark) 0.35f else 0.28f)
            )
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUser) 18.dp else 6.dp,
                topEnd = if (isUser) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = if (isUser) {
                cs.primary
            } else if (isDark) {
                cs.surfaceContainerHigh
            } else {
                cs.surfaceContainerLow
            },
            border = if (isUser) null else BorderStroke(1.dp, assistantBorder),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "FAZA Ai",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SplineSansMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = cs.primary
                            )
                            if (message.stoppedByUser) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.secondaryContainer
                                ) {
                                    Text(
                                        text = "Stopped",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (message.content.isNotBlank() && !message.isStreaming) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(message.content))
                                    Toast.makeText(context, "Response copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("faza_ai_copy_response_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (message.isStreaming && message.content.isEmpty()) {
                    FazaAiTypingIndicator(statusText = statusNote)
                } else {
                    val displayedText = if (message.isStreaming) {
                        val cursor = if (cursorAlpha > 0.6f) " ▍" else "  "
                        message.content + cursor
                    } else {
                        message.content
                    }
                    SelectionContainer {
                        Text(
                            text = displayedText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = OutfitFontFamily,
                                lineHeight = 20.sp
                            ),
                            color = if (isUser) cs.onPrimary else cs.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FazaAiErrorBanner(
    errorMessage: String?,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !errorMessage.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val cs = MaterialTheme.colorScheme
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.errorContainer,
            border = BorderStroke(1.dp, cs.error.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("faza_ai_error_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = cs.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onErrorContainer,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canRetry) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("faza_ai_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = cs.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Retry",
                            color = cs.onErrorContainer,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss error",
                        tint = cs.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FazaAiComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    isGenerating: Boolean,
    enabled: Boolean,
    placeholder: String,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = inputText,
            onValueChange = onInputChange,
            enabled = enabled,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            maxLines = 4,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
                onSend = {
                    if (!isGenerating && enabled && inputText.isNotBlank()) onSend()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outlineVariant
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("faza_ai_message_input")
        )

        AnimatedContent(
            targetState = isGenerating,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
            label = "send_stop_swap"
        ) { generating ->
            if (generating) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("faza_ai_stop_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.error,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop generation",
                                tint = cs.onError,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                val canSend = enabled && inputText.isNotBlank()
                IconButton(
                    onClick = onSend,
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("faza_ai_send_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (canSend) cs.primary else cs.surfaceContainerHighest,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message",
                                tint = if (canSend) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
