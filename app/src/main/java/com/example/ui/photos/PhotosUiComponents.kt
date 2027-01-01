package com.example.ui.photos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PhotosSortOption
import com.example.ui.components.AutoFitText
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PhotosAccentLinkDark
import com.example.ui.theme.PhotosAccentLinkLight
import com.example.ui.theme.PhotosBgBottomDark
import com.example.ui.theme.PhotosBgBottomLight
import com.example.ui.theme.PhotosBgMidDark
import com.example.ui.theme.PhotosBgMidLight
import com.example.ui.theme.PhotosBgTopDark
import com.example.ui.theme.PhotosBgTopLight
import com.example.ui.theme.PhotosBorderDark
import com.example.ui.theme.PhotosBorderLight
import com.example.ui.theme.PhotosCardDark
import com.example.ui.theme.PhotosCardLight
import com.example.ui.theme.PhotosCardSolidDark
import com.example.ui.theme.PhotosCardSolidLight
import com.example.ui.theme.PhotosChipBgDark
import com.example.ui.theme.PhotosChipBgLight
import com.example.ui.theme.PhotosCollageBadgeBg
import com.example.ui.theme.PhotosCollagePink
import com.example.ui.theme.PhotosDateCardDark
import com.example.ui.theme.PhotosDateCardLight
import com.example.ui.theme.PhotosDuplicateBadgeBg
import com.example.ui.theme.PhotosDuplicateGreen
import com.example.ui.theme.PhotosInkPrimaryDark
import com.example.ui.theme.PhotosInkPrimaryLight
import com.example.ui.theme.PhotosInkSecondaryDark
import com.example.ui.theme.PhotosInkSecondaryLight
import com.example.ui.theme.PhotosMorePanelDark
import com.example.ui.theme.PhotosMorePanelLight
import com.example.ui.theme.PhotosNavActiveBlack
import com.example.ui.theme.PhotosNavActiveWhite
import com.example.ui.theme.PhotosSettingsBadgeBg
import com.example.ui.theme.PhotosSettingsIndigo
import com.example.ui.theme.PhotosVideoBadgeBg
import com.example.ui.theme.PhotosVideoBlue
import kotlin.math.abs
import kotlin.math.roundToInt

enum class PhotosTab(val label: String) {
    ALBUMS("Albums"),
    PHOTOS("Photos"),
    MORE("More")
}

@Immutable
data class PhotosPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val card: Color,
    val cardSolid: Color,
    val dateCard: Color,
    val morePanel: Color,
    val chipBg: Color,
    val border: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val accentLink: Color,
    val navShellBg: Color,
    val navActivePill: Color,
    val navActiveContent: Color,
    val navInactiveIcon: Color
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to bgTop,
                0.45f to bgMid,
                1.0f to bgBottom
            )
        )
}

