package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.calendar.MultiCalendarEngine
import com.example.ui.components.AgeCalculatorView
import com.example.ui.components.BentoTone
import com.example.ui.components.EmiCalculatorView
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.GstCalculatorView
import com.example.ui.components.NormalCalculatorView
import com.example.ui.components.ProfileCalendarCard
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.widget.ToolsUtilitiesWidgetProvider

enum class UtilityTool(
    val title: String,
    val shortLabel: String,
    val titleResId: Int,
    val subtitleResId: Int
) {
    CALENDAR(
        title = "Calendar",
        shortLabel = "Calendar",
        titleResId = R.string.profile_calendar_title,
        subtitleResId = R.string.profile_calendar_subtitle
    ),
    NORMAL_CALCULATOR(
        title = "Normal Calculator",
        shortLabel = "Calculator",
        titleResId = R.string.profile_normal_calculator_title,
        subtitleResId = R.string.profile_normal_calculator_subtitle
    ),
    EMI_CALCULATOR(
        title = "EMI Calculator",
        shortLabel = "EMI",
        titleResId = R.string.profile_emi_calculator_title,
        subtitleResId = R.string.profile_emi_calculator_subtitle
    ),
    GST_CALCULATOR(
        title = "GST Calculator",
        shortLabel = "GST",
        titleResId = R.string.profile_gst_calculator_title,
        subtitleResId = R.string.profile_gst_calculator_subtitle
    ),
    AGE_CALCULATOR(
        title = "Age Calculator",
        shortLabel = "Age",
        titleResId = R.string.profile_age_calculator_title,
        subtitleResId = R.string.profile_age_calculator_subtitle
    );

    companion object {
        fun fromWidgetKey(key: String?): UtilityTool? = when (key) {
            ToolsUtilitiesWidgetProvider.TOOL_CALENDAR -> CALENDAR
            ToolsUtilitiesWidgetProvider.TOOL_NORMAL_CALCULATOR -> NORMAL_CALCULATOR
            ToolsUtilitiesWidgetProvider.TOOL_EMI_CALCULATOR -> EMI_CALCULATOR
            ToolsUtilitiesWidgetProvider.TOOL_GST_CALCULATOR -> GST_CALCULATOR
            ToolsUtilitiesWidgetProvider.TOOL_AGE_CALCULATOR -> AGE_CALCULATOR
            else -> null
        }
    }
}

