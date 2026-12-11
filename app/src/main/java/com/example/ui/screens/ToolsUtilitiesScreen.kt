package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.calendar.MultiCalendarEngine
import com.example.ui.components.AgeCalculatorView
import com.example.ui.components.EmiCalculatorView
import com.example.ui.components.GstCalculatorView
import com.example.ui.components.NormalCalculatorView
import com.example.ui.components.ProfileCalendarCard
import com.example.widget.ToolsUtilitiesWidgetProvider

enum class UtilityTool(val title: String, val shortLabel: String) {
    CALENDAR("Calendar", "Calendar"),
    NORMAL_CALCULATOR("Normal Calculator", "Calculator"),
    EMI_CALCULATOR("EMI Calculator", "EMI"),
    GST_CALCULATOR("GST Calculator", "GST"),
    AGE_CALCULATOR("Age Calculator", "Age");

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsUtilitiesScreen(
    initialTool: UtilityTool?,
    calendarFilter: CalendarFilterType,
    isOnline: Boolean,
    onSelectCalendarFilter: (CalendarFilterType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(initialTool) }

    LaunchedEffect(initialTool) {
        activeTool = initialTool
    }

    val handleBack = {
        if (activeTool != null && initialTool == null) {
            activeTool = null
        } else {
            onBack()
        }
    }

    BackHandler(onBack = handleBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val currentTool = activeTool
        if (currentTool != null) {
            val isEmiTool = currentTool == UtilityTool.EMI_CALCULATOR
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .let { base ->
                        if (isEmiTool) base else base.navigationBarsPadding()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("tools_utility_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Text(
                        text = currentTool.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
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
                        },
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }

                // Quick Group Switcher Pills (Calendar | Calculator | EMI | GST)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    UtilityTool.entries.forEach { entry ->
                        FilterChip(
                            selected = currentTool == entry,
                            onClick = { activeTool = entry },
                            label = { Text(entry.shortLabel, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tools_utility_switch_${entry.name.lowercase()}")
                        )
                    }
                }

                when (currentTool) {
                    UtilityTool.CALENDAR -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            ProfileCalendarCard(
                                selectedFilter = calendarFilter,
                                isOnline = isOnline,
                                onSelectFilter = onSelectCalendarFilter
                            )
                            Spacer(modifier = Modifier.height(16.dp))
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
        } else {
            val todayBundle = remember { MultiCalendarEngine.resolveDay(MultiCalendarEngine.todayGregorian()) }
            val todaySubtitle = remember(todayBundle) {
                val monthShort = MultiCalendarEngine.englishMonths[(todayBundle.gregorian.month - 1).coerceIn(0, 11)].take(3)
                "${todayBundle.gregorian.day} $monthShort ${todayBundle.gregorian.year} • ${todayBundle.bangla.dayBanglaDigits} ${todayBundle.bangla.monthBangla} • Online sync"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tools_hub_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_tools_group_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.slide_bar_tools_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                        },
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tools_utilities_group_card")
                    ) {
                        Column {
                            ToolsUtilityGroupRow(
                                icon = Icons.Rounded.CalendarMonth,
                                title = stringResource(R.string.profile_calendar_title),
                                subtitle = todaySubtitle,
                                badgeText = calendarFilter.shortLabel,
                                testTag = "tools_group_calendar",
                                onClick = { activeTool = UtilityTool.CALENDAR }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ToolsUtilityGroupRow(
                                icon = Icons.Rounded.Calculate,
                                title = stringResource(R.string.profile_normal_calculator_title),
                                subtitle = stringResource(R.string.profile_normal_calculator_subtitle),
                                badgeText = null,
                                testTag = "tools_group_normal_calculator",
                                onClick = { activeTool = UtilityTool.NORMAL_CALCULATOR }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ToolsUtilityGroupRow(
                                icon = Icons.Rounded.AccountBalance,
                                title = stringResource(R.string.profile_emi_calculator_title),
                                subtitle = stringResource(R.string.profile_emi_calculator_subtitle),
                                badgeText = null,
                                testTag = "tools_group_emi_calculator",
                                onClick = { activeTool = UtilityTool.EMI_CALCULATOR }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ToolsUtilityGroupRow(
                                icon = Icons.Rounded.ReceiptLong,
                                title = stringResource(R.string.profile_gst_calculator_title),
                                subtitle = stringResource(R.string.profile_gst_calculator_subtitle),
                                badgeText = "Excl / Incl",
                                testTag = "tools_group_gst_calculator",
                                onClick = { activeTool = UtilityTool.GST_CALCULATOR }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ToolsUtilityGroupRow(
                                icon = Icons.Rounded.Cake,
                                title = stringResource(R.string.profile_age_calculator_title),
                                subtitle = stringResource(R.string.profile_age_calculator_subtitle),
                                badgeText = "Y / M / D",
                                testTag = "tools_group_age_calculator",
                                onClick = { activeTool = UtilityTool.AGE_CALCULATOR }
                            )
                        }
                    }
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
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier.testTag("tools_add_widget_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = stringResource(R.string.widget_tools_label),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = stringResource(R.string.widget_add_button),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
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
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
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
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