@Composable
fun rememberPhotosPalette(): PhotosPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            PhotosPalette(
                isDark = true,
                bgTop = PhotosBgTopDark,
                bgMid = PhotosBgMidDark,
                bgBottom = PhotosBgBottomDark,
                card = PhotosCardDark,
                cardSolid = PhotosCardSolidDark,
                dateCard = PhotosDateCardDark,
                morePanel = PhotosMorePanelDark,
                chipBg = PhotosChipBgDark,
                border = PhotosBorderDark,
                inkPrimary = PhotosInkPrimaryDark,
                inkSecondary = PhotosInkSecondaryDark,
                accentLink = PhotosAccentLinkDark,
                navShellBg = PhotosCardSolidDark.copy(alpha = 0.90f),
                navActivePill = Color.White,
                navActiveContent = PhotosNavActiveBlack,
                navInactiveIcon = PhotosInkPrimaryDark.copy(alpha = 0.78f)
            )
        } else {
            PhotosPalette(
                isDark = false,
                bgTop = PhotosBgTopLight,
                bgMid = PhotosBgMidLight,
                bgBottom = PhotosBgBottomLight,
                card = PhotosCardLight,
                cardSolid = PhotosCardSolidLight,
                dateCard = PhotosDateCardLight,
                morePanel = PhotosMorePanelLight,
                chipBg = PhotosChipBgLight,
                border = PhotosBorderLight,
                inkPrimary = PhotosInkPrimaryLight,
                inkSecondary = PhotosInkSecondaryLight,
                accentLink = PhotosAccentLinkLight,
                navShellBg = Color.White.copy(alpha = 0.88f),
                navActivePill = PhotosNavActiveBlack,
                navActiveContent = PhotosNavActiveWhite,
                navInactiveIcon = PhotosInkPrimaryLight.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
fun PhotosTopBar(
    title: String,
    palette: PhotosPalette,
    showLayoutToggle: Boolean = false,
    isMasonryLayout: Boolean = true,
    onToggleLayout: () -> Unit = {},
    showFilter: Boolean = true,
    onFilterClick: () -> Unit = {},
    showSettings: Boolean = false,
    onSettingsClick: () -> Unit = {},
    isMenuBack: Boolean = false,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(if (isMenuBack) "photos_back_button" else "photos_menu_button")
        ) {
            Icon(
                imageVector = if (isMenuBack) Icons.Rounded.Close else Icons.Rounded.Menu,
                contentDescription = if (isMenuBack) "Close album" else "Open menu",
                tint = palette.inkPrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        AutoFitText(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = com.example.ui.theme.BoldHeadingFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.2).sp
            ),
            color = palette.inkPrimary,
            minVisualSizeDp = 12.dp,
            modifier = Modifier.weight(1f)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showLayoutToggle) {
                PhotosCircularAction(
                    icon = if (isMasonryLayout) Icons.Rounded.Tune else Icons.Rounded.ViewQuilt,
                    contentDescription = if (isMasonryLayout) "Switch to 3-column grid" else "Switch to masonry grid",
                    palette = palette,
                    testTag = "photos_grid_toggle_button",
                    onClick = onToggleLayout
                )
            }
            if (showFilter) {
                PhotosCircularAction(
                    icon = Icons.Rounded.FilterList,
                    contentDescription = "Sort and filter photos",
                    palette = palette,
                    testTag = "photos_filter_button",
                    onClick = onFilterClick
                )
            }
            if (showSettings) {
                PhotosCircularAction(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Photos settings",
                    palette = palette,
                    testTag = "photos_settings_button",
                    onClick = onSettingsClick
                )
            }
        }
    }
}

@Composable
private fun PhotosCircularAction(
    icon: ImageVector,
    contentDescription: String,
    palette: PhotosPalette,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.chipBg,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.55f else 0.9f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PhotosShortcutRow(
    palette: PhotosPalette,
    onVideoClick: () -> Unit,
    onCollageClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PhotosShortcutCard(
            label = "Video",
            icon = Icons.Rounded.Videocam,
            iconBg = PhotosVideoBlue,
            iconTint = Color.White,
            haloColor = PhotosVideoBadgeBg,
            palette = palette,
            testTag = "photos_shortcut_video",
            modifier = Modifier.weight(1f),
            onClick = onVideoClick
        )
        PhotosShortcutCard(
            label = "Collage Photo",
            icon = Icons.Rounded.AutoAwesomeMosaic,
            iconBg = PhotosCollagePink,
            iconTint = Color.White,
            haloColor = PhotosCollageBadgeBg,
            palette = palette,
            testTag = "photos_shortcut_collage",
            modifier = Modifier.weight(1f),
            onClick = onCollageClick
        )
        PhotosShortcutCard(
            label = "Duplicate Photo",
            icon = Icons.Rounded.ContentCopy,
            iconBg = PhotosDuplicateGreen,
            iconTint = Color.White,
            haloColor = PhotosDuplicateBadgeBg,
            palette = palette,
            testTag = "photos_shortcut_duplicate",
            modifier = Modifier.weight(1f),
            onClick = onDuplicateClick
        )
    }
}

