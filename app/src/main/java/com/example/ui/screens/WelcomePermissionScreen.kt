package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AtmosphereMood
import com.example.ui.components.AtmosphericSkyCloudCanvas
import com.example.ui.components.BentoTone
import com.example.ui.components.CompanionMood
import com.example.ui.components.FazaCompanionMascot
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.PomiCelebrationConfetti
import com.example.ui.components.PomiPrimaryPillButton
import com.example.ui.components.PomiSecondaryPillButton
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberAtmosphereColors
import com.example.ui.components.rememberBentoPalette
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.util.AndroidCompatHelper

@Composable
fun WelcomePermissionScreen(
    hasVideoPermission: Boolean,
    onPermissionResult: () -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) } // 0 = Welcome, 1 = Permission
    var permissionDenied by remember { mutableStateOf(false) }

    val requiredPermissions = remember {
        AndroidCompatHelper.requiredInitialMediaPermissions()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        onPermissionResult()
        if (granted) {
            permissionDenied = false
            onFinishOnboarding()
        } else {
            permissionDenied = true
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onAddSafFolder(uri)
            onFinishOnboarding()
        }
    }

    val atmosphereMood = when {
        step == 1 && permissionDenied -> AtmosphereMood.WARM_SUNSET
        else -> AtmosphereMood.COOL_SKY
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AtmosphericSkyCloudCanvas(
            mood = atmosphereMood,
            cloudStartFraction = if (step == 0) 0.56f else 0.36f,
            solidBottomFloor = true,
            modifier = Modifier.fillMaxSize()
        )

        if (step == 0) {
            PomiCelebrationConfetti(
                intensity = 0.55f,
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = slideInVertically(
                        initialOffsetY = { it / 10 },
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(tween(240, easing = FastOutSlowInEasing)),
                    initialContentExit = slideOutVertically(
                        targetOffsetY = { -it / 14 },
                        animationSpec = tween(180)
                    ) + fadeOut(tween(180))
                )
            },
            label = "welcome_step_transition",
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 540.dp)
        ) { currentStep ->
            if (currentStep == 0) {
                WelcomeStepContent(
                    onGetStarted = {
                        if (hasVideoPermission) {
                            onFinishOnboarding()
                        } else {
                            step = 1
                        }
                    }
                )
            } else {
                PermissionStepContent(
                    permissionDenied = permissionDenied,
                    onRequestPermission = {
                        permissionLauncher.launch(requiredPermissions)
                    },
                    onPickSafFolder = {
                        runCatching { folderPickerLauncher.launch(null) }
                    },
                    onOpenSystemSettings = {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        }
                    },
                    onContinueLater = onFinishOnboarding
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepContent(onGetStarted: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val atmosphere = rememberAtmosphereColors(AtmosphereMood.COOL_SKY)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val companionSize = if (metrics.isCompactHeight) 118.dp else 148.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding + 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top airy sky header + bold centered headline (matches Pomi "Tell Pomi about..." screen)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 4.dp else 10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FazaLogoBadge(size = 28.dp, withCardBackdrop = true)
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = atmosphere.onSkyPrimary
                    )
                }

                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 14.dp else 22.dp))

                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (metrics.isNarrowPhone) 28.sp else 32.sp,
                        lineHeight = if (metrics.isNarrowPhone) 34.sp else 38.sp
                    ),
                    color = atmosphere.onSkyPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = atmosphere.onSkySecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 330.dp)
                )
            }

            // Rising crisp white sheet with companion mascot peeking joyfully over its rim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (metrics.isCompactHeight) 16.dp else 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(
                        width = 1.dp,
                        color = cs.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.72f)
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = companionSize * 0.72f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .background(
                                    color = cs.outlineVariant.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        WelcomeFeatureCard(
                            tone = BentoTone.SKY_BLUE,
                            icon = Icons.Rounded.PlayCircle,
                            title = "Cinema-Grade Media3 Engine",
                            subtitle = "Smooth hardware & software playback."
                        )
                        WelcomeFeatureCard(
                            tone = BentoTone.LAVENDER,
                            icon = Icons.Rounded.Tune,
                            title = "Custom Player Overlays",
                            subtitle = "Position, scale & style every badge."
                        )
                        WelcomeFeatureCard(
                            tone = BentoTone.MINT_TEAL,
                            icon = Icons.Rounded.Timer,
                            title = "Smart Eye-Rest Break",
                            subtitle = "Optional midpoint pause countdown."
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        PomiPrimaryPillButton(
                            text = "Get Started",
                            onClick = onGetStarted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("welcome_get_started_button")
                        )

                        Text(
                            text = "By Gooin India Pvt. Ltd. • Made in India 🇮🇳",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Peeking mascot placed above the sheet edge so paws grip the rim cleanly
                FazaCompanionMascot(
                    mood = CompanionMood.PEEKING,
                    size = companionSize,
                    modifier = Modifier.offset(y = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    tone: BentoTone,
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = rememberBentoPalette(tone)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) palette.container.copy(alpha = 0.72f) else palette.container.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = palette.badgeBg,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.badgeIcon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.onContainer
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.subtitle,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PermissionStepContent(
    permissionDenied: Boolean,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onContinueLater: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val atmosphere = rememberAtmosphereColors(
        if (permissionDenied) AtmosphereMood.WARM_SUNSET else AtmosphereMood.COOL_SKY
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val companionSize = if (metrics.isCompactHeight) 114.dp else 142.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding + 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = atmosphere.onSkyPrimary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(
                        width = 1.dp,
                        color = cs.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.72f)
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = companionSize * 0.72f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .background(
                                    color = cs.outlineVariant.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (permissionDenied) {
                                stringResource(R.string.permission_denied_title)
                            } else {
                                stringResource(R.string.permission_title)
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = BoldHeadingFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (permissionDenied) {
                                stringResource(R.string.permission_denied_desc)
                            } else {
                                stringResource(R.string.permission_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        val privacyPalette = rememberBentoPalette(BentoTone.SAGE_GREEN)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = privacyPalette.container,
                            border = BorderStroke(1.dp, privacyPalette.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                PermissionBullet(
                                    text = "Automatically discovers all device video folders via MediaStore",
                                    tint = privacyPalette.badgeIcon,
                                    textColor = privacyPalette.onContainer
                                )
                                PermissionBullet(
                                    text = "Supports custom folder selection via Storage Access Framework",
                                    tint = privacyPalette.badgeIcon,
                                    textColor = privacyPalette.onContainer
                                )
                                PermissionBullet(
                                    text = "100% offline & private — your videos never leave your device",
                                    tint = privacyPalette.badgeIcon,
                                    textColor = privacyPalette.onContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        PomiPrimaryPillButton(
                            text = if (permissionDenied) "Grant Permission Again" else "Allow Access to All Videos",
                            leadingIcon = if (permissionDenied) Icons.Rounded.Refresh else Icons.Rounded.FolderOpen,
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_video_permission_button")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        PomiSecondaryPillButton(
                            text = "Select Specific Folder (SAF)",
                            leadingIcon = Icons.Rounded.CreateNewFolder,
                            onClick = onPickSafFolder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_saf_folder_button")
                        )

                        if (permissionDenied) {
                            Spacer(modifier = Modifier.height(10.dp))
                            PomiSecondaryPillButton(
                                text = "Open Android App Settings",
                                leadingIcon = Icons.Rounded.Settings,
                                onClick = onOpenSystemSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_app_settings_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        TextButton(
                            onClick = onContinueLater,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("skip_permission_button")
                        ) {
                            Text(
                                text = "Continue to Home",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                FazaCompanionMascot(
                    mood = if (permissionDenied) CompanionMood.WORRIED_PEEK else CompanionMood.PEEKING,
                    size = companionSize,
                    modifier = Modifier.offset(y = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionBullet(
    text: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = textColor
        )
    }
}
