# My TV — Pure Ambient / design direction
13.12.2026. Target: Apple TV/tvOS quality of focus, hierarchy and motion, not a literal clone or Apple branding. Classic/Cinematic Glass remains available. Pure Ambient is opt-in during validation.
## First implementation
Centered clock and date, compact top status row, optional primary Tricolor action (off by default; enable in Home design settings, requires configured HDMI input), existing bottom app dock, restrained backgrounds/focus; no new dependencies. Preserve app order, VPN/HDMI settings and backup. Existing RTL header falls back to Classic until specifically tested. Watch Next remains available if enabled.
## Future work
- Refine spacing, contrast, responsive TV dimensions, focus restoration and reduced motion; verify actual TCL screenshots at 720p/1080p/4K and 12/24h.
- Consistent typography and rounded focus surfaces, restrained 4–6% motion, short transitions without expensive realtime blur; Lite fallback for weak hardware only.
- Ambient gallery with licensed media and preview; cameras, remote editor, VPN Guard, Connect, performance screens share design tokens. No placeholder tiles for unimplemented features.
- Group settings by module; preserve existing actions and provide preview and reset. Optional colors from wallpaper, accessible contrast, adjustable interface scale.
- Do not copy Apple artwork, fonts or logos. No changes to HDMI switching, accessibility intercept or signing.
## Acceptance
Compare Classic vs Pure Ambient, D-pad paths status→primary TV→dock and back, no configured HDMI, missing port, resume after HDMI, clock invalid at boot, large text, narrow/short displays, fallback RTL, backup and old settings migration. Existing tests plus lint and build; hardware verification required before making it default.

The Pure Ambient shortcut preference affects appearance only; existing HDMI startup, remote assignments, source menu and Quick Control remain independent. Export/import includes the shortcut flag. Test both enabled and hidden states and verify D-pad navigation without the shortcut.

## Lite profile (TCL MT9221 / T221T01)
One APK, separate rendering mode independent of home design. Automatic uses ActivityManager low-RAM flag or reported total RAM <= 1536 MiB; manual Lite/Normal override. Do not copy this device-specific preference to another TV via portable backup. Effective policy never modifies saved appearance or HDMI settings. Lite disables advanced animation/glow, sky, live rotation, stats, and cinematic effects, preserves static wallpaper (target at most 1280x720 for a 16:9 screen, RGB565 decode), normal focus and apps. Existing hardware-bitmap path retained; actual peak memory depends on image aspect and hardware. Future: cameras one substream at a time; Ambient photos and genuinely animated live wallpapers, rendered in real time; no H.264 loops or video backgrounds. Full animation on capable TVs; simplified layers, fewer particles and reduced frame cadence only on weak hardware. Stop rendering whenever Home or Ambient is not visible. Approved wallpaper direction: scenic mountains/lakes/fjords/forest and abstract glass; actual image pack not yet included. Test TCL firmware LF1V108, armv7l, RAM/SDK via on-device diagnostics before asserting model; measure 30-min HDMI idle and return home, PSS and frame timing.

## Target device inventory
Three TVs: iFFALCON iFF65Q72, iFF50Q72 (4K QLED 60 Hz) and TCL 32S65A (HD 1366x768). External audio TCL TS6110. Test actual Android display size separately from panel resolution. 4K artwork quality is a goal, not a requirement to decode full 4K on a 2 GiB-class TV; choose resolution according to memory, display metrics and measured performance. Preserve all existing wallpapers, themes and selected wallpaper on update; new collections are additive. No automatic change to performance mode based on brand or retail model alone. Test all three TVs separately; soundbar connection not assumed.

## Google TV platform target
Use existing Android TV OS application architecture and both home designs, without a separate APK by default. Verify installation and operation as a regular TV app before testing HOME selection on each Google TV firmware. Stock launcher, Google TV profiles and recommendations must not be disabled or bypassed. Test D-pad/Back/Home, settings dashboard, Apps-only mode, ambient and HDMI/CEC as supported. Chromecast with Google TV and Google TV Streamer are external HDMI devices; panel controls require attached TV capability. Support is a target, not a verified certification. No UI or manifest change to TV launcher in this increment.

