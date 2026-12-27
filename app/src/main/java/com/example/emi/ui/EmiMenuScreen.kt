package com.example.emi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.emi.model.EmiRoute
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.rememberAdaptiveMetrics

@Composable
internal fun EmiMenuScreen(
    onOpenRoute: (EmiRoute) -> Unit,
    onBackToWork: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.emi_mod_menu_title),
                subtitle = stringResource(R.string.emi_mod_menu_subtitle),
                onBack = onBackToWork,
                backTestTag = "emi_menu_back_button",
                badgeText = "₹ INR"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FreshSectionLabel(title = stringResource(R.string.emi_mod_menu_section))

                StaggeredEntrance(index = 0) {
                    FreshActionCard(
                        tone = BentoTone.SKY_BLUE,
                        icon = Icons.Rounded.Calculate,
                        title = stringResource(R.string.emi_mod_standard_title),
                        subtitle = stringResource(R.string.emi_mod_standard_desc),
                        circularIconBadge = true,
                        trailingBadgeText = "EMI",
                        onClick = { onOpenRoute(EmiRoute.STANDARD) },
                        testTag = "emi_menu_card_standard"
                    )
                }

                StaggeredEntrance(index = 1) {
                    FreshActionCard(
                        tone = BentoTone.LAVENDER,
                        icon = Icons.Rounded.TrendingUp,
                        title = stringResource(R.string.emi_mod_irr_title),
                        subtitle = stringResource(R.string.emi_mod_irr_desc),
                        circularIconBadge = true,
                        trailingBadgeText = "IRR",
                        onClick = { onOpenRoute(EmiRoute.IRR) },
                        testTag = "emi_menu_card_irr"
                    )
                }

                StaggeredEntrance(index = 2) {
                    FreshActionCard(
                        tone = BentoTone.MINT_TEAL,
                        icon = Icons.Rounded.CompareArrows,
                        title = stringResource(R.string.emi_mod_flat_reducing_title),
                        subtitle = stringResource(R.string.emi_mod_flat_reducing_desc),
                        circularIconBadge = true,
                        trailingBadgeText = "VS",
                        onClick = { onOpenRoute(EmiRoute.FLAT_REDUCING) },
                        testTag = "emi_menu_card_flat_reducing"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                StaggeredEntrance(index = 3) {
                    FreshCardSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Accurate Cash-Flow Math",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Real-time calculations, zero-interest loan support, Indian Rupee (₹) formatting, and numerical IRR solver.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Export & Share Schedules",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Copy summaries, share results, or download printable multi-page PDF amortization schedules.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
