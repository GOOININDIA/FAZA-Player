package com.example.browser.engine

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.browser.model.AdBlockRuleType
import com.example.browser.model.BrowserCustomBlockRule
import java.io.ByteArrayInputStream
import java.util.Locale
import org.json.JSONObject

enum class BlockedCategory {
    AD,
    TRACKER,
    POPUP,
    CUSTOM_RULE
}

data class BlockDecision(
    val blocked: Boolean,
    val category: BlockedCategory? = null,
    val estimatedBytesSaved: Long = 0L
) {
    companion object {
        val ALLOW = BlockDecision(blocked = false)
    }
}

data class AdBlockRuleSnapshot(
    val adBlockEnabled: Boolean = false,
    val blockedWebsites: Set<String> = emptySet(),
    val whitelistedWebsites: Set<String> = emptySet(),
    val customUrlFilters: List<String> = emptyList(),
    val elementRules: List<BrowserCustomBlockRule> = emptyList()
)

object BrowserAdBlockEngine {

    private val protectedEssentialHosts = setOf(
        "accounts.google.com",
        "appleid.apple.com",
        "login.microsoftonline.com",
        "challenges.cloudflare.com",
        "hcaptcha.com",
        "recaptcha.net",
        "www.recaptcha.net",
        "googlevideo.com",
        "vimeocdn.com"
    )