## My TV Connect phone UI — first modern layout
Full-screen native remote dialog, dark surface palette, rounded native ripple buttons with 48dp minimum height, contrast-aware disabled state and visible keyboard focus. Profile title and shortcuts first; navigation, sound/media, source/channel groups, optional touchpad and numeric/HDMI expansion, then app/keyboard/catalog/profile tools. All existing command handlers and per-TV settings retained. Native Android views, no graphics assets, new dependencies or animation engine. Check actual phone sizing, large fonts, TalkBack, landscape and OEM dialog behavior on devices. This is phone UI only, not a change to the TV launcher designs.

## Ambient catalog first increment
Quick Control lists only locally available scenes plus system screensaver settings. The black clock uses the existing moving clock and refresh logic without wallpaper decode or glow, and does not change the stored appearance. No new automatic scene scheduler; manual scene selection is explicit. Next: user-provided photo collections, gallery thumbnails and a lifecycle-aware real-time live wallpaper renderer shared by Home and Ambient. No video recordings or looped video assets.

## Live wallpaper direction (owner correction)
Use layered art plus procedural animation: snow and fireplace glow, rain on glass, drifting clouds/fog, aquarium fish, starfield, abstract flowing gradients. Prefer native Canvas/View and existing animation infrastructure initially; assess GPU effects by actual device support, without adding a game engine by default. Keep all existing wallpaper files and static choices. Standard quality on capable TVs; Lite is a hardware-specific fallback (fewer elements, lower render resolution/cadence, static fallback if required), not a universal energy-saving preference. No arbitrary fixed FPS or resolution guarantee until device measurement. Stop rendering on pause, invisibility, HDMI/app launch, and sleep in both modes. Existing manual performance override remains unchanged pending separate implementation.

## Weather-aware live wallpaper
Examples: Petersburg scene follows daylight, clouds, rain, snow or fog; nature scene varies cloud cover and wind-driven motion; winter room changes snow outside the window without replacing the whole artwork. Explicit mode chooses fixed appearance, weather adaptation of chosen scene, or automatic weather-based scene. Use existing selected weather city and shared Open-Meteo cache; data updates at the existing cadence, while graphics run locally in real time. Smooth transitions, bounded effects and no rapid lightning flashes. Time-based or neutral fallback if weather data is unavailable/stale; never change user wallpaper selection permanently. Full graphical quality on capable TVs; hardware-specific Lite reduces particles/layers only. See ROADMAP AMB-03.

## AMB-03a renderer first pass
Procedural Canvas sky and water landscape with weather categories and moving clock in explicit Ambient scene. Existing city/cache plus optional is_day; no additional network request, no media files. Full and weak-hardware render budgets, stop frame callbacks outside active visible scene. Subsequent work: real artwork layers, smooth transition, Home integration and actual performance measurement.

Weather transitions: bounded continuous cloud/fog/precipitation/night values, separate rain and snow fade layers, wind-dependent position integration and cached gradient overlays. No shader allocation per frame and no video. Visual transition defaults to approximately five seconds at full-scale delta; no measured performance claim. Next: seasonal palette and real artwork layers, then Home integration.

Seasonal landscape layer: selected weather city latitude/timezone, neutral palette for unknown/tropical coordinates, artistic winter/spring/summer/autumn colors, cached normalized mountain and shoreline geometry, wind-driven conifers. Weather effects remain independent from seasonal decoration. This is stylized procedural artwork, not a photorealistic asset pack. No decoding or new dependencies. Full vs weak hardware geometry budgets only; next actual device validation and richer layers.

## Live wallpaper on Home
Opt-in separate mode, existing wallpaper/theme preserved when switched off. Live Canvas background shared with Ambient, dark readability shade, no simultaneous static wallpaper decoder or cinematic app artwork. Explicit reduced-motion/animations preferences freeze Home scene without changing hardware tier. No changes to app tiles, HDMI routing, automatic idle clock or system wallpaper. Check Classic/Pure Ambient and actual device contrast.

Live wallpaper chooser: three original stylized scenes, shared weather/day-night/season/wind toggles, separate Home preference and one-shot fullscreen selection. Fixed clear weather mode is not a reduction in graphical quality. Actual city artwork, gallery thumbnails, automatic scene selection and per-scene customization remain subsequent work.

