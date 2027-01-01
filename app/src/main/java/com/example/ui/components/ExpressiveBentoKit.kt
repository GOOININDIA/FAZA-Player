package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Harmonious Material 3 Expressive tonal palettes for Bento cards.
 * Each tone automatically adapts between soft luminous pastels in Light Mode
 * and deep, calm tinted slate surfaces in Dark Mode.
 */
enum class BentoTone {
    SKY_BLUE,
    LAVENDER,
    ICE_CYAN,
    WARM_PEACH,
    MINT_TEAL,
    SOFT_ORCHID,
    SAGE_GREEN
}

/**
 * Organic decorative silhouette shapes inspired by Material 3 Expressive surfaces.
 */
enum class BentoOrganicShape {
    SCALLOP_FLOWER,
    CLOUD_CLOVER,
    SOFT_HEXAGON,
    SQUIRCLE_BLOB,
    PEBBLE_WAVE
}

@Immutable
data class BentoPalette(
    val container: Color,
    val onContainer: Color,
    val subtitle: Color,
    val badgeBg: Color,
    val badgeIcon: Color,
    val watermark: Color,
    val pillBg: Color,
    val pillText: Color,
    val border: Color
)

@Composable
fun rememberBentoPalette(tone: BentoTone): BentoPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(tone, isDark) {
        if (!isDark) {
            when (tone) {
                BentoTone.SKY_BLUE -> BentoPalette(
                    container = Color(0xFFE7F1FF),
                    onContainer = Color(0xFF0E3766),
                    subtitle = Color(0xFF1E4C80).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF145299),
                    watermark = Color(0xFF145299).copy(alpha = 0.08f),
                    pillBg = Color(0xFF145299),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF145299).copy(alpha = 0.09f)
                )
                BentoTone.LAVENDER -> BentoPalette(
                    container = Color(0xFFF1E7FF),
                    onContainer = Color(0xFF3F1A75),
                    subtitle = Color(0xFF522A8A).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF5D27AD),
                    watermark = Color(0xFF5D27AD).copy(alpha = 0.08f),
                    pillBg = Color(0xFF5D27AD),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF5D27AD).copy(alpha = 0.09f)
                )
                BentoTone.ICE_CYAN -> BentoPalette(
                    container = Color(0xFFE1F6FF),
                    onContainer = Color(0xFF084257),
                    subtitle = Color(0xFF15576E).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF0B6280),
                    watermark = Color(0xFF0B6280).copy(alpha = 0.08f),
                    pillBg = Color(0xFF0B6280),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF0B6280).copy(alpha = 0.09f)
                )
                BentoTone.WARM_PEACH -> BentoPalette(
                    container = Color(0xFFFFEFE0),
                    onContainer = Color(0xFF5F3208),
                    subtitle = Color(0xFF784516).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF9C510B),
                    watermark = Color(0xFF9C510B).copy(alpha = 0.08f),
                    pillBg = Color(0xFF8F4909),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF8F4909).copy(alpha = 0.09f)
                )
                BentoTone.MINT_TEAL -> BentoPalette(
                    container = Color(0xFFDFF7F2),
                    onContainer = Color(0xFF044A3D),
                    subtitle = Color(0xFF136153).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF0B6E5C),
                    watermark = Color(0xFF0B6E5C).copy(alpha = 0.08f),
                    pillBg = Color(0xFF0B6E5C),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF0B6E5C).copy(alpha = 0.09f)
                )
                BentoTone.SOFT_ORCHID -> BentoPalette(
                    container = Color(0xFFFDE6EF),
                    onContainer = Color(0xFF6B1034),
                    subtitle = Color(0xFF822248).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFFA61648),
                    watermark = Color(0xFFA61648).copy(alpha = 0.08f),
                    pillBg = Color(0xFFA61648),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFFA61648).copy(alpha = 0.09f)
                )
                BentoTone.SAGE_GREEN -> BentoPalette(
                    container = Color(0xFFE2F8EA),
                    onContainer = Color(0xFF114D27),
                    subtitle = Color(0xFF206138).copy(alpha = 0.80f),
                    badgeBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
                    badgeIcon = Color(0xFF167038),
                    watermark = Color(0xFF167038).copy(alpha = 0.08f),
                    pillBg = Color(0xFF167038),
                    pillText = Color(0xFFFFFFFF),
                    border = Color(0xFF167038).copy(alpha = 0.09f)
                )
            }
        } else {
            when (tone) {
                BentoTone.SKY_BLUE -> BentoPalette(
                    container = Color(0xFF142136),
                    onContainer = Color(0xFFDCEBFF),
                    subtitle = Color(0xFF9EBAE6),
                    badgeBg = Color(0xFF1E3252),
                    badgeIcon = Color(0xFFBAD8FF),
                    watermark = Color(0xFFDCEBFF).copy(alpha = 0.07f),
                    pillBg = Color(0xFF9AC3FF),
                    pillText = Color(0xFF082245),
                    border = Color(0xFF2C4770).copy(alpha = 0.48f)
                )
                BentoTone.LAVENDER -> BentoPalette(
                    container = Color(0xFF201833),
                    onContainer = Color(0xFFEDE0FF),
                    subtitle = Color(0xFFBDA6E6),
                    badgeBg = Color(0xFF30234C),
                    badgeIcon = Color(0xFFDEC9FF),
                    watermark = Color(0xFFEDE0FF).copy(alpha = 0.07f),
                    pillBg = Color(0xFFD6BAFF),
                    pillText = Color(0xFF28124C),
                    border = Color(0xFF47356E).copy(alpha = 0.48f)
                )
                BentoTone.ICE_CYAN -> BentoPalette(
                    container = Color(0xFF10242E),
                    onContainer = Color(0xFFD0F3FF),
                    subtitle = Color(0xFF92CADE),
                    badgeBg = Color(0xFF183847),
                    badgeIcon = Color(0xFFB3EAFF),
                    watermark = Color(0xFFD0F3FF).copy(alpha = 0.07f),
                    pillBg = Color(0xFF95DFFA),
                    pillText = Color(0xFF062938),
                    border = Color(0xFF265468).copy(alpha = 0.48f)
                )
                BentoTone.WARM_PEACH -> BentoPalette(
                    container = Color(0xFF2B1D13),
                    onContainer = Color(0xFFFDE6CE),
                    subtitle = Color(0xFFD8B08B),
                    badgeBg = Color(0xFF422C1C),
                    badgeIcon = Color(0xFFFAD4AD),
                    watermark = Color(0xFFFDE6CE).copy(alpha = 0.07f),
                    pillBg = Color(0xFFF7C799),
                    pillText = Color(0xFF3A1D06),
                    border = Color(0xFF61422A).copy(alpha = 0.48f)
                )
                BentoTone.MINT_TEAL -> BentoPalette(
                    container = Color(0xFF102623),
                    onContainer = Color(0xFFC8F7EE),
                    subtitle = Color(0xFF8CCEC2),
                    badgeBg = Color(0xFF183D37),
                    badgeIcon = Color(0xFFA8EDE1),
                    watermark = Color(0xFFC8F7EE).copy(alpha = 0.07f),
                    pillBg = Color(0xFF85DEC7),
                    pillText = Color(0xFF00362B),
                    border = Color(0xFF245C52).copy(alpha = 0.48f)
                )
                BentoTone.SOFT_ORCHID -> BentoPalette(
                    container = Color(0xFF2E1621),
                    onContainer = Color(0xFFFFDAE5),
                    subtitle = Color(0xFFE0A5B7),
                    badgeBg = Color(0xFF472132),
                    badgeIcon = Color(0xFFFFB5C7),
                    watermark = Color(0xFFFFDAE5).copy(alpha = 0.07f),
                    pillBg = Color(0xFFFFB2C4),
                    pillText = Color(0xFF5D0020),
                    border = Color(0xFF663147).copy(alpha = 0.48f)
                )
                BentoTone.SAGE_GREEN -> BentoPalette(
                    container = Color(0xFF12271B),
                    onContainer = Color(0xFFCCF7DA),
                    subtitle = Color(0xFF93CFA7),
                    badgeBg = Color(0xFF1C3D29),
                    badgeIcon = Color(0xFFB0EDBF),
                    watermark = Color(0xFFCCF7DA).copy(alpha = 0.07f),
                    pillBg = Color(0xFF9EE8B7),
                    pillText = Color(0xFF0A2E17),
                    border = Color(0xFF2B5E3D).copy(alpha = 0.48f)
                )
            }
        }
    }
}

