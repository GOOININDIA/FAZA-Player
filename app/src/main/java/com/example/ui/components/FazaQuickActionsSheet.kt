package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BoldHeadingFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FazaQuickActionsSheet(
    onDismiss: () -> Unit,
    onOpenFazaDoc: () -> Unit,
    onOpenResizePhoto: () -> Unit,
    onOpenFazaEditz: () -> Unit,
    onOpenFazaMusic: () -> Unit,
    onOpenEmiCalculator: () -> Unit,
    onOpenLookAndFeel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Actions",
                fontFamily = BoldHeadingFontFamily,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = "Jump straight into your favorite tools",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            QuickActionRow(
                icon = Icons.Rounded.DocumentScanner,
                tone = BentoTone.ICE_CYAN,
                title = "Scan Document",
                subtitle = "Capture & export crisp PDFs",
                testTag = "quick_action_scan_doc",
                onClick = { onDismiss(); onOpenFazaDoc() }
            )
            QuickActionRow(
                icon = Icons.Rounded.PhotoSizeSelectLarge,
                tone = BentoTone.MINT_TEAL,
                title = "Resize Photo",
                subtitle = "Adjust size, KB & aspect ratio",
                testTag = "quick_action_resize_photo",
                onClick = { onDismiss(); onOpenResizePhoto() }
            )
            QuickActionRow(
                icon = Icons.Rounded.AutoFixHigh,
                tone = BentoTone.WARM_PEACH,
                title = "FAZA Editz",
                subtitle = "Filters, frames & photo studio",
                testTag = "quick_action_editz",
                onClick = { onDismiss(); onOpenFazaEditz() }
            )
            QuickActionRow(
                icon = Icons.Rounded.AccountBalance,
                tone = BentoTone.SKY_BLUE,
                title = "FAZA EMI",
                subtitle = "IRR, flat & reducing loan calculator",
                testTag = "quick_action_emi",
                onClick = { onDismiss(); onOpenEmiCalculator() }
            )
            QuickActionRow(
                icon = Icons.Rounded.LibraryMusic,
                tone = BentoTone.LAVENDER,
                title = "FAZA Music",
                subtitle = "Play your local audio library",
                testTag = "quick_action_music",
                onClick = { onDismiss(); onOpenFazaMusic() }
            )
            QuickActionRow(
                icon = Icons.Rounded.Palette,
                tone = BentoTone.SOFT_ORCHID,
                title = "Look & Feel",
                subtitle = "Light, dark & accent colors",
                testTag = "quick_action_theme",
                onClick = { onDismiss(); onOpenLookAndFeel() }
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    tone: BentoTone,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val palette = rememberBentoPalette(tone)
    val shape = RoundedCornerShape(22.dp)

    Surface(
        shape = shape,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.85f)),
        shadowElevation = 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.container,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = palette.badgeIcon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = cs.onSurface,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
