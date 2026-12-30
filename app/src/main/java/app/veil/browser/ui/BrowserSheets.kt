package app.veil.browser.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.veil.browser.BrowserSheet
import app.veil.browser.VeilUiState
import app.veil.browser.core.DohProvider
import app.veil.browser.core.SiteShield
import app.veil.browser.core.VpnManager
import app.veil.browser.ui.theme.VeilAmber
import app.veil.browser.ui.theme.VeilEmerald
import app.veil.browser.ui.theme.VeilRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserModalSheets(
    state: VeilUiState,
    onDismiss: () -> Unit,
    onUpdateShield: (String, (SiteShield) -> SiteShield) -> Unit,
    onToggleVpn: () -> Unit,
    onSetKillSwitch: (Boolean) -> Unit,
    onSelectServer: (String) -> Unit,
    onSelectDoh: (DohProvider) -> Unit,
    onAddRule: (String) -> Boolean,
    onRemoveRule: (String) -> Unit,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onShredSession: () -> Unit,
    wireGuardConfig: () -> String,
    socks5Uri: () -> String,
    onCopyFeedback: (String) -> Unit,
) {
    if (state.activeSheet == BrowserSheet.NONE) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        when (state.activeSheet) {
            BrowserSheet.SHIELDS -> ShieldsSheetContent(state, onUpdateShield)
            BrowserSheet.VPN -> VpnSheetContent(
                state = state,
                onToggleVpn = onToggleVpn,
                onSetKillSwitch = onSetKillSwitch,
                onSelectServer = onSelectServer,
                onSelectDoh = onSelectDoh,
                wireGuardConfig = wireGuardConfig,
                socks5Uri = socks5Uri,
                onCopyFeedback = onCopyFeedback,
            )
            BrowserSheet.ADBLOCK -> AdBlockSheetContent(state, onAddRule, onRemoveRule)
            BrowserSheet.TABS -> TabsSheetContent(
                state = state,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNewTab = onNewTab,
                onShredSession = onShredSession,
            )
            BrowserSheet.NONE -> Unit
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ShieldsSheetContent(
    state: VeilUiState,
    onUpdateShield: (String, (SiteShield) -> SiteShield) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val host = state.activeHost
    val shield = state.activeShield

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text("Site Shields", style = MaterialTheme.typography.headlineSmall)
                Text(host, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.primaryContainer,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${state.activeTab.blockedOnPage} blocked",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.background,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                ShieldSwitchRow("Block Ads & Banners", "EasyList network + cosmetic rules", shield.blockAds) { v ->
                    onUpdateShield(host) { it.copy(blockAds = v) }
                }
                HorizontalDivider(color = colors.outlineVariant)
                ShieldSwitchRow("Block Trackers & Analytics", "Stops beacons, pixels, telemetry", shield.blockTrackers) { v ->
                    onUpdateShield(host) { it.copy(blockTrackers = v) }
                }
                HorizontalDivider(color = colors.outlineVariant)
                ShieldSwitchRow("Block 3rd-Party Cookies", "Isolates cross-site storage", shield.blockThirdPartyCookies) { v ->
                    onUpdateShield(host) { it.copy(blockThirdPartyCookies = v) }
                }
                HorizontalDivider(color = colors.outlineVariant)
                ShieldSwitchRow("Fingerprinting Defense", "Blocks canvas & device probes", shield.blockFingerprinting) { v ->
                    onUpdateShield(host) { it.copy(blockFingerprinting = v) }
                }
                HorizontalDivider(color = colors.outlineVariant)
                ShieldSwitchRow("Block JavaScript", "Strict mode for untrusted sites", shield.blockScripts) { v ->
                    onUpdateShield(host) { it.copy(blockScripts = v) }
                }
            }
        }

        if (state.requestLog.isNotEmpty()) {
            Text(
                "NETWORK LOG (${state.requestLog.size})",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.requestLog.take(12).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = entry.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            val badgeColor = when {
                                entry.blocked -> VeilRose
                                entry.allowedByException -> VeilAmber
                                else -> VeilEmerald
                            }
                            Text(
                                text = when {
                                    entry.blocked -> "BLOCKED"
                                    entry.allowedByException -> "ALLOW"
                                    else -> "OK"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShieldSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primary),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VpnSheetContent(
    state: VeilUiState,
    onToggleVpn: () -> Unit,
    onSetKillSwitch: (Boolean) -> Unit,
    onSelectServer: (String) -> Unit,
    onSelectDoh: (DohProvider) -> Unit,
    wireGuardConfig: () -> String,
    socks5Uri: () -> String,
    onCopyFeedback: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val srv = state.vpn.activeServer
    val accent by animateColorAsState(
        targetValue = if (state.vpn.connected) VeilEmerald else if (state.vpn.killSwitch) VeilAmber else colors.onSurfaceVariant,
        label = "vpnSheetAccent",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text("Veil VPN", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Simulated tunnel • Config export ready",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Text(
                text = if (state.vpn.connected) "CONNECTED" else "DISCONNECTED",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }

        // Power Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.background,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${srv.city}, ${srv.country}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "${srv.exitIp} • ${srv.latencyMs}ms • ${srv.loadPct}% load",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onToggleVpn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.vpn.connected) VeilRose else VeilEmerald,
                        contentColor = if (state.vpn.connected) Color.White else Color(0xFF031F16),
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.vpn.connected) "Stop" else "Connect")
                }
            }
        }

        // Kill Switch
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.background,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                ShieldSwitchRow(
                    title = "Kill Switch",
                    subtitle = "Block all outbound pages while VPN is off",
                    checked = state.vpn.killSwitch,
                    onCheckedChange = onSetKillSwitch,
                )
            }
        }

        // Server Selector
        Text("EXIT LOCATION", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VpnManager.SERVERS.forEach { server ->
                val selected = server.id == state.vpn.activeServerId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colors.primaryContainer.copy(alpha = 0.35f) else colors.background,
                    border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectServer(server.id) },
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "${server.countryCode}  ${server.city}, ${server.country}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                "${server.latencyMs} ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { server.loadPct / 100f },
                            color = colors.primary,
                            trackColor = colors.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }
        }

        // DNS-over-HTTPS
        Text("DNS-OVER-HTTPS", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DohProvider.entries.forEach { provider ->
                FilterChip(
                    selected = provider == state.vpn.doh,
                    onClick = { onSelectDoh(provider) },
                    label = { Text(provider.displayName, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }

        // Config Exports
        val wg = wireGuardConfig()
        val s5 = socks5Uri()
        Text("CONFIG EXPORT", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(wg))
                    onCopyFeedback("WireGuard .conf copied")
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("WireGuard", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(s5))
                    onCopyFeedback("SOCKS5 URI copied")
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("SOCKS5", style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.background,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = wg,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun AdBlockSheetContent(
    state: VeilUiState,
    onAddRule: (String) -> Boolean,
    onRemoveRule: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var ruleInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ad & Tracker Rules (${state.rules.size})", style = MaterialTheme.typography.headlineSmall)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = ruleInput,
                onValueChange = { ruleInput = it },
                placeholder = { Text("||ads.example^ or ##.banner", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (onAddRule(ruleInput)) ruleInput = ""
                },
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Add")
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(state.rules, key = { it.raw }) { rule ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                rule.raw,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${rule.kind.name} • ${rule.category.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onRemoveRule(rule.raw) }) {
                            Icon(Icons.Rounded.Close, "Remove rule", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabsSheetContent(
    state: VeilUiState,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onShredSession: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var confirmShred by remember { mutableStateOf(false) }

    if (confirmShred) {
        AlertDialog(
            onDismissRequest = { confirmShred = false },
            title = { Text("Shred Ephemeral Session?") },
            text = { Text("This immediately closes all tabs and wipes WebView cookies, cache, history, and local storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmShred = false
                        onShredSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VeilRose, contentColor = Color.White),
                ) {
                    Text("Shred Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmShred = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text("Ephemeral Tabs (${state.tabs.size})", style = MaterialTheme.typography.headlineSmall)
                Text("Shreds this session: ${state.shredCount}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = { confirmShred = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VeilRose.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Rounded.DeleteForever, null, tint = VeilRose, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Shred", color = VeilRose, style = MaterialTheme.typography.labelMedium)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.tabs.forEach { tab ->
                val isActive = tab.id == state.activeTabId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) colors.primaryContainer.copy(alpha = 0.35f) else colors.background,
                    border = BorderStroke(1.dp, if (isActive) colors.primary else colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTab(tab.id) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tab.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                tab.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onCloseTab(tab.id) }) {
                            Icon(Icons.Rounded.Close, "Close tab", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        Button(
            onClick = onNewTab,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("New Ephemeral Tab")
        }
    }
}
