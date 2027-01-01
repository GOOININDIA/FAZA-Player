package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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

@Immutable
data class MeshGlowPalette(
    val glowPrimary: Color,
    val glowSecondary: Color,
    val iconTint: Color,
    val iconContainerLight: Color,
    val pillBg: Color,
    val pillText: Color
)

@Composable
fun rememberMeshGlowPalette(tone: BentoTone): MeshGlowPalette {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    return remember(tone, isDark) {
        if (!isDark) {
            when (tone) {
                BentoTone.ICE_CYAN, BentoTone.SKY_BLUE -> MeshGlowPalette(
                    glowPrimary = Color(0xFF7AE1FF),
                    glowSecondary = Color(0xFFBDF2FF),
                    iconTint = Color(0xFF1477EA),
                    iconContainerLight = Color(0xFFEAF6FF),
                    pillBg = Color(0xFFE9EFF6),
                    pillText = Color(0xFF141C28)
                )
                BentoTone.MINT_TEAL, BentoTone.SAGE_GREEN -> MeshGlowPalette(
                    glowPrimary = Color(0xFF7CF4CF),
                    glowSecondary = Color(0xFFBDFBE7),
                    iconTint = Color(0xFF0A8F6B),
                    iconContainerLight = Color(0xFFE8FBF4),
                    pillBg = Color(0xFFE8F2EF),
                    pillText = Color(0xFF10241F)
                )
                BentoTone.LAVENDER -> MeshGlowPalette(
                    glowPrimary = Color(0xFFC5B4FF),
                    glowSecondary = Color(0xFFE3DBFF),
                    iconTint = Color(0xFF6B3EEA),
                    iconContainerLight = Color(0xFFF3EEFF),
                    pillBg = Color(0xFFEEEBFA),
                    pillText = Color(0xFF1E1733)
                )
                BentoTone.WARM_PEACH, BentoTone.SOFT_ORCHID -> MeshGlowPalette(
                    glowPrimary = Color(0xFFFFBBB3),
                    glowSecondary = Color(0xFFFFE0DC),
                    iconTint = Color(0xFFE05246),
                    iconContainerLight = Color(0xFFFFF0EE),
                    pillBg = Color(0xFFF7ECEB),
                    pillText = Color(0xFF2D1615)
                )
            }
        } else {
            when (tone) {
                BentoTone.ICE_CYAN, BentoTone.SKY_BLUE -> MeshGlowPalette(
                    glowPrimary = Color(0xFF1E78B8).copy(alpha = 0.42f),
                    glowSecondary = Color(0xFF184A78).copy(alpha = 0.25f),
                    iconTint = Color(0xFF79CCFF),
                    iconContainerLight = Color(0xFF1C2D42),
                    pillBg = Color(0xFF212938),
                    pillText = Color(0xFFE8EEF8)
                )
                BentoTone.MINT_TEAL, BentoTone.SAGE_GREEN -> MeshGlowPalette(
                    glowPrimary = Color(0xFF149E7A).copy(alpha = 0.42f),
                    glowSecondary = Color(0xFF135C4C).copy(alpha = 0.25f),
                    iconTint = Color(0xFF72F2CB),
                    iconContainerLight = Color(0xFF17332C),
                    pillBg = Color(0xFF212938),
                    pillText = Color(0xFFE8EEF8)
                )
                BentoTone.LAVENDER -> MeshGlowPalette(
                    glowPrimary = Color(0xFF6948C7).copy(alpha = 0.42f),
                    glowSecondary = Color(0xFF3E2975).copy(alpha = 0.25f),
                    iconTint = Color(0xFFCDBBFF),
                    iconContainerLight = Color(0xFF27213E),
                    pillBg = Color(0xFF212938),
                    pillText = Color(0xFFE8EEF8)
                )
                BentoTone.WARM_PEACH, BentoTone.SOFT_ORCHID -> MeshGlowPalette(
                    glowPrimary = Color(0xFFC7524A).copy(alpha = 0.42f),
                    glowSecondary = Color(0xFF6E2A2A).copy(alpha = 0.25f),
                    iconTint = Color(0xFFFFB2A8),
                    iconContainerLight = Color(0xFF362124),
                    pillBg = Color(0xFF212938),
                    pillText = Color(0xFFE8EEF8)
                )
            }
        }
    }
}

/**
 * Pure Compose Canvas 3D iridescent scalloped cloud-flower emblem with blinking eyes and soft halo,
 * inspired directly by the playful floating mascot in the Clean AI reference design.
 */
