package app.veil.browser

import androidx.lifecycle.ViewModel
import app.veil.browser.core.AdBlocker
import app.veil.browser.core.BlockDecision
import app.veil.browser.core.DohProvider
import app.veil.browser.core.FilterRule
import app.veil.browser.core.GlobalPrivacySettings
import app.veil.browser.core.PrivacyEngine
import app.veil.browser.core.RuleCategory
import app.veil.browser.core.SiteShield
import app.veil.browser.core.VpnManager
import app.veil.browser.core.VpnState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BrowserSheet {
    NONE,
    SHIELDS,
    VPN,
    ADBLOCK,
    TABS,
}

data class RequestLogEntry(
    val url: String,
    val blocked: Boolean,
    val allowedByException: Boolean,
    val category: RuleCategory,
    val matchedRule: String,
)

data class BrowserTab(
    val id: Long,
    val url: String = PrivacyEngine.HOME_URL,
    val title: String = "Veil Privacy",
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedOnPage: Int = 0,
    val upgradedHttps: Boolean = false,
    val strippedParams: List<String> = emptyList(),
)

data class VeilUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab(id = 1L)),
    val activeTabId: Long = 1L,
    val nextTabId: Long = 2L,
    val globalSettings: GlobalPrivacySettings = GlobalPrivacySettings(),
    val siteOverrides: Map<String, SiteShield> = emptyMap(),
    val vpn: VpnState = VpnState(),
    val rules: List<FilterRule> = emptyList(),
    val requestLog: List<RequestLogEntry> = emptyList(),
    val totalBlocked: Int = 0,
    val totalParamsStripped: Int = 0,
    val totalHttpsUpgrades: Int = 0,
    val shredCount: Int = 0,
    val activeSheet: BrowserSheet = BrowserSheet.NONE,
    val toastMessage: String? = null,
    val darkTheme: Boolean = true,
    val pendingShredCounter: Int = 0,
    val reloadTrigger: Int = 0,
    val navCommand: NavigationCommand? = null,
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val activeHost: String
        get() = AdBlocker.extractHost(activeTab.url)

    fun shieldFor(domain: String): SiteShield {
        val key = domain.lowercase()
        return siteOverrides[key] ?: SiteShield(
            domain = key,
            httpsOnly = globalSettings.httpsOnly,
            blockThirdPartyCookies = globalSettings.blockThirdPartyCookies,
        )
    }

    val activeShield: SiteShield
        get() = shieldFor(activeHost)
}

data class NavigationCommand(
    val seq: Long,
    val tabId: Long,
    val url: String,
    val headers: Map<String, String>,
)

class BrowserViewModel : ViewModel() {
    val adBlocker = AdBlocker()
    private var navSeq = 0L

    private val _uiState = MutableStateFlow(VeilUiState(rules = adBlocker.rules))
    val uiState: StateFlow<VeilUiState> = _uiState.asStateFlow()

