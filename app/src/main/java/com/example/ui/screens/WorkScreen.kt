package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.calendar.MultiCalendarEngine
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.IridescentCloudBlobMascot
import com.example.ui.components.IridescentStatusPill
import com.example.ui.components.MediaQuickSearchBar
import com.example.ui.components.MeshBentoToolCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.components.rememberMeshGlowPalette
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiProvider
import com.example.ai.model.FazaAiUiState
import com.example.ai.ui.FazaAiWorkSectionCard
import com.example.widget.ToolsUtilitiesWidgetProvider

private enum class WorkCategory(val label: String) {
    ALL("All"),
    FEATURED("Studio"),
    MEDIA("Media"),
    UTILITIES("Utilities")
}

private enum class WorkViewMode(val label: String, val testTag: String) {
    GRID_2("2× Grid", "work_view_grid_2"),
    GRID_3("3× Grid", "work_view_grid_3"),
    LIST("List", "work_view_list")
}

private data class WorkToolEntry(
    val key: String,
    val category: WorkCategory,
    val tone: BentoTone,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badgeText: String?,
    val testTag: String,
    val onClick: () -> Unit
)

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
    fazaAiUiState: FazaAiUiState = FazaAiUiState(),
    onFazaAiSaveConfig: (FazaAiProvider, String, String, String) -> Result<FazaAiConnectionInfo> = { _, _, _, _ ->
        Result.success(FazaAiConnectionInfo())
    },
    onFazaAiClearKey: () -> Unit = {},
    onFazaAiSelectMode: (FazaAiCapabilityMode) -> Unit = {},
    onFazaAiSendMessage: (String) -> Unit = {},
    onFazaAiStopGeneration: () -> Unit = {},
    onFazaAiRetry: () -> Unit = {},
    onFazaAiDismissError: () -> Unit = {},
    onFazaAiNewChat: () -> Unit = {},
    onFazaAiClearConversation: () -> Unit = {},
    onFazaAiSelectSession: (String) -> Unit = {},
    onFazaAiDeleteSession: (String) -> Unit = {},
    onOpenFazaAiFullScreen: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(WorkCategory.ALL) }
    var viewMode by rememberSaveable { mutableStateOf(WorkViewMode.GRID_2) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showFilterPanel by rememberSaveable { mutableStateOf(false) }

    val todayBundle = remember { MultiCalendarEngine.resolveDay(MultiCalendarEngine.todayGregorian()) }
    val todaySubtitle = remember(todayBundle) {
        val monthShort = MultiCalendarEngine.englishMonths[(todayBundle.gregorian.month - 1).coerceIn(0, 11)].take(3)
        "${todayBundle.gregorian.day} $monthShort ${todayBundle.gregorian.year} • ${todayBundle.bangla.dayBanglaDigits} ${todayBundle.bangla.monthBangla}"
    }

    val pinWidgetAction: () -> Unit = {
        val pinned = ToolsUtilitiesWidgetProvider.requestPinWidget(context)
        if (!pinned) {
            Toast.makeText(
                context,
                context.getString(R.string.widget_pin_unsupported),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Resolve localized tool titles & descriptions once per recomposition
    val docTitle = stringResource(R.string.slide_bar_faza_doc_title)
    val docSubtitle = if (docCount > 0) stringResource(R.string.work_docs_count_format, docCount) else stringResource(R.string.work_docs_empty_subtitle)
    val resizeTitle = stringResource(R.string.photos_resize_action)
    val resizeSubtitle = stringResource(R.string.work_resize_photo_subtitle)
    val editzTitle = stringResource(R.string.work_faza_editz_title)
    val editzSubtitle = stringResource(R.string.work_faza_editz_subtitle)
    val qrTitle = stringResource(R.string.work_faza_qr_title)
    val qrSubtitle = stringResource(R.string.work_faza_qr_subtitle)
    val browserTitle = stringResource(R.string.work_faza_browser_title)
    val browserSubtitle = stringResource(R.string.work_faza_browser_subtitle)
    val extraTitle = stringResource(R.string.work_faza_extra_title)
    val extraSubtitle = stringResource(R.string.work_faza_extra_subtitle)
    val gprsTitle = stringResource(R.string.work_faza_gprs_title)
    val gprsSubtitle = stringResource(R.string.work_faza_gprs_subtitle)
    val vaultTitle = stringResource(R.string.slide_bar_private_vault_title)
    val vaultSubtitle = stringResource(R.string.slide_bar_private_vault_subtitle)
    val photosTitle = stringResource(R.string.slide_bar_photos_title)
    val photosSubtitle = if (photoCount > 0) stringResource(R.string.work_photos_count_format, photoCount) else stringResource(R.string.slide_bar_photos_subtitle)
    val statusTitle = stringResource(R.string.slide_bar_status_saver_title)
    val statusSubtitle = if (statusCount > 0) stringResource(R.string.work_status_count_format, statusCount) else stringResource(R.string.slide_bar_status_saver_subtitle)
    val musicTitle = stringResource(R.string.work_faza_music_title)
    val musicSubtitle = stringResource(R.string.work_faza_music_subtitle)
    val calendarTitle = stringResource(R.string.profile_calendar_title)
    val calcTitle = stringResource(R.string.profile_normal_calculator_title)
    val calcSubtitle = stringResource(R.string.profile_normal_calculator_subtitle)
    val emiTitle = stringResource(R.string.work_emi_calculator_title)
    val emiSubtitle = stringResource(R.string.work_emi_calculator_subtitle)
    val gstTitle = stringResource(R.string.profile_gst_calculator_title)
    val gstSubtitle = stringResource(R.string.profile_gst_calculator_subtitle)
    val ageTitle = stringResource(R.string.profile_age_calculator_title)
    val ageSubtitle = stringResource(R.string.profile_age_calculator_subtitle)

    val allTools = remember(
        docCount, photoCount, statusCount, calendarFilter, todaySubtitle,
        docTitle, docSubtitle, resizeTitle, resizeSubtitle, editzTitle, editzSubtitle,
        qrTitle, qrSubtitle, browserTitle, browserSubtitle, extraTitle, extraSubtitle,
        gprsTitle, gprsSubtitle, vaultTitle, vaultSubtitle, photosTitle, photosSubtitle,
        statusTitle, statusSubtitle, musicTitle, musicSubtitle, calendarTitle,
        calcTitle, calcSubtitle, emiTitle, emiSubtitle, gstTitle, gstSubtitle, ageTitle, ageSubtitle
    ) {
        listOf(
            // Featured Studio
            WorkToolEntry("doc", WorkCategory.FEATURED, BentoTone.ICE_CYAN, Icons.Rounded.DocumentScanner, docTitle, docSubtitle, if (docCount > 0) "$docCount" else "SCAN", "work_card_faza_doc", onOpenFazaDoc),
            WorkToolEntry("resize", WorkCategory.FEATURED, BentoTone.MINT_TEAL, Icons.Rounded.PhotoSizeSelectLarge, resizeTitle, resizeSubtitle, "STUDIO", "work_card_resize_photo", onOpenResizePhoto),
            WorkToolEntry("editz", WorkCategory.FEATURED, BentoTone.WARM_PEACH, Icons.Rounded.AutoFixHigh, editzTitle, editzSubtitle, "EDITZ", "work_card_faza_editz", onOpenFazaEditz),
            WorkToolEntry("qr", WorkCategory.FEATURED, BentoTone.SKY_BLUE, Icons.Rounded.QrCodeScanner, qrTitle, qrSubtitle, "QR", "work_card_faza_qr", onOpenFazaQr),
            WorkToolEntry("browser", WorkCategory.FEATURED, BentoTone.LAVENDER, Icons.Rounded.Public, browserTitle, browserSubtitle, "WEB", "work_card_faza_browser", onOpenFazaBrowser),
            WorkToolEntry("extra", WorkCategory.FEATURED, BentoTone.SAGE_GREEN, Icons.Rounded.Workspaces, extraTitle, extraSubtitle, "EXTRA", "work_card_faza_extra", onOpenFazaExtra),
            WorkToolEntry("gprs", WorkCategory.FEATURED, BentoTone.ICE_CYAN, Icons.Rounded.AddLocationAlt, gprsTitle, gprsSubtitle, "GPS", "work_card_faza_gprs", onOpenFazaGprs),
            // Media & Vault
            WorkToolEntry("vault", WorkCategory.MEDIA, BentoTone.SOFT_ORCHID, Icons.Rounded.Lock, vaultTitle, vaultSubtitle, "PIN", "work_card_private_vault", onOpenPrivateVault),
            WorkToolEntry("photos", WorkCategory.MEDIA, BentoTone.SKY_BLUE, Icons.Rounded.PhotoLibrary, photosTitle, photosSubtitle, if (photoCount > 0) "$photoCount" else null, "work_card_photos", onOpenPhotos),
            WorkToolEntry("status", WorkCategory.MEDIA, BentoTone.SAGE_GREEN, Icons.Rounded.PhotoLibrary, statusTitle, statusSubtitle, if (statusCount > 0) "$statusCount" else "WA", "work_card_status_saver", onOpenStatusSaver),
            WorkToolEntry("music", WorkCategory.MEDIA, BentoTone.LAVENDER, Icons.Rounded.LibraryMusic, musicTitle, musicSubtitle, "MUSIC", "work_card_faza_music", onOpenFazaMusic),
            // Utilities & Finance
            WorkToolEntry("calendar", WorkCategory.UTILITIES, BentoTone.SKY_BLUE, Icons.Rounded.CalendarMonth, calendarTitle, todaySubtitle, calendarFilter.shortLabel, "work_card_calendar") { onOpenUtilityTool(UtilityTool.CALENDAR) },
            WorkToolEntry("calc", WorkCategory.UTILITIES, BentoTone.LAVENDER, Icons.Rounded.Calculate, calcTitle, calcSubtitle, null, "work_card_calculator") { onOpenUtilityTool(UtilityTool.NORMAL_CALCULATOR) },
            WorkToolEntry("emi", WorkCategory.UTILITIES, BentoTone.ICE_CYAN, Icons.Rounded.AccountBalance, emiTitle, emiSubtitle, "EMI", "work_card_emi_calculator", onOpenEmiCalculator),
            WorkToolEntry("gst", WorkCategory.UTILITIES, BentoTone.WARM_PEACH, Icons.AutoMirrored.Rounded.ReceiptLong, gstTitle, gstSubtitle, "TAX", "work_card_gst") { onOpenUtilityTool(UtilityTool.GST_CALCULATOR) },
            WorkToolEntry("age", WorkCategory.UTILITIES, BentoTone.MINT_TEAL, Icons.Rounded.Cake, ageTitle, ageSubtitle, "Y/M/D", "work_card_age") { onOpenUtilityTool(UtilityTool.AGE_CALCULATOR) }
        )
    }

    val filteredTools = remember(allTools, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        allTools.filter { tool ->
            val matchesCat = selectedCategory == WorkCategory.ALL || tool.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                tool.title.contains(q, ignoreCase = true) ||
                tool.subtitle.contains(q, ignoreCase = true) ||
                tool.category.label.contains(q, ignoreCase = true) ||
                (tool.badgeText?.contains(q, ignoreCase = true) == true)
            matchesCat && matchesQuery
        }
    }

    val sectionTitles = mapOf(
        WorkCategory.FEATURED to stringResource(R.string.work_section_featured),
        WorkCategory.MEDIA to stringResource(R.string.work_section_media_tools),
        WorkCategory.UTILITIES to stringResource(R.string.work_section_utilities)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val effectiveColumns = when (viewMode) {
            WorkViewMode.LIST -> 1
            WorkViewMode.GRID_2 -> when {
                metrics.isLargeFont || maxWidth < 330.dp -> 1
                maxWidth >= 700.dp -> 3
                else -> 2
            }
            WorkViewMode.GRID_3 -> when {
                maxWidth >= 700.dp -> 4
                maxWidth < 310.dp -> 2
                else -> 3
            }
        }

        ExpressiveAmbientHeaderBackdrop(
            modifier = Modifier.align(Alignment.TopCenter)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .statusBarsPadding()
                .displayCutoutPadding(),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clean AI-inspired Minimalist Header + Compact Iridescent Mesh Overview Card
            item(key = "work_header") {
                val cs = MaterialTheme.colorScheme
                val isDark = cs.background.luminance() < 0.5f
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FazaLogoBadge(size = 38.dp, withCardBackdrop = true)
                        AutoFitText(
                            text = stringResource(R.string.work_tab_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onBackground,
                            minVisualSizeDp = 14.dp,
                            modifier = Modifier.weight(1f)
                        )
                        if (!metrics.isNarrowPhone) {
                            IridescentStatusPill(label = "STUDIO")
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val searchActive = showSearchBar || searchQuery.isNotEmpty()
                            IconButton(
                                onClick = {
                                    if (searchActive) {
                                        showSearchBar = false
                                        searchQuery = ""
                                    } else {
                                        showSearchBar = true
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("work_search_toggle_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (searchActive) cs.primary else cs.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, if (searchActive) cs.primary else cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = "Search tools",
                                            tint = if (searchActive) cs.onPrimary else cs.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            val filterActive = showFilterPanel || selectedCategory != WorkCategory.ALL || viewMode != WorkViewMode.GRID_2
                            IconButton(
                                onClick = { showFilterPanel = !showFilterPanel },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("work_filter_toggle_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (filterActive) cs.primary else cs.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, if (filterActive) cs.primary else cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Filter and grid layout",
                                            tint = if (filterActive) cs.onPrimary else cs.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = pinWidgetAction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("work_pin_widget_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = cs.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Widgets,
                                            contentDescription = stringResource(R.string.work_pin_widget_label),
                                            tint = cs.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!metrics.isCompactHeight) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IridescentCloudBlobMascot(size = 66.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${allTools.size} Tools",
                                    fontFamily = BoldHeadingFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 29.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onBackground
                                )
                                Text(
                                    text = "Explore Features",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onBackground
                                )
                                Text(
                                    text = "All offline docs, vault & utility tools ready locally.",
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

            // Dedicated FAZA Ai Section (BYOK Multi-Provider + Iridescent Cloud Emblem)
            item(key = "work_faza_ai_section") {
                StaggeredEntrance(index = 0) {
                    FazaAiWorkSectionCard(
                        uiState = fazaAiUiState,
                        onSaveApiConfig = onFazaAiSaveConfig,
                        onClearApiKey = onFazaAiClearKey,
                        onSelectMode = onFazaAiSelectMode,
                        onSendMessage = onFazaAiSendMessage,
                        onStopGeneration = onFazaAiStopGeneration,
                        onRetry = onFazaAiRetry,
                        onDismissError = onFazaAiDismissError,
                        onNewChat = onFazaAiNewChat,
                        onClearConversation = onFazaAiClearConversation,
                        onSelectSession = onFazaAiSelectSession,
                        onDeleteSession = onFazaAiDeleteSession,
                        onExpandFullScreen = onOpenFazaAiFullScreen
                    )
                }
            }

            // Collapsible Search Bar
            item(key = "work_search") {
                AnimatedVisibility(
                    visible = showSearchBar || searchQuery.isNotEmpty(),
                    enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                ) {
                    MediaQuickSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search tools, scanners, calculators…",
                        matchCount = filteredTools.size,
                        totalCount = allTools.size,
                        testTag = "work_search_input"
                    )
                }
            }

            // Collapsible Category Filter + Layout Switcher
            item(key = "work_categories") {
                AnimatedVisibility(
                    visible = showFilterPanel,
                    enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(WorkCategory.entries, key = { it.name }) { cat ->
                                val count = if (cat == WorkCategory.ALL) allTools.size else allTools.count { it.category == cat }
                                WorkCategoryPill(
                                    label = cat.label,
                                    count = count,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    testTag = "work_filter_${cat.name.lowercase()}"
                                )
                            }
                        }

                        WorkViewModeBar(
                            viewMode = viewMode,
                            showingCount = filteredTools.size,
                            totalCount = allTools.size,
                            onSelectMode = { viewMode = it }
                        )
                    }
                }
            }

            // Tools Grid / Compact Grid / List or Friendly Empty State
            item(key = "work_content") {
                AnimatedContent(
                    targetState = Triple(
                        Triple(selectedCategory, searchQuery.trim().isNotEmpty(), viewMode),
                        filteredTools,
                        effectiveColumns
                    ),
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 22 }) togetherWith fadeOut(tween(140))
                    },
                    label = "work_tools_transition"
                ) { (meta, tools, cols) ->
                    val (cat, hasQuery, mode) = meta
                    if (tools.isEmpty()) {
                        ExpressiveEmptyStateCard(
                            tone = BentoTone.LAVENDER,
                            organicShape = BentoOrganicShape.CLOUD_CLOVER,
                            icon = Icons.Rounded.SearchOff,
                            badgeLabel = "No Matches",
                            title = "No tools found",
                            description = if (hasQuery) {
                                "Nothing matched \"${searchQuery.trim()}\". Try another keyword or reset your filters."
                            } else {
                                "No tools are currently available in this category."
                            }
                        ) { palette ->
                            Button(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = WorkCategory.ALL
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.pillBg,
                                    contentColor = palette.pillText
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("work_clear_filters_button")
                            ) {
                                Text("Reset Filters", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else if (cat == WorkCategory.ALL && !hasQuery) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            listOf(WorkCategory.FEATURED, WorkCategory.MEDIA, WorkCategory.UTILITIES).forEachIndexed { sIdx, groupCat ->
                                val groupTools = tools.filter { it.category == groupCat }
                                if (groupTools.isNotEmpty()) {
                                    StaggeredEntrance(index = sIdx + 1) {
                                        WorkToolSection(
                                            title = sectionTitles[groupCat] ?: groupCat.label,
                                            tools = groupTools,
                                            columnCount = cols,
                                            viewMode = mode
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        WorkToolSection(
                            title = if (cat == WorkCategory.ALL) "Matching Tools" else (sectionTitles[cat] ?: cat.label),
                            tools = tools,
                            columnCount = cols,
                            viewMode = mode
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun WorkCategoryPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.surfaceContainerLowest,
        animationSpec = tween(200),
        label = "work_cat_bg_$label"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
        animationSpec = tween(200),
        label = "work_cat_fg_$label"
    )
    val border = if (selected) cs.primary else cs.outline.copy(alpha = 0.30f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.25.dp, border),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SplineSansMonoFamily,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                ),
                color = fg.copy(alpha = if (selected) 0.85f else 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WorkViewModeBar(
    viewMode: WorkViewMode,
    showingCount: Int,
    totalCount: Int,
    onSelectMode: (WorkViewMode) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (showingCount == totalCount) "All $totalCount tools" else "$showingCount of $totalCount tools",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = SplineSansMonoFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = cs.onSurfaceVariant,
            maxLines = 1
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = cs.surfaceContainerLowest,
            border = BorderStroke(1.25.dp, cs.outline.copy(alpha = if (isDark) 0.42f else 0.28f)),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    val bg by animateColorAsState(
                        targetValue = if (selected) cs.primary else Color.Transparent,
                        animationSpec = tween(180),
                        label = "work_view_bg_${mode.name}"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "work_view_fg_${mode.name}"
                    )
                    val icon = when (mode) {
                        WorkViewMode.GRID_2 -> Icons.Rounded.GridView
                        WorkViewMode.GRID_3 -> Icons.Rounded.Apps
                        WorkViewMode.LIST -> Icons.Rounded.ViewAgenda
                    }
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(999.dp),
                        color = bg,
                        modifier = Modifier
                            .size(width = 48.dp, height = 48.dp)
                            .testTag(mode.testTag)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = fg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkToolSection(
    title: String,
    tools: List<WorkToolEntry>,
    columnCount: Int,
    viewMode: WorkViewMode
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = BoldHeadingFontFamily,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = if (isDark) 0.36f else 0.22f))
            ) {
                Text(
                    text = if (tools.size == 1) "1 tool" else "${tools.size} tools",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SplineSansMonoFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        if (viewMode == WorkViewMode.LIST) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                tools.forEach { tool ->
                    WorkToolListCard(tool = tool, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            val rowSpacing = if (viewMode == WorkViewMode.GRID_3) 8.dp else 10.dp
            Column(verticalArrangement = Arrangement.spacedBy(rowSpacing)) {
                tools.chunked(columnCount).forEach { rowTools ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                    ) {
                        rowTools.forEach { tool ->
                            if (viewMode == WorkViewMode.GRID_3) {
                                WorkToolCompactGridCard(
                                    tool = tool,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                WorkToolGridCard(
                                    tool = tool,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                        repeat(columnCount - rowTools.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkToolGridCard(
    tool: WorkToolEntry,
    modifier: Modifier = Modifier
) {
    MeshBentoToolCard(
        tone = tool.tone,
        icon = tool.icon,
        title = tool.title,
        subtitle = tool.subtitle,
        bottomPillText = tool.badgeText ?: tool.category.label,
        onClick = tool.onClick,
        modifier = modifier,
        testTag = tool.testTag
    )
}

@Composable
private fun WorkToolCompactGridCard(
    tool: WorkToolEntry,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val mesh = rememberMeshGlowPalette(tool.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "work_compact_scale_${tool.key}"
    )
    val shape = RoundedCornerShape(22.dp)

    Surface(
        shape = shape,
        color = cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, if (isDark) cs.outlineVariant.copy(alpha = 0.65f) else Color(0xFFE1E8F0)),
        modifier = modifier
            .heightIn(min = 108.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = tool.onClick
            )
            .testTag(tool.testTag)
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
                                mesh.glowPrimary.copy(alpha = if (isDark) 0.48f else 0.62f),
                                mesh.glowSecondary.copy(alpha = if (isDark) 0.22f else 0.30f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.14f),
                            radius = maxOf(w, h) * 0.72f
                        ),
                        radius = maxOf(w, h) * 0.72f,
                        center = Offset(w * 0.88f, h * 0.14f)
                    )
                }
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (!tool.badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = mesh.pillBg,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = tool.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SplineSansMonoFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = mesh.pillText,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            imageVector = tool.icon,
                            contentDescription = tool.title,
                            tint = mesh.iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 14.5.sp
                    ),
                    color = cs.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WorkToolListCard(
    tool: WorkToolEntry,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val mesh = rememberMeshGlowPalette(tool.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "work_list_scale_${tool.key}"
    )
    val shape = RoundedCornerShape(22.dp)

    Surface(
        shape = shape,
        color = cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, if (isDark) cs.outlineVariant.copy(alpha = 0.65f) else Color(0xFFE1E8F0)),
        modifier = modifier
            .heightIn(min = 70.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = tool.onClick
            )
            .testTag(tool.testTag)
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
                                mesh.glowPrimary.copy(alpha = if (isDark) 0.42f else 0.55f),
                                mesh.glowSecondary.copy(alpha = if (isDark) 0.18f else 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.92f, h * 0.22f),
                            radius = maxOf(w, h) * 0.45f
                        ),
                        radius = maxOf(w, h) * 0.45f,
                        center = Offset(w * 0.92f, h * 0.22f)
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) mesh.iconContainerLight else cs.surfaceContainerLowest,
                    border = BorderStroke(
                        width = 1.dp,
                        color = mesh.iconTint.copy(alpha = if (isDark) 0.25f else 0.22f)
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.title,
                            tint = mesh.iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp
                        ),
                        color = cs.onSurface,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!tool.badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = mesh.pillBg
                    ) {
                        Text(
                            text = tool.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SplineSansMonoFamily,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = mesh.pillText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

