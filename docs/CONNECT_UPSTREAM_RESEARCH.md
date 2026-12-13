# My TV Connect — reuse-first remote strategy (13.12.2026)

Proposed direction; no upstream code imported, no dependencies changed.
The owner asks whether a ready-made solution exists. Use Android TV Remote v2 on the phone for standard remote commands, retaining existing My TV Connect as optional launcher-specific channel. No external server, ADB, root or mandatory new TV companion for standard commands. Actual Android TV Remote Service availability and version on each TV are acceptance gates.

## Candidates inspected
- https://github.com/tronikos/androidtvremote2 — Apache-2.0, reference Python implementation, also used by Home Assistant Android TV Remote integration. Use protocol schemas and behavior/tests as reference; do not embed Python or require Home Assistant. https://www.home-assistant.io/integrations/androidtv_remote/
- https://github.com/souravkl11/android-tv-remote — Apache-2.0, candidate Kotlin protocol client and generated protobuf messages, separate discovery, input and app controls. Inspected app/build.gradle.kts and AndroidTvRemoteV2Client.kt / KeyManagerHelper.kt. Upstream SDK 37 and Compose stack should not be imported wholesale; current My TV uses SDK 34. KeyManagerHelper accepts any server certificate, uses file PKCS12 with hardcoded password; client uses unbounded read timeout. These are blockers for direct reuse. Replace trust and identity storage, bound protobuf frames and reads, validate PIN/certificate binding before saving, pin subsequent sessions, test revocation/reconnect and avoid logging credentials. Review license notices and exact upstream revision before importing code.
- https://github.com/theharisshah/androidremote — clean-looking pure JVM Kotlin protocol module, but GitHub repository metadata has no SPDX license and tree has no LICENSE. Do not copy until explicit reuse permission is established. Can study public interface.
- https://github.com/outofcontextapps/androidtvremote — MIT metadata, Java androidLib and ConnectSDK submodules; DummyTrustManager present. Audit actual source and upstream license obligations before reuse. Not first candidate.
- https://github.com/jqssun/android-bt-remote — GPL-3.0, Bluetooth HID fallback; no target app needed on compatible host, controller Android 9+. Keep separate app for evaluation; don't incorporate GPL source into MIT distribution without deliberate license review and compliance.
- https://github.com/maxhayim/webmote — MIT metadata, browser/Bluetooth/accessibility approach; separate optional evaluation only, no automatic accessibility or ADB privileges. 
- https://github.com/jurim007/android-tv-remote — search result exists but repository API returned 404; not an approved source.

## Architecture / next increments
1. Add native remote transport interface on phone: discovery, pair, connect, key, text, app launch, read supported state. Evaluate Android TV Remote v2 first; no shell, arbitrary intents or blanket trust. Pairing port 6467, remote 6466. Distinguish built-in Remote Service from custom Connect service. Cert mismatch fails closed, explicit new pairing only.
2. Run phone-only compatibility check on iFFALCON 65Q72, 50Q72 and TCL 32S65A. Test home/back/D-pad/OK, volume/mute incl ARC, media, power, VK Video launch, source key/HDMI and standby. Vendor input/power support not guaranteed; external Tricolor STB channel control depends on HDMI-CEC and receiver. No hardware evidence yet.
3. Reuse existing Connect authenticated typed commands for exact configured Tricolor input and launcher-specific settings, Ambient, camera shortcuts where platform permits. Keep built-in remote route primary for ordinary input, no duplicate execution or silent replay. Custom service off by default; optional on supported TVs.
4. Evaluate independent Bluetooth HID remote before deciding on fallback. No new server or hardware. Phone VPN LAN access is user configured.
5. Keep existing CI selective; do not build APK until explicitly requested. Do not remove existing custom Connect code until compatibility confirmed.

## Acceptance
No unreviewed dependencies or imported upstream implementation in this research commit. Local-only networking (built-in vendor service behavior is outside our control), existing launcher features preserved, no new TV permissions for ordinary Remote v2 path. Android TV Remote v2 is an implemented/reverse-engineered protocol, not a stable public Google SDK contract. Actual firmware, TLS pinning compatibility across reconnects and native input support must be tested before promotion.