/**
 * Computes Material 3 Expressive segmented grouped card corners (26.dp outer, 6.dp inner).
 */
fun expressiveGroupedItemShape(index: Int, totalCount: Int): RoundedCornerShape {
    if (totalCount <= 1) return RoundedCornerShape(26.dp)
    return when (index) {
        0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        totalCount - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

/**
 * Atmospheric Pomi-inspired top sky-to-cream-horizon gradient wash with soft cloud curves —
 * brings calm, playful daylight polish across main tabs and sub-screens in both Light and Dark mode.
 */
@Composable
fun ExpressiveAmbientHeaderBackdrop(
    modifier: Modifier = Modifier,
    tone: BentoTone? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val mesh = rememberMeshGlowPalette(tone ?: BentoTone.ICE_CYAN)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mesh.glowPrimary.copy(alpha = if (isDark) 0.34f else 0.40f),
                            mesh.glowSecondary.copy(alpha = if (isDark) 0.14f else 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.84f, h * 0.14f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.84f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mesh.glowSecondary.copy(alpha = if (isDark) 0.22f else 0.32f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.18f, h * 0.08f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f,
                    center = Offset(w * 0.18f, h * 0.08f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.48f to Color.Transparent,
                            1.0f to cs.background
                        )
                    )
                )
            }
    )
}