@Composable
private fun PhotosShortcutCard(
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    haloColor: Color,
    palette: PhotosPalette,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "shortcut_scale_$label"
    )
    val shape = RoundedCornerShape(20.dp)

    Surface(
        shape = shape,
        color = palette.card,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.6f else 0.95f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 90.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = iconBg.copy(alpha = 0.16f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (palette.isDark) iconBg.copy(alpha = 0.22f) else haloColor),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp
                ),
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
                minVisualSizeDp = 7.5.dp,
                allowWrapFallback = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PhotosBottomNavBar(
    selectedTab: PhotosTab,
    palette: PhotosPalette,
    onSelectTab: (PhotosTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = PhotosTab.entries
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(999.dp)
    val activeIdx = selectedTab.ordinal

    val animatedIndex by animateFloatAsState(
        targetValue = activeIdx.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "photos_nav_index"
    )

    Surface(
        color = colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("photos_floating_bottom_nav")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.HorizontalDivider(
                thickness = 0.8.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.65f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                ) {
                    val slotWidth = maxWidth / tabs.size
                    val pillWidth = 60.dp.coerceAtMost(slotWidth - 8.dp)
                    val pillHeight = 32.dp
                    val indicatorOffsetX = (slotWidth * animatedIndex) + ((slotWidth - pillWidth) / 2f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 6.dp)
                            .offset {
                                IntOffset(
                                    x = with(density) { indicatorOffsetX.roundToPx() },
                                    y = 0
                                )
                            }
                            .width(pillWidth)
                            .height(pillHeight)
                            .clip(pillShape)
                            .background(colorScheme.primaryContainer)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isActive = index == activeIdx
                            val icon = when (tab) {
                                PhotosTab.ALBUMS -> if (isActive) Icons.Rounded.Folder else Icons.Outlined.Folder
                                PhotosTab.PHOTOS -> if (isActive) Icons.Rounded.Collections else Icons.Outlined.Collections
                                PhotosTab.MORE -> if (isActive) Icons.Rounded.CenterFocusWeak else Icons.Outlined.CenterFocusWeak
                            }
                            val iconTint by animateColorAsState(
                                targetValue = if (isActive) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                animationSpec = tween(160),
                                label = "photos_nav_tint_${tab.name}"
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (isActive) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                animationSpec = tween(160),
                                label = "photos_nav_label_${tab.name}"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 60.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .semantics { selected = isActive }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(
                                            bounded = true,
                                            color = colorScheme.primary.copy(alpha = 0.16f)
                                        ),
                                        role = Role.Tab,
                                        onClick = {
                                            if (!isActive) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onSelectTab(tab)
                                        }
                                    )
                                    .padding(top = 6.dp, bottom = 6.dp, start = 2.dp, end = 2.dp)
                                    .testTag("photos_nav_${tab.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(pillWidth)
                                        .height(pillHeight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                AutoFitText(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.1.sp
                                    ),
                                    color = labelColor,
                                    minVisualSizeDp = 9.dp,
                                    allowWrapFallback = false,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotosMoreMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    badgeHalo: Color,
    palette: PhotosPalette,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = palette.card,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.55f else 0.92f)),
        shadowElevation = if (palette.isDark) 1.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (palette.isDark) iconBg.copy(alpha = 0.22f) else badgeHalo),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkPrimary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.5.sp
                    ),
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PhotosMoreDefaultSettingsBadge(
    palette: PhotosPalette,
    onClick: () -> Unit
) {
    PhotosMoreMenuCard(
        title = "Setting",
        subtitle = "Allow To Change Your Functionality",
        icon = Icons.Rounded.Settings,
        iconBg = PhotosSettingsIndigo,
        badgeHalo = PhotosSettingsBadgeBg,
        palette = palette,
        testTag = "photos_more_settings",
        onClick = onClick
    )
}

@Composable
fun PhotosMoreDuplicateCard(
    palette: PhotosPalette,
    onClick: () -> Unit
) {
    PhotosMoreMenuCard(
        title = "Duplicate & Similar Photos",
        subtitle = "It's Photos Have No differences as They are Same Photo",
        icon = Icons.Rounded.ContentCopy,
        iconBg = PhotosDuplicateGreen,
        badgeHalo = PhotosDuplicateBadgeBg,
        palette = palette,
        testTag = "photos_more_duplicate",
        onClick = onClick
    )
}

@Composable
fun PhotosMoreCollageCard(
    palette: PhotosPalette,
    onClick: () -> Unit
) {
    PhotosMoreMenuCard(
        title = "Make Collage Photo",
        subtitle = "A composite Photos by Joining a Number of other Photos",
        icon = Icons.Rounded.AutoAwesomeMosaic,
        iconBg = PhotosCollagePink,
        badgeHalo = PhotosCollageBadgeBg,
        palette = palette,
        testTag = "photos_more_collage",
        onClick = onClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosFilterSheet(
    palette: PhotosPalette,
    currentSort: PhotosSortOption,
    isMasonryLayout: Boolean,
    onSelectSort: (PhotosSortOption) -> Unit,
    onToggleMasonryLayout: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onEnterSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.cardSolid
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sort & Filter",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
            PhotosSortOption.entries.forEach { option ->
                val selected = option == currentSort
                Surface(
                    onClick = {
                        onSelectSort(option)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) palette.navActivePill.copy(alpha = 0.08f) else palette.card,
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.navActivePill.copy(alpha = 0.45f) else palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("photos_quick_sort_${option.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

            Text(
                text = "Album Layout",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.inkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LayoutChoiceChip(
                    label = "Masonry",
                    icon = Icons.Rounded.ViewQuilt,
                    selected = isMasonryLayout,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onToggleMasonryLayout(true)
                        onDismiss()
                    }
                )
                LayoutChoiceChip(
                    label = "3-Column",
                    icon = Icons.Rounded.GridView,
                    selected = !isMasonryLayout,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onToggleMasonryLayout(false)
                        onDismiss()
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LayoutChoiceChip(
                    label = "Search",
                    icon = Icons.Rounded.Search,
                    selected = false,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenSearch()
                    }
                )
                LayoutChoiceChip(
                    label = "Select",
                    icon = Icons.Rounded.Checklist,
                    selected = false,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onEnterSelection()
                    }
                )
            }
        }
    }
}

@Composable
private fun LayoutChoiceChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: PhotosPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.navActivePill else palette.card,
        border = BorderStroke(1.dp, if (selected) palette.navActivePill else palette.border),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.navActiveContent else palette.inkPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (selected) palette.navActiveContent else palette.inkPrimary,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosMenuSheet(
    palette: PhotosPalette,
    albumCount: Int,
    photoCount: Int,
    onPickPhotos: () -> Unit,
    onAddFolder: () -> Unit,
    onRescan: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToFaza: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.cardSolid
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "FAZA Photos",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
            Text(
                text = "$albumCount folders • $photoCount images",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))

            MenuActionRow(Icons.Rounded.Search, "Search Photos", palette, "photos_search_toggle_button") {
                onDismiss(); onOpenSearch()
            }
            MenuActionRow(Icons.Rounded.AddPhotoAlternate, "Pick Photos", palette, "photos_pick_button") {
                onDismiss(); onPickPhotos()
            }
            MenuActionRow(Icons.Rounded.CreateNewFolder, "Add Folder (SAF)", palette, "photos_add_folder_button") {
                onDismiss(); onAddFolder()
            }
            MenuActionRow(Icons.Rounded.Refresh, "Rescan Gallery", palette, "photos_rescan_button") {
                onDismiss(); onRescan()
            }
            MenuActionRow(Icons.Rounded.Settings, "Photos Settings", palette, "photos_menu_settings") {
                onDismiss(); onOpenSettings()
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
            MenuActionRow(Icons.Rounded.Home, "Back to FAZA", palette, "photos_back_button") {
                onDismiss(); onBackToFaza()
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    palette: PhotosPalette,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.inkPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
