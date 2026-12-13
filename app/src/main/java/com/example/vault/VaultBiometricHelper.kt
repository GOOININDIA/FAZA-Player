package com.example.vault

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

enum class VaultBiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    UNAVAILABLE
}

object VaultBiometricHelper {

    fun checkAvailability(context: Context): VaultBiometricAvailability {
        return runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val manager = context.getSystemService(BiometricManager::class.java)
                        ?: return@runCatching VaultBiometricAvailability.UNAVAILABLE
                    val authenticators =
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                    when (manager.canAuthenticate(authenticators)) {
                        BiometricManager.BIOMETRIC_SUCCESS -> VaultBiometricAvailability.AVAILABLE
                        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> VaultBiometricAvailability.NONE_ENROLLED
                        else -> VaultBiometricAvailability.UNAVAILABLE
                    }
                }

                Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                    val manager = context.getSystemService(BiometricManager::class.java)
                        ?: return@runCatching VaultBiometricAvailability.UNAVAILABLE
                    @Suppress("DEPRECATION")
                    when (manager.canAuthenticate()) {
                        BiometricManager.BIOMETRIC_SUCCESS -> VaultBiometricAvailability.AVAILABLE
                        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> VaultBiometricAvailability.NONE_ENROLLED
                        else -> VaultBiometricAvailability.UNAVAILABLE
                    }
                }

                Build.VERSION.SDK_INT == Build.VERSION_CODES.P -> {
                    val pm = context.packageManager
                    val hasHardware = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
                    if (!hasHardware) return@runCatching VaultBiometricAvailability.UNAVAILABLE
                    @Suppress("DEPRECATION")
                    val fp = context.getSystemService(android.hardware.fingerprint.FingerprintManager::class.java)
                    when {
                        fp == null || !fp.isHardwareDetected -> VaultBiometricAvailability.UNAVAILABLE
                        !fp.hasEnrolledFingerprints() -> VaultBiometricAvailability.NONE_ENROLLED
                        else -> VaultBiometricAvailability.AVAILABLE
                    }
                }

                else -> VaultBiometricAvailability.UNAVAILABLE
            }
        }.getOrDefault(VaultBiometricAvailability.UNAVAILABLE)
    }

    fun getModalityLabel(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            val hasFace = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                pm.hasSystemFeature(PackageManager.FEATURE_FACE)
            when {
                hasFingerprint && hasFace -> "Fingerprint or Face"
                hasFace -> "Face Unlock"
                hasFingerprint -> "Fingerprint"
                else -> "Biometrics"
            }
        }.getOrDefault("Biometrics")
    }

    fun promptAuthenticate(
        context: Context,
        title: String = "Unlock Private Vault",
        subtitle: String = "Use your fingerprint or face to access encrypted files",
        negativeButtonText: String = "Use 4-Digit PIN",
        onAuthenticated: () -> Unit,
        onError: (String?) -> Unit
    ): CancellationSignal? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometric unlock requires Android 9 or higher. Please enter your 4-digit PIN.")
            return null
        }

        return runCatching {
            val executor = ContextCompat.getMainExecutor(context)
            val cancellationSignal = CancellationSignal()

            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeButtonText, executor) { _, _ ->
                    onError(null)
                }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setConfirmationRequired(false)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
            }

            val prompt = builder.build()
            prompt.authenticate(
                cancellationSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        super.onAuthenticationSucceeded(result)
                        onAuthenticated()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        super.onAuthenticationError(errorCode, errString)
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> onError(null)

                            BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT,
                            BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT ->
                                onError("Biometrics temporarily locked. Enter your 4-digit PIN.")

                            BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ->
                                onError("No biometrics enrolled on this device. Use your 4-digit PIN.")

                            else -> onError(
                                errString?.toString()?.takeIf { it.isNotBlank() }
                                    ?: "Biometric authentication failed. Use your PIN."
                            )
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        // Native Android biometric sheet displays inline retry feedback
                    }
                }
            )
            cancellationSignal
        }.getOrElse {
            onError("Biometric unlock unavailable. Please enter your 4-digit PIN.")
            null
        }
    }
}
