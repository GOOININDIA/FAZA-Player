package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.ui.FazaAiCloudEmblem
import com.example.data.model.ChannelLogoStyle
import java.io.File

/**
 * Shared renderer for the Channel watermark icon supporting the default FAZA logo,
 * the optional animated iridescent cloud emblem, and a user-selected custom PNG.
 */
@Composable
fun ChannelLogoGraphic(
    logoStyle: ChannelLogoStyle,
    customIconFile: File?,
    iconSize: Dp,
    contentDescription: String,
    trimDefaultLogoMargin: Boolean = false,
    modifier: Modifier = Modifier
) {
    when {
        logoStyle == ChannelLogoStyle.IRIDESCENT_CLOUD -> {
            FazaAiCloudEmblem(
                size = iconSize,
                isThinking = false,
                showParticles = iconSize >= 24.dp,
                onClick = null,
                modifier = modifier
            )
        }
        logoStyle == ChannelLogoStyle.CUSTOM_PNG && customIconFile != null -> {
            AsyncImage(
                model = customIconFile,
                contentDescription = contentDescription,
                modifier = modifier.size(iconSize),
                contentScale = ContentScale.Fit
            )
        }
        trimDefaultLogoMargin -> {
            // Trim the transparent outer margin baked into faza_logo.png while preserving exact artwork
            Box(
                modifier = modifier
                    .size(iconSize * 0.62f)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.faza_logo),
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .requiredSize(iconSize)
                        .offset(x = iconSize * 0.025f, y = -iconSize * 0.04f),
                    contentScale = ContentScale.Fit
                )
            }
        }
        else -> {
            Image(
                painter = painterResource(id = R.drawable.faza_logo),
                contentDescription = contentDescription,
                modifier = modifier.size(iconSize),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/**
 * Optional 3-way Channel Logo style selector (FAZA Logo, animated Iridescent Cloud Emblem,
 * or Custom PNG) designed with >= 48.dp touch targets and responsive wrapping.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelLogoStyleSelector(
    selectedStyle: ChannelLogoStyle,
    customIconFile: File?,
    enabled: Boolean,
    onSelectDefault: () -> Unit,
    onSelectCloudEmblem: () -> Unit,
    onSelectCustomPng: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.channel_logo_style_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Text(
                text = stringResource(R.string.channel_logo_style_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChannelLogoOptionChip(
                label = stringResource(R.string.channel_logo_default),
                selected = selectedStyle == ChannelLogoStyle.DEFAULT_LOGO,
                enabled = enabled,
                isDark = isDark,
                testTag = "channel_logo_style_default_logo",
                onClick = onSelectDefault,
                leading = {
                    Image(
                        painter = painterResource(id = R.drawable.faza_logo),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            )

            ChannelLogoOptionChip(
                label = stringResource(R.string.channel_logo_cloud_emblem),
                selected = selectedStyle == ChannelLogoStyle.IRIDESCENT_CLOUD,
                enabled = enabled,
                isDark = isDark,
                testTag = "channel_logo_style_iridescent_cloud",
                onClick = onSelectCloudEmblem,
                leading = {
                    FazaAiCloudEmblem(
                        size = 22.dp,
                        isThinking = false,
                        showParticles = false,
                        onClick = null
                    )
                }
            )

            ChannelLogoOptionChip(
                label = stringResource(R.string.channel_logo_custom_png),
                selected = selectedStyle == ChannelLogoStyle.CUSTOM_PNG && customIconFile != null,
                enabled = enabled,
                isDark = isDark,
                testTag = "channel_logo_style_custom_png",
                onClick = onSelectCustomPng,
                leading = {
                    if (customIconFile != null) {
                        AsyncImage(
                            model = customIconFile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = if (selectedStyle == ChannelLogoStyle.CUSTOM_PNG) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun ChannelLogoOptionChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            cs.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.88f)
        } else {
            cs.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = if (isDark) 0.50f else 0.70f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leading()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
