package app.veil.browser.core

enum class DohProvider(val displayName: String, val ip: String, val url: String) {
    MULLVAD("Mullvad", "194.242.2.2", "https://dns.mullvad.net/dns-query"),
    CLOUDFLARE("Cloudflare", "1.1.1.1", "https://cloudflare-dns.com/dns-query"),
    QUAD9("Quad9", "9.9.9.9", "https://dns.quad9.net/dns-query"),
    ADGUARD("AdGuard DNS", "94.140.14.14", "https://dns.adguard-dns.com/dns-query"),
}

data class VpnServer(
    val id: String,
    val country: String,
    val city: String,
    val countryCode: String,
    val endpoint: String,
    val exitIp: String,
    val latencyMs: Int,
    val loadPct: Int,
    val publicKey: String,
)

data class VpnState(
    val connected: Boolean = false,
    val killSwitch: Boolean = true,
    val doh: DohProvider = DohProvider.MULLVAD,
    val activeServerId: String = "ch-zurich",
    val socksPort: Int = 1080,
) {
    val activeServer: VpnServer
        get() = VpnManager.SERVERS.firstOrNull { it.id == activeServerId } ?: VpnManager.SERVERS.first()

    val canSendTraffic: Boolean
        get() = !killSwitch || connected
}

object VpnManager {
    val SERVERS = listOf(
        VpnServer(
            id = "ch-zurich",
            country = "Switzerland",
            city = "Zurich",
            countryCode = "CH",
            endpoint = "ch1.veil-vpn.example:51820",
            exitIp = "185.159.157.42",
            latencyMs = 28,
            loadPct = 22,
            publicKey = "q9Vw4rLm2N8xP1kT5cH7bJ0zF3gY6dA9sE2uI4oK8mE=",
        ),
        VpnServer(
            id = "is-reykjavik",
            country = "Iceland",
            city = "Reykjavik",
            countryCode = "IS",
            endpoint = "is1.veil-vpn.example:51820",
            exitIp = "194.127.172.19",
            latencyMs = 46,
            loadPct = 18,
            publicKey = "m2X7kQ9vL4nR1pT8wC5bF0jH3yD6gA2sE9uI1oP4zV8=",
        ),
        VpnServer(
            id = "sg-singapore",
            country = "Singapore",
            city = "Singapore",
            countryCode = "SG",
            endpoint = "sg1.veil-vpn.example:51820",
            exitIp = "103.214.198.84",
            latencyMs = 54,
            loadPct = 37,
            publicKey = "k5T2wN8qP1rL4mV7cB9xF3jH6yD0gA4sE8uI2oM6nR4=",
        ),
        VpnServer(
            id = "de-frankfurt",
            country = "Germany",
            city = "Frankfurt",
            countryCode = "DE",
            endpoint = "de1.veil-vpn.example:51820",
            exitIp = "193.138.218.74",
            latencyMs = 31,
            loadPct = 41,
            publicKey = "b8J3yD6gA1sE4uI7oK0mP2qV5wN9xR1cT4fH7jL0zQ8=",
        ),
    )

    fun exportWireGuardConfig(state: VpnState): String {
        val srv = state.activeServer
        return listOf(
            "[Interface]",
            "PrivateKey = <YOUR_WIREGUARD_PRIVATE_KEY>",
            "Address = 10.64.0.2/32, fc00:bbbb:bbbb:bb01::2/128",
            "DNS = ${state.doh.ip}",
            "",
            "[Peer]",
            "# Veil VPN - ${srv.city}, ${srv.country} (simulated endpoint)",
            "PublicKey = ${srv.publicKey}",
            "AllowedIPs = 0.0.0.0/0, ::/0",
            "Endpoint = ${srv.endpoint}",
            "PersistentKeepalive = 25",
        ).joinToString("\n")
    }

    fun exportSocks5Uri(state: VpnState): String {
        val srv = state.activeServer
        return "socks5h://127.0.0.1:${state.socksPort}  # exit=${srv.exitIp} (${srv.city}) doh=${state.doh.url}"
    }
}
