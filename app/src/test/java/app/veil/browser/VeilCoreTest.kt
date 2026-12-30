package app.veil.browser

import app.veil.browser.core.AdBlocker
import app.veil.browser.core.DohProvider
import app.veil.browser.core.GlobalPrivacySettings
import app.veil.browser.core.PrivacyEngine
import app.veil.browser.core.RuleCategory
import app.veil.browser.core.SiteShield
import app.veil.browser.core.VpnManager
import app.veil.browser.core.VpnState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilCoreTest {
    @Test
    fun adBlockerBlocksAdsTrackersAndRespectsExceptions() {
        val blocker = AdBlocker()
        val shield = SiteShield(domain = "news.example")

        val ad = blocker.evaluate("https://pagead2.doubleclick.net/banner.js", shield)
        assertTrue(ad.blocked)
        assertEquals(RuleCategory.AD, ad.category)

        val tracker = blocker.evaluate("https://pixel.facebook.com/tr?ev=PageView", shield)
        assertTrue(tracker.blocked)
        assertEquals(RuleCategory.TRACKER, tracker.category)

        val allow = blocker.evaluate("https://safe.doubleclick.net/health", shield)
        assertFalse(allow.blocked)
        assertTrue(allow.allowedByException)

        val allowedSite = blocker.evaluate("https://example.org/app.js", shield)
        assertFalse(allowedSite.blocked)
        assertFalse(allowedSite.allowedByException)

        val loweredShield = shield.copy(blockAds = false)
        assertFalse(blocker.evaluate("https://pagead2.doubleclick.net/banner.js", loweredShield).blocked)

        val css = blocker.cosmeticCssInjectionScript("news.example")
        assertTrue(css.contains(".ad-banner"))
        assertTrue(css.contains("display:none !important"))
    }

    @Test
    fun privacyEngineUpgradesHttpsAndStripsTrackingParams() {
        val settings = GlobalPrivacySettings()
        val sanitized = PrivacyEngine.sanitizeUrl(
            "http://shop.example/item?sku=7&utm_source=email&fbclid=abc123&gclid=xyz#specs",
            settings,
        )
        assertTrue(sanitized.upgradedHttps)
        assertEquals("https://shop.example/item?sku=7#specs", sanitized.url)
        assertEquals(listOf("utm_source", "fbclid", "gclid"), sanitized.strippedParams)

        val search = PrivacyEngine.resolveUserInput("privacy browser", settings)
        assertTrue(search.url.startsWith("https://duckduckgo.com/?q="))

        val shield = SiteShield("news.example")
        assertTrue(PrivacyEngine.allowCookie("news.example", "cdn.news.example", shield))
        assertFalse(PrivacyEngine.allowCookie("news.example", "tracker.other.example", shield))

        val headers = PrivacyEngine.privacyHeaders(settings, shield)
        assertEquals("1", headers["DNT"])
        assertEquals("1", headers["Sec-GPC"])
    }

    @Test
    fun vpnKillSwitchAndConfigExportsWork() {
        val initial = VpnState()
        assertTrue(initial.killSwitch)
        assertFalse(initial.connected)
        assertFalse(initial.canSendTraffic)

        val connected = initial.copy(
            connected = true,
            activeServerId = "is-reykjavik",
            doh = DohProvider.QUAD9,
        )
        assertTrue(connected.canSendTraffic)

        val wg = VpnManager.exportWireGuardConfig(connected)
        assertTrue(wg.contains("[Interface]"))
        assertTrue(wg.contains("DNS = 9.9.9.9"))
        assertTrue(wg.contains("Reykjavik, Iceland"))

        val s5 = VpnManager.exportSocks5Uri(connected)
        assertTrue(s5.startsWith("socks5h://127.0.0.1:1080"))
        assertTrue(s5.contains("194.127.172.19"))
    }
}
