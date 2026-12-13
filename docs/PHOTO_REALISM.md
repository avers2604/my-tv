# PHOTO-01 — photographic ambient scenes: fixed composition

Owner direction (2026-12-14): redraw all nine backgrounds like photographs, visible natural effects; only weather and season change within the picture. Do not integrate ChatGPT, Astra, a chat module, model API, server or video into My TV. The existing accepted clock/screensaver layout is unchanged. Java remains the implementation language until actual acceptance.

## Geometry contract
One canonical camera/shot per scene. Keep lens, crop, horizon, landmarks, foreground objects, proportions and depth masks invariant. Weather and seasonal variants are registered to this master shot. Existing independent day/night lighting setting is retained; no automatic change of location/scene due to weather. Explicitly selected favorite rotation or time schedule remains separate and can change scene identity by user choice. Imported legacy live_scene_auto=true is accepted but no longer changes identity. Remove its selection in the gallery; the previously saved scene becomes the fixed scene. No migration that overwrites stored manual scene.

## Reference assets and next integration gate
Nine approved generated images were prepared outside Git as a reference-only WebP pack, 1600x900 Full / 960x540 Lite, 18 files, manifest dimensions and SHA-256. These are synthetic illustrations with photographic appearance, not actual photographs. Independent generated variants (forest dawn vs mountain lake; storm/moon coast vs sunset; winter city vs Lakhta; snowy window vs rainy window) are not geometrically registered and must NOT be used as automatic alternatives. Generated images contain baked flames, fish, snow, reflections etc.; do not pretend they are dynamic. Binary pack not committed by the text-only repository workflow; clean masters, aligned layers and runtime integration remain open.

| Stable ID | Fixed geometry | Layers required before use |
|---|---|---|
| live_weather | mountain lake master | terrain/trees; water-region mask; cloud/mist; registered seasonal vegetation and snow; moving ripples/reflections |
| live_city | Lakhta skyline master | unchanged skyline/buildings; water mask; illumination and seasonal ground; snowfall/fog/reflection |
| live_coast | rocky coast master | rocks/horizon invariant; water mesh and foam; cloud/rain and mist |
| live_aurora | snow mountain master | fixed terrain/star field; separate moving aurora ribbons and atmospheric light |
| live_space | nebula master | fixed star positions and nebula; restrained light/parallax effects; no terrestrial weather or seasons |
| live_abstract | glass macro master | fixed material geometry; moving reflections/light; no artificial seasonal switch |
| live_fireplace | firebox only | fixed bricks/logs; remove baked flame from master; animated flame, embers, heat and local light; no room |
| live_aquarium | aquascape master | fish-free base; independently moving fish layers, plant sway, bubbles, caustics |
| live_window | same frame and outside view | clear glass master and registered outdoor seasonal layers; rain beads, streaks, snow, frost; no room |

## Runtime acceptance
No videos or new network dependency. Weather layers drive existing weather readings; stale data neutral fallback, effect preferences respected. Use bounded image decode on worker, only visible scene resources retained, no full-resolution per-frame allocations. Full and Lite keep identical geometry; Lite reduces particles and texture resolution. Existing procedural path is fallback until all assets and actual physical rendering pass. No automatic photo pack activation from the reference-only ZIP. Test all nine scenes; for landscape/weather scenes confirm multiple weather codes do not switch location, preserve frame/landmark registration and avoid baked contradictory precipitation. For fireplace and aquarium check moving flames/fish, not a static photo with unrelated animated particles. Check frame timing, RAM and screen-off lifecycle on T4 (2 GiB), then other eligible TVs. No new APK, no hardware verdict, Winter Cabin excluded.

CI #120: Connect passed; TV failed before compilation because Maven Central returned HTTP 429 resolving build dependencies. Revalidate next CI without disabling dependency/security gates.

## PHOTO-02 — optional mountain lake pilot
CI #121 passed TV tests/lint/dependency gates. Add opt-in local photo-pilot/full/lake.webp (1600×900) or photo-pilot/lite/lake.webp (960×540) under existing app-specific external files directory. No extra permissions, server, video, or network. Worker decodes exact-size WebP with 1 MiB input cap and canonical path guard; one in-flight request per View, generation invalidation, no decoding in draw. Missing or invalid asset falls back to original procedural scene. Fixed camera, center crop only when aspect differs, bounded 24×16 Full or 12×8 Lite bitmap mesh deforms central open water only; no geometry changes to mountain/foreground/edge vertices. More visible depth-dependent rain/snow and existing fog overlay. Motion-off zero deformation, existing lifecycle controls scheduling. Asset already depicts dusk/light mist/reflections, therefore not a final clean master and no claim of seasonal variants, daylight reconstruction or full photographic weather matching. Other eight scenes unchanged, accepted screensaver layout unchanged. Benchmark labels Photo+Canvas if any pilot frames sampled. Local standalone mesh probe RED missing class then GREEN fixed geometry, motion, amplitude, neutral checks; three JUnit methods added, Android CI/hardware pending. Binary pilot ZIP created separately, not committed. Install only on authorized ADB/test device after compatible Java APK; remove only pilot folder and reopen to revert. No APK assembled.