/**
 * Subtle, flicker-free staggered entrance for flagship cards & sections.
 * Plays smoothly once per composition lifecycle using critically-damped motion so scrolling back never flashes.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var hasAnimated by rememberSaveable { mutableStateOf(false) }
    val alphaAnim = remember { Animatable(if (hasAnimated) 1f else 0f) }
    val offsetAnim = remember { Animatable(if (hasAnimated) 0f else 10f) }
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        if (hasAnimated) {
            alphaAnim.snapTo(1f)
            offsetAnim.snapTo(0f)
            return@LaunchedEffect
        }
        val staggerMs = (index.coerceIn(0, 5) * 24L)
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        }
        launch {
            offsetAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        hasAnimated = true
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = with(density) { offsetAnim.value.dp.toPx() }
        }
    ) {
        content()
    }
}

/**
 * Draws a crisp, vector-smooth organic silhouette shape using polar harmonics.
 */
@Composable
fun OrganicShapeBackdrop(
    shape: BentoOrganicShape,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(size.width, size.height) / 2f

        val (lobes, amplitude, phase) = when (shape) {
            BentoOrganicShape.SCALLOP_FLOWER -> Triple(8, 0.11f, 0f)
            BentoOrganicShape.CLOUD_CLOVER -> Triple(4, 0.14f, (PI / 4.0).toFloat())
            BentoOrganicShape.SOFT_HEXAGON -> Triple(6, 0.06f, (PI / 6.0).toFloat())
            BentoOrganicShape.SQUIRCLE_BLOB -> Triple(4, 0.08f, 0f)
            BentoOrganicShape.PEBBLE_WAVE -> Triple(5, 0.10f, 0.35f)
        }

        val steps = 96
        val path = Path()
        val baseRadius = maxR / (1f + amplitude)
        for (i in 0..steps) {
            val theta = (2.0 * PI * i / steps).toFloat()
            val r = baseRadius * (1f + amplitude * cos(lobes * theta + phase))
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color)
    }
}

/**
 * Expressive organic medallion holding an icon (matches scalloped/clover/hexagon card icons).
 */
