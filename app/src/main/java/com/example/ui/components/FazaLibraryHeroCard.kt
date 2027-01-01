package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.SplineSansMonoFamily

/**
 * Refined media-studio overview hero card for HomeScreen.
 * Displays live local library stats (folders, videos, total runtime),
 * subtle layered radial atmosphere, and instant Open File / Add Folder actions.
 */
@Composable
fun FazaLibraryHeroCard(
    folderCount: Int,
    videoCount: Int,
    totalDurationMs: Long,
    hasActiveSession: Boolean,
    onOpenFile: () -> Unit,
    onAddFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val cardBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E2248),
                Color(0xFF15192E),
                Color(0xFF121628)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                cs.primary,
                cs.primary.copy(alpha = 0.90f),
                cs.secondary
            )
        )
    }

    val auraPrimary = if (isDark) Color(0xFF6366F1).copy(alpha = 0.28f) else cs.onPrimary.copy(alpha = 0.14f)
    val auraSecondary = if (isDark) Color(0xFF14B8A6).copy(alpha = 0.16f) else cs.primaryContainer.copy(alpha = 0.24f)
    val onHero = if (isDark) Color(0xFFF6F7FF) else cs.onPrimary
    val onHeroMuted = if (isDark) Color(0xFFD5DAFA) else cs.onPrimary.copy(alpha = 0.86f)
    val primaryBtnBg = if (isDark) cs.primary else Color.White
    val primaryBtnFg = if (isDark) cs.onPrimary else cs.primary
    val secondaryBtnBg = onHero.copy(alpha = if (isDark) 0.11f else 0.18f)
    val secondaryBtnBorder = onHero.copy(alpha = if (isDark) 0.16f else 0.30f)

    val cardShape = RoundedCornerShape(28.dp)
    val cardBorderColor = if (isDark) Color(0xFF3A4170).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(brush = cardBrush)
            .border(width = 1.dp, color = cardBorderColor, shape = cardShape)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Soft atmospheric layered aura circles
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = auraPrimary,
                    radius = size.maxDimension * 0.44f,
                    center = Offset(size.width * 0.90f, size.height * 0.15f)
                )
                drawCircle(
                    color = auraSecondary,
                    radius = size.maxDimension * 0.34f,
                    center = Offset(size.width * 0.14f, size.height * 1.05f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasActiveSession) LiveStatusGreen else cs.primaryContainer)
                            )
                            Text(
                                text = if (hasActiveSession) "ACTIVE SESSION" else "OFFLINE STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SplineSansMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.9.sp,
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = onHeroMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (videoCount == 0) "Your Media Library" else "$videoCount Videos Ready",
                            fontFamily = BoldHeadingFontFamily,
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            color = onHero,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(if (folderCount == 1) "1 folder" else "$folderCount folders")
                                if (totalDurationMs > 0L) {
                                    append("  •  ")
                                    append(formatDuration(totalDurationMs))
                                    append(" total")
                                } else {
                                    append("  •  Smooth hardware playback")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = onHeroMuted,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (isDark) 0.12f else 0.20f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = onHero,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Dual Pill Action Row (clean, balanced, full 48.dp touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenFile,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBtnBg,
                            contentColor = primaryBtnFg
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_pick_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoFile,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoFitText(
                            text = "Open File",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = primaryBtnFg,
                            minVisualSizeDp = 9.dp,
                            allowWrapFallback = false
                        )
                    }

                    Surface(
                        onClick = onAddFolder,
                        shape = RoundedCornerShape(999.dp),
                        color = secondaryBtnBg,
                        border = BorderStroke(1.dp, secondaryBtnBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_hero_add_folder_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                tint = onHero,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AutoFitText(
                                text = "Add Folder",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = onHero,
                                minVisualSizeDp = 9.dp,
                                allowWrapFallback = false
                            )
                        }
                    }
                }
            }
        }
    }
}
