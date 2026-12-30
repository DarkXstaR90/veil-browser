# Veil Browser

Native Android privacy browser built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Downloads
- **Full Debug APK (unshrunk, ~16 MB):** [veil-browser-debug.apk](https://github.com/DarkXstaR90/veil-browser/raw/main/veil-browser-debug.apk) (`16,499,266` bytes)
- **Release APK (minified & resource-shrunk, ~1.2 MB):** [veil-browser-release.apk](https://github.com/DarkXstaR90/veil-browser/raw/main/veil-browser-release.apk) (`1,232,977` bytes)

## Features
- **Ad & Tracker Blocker:** EasyList-style rule parser (`||domain^`, `@@||exception^`, `/path`, `site##.selector`) wired directly to `WebViewClient.shouldInterceptRequest()` and cosmetic CSS injection.
- **Privacy Engine:** Automatic HTTP→HTTPS upgrade, tracking-parameter stripping (`utm_*`, `fbclid`, `gclid`, `mc_eid`, `igshid`, etc.), `DNT: 1` / `Sec-GPC: 1` headers, and 3rd-party cookie blocking.
- **Per-Site Shields:** Toggle ads, trackers, 3rd-party cookies, fingerprinting defense, and JavaScript per domain with a live network request log.
- **VPN Option (Simulated):** Server selector (Zurich, Reykjavik, Singapore, Frankfurt), Kill Switch interstitial, DNS-over-HTTPS provider selector (Mullvad, Cloudflare, Quad9, AdGuard DNS), and WireGuard `.conf` / SOCKS5 URI config exports.
- **Ephemeral Sessions:** Zero backup (`allowBackup="false"`), no-cache WebView mode, and one-click **Shred Session** (wipes cookies, cache, storage, history, and form data).
