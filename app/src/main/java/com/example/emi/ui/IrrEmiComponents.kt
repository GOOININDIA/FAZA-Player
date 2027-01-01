package com.example.emi.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.emi.engine.EmiMathEngine
import com.example.emi.model.IrrEmiResult
import com.example.emi.model.IrrLoanCategory
import com.example.emi.model.IrrSolveMode
import com.example.ui.components.EmiPalette
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel

internal fun IrrLoanCategory.icon(): ImageVector = when (this) {
    IrrLoanCategory.TWO_WHEELER -> Icons.Rounded.TwoWheeler
    IrrLoanCategory.FOUR_WHEELER -> Icons.Rounded.DirectionsCar
    IrrLoanCategory.ELECTRONIC -> Icons.Rounded.Devices
    IrrLoanCategory.OTHER -> Icons.Rounded.Category
}

@Composable
internal fun IrrLoanCategorySelector(
    selectedCategory: IrrLoanCategory,
    onSelectCategory: (IrrLoanCategory) -> Unit,
    isWideLayout: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FreshSectionLabel(title = "Loan Category")

        val categories = IrrLoanCategory.entries
        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.forEach { category ->
                    IrrCategoryCard(
                        category = category,
                        selected = selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { category ->
                            IrrCategoryCard(
                                category = category,
                                selected = selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IrrCategoryCard(
    category: IrrLoanCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerLow,
        animationSpec = tween(220),
        label = "irr_cat_bg_${category.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "irr_cat_border_${category.name}"
    )
    val iconContainer by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.surfaceContainerHigh,
        animationSpec = tween(220),
        label = "irr_cat_icon_bg_${category.name}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.primary,
        animationSpec = tween(220),
        label = "irr_cat_icon_tint_${category.name}"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.985f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "irr_cat_scale_${category.name}"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        tonalElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("emi_irr_category_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon(),
                    contentDescription = category.label,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.shortLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (category == IrrLoanCategory.OTHER) "Custom Loan" else "Loan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        cs.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        cs.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun IrrSolveModeToggle(
    selectedMode: IrrSolveMode,
    onSelectMode: (IrrSolveMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IrrSolveMode.entries.forEach { mode ->
                val active = mode == selectedMode
                val bg by animateColorAsState(
                    targetValue = if (active) cs.primary else cs.surfaceContainerHigh,
                    animationSpec = tween(200),
                    label = "irr_solve_mode_${mode.name}"
                )
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("emi_irr_solve_${mode.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IrrSummaryBreakdownCard(
    result: IrrEmiResult,
    palette: EmiPalette,
    isExportingPdf: Boolean,
    onCopy: (IrrEmiResult) -> Unit,
    onShare: (IrrEmiResult) -> Unit,
    onDownloadPdf: (IrrEmiResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val animatedLtv by animateFloatAsState(
        targetValue = (result.ltvPct / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "irr_ltv_progress"
    )

    FreshCardSurface(modifier = modifier.testTag("emi_irr_result_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: Category icon + title + LTV badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = result.category.icon(),
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.categoryDisplayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (result.itemDetail.isNotBlank()) append("${result.itemDetail} • ")
                            append("${result.tenureMonths} Months")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.primaryContainer,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "IRR ${EmiMathEngine.formatPercent(result.annualizedIrrPct)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Reference 6-metric clean financial summary panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    IrrKeyValueRow(
                        label = "EMI",
                        value = EmiMathEngine.formatInr(result.monthlyEmi),
                        emphasized = true,
                        valueTestTag = "emi_irr_summary_emi"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    IrrKeyValueRow(
                        label = "Down Payment",
                        value = EmiMathEngine.formatInr(result.downPayment),
                        valueTestTag = "emi_irr_summary_down_payment"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    IrrKeyValueRow(
                        label = "Interest",
                        value = EmiMathEngine.formatInr(result.totalInterest),
                        valueTestTag = "emi_irr_interest_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    IrrKeyValueRow(
                        label = "Margin Money",
                        value = EmiMathEngine.formatInr(result.marginMoney),
                        valueTestTag = "emi_irr_summary_margin_money"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    IrrKeyValueRow(
                        label = "IRR",
                        value = EmiMathEngine.formatPercent(result.annualizedIrrPct),
                        accented = true,
                        valueTestTag = "emi_irr_annual_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    IrrKeyValueRow(
                        label = "Loan to Value",
                        value = EmiMathEngine.formatPercent(result.ltvPct, decimals = 0),
                        emphasized = true,
                        valueTestTag = "emi_irr_summary_ltv"
                    )
                }
            }

            // LTV bar indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Loan Amount: ${EmiMathEngine.formatInr(result.loanAmount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "Price: ${EmiMathEngine.formatInr(result.productPrice)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = cs.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedLtv },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = cs.primary,
                    trackColor = cs.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }

            // Secondary rate & cash-flow metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmiMetricTile(
                    label = "Monthly IRR",
                    value = EmiMathEngine.formatPercent(result.monthlyIrrPct, decimals = 3),
                    accented = true,
                    modifier = Modifier.weight(1f)
                )
                EmiMetricTile(
                    label = "Effective APY",
                    value = EmiMathEngine.formatPercent(result.effectiveAnnualAprPct),
                    accented = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmiMetricTile(
                    label = "Net Disbursed",
                    value = EmiMathEngine.formatInr(result.netDisbursed),
                    accented = false,
                    modifier = Modifier.weight(1f)
                )
                EmiMetricTile(
                    label = "Total Repayment",
                    value = EmiMathEngine.formatInr(result.totalRepayment),
                    accented = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = result.cashFlowSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            EmiExportActionsRow(
                isExportingPdf = isExportingPdf,
                onCopy = { onCopy(result) },
                onShare = { onShare(result) },
                onDownloadPdf = { onDownloadPdf(result) }
            )
        }
    }
}

@Composable
private fun IrrKeyValueRow(
    label: String,
    value: String,
    emphasized: Boolean = false,
    accented: Boolean = false,
    valueTestTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (emphasized || accented) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (emphasized || accented) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = when {
                accented -> cs.primary
                emphasized -> cs.onSurface
                else -> cs.onSurface
            },
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
        )
    }
}