    private val adNetworkHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "criteo.com",
        "outbrain.com",
        "taboola.com",
        "media.net",
        "amazon-adsystem.com",
        "adcolony.com",
        "applovin.com",
        "unityads.unity3d.com",
        "vungle.com",
        "inmobi.com",
        "mopub.com",
        "smaato.net",
        "mgid.com",
        "revcontent.com",
        "adsafeprotected.com",
        "moatads.com",
        "yieldmo.com",
        "bidswitch.net",
        "casalemedia.com",
        "lijit.com",
        "sharethrough.com",
        "triplelift.com",
        "33across.com",
        "smartadserver.com",
        "teads.tv",
        "spotxchange.com",
        "adform.net",
        "advertising.com",
        "zedo.com",
        "buysellads.com",
        "carbonads.net",
        "adroll.com",
        "ads.yahoo.com"
    )

    private val trackerHosts = setOf(
        "google-analytics.com",
        "googletagmanager.com",
        "analytics.google.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "analytics.tiktok.com",
        "ads-twitter.com",
        "analytics.twitter.com",
        "bat.bing.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "fullstory.com",
        "clarity.ms",
        "mouseflow.com",
        "crazyegg.com",
        "scorecardresearch.com",
        "quantserve.com",
        "omtrdc.net",
        "demdex.net",
        "krxd.net",
        "bluekai.com",
        "newrelic.com",
        "nr-data.net",
        "chartbeat.com",
        "addthis.com",
        "sharethis.com",
        "mc.yandex.ru"
    )

    private val popupAndRedirectAdHosts = setOf(
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "onclickads.net",
        "adcash.com",
        "juicyads.com",
        "exoclick.com",
        "adsterra.com"
    )

    private val thirdPartyAdPathMarkers = listOf(
        "/pagead/",
        "/gampad/",
        "/pcs/click",
        "/ads/banner",
        "/adserver/",
        "/popunder",
        "/prebid"
    )

    private val defaultCosmeticSelectors = listOf(
        "ins.adsbygoogle",
        "[id^=\"div-gpt-ad\"]",
        "[data-ad-slot]",
        "[data-google-query-id]",
        ".ad-banner",
        ".advertisement-banner",
        ".sponsored-banner"
    )

    private val allowedCssSelectorChars = Regex("^[a-zA-Z0-9 .#_\\-\\[\\]=\"':*>,+~()]+$")

    fun compileSnapshot(
        adBlockEnabled: Boolean,
        rules: List<BrowserCustomBlockRule>
    ): AdBlockRuleSnapshot {
        val activeRules = rules.filter { it.enabled }
        val blockedSites = linkedSetOf<String>()
        val whitelistedSites = linkedSetOf<String>()
        val urlFilters = mutableListOf<String>()
        val elementRules = mutableListOf<BrowserCustomBlockRule>()

        for (rule in activeRules) {
            when (rule.type) {
                AdBlockRuleType.BLOCK_WEBSITE -> {
                    normalizeDomainPattern(rule.pattern).takeIf { it.isNotEmpty() }?.let {
                        blockedSites += it
                    }
                }
                AdBlockRuleType.WHITELIST_WEBSITE -> {
                    normalizeDomainPattern(rule.pattern).takeIf { it.isNotEmpty() }?.let {
                        whitelistedSites += it
                    }
                }
                AdBlockRuleType.CUSTOM_URL_FILTER -> {
                    rule.pattern.trim().lowercase(Locale.US).takeIf { it.isNotEmpty() }?.let {
                        urlFilters += it
                    }
                }
                AdBlockRuleType.BLOCK_ELEMENT -> {
                    sanitizeCssSelector(rule.pattern)?.let { safeSelector ->
                        elementRules += rule.copy(
                            pattern = safeSelector,
                            targetDomain = normalizeDomainPattern(rule.targetDomain)
                        )
                    }
                }
            }
        }

        return AdBlockRuleSnapshot(
            adBlockEnabled = adBlockEnabled,
            blockedWebsites = blockedSites,
            whitelistedWebsites = whitelistedSites,
            customUrlFilters = urlFilters,
            elementRules = elementRules
        )
    }

    fun normalizeDomainPattern(rawInput: String?): String {
        val trimmed = rawInput?.trim()?.lowercase(Locale.US).orEmpty()
        if (trimmed.isEmpty()) return ""
        val parsedHost = if (trimmed.contains("://")) {
            runCatching { Uri.parse(trimmed).host }.getOrNull().orEmpty()
        } else {
            trimmed.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        }
        return parsedHost.removePrefix("www.").trim().trimEnd('.')
    }

    fun extractHost(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return runCatching { Uri.parse(url).host }.getOrNull()
            ?.lowercase(Locale.US)
            ?.removePrefix("www.")
            ?.trim()
            .orEmpty()
    }

    fun hostMatchesDomain(host: String, domain: String): Boolean {
        if (host.isBlank() || domain.isBlank()) return false
        val cleanHost = host.lowercase(Locale.US).removePrefix("www.")
        val cleanDomain = domain.lowercase(Locale.US).removePrefix("www.")
        return cleanHost == cleanDomain || cleanHost.endsWith(".$cleanDomain")
    }

    fun isPageWhitelisted(pageUrl: String?, snapshot: AdBlockRuleSnapshot): Boolean {
        val host = extractHost(pageUrl)
        if (host.isBlank()) return false
        return snapshot.whitelistedWebsites.any { domain -> hostMatchesDomain(host, domain) }
    }

    fun shouldBlockMainFrameNavigation(
        targetUrl: String,
        isRedirect: Boolean,
        snapshot: AdBlockRuleSnapshot
    ): BlockDecision {
        if (!snapshot.adBlockEnabled) return BlockDecision.ALLOW
        val host = extractHost(targetUrl)
        if (host.isBlank()) return BlockDecision.ALLOW

        if (snapshot.blockedWebsites.any { domain -> hostMatchesDomain(host, domain) }) {
            return BlockDecision(blocked = true, category = BlockedCategory.CUSTOM_RULE, estimatedBytesSaved = 65_000L)
        }

        if (isRedirect && isPopupOrAdHost(host)) {
            return BlockDecision(blocked = true, category = BlockedCategory.POPUP, estimatedBytesSaved = 65_000L)
        }

        if (isPopupOrRedirectAdUrl(targetUrl, host) && !hostMatchesAny(host, protectedEssentialHosts)) {
            return BlockDecision(blocked = true, category = BlockedCategory.POPUP, estimatedBytesSaved = 65_000L)
        }

        return BlockDecision.ALLOW
    }

    fun evaluateSubResourceRequest(
        requestUrl: String,
        pageUrl: String?,
        isMainFrame: Boolean,
        snapshot: AdBlockRuleSnapshot
    ): BlockDecision {
        if (!snapshot.adBlockEnabled || isMainFrame) return BlockDecision.ALLOW
        if (!BrowserUrlHelper.isSafeWebViewUrl(requestUrl)) return BlockDecision.ALLOW

        val pageHost = extractHost(pageUrl)
        if (pageHost.isNotBlank() && snapshot.whitelistedWebsites.any { hostMatchesDomain(pageHost, it) }) {
            return BlockDecision.ALLOW
        }

        val reqHost = extractHost(requestUrl)
        if (reqHost.isBlank()) return BlockDecision.ALLOW

        // Never break login/OAuth, CAPTCHAs, or primary video CDN streams
        if (hostMatchesAny(reqHost, protectedEssentialHosts)) {
            return BlockDecision.ALLOW
        }

        // User-blocked website sub-resources
        if (snapshot.blockedWebsites.any { domain -> hostMatchesDomain(reqHost, domain) }) {
            return BlockDecision(blocked = true, category = BlockedCategory.CUSTOM_RULE, estimatedBytesSaved = 45_000L)
        }

        // User custom URL filters
        val urlLower = requestUrl.lowercase(Locale.US)
        if (snapshot.customUrlFilters.any { pattern -> matchesUrlFilter(urlLower, reqHost, pattern) }) {
            return BlockDecision(blocked = true, category = BlockedCategory.CUSTOM_RULE, estimatedBytesSaved = 45_000L)
        }

        // Pop-up & redirect ad networks
        if (hostMatchesAny(reqHost, popupAndRedirectAdHosts)) {
            return BlockDecision(blocked = true, category = BlockedCategory.POPUP, estimatedBytesSaved = 65_000L)
        }

        // Built-in tracker domains
        if (hostMatchesAny(reqHost, trackerHosts)) {
            return BlockDecision(blocked = true, category = BlockedCategory.TRACKER, estimatedBytesSaved = 18_000L)
        }

        // Built-in ad networks
        if (hostMatchesAny(reqHost, adNetworkHosts)) {
            return BlockDecision(blocked = true, category = BlockedCategory.AD, estimatedBytesSaved = 48_000L)
        }

        // Third-party banner/ad path patterns (skipped for same-site assets so site layouts stay intact)
        val isThirdParty = pageHost.isNotBlank() && !isSameRegisteredSite(pageHost, reqHost)
        if (isThirdParty && thirdPartyAdPathMarkers.any { marker -> urlLower.contains(marker) }) {
            return BlockDecision(blocked = true, category = BlockedCategory.AD, estimatedBytesSaved = 35_000L)
        }

        return BlockDecision.ALLOW
    }

    fun isPopupOrAdHost(host: String): Boolean {
        if (host.isBlank()) return false
        return hostMatchesAny(host, popupAndRedirectAdHosts) || hostMatchesAny(host, adNetworkHosts)
    }

    private fun isPopupOrRedirectAdUrl(url: String, host: String): Boolean {
        if (hostMatchesAny(host, popupAndRedirectAdHosts)) return true
        val lower = url.lowercase(Locale.US)
        return (host == "doubleclick.net" || host.endsWith(".doubleclick.net")) &&
            (lower.contains("/pcs/click") || lower.contains("/gampad/"))
    }

    fun matchesUrlFilter(urlLower: String, reqHost: String, rawPattern: String): Boolean {
        val pattern = rawPattern.trim().lowercase(Locale.US)
        if (pattern.isEmpty()) return false

        if (!pattern.contains('*') && !pattern.contains('/') && !pattern.contains('?')) {
            val cleanDomain = pattern.removePrefix("www.")
            if (hostMatchesDomain(reqHost, cleanDomain)) return true
        }

        if (!pattern.contains('*')) {
            return urlLower.contains(pattern)
        }

        val tokens = pattern.split('*').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        var searchIndex = 0
        for ((index, token) in tokens.withIndex()) {
            val found = urlLower.indexOf(token, startIndex = searchIndex)
            if (found < 0) return false
            if (index == 0 && !pattern.startsWith('*') && !pattern.startsWith("http") &&
                found > 0 && !urlLower.startsWith("https://$token") && !urlLower.startsWith("http://$token")
            ) {
                // Allow matching right after scheme when pattern starts with domain/path without leading *
                val schemeIdx = urlLower.indexOf("://")
                if (schemeIdx < 0 || found != schemeIdx + 3) {
                    return false
                }
            }
            searchIndex = found + token.length
        }
        return true
    }

    fun sanitizeCssSelector(rawSelector: String?): String? {
        val trimmed = rawSelector?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 180) return null
        if (trimmed.contains('{') || trimmed.contains('}') || trimmed.contains(';') ||
            trimmed.contains('<') || trimmed.contains('>') && trimmed.contains("</")
        ) {
            // Note: '>' child combinator is valid CSS, only block HTML/script tags like </style> or <script
            if (trimmed.contains('<') || trimmed.contains('{') || trimmed.contains('}') || trimmed.contains(';')) {
                return null
            }
        }
        if (!allowedCssSelectorChars.matches(trimmed)) return null
        return trimmed
    }

    fun buildElementHidingCss(pageUrl: String?, snapshot: AdBlockRuleSnapshot): String? {
        if (!snapshot.adBlockEnabled) return null
        val pageHost = extractHost(pageUrl)
        if (pageHost.isNotBlank() && snapshot.whitelistedWebsites.any { hostMatchesDomain(pageHost, it) }) {
            return null
        }

        val customSelectors = snapshot.elementRules
            .filter { rule ->
                rule.enabled && (rule.targetDomain.isBlank() ||
                    (pageHost.isNotBlank() && hostMatchesDomain(pageHost, rule.targetDomain)))
            }
            .mapNotNull { sanitizeCssSelector(it.pattern) }

        val allSelectors = (defaultCosmeticSelectors + customSelectors).distinct()
        if (allSelectors.isEmpty()) return null
        return allSelectors.joinToString(separator = ", ") +
            " { display: none !important; visibility: hidden !important; }"
    }

    fun buildCssInjectionScript(css: String): String {
        val quotedCss = JSONObject.quote(css)
        return """
            (function() {
                try {
                    var id = 'faza-adblock-style';
                    var existing = document.getElementById(id);
                    if (!existing) {
                        existing = document.createElement('style');
                        existing.id = id;
                        (document.head || document.documentElement).appendChild(existing);
                    }
                    existing.textContent = $quotedCss;
                } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildRemoveCssInjectionScript(): String {
        return """
            (function() {
                try {
                    var el = document.getElementById('faza-adblock-style');
                    if (el && el.parentNode) { el.parentNode.removeChild(el); }
                } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildBlockedWebResourceResponse(requestUrl: String): WebResourceResponse {
        val lower = requestUrl.lowercase(Locale.US).substringBefore('?')
        val mime = when {
            lower.endsWith(".js") -> "application/javascript"
            lower.endsWith(".css") -> "text/css"
            else -> "text/plain"
        }
        return WebResourceResponse(mime, "utf-8", ByteArrayInputStream(ByteArray(0)))
    }

    private fun hostMatchesAny(host: String, domainSet: Set<String>): Boolean {
        for (domain in domainSet) {
            if (hostMatchesDomain(host, domain)) return true
        }
        return false
    }

    private fun isSameRegisteredSite(hostA: String, hostB: String): Boolean {
        if (hostA == hostB) return true
        val tailA = hostA.split('.').takeLast(2).joinToString(".")
        val tailB = hostB.split('.').takeLast(2).joinToString(".")
        return tailA.isNotEmpty() && tailA == tailB
    }
}
