# My TV — release readiness audit

Scope: branch design/pure-ambient at e713bbf, source/tree and selected implementation review, not a complete security audit or hardware certification.

## Inventory
- TV module: Java 17, AGP/SDK configuration, min 30 / compile-target 34, applicationId io.github.avers2604.mytv by default, version 4.4/code 25. Preserve signing identity.
- TV direct dependencies: ZXing Core 3.5.4, RecyclerView 1.3.2, DynamicAnimation 1.0.0, Media3 common/exoplayer/RTSP 1.4.1 (camera only). Tests: JUnit 4.13.2, org.json 20240303.
- Connect phone: protobuf plugin 0.9.5, protoc and javalite 4.34.1, ZXing Core 3.5.4 and embedded 4.3.0. Separate app, no external server.
- 180 TV Java source files; 124 Java test source files across tree (before this change; not test-case count). MainActivity ~240 KB, Config ~64 KB: prioritize small controller extractions only with regression tests.
- Versions are pinned in build files; transitive lockfiles/verification metadata not found in reviewed tree. No assertion that these are latest or vulnerability-free. Resolve graphs, verify advisories/license metadata and SDK compatibility before dependency upgrades.
- CI tests/lint affected modules; manual all-module validation needed before release. Manual validation APK opt-in now defaults false; signed release workflow untouched.

## Release gate / backlog
| Priority | Area | Status / next action |
|---|---|---|
| P0 | Build validation | Full TV/Connect unit + lint; latest successful SHA required, no APK by default |
| P0 | Compatibility | Physical iFFALCON/TCL tests, including HDMI/CEC/ARC, power, Home selection, Google TV OEM restrictions |
| P0 | Update | Verify same package, signing certificate and monotonic versionCode against installed version before publishing; do not merge/tag or bump without release decision |
| P1 | Ambient | Nine procedural scenes and diagnostics implemented; actual rendering, memory, frame timing, power and AGSL remain untested; local photo collection/system Dream integration still open |
| P1 | Portable preferences | Add validated optional Ambient fields to existing backup format; no device-specific GPU/performance/HDMI/remote/credentials |
| P1 | Remote | Gesture/profile implementation; actual firmware key delivery, CEC and contextual routing tests |
| P1 | Connect | Phone/TV peer path; physical pairing, certificate, revoke/reconnect, Google TV protocol and lifecycle tests |
| P1 | VPN | Verify real client integration/state transitions, no claim of kill switch |
| P1 | Audio/Vision | Verify vendor panels and ARC; no unsupported global DSP |
| P2 | Architecture | Measure startup and focus latency before extracting controllers; no wholesale Compose rewrite |
| Deferred | Cameras | Keep existing implementation; new camera features stay in separate workstream |

## Before any release
Run existing CI on TV and Connect without build_apk, complete hardware acceptance, inspect actual resolved dependency graph and advisories, review manifest exported components and permission gates, verify backup restore and installed-version upgrade, then explicitly decide release version/signing/build. All unresolved hardware checks remain NOT RUN. No merge, APK, publishing or version bump in this audit.

2026-12-13 owner-approved minimum Android 11 for TV, Connect and Winter; actual device versions must be verified. CI #84 TV test compilation failed on checked JSONException; fixed in subsequent commit, verification pending.

## Final Kotlin phase
Owner decision 2026-12-13: Kotlin migration is the final planned development phase, strictly AFTER actual physical-TV acceptance of the Java version and remediation of discovered issues. Until that gate, continue Java/XML, including library integration and optimization. No early application-code conversion. First retain a known-good Java revision/APK and device test evidence, then migrate in a separate branch and repeat physical acceptance against Java baseline. See ROADMAP.md FINAL-KOTLIN (KOT-01–06). Kotlin is not a prerequisite for the first stable Java release; do not start migration on CI success alone.

## Optional Rust gate
See docs/RUST_PLAN.md. Native prototypes must pass parity, ABI, security/size and actual TV A/B measurements before inclusion in stable Java APK. Failed or unmeasured Rust paths remain disabled/outside production. Final Kotlin phase still requires accepted Java version; preserve JNI contract and repeat physical tests.

LIB-08a toolchain migration: catalog now centralizes declared versions, AGP 8.7.3 and compileSdk 35 (min 30, target 34 unchanged). CI exports runtime/compile resolution reports and validates AAR metadata; reports are not security clearance. Verify all modules before new library adoption. Signing and release version unchanged.