Artistic live scenes use original procedural gradients and geometry, independent of local weather: decorative aurora, fictional planet/starfield, flowing abstract color. Existing Home/ClockActivity lifecycle and weak hardware budgets apply. These are stylized first-pass scenes; no photorealistic assets or real aurora forecast. UI thumbnail gallery and advanced GPU effects remain planned.

Indoor scenes: stylized procedural fireplace and aquarium, plus a weather-aware window view with glass drops only during rain. No sound, video or network changes. Home and manual Ambient share scene IDs and hardware budgets; real device frame pacing remains to be validated.

Owner correction: full-screen firebox close-up only, and edge-to-edge window with exterior view only; no clock overlay on these two explicit manual scenes. Static actual-renderer thumbnails in native list, no moving gallery backgrounds. Home controls remain above wallpaper; hardware validation pending.

Home gallery adds explicit full-screen UI-free preview and apply/Back semantics; auto scene selection is opt-in and only maps fresh weather to existing weather-aware landscapes. Manual choice remains a fallback and is not overwritten by auto; no background scene changes while HDMI is active. Preview retains pure fireplace and window compositions.

Home playback options: fixed scene, auto weather, shuffled favorites with visible-session intervals, or user-configurable day/night schedule in TV local time. No automatic launch or rotation while HDMI/apps are in front; manual preview/ambient remains isolated. Scene transitions still immediate; next implement bounded single-renderer fade.

Scene change transition: fade out/in through black, single active scene and one combined contrast/fade overlay, no simultaneous renderers or full-screen bitmap. Nominal 1.6 seconds in visible animation time; reduced motion and previews skip transition. GPU shader implementation remains a separate capability-gated task.

Enhanced abstract rendering on Android 13+ hardware-accelerated non-weak devices uses native AGSL RuntimeShader, with existing Canvas gradient fallback on older/weak devices or Java shader failure. No new rendering surface, video, engine or dependencies. Thumbnail remains Canvas approximation. GPU compatibility and visual output not yet verified on physical TVs.

Fireplace remains full-frame firebox only: layered flame gradients, bounded multi-frequency deformation, textured logs and glowing ember bed. Window remains frame/glass/outdoor view only; wet-glass approximation uses independently fading drops, aspect-correct shapes, rims, highlights and trails. No actual background refraction or heat distortion yet. Canvas path works without API 33 and keeps weak-only detail limits.

Weather atmosphere adds procedural sunlight, gradient cloud layers, horizon haze, compressed mirrored scenery, water tint and perspective ripple/glint paths. Full profile only mirrors scenery; weak profile retains water motion with fewer elements. No captured frame or offscreen buffer. Artistic light position and approximate reflection/soft clouds are not physical simulation.

Aquarium uses separate lazy procedural renderer with shaded fish silhouettes, tail/fin articulation, periodic swim paths, layered plants, seabed and caustic-like light. No room or assets; weak profile reduces detail only. Fullscreen preview remains UI-free. Actual visuals and GPU cost require device checks.

Petersburg is an original stylized composite waterfront, not a geographically exact skyline. All profiles show Lakhta-inspired tower, fortress spire and St Isaac-inspired dome; only normal profile adds detailed facades and bridge ornament. Shared weather, night lighting and water reflection remain unchanged.

On-demand diagnostic session uses one renderer with bounded CPU draw samples and process-local last result. Draw cadence is not display FPS; heap snapshot is process-wide. Normal use does not sample. Frame scheduling subtracts CPU draw cost from nominal interval; no measured performance claim or change to hardware tier.

AGSL now includes optional aurora curtain overlay (Canvas stars and foreground remain) as well as abstract waves. Independent compatibility toggle leaves normal scene detail unchanged. Hidden Home memory pressure may drop unused optional renderer families, never active/pending fade resources. No guarantees about actual GPU memory reclaimed; hardware profiling still required.

Lifecycle: require display ON plus active/visible/focused/attached, attached-only display listener, recheck scheduled frames. Respect user/theme motion before forced Lite UI flags; benchmark alone explicitly animates. Preview requires matching fresh OK while focused. Physical acceptance checklist AMBIENT_ACCEPTANCE.md not yet run.