@Composable
fun IridescentCloudBlobMascot(
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    eyeTint: Color = Color(0xFF1A202C)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "iridescent_blob")
    val bob by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob_bob"
    )
    val blink by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3900
                1f at 0
                1f at 3350
                0.1f at 3480
                1f at 3640
                1f at 3900
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "blob_blink"
    )

    Canvas(
        modifier = modifier.size(size)
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f + bob.dp.toPx()
        val maxR = minOf(w, h) * 0.45f

        fun buildScallopPath(radius: Float, lobes: Int, amp: Float): Path {
            val path = Path()
            val steps = 110
            for (i in 0..steps) {
                val theta = (2.0 * PI * i / steps).toFloat()
                val r = radius * (1f + amp * cos(lobes * theta))
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            return path
        }

        // 1. Outer translucent frosted lavender-sky scallop ring
        drawPath(
            path = buildScallopPath(maxR * 0.96f, 8, 0.13f),
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC8E2FF).copy(alpha = 0.55f),
                    Color(0xFFDCD8FF).copy(alpha = 0.30f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = maxR
            )
        )

        // 2. Mid volumetric scalloped halo
        drawPath(
            path = buildScallopPath(maxR * 0.80f, 8, 0.12f),
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE7F5FF).copy(alpha = 0.72f),
                    Color(0xFFD4CFFF).copy(alpha = 0.65f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // 3. Crisp bright white-lavender core blob
        drawPath(
            path = buildScallopPath(maxR * 0.64f, 8, 0.11f),
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFF3F8FF),
                    Color(0xFFDFEAFF)
                ),
                center = Offset(cx - maxR * 0.14f, cy - maxR * 0.18f),
                radius = maxR * 0.78f
            )
        )

        // 4. Cute capsule eyes
        val eyeOffsetX = maxR * 0.16f
        val eyeW = maxR * 0.13f
        val eyeH = (maxR * 0.24f * blink).coerceAtLeast(maxR * 0.045f)
        val corner = CornerRadius(eyeW / 2f, eyeW / 2f)

        drawRoundRect(
            color = eyeTint,
            topLeft = Offset(cx - eyeOffsetX - eyeW / 2f, cy - eyeH / 2f),
            size = Size(eyeW, eyeH),
            cornerRadius = corner
        )
        drawRoundRect(
            color = eyeTint,
            topLeft = Offset(cx + eyeOffsetX - eyeW / 2f, cy - eyeH / 2f),
            size = Size(eyeW, eyeH),
            cornerRadius = corner
        )
    }
}

/**
 * Top-right Mint-Aqua glossy capsule badge matching the uploaded screenshot's "PRO" pill.
 */
@Composable
fun IridescentStatusPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val gradient = if (isDark) {
        listOf(Color(0xFF1F5D66), Color(0xFF1D6B57))
    } else {
        listOf(Color(0xFF7BE8EE), Color(0xFF7DF4C6))
    }
    val textColor = if (isDark) Color(0xFFE7FFFA) else Color(0xFF0E1D23)

    val pillShape = RoundedCornerShape(999.dp)
    val borderColor = if (isDark) Color(0xFF5EEAD4).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.78f)

    Row(
        modifier = modifier
            .heightIn(min = if (onClick != null) 48.dp else 34.dp)
            .clip(pillShape)
            .background(Brush.horizontalGradient(gradient))
            .border(width = 1.dp, color = borderColor, shape = pillShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IridescentCloudBlobMascot(
            size = 20.dp,
            eyeTint = Color(0xFF12232B)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Immutable
data class TelemetryPillItem(
    val label: String,
    val value: String,
    val icon: ImageVector
)

/**
 * 3-pill horizontal glance strip matching the "Download / Available / Used" capsules in the uploaded image.
 */
@Composable
fun CompactTelemetryPillRow(
    items: List<TelemetryPillItem>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_telemetry_pill_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDark) cs.surfaceContainerLowest else Color.White,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDark) cs.outlineVariant.copy(alpha = 0.65f) else Color(0xFFE1E8F0)
                ),
                shadowElevation = 0.dp,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) cs.surfaceContainerHigh else Color(0xFFF1F5F9),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (isDark) cs.primary else Color(0xFF111827),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            ),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Luminous full-mesh Mint-Cyan-Sky Hero Card matching the primary card in the left reference screen.
 */
