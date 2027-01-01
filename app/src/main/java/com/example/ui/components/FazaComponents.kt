package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import java.io.File
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.example.R
import com.example.data.model.MainTab
import com.example.data.model.RunningTimeTheme
import com.example.data.model.ThemeMode
import com.example.ui.theme.FazaPlayerTheme
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale

object FazaImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            val appCtx = context.applicationContext
            instance ?: ImageLoader.Builder(appCtx)
                .components {
                    add(VideoFrameDecoder.Factory())
                }
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(appCtx.cacheDir, "faza_thumb_cache"))
                        .maxSizeBytes(120L * 1024L * 1024L)
                        .build()
                }
                .allowRgb565(true)
                .respectCacheHeaders(false)
                .crossfade(150)
                .build()
                .also { instance = it }
        }
    }

    fun trimMemory(level: Int) {
        val loader = instance ?: return
        runCatching {
            val cache = loader.memoryCache ?: return
            if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                cache.clear()
            } else {
                cache.trimMemory(level)
            }
        }
    }
}

@Composable
fun FazaLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    withCardBackdrop: Boolean = true
) {
    if (withCardBackdrop) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            ),
            shadowElevation = 0.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.faza_logo),
                contentDescription = "FAZA Player Official Icon",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.12f),
                contentScale = ContentScale.Fit
            )
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.faza_logo),
            contentDescription = "FAZA Player Official Icon",
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun VideoThumbnail(
    uriString: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = if (uriString.isNullOrBlank()) contentDescription else null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )

        if (!uriString.isNullOrBlank()) {
            val request = remember(context, uriString) {
                val cacheKey = "vthumb_${uriString.hashCode()}_${uriString.length}"
                ImageRequest.Builder(context)
                    .data(Uri.parse(uriString))
                    .videoFrameMillis(1500)
                    .size(320, 200)
                    .precision(Precision.INEXACT)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(150)
                    .build()
            }

            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

enum class BottomBarSize {
    Default,
    Small
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    selectionProgress: Float = selectedTab.ordinal.toFloat(),
    size: BottomBarSize = BottomBarSize.Default,
    onQuickActionClick: (() -> Unit)? = null
) {
    val tabs = MainTab.entries
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val isSmall = size == BottomBarSize.Small
    val maxIndex = (tabs.size - 1).toFloat()
    val dragStepPx = with(density) { (if (isSmall) 44.dp else 56.dp).toPx() }.coerceAtLeast(1f)

    // Runtime half-screen reference dimensions for Small variant
    val runtimeHalfScreenWidth = (configuration.screenWidthDp * 0.5f).dp
    val runtimeHalfScreenHeight = (configuration.screenHeightDp * 0.5f).dp

    var isDraggingBar by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(selectedTab.ordinal.toFloat()) }

    val activeIndex = if (isDraggingBar) {
        dragProgress.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedTab.ordinal
    }

    val capsuleShape = RoundedCornerShape(999.dp)
    val capsuleBaseColor = if (isDark) {
        Color(0xFF171D2B)
    } else {
        Color(0xFFF6F8FC)
    }
    val capsuleSheenBrush = remember(colorScheme, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                if (isDark) Color(0xFF1E2537) else Color.White,
                capsuleBaseColor
            )
        )
    }
    val capsuleBorderBrush = remember(colorScheme, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD7E0EC),
                colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.90f)
            )
        )
    }
    val activePillBrush = remember(isDark) {
        if (isDark) {
            Brush.horizontalGradient(
                listOf(Color(0xFF2DC5A2), Color(0xFF339EEA))
            )
        } else {
            Brush.horizontalGradient(
                listOf(Color(0xFF93F8D4), Color(0xFF88DFFA))
            )
        }
    }
    val activePillBorder = if (isDark) {
        Color(0xFF7DF4D8).copy(alpha = 0.42f)
    } else {
        Color(0xFF3CC2A6).copy(alpha = 0.55f)
    }
    val activeContentColor = if (isDark) Color(0xFFF6FBFF) else Color(0xFF0E1620)
    val inactiveIconColor = if (isDark) Color(0xFF9AA4BA) else Color(0xFF4A5366)

    // Subtle spring pulse for the gliding pill & newly selected icon
    val activeIconPulse = remember { Animatable(1f) }
    val pillPopScale = remember { Animatable(1f) }
    var didMount by remember { mutableStateOf(false) }

    LaunchedEffect(activeIndex) {
        if (!didMount) {
            didMount = true
            return@LaunchedEffect
        }
        activeIconPulse.snapTo(0.84f)
        pillPopScale.snapTo(0.95f)
        activeIconPulse.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.56f,
                stiffness = Spring.StiffnessMedium
            )
        )
    }
    LaunchedEffect(activeIndex) {
        if (!didMount) return@LaunchedEffect
        pillPopScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.64f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val capsuleDragScale by animateFloatAsState(
        targetValue = if (isDraggingBar) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "floating_nav_drag_scale"
    )

    val pillSpring = spring<Dp>(
        dampingRatio = 0.76f,
        stiffness = Spring.StiffnessMediumLow
    )
    val dragSnap = tween<Dp>(durationMillis = 0)

    val containerModifier = if (isSmall) {
        modifier
            .fillMaxWidth(0.5f)
            .fillMaxHeight(0.5f)
            .testTag("floating_bottom_nav_bar_container")
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    } else {
        modifier
            .fillMaxWidth()
            .testTag("floating_bottom_nav_bar_container")
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    }

    BoxWithConstraints(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        val effectiveContainerWidth = if (isSmall && runtimeHalfScreenWidth > 0.dp) {
            minOf(maxWidth, runtimeHalfScreenWidth)
        } else {
            maxWidth
        }
        val effectiveContainerHeight = if (isSmall && runtimeHalfScreenHeight > 0.dp) {
            minOf(maxHeight, runtimeHalfScreenHeight)
        } else {
            maxHeight
        }

        val maxBarWidth = if (onQuickActionClick != null && !isSmall) 292.dp else 316.dp
        val outerHorizontalPad = when {
            isSmall -> if (effectiveContainerWidth < 260.dp) 0.dp else 6.dp
            maxWidth < 340.dp -> 0.dp
            else -> 4.dp
        }
        val cappedCapsuleMaxWidth = (effectiveContainerWidth - outerHorizontalPad * 2)
            .coerceAtLeast(0.dp)
            .coerceAtMost(maxBarWidth)

        // Proportional scale factor for Small relative to the compact capsule & container height
        val scaleFactor = if (isSmall) {
            val widthRatio = cappedCapsuleMaxWidth / maxBarWidth
            val heightRatio = effectiveContainerHeight / 360.dp
            minOf(widthRatio, heightRatio).coerceIn(0.72f, 1.0f)
        } else {
            1.0f
        }

        val capsuleInnerPadH = if (isSmall) (5f * scaleFactor).dp.coerceAtLeast(3.dp) else 6.dp
        val capsuleInnerPadV = if (isSmall) (5f * scaleFactor).dp.coerceAtLeast(3.dp) else 5.dp
        val visualPillHeight = 46.dp * scaleFactor
        val visualCapsuleHeight = visualPillHeight + capsuleInnerPadV * 2
        val touchTargetSize = 48.dp
        val iconSize = if (isSmall) (19f * scaleFactor).dp.coerceAtLeast(16.dp) else 21.dp
        val labelFontSize = if (isSmall) 11.5.sp else 13.5.sp
        val gap = if (isSmall) (3f * scaleFactor).dp.coerceAtLeast(2.dp) else 4.dp
        val labelSpacing = if (isSmall) 4.dp else 6.dp
        val activeRowPadH = if (isSmall) 6.dp else 10.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = outerHorizontalPad),
            horizontalArrangement = if (onQuickActionClick != null && !isSmall) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .then(
                    if (onQuickActionClick != null && !isSmall) {
                        Modifier.weight(1f, fill = false).widthIn(max = maxBarWidth)
                    } else {
                        Modifier.widthIn(max = maxBarWidth).fillMaxWidth()
                    }
                )
                .heightIn(min = touchTargetSize)
                .graphicsLayer {
                    scaleX = capsuleDragScale
                    scaleY = capsuleDragScale
                }
                .pointerInput(selectedTab, dragStepPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDraggingBar = true
                            dragProgress = selectedTab.ordinal.toFloat()
                        },
                        onDragEnd = {
                            val targetIdx = dragProgress.roundToInt().coerceIn(0, tabs.lastIndex)
                            isDraggingBar = false
                            if (targetIdx != selectedTab.ordinal) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelectTab(tabs[targetIdx])
                        },
                        onDragCancel = {
                            isDraggingBar = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragProgress = (dragProgress + (dragAmount / dragStepPx))
                                .coerceIn(0f, maxIndex)
                        }
                    )
                }
                .testTag("floating_bottom_nav_bar")
        ) {
            // Compact floating pill container with clean border and subtle glass sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(visualCapsuleHeight.coerceAtLeast(visualPillHeight))
                    .clip(capsuleShape)
                    .background(color = capsuleBaseColor, shape = capsuleShape)
                    .background(brush = capsuleSheenBrush, shape = capsuleShape)
                    .border(width = 1.dp, brush = capsuleBorderBrush, shape = capsuleShape)
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = capsuleInnerPadH)
            ) {
                val totalGaps = gap * (tabs.size - 1)
                val usableWidth = (maxWidth - totalGaps).coerceAtLeast(0.dp)
                val activeWeight = when {
                    isSmall && maxWidth < 220.dp -> 2.35f
                    maxWidth < 280.dp -> 2.05f
                    else -> 2.25f
                }
                val totalWeight = activeWeight + (tabs.size - 1).toFloat()

                val targetActiveWidth = if (totalWeight > 0f) {
                    (usableWidth * (activeWeight / totalWeight)).coerceAtLeast(0.dp)
                } else 0.dp
                val targetInactiveWidth = if (totalWeight > 0f) {
                    (usableWidth * (1f / totalWeight)).coerceAtLeast(0.dp)
                } else 0.dp

                val indicatorPosition = if (isDraggingBar) dragProgress else activeIndex.toFloat()
                val targetIndicatorOffsetX = (targetInactiveWidth + gap) * indicatorPosition

                val animatedIndicatorX by animateDpAsState(
                    targetValue = targetIndicatorOffsetX,
                    animationSpec = if (isDraggingBar) dragSnap else pillSpring,
                    label = "floating_nav_pill_x"
                )
                val animatedIndicatorWidth by animateDpAsState(
                    targetValue = targetActiveWidth,
                    animationSpec = if (isDraggingBar) dragSnap else pillSpring,
                    label = "floating_nav_pill_width"
                )

                // Luminous Mint-Aqua-Cyan gliding active pill behind icon + label
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            IntOffset(
                                x = with(density) { animatedIndicatorX.roundToPx() },
                                y = 0
                            )
                        }
                        .width(animatedIndicatorWidth.coerceAtLeast(0.dp))
                        .height(visualPillHeight)
                        .graphicsLayer {
                            scaleY = pillPopScale.value
                            scaleX = 1f + (1f - pillPopScale.value) * 0.14f
                        }
                        .clip(capsuleShape)
                        .background(brush = activePillBrush, shape = capsuleShape)
                        .border(width = 0.85.dp, color = activePillBorder, shape = capsuleShape)
                )

                val slotWidths = tabs.mapIndexed { index, tab ->
                    val isActive = index == activeIndex
                    val slotWidth by animateDpAsState(
                        targetValue = if (isActive) targetActiveWidth else targetInactiveWidth,
                        animationSpec = if (isDraggingBar) dragSnap else pillSpring,
                        label = "floating_nav_slot_w_${tab.name}"
                    )
                    slotWidth.coerceAtLeast(0.dp)
                }

                // Store ideal vs clamped horizontal offset per slot so visual icons stay centered
                // over the gliding pill even when scaled touch targets expand to 48.dp minimum.
                val slotVisualOffsetsPx = remember(tabs.size) { IntArray(tabs.size) }

                Layout(
                    modifier = Modifier.fillMaxWidth(),
                    content = {
                        tabs.forEachIndexed { index, tab ->
                            val isActive = index == activeIndex

                            val activeIcon = when (tab) {
                                MainTab.HOME -> Icons.Rounded.Home
                                MainTab.WORK -> Icons.Rounded.Work
                                MainTab.ME -> Icons.Rounded.Person
                                MainTab.SETTING -> Icons.Rounded.Settings
                            }
                            val inactiveIcon = when (tab) {
                                MainTab.HOME -> Icons.Outlined.Home
                                MainTab.WORK -> Icons.Outlined.WorkOutline
                                MainTab.ME -> Icons.Outlined.Person
                                MainTab.SETTING -> Icons.Outlined.Settings
                            }

                            val iconTint by animateColorAsState(
                                targetValue = if (isActive) activeContentColor else inactiveIconColor,
                                animationSpec = tween(durationMillis = 160),
                                label = "nav_tab_icon_${tab.name}"
                            )

                            val tabLabel = stringResource(tab.labelRes)
                            val useBoundedCapsule = isActive || !isSmall

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .let { if (useBoundedCapsule) it.clip(capsuleShape) else it }
                                    .semantics { selected = isActive }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = androidx.compose.material3.ripple(
                                            bounded = useBoundedCapsule,
                                            radius = if (useBoundedCapsule) Dp.Unspecified else 24.dp,
                                            color = if (isActive) {
                                                activeContentColor.copy(alpha = 0.20f)
                                            } else {
                                                colorScheme.primary.copy(alpha = 0.18f)
                                            }
                                        ),
                                        role = Role.Tab,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tab)
                                        }
                                    )
                                    .testTag("nav_tab_${tab.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .offset {
                                            IntOffset(x = slotVisualOffsetsPx[index], y = 0)
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(
                                            horizontal = if (isActive) activeRowPadH else 0.dp
                                        )
                                    ) {
                                        AnimatedContent(
                                            targetState = isActive,
                                            transitionSpec = {
                                                (fadeIn(tween(150)) + scaleIn(
                                                    initialScale = 0.78f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.62f,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )) togetherWith (fadeOut(tween(100)) + scaleOut(targetScale = 0.84f))
                                            },
                                            label = "nav_icon_crossfade_${tab.name}"
                                        ) { active ->
                                            Icon(
                                                imageVector = if (active) activeIcon else inactiveIcon,
                                                contentDescription = tabLabel,
                                                tint = iconTint,
                                                modifier = Modifier
                                                    .size(iconSize)
                                                    .graphicsLayer {
                                                        val s = if (active) activeIconPulse.value else 1f
                                                        scaleX = s
                                                        scaleY = s
                                                    }
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = isActive,
                                            enter = fadeIn(animationSpec = tween(180)) +
                                                expandHorizontally(
                                                    animationSpec = spring(
                                                        dampingRatio = 0.74f,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    expandFrom = Alignment.Start
                                                ),
                                            exit = fadeOut(animationSpec = tween(90)) +
                                                shrinkHorizontally(
                                                    animationSpec = tween(130),
                                                    shrinkTowards = Alignment.Start
                                                )
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(modifier = Modifier.width(labelSpacing))
                                                AutoFitText(
                                                    text = tabLabel,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = OutfitFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = labelFontSize,
                                                        letterSpacing = 0.1.sp
                                                    ),
                                                    color = activeContentColor,
                                                    minVisualSizeDp = if (isSmall) 11.dp else 9.dp,
                                                    minFontSize = if (isSmall) 11.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                                                    allowWrapFallback = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { measurables, constraints ->
                    val minTouchPx = touchTargetSize.roundToPx()
                    val gapPx = gap.roundToPx()
                    val layoutWidthPx = if (constraints.hasBoundedWidth) {
                        constraints.maxWidth
                    } else {
                        (slotWidths.sumOf { it.roundToPx() } + gapPx * (tabs.size - 1)).coerceAtLeast(minTouchPx)
                    }
                    val layoutHeightPx = maxOf(
                        minTouchPx,
                        (visualCapsuleHeight.roundToPx()).coerceAtLeast(minTouchPx)
                    )

                    val slotWidthsPx = slotWidths.map { it.roundToPx() }
                    val placeables = measurables.mapIndexed { index, measurable ->
                        val touchW = maxOf(slotWidthsPx[index], minTouchPx).coerceAtMost(layoutWidthPx.coerceAtLeast(minTouchPx))
                        measurable.measure(
                            Constraints.fixed(
                                width = touchW,
                                height = layoutHeightPx
                            )
                        )
                    }

                    var cursorPx = 0
                    val placements = placeables.mapIndexed { index, placeable ->
                        val visualW = slotWidthsPx[index]
                        val centerPx = cursorPx + visualW / 2
                        val idealX = centerPx - placeable.width / 2
                        val maxX = (layoutWidthPx - placeable.width).coerceAtLeast(0)
                        val clampedX = idealX.coerceIn(0, maxX)
                        slotVisualOffsetsPx[index] = idealX - clampedX
                        cursorPx += visualW + gapPx
                        clampedX
                    }

                    layout(layoutWidthPx, layoutHeightPx) {
                        placeables.forEachIndexed { index, placeable ->
                            placeable.placeRelative(
                                x = placements[index],
                                y = (layoutHeightPx - placeable.height) / 2
                            )
                        }
                    }
                }
            }
        }
        if (onQuickActionClick != null && !isSmall) {
            Spacer(modifier = Modifier.width(12.dp))
            val fabBg = if (isDark) colorScheme.primary else Color(0xFF14161D)
            val fabFg = if (isDark) colorScheme.onPrimary else Color.White
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickActionClick()
                },
                shape = CircleShape,
                color = fabBg,
                contentColor = fabFg,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFD7E0EC)
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(visualCapsuleHeight.coerceAtLeast(54.dp))
                    .testTag("floating_quick_action_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Quick Actions",
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
        }
    }
}