    fun openSheet(sheet: BrowserSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = BrowserSheet.NONE) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun newTab(initialUrl: String = PrivacyEngine.HOME_URL) {
        val id = _uiState.value.nextTabId
        val newTab = BrowserTab(id = id, url = initialUrl, title = if (initialUrl == PrivacyEngine.HOME_URL) "Veil Privacy" else AdBlocker.extractHost(initialUrl))
        _uiState.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = id,
                nextTabId = id + 1,
                activeSheet = BrowserSheet.NONE,
                requestLog = emptyList(),
            )
        }
        if (initialUrl != PrivacyEngine.HOME_URL) {
            navigate(initialUrl)
        }
    }

    fun selectTab(tabId: Long) {
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                activeSheet = BrowserSheet.NONE,
                requestLog = emptyList(),
            )
        }
    }

    fun closeTab(tabId: Long) {
        _uiState.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTab(id = state.nextTabId)
                state.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    nextTabId = state.nextTabId + 1,
                    requestLog = emptyList(),
                )
            } else {
                val nextActive = if (state.activeTabId == tabId) remaining.last().id else state.activeTabId
                state.copy(tabs = remaining, activeTabId = nextActive)
            }
        }
    }

    fun navigate(rawInput: String) {
        val current = _uiState.value
        val sanitized = PrivacyEngine.resolveUserInput(rawInput, current.globalSettings)
        val host = AdBlocker.extractHost(sanitized.url)
        val shield = current.shieldFor(host)
        val headers = PrivacyEngine.privacyHeaders(current.globalSettings, shield)

        val notes = mutableListOf<String>()
        if (sanitized.upgradedHttps) notes.add("Upgraded to HTTPS")
        if (sanitized.strippedParams.isNotEmpty()) {
            notes.add("Stripped ${sanitized.strippedParams.size} tracker param${if (sanitized.strippedParams.size > 1) "s" else ""}")
        }

        val seq = ++navSeq
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == state.activeTabId) {
                        tab.copy(
                            url = sanitized.url,
                            title = if (sanitized.url == PrivacyEngine.HOME_URL) "Veil Privacy" else host,
                            blockedOnPage = 0,
                            upgradedHttps = sanitized.upgradedHttps,
                            strippedParams = sanitized.strippedParams,
                            isLoading = sanitized.url != PrivacyEngine.HOME_URL && state.vpn.canSendTraffic,
                            progress = if (sanitized.url == PrivacyEngine.HOME_URL) 100 else 10,
                        )
                    } else tab
                },
                requestLog = emptyList(),
                totalParamsStripped = state.totalParamsStripped + sanitized.strippedParams.size,
                totalHttpsUpgrades = state.totalHttpsUpgrades + if (sanitized.upgradedHttps) 1 else 0,
                toastMessage = notes.takeIf { it.isNotEmpty() }?.joinToString(" • "),
                navCommand = if (sanitized.url != PrivacyEngine.HOME_URL) {
                    NavigationCommand(seq, state.activeTabId, sanitized.url, headers)
                } else null,
            )
        }
    }

    fun onWebPageStarted(tabId: Long, url: String) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) it.copy(url = url, isLoading = true, progress = 20) else it
                }
            )
        }
    }

    fun onWebPageProgress(tabId: Long, progress: Int) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) it.copy(progress = progress, isLoading = progress < 100) else it
                }
            )
        }
    }

    fun onWebPageFinished(tabId: Long, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = url,
                            title = title.ifBlank { AdBlocker.extractHost(url) },
                            isLoading = false,
                            progress = 100,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                        )
                    } else it
                }
            )
        }
    }

    fun interceptRequest(pageHost: String, requestUrl: String): BlockDecision {
        val shield = _uiState.value.shieldFor(pageHost)
        val decision = adBlocker.evaluate(requestUrl, shield)
        val shouldLog = decision.blocked || decision.allowedByException || _uiState.value.requestLog.size < 40
        if (shouldLog) {
            val entry = RequestLogEntry(
                url = requestUrl,
                blocked = decision.blocked,
                allowedByException = decision.allowedByException,
                category = decision.category,
                matchedRule = decision.matchedRule,
            )
            _uiState.update { state ->
                val newLog = (listOf(entry) + state.requestLog).take(60)
                state.copy(
                    requestLog = newLog,
                    totalBlocked = state.totalBlocked + if (decision.blocked) 1 else 0,
                    tabs = if (decision.blocked) {
                        state.tabs.map {
                            if (it.id == state.activeTabId) it.copy(blockedOnPage = it.blockedOnPage + 1) else it
                        }
                    } else state.tabs,
                )
            }
        }
        return decision
    }

    fun updateSiteShield(domain: String, transform: (SiteShield) -> SiteShield) {
        _uiState.update { state ->
            val key = domain.lowercase()
            val updated = transform(state.shieldFor(key))
            state.copy(
                siteOverrides = state.siteOverrides + (key to updated),
                reloadTrigger = state.reloadTrigger + 1,
            )
        }
    }

    fun updateGlobalSettings(transform: (GlobalPrivacySettings) -> GlobalPrivacySettings) {
        _uiState.update { it.copy(globalSettings = transform(it.globalSettings)) }
    }

    fun toggleVpn() {
        _uiState.update { state ->
            val nowConnected = !state.vpn.connected
            val srv = state.vpn.activeServer
            state.copy(
                vpn = state.vpn.copy(connected = nowConnected),
                toastMessage = if (nowConnected) "VPN connected • ${srv.city} (${srv.exitIp})" else "VPN disconnected",
                reloadTrigger = if (nowConnected) state.reloadTrigger + 1 else state.reloadTrigger,
            )
        }
    }

    fun setKillSwitch(enabled: Boolean) {
        _uiState.update {
            it.copy(
                vpn = it.vpn.copy(killSwitch = enabled),
                toastMessage = if (enabled) "Kill switch armed" else "Kill switch disabled",
            )
        }
    }

    fun selectVpnServer(serverId: String) {
        _uiState.update { state ->
            val next = state.vpn.copy(activeServerId = serverId)
            val srv = next.activeServer
            state.copy(
                vpn = next,
                toastMessage = "Exit node set to ${srv.city}, ${srv.country}",
            )
        }
    }

    fun selectDohProvider(provider: DohProvider) {
        _uiState.update {
            it.copy(
                vpn = it.vpn.copy(doh = provider),
                toastMessage = "DNS-over-HTTPS: ${provider.displayName}",
            )
        }
    }

    fun addAdBlockRule(rawLine: String): Boolean {
        val added = adBlocker.addRuleLine(rawLine) ?: return false
        _uiState.update {
            it.copy(
                rules = adBlocker.rules,
                toastMessage = "Added rule: ${added.raw}",
                reloadTrigger = it.reloadTrigger + 1,
            )
        }
        return true
    }

    fun removeAdBlockRule(rawLine: String) {
        adBlocker.removeRule(rawLine)
        _uiState.update {
            it.copy(
                rules = adBlocker.rules,
                reloadTrigger = it.reloadTrigger + 1,
            )
        }
    }

    fun shredSession() {
        _uiState.update { state ->
            val fresh = BrowserTab(id = state.nextTabId)
            state.copy(
                tabs = listOf(fresh),
                activeTabId = fresh.id,
                nextTabId = state.nextTabId + 1,
                requestLog = emptyList(),
                siteOverrides = emptyMap(),
                totalBlocked = 0,
                totalParamsStripped = 0,
                totalHttpsUpgrades = 0,
                shredCount = state.shredCount + 1,
                activeSheet = BrowserSheet.NONE,
                pendingShredCounter = state.pendingShredCounter + 1,
                toastMessage = "Session shredded — cookies, cache & history wiped",
            )
        }
    }

    fun exportWireGuard(): String = VpnManager.exportWireGuardConfig(_uiState.value.vpn)
    fun exportSocks5(): String = VpnManager.exportSocks5Uri(_uiState.value.vpn)
}