@Composable
fun MeshGradientHeroCard(
    eyebrow: String,
    headlineValue: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val shape = RoundedCornerShape(28.dp)

    val meshColors = if (isDark) {
        listOf(
            Color(0xFF133B37),
            Color(0xFF143554),
            Color(0xFF17274D)
        )
    } else {
        listOf(
            Color(0xFFAEFCE0),
            Color(0xFF93F2FA),
            Color(0xFF8DCEFF)
        )
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val inkPrimary = if (isDark) Color(0xFFF3F8FF) else Color(0xFF0D1520)
    val inkSecondary = if (isDark) Color(0xFFB5CCE4) else Color(0xFF1E374B)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = meshColors,
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0xFF28D6A4).copy(alpha = 0.16f) else Color(0xFFD6FFF0).copy(alpha = 0.58f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.16f, h * 0.20f),
                        radius = maxOf(w, h) * 0.58f
                    ),
                    radius = maxOf(w, h) * 0.58f,
                    center = Offset(w * 0.16f, h * 0.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0xFF56B4FF).copy(alpha = 0.18f) else Color(0xFFD2ECFF).copy(alpha = 0.52f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.84f, h * 0.52f),
                        radius = maxOf(w, h) * 0.52f
                    ),
                    radius = maxOf(w, h) * 0.52f,
                    center = Offset(w * 0.84f, h * 0.52f)
                )
            }
            .border(width = 1.dp, color = borderColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .testTag("home_mesh_hero_card")
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = inkSecondary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                AutoFitText(
                    text = headlineValue,
                    fontFamily = BoldHeadingFontFamily,
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = inkPrimary,
                    minVisualSizeDp = 16.dp,
                    maxLinesWhenWrapped = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = inkSecondary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            IridescentCloudBlobMascot(size = 84.dp)
        }
    }
}

/**
 * Full-bleed atmospheric top mesh banner used on Studio / Explore tabs, matching the right reference screen.
 */
@Composable
fun MeshFeatureHeroBanner(
    title: String,
    badgeLabel: String,
    headlineStat: String,
    promptTitle: String,
    promptSubtitle: String,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                val skyA = if (isDark) Color(0xFF132C4A).copy(alpha = 0.72f) else Color(0xFF9AE7FF).copy(alpha = 0.55f)
                val skyB = if (isDark) Color(0xFF113836).copy(alpha = 0.62f) else Color(0xFFA7F7DF).copy(alpha = 0.48f)
                val skyC = if (isDark) Color(0xFF211C42).copy(alpha = 0.42f) else Color(0xFFD5CCFF).copy(alpha = 0.36f)

                drawCircle(
                    brush = Brush.radialGradient(listOf(skyA, Color.Transparent), Offset(w * 0.2f, h * 0.25f), w * 0.75f),
                    radius = w * 0.75f,
                    center = Offset(w * 0.2f, h * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(skyB, Color.Transparent), Offset(w * 0.85f, h * 0.15f), w * 0.68f),
                    radius = w * 0.68f,
                    center = Offset(w * 0.85f, h * 0.15f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(skyC, Color.Transparent), Offset(w * 0.55f, h * 0.55f), w * 0.60f),
                    radius = w * 0.60f,
                    center = Offset(w * 0.55f, h * 0.55f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.62f to Color.Transparent,
                            1.0f to cs.background
                        )
                    )
                )
            }
            .padding(top = 6.dp, bottom = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AutoFitText(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = BoldHeadingFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground,
                    minVisualSizeDp = 14.dp,
                    maxLinesWhenWrapped = 2,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IridescentStatusPill(label = badgeLabel)
                    if (trailingActions != null) {
                        trailingActions()
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IridescentCloudBlobMascot(size = 86.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AutoFitText(
                        text = headlineStat,
                        fontFamily = BoldHeadingFontFamily,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onBackground,
                        minVisualSizeDp = 14.dp,
                        maxLinesWhenWrapped = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = promptTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = promptSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Signature 2x2 Bento Grid Card matching the Clean AI reference screenshot:
 * crisp pure white/obsidian base with soft diagonal pastel radial mesh bloom anchored in top-right,
 * elevated square white icon tile, top-right diagonal arrow ↗, crisp title/metric, and recessed bottom pill.
 */
@Composable
fun MeshBentoToolCard(
    tone: BentoTone,
    icon: ImageVector,
    title: String,
    subtitle: String,
    bottomPillText: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val mesh = rememberMeshGlowPalette(tone)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "mesh_bento_scale"
    )
    val shape = RoundedCornerShape(24.dp)

    Surface(
        shape = shape,
        color = cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) cs.outlineVariant.copy(alpha = 0.65f) else Color(0xFFE1E8F0)
        ),
        modifier = modifier
            .heightIn(min = 148.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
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
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mesh.glowPrimary.copy(alpha = if (isDark) 0.52f else 0.65f),
                                mesh.glowSecondary.copy(alpha = if (isDark) 0.24f else 0.35f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.90f, h * 0.12f),
                            radius = maxOf(w, h) * 0.78f
                        ),
                        radius = maxOf(w, h) * 0.78f,
                        center = Offset(w * 0.90f, h * 0.12f)
                    )
                }
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) mesh.iconContainerLight else cs.surfaceContainerLowest,
                        border = BorderStroke(
                            width = 1.dp,
                            color = mesh.iconTint.copy(alpha = if (isDark) 0.25f else 0.22f)
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = mesh.iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (onClick != null) {
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = cs.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier
                                .padding(top = 4.dp, end = 2.dp)
                                .size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp
                        ),
                        color = cs.onSurface,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!bottomPillText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = mesh.pillBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bottomPillText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SplineSansMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            ),
                            color = mesh.pillText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
