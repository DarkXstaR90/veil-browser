package app.veil.browser.core

enum class RuleCategory(val label: String) {
    AD("Ad"),
    TRACKER("Tracker"),
    ANALYTICS("Analytics"),
    MALWARE("Malware"),
    FINGERPRINT("Fingerprint"),
}

enum class RuleKind {
    DOMAIN_BLOCK,
    DOMAIN_ALLOW,
    PATH_CONTAINS,
    COSMETIC,
}

data class FilterRule(
    val raw: String,
    val kind: RuleKind,
    val pattern: String,
    val category: RuleCategory,
    val siteDomain: String = "",
)

data class BlockDecision(
    val blocked: Boolean,
    val allowedByException: Boolean,
    val matchedRule: String,
    val category: RuleCategory,
)

class AdBlocker(initialRules: List<String> = DEFAULT_RULES) {
    private val _rules = mutableListOf<FilterRule>()
    val rules: List<FilterRule> get() = _rules.toList()

    init {
        initialRules.forEach(::addRuleLine)
    }

    fun addRuleLine(line: String): FilterRule? {
        val parsed = parseRule(line) ?: return null
        if (_rules.none { it.raw == parsed.raw }) {
            _rules.add(0, parsed)
        }
        return parsed
    }

    fun removeRule(raw: String) {
        _rules.removeAll { it.raw == raw }
    }

    fun cosmeticSelectorsFor(pageHost: String): List<String> =
        _rules.filter {
            it.kind == RuleKind.COSMETIC &&
                (it.siteDomain.isEmpty() || hostMatches(pageHost, it.siteDomain))
        }.map { it.pattern }

    fun cosmeticCssInjectionScript(pageHost: String): String {
        val selectors = cosmeticSelectorsFor(pageHost)
        if (selectors.isEmpty()) return ""
        val css = selectors.joinToString(",") { it } + "{display:none !important;visibility:hidden !important;}"
        val escaped = css.replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function(){
              var id = 'veil-cosmetic-filters';
              var el = document.getElementById(id);
              if (!el) {
                el = document.createElement('style');
                el.id = id;
                (document.head || document.documentElement).appendChild(el);
              }
              el.textContent = '$escaped';
            })();
        """.trimIndent()
    }

    fun evaluate(url: String, shield: SiteShield): BlockDecision {
        val host = extractHost(url)
        val lowerUrl = url.lowercase()

        for (rule in _rules) {
            if (rule.kind == RuleKind.DOMAIN_ALLOW && hostMatches(host, rule.pattern)) {
                return BlockDecision(false, true, rule.raw, rule.category)
            }
        }

        for (rule in _rules) {
            val matched = when (rule.kind) {
                RuleKind.DOMAIN_BLOCK -> hostMatches(host, rule.pattern)
                RuleKind.PATH_CONTAINS -> lowerUrl.contains(rule.pattern)
                else -> false
            }
            if (!matched) continue
            val enabled = when (rule.category) {
                RuleCategory.AD -> shield.blockAds
                RuleCategory.TRACKER, RuleCategory.ANALYTICS -> shield.blockTrackers
                RuleCategory.FINGERPRINT -> shield.blockFingerprinting
                RuleCategory.MALWARE -> true
            }
            if (enabled) {
                return BlockDecision(true, false, rule.raw, rule.category)
            }
        }

        return BlockDecision(false, false, "", RuleCategory.AD)
    }

    companion object {
        val DEFAULT_RULES = listOf(
            "||doubleclick.net^",
            "||googlesyndication.com^",
            "||googleadservices.com^",
            "||adservice.google.com^",
            "||google-analytics.com^",
            "||googletagmanager.com^",
            "||connect.facebook.net^",
            "||pixel.facebook.com^",
            "||ads-twitter.com^",
            "||analytics.tiktok.com^",
            "||bat.bing.com^",
            "||hotjar.com^",
            "||mixpanel.com^",
            "||segment.io^",
            "||fingerprintjs.com^",
            "||coinhive.com^",
            "||scorecardresearch.com^",
            "||outbrain.com^",
            "||taboola.com^",
            "@@||safe.doubleclick.net^",
            "/pagead/",
            "/tracking-pixel",
            "/telemetry/collect",
            "##.ad-banner",
            "##.sponsored-slot",
            "##.cookie-consent-overlay",
            "##[data-ad-slot]",
        )

        fun extractHost(url: String): String {
            if (url.startsWith("veil://")) return "veil.internal"
            val afterScheme = when {
                url.startsWith("https://", ignoreCase = true) -> url.substring(8)
                url.startsWith("http://", ignoreCase = true) -> url.substring(7)
                else -> url
            }
            val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            return authority.substringBefore(':').lowercase()
        }

        fun hostMatches(host: String, domain: String): Boolean {
            val h = host.lowercase()
            val d = domain.lowercase()
            return h == d || (h.length > d.length && h.endsWith(".$d"))
        }

        fun parseRule(line: String): FilterRule? {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("!") || trimmed.startsWith("[")) return null
            if (trimmed.contains("##")) {
                val site = trimmed.substringBefore("##").trim().lowercase()
                val selector = trimmed.substringAfter("##").trim()
                if (selector.isEmpty()) return null
                return FilterRule(trimmed, RuleKind.COSMETIC, selector, RuleCategory.AD, site)
            }
            if (trimmed.startsWith("@@||")) {
                val pattern = trimmed.substring(4).removeSuffix("^").lowercase()
                if (pattern.isEmpty()) return null
                return FilterRule(trimmed, RuleKind.DOMAIN_ALLOW, pattern, RuleCategory.AD)
            }
            if (trimmed.startsWith("||")) {
                val pattern = trimmed.substring(2).removeSuffix("^").lowercase()
                if (pattern.isEmpty()) return null
                return FilterRule(trimmed, RuleKind.DOMAIN_BLOCK, pattern, inferCategory(pattern))
            }
            return FilterRule(trimmed, RuleKind.PATH_CONTAINS, trimmed.lowercase(), inferCategory(trimmed))
        }

        private fun inferCategory(pattern: String): RuleCategory {
            val p = pattern.lowercase()
            return when {
                p.contains("malware") || p.contains("phish") || p.contains("coinhive") -> RuleCategory.MALWARE
                p.contains("fingerprint") || p.contains("fp.") || p.contains("canvas") -> RuleCategory.FINGERPRINT
                p.contains("analytics") || p.contains("telemetry") || p.contains("metrics") || p.contains("gtag") -> RuleCategory.ANALYTICS
                p.contains("track") || p.contains("pixel") || p.contains("beacon") || p.contains("hotjar") || p.contains("facebook") || p.contains("bing") -> RuleCategory.TRACKER
                else -> RuleCategory.AD
            }
        }
    }
}
