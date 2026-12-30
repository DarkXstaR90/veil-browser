package app.veil.browser.core

data class SiteShield(
    val domain: String,
    val blockAds: Boolean = true,
    val blockTrackers: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val blockFingerprinting: Boolean = true,
    val blockScripts: Boolean = false,
    val httpsOnly: Boolean = true,
)

data class SanitizedUrl(
    val url: String,
    val upgradedHttps: Boolean,
    val strippedParams: List<String>,
)

data class GlobalPrivacySettings(
    val httpsOnly: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val sendDnt: Boolean = true,
    val sendGpc: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
)

object PrivacyEngine {
    private val EXACT_TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "yclid",
        "mc_cid", "mc_eid", "igshid", "ref_src",
        "oly_anon_id", "oly_enc_id", "vero_id", "mkt_tok",
    )

    fun isTrackingParam(key: String): Boolean {
        val k = key.lowercase()
        return k.startsWith("utm_") || k in EXACT_TRACKING_PARAMS
    }

    fun resolveUserInput(input: String, settings: GlobalPrivacySettings): SanitizedUrl {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.equals("veil://home", ignoreCase = true)) {
            return SanitizedUrl(HOME_URL, false, emptyList())
        }
        val candidate = when {
            trimmed.startsWith("veil://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains(" ") || !trimmed.contains(".") ->
                "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(trimmed, "UTF-8")
            else -> "http://$trimmed"
        }
        return sanitizeUrl(candidate, settings)
    }

    fun sanitizeUrl(rawUrl: String, settings: GlobalPrivacySettings): SanitizedUrl {
        if (rawUrl.startsWith("veil://", ignoreCase = true)) {
            return SanitizedUrl(rawUrl, false, emptyList())
        }
        val upgraded = settings.httpsOnly && rawUrl.startsWith("http://", ignoreCase = true)
        val withScheme = if (upgraded) "https://" + rawUrl.substring(7) else rawUrl
        if (!settings.stripTrackingParams) {
            return SanitizedUrl(withScheme, upgraded, emptyList())
        }

        val hashIdx = withScheme.indexOf('#')
        val fragment = if (hashIdx >= 0) withScheme.substring(hashIdx) else ""
        val beforeHash = if (hashIdx >= 0) withScheme.substring(0, hashIdx) else withScheme
        val qIdx = beforeHash.indexOf('?')
        if (qIdx < 0) return SanitizedUrl(withScheme, upgraded, emptyList())

        val base = beforeHash.substring(0, qIdx)
        val parts = beforeHash.substring(qIdx + 1).split('&').filter { it.isNotEmpty() }
        val kept = mutableListOf<String>()
        val stripped = mutableListOf<String>()

        for (part in parts) {
            val key = part.substringBefore('=')
            if (isTrackingParam(key)) {
                stripped.add(key)
            } else {
                kept.add(part)
            }
        }

        val result = if (kept.isEmpty()) "$base$fragment" else "$base?${kept.joinToString("&")}$fragment"
        return SanitizedUrl(result, upgraded, stripped)
    }

    fun privacyHeaders(settings: GlobalPrivacySettings, shield: SiteShield): Map<String, String> {
        val headers = linkedMapOf(
            "Referrer-Policy" to "strict-origin-when-cross-origin",
        )
        if (settings.sendDnt) headers["DNT"] = "1"
        if (settings.sendGpc) headers["Sec-GPC"] = "1"
        if (shield.blockFingerprinting) {
            headers["Accept-Language"] = "en-US,en;q=0.9"
        }
        return headers
    }

    fun allowCookie(pageDomain: String, cookieDomain: String, shield: SiteShield): Boolean {
        if (!shield.blockThirdPartyCookies) return true
        return AdBlocker.hostMatches(cookieDomain, pageDomain) ||
            AdBlocker.hostMatches(pageDomain, cookieDomain)
    }

    const val HOME_URL = "veil://home"
}