2026-12-13 additional physical test target: TCL Smart TV Pro / BeyondTV4 / AR04, Android 11 observed, other capabilities unverified. Device record docs/devices/tcl-beyondtv4-ar04.md. Add to acceptance before FINAL-KOTLIN; no claim of actual app compatibility yet.

LIB-14a: CI machine-readable selected dependency inventory (release runtime and compile), unresolved dependency fail, release runtime guard excludes obvious debug/test libraries. Component metadata only, not verified hashes, licenses or vulnerability scan. Isolated benchmark module remains opt-in, not in normal CI; no profile generation or APK here. Actual reports and review pending.

LIB-14b–d: scoped runtime CycloneDX BOM/license queue and manual OSV check, tests of graph and paginated responses. Review license evidence, run actual OSV scan and approve independently verified checksums before release. See docs/DEPENDENCY_SECURITY.md. CI #96 TV/Connect passed, Winter HTTP429. No APK.

LIB-15a–c: targeted source security review and external intent hardening, source-manifest policy tests, explicit framework cleartext false. See docs/ANDROID_SECURITY_REVIEW.md. R8 size measurement and merged-manifest review still pending, no APK. CI #97 all modules passed; new CI pending.

LIB-15d: CI merged release manifest review before packaging, expected exports and high-impact added permissions guarded, other library additions reported. Actual first report pending. RUST-03a isolated host-only computation, not part of any Android APK; no device measurements. CI #98 TV/Winter succeeded, Connect HTTP429 before compile.

JNI-01: isolated host experiment only. Before Java release, close Android CI, review merged-manifest ProfileInstallReceiver and dynamic receiver permission, execute OSV/verify licenses and checksums, complete device compatibility matrix, confirm package/signing/version and test physical Home/D-pad/HDMI/ARC/sleep/Connect/Ambient on four eligible TVs. No production Rust or Kotlin until physical evidence; optional native experiment not a release blocker. No APK assembled.

HW-01: prepared local read-only ADB inventory tool and four-TV physical Java acceptance protocol, all actual device tests NOT RUN. Host JNI and ARM cross-link passed at 4d6a618, Android #102 in progress when reviewed. No APK built. See docs/PHYSICAL_ACCEPTANCE.md. Open OSV/license/checksum and release identity gates unchanged.

SEC-01 / LIB-15e: previous CI #103 all modules passed. Tightened merged-manifest checks for AndroidX and OSV response validation; OSV enabled on acceptance branch pushes, no APK. Await actual CI and advisory report, no vulnerability-free claim. Licenses/checksum approval and hardware gates still open.

SEC-02: candidate release compile/runtime Gradle lockfile and observed SHA-256/POM license evidence exporter. No approved hashes, active locks or complete license audit yet; CI evidence pending. No APK or device work.

SEC-03: diagnosed CI #104 Winter false rejection from downloaded artifact: zero release Maven components. Narrow confirmed-empty status not-applicable; evidence consistency checks and clear CI summary. Prior Connect OSV passed, TV job #104 cancelled by newer push. Actual #105/new CI and license/hash review pending; no APK.

SEC-04: CI #105 detected Guava 33.0.0-android GHSA-xxph-c9ww-hj94 (via Media3). Strict constraint to upstream fixed 33.7.2-android; new CI/OSV/physical regression pending. Connect prior scan no known matches; Winter empty graph corrected SEC-03. Old evidence obsolete after upgrade. No APK.

## Scope decision 2026-12-14
Winter Cabin excluded from My TV acceptance and regular CI matrix in design/pure-ambient (including related PRs and manual all selection). TV + Connect only; four TVs unchanged, no Winter APK/test/release gate. Standalone source, historical reports, independent explicit winter manual CI and other branch behavior retained. Existing generic host policy regression fixtures are preserved; they are not an Android Winter test run. No APK assembled.

SEC-05: #107 TV compilation/tests succeeded and patched Guava selected; evidence checker false rejection on identical repeated AARs fixed, validated locally against actual #107 artifact. Connect #107 passed. TV OSV rerun and new scoped CI still pending; no APK.

SEC-06: activate strict Gradle release compile/runtime locks for TV and Connect from CI #107 artifacts, 66/3 coordinates; fresh graph comparison in CI. No active verification-metadata/checksum trust or full license approval; debug/test/build tooling outside lock scope. New validation pending. No APK.