@Composable
fun ExpressiveIconBadge(
    icon: ImageVector,
    shape: BentoOrganicShape,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 23.dp,
    contentDescription: String? = null
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        OrganicShapeBackdrop(
            shape = shape,
            color = containerColor,
            modifier = Modifier.fillMaxSize()
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Tactile spring-animated Material 3 Expressive Bento Card with organic corner watermark.
 */
@Composable
fun ExpressiveBentoCard(
    tone: BentoTone,
    organicShape: BentoOrganicShape,
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgePillText: String? = null,
    watermarkSize: Dp = 128.dp,
    watermarkOffsetX: Dp = 22.dp,
    watermarkOffsetY: Dp = 24.dp,
    cardCornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    extraBottomContent: (@Composable ColumnScope.(BentoPalette) -> Unit)? = null
) {
    val palette = rememberBentoPalette(tone)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bento_card_press_scale"
    )

    val cardShape = RoundedCornerShape(cardCornerRadius)
    val badgeShape = when (organicShape) {
        BentoOrganicShape.SCALLOP_FLOWER, BentoOrganicShape.SOFT_HEXAGON -> RoundedCornerShape(14.dp)
        else -> CircleShape
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = cardShape,
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle oversized icon watermark matching FreshActionCard aesthetic
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.watermark,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(watermarkSize)
                    .offset(x = watermarkOffsetX, y = watermarkOffsetY)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = badgeShape,
                        color = palette.badgeBg,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.badgeIcon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (!badgePillText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.pillBg
                        ) {
                            Text(
                                text = badgePillText,
                                fontFamily = SplineSansMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.pillText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AutoFitText(
                        text = title,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        color = palette.onContainer,
                        minVisualSizeDp = 10.dp,
                        maxLinesWhenWrapped = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.subtitle,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (extraBottomContent != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        extraBottomContent(palette)
                    }
                }
            }
        }
    }
}

/**
 * Fresh & Clean horizontal interactive tonal card (inspired by modern Play Store / M3 Expressive UI):
 * crisp pastel/jewel surface, oversized soft icon watermark in bottom-right, elevated white/tinted icon badge,
 * optional status dot or trailing pill badge, trailing chevron, and optional bottom content row.
 */
@Composable
fun FreshActionCard(
    tone: BentoTone,
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    circularIconBadge: Boolean = true,
    showStatusDot: Boolean = false,
    statusDotColor: Color = MaterialTheme.colorScheme.primary,
    trailingBadgeText: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    bottomContent: (@Composable ColumnScope.(BentoPalette) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val palette = rememberBentoPalette(tone)
    val mesh = rememberMeshGlowPalette(tone)
    val isDark = cs.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fresh_card_press_scale"
    )
    val cardShape = RoundedCornerShape(24.dp)
    val badgeShape = RoundedCornerShape(14.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = cardShape,
        color = cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) cs.outlineVariant.copy(alpha = 0.65f) else Color(0xFFE1E8F0)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mesh.glowPrimary.copy(alpha = if (isDark) 0.38f else 0.48f),
                                mesh.glowSecondary.copy(alpha = if (isDark) 0.16f else 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.90f, h * 0.18f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.90f, h * 0.18f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Surface(
                        shape = badgeShape,
                        color = if (isDark) mesh.iconContainerLight else cs.surfaceContainerLowest,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = mesh.iconTint.copy(alpha = if (isDark) 0.25f else 0.22f)
                        ),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = mesh.iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AutoFitText(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                minVisualSizeDp = 10.dp,
                                maxLinesWhenWrapped = 2,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (showStatusDot) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusDotColor)
                                )
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!trailingBadgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = mesh.pillBg
                        ) {
                            AutoFitText(
                                text = trailingBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = mesh.pillText,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (showChevron) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = cs.onSurface.copy(alpha = 0.65f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (bottomContent != null) {
                    bottomContent(palette)
                }
            }
        }
    }
}

/**
 * Shared Fresh & Clean mono pill badge matching Settings' version badge.
 */
@Composable
fun FreshMonoBadge(
    text: String,
    modifier: Modifier = Modifier,
    accented: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (accented) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (accented) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = modifier
    ) {
        AutoFitText(
            text = text,
            fontFamily = SplineSansMonoFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accented) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            minVisualSizeDp = 7.5.dp,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

/**
 * Shared Fresh & Clean section header matching SettingsScreen ("Appearance & Playback", "Privacy & Security").
 */
@Composable
fun FreshSectionLabel(
    title: String,
    modifier: Modifier = Modifier
) {
    AutoFitText(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = BoldHeadingFontFamily,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        minVisualSizeDp = 8.dp,
        maxLinesWhenWrapped = 2,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    )
}

/**
 * Shared Fresh & Clean elevated crisp container card (26.dp rounded, surfaceContainerLowest, 1.dp hairline border).
 */
@Composable
fun FreshCardSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        shape = shape,
        color = cs.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) cs.outlineVariant.copy(alpha = 0.72f) else Color(0xFFE1E8F0)
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Shared Fresh & Clean sub-screen top bar with crisp circular back button, bold Mulish title,
 * clean subtitle, optional mono pill badge, and optional trailing actions.
 */
@Composable
fun FreshSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String? = null,
    badgeText: String? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .then(if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                ),
                shadowElevation = 0.dp,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            AutoFitText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = BoldHeadingFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                minVisualSizeDp = 11.dp,
                maxLinesWhenWrapped = 2,
                modifier = Modifier.fillMaxWidth()
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (!badgeText.isNullOrBlank()) {
            FreshMonoBadge(
                text = badgeText,
                modifier = Modifier.widthIn(max = 96.dp)
            )
        }

        if (trailingContent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = trailingContent
            )
        }
    }
}

/**
 * Play Store-grade Fresh & Clean empty-state card with luminous tonal canvas, oversized soft icon watermark,
 * elevated icon medallion, and generous whitespace.
 */
