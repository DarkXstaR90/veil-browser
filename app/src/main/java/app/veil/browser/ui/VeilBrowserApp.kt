package app.veil.browser.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.veil.browser.BrowserSheet
import app.veil.browser.BrowserViewModel
import app.veil.browser.core.AdBlocker
import app.veil.browser.core.PrivacyEngine
import app.veil.browser.ui.theme.VeilAmber
import app.veil.browser.ui.theme.VeilEmerald
import app.veil.browser.ui.theme.VeilRose
import app.veil.browser.ui.theme.VeilTheme
import java.io.ByteArrayInputStream

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VeilBrowserApp(
    viewModel: BrowserViewModel,
    initialUrl: String? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var addressText by remember { mutableStateOf("") }
    var lastLoadedSeq by remember { mutableStateOf(0L) }
    var lastShredHandled by remember { mutableStateOf(0) }
    var lastReloadHandled by remember { mutableStateOf(0) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = false
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.setSupportMultipleWindows(false)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.safeBrowsingEnabled = true
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.navigate(initialUrl)
        }
    }

    LaunchedEffect(state.activeTab.url) {
        addressText = if (state.activeTab.url == PrivacyEngine.HOME_URL) "" else state.activeTab.url
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(state.navCommand?.seq, state.vpn.canSendTraffic) {
        val cmd = state.navCommand ?: return@LaunchedEffect
        if (cmd.seq != lastLoadedSeq && state.vpn.canSendTraffic) {
            lastLoadedSeq = cmd.seq
            val shield = state.shieldFor(AdBlocker.extractHost(cmd.url))
            webView.settings.javaScriptEnabled = !shield.blockScripts
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !shield.blockThirdPartyCookies)
            webView.loadUrl(cmd.url, cmd.headers)
        }
    }

    LaunchedEffect(state.reloadTrigger) {
        if (state.reloadTrigger != lastReloadHandled) {
            lastReloadHandled = state.reloadTrigger
            if (state.activeTab.url != PrivacyEngine.HOME_URL && state.vpn.canSendTraffic) {
                val shield = state.activeShield
                webView.settings.javaScriptEnabled = !shield.blockScripts
                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !shield.blockThirdPartyCookies)
                webView.reload()
            }
        }
    }

    LaunchedEffect(state.pendingShredCounter) {
        if (state.pendingShredCounter != lastShredHandled) {
            lastShredHandled = state.pendingShredCounter
            webView.stopLoading()
            webView.clearCache(true)
            webView.clearHistory()
            webView.clearFormData()
            WebStorage.getInstance().deleteAllData()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            webView.loadUrl("about:blank")
        }
    }

    VeilTheme(darkTheme = state.darkTheme) {
        val colors = MaterialTheme.colorScheme
        val isHome = state.activeTab.url == PrivacyEngine.HOME_URL
        val killSwitchBlocked = !isHome && !state.vpn.canSendTraffic

        Scaffold(
            containerColor = colors.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .statusBarsPadding(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        // Pill Omnibox
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.background,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Secure",
                                    tint = if (state.activeTab.url.startsWith("http://")) VeilAmber else colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (addressText.isEmpty()) {
                                        Text(
                                            text = "Search or enter URL",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    BasicTextField(
                                        value = addressText,
                                        onValueChange = { addressText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                        cursorBrush = SolidColor(colors.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = {
                                            focusManager.clearFocus()
                                            viewModel.navigate(addressText)
                                        }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (!isHome) {
                                    IconButton(
                                        onClick = { webView.reload() },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Reload",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Shield Button
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.openSheet(BrowserSheet.SHIELDS) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Shields",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        // Theme Toggle
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (state.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = state.activeTab.isLoading && !isHome) {
                        LinearProgressIndicator(
                            progress = { (state.activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                            color = colors.primary,
                            trackColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }
                }
            },
            bottomBar = {
                Surface(
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                    ) {
                        IconButton(
                            onClick = { if (webView.canGoBack()) webView.goBack() },
                            enabled = !isHome && state.activeTab.canGoBack,
                        ) {
                            Icon(Icons.Rounded.ArrowBack, "Back")
                        }
                        IconButton(
                            onClick = { if (webView.canGoForward()) webView.goForward() },
                            enabled = !isHome && state.activeTab.canGoForward,
                        ) {
                            Icon(Icons.Rounded.ArrowForward, "Forward")
                        }
                        IconButton(onClick = { viewModel.navigate(PrivacyEngine.HOME_URL) }) {
                            Icon(Icons.Rounded.Home, "Privacy Home", tint = if (isHome) colors.primary else colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.openSheet(BrowserSheet.ADBLOCK) }) {
                            Icon(Icons.Rounded.Block, "AdBlock Rules", tint = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.openSheet(BrowserSheet.VPN) }) {
                            val vpnColor = when {
                                state.vpn.connected -> VeilEmerald
                                state.vpn.killSwitch -> VeilAmber
                                else -> colors.onSurfaceVariant
                            }
                            Icon(Icons.Rounded.VpnKey, "VPN", tint = vpnColor)
                        }
                        // Tab count square badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.8.dp, colors.onSurfaceVariant),
                            modifier = Modifier
                                .size(26.dp)
                                .clickable { viewModel.openSheet(BrowserSheet.TABS) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.tabs.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.openSheet(BrowserSheet.TABS) }) {
                            Icon(Icons.Rounded.DeleteForever, "Shred session", tint = VeilRose)
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isHome) {
                    PrivacyHomeScreen(
                        state = state,
                        onNavigate = viewModel::navigate,
                        onToggleVpn = viewModel::toggleVpn,
                        onOpenSheet = viewModel::openSheet,
                        onToggleHttpsOnly = { viewModel.updateGlobalSettings { it.copy(httpsOnly = !it.httpsOnly) } },
                        onToggleStripParams = { viewModel.updateGlobalSettings { it.copy(stripTrackingParams = !it.stripTrackingParams) } },
                        onToggleDnt = { viewModel.updateGlobalSettings { it.copy(sendDnt = !it.sendDnt) } },
                        onToggleGpc = { viewModel.updateGlobalSettings { it.copy(sendGpc = !it.sendGpc) } },
                    )
                } else if (killSwitchBlocked) {
                    KillSwitchInterstitial(
                        blockedUrl = state.activeTab.url,
                        serverCity = state.vpn.activeServer.city,
                        onConnectVpn = viewModel::toggleVpn,
                        onDisableKillSwitch = { viewModel.setKillSwitch(false) },
                    )
                } else {
                    AndroidView(
                        factory = {
                            webView.apply {
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        viewModel.onWebPageProgress(state.activeTabId, newProgress)
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): WebResourceResponse? {
                                        val reqUrl = request?.url?.toString() ?: return null
                                        if (reqUrl.startsWith("data:") || reqUrl.startsWith("about:")) return null
                                        val pageHost = viewModel.uiState.value.activeHost
                                        val decision = viewModel.interceptRequest(pageHost, reqUrl)
                                        return if (decision.blocked) {
                                            WebResourceResponse(
                                                "text/plain",
                                                "utf-8",
                                                204,
                                                "Blocked by Veil",
                                                emptyMap(),
                                                ByteArrayInputStream(ByteArray(0)),
                                            )
                                        } else null
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val target = request?.url?.toString() ?: return false
                                        val sanitized = PrivacyEngine.sanitizeUrl(target, viewModel.uiState.value.globalSettings)
                                        if (sanitized.upgradedHttps || sanitized.strippedParams.isNotEmpty()) {
                                            viewModel.navigate(sanitized.url)
                                            return true
                                        }
                                        return false
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        if (url != null && url != "about:blank") {
                                            viewModel.onWebPageStarted(viewModel.uiState.value.activeTabId, url)
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        if (url == null || url == "about:blank") return
                                        val host = AdBlocker.extractHost(url)
                                        val script = viewModel.adBlocker.cosmeticCssInjectionScript(host)
                                        if (script.isNotEmpty()) {
                                            view?.evaluateJavascript(script, null)
                                        }
                                        viewModel.onWebPageFinished(
                                            tabId = viewModel.uiState.value.activeTabId,
                                            url = url,
                                            title = view?.title.orEmpty(),
                                            canGoBack = view?.canGoBack() ?: false,
                                            canGoForward = view?.canGoForward() ?: false,
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        BrowserModalSheets(
            state = state,
            onDismiss = viewModel::dismissSheet,
            onUpdateShield = viewModel::updateSiteShield,
            onToggleVpn = viewModel::toggleVpn,
            onSetKillSwitch = viewModel::setKillSwitch,
            onSelectServer = viewModel::selectVpnServer,
            onSelectDoh = viewModel::selectDohProvider,
            onAddRule = viewModel::addAdBlockRule,
            onRemoveRule = viewModel::removeAdBlockRule,
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { viewModel.newTab() },
            onShredSession = viewModel::shredSession,
            wireGuardConfig = viewModel::exportWireGuard,
            socks5Uri = viewModel::exportSocks5,
            onCopyFeedback = { msg -> viewModel.showToast(msg) },
        )
    }
}

@Composable
private fun KillSwitchInterstitial(
    blockedUrl: String,
    serverCity: String,
    onConnectVpn: () -> Unit,
    onDisableKillSwitch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, VeilAmber.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(VeilAmber.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Rounded.VpnKey, null, tint = VeilAmber, modifier = Modifier.size(28.dp))
                }
                Text(
                    "Kill Switch Engaged",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Text(
                    "Blocked $blockedUrl because the VPN tunnel is disconnected while Kill Switch is armed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onConnectVpn,
                    colors = ButtonDefaults.buttonColors(containerColor = VeilEmerald, contentColor = Color(0xFF031F16)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Connect VPN ($serverCity)")
                }
                OutlinedButton(
                    onClick = onDisableKillSwitch,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Disable Kill Switch")
                }
            }
        }
    }
}
