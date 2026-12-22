package com.example.editz.billing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Billing abstraction for optional FAZA Editz Pro features.
 */
interface BillingRepository {
    val isProUnlocked: Flow<Boolean>
    suspend fun refreshEntitlements()
    suspend fun launchPurchaseFlow(): Result<Boolean>
}

/**
 * Offline stub implementation with zero live billing or ad SDK keys.
 * TODO(developer): Wire Google Play BillingClient (`com.android.billingclient:billing-ktx`)
 *  here using [ProFeatures.PLAY_BILLING_PRO_PRODUCT_ID] when ready to monetize.
 */
@Singleton
class StubBillingRepository @Inject constructor() : BillingRepository {

    private val _isProUnlocked = MutableStateFlow(!ProFeatures.ENABLE_PRO_GATING)
    override val isProUnlocked: Flow<Boolean> = _isProUnlocked.asStateFlow()

    override suspend fun refreshEntitlements() {
        // TODO(developer): Query BillingClient.queryPurchasesAsync() in production
        _isProUnlocked.value = !ProFeatures.ENABLE_PRO_GATING
    }

    override suspend fun launchPurchaseFlow(): Result<Boolean> {
        // TODO(developer): Launch BillingClient.launchBillingFlow() with Play Console SKU
        return Result.success(_isProUnlocked.value)
    }
}
