package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.MaterialYouEmojiTone
import com.example.ui.theme.OutfitFontFamily
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val FAZA_CRAZY_MATERIAL_YOU_EMOJIS: List<String> = listOf(
    "🤪", "😎", "🤩", "🔥",
    "🎧", "🎬", "⚡", "🦊",
    "👾", "🚀", "🎵", "🐱",
    "🐼", "🌟", "💜", "🎮"
)

@Immutable
data class MaterialYouEmojiColors(
    val containerStart: Color,
    val containerEnd: Color,
    val motifTint: Color,
    val ringStart: Color,
    val ringEnd: Color,
    val swatchFill: Color,
    val shapeSurface: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val ink: Color,
    val highlight: Color
)

@Composable
fun rememberMaterialYouEmojiColors(tone: MaterialYouEmojiTone): MaterialYouEmojiColors {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    return remember(
        tone,
        isDark,
        colorScheme.primary,
        colorScheme.primaryContainer,
        colorScheme.secondaryContainer,
        colorScheme.tertiaryContainer,
        colorScheme.tertiary,
        colorScheme.onPrimaryContainer,
        colorScheme.surfaceContainerLowest
    ) {
        when (tone) {
            MaterialYouEmojiTone.DYNAMIC -> MaterialYouEmojiColors(
                containerStart = colorScheme.primaryContainer,
                containerEnd = colorScheme.tertiaryContainer,
                motifTint = colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f),
                ringStart = colorScheme.primary,
                ringEnd = colorScheme.tertiary,
                swatchFill = colorScheme.primary,
                shapeSurface = if (isDark) colorScheme.secondaryContainer else Color.White.copy(alpha = 0.92f),
                accentPrimary = colorScheme.primary,
                accentSecondary = colorScheme.tertiary,
                ink = if (isDark) Color(0xFF171622) else colorScheme.onPrimaryContainer,
                highlight = Color.White
            )

            MaterialYouEmojiTone.BERRY -> if (isDark) {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFF5D122C),
                    containerEnd = Color(0xFF3A0D20),
                    motifTint = Color(0xFFFFB2C1).copy(alpha = 0.20f),
                    ringStart = Color(0xFFFF8FA3),
                    ringEnd = Color(0xFFFFB2B8),
                    swatchFill = Color(0xFFE11D48),
                    shapeSurface = Color(0xFFFFD6E0),
                    accentPrimary = Color(0xFFFF5C8A),
                    accentSecondary = Color(0xFFFFC178),
                    ink = Color(0xFF2B0714),
                    highlight = Color(0xFFFFF5F7)
                )
            } else {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFFFFD9E2),
                    containerEnd = Color(0xFFFFECF0),
                    motifTint = Color(0xFFB1123C).copy(alpha = 0.13f),
                    ringStart = Color(0xFFB1123C),
                    ringEnd = Color(0xFFE11D48),
                    swatchFill = Color(0xFFE11D48),
                    shapeSurface = Color(0xFFFFF8FA),
                    accentPrimary = Color(0xFFD81B54),
                    accentSecondary = Color(0xFFEA580C),
                    ink = Color(0xFF47081C),
                    highlight = Color.White
                )
            }

            MaterialYouEmojiTone.LAVENDER -> if (isDark) {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFF3E296B),
                    containerEnd = Color(0xFF281A4A),
                    motifTint = Color(0xFFD4BBFF).copy(alpha = 0.20f),
                    ringStart = Color(0xFFCBB2FF),
                    ringEnd = Color(0xFF9E86FF),
                    swatchFill = Color(0xFF8B5CF6),
                    shapeSurface = Color(0xFFEDE2FF),
                    accentPrimary = Color(0xFFA78BFA),
                    accentSecondary = Color(0xFF5EEAD4),
                    ink = Color(0xFF1F123A),
                    highlight = Color(0xFFFAF7FF)
                )
            } else {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFFEADDFF),
                    containerEnd = Color(0xFFF4EEFF),
                    motifTint = Color(0xFF5E35B1).copy(alpha = 0.13f),
                    ringStart = Color(0xFF6750A4),
                    ringEnd = Color(0xFF9A82DB),
                    swatchFill = Color(0xFF8B5CF6),
                    shapeSurface = Color(0xFFFBF9FF),
                    accentPrimary = Color(0xFF6750A4),
                    accentSecondary = Color(0xFF0D9488),
                    ink = Color(0xFF25124B),
                    highlight = Color.White
                )
            }

            MaterialYouEmojiTone.SKY -> if (isDark) {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFF103F5C),
                    containerEnd = Color(0xFF0A2A40),
                    motifTint = Color(0xFF93D5FF).copy(alpha = 0.20f),
                    ringStart = Color(0xFF7DD3FC),
                    ringEnd = Color(0xFF38BDF8),
                    swatchFill = Color(0xFF0284C7),
                    shapeSurface = Color(0xFFD8F1FF),
                    accentPrimary = Color(0xFF38BDF8),
                    accentSecondary = Color(0xFF6EE7B7),
                    ink = Color(0xFF082336),
                    highlight = Color(0xFFF3FAFF)
                )
            } else {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFFD3ECFF),
                    containerEnd = Color(0xFFEAF6FF),
                    motifTint = Color(0xFF0277BD).copy(alpha = 0.13f),
                    ringStart = Color(0xFF0284C7),
                    ringEnd = Color(0xFF38BDF8),
                    swatchFill = Color(0xFF0284C7),
                    shapeSurface = Color(0xFFF7FCFF),
                    accentPrimary = Color(0xFF0277BD),
                    accentSecondary = Color(0xFF0D9488),
                    ink = Color(0xFF082B42),
                    highlight = Color.White
                )
            }

            MaterialYouEmojiTone.MINT -> if (isDark) {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFF0E4735),
                    containerEnd = Color(0xFF092F23),
                    motifTint = Color(0xFF85E6C5).copy(alpha = 0.20f),
                    ringStart = Color(0xFF6EE7B7),
                    ringEnd = Color(0xFF34D399),
                    swatchFill = Color(0xFF10B981),
                    shapeSurface = Color(0xFFD4FBE9),
                    accentPrimary = Color(0xFF34D399),
                    accentSecondary = Color(0xFFFCD34D),
                    ink = Color(0xFF06261C),
                    highlight = Color(0xFFF2FFF9)
                )
            } else {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFFC8F7E3),
                    containerEnd = Color(0xFFE7FBF2),
                    motifTint = Color(0xFF047857).copy(alpha = 0.13f),
                    ringStart = Color(0xFF059669),
                    ringEnd = Color(0xFF34D399),
                    swatchFill = Color(0xFF10B981),
                    shapeSurface = Color(0xFFF5FFF9),
                    accentPrimary = Color(0xFF059669),
                    accentSecondary = Color(0xFFD97706),
                    ink = Color(0xFF052E20),
                    highlight = Color.White
                )
            }

            MaterialYouEmojiTone.PEACH -> if (isDark) {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFF5A3412),
                    containerEnd = Color(0xFF3C2109),
                    motifTint = Color(0xFFFFD09B).copy(alpha = 0.20f),
                    ringStart = Color(0xFFFBBF24),
                    ringEnd = Color(0xFFFB923C),
                    swatchFill = Color(0xFFF59E0B),
                    shapeSurface = Color(0xFFFFE9CF),
                    accentPrimary = Color(0xFFFB923C),
                    accentSecondary = Color(0xFFF472B6),
                    ink = Color(0xFF311904),
                    highlight = Color(0xFFFFFAF2)
                )
            } else {
                MaterialYouEmojiColors(
                    containerStart = Color(0xFFFFE4C4),
                    containerEnd = Color(0xFFFFF3E3),
                    motifTint = Color(0xFFD97706).copy(alpha = 0.13f),
                    ringStart = Color(0xFFD97706),
                    ringEnd = Color(0xFFF59E0B),
                    swatchFill = Color(0xFFF59E0B),
                    shapeSurface = Color(0xFFFFFBF5),
                    accentPrimary = Color(0xFFD97706),
                    accentSecondary = Color(0xFFDB2777),
                    ink = Color(0xFF422105),
                    highlight = Color.White
                )
            }
        }
    }
}

