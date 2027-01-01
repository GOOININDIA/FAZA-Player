package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ai.ui.FazaAiCloudEmblem
import com.example.data.model.ReleaseHighlight
import com.example.data.repository.UpdateRepository
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

private val WhatsNewCyan = Color(0xFF22D3EE)
private val WhatsNewViolet = Color(0xFF8B5CF6)
private val WhatsNewPink = Color(0xFFF472B6)
private val WhatsNewGold = Color(0xFFFCD34D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsNewSectionBannerCard(
    versionTag: String,
    releaseRange: String,
    releaseDate: String,
    highlightCount: Int,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    var pulseActive by remember { mutableStateOf(false) }

    val borderBrush = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                WhatsNewCyan.copy(alpha = if (isDark) 0.65f else 0.52f),
                WhatsNewViolet.copy(alpha = if (isDark) 0.65f else 0.48f),
                WhatsNewPink.copy(alpha = if (isDark) 0.56f else 0.42f),
                WhatsNewGold.copy(alpha = if (isDark) 0.50f else 0.36f)
            )
        )
    }

    val backdropBrush = remember(isDark, cs.surfaceContainerHigh, cs.surfaceContainerLowest) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    WhatsNewViolet.copy(alpha = 0.22f),
                    WhatsNewCyan.copy(alpha = 0.14f),
                    cs.surfaceContainerHigh
                )
            } else {
                listOf(
                    Color(0xFFECFEFF),
                    Color(0xFFF3E8FF),
                    cs.surfaceContainerLowest
                )
            }
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("whats_new_emblem_header"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backdropBrush)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FazaAiCloudEmblem(
                        size = 72.dp,
                        isThinking = pulseActive,
                        showParticles = true,
                        onClick = { pulseActive = !pulseActive }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "What's New in $versionTag",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = BoldHeadingFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 26.sp
                            ),
                            color = cs.onSurface,
                            softWrap = true
                        )
                        Text(
                            text = "Complete release changelog — every feature, update, and fix shown in full.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = OutfitFontFamily,
                                lineHeight = 18.sp
                            ),
                            color = cs.onSurfaceVariant,
                            softWrap = true
                        )
                    }
                    if (onClose != null) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("whats_new_close_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest.copy(alpha = 0.85f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close What's New",
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = releaseRange,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SplineSansMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cs.onPrimaryContainer,
                            softWrap = true,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = releaseDate,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                            color = cs.onSecondaryContainer,
                            softWrap = true,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.tertiaryContainer
                    ) {
                        Text(
                            text = "$highlightCount Full Updates",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = cs.onTertiaryContainer,
                            softWrap = true,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WhatsNewHighlightCard(
    highlight: ReleaseHighlight,
    index: Int,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.72f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SplineSansMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cs.primary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = highlight.category,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = cs.onPrimaryContainer,
                        softWrap = true,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = highlight.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = BoldHeadingFontFamily,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                ),
                color = cs.onSurface,
                softWrap = true
            )

            Text(
                text = highlight.description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OutfitFontFamily,
                    lineHeight = 20.sp
                ),
                color = cs.onSurfaceVariant,
                softWrap = true
            )
        }
    }
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val trimmedVersion = BuildConfig.VERSION_NAME.trim().let {
        if (it.startsWith("v", ignoreCase = true)) it else "v$it"
    }
    val highlights = UpdateRepository.currentVersionHighlights

    val outerBorder = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                WhatsNewCyan.copy(alpha = if (isDark) 0.60f else 0.45f),
                WhatsNewViolet.copy(alpha = if (isDark) 0.60f else 0.45f),
                WhatsNewPink.copy(alpha = if (isDark) 0.52f else 0.38f)
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .testTag("whats_new_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = cs.surface,
            border = BorderStroke(1.3.dp, outerBorder),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WhatsNewSectionBannerCard(
                    versionTag = trimmedVersion,
                    releaseRange = UpdateRepository.CHANGELOG_RANGE_LABEL,
                    releaseDate = UpdateRepository.CURRENT_RELEASE_DATE,
                    highlightCount = highlights.size,
                    onClose = onDismiss
                )

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .testTag("whats_new_highlights_list"),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(highlights) { index, item ->
                        WhatsNewHighlightCard(
                            highlight = item,
                            index = index
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("whats_new_got_it_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Awesome! Let's Explore",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(start = 8.dp),
                        softWrap = true
                    )
                }
            }
        }
    }
}