SEC-07: corrected tracing compile lock entry against #109 candidate; added observed hash baseline guard (TV 127/Connect 6 records), local four tests and artifact replay passed. Upstream license evidence recorded; full notice and independent publisher verification remain pending. New CI must confirm strict lock and baseline. Winter excluded, no APK.

HW-03: source review of self-update, HDMI input fallback, standby guard and ambient entry/exit. Harden self-update with per-download unique private cache files, four recent pending limit and 24h pruning, available storage check, cleanup on failed/stale/hidden handoff, foreground check before manual prompt. Existing signer/version and HTTPS checks retained, standalone catalog unchanged. Four new JUnit staging tests added; actual Android CI pending and all physical tests NOT RUN. No APK, no Rust/Kotlin conversion.

## HW-08 — owner requested Java acceptance APKs
Explicit one-shot push marker triggers TV+Connect validation, OSV and observed artifact drift checks, then release-variant assembly only if both modules pass. Sign both test APKs with one disposable CI key, verify package IDs, minSdk30, no debuggable flag, signature and alignment; archive SHA256SUMS, build revision and Russian acceptance program. No production key, no publication, no automatic APK on normal pushes. Existing installs require matching signature; no uninstall without consent. Physical tests, independent publisher verification and final notices remain open. Winter excluded. Kotlin remains blocked.

## HW-09 — preliminary T4 field session (2026-12-14)
Owner reports 7 P0 PASS, 1 N/A, 1 PARTIAL; 10/10 HDMI and sleep/wake, 945 ms median cold start, 7.87% jank, p95 26 ms, no FATAL-crash over ~40 min. P1 open. See docs/acceptance/T4-2026-12-14.md. Actual tested APK identity must be reconciled: owner reports v1/different certificates, reference CI #114 archive records v3/same certificate and local APK hashes match archive. No conclusion of tampering; compare actual hashes. UI-T4-01 translucent backdrop blur dock, UI-T4-02 clock typography, UI-T4-03 Connect adaptive redesign open. Concept renders not implementation. T1–T3 NOT RUN, Connect end-to-end pending, no Kotlin or new APK in this documentation change.

UI-T4-04/05: owner photos show clipped dock with recommendations in Pure Ambient and inconsistent camera/weather shortcuts. Compact shelf with conservative height budget and dock padding cap; expose both shortcuts in both LTR styles. Three policy tests added. Repeat actual T4 Home layouts incl. Apple TV/VK Video, long titles, header focus, short screen, return from HDMI. Owner approves screensaver appearance; do not change it. Lake CPU p95 0.74 ms / 20 callbacks/s observed; other scenes remain open. No APK assembled.

## UI-T4-01/02 — static backdrop frosted dock and Home typography
Real two-pass box blur of a bounded 192×108 maximum static background sample (built-in image, decoded local wallpaper preview, featured poster with alpha). Sample only when artwork identity, alpha or root size changes; never capture the screen, app tiles, text or system content. Worker produces tiny local wallpaper preview before hardware copy, no full-resolution readback. Shader maps blurred image to dock bounds; translucent overlay and subtle rim, tiles remain sharp. On Lite, procedural/sky Home, missing or unsupported drawable use translucent tint rather than claiming real blur. Respect dock band off. No new dependency; CPU sample on UI only on changes, performance and actual GPU rendering require device retest. Home clocks use system sans-serif with tabular digits, spacing, shadows; date medium, Pure Ambient poster darkened and titles shadowed. ClockActivity/Dream/scene styling unchanged. Three pure blur JUnit tests; equivalent standalone javac probe red (missing class) then green three assertions. Android CI not yet verified. UI-T4-03 Connect redesign and live-scene real blur remain open. No APK assembled.

## UI-T4-03 — Connect dashboard redesign
Native Java dashboard replaces standard gray button list with dark blue gradient, grouped cards, original vector icons, readable titles/descriptions, visible focused/pressed/disabled states. Search primary action and status/discovered/saved devices/active controls above secondary tools. Two columns >=600dp with font scale <=1.3, otherwise one column; ScrollView and wrapping remain for short screens and accessibility. All nine existing callbacks preserved, network/pairing/trust/manifest untouched; dynamic device and control rows styled. EN/RU strings; no added dependency or image asset. Two JUnit methods and equivalent standalone policy probe (5 checks) passed locally after RED; Android CI and physical D-pad/phone/layout validation pending. Secondary protocol dialogs/widgets not redesigned in this change. UI-T4-01/02 already committed; accepted screensaver unchanged. No APK assembled.

