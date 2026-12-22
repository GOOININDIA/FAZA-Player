package com.example.ui.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveIconBadge
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.vault.VaultLockState
import com.example.vault.formatVaultLockoutDuration
import java.security.SecureRandom

@Composable
fun PrivateVaultLockScreen(
    lockState: VaultLockState,
    pinErrorMessage: String?,
    lockoutRemainingSeconds: Int,
    requirePasscodeAfterLockout: Boolean = false,
    isAuthBusy: Boolean,
    biometricReady: Boolean,
    biometricLabel: String,
    onCreatePin: (String) -> Unit,
    onVerifyPin: (String) -> Unit,
    onTriggerBiometric: () -> Unit,
    onRecoverWithCode: (recoveryCode: String, newPin: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onWipeVault: () -> Unit,
    onClearError: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var enteredPin by remember(lockState) { mutableStateOf("") }
    var firstSetupPin by remember(lockState) { mutableStateOf<String?>(null) }
    var localError by remember(lockState) { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var hasAutoPromptedBiometric by remember(lockState) { mutableStateOf(false) }
    var shuffledDigits by remember(lockState) { mutableStateOf(generateShuffledVaultDigits()) }

    val isSetupMode = lockState == VaultLockState.NEEDS_SETUP
    val isConfirmingSetup = isSetupMode && firstSetupPin != null
    val isLockedOut = !isSetupMode && lockoutRemainingSeconds > 0
    val keypadDisabled = isLockedOut || isAuthBusy
    val displayedError = localError ?: pinErrorMessage

    fun reshuffleKeypad() {
        shuffledDigits = generateShuffledVaultDigits(previous = shuffledDigits)
    }

    LaunchedEffect(pinErrorMessage) {
        if (!pinErrorMessage.isNullOrBlank()) {
            enteredPin = ""
            reshuffleKeypad()
        }
    }

    LaunchedEffect(lockState, biometricReady) {
        if (lockState == VaultLockState.LOCKED && biometricReady && !hasAutoPromptedBiometric && !showRecoveryDialog) {
            hasAutoPromptedBiometric = true
            onTriggerBiometric()
        }
    }

    fun handleDigit(digit: Char) {
        if (keypadDisabled || enteredPin.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        localError = null
        onClearError()
        val next = enteredPin + digit
        enteredPin = next

        if (next.length == 4) {
            if (isSetupMode) {
                val first = firstSetupPin
                if (first == null) {
                    firstSetupPin = next
                    enteredPin = ""
                    reshuffleKeypad()
                } else if (first == next) {
                    enteredPin = ""
                    firstSetupPin = null
                    onCreatePin(next)
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    localError = "PINs do not match. Try again."
                    enteredPin = ""
                    firstSetupPin = null
                    reshuffleKeypad()
                }
            } else {
                onVerifyPin(next)
            }
        }
    }

    fun handleBackspace() {
        if (enteredPin.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            enteredPin = enteredPin.dropLast(1)
        } else if (isConfirmingSetup) {
            firstSetupPin = null
            localError = null
            reshuffleKeypad()
        }
    }

    val palette = rememberVaultUiPalette()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
    ) {
        // Photos-style Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VaultCircularAction(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                palette = palette,
                testTag = "vault_lock_back_button",
                onClick = onBack
            )
            Spacer(modifier = Modifier.width(12.dp))
            AutoFitText(
                text = "Private Vault",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = palette.inkPrimary,
                minVisualSizeDp = 11.dp,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.chipBg,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = if (palette.isDark) 0.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    AutoFitText(
                        text = "AES-256",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkPrimary,
                        minVisualSizeDp = 7.5.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val keySize = if (metrics.isCompactHeight || metrics.isNarrowPhone) 56.dp else 68.dp
            val rowGap = if (metrics.isCompactHeight) 10.dp else 14.dp
            val colGap = if (metrics.isCompactHeight || metrics.isNarrowPhone) 16.dp else 22.dp
            val containerMaxWidth = if (metrics.isTabletOrFoldable) 420.dp else 360.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = containerMaxWidth)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (metrics.isNarrowPhone) 16.dp else 24.dp,
                            vertical = if (metrics.isCompactHeight) 12.dp else 20.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Photos-style Layered Theme Shield Emblem
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.65f else 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSetupMode) Icons.Rounded.Shield else Icons.Rounded.Lock,
                            contentDescription = "Private Vault Lock",
                            tint = palette.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when {
                        isConfirmingSetup -> "Confirm 4-Digit PIN"
                        isSetupMode -> "Create Vault PIN"
                        isLockedOut && requirePasscodeAfterLockout -> "Private Vault Locked"
                        !isLockedOut && requirePasscodeAfterLockout -> "Use Your Passcode"
                        else -> "Enter Vault PIN"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        isConfirmingSetup -> "Re-enter your 4-digit PIN to confirm"
                        isSetupMode -> "Protect private videos, audio, photos & files with encrypted local storage"
                        isLockedOut && requirePasscodeAfterLockout -> "Locked for 24 hours after 10 wrong attempts. Try again in ${formatVaultLockoutDuration(lockoutRemainingSeconds)}."
                        !isLockedOut && requirePasscodeAfterLockout -> "24-hour lock complete. Use your password or passcode to unlock Private Vault."
                        biometricReady -> "Use $biometricLabel or enter your 4-digit PIN"
                        else -> "Unlock encrypted files hidden from public folders"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!isLockedOut && requirePasscodeAfterLockout) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (!isLockedOut && requirePasscodeAfterLockout) FontWeight.Medium else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("vault_lock_subtitle")
                )

                Spacer(modifier = Modifier.height(26.dp))

                // 4-Digit PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("vault_pin_dots")
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        displayedError != null -> MaterialTheme.colorScheme.error.copy(alpha = if (filled) 1f else 0.25f)
                                        filled -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.heightIn(min = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAuthBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSetupMode) "Securing Vault…" else "Verifying PIN…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (!displayedError.isNullOrBlank()) {
                        Text(
                            text = displayedError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("vault_pin_error_text")
                        )
                    } else if (!isSetupMode && !isLockedOut && requirePasscodeAfterLockout) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("vault_post_lockout_passcode_notice")
                        ) {
                            Text(
                                text = "Use your password or passcode to unlock",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    } else if (isConfirmingSetup) {
                        TextButton(
                            onClick = {
                                firstSetupPin = null
                                enteredPin = ""
                                localError = null
                                reshuffleKeypad()
                            }
                        ) {
                            Text("Start Over", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Randomized Security Numeric Keypad (anti-shoulder-surfing & anti-smudge layout)
                val rows = listOf(
                    shuffledDigits.subList(0, 3),
                    shuffledDigits.subList(3, 6),
                    shuffledDigits.subList(6, 9)
                )
                val bottomDigit = shuffledDigits[9]
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = palette.panel,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = if (metrics.isCompactHeight) 14.dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(colGap)) {
                            row.forEach { digit ->
                                PinDigitKey(
                                    label = digit.toString(),
                                    keySize = keySize,
                                    enabled = !keypadDisabled,
                                    onClick = { handleDigit(digit) }
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(colGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(keySize),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                !isSetupMode && biometricReady -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .size(keySize)
                                            .clip(CircleShape)
                                            .clickable(enabled = !keypadDisabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                localError = null
                                                onClearError()
                                                onTriggerBiometric()
                                            }
                                            .testTag("vault_biometric_unlock_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = "Unlock with $biometricLabel",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }

                                !isSetupMode -> {
                                    TextButton(
                                        onClick = { showRecoveryDialog = true },
                                        enabled = !isAuthBusy,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("vault_forgot_pin_button")
                                    ) {
                                        AutoFitText(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            minVisualSizeDp = 8.dp
                                        )
                                    }
                                }
                            }
                        }
                        PinDigitKey(
                            label = bottomDigit.toString(),
                            keySize = keySize,
                            enabled = !keypadDisabled,
                            onClick = { handleDigit(bottomDigit) }
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(keySize)
                                .clip(CircleShape)
                                .clickable(enabled = !keypadDisabled) { handleBackspace() }
                                .testTag("vault_pin_backspace")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    if (!isSetupMode && biometricReady) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { showRecoveryDialog = true },
                            modifier = Modifier.testTag("vault_forgot_pin_button")
                        ) {
                            Text(
                                text = "Forgot PIN / Reset Vault",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        onClick = onOpenPrivacyPolicy,
                        shape = RoundedCornerShape(999.dp),
                        color = palette.card,
                        border = BorderStroke(
                            width = 1.dp,
                            color = palette.border
                        ),
                        shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vault_lock_privacy_policy_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = stringResource(R.string.vault_privacy_policy_title),
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.vault_privacy_policy_button_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
                                fontWeight = FontWeight.Medium,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
                }
            }
            }
        }
    }

    if (showRecoveryDialog) {
        PinRecoveryResetDialog(
            onDismiss = { showRecoveryDialog = false },
            onRecoverWithCode = { code, newPin, callback ->
                onRecoverWithCode(code, newPin) { ok, msg ->
                    if (ok) showRecoveryDialog = false
                    callback(ok, msg)
                }
            },
            onConfirmWipe = {
                showRecoveryDialog = false
                onWipeVault()
            }
        )
    }
}

@Composable
private fun PinDigitKey(
    label: String,
    keySize: Dp = 68.dp,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = rememberVaultUiPalette()
    Surface(
        shape = CircleShape,
        color = palette.card,
        border = BorderStroke(
            width = 1.dp,
            color = palette.border
        ),
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        modifier = Modifier
            .size(keySize)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("vault_pin_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium,
                color = if (enabled) palette.inkPrimary
                else palette.inkSecondary.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun RecoveryCodeModal(
    recoveryCode: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Save Your Recovery Code",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Store this one-time recovery code in a safe place. If you forget your 4-digit PIN, you can use this code to reset it without losing your encrypted vault files. It will not be shown again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AutoFitText(
                            text = recoveryCode,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            minVisualSizeDp = 9.5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vault_recovery_code_value")
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Vault Recovery Code", recoveryCode))
                                Toast.makeText(context, "Recovery code copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vault_copy_recovery_code")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy recovery code",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vault_recovery_code_saved_button")
            ) {
                Text("I've Saved It")
            }
        }
    )
}

@Composable
private fun PinRecoveryResetDialog(
    onDismiss: () -> Unit,
    onRecoverWithCode: (String, String, (Boolean, String) -> Unit) -> Unit,
    onConfirmWipe: () -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 = choose, 1 = recover with code, 2 = wipe confirm
    var recoveryInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (mode == 2) Icons.Rounded.WarningAmber else Icons.Rounded.Key,
                contentDescription = null,
                tint = if (mode == 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = when (mode) {
                    1 -> "Recover with Code"
                    2 -> "Erase & Reset Vault?"
                    else -> "PIN Recovery & Reset"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (mode) {
                    0 -> {
                        Text(
                            text = "For security, stored files are never exposed if you forget your PIN. Choose how to proceed:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            onClick = { mode = 1; errorMsg = null },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_recover_with_code_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Use Recovery Code",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Reset your 4-digit PIN using your saved 8-character code and keep your files.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { mode = 2; errorMsg = null },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_wipe_reset_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column {
                                    Text(
                                        text = "Reset & Erase Vault",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Permanently delete all encrypted files and start fresh with a new PIN.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = recoveryInput,
                            onValueChange = {
                                recoveryInput = it.uppercase().take(12)
                                errorMsg = null
                            },
                            label = { Text("Recovery Code (XXXX-XXXX)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = {
                                newPin = it.filter(Char::isDigit).take(4)
                                errorMsg = null
                            },
                            label = { Text("New 4-Digit PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = {
                                confirmPin = it.filter(Char::isDigit).take(4)
                                errorMsg = null
                            },
                            label = { Text("Confirm New PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val currentError = errorMsg
                        if (!currentError.isNullOrBlank()) {
                            Text(
                                text = currentError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    2 -> {
                        Text(
                            text = "This will permanently erase every encrypted file inside Private Vault and delete your PIN so stored files can never be exposed. This action cannot be undone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (mode == 0) onDismiss() else mode = 0 }) {
                Text(if (mode == 0) "Cancel" else "Back")
            }
        },
        confirmButton = {
            when (mode) {
                1 -> Button(
                    onClick = {
                        when {
                            recoveryInput.filter(Char::isLetterOrDigit).length < 8 ->
                                errorMsg = "Enter your full 8-character recovery code."
                            newPin.length != 4 ->
                                errorMsg = "New PIN must be 4 digits."
                            newPin != confirmPin ->
                                errorMsg = "New PINs do not match."
                            else -> onRecoverWithCode(recoveryInput, newPin) { ok, msg ->
                                if (!ok) errorMsg = msg
                            }
                        }
                    }
                ) {
                    Text("Reset PIN")
                }

                2 -> Button(
                    onClick = onConfirmWipe,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("vault_confirm_wipe_button")
                ) {
                    Text("Erase & Reset")
                }

                else -> Unit
            }
        }
    )
}

@Composable
fun ChangePinDialog(
    onDismiss: () -> Unit,
    onChangePin: (currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Change Vault PIN") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text("Current 4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text("New 4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text("Confirm New PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                val currentError = errorMsg
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPin.length != 4 -> errorMsg = "Enter your current 4-digit PIN."
                        newPin.length != 4 -> errorMsg = "New PIN must be 4 digits."
                        newPin != confirmPin -> errorMsg = "New PINs do not match."
                        currentPin == newPin -> errorMsg = "New PIN must differ from current PIN."
                        else -> onChangePin(currentPin, newPin) { ok, msg ->
                            if (ok) onDismiss() else errorMsg = msg
                        }
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vault_save_new_pin_button")
            ) {
                Text("Update PIN")
            }
        }
    )
}

private val vaultKeypadRandom = SecureRandom()

private fun generateShuffledVaultDigits(previous: List<Char>? = null): List<Char> {
    val digits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    repeat(3) {
        for (i in digits.lastIndex downTo 1) {
            val j = vaultKeypadRandom.nextInt(i + 1)
            val tmp = digits[i]
            digits[i] = digits[j]
            digits[j] = tmp
        }
        val candidate = digits.toList()
        if (previous == null || candidate != previous) {
            return candidate
        }
    }
    return digits.toList()
}
