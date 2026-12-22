package com.example.editz.billing

/**
 * Optional monetization feature flag configuration for FAZA Editz.
 * All core photo editing features work out of the box when [isProEnabled] is false,
 * or can be unlocked via [BillingRepository].
 *
 * TODO(developer): Replace placeholder flags and configure your own AdMob App ID /
 *  Google Play Billing Product IDs before enabling paid tiers in production.
 *  Never commit live billing/ad keys directly in source code; use Secrets / Play Console.
 */
object ProFeatures {
    // TODO(developer): Toggle or bind remotely once Play Billing SKUs are configured
    const val ENABLE_PRO_GATING: Boolean = false

    // TODO(developer): Replace with your Google Play Console in-app product ID
    const val PLAY_BILLING_PRO_PRODUCT_ID: String = "TODO_FAZA_EDITZ_PRO_LIFETIME"

    // TODO(developer): Replace with your AdMob Rewarded / Banner Unit ID if using ads
    const val ADMOB_BANNER_UNIT_ID: String = "TODO_ADMOB_BANNER_UNIT_ID"
}
