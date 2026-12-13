# My TV — Pure Ambient / design direction
13.12.2026. Target: Apple TV/tvOS quality of focus, hierarchy and motion, not a literal clone or Apple branding. Classic/Cinematic Glass remains available. Pure Ambient is opt-in during validation.
## First implementation
Centered clock and date, compact top status row, optional primary Tricolor action (off by default; enable in Home design settings, requires configured HDMI input), existing bottom app dock, restrained backgrounds/focus; no new dependencies. Preserve app order, VPN/HDMI settings and backup. Existing RTL header falls back to Classic until specifically tested. Watch Next remains available if enabled.
## Future work
- Refine spacing, contrast, responsive TV dimensions, focus restoration and reduced motion; verify actual TCL screenshots at 720p/1080p/4K and 12/24h.
- Consistent typography and rounded focus surfaces, restrained 4–6% motion, short transitions without expensive realtime blur; Eco fallback.
- Ambient gallery with licensed media and preview; cameras, remote editor, VPN Guard, Connect, performance screens share design tokens. No placeholder tiles for unimplemented features.
- Group settings by module; preserve existing actions and provide preview and reset. Optional colors from wallpaper, accessible contrast, adjustable interface scale.
- Do not copy Apple artwork, fonts or logos. No changes to HDMI switching, accessibility intercept or signing.
## Acceptance
Compare Classic vs Pure Ambient, D-pad paths status→primary TV→dock and back, no configured HDMI, missing port, resume after HDMI, clock invalid at boot, large text, narrow/short displays, fallback RTL, backup and old settings migration. Existing tests plus lint and build; hardware verification required before making it default.

The Pure Ambient shortcut preference affects appearance only; existing HDMI startup, remote assignments, source menu and Quick Control remain independent. Export/import includes the shortcut flag. Test both enabled and hidden states and verify D-pad navigation without the shortcut.

## Lite profile (TCL MT9221 / T221T01)
One APK, separate rendering mode independent of home design. Automatic uses ActivityManager low-RAM flag or reported total RAM <= 1536 MiB; manual Lite/Normal override. Do not copy this device-specific preference to another TV via portable backup. Effective policy never modifies saved appearance or HDMI settings. Lite disables advanced animation/glow, sky, live rotation, stats, and cinematic effects, preserves static wallpaper (target at most 1280x720 for a 16:9 screen, RGB565 decode), normal focus and apps. Existing hardware-bitmap path retained; actual peak memory depends on image aspect and hardware. Future: cameras one substream at a time; Ambient still images first, optional hardware-decoded 720p H.264 only after measuring; no live background playback behind home. Approved wallpaper direction: scenic mountains/lakes/fjords/forest and abstract glass; actual image pack not yet included. Test TCL firmware LF1V108, armv7l, RAM/SDK via on-device diagnostics before asserting model; measure 30-min HDMI idle and return home, PSS and frame timing.

## Target device inventory
Three TVs: iFFALCON iFF65Q72, iFF50Q72 (4K QLED 60 Hz) and TCL 32S65A (HD 1366x768). External audio TCL TS6110. Test actual Android display size separately from panel resolution. 4K artwork quality is a goal, not a requirement to decode full 4K on a 2 GiB-class TV; choose resolution according to memory, display metrics and measured performance. Preserve all existing wallpapers, themes and selected wallpaper on update; new collections are additive. No automatic change to performance mode based on brand or retail model alone. Test all three TVs separately; soundbar connection not assumed.

## Google TV platform target
Use existing Android TV OS application architecture and both home designs, without a separate APK by default. Verify installation and operation as a regular TV app before testing HOME selection on each Google TV firmware. Stock launcher, Google TV profiles and recommendations must not be disabled or bypassed. Test D-pad/Back/Home, settings dashboard, Apps-only mode, ambient and HDMI/CEC as supported. Chromecast with Google TV and Google TV Streamer are external HDMI devices; panel controls require attached TV capability. Support is a target, not a verified certification. No UI or manifest change to TV launcher in this increment.

## My TV Connect phone UI — first modern layout
Full-screen native remote dialog, dark surface palette, rounded native ripple buttons with 48dp minimum height, contrast-aware disabled state and visible keyboard focus. Profile title and shortcuts first; navigation, sound/media, source/channel groups, optional touchpad and numeric/HDMI expansion, then app/keyboard/catalog/profile tools. All existing command handlers and per-TV settings retained. Native Android views, no graphics assets, new dependencies or animation engine. Check actual phone sizing, large fonts, TalkBack, landscape and OEM dialog behavior on devices. This is phone UI only, not a change to the TV launcher designs.

## Ambient catalog first increment
Quick Control lists only locally available scenes plus system screensaver settings. The black clock uses the existing moving clock and refresh logic without wallpaper decode or glow, and does not change the stored appearance. No new automatic scene scheduler; manual scene selection is explicit. Next: user-provided photo collections, gallery thumbnails and bounded local video scene lifecycle.
