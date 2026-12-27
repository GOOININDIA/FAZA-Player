package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.calendar.MultiCalendarEngine
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.widget.ToolsUtilitiesWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkScreen(
    docCount: Int,
    photoCount: Int,
    statusCount: Int,
    calendarFilter: CalendarFilterType,
    onOpenFazaDoc: () -> Unit,
    onOpenResizePhoto: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenUtilityTool: (UtilityTool) -> Unit,
    onOpenFazaEditz: () -> Unit = {},
    onOpenFazaQr: () -> Unit = {},
    onOpenFazaBrowser: () -> Unit = {},
    onOpenFazaMusic: () -> Unit = {},
    onOpenFazaExtra: () -> Unit = {},
    onOpenFazaGprs: () -> Unit = {},
    onOpenEmiCalculator: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val context = LocalContext.current
    val todayBundle = remember { MultiCalendarEngine.resolveDay(MultiCalendarEngine.todayGregorian()) }
    val todaySubtitle = remember(todayBundle) {
        val monthShort = MultiCalendarEngine.englishMonths[(todayBundle.gregorian.month - 1).coerceIn(0, 11)].take(3)
        "${todayBundle.gregorian.day} $monthShort ${todayBundle.gregorian.year} • ${todayBundle.bangla.dayBanglaDigits} ${todayBundle.bangla.monthBangla}"
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val shouldStackCards = !metrics.isTabletOrFoldable || metrics.isLargeFont

        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.MINT_TEAL,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .displayCutoutPadding(),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "work_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AutoFitText(
                        text = stringResource(R.string.work_tab_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        minVisualSizeDp = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.work_tab_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "work_section_featured") {
                StaggeredEntrance(index = 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.work_section_featured))

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.ICE_CYAN,
                                    icon = Icons.Rounded.DocumentScanner,
                                    title = stringResource(R.string.slide_bar_faza_doc_title),
                                    subtitle = if (docCount > 0) {
                                        stringResource(R.string.work_docs_count_format, docCount)
                                    } else {
                                        stringResource(R.string.work_docs_empty_subtitle)
                                    },
                                    circularIconBadge = true,
                                    trailingBadgeText = if (docCount > 0) "$docCount" else "SCAN",
                                    onClick = onOpenFazaDoc,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_doc"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.MINT_TEAL,
                                    icon = Icons.Rounded.PhotoSizeSelectLarge,
                                    title = stringResource(R.string.photos_resize_action),
                                    subtitle = stringResource(R.string.work_resize_photo_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "STUDIO",
                                    onClick = onOpenResizePhoto,
                                    modifier = cardMod,
                                    testTag = "work_card_resize_photo"
                                )
                            }
                        )

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.WARM_PEACH,
                                    icon = Icons.Rounded.AutoFixHigh,
                                    title = stringResource(R.string.work_faza_editz_title),
                                    subtitle = stringResource(R.string.work_faza_editz_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "EDITZ",
                                    onClick = onOpenFazaEditz,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_editz"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.ICE_CYAN,
                                    icon = Icons.Rounded.QrCodeScanner,
                                    title = stringResource(R.string.work_faza_qr_title),
                                    subtitle = stringResource(R.string.work_faza_qr_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "QR",
                                    onClick = onOpenFazaQr,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_qr"
                                )
                            }
                        )

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.SKY_BLUE,
                                    icon = Icons.Rounded.Public,
                                    title = stringResource(R.string.work_faza_browser_title),
                                    subtitle = stringResource(R.string.work_faza_browser_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "WEB",
                                    onClick = onOpenFazaBrowser,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_browser"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.SAGE_GREEN,
                                    icon = Icons.Rounded.Workspaces,
                                    title = stringResource(R.string.work_faza_extra_title),
                                    subtitle = stringResource(R.string.work_faza_extra_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "EXTRA",
                                    onClick = onOpenFazaExtra,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_extra"
                                )
                            }
                        )

                        FreshActionCard(
                            tone = BentoTone.ICE_CYAN,
                            icon = Icons.Rounded.AddLocationAlt,
                            title = stringResource(R.string.work_faza_gprs_title),
                            subtitle = stringResource(R.string.work_faza_gprs_subtitle),
                            circularIconBadge = true,
                            trailingBadgeText = "GPS",
                            onClick = onOpenFazaGprs,
                            testTag = "work_card_faza_gprs"
                        )
                    }
                }
            }

            item(key = "work_section_media_tools") {
                StaggeredEntrance(index = 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.work_section_media_tools))

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.SOFT_ORCHID,
                                    icon = Icons.Rounded.Lock,
                                    title = stringResource(R.string.slide_bar_private_vault_title),
                                    subtitle = stringResource(R.string.slide_bar_private_vault_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "PIN",
                                    onClick = onOpenPrivateVault,
                                    modifier = cardMod,
                                    testTag = "work_card_private_vault"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.SKY_BLUE,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = stringResource(R.string.slide_bar_photos_title),
                                    subtitle = if (photoCount > 0) {
                                        stringResource(R.string.work_photos_count_format, photoCount)
                                    } else {
                                        stringResource(R.string.slide_bar_photos_subtitle)
                                    },
                                    circularIconBadge = false,
                                    trailingBadgeText = if (photoCount > 0) "$photoCount" else null,
                                    onClick = onOpenPhotos,
                                    modifier = cardMod,
                                    testTag = "work_card_photos"
                                )
                            }
                        )

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.SAGE_GREEN,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = stringResource(R.string.slide_bar_status_saver_title),
                                    subtitle = if (statusCount > 0) {
                                        stringResource(R.string.work_status_count_format, statusCount)
                                    } else {
                                        stringResource(R.string.slide_bar_status_saver_subtitle)
                                    },
                                    circularIconBadge = true,
                                    trailingBadgeText = if (statusCount > 0) "$statusCount" else "WA",
                                    onClick = onOpenStatusSaver,
                                    modifier = cardMod,
                                    testTag = "work_card_status_saver"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.LAVENDER,
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = stringResource(R.string.work_faza_music_title),
                                    subtitle = stringResource(R.string.work_faza_music_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "MUSIC",
                                    onClick = onOpenFazaMusic,
                                    modifier = cardMod,
                                    testTag = "work_card_faza_music"
                                )
                            }
                        )
                    }
                }
            }

            item(key = "work_section_utilities") {
                StaggeredEntrance(index = 2) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FreshSectionLabel(
                                title = stringResource(R.string.work_section_utilities),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Surface(
                                onClick = {
                                    val pinned = ToolsUtilitiesWidgetProvider.requestPinWidget(context)
                                    if (!pinned) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.widget_pin_unsupported),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .testTag("work_pin_widget_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Widgets,
                                        contentDescription = stringResource(R.string.widget_tools_label),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    AutoFitText(
                                        text = stringResource(R.string.work_pin_widget_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        minVisualSizeDp = 7.5.dp
                                    )
                                }
                            }
                        }

                        FreshActionCard(
                            tone = BentoTone.SKY_BLUE,
                            icon = Icons.Rounded.CalendarMonth,
                            title = stringResource(R.string.profile_calendar_title),
                            subtitle = todaySubtitle,
                            circularIconBadge = true,
                            trailingBadgeText = calendarFilter.shortLabel,
                            onClick = { onOpenUtilityTool(UtilityTool.CALENDAR) },
                            testTag = "work_card_calendar"
                        )

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.LAVENDER,
                                    icon = Icons.Rounded.Calculate,
                                    title = stringResource(R.string.profile_normal_calculator_title),
                                    subtitle = stringResource(R.string.profile_normal_calculator_subtitle),
                                    circularIconBadge = false,
                                    onClick = { onOpenUtilityTool(UtilityTool.NORMAL_CALCULATOR) },
                                    modifier = cardMod,
                                    testTag = "work_card_calculator"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.ICE_CYAN,
                                    icon = Icons.Rounded.AccountBalance,
                                    title = stringResource(R.string.work_emi_calculator_title),
                                    subtitle = stringResource(R.string.work_emi_calculator_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "EMI",
                                    onClick = onOpenEmiCalculator,
                                    modifier = cardMod,
                                    testTag = "work_card_emi_calculator"
                                )
                            }
                        )

                        AdaptiveSplitOrStack(
                            shouldStack = shouldStackCards,
                            spacing = 10.dp,
                            first = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.WARM_PEACH,
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    title = stringResource(R.string.profile_gst_calculator_title),
                                    subtitle = stringResource(R.string.profile_gst_calculator_subtitle),
                                    circularIconBadge = false,
                                    trailingBadgeText = "Excl / Incl",
                                    onClick = { onOpenUtilityTool(UtilityTool.GST_CALCULATOR) },
                                    modifier = cardMod,
                                    testTag = "work_card_gst"
                                )
                            },
                            second = { cardMod ->
                                FreshActionCard(
                                    tone = BentoTone.MINT_TEAL,
                                    icon = Icons.Rounded.Cake,
                                    title = stringResource(R.string.profile_age_calculator_title),
                                    subtitle = stringResource(R.string.profile_age_calculator_subtitle),
                                    circularIconBadge = true,
                                    trailingBadgeText = "Y / M / D",
                                    onClick = { onOpenUtilityTool(UtilityTool.AGE_CALCULATOR) },
                                    modifier = cardMod,
                                    testTag = "work_card_age"
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
