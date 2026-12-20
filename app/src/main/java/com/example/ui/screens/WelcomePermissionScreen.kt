package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveIconBadge
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.OrganicShapeBackdrop
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = step,
            label = "welcome_step_transition",
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val emblemSize = if (metrics.isCompactHeight) 68.dp else 92.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding + 4.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 6.dp else 16.dp))
                FazaLogoBadge(size = emblemSize, withCardBackdrop = true)
                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 14.dp else 22.dp))
                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                WelcomeFeatureCard(
                    tone = BentoTone.SKY_BLUE,
                    organicShape = BentoOrganicShape.SCALLOP_FLOWER,
                    icon = Icons.Rounded.PlayCircle,
                    title = "Cinema-Grade Media3 Engine",
                    subtitle = "Smooth hardware & software decoding with automatic format compatibility."
                )
                Spacer(modifier = Modifier.height(12.dp))
                WelcomeFeatureCard(
                    tone = BentoTone.LAVENDER,
                    organicShape = BentoOrganicShape.CLOUD_CLOVER,
                    icon = Icons.Rounded.Tune,
                    title = "Customizable Permanent Overlays",
                    subtitle = "Position, angle, scale, and style Now Playing, Channel, Running Time, and Next Up."
                )
                Spacer(modifier = Modifier.height(12.dp))
                WelcomeFeatureCard(
                    tone = BentoTone.MINT_TEAL,
                    organicShape = BentoOrganicShape.SOFT_HEXAGON,
                    icon = Icons.Rounded.Timer,
                    title = "Smart 10-Second Eye-Rest Break",
                    subtitle = "Optional midpoint pause countdown that resumes from the exact millisecond."
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("welcome_get_started_button"),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "By Gooin India Pvt. Ltd. • Made in India 🇮🇳",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    tone: BentoTone,
    organicShape: BentoOrganicShape,
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = rememberBentoPalette(tone)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OrganicShapeBackdrop(
                shape = organicShape,
                color = palette.watermark,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(94.dp)
                    .padding(top = 12.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    icon = icon,
                    shape = organicShape,
                    containerColor = palette.badgeBg,
                    iconTint = palette.badgeIcon,
                    size = 46.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onContainer
                    )
                    Spacer(modifier = Modifier.height(3.dp))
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
}

@Composable
private fun PermissionStepContent(
    permissionDenied: Boolean,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onContinueLater: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val emblemSize = if (metrics.isCompactHeight) 68.dp else 92.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding + 4.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 8.dp else 20.dp))
                val emblemPalette = rememberBentoPalette(
                    if (permissionDenied) BentoTone.WARM_PEACH else BentoTone.SKY_BLUE
                )
                ExpressiveIconBadge(
                    icon = if (permissionDenied) Icons.Rounded.WarningAmber else Icons.Rounded.FolderOpen,
                    shape = BentoOrganicShape.SCALLOP_FLOWER,
                    containerColor = emblemPalette.container,
                    iconTint = emblemPalette.badgeIcon,
                    size = emblemSize,
                    iconSize = if (metrics.isCompactHeight) 32.dp else 42.dp,
                    contentDescription = "Video access permission"
                )

                Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 14.dp else 22.dp))
                Text(
                    text = if (permissionDenied) {
                        stringResource(R.string.permission_denied_title)
                    } else {
                        stringResource(R.string.permission_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (permissionDenied) {
                        stringResource(R.string.permission_denied_desc)
                    } else {
                        stringResource(R.string.permission_desc)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))
                val privacyPalette = rememberBentoPalette(BentoTone.SAGE_GREEN)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = privacyPalette.container,
                    border = BorderStroke(1.dp, privacyPalette.border)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        PermissionBullet(
                            text = "Automatically scans all authorized device video & photo folders via Android MediaStore",
                            tint = privacyPalette.badgeIcon,
                            textColor = privacyPalette.onContainer
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PermissionBullet(
                            text = "Supports Storage Access Framework (SAF) to add any custom folder & subfolders",
                            tint = privacyPalette.badgeIcon,
                            textColor = privacyPalette.onContainer
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PermissionBullet(
                            text = "100% private — your videos never leave your device",
                            tint = privacyPalette.badgeIcon,
                            textColor = privacyPalette.onContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("grant_video_permission_button"),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = if (permissionDenied) Icons.Rounded.Refresh else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (permissionDenied) "Grant Permission Again" else "Allow Access to All Videos",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onPickSafFolder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("select_saf_folder_button"),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Select Specific Folder (SAF)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (permissionDenied) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenSystemSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_app_settings_button"),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Android App Settings")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onContinueLater,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("skip_permission_button")
                ) {
                    Text(
                        text = "Continue to Home",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionBullet(
    text: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
            style = MaterialTheme.typography.bodyMedium,
            color = textColor
        )
    }
}