/**
 * Reusable circular FAZA CRAZY profile avatar component.
 * Displays the user's saved local profile photo when uploaded, or a vibrant Material You
 * expressive emoji avatar by default — with smooth scale + crossfade transitions on every change.
 */
@Composable
fun FazaCrazyProfileAvatar(
    avatarPath: String?,
    modifier: Modifier = Modifier,
    avatarEmoji: String = "🤪",
    avatarEmojiTone: MaterialYouEmojiTone = MaterialYouEmojiTone.DYNAMIC,
    size: Dp = 104.dp,
    borderWidth: Dp = 2.5.dp,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val resolvedFile = remember(avatarPath) {
        avatarPath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
    }
    val emojiColors = rememberMaterialYouEmojiColors(avatarEmojiTone)
    val ringBrush = remember(emojiColors) {
        Brush.sweepGradient(
            colors = listOf(
                emojiColors.ringStart,
                emojiColors.ringEnd,
                emojiColors.containerStart,
                emojiColors.ringStart
            )
        )
    }

    val defaultContentDesc = contentDescription ?: stringResource(R.string.profile_faza_crazy_avatar_desc)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(width = borderWidth, brush = ringBrush, shape = CircleShape)
            .padding(borderWidth + 2.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Triple(resolvedFile?.absolutePath, avatarEmoji, avatarEmojiTone),
            transitionSpec = {
                (fadeIn(animationSpec = tween(durationMillis = 260)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(durationMillis = 260)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(durationMillis = 180)) +
                            scaleOut(targetScale = 1.06f, animationSpec = tween(durationMillis = 180))
                    )
            },
            label = "faza_crazy_avatar_transition",
            modifier = Modifier.fillMaxSize()
        ) { (activePath, activeEmoji, activeTone) ->
            if (activePath != null) {
                val imageRequest = remember(activePath, context) {
                    ImageRequest.Builder(context)
                        .data(File(activePath))
                        .crossfade(260)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = defaultContentDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                MaterialYouEmojiAvatar(
                    emoji = activeEmoji,
                    tone = activeTone,
                    avatarSize = size,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Material You expressive emoji avatar featuring a soft scalloped tonal blossom backdrop
 * and a centered high-contrast emoji that adapts seamlessly to Dynamic Color and dark/light themes.
 */
@Composable
fun MaterialYouEmojiAvatar(
    emoji: String,
    tone: MaterialYouEmojiTone,
    avatarSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = rememberMaterialYouEmojiColors(tone)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(colors.containerStart, colors.containerEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Material You expressive scalloped blossom silhouette behind the emoji
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)

            // Soft upper-left Material You sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.26f, h * 0.22f),
                    radius = minDim * 0.56f
                ),
                radius = minDim * 0.56f,
                center = Offset(w * 0.26f, h * 0.22f)
            )

            // 10-petal Material You expressive scallop medallion
            val petals = 10
            val baseRadius = minDim * 0.39f
            val waveAmp = minDim * 0.042f
            val steps = 80
            val path = Path()
            for (i in 0..steps) {
                val theta = (2.0 * PI * i / steps).toFloat()
                val r = baseRadius + waveAmp * cos(petals * theta)
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = colors.motifTint)
        }

        MaterialYouProfileEmojiArtwork(
            emojiKey = emoji.ifBlank { "🤪" },
            colors = colors,
            size = (avatarSize * 0.64f).coerceIn(28.dp, 76.dp)
        )
    }
}

/**
 * Clean minimalist label pill displaying the FAZA CRAZY profile identity.
 */
@Composable
fun FazaCrazyLabelBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = stringResource(R.string.profile_faza_crazy_label),
                fontFamily = OutfitFontFamily,
                fontSize = if (compact) 10.sp else 12.sp,
                lineHeight = if (compact) 14.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (compact) 1.0.sp else 1.4.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}
