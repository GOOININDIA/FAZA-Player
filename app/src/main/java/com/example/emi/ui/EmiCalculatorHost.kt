package com.example.emi.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.emi.model.EmiRoute
import com.example.emi.viewmodel.EmiCalculatorViewModel

@Composable
fun FazaEmiCalculatorHost(
    viewModel: EmiCalculatorViewModel,
    onBackToWork: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearStatusMessage()
    }

    BackHandler {
        if (!viewModel.navigateBack()) {
            onBackToWork()
        }
    }

    AnimatedContent(
        targetState = state.currentRoute,
        transitionSpec = {
            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
        },
        label = "emi_route_transition"
    ) { route ->
        when (route) {
            EmiRoute.MENU -> EmiMenuScreen(
                onOpenRoute = viewModel::openRoute,
                onBackToWork = onBackToWork
            )

            EmiRoute.STANDARD -> StandardEmiScreen(
                inputs = state.standardInputs,
                result = state.standardResult,
                error = state.standardError,
                isExportingPdf = state.isExportingPdf,
                onUpdateInputs = viewModel::updateStandardInputs,
                onCalculate = viewModel::calculateStandardExplicit,
                onReset = viewModel::resetStandard,
                onClearAll = viewModel::clearStandard,
                onCopy = { r ->
                    viewModel.copySummary(context, "EMI Summary", viewModel.buildStandardSummaryText(r))
                },
                onShare = { r ->
                    viewModel.shareSummary(context, "EMI Calculator Summary", viewModel.buildStandardSummaryText(r))
                },
                onDownloadPdf = { r ->
                    viewModel.exportPdf(context, viewModel.buildStandardPdfReport(r))
                },
                onBack = { viewModel.openRoute(EmiRoute.MENU) }
            )

            EmiRoute.IRR -> IrrEmiScreen(
                inputs = state.irrInputs,
                result = state.irrResult,
                error = state.irrError,
                isExportingPdf = state.isExportingPdf,
                onSelectCategory = viewModel::selectIrrCategory,
                onSetSolveMode = viewModel::setIrrSolveMode,
                onProductPriceChange = viewModel::onIrrProductPriceChanged,
                onDownPaymentChange = viewModel::onIrrDownPaymentChanged,
                onLoanAmountChange = viewModel::onIrrLoanAmountChanged,
                onMonthlyEmiChange = viewModel::onIrrMonthlyEmiChanged,
                onInterestRateChange = viewModel::onIrrInterestRateChanged,
                onChargeChange = viewModel::onIrrChargeChanged,
                onUpdateInputs = viewModel::updateIrrInputs,
                onCalculate = viewModel::calculateIrrExplicit,
                onReset = viewModel::resetIrr,
                onClearAll = viewModel::clearIrr,
                onCopy = { r ->
                    viewModel.copySummary(context, "IRR Summary", viewModel.buildIrrSummaryText(r))
                },
                onShare = { r ->
                    viewModel.shareSummary(context, "${r.categoryDisplayName} IRR Summary", viewModel.buildIrrSummaryText(r))
                },
                onDownloadPdf = { r ->
                    viewModel.exportPdf(context, viewModel.buildIrrPdfReport(r))
                },
                onBack = { viewModel.openRoute(EmiRoute.MENU) }
            )

            EmiRoute.FLAT_REDUCING -> FlatReducingEmiScreen(
                inputs = state.flatReducingInputs,
                result = state.flatReducingResult,
                error = state.flatReducingError,
                isExportingPdf = state.isExportingPdf,
                onSelectMode = viewModel::setFlatReducingMode,
                onUpdateInputs = viewModel::updateFlatReducingInputs,
                onCalculate = viewModel::calculateFlatReducingExplicit,
                onReset = viewModel::resetFlatReducing,
                onClearAll = viewModel::clearFlatReducing,
                onCopy = { r ->
                    viewModel.copySummary(context, "${r.mode.label} Summary", viewModel.buildFlatReducingSummaryText(r))
                },
                onShare = { r ->
                    viewModel.shareSummary(context, "${r.mode.label} EMI Summary", viewModel.buildFlatReducingSummaryText(r))
                },
                onDownloadPdf = { r ->
                    viewModel.exportPdf(context, viewModel.buildFlatReducingPdfReport(r))
                },
                onBack = { viewModel.openRoute(EmiRoute.MENU) }
            )
        }
    }
}