@Composable
fun ExpressiveEmptyStateCard(
    tone: BentoTone,
    organicShape: BentoOrganicShape,
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    actions: @Composable ColumnScope.(BentoPalette) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val palette = rememberBentoPalette(tone)
    val leftPalette = rememberBentoPalette(BentoTone.WARM_PEACH)
    val rightPalette = rememberBentoPalette(BentoTone.ICE_CYAN)
    val frameBorder = if (isDark) cs.surfaceContainerHighest else Color.White

    val infiniteTransition = rememberInfiniteTransition(label = "empty_state_float")
    val floatOffsetDp by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_icon_bob"
    )

    val skyAtmo = rememberAtmosphereColors(
        if (tone == BentoTone.WARM_PEACH) AtmosphereMood.WARM_SUNSET else AtmosphereMood.COOL_SKY
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Signature Fanned 3-Card Stack over soft atmospheric cloud aura
        Box(
            modifier = Modifier
                .width(248.dp)
                .height(182.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            skyAtmo.skyMid.copy(alpha = if (isDark) 0.22f else 0.28f),
                            skyAtmo.horizonGlow.copy(alpha = if (isDark) 0.10f else 0.20f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.52f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.52f)
                )
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = leftPalette.container,
                border = BorderStroke(3.dp, frameBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(width = 102.dp, height = 132.dp)
                    .offset(x = (-52).dp, y = (-4).dp)
                    .graphicsLayer { rotationZ = -11f }
                    .zIndex(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(leftPalette.badgeBg, leftPalette.container)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = leftPalette.badgeIcon.copy(alpha = 0.45f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = rightPalette.container,
                border = BorderStroke(3.dp, frameBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(width = 102.dp, height = 132.dp)
                    .offset(x = 52.dp, y = (-3).dp)
                    .graphicsLayer { rotationZ = 10f }
                    .zIndex(2f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(rightPalette.badgeBg, rightPalette.container)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = rightPalette.badgeIcon.copy(alpha = 0.45f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.primary,
                border = BorderStroke(3.5.dp, frameBorder),
                modifier = Modifier
                    .size(width = 118.dp, height = 150.dp)
                    .offset(y = 8.dp + floatOffsetDp.dp)
                    .zIndex(3f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(cs.primary, cs.primary.copy(alpha = 0.80f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.onPrimary.copy(alpha = 0.18f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!badgeLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.badgeBg,
                border = BorderStroke(1.dp, palette.border)
            ) {
                AutoFitText(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onContainer,
                    minVisualSizeDp = 8.dp,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        AutoFitText(
            text = title,
            fontFamily = BoldHeadingFontFamily,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            color = cs.onBackground,
            textAlign = TextAlign.Center,
            minVisualSizeDp = 12.dp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            ),
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        actions(palette)
    }
}

/**
 * Tactile spring pop-up animation applied to any tab pill/button whenever it is tapped or selected.
 * Gives an instant bouncy pop-up lift and scale settle without firing on initial composition.
 */
fun Modifier.tabPopScale(
    selected: Boolean,
    tapPulseCount: Int = 0
): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val liftDp = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    LaunchedEffect(selected, tapPulseCount) {
        if (!hasInitialized) {
            hasInitialized = true
            return@LaunchedEffect
        }
        if (selected || tapPulseCount > 0) {
            scale.snapTo(0.95f)
            liftDp.snapTo(-1.5f)
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                liftDp.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        translationY = with(density) { liftDp.value.dp.toPx() }
    }
}

/**
 * Smooth, critically-damped ContentTransform for switching tabs or opening tab panels:
 * gentle scale-in and subtle vertical glide with zero bounce overshoot.
 */
fun tabPopUpContentTransform(): ContentTransform {
    return ContentTransform(
        targetContentEnter = scaleIn(
            initialScale = 0.97f,
            transformOrigin = TransformOrigin(0.5f, 0.48f),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + slideInVertically(
            initialOffsetY = { fullHeight -> (fullHeight * 0.025f).toInt().coerceIn(8, 24) },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
        ),
        initialContentExit = scaleOut(
            targetScale = 0.985f,
            transformOrigin = TransformOrigin(0.5f, 0.48f),
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
        ),
        sizeTransform = SizeTransform(clip = false)
    )
}

/**
 * Reusable smooth transition container for switching between inner tabs in any screen.
 */
@Composable
fun <T> TabPopUpContent(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "tab_pop_up_content",
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = { tabPopUpContentTransform() },
        label = label
    ) { state ->
        content(state)
    }
}

/**
 * Smooth, rock-steady screen transition for opening or switching full-screen destinations & sub-tabs.
 */
@Composable
fun <T> ScreenPopUpContent(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "screen_pop_up_content",
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            ContentTransform(
                targetContentEnter = scaleIn(
                    initialScale = 0.975f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + slideInVertically(
                    initialOffsetY = { fullHeight -> (fullHeight * 0.025f).toInt().coerceIn(10, 28) },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ),
                initialContentExit = scaleOut(
                    targetScale = 0.99f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing)
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing)
                ),
                sizeTransform = SizeTransform(clip = false)
            )
        },
        label = label
    ) { state ->
        content(state)
    }
}