@Preview(name = "Bottom Bar Default - Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun FloatingBottomNavBarPhoneDefaultPreview() {
    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            FloatingBottomNavBar(
                selectedTab = MainTab.WORK,
                onSelectTab = {},
                size = BottomBarSize.Default,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Preview(name = "Bottom Bar Small - Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun FloatingBottomNavBarPhoneSmallPreview() {
    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            FloatingBottomNavBar(
                selectedTab = MainTab.WORK,
                onSelectTab = {},
                size = BottomBarSize.Small,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Preview(name = "Bottom Bar Default - Tablet", widthDp = 840, heightDp = 1000, showBackground = true)
@Composable
private fun FloatingBottomNavBarTabletDefaultPreview() {
    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            FloatingBottomNavBar(
                selectedTab = MainTab.WORK,
                onSelectTab = {},
                size = BottomBarSize.Default,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Preview(name = "Bottom Bar Small - Tablet", widthDp = 840, heightDp = 1000, showBackground = true)
@Composable
private fun FloatingBottomNavBarTabletSmallPreview() {
    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            FloatingBottomNavBar(
                selectedTab = MainTab.WORK,
                onSelectTab = {},
                size = BottomBarSize.Small,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (checked) cs.primaryContainer else cs.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            AutoFitText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                minVisualSizeDp = 9.5.dp,
                modifier = Modifier.fillMaxWidth()
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                null
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = cs.surfaceContainerHighest,
                uncheckedThumbColor = cs.outline,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

fun extractMediaTitleAndFormat(displayName: String, mimeType: String? = null): Pair<String, String?> {
    val trimmed = displayName.trim()
    val dotIndex = trimmed.lastIndexOf('.')
    val extFromName = if (dotIndex in 1 until trimmed.lastIndex) {
        trimmed.substring(dotIndex + 1).uppercase(Locale.US)
    } else {
        null
    }
    val validExts = setOf("MKV", "MP4", "WEBM", "MOV", "AVI", "M4V", "3GP", "TS", "FLV", "WMV", "MP3", "FLAC", "M4A", "WAV", "OGG", "AAC")
    val ext = when {
        extFromName != null && extFromName in validExts -> extFromName
        mimeType != null && mimeType.contains("matroska", ignoreCase = true) -> "MKV"
        mimeType != null && mimeType.contains("mp4", ignoreCase = true) -> "MP4"
        mimeType != null && mimeType.contains("webm", ignoreCase = true) -> "WEBM"
        mimeType != null && mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
        else -> null
    }
    val cleanTitle = if (extFromName != null && extFromName in validExts) {
        trimmed.substring(0, dotIndex)
    } else {
        trimmed
    }
    return cleanTitle to ext
}

fun formatDuration(durationMs: Long, alwaysShowHours: Boolean = false): String {
    if (durationMs <= 0L) return if (alwaysShowHours) "00:00:00" else "00:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L || alwaysShowHours) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatRunningTime(
    theme: RunningTimeTheme,
    currentPositionMs: Long,
    durationMs: Long
): String {
    val safePos = currentPositionMs.coerceAtLeast(0L)
    if (durationMs <= 0L) {
        return formatDuration(safePos)
    }
    val clampedPos = safePos.coerceAtMost(durationMs)
    val remainingMs = (durationMs - clampedPos).coerceAtLeast(0L)
    val showHours = durationMs >= 3_600_000L
    val elapsed = formatDuration(clampedPos, showHours)
    val remaining = formatDuration(remainingMs, showHours)
    val total = formatDuration(durationMs, showHours)

    return when (theme) {
        RunningTimeTheme.ELAPSED_TOTAL -> "$elapsed / $total"
        RunningTimeTheme.ELAPSED_ONLY -> elapsed
        RunningTimeTheme.REMAINING_ONLY -> "-$remaining"
        RunningTimeTheme.REMAINING_TOTAL -> "-$remaining/$total"
        RunningTimeTheme.ELAPSED_REMAINING -> "-$elapsed/-$remaining"
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

fun openExternalUrl(context: Context, url: String) {
    com.example.browser.engine.DefaultBrowserHelper.openUrl(context, url)
}

fun openEmailIntent(context: Context, email: String, subject: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No email app found on this device.", Toast.LENGTH_SHORT).show()
    }
}
