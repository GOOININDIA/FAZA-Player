package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PhotosSettings
import com.example.data.model.PhotosSortOption
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.BentoTone
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import com.example.util.AndroidCompatHelper
import com.example.util.PhotoAccessLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotosSettingsScreen(
    photosSettings: PhotosSettings,
    photoAccessLevel: PhotoAccessLevel,
    folderCount: Int,
    photoCount: Int,
    onUpdatePhotosSettings: (PhotosSettings) -> Unit,
    onRequestPhotoPermission: () -> Unit,
    onRefreshScan: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accessBadge = when (photoAccessLevel) {
        PhotoAccessLevel.FULL -> "Full"
        PhotoAccessLevel.PARTIAL -> "Limited"
        PhotoAccessLevel.NONE -> "Off"
    }
    val accessSummary = when (photoAccessLevel) {
        PhotoAccessLevel.FULL -> "Full System Access • Auto-syncing all device photo folders"
        PhotoAccessLevel.PARTIAL -> "Selected Photos Only • Manage selection or allow all in Android Settings"
        PhotoAccessLevel.NONE -> "Not Granted • Allow access to scan all device photo folders"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackDenseTiles = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
        ) {
            FreshSubScreenHeader(
                title = "Photos Settings",
                subtitle = "Grid layout, sorting, viewer & system access",
                onBack = onBack,
                backTestTag = "photos_settings_back_button",
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        shadowElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = { onUpdatePhotosSettings(PhotosSettings()) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photos_settings_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset photos settings",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Gallery Overview Hero Card
                item(key = "photos_settings_hero") {
                    val folderWord = if (folderCount == 1) "folder" else "folders"
                    val photoWord = if (photoCount == 1) "photo" else "photos"
                    FreshActionCard(
                        tone = BentoTone.MINT_TEAL,
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "$folderCount $folderWord • $photoCount $photoWord",
                        subtitle = "${photosSettings.gridColumns}-column grid · Sorted by ${photosSettings.sortOption.label}",
                        circularIconBadge = true,
                        trailingBadgeText = accessBadge,
                        showChevron = false,
                        onClick = null
                    )
                }

                // 2. Layout & Grid Section
                item(key = "photos_settings_layout") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Layout & Grid")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "DEFAULT VIEW",
                                        fontFamily = SplineSansMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    AdaptiveSplitOrStack(
                                        shouldStack = stackDenseTiles,
                                        spacing = 10.dp,
                                        first = { tileMod ->
                                            PhotosSettingTile(
                                                label = "Folders",
                                                icon = Icons.Rounded.Folder,
                                                selected = !photosSettings.defaultAllPhotosTab,
                                                onClick = {
                                                    onUpdatePhotosSettings(
                                                        photosSettings.copy(defaultAllPhotosTab = false)
                                                    )
                                                },
                                                testTag = "photos_setting_default_folders",
                                                modifier = tileMod
                                            )
                                        },
                                        second = { tileMod ->
                                            PhotosSettingTile(
                                                label = "All Photos",
                                                icon = Icons.Rounded.PhotoLibrary,
                                                selected = photosSettings.defaultAllPhotosTab,
                                                onClick = {
                                                    onUpdatePhotosSettings(
                                                        photosSettings.copy(defaultAllPhotosTab = true)
                                                    )
                                                },
                                                testTag = "photos_setting_default_all",
                                                modifier = tileMod
                                            )
                                        }
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "PHOTO GRID COLUMNS",
                                        fontFamily = SplineSansMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (stackDenseTiles) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            listOf(2, 3, 4).forEach { cols ->
                                                PhotosSettingTile(
                                                    label = "$cols Columns",
                                                    icon = Icons.Rounded.GridView,
                                                    selected = photosSettings.gridColumns == cols,
                                                    onClick = {
                                                        onUpdatePhotosSettings(
                                                            photosSettings.copy(gridColumns = cols)
                                                        )
                                                    },
                                                    testTag = "photos_setting_grid_$cols",
                                                    modifier = Modifier.widthIn(min = 120.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            listOf(2, 3, 4).forEach { cols ->
                                                PhotosSettingTile(
                                                    label = "$cols Columns",
                                                    icon = Icons.Rounded.GridView,
                                                    selected = photosSettings.gridColumns == cols,
                                                    onClick = {
                                                        onUpdatePhotosSettings(
                                                            photosSettings.copy(gridColumns = cols)
                                                        )
                                                    },
                                                    testTag = "photos_setting_grid_$cols",
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Sorting Section
                item(key = "photos_settings_sorting") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Sort Photos By")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PhotosSortOption.entries.forEach { option ->
                                    val selected = photosSettings.sortOption == option
                                    Surface(
                                        onClick = {
                                            onUpdatePhotosSettings(
                                                photosSettings.copy(sortOption = option)
                                            )
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("photos_sort_${option.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = option.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Display & Viewer Toggles
                item(key = "photos_settings_display") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Display & Viewer")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PhotosSettingToggleRow(
                                    title = "Show Format Badges",
                                    subtitle = "Display PNG, GIF, HEIC & WEBP badges on thumbnails",
                                    checked = photosSettings.showFormatBadges,
                                    onCheckedChange = {
                                        onUpdatePhotosSettings(photosSettings.copy(showFormatBadges = it))
                                    },
                                    testTag = "photos_setting_format_badges_toggle"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                PhotosSettingToggleRow(
                                    title = "Show Folder Photo Count",
                                    subtitle = "Display total photo count under each folder name",
                                    checked = photosSettings.showFolderPhotoCount,
                                    onCheckedChange = {
                                        onUpdatePhotosSettings(photosSettings.copy(showFolderPhotoCount = it))
                                    },
                                    testTag = "photos_setting_folder_count_toggle"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                PhotosSettingToggleRow(
                                    title = "Auto-Show Info in Viewer",
                                    subtitle = "Show resolution, size & date automatically when opening a photo",
                                    checked = photosSettings.autoShowViewerInfo,
                                    onCheckedChange = {
                                        onUpdatePhotosSettings(photosSettings.copy(autoShowViewerInfo = it))
                                    },
                                    testTag = "photos_setting_auto_info_toggle"
                                )
                            }
                        }
                    }
                }

                // 5. System Access & Library Management
                item(key = "photos_settings_system_access") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "System Access & Library")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "SYSTEM PHOTO ACCESS",
                                        fontFamily = SplineSansMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = accessSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AdaptiveSplitOrStack(
                                    shouldStack = stackDenseTiles,
                                    spacing = 10.dp,
                                    first = { btnMod ->
                                        if (photoAccessLevel != PhotoAccessLevel.FULL) {
                                            Button(
                                                onClick = onRequestPhotoPermission,
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = btnMod
                                                    .heightIn(min = 48.dp)
                                                    .testTag("photos_settings_allow_all_button")
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (photoAccessLevel == PhotoAccessLevel.PARTIAL) {
                                                            R.string.photos_manage_selected_action
                                                        } else {
                                                            R.string.photos_grant_action
                                                        }
                                                    ),
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = onRefreshScan,
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = btnMod
                                                    .heightIn(min = 48.dp)
                                                    .testTag("photos_settings_rescan_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Rescan All",
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    second = { btnMod ->
                                        OutlinedButton(
                                            onClick = { AndroidCompatHelper.openAppSystemSettings(context) },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = btnMod
                                                .heightIn(min = 48.dp)
                                                .testTag("photos_settings_system_settings_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.photos_system_settings_action),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "photos_settings_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PhotosSettingTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 160),
        label = "photos_tile_bg_$label"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 160),
        label = "photos_tile_content_$label"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .tabPopScale(selected = selected)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhotosSettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(durationMillis = 140),
        label = "photos_toggle_track_$title"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 140),
        label = "photos_toggle_thumb_$title"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "photos_toggle_offset_$title"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .semantics {
                stateDescription = if (checked) "On" else "Off"
            }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
