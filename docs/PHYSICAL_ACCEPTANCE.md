# Physical Java acceptance — HW-01
Status: T4 preliminary owner-reported session; T1–T3 NOT RUN. See [T4 record](acceptance/T4-2026-12-14.md), including APK identity discrepancy. Applies to a single recorded Java revision and known APK signature/version. No APK assembled in this change. Do not select default Home, install, force-stop, change firmware or enable ADB automatically. Only owner-authorized device sessions.

## Scope (owner decision 2026-12-14)
Only My TV (TV launcher) and My TV Connect are included in current physical acceptance. Winter Cabin is excluded: no installation, screensaver acceptance, timing, soak or release gate for the standalone add-on. Existing standalone source and manual independent validation remain available. No change to the four-TV device list or Android 11 minimum.

## 1. Inventory, before installation
Use an authorized ADB connection, one explicitly selected TV. From repository root:
`python3 tools/device_profile.py --serial DEVICE > device-profile.json`
The tool only reads selected getprop fields, MemTotal, wm size and version fields of the My TV package. It does not collect IP, ADB serial, accounts, package lists, screenshots or raw logs in its output. Missing fields are unknown. Review report before sharing. API eligibility means API >=30 only; reported wm physical size is not independent panel resolution; low-RAM property is not ActivityManager's full runtime decision; advertised GLES is not actual GPU driver. Use OpenGL lab and actual app performance profile for the latter. No permission/signature verification from this script. Keep the report locally, not in public Git.

## 2. Device rows
| Target | SDK eligibility | Home/remote | HDMI/ARC | Ambient/GPU | Connect | Upgrade | Result |
|---|---|---|---|---|---|---|---|
| iFFALCON iFF65Q72 | verify | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN |
| iFFALCON iFF50Q72 | verify | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN |
| TCL 32S65A | verify; if <30 mark unsupported | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN | NOT RUN |
| TCL Smart TV Pro / BeyondTV4 / AR04 | API30 observed by owner; identity check pending | reported PASS; factory Home clarify | HDMI 10/10 PASS; ARC N/A, CEC unconfirmed | P1 open | PARTIAL | NOT RUN | preliminary; not accepted |

## 3. Test sequence
A. Before installing: verify application ID, versionCode and signing certificate against installed version; keep existing launcher accessible. No automatic release or replacement. Confirm local rollback/recovery path before assigning Home. Android <11 is outside target.
B. P0: launch, Home role where firmware allows, Back/Home/OK/long press and repeat keys, app launch/return, system settings and HDMI selection. Verify Android TV/Google TV differences, boot/standby/wake, audio route and ARC volume with existing equipment; never mark unsupported hardware features passed.
C. P0: ten source switches and ten sleep/wake cycles; no persistent black screen, crash, ANR, blocked source or audio regression. Confirm user retains access to stock Home.
D. P1: full Ambient sequence in AMBIENT_ACCEPTANCE.md, all nine scenes, pure fireplace/window, weather/manual override, static wallpaper and photos, no unintended screen-off rendering. Lite only for qualifying hardware. Run OpenGL and focus labs separately; do not auto-promote experimental engines.
E. P1: Connect pairing, certificate confirmation, revoke/reconnect, remote input and widget; VPN integration and audio/vision as available. Camera development remains separate; regression only where already used.
F. P1: JankStats 30s Home, startup tool only with separate force-stop consent, 30 min scene soak, memory trend, optional LeakCanary and Macrobenchmark. Save actual measurements and firmware. Do not infer watts or GPU FPS from CPU counters.
G. Upgrade: preserve settings, verify signing and package identity, test recovery. Actual signed Java release decision remains separate from this checklist.

## 4. Per-case evidence template
Record revision, APK version and signature fingerprint, device alias, firmware/API, date, profile, scenario, expected and actual behavior, repetitions, status PASS/FAIL/BLOCKED/NOT RUN/N/A (reason required), evidence path (local), defect priority and retest result. A skipped or unsupported test is not a pass. No personal data, credentials, serials or raw device dumps in public issues. P0 failures block release. Resolve or explicitly disposition P1 issues. No blanket release clearance based on CI alone.

## 5. Rust and Kotlin gates
Host JNI timing at 4d6a618: HD 4.883/2.721 ms, FHD 10.882/6.104 ms, 4K 43.682/25.073 ms (Java/JNI including copies). Host CI #4 passed 9 safe-core tests in debug/release, 56 differential fixtures, 2 FFI tests and host JNI/fallback tests. ABI workflow #1 passed ARM64 and ARMv7 ELF checks including 16KiB LOAD alignment. These are not physical Android measurements. Keep native code out of normal APK. Test Java on actual TVs first; consider native image experiment only after profiling and with separate test package, memory/quality/platform decoder comparison. Kotlin remains final phase after accepted Java version and remediation. Security review of actual OSV/license/checksums remains independent and open.

## HW-03 — self-update regression cases (NOT RUN)
Verify valid signed newer APK, mismatched signer/package/version, truncated/hash mismatch, insufficient disk, source changed/off during download, Home hidden or HDMI selected during download, activity destroyed, installer unavailable, cancellation and repeated updates. Installer must receive a distinct private cache URI for each verified download; never reuse earlier handoff path. Maximum four recent staged files, 24-hour retention, expired files pruned on next request, fail closed at capacity. Android may evict cache, and very delayed installers may lose expired files: verify actual installer behavior; retry from Home if needed. No automatic installation; Android installer confirmation remains required. Existing standalone catalog unchanged. Validate stock launcher access, HDMI/ARC and ambient transitions as documented; no hardware verdict from source review.