@Composable
fun UtilityToolScreen(
    tool: UtilityTool,
    calendarFilter: CalendarFilterType,
    isOnline: Boolean,
    onSelectCalendarFilter: (CalendarFilterType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("utility_tool_screen_${tool.name.lowercase()}"),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isEmiTool = tool == UtilityTool.EMI_CALCULATOR

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
                .let { base ->
                    if (isEmiTool) base else base.navigationBarsPadding()
                }
        ) {
            FreshSubScreenHeader(
                title = stringResource(tool.titleResId),
                subtitle = stringResource(tool.subtitleResId),
                onBack = onBack,
                backTestTag = "tools_utility_back_button",
                trailingContent = {
                    ToolsWidgetPinChip(
                        onClick = {
                            val pinned = ToolsUtilitiesWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.widget_pin_unsupported),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (tool) {
                    UtilityTool.CALENDAR -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp)
                        ) {
                            ProfileCalendarCard(
                                selectedFilter = calendarFilter,
                                isOnline = isOnline,
                                onSelectFilter = onSelectCalendarFilter
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    UtilityTool.NORMAL_CALCULATOR -> {
                        NormalCalculatorView(modifier = Modifier.fillMaxSize())
                    }

                    UtilityTool.EMI_CALCULATOR -> {
                        EmiCalculatorView(
                            modifier = Modifier.fillMaxSize(),
                            bottomContentPadding = PaddingValues(bottom = 16.dp)
                        )
                    }

                    UtilityTool.GST_CALCULATOR -> {
                        GstCalculatorView(modifier = Modifier.fillMaxSize())
                    }

                    UtilityTool.AGE_CALCULATOR -> {
                        AgeCalculatorView(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsUtilitiesScreen(
    initialTool: UtilityTool?,
    calendarFilter: CalendarFilterType,
    isOnline: Boolean,
    onSelectCalendarFilter: (CalendarFilterType) -> Unit,
    onOpenTool: ((UtilityTool) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(initialTool) }

    LaunchedEffect(initialTool) {
        activeTool = initialTool
    }

    val openTool: (UtilityTool) -> Unit = { tool ->
        if (onOpenTool != null) {
            onOpenTool(tool)
        } else {
            activeTool = tool
        }
    }

    val currentTool = activeTool
    if (currentTool != null) {
        UtilityToolScreen(
            tool = currentTool,
            calendarFilter = calendarFilter,
            isOnline = isOnline,
            onSelectCalendarFilter = onSelectCalendarFilter,
            onBack = {
                if (initialTool == null && onOpenTool == null) {
                    activeTool = null
                } else {
                    onBack()
                }
            }
        )
        return
    }

    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        run {
            val todayBundle = remember { MultiCalendarEngine.resolveDay(MultiCalendarEngine.todayGregorian()) }
            val todaySubtitle = remember(todayBundle) {
                val monthShort = MultiCalendarEngine.englishMonths[(todayBundle.gregorian.month - 1).coerceIn(0, 11)].take(3)
                "${todayBundle.gregorian.day} $monthShort ${todayBundle.gregorian.year} • ${todayBundle.bangla.dayBanglaDigits} ${todayBundle.bangla.monthBangla} • Online sync"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                FreshSubScreenHeader(
                    title = stringResource(R.string.profile_tools_group_title),
                    subtitle = stringResource(R.string.slide_bar_tools_subtitle),
                    onBack = onBack,
                    backTestTag = "tools_hub_back_button",
                    trailingContent = {
                        ToolsWidgetPinChip(
                            onClick = {
                                val pinned = ToolsUtilitiesWidgetProvider.requestPinWidget(context)
                                if (!pinned) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.widget_pin_unsupported),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
                        .testTag("tools_utilities_group_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Calendar
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FreshSectionLabel(title = "Date & Calendar")
                        FreshActionCard(
                            tone = BentoTone.SKY_BLUE,
                            icon = Icons.Rounded.CalendarMonth,
                            title = stringResource(R.string.profile_calendar_title),
                            subtitle = todaySubtitle,
                            circularIconBadge = true,
                            trailingBadgeText = calendarFilter.shortLabel,
                            onClick = { openTool(UtilityTool.CALENDAR) },
                            testTag = "tools_group_calendar"
                        )
                    }

                    // Section 2: Calculators
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FreshSectionLabel(title = "Smart Calculators")

                        FreshActionCard(
                            tone = BentoTone.LAVENDER,
                            icon = Icons.Rounded.Calculate,
                            title = stringResource(R.string.profile_normal_calculator_title),
                            subtitle = stringResource(R.string.profile_normal_calculator_subtitle),
                            circularIconBadge = false,
                            onClick = { openTool(UtilityTool.NORMAL_CALCULATOR) },
                            testTag = "tools_group_normal_calculator"
                        )

                        FreshActionCard(
                            tone = BentoTone.ICE_CYAN,
                            icon = Icons.Rounded.AccountBalance,
                            title = stringResource(R.string.profile_emi_calculator_title),
                            subtitle = stringResource(R.string.profile_emi_calculator_subtitle),
                            circularIconBadge = true,
                            trailingBadgeText = "Loan",
                            onClick = { openTool(UtilityTool.EMI_CALCULATOR) },
                            testTag = "tools_group_emi_calculator"
                        )

                        FreshActionCard(
                            tone = BentoTone.WARM_PEACH,
                            icon = Icons.Rounded.ReceiptLong,
                            title = stringResource(R.string.profile_gst_calculator_title),
                            subtitle = stringResource(R.string.profile_gst_calculator_subtitle),
                            circularIconBadge = false,
                            trailingBadgeText = "Excl / Incl",
                            onClick = { openTool(UtilityTool.GST_CALCULATOR) },
                            testTag = "tools_group_gst_calculator"
                        )

                        FreshActionCard(
                            tone = BentoTone.MINT_TEAL,
                            icon = Icons.Rounded.Cake,
                            title = stringResource(R.string.profile_age_calculator_title),
                            subtitle = stringResource(R.string.profile_age_calculator_subtitle),
                            circularIconBadge = true,
                            trailingBadgeText = "Y / M / D",
                            onClick = { openTool(UtilityTool.AGE_CALCULATOR) },
                            testTag = "tools_group_age_calculator"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ToolsWidgetPinChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("tools_add_widget_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = stringResource(R.string.widget_tools_label),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.widget_add_button),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToolsUtilityGroupRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String?,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
