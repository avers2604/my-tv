# Ambient hardware acceptance matrix

Status: NOT RUN on physical TVs. CI tests cover pure logic, not driver, HDMI, rendering or power behavior.

## Devices
- iFFALCON iFF65Q72 (4K): verify actual API, RAM and view dimensions; ARC soundbar remains untouched.
- iFFALCON iFF50Q72 (4K): same checks; do not assume identical firmware.
- TCL 32S65A (HD): verify low-RAM flag/RAM and Android 11+; Lite only if detection qualifies.
- TCL Smart TV Pro / BeyondTV4 / rtd288o / AR04 (fourth target): owner screenshot confirms Android 11; retail model, RAM, GPU, ABI, physical display mode and Home/HDMI behavior unverified. See docs/devices/tcl-beyondtv4-ar04.md. All physical acceptance NOT RUN.

Record firmware, Android API, scene, AGSL toggle and backend. View dimensions are not necessarily panel resolution.

## Test sequence on every TV
1. Browse all nine scenes by D-pad. Verify responsiveness and thumbnails.
2. Preview each scene; Back leaves preferences untouched; fresh matching OK applies. Confirm no clock in previews, pure firebox and pure window in manual Ambient.
3. Switch between Home, HDMI/Tricolor, streaming app, settings and Home 10 times. No automatic Ambient launch or persisted key action over other sources.
4. Turn display off/on, enter standby, wake to configured source, repeat 10 times. Verify no recurring live-render callbacks while display is off. Some firmware may misreport display state; use traces rather than assuming success.
5. Exercise fixed, weather, shuffle (5 minute visible interval), day/night, stale weather and manual override. Confirm toggles and hidden-time exclusion.
6. Disable animations and repeat Home, manual Ambient and preview. Explicit diagnostic intentionally animates.
7. For each scene run diagnostics for 20–40 seconds; collect up to 600 samples, draw callback rate, elapsed CPU-side draw recording mean/p95 and process Java heap snapshot. Compare AGSL on/off for abstract/aurora if eligible.
8. Run 30-minute rotation and 30-minute single-scene soak, then repeat HDMI transitions and memory trim. Check crash/ANR, memory trend, thermal and presentation timing using adb tools where firmware exposes them.
9. Verify static wallpaper recovery and original HDMI/ARC volume operation.

## Acceptance targets, not measurements
- No crash/ANR, persistent black screen, wake regression or unintended HDMI interception.
- Full aims at 30 draw callbacks/s, Lite at 15. Measure actual presentation separately.
- CPU-side draw recording p95 below nominal 33/66 ms is preliminary, not proof of GPU/display FPS.
- No growing retained memory across repeated scene/source switches. Heap report is process-wide; GPU/native memory requires external measurement.
- Actual energy consumption requires external measurement; callback suppression alone does not establish watt savings.

All device rows remain NOT RUN until actual testing.

## Photo collection (LIB-09a) — physical checks NOT RUN
Open Quick Settings Photos, pick local USB/internal folder on each TV, cancel picker, absent picker, permission revocation, empty folder, 64+ photos, malformed/oversize/unsupported files, rotated/mirrored JPEG orientations 1–8, mixed portrait/landscape, 30s rotation and 10 key/HDMI/sleep/return cycles; verify no hidden rotation or stale result, Lite black bars and downsample, normal muted palette, no broad storage grant. Check provider interruption and memory with 4K photos. Session-only, no saved folder or Home/Dream integration yet.

## Hero artwork (LIB-10a) — NOT RUN on TV
Rapid D-pad A/B/A focus, long held direction, top dock to lower rows/settings, app launch/return, package update/reorder/trim/recreation; only current dock art visible, no stale swap, proper fallback/alpha, no wrong app art. Repeat with animations on/off and weak/full profiles. Perfetto MyTV.heroArt.soften plus UI frame timing and memory; compare baseline and no regression in initial focus.

## Static theme wallpaper / Glide (LIB-10b) — NOT RUN on TV
Cold/warm Home start, first-focus usable before picture, fallback color and caption, correct JPEG/PNG/WebP orientation/center crop/sRGB/dim/true-color, small/extreme/oversize/unreadable file fallback, normal vs Lite, repeated file revision updates, mood/rotation intervals, stop/resume/HDMI/trim and recreate during decode; no stale picture, memory growth or queued background rotations. Compare cache cold/warm, disk usage and MyTV.wallpaper.decode Trace, check no new network requests. Physical TV acceptance required, including first-frame visual tradeoff.

## Grid focus lab — LIB-11b (NOT RUN)
On each of four supported TVs, Quick Settings → Focus lab. Compare the same 60 tiles (5 columns) in both engines: 10 right/left, down/up, edge of row/last row, hold D-pad, reverse during scrolling, OK counts, toggle engine at item 36 and verify restored position, Back/reopen, sleep/wake. Visible toggle or MENU/INFO switches engine. Count position changes/OK, note focus loss/scroll jump and compare traces externally; no benchmark claim from counters alone. Test normal Home separately, confirm no regressions. Real app catalog/dock integration and final decision deferred.

## Procedural noise / fireplace (LIB-12a) — NOT RUN on TV
Compare normal fireplace motion with previous commit, validate smooth phase wrap, flame bounds and visual coherence, no increase in particle count; test weak-profile unchanged, reduced-motion and pause/display-off lifecycle; compare frame recording and memory on same TV. Verify no video playback or network, no native dependency. Evaluate optional GLES next.

## GLES lab (LIB-12b) — NOT RUN on TV
Quick Settings → OpenGL test: on eligible iFFALCON and TCL BeyondTV4/API30, record advertised version, GL_RENDERER/GL_VERSION and surface size, check abstract motion and OK toggle to Canvas/back, 10 pause/sleep/HDMI/focus transitions, Back and reopen. Check weak TV bypass, disabled motion, GL context recreation and errors, no ongoing requests while hidden, no crash/ANR or memory growth. Surface <=1920x1080 in lab only; check device compositor and GL driver behavior. Compare separately with existing Canvas/AGSL, not equivalent scenes or measured FPS. No automatic use on Home.

## Natural motion LIB-12c — NOT RUN on TV
Compare normal cloud/twilight/fog/rain/water and aquarium across fixed weather, cached weather updates, 600s phase wrap, reduced motion and sleep/HDMI transitions. Check no alpha flash or clipping, previous counts and weak appearance preserved, frame recording and memory on same firmware; no physically accurate optical claim. Existing GLES lab remains separate.

## Home performance (LIB-13a–c) — NOT RUN on TV
Manual 30s Home smoothness session on each eligible TV, identical D-pad sequence, check focus loss/HDMI/sleep/timeout early stop and no background collection, report only valid UI durations and library jank count; compare same firmware and profile. Manual authorized cold-start tool only when safe to force-stop My TV. Optional LeakCanary build separate from regular debug/release, verify retained Activity/bitmap contexts after repeated transitions; no uploaded heaps. See docs/PERFORMANCE_TESTING.md.

For unified physical device inventory and P0/P1 acceptance evidence, see docs/PHYSICAL_ACCEPTANCE.md and tools/device_profile.py. All physical rows remain NOT RUN.

Scope 2026-12-14: standalone Winter Cabin excluded from current acceptance; validate the nine integrated My TV procedural scenes only, with Connect as applicable. Existing four TV targets unchanged.