PHOTO-01: preserve scene identity under weather updates, remove legacy weather scene auto-switch from Home gallery; explicit rotation/schedule still supported. Nine reference-only photographic scenes prepared separately; production layered assets and renderer pending. CI #120 Connect passed; TV Maven HTTP429 before compile. No new APK, no device tests.

## PHOTO-02 — optional mountain lake pilot
CI #121 passed TV tests/lint/dependency gates. Add opt-in local photo-pilot/full/lake.webp (1600×900) or photo-pilot/lite/lake.webp (960×540) under existing app-specific external files directory. No extra permissions, server, video, or network. Worker decodes exact-size WebP with 1 MiB input cap and canonical path guard; one in-flight request per View, generation invalidation, no decoding in draw. Missing or invalid asset falls back to original procedural scene. Fixed camera, center crop only when aspect differs, bounded 24×16 Full or 12×8 Lite bitmap mesh deforms central open water only; no geometry changes to mountain/foreground/edge vertices. More visible depth-dependent rain/snow and existing fog overlay. Motion-off zero deformation, existing lifecycle controls scheduling. Asset already depicts dusk/light mist/reflections, therefore not a final clean master and no claim of seasonal variants, daylight reconstruction or full photographic weather matching. Other eight scenes unchanged, accepted screensaver layout unchanged. Benchmark labels Photo+Canvas if any pilot frames sampled. Local standalone mesh probe RED missing class then GREEN fixed geometry, motion, amplitude, neutral checks; three JUnit methods added, Android CI/hardware pending. Binary pilot ZIP created separately, not committed. Install only on authorized ADB/test device after compatible Java APK; remove only pilot folder and reopen to revert. No APK assembled.

## PHOTO-03 — fixed-camera lake, Lakhta city and rocky coast pilot
CI #122 passed TV tests/lint/dependency gates. Generalize the opt-in local renderer to three landscape masters: lake, city, coast. Separate bounded mesh profiles preserve protected vertices; city water begins below skyline, coast is a conservative central surf band with small horizontal and vertical displacement. Mesh interpolation may affect adjacent cells; visual inspection on actual TV remains required. Keep previous lake profile/test contract, full/lite resolution, no change to camera framing. Reject any file whose SHA-256 differs from the specific calibrated WebP master; exact dimensions, byte cap and path guard retained. On scene switch clear previous bitmap and discard stale worker results via scene identity/generation; no hidden decode, no per-frame mesh allocation. Added cool overcast tint with existing fog and depth rain/snow overlays. No new dependencies, no new permissions, server, video or chat. Local standalone javac RED then GREEN: six profile/resolution checks covering fixed vertices, bounded offsets, time variation, 600s loop and neutral geometry. Two JUnit methods added; Android CI pending. Separate My-TV-photo-landscapes-pilot.zip contains six matching WebPs and SHA256SUMS; binary assets not bundled/committed. Existing sunset/daylight/fog/foam baked into masters, not full seasonal or lighting reconstruction. Other six scenes unchanged. No APK assembled; all hardware tests pending. Kotlin blocked, Winter excluded.

## PHOTO-04 — photographic light modulation (aurora, space, glass)
CI #123 passed. Extend optional local photo pilot to six exact masters, add SHA-256 for aurora/space/abstract Full and Lite (new approved photographic references). Artistic base image is never warped or panned; two small color-selective translucent masks are computed on the decode worker (320x180 Full / 160x90 Lite each), then cross-modulated with a bounded 600s periodic phase. Aurora emphasizes green sky and reflection in conservative bands; nebula emphasizes colored diffuse light, rejects bright white pixels; glass emphasizes existing highlights. This is animated light intensity, not actual moving aurora ribbon geometry or physical refraction. Motion disabled draws base only. No terrestrial rain/snow on these artistic scenes. Existing water renderer unchanged; missing/invalid asset or failed decode falls back to original procedural scene. No per-frame allocations added by the light renderer. Host javac probe RED missing class then GREEN six temporal profiles and five mask checks. Two JUnit methods added; Android CI and physical visuals/performance pending. Combined 12-WebP ZIP separately prepared, SHA256SUMS, no binary repository upload or new APK. Fireplace, aquarium, window, seasonal layers remain open. No server, video, chat, new dependencies or Kotlin migration. Winter excluded.
