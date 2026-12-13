# LIB-07a — first source-level comparison
Date: 2026-12-13. My TV baseline bb87cb8751f1fca2b5708e98afa8fefb6cbfa26f. Source excerpts, upstream repository metadata and official documentation reviewed; not a full upstream audit, artifact resolution, license clearance or benchmark. No external code imported.

## Local implementation
- MainActivity.java: 4629 lines; RecyclerView GridLayoutManager with custom child rectangle, dock span, focus recovery by app key, scroll listeners. AppAdapter.java: 1018 lines, existing focus callbacks. A grid replacement is high regression risk; prototype a separate catalog screen.
- WallpaperPlayer.java: 335 lines. Initial decode synchronous on UI thread, later rotation uses single worker, bounds/sample/cover-scale checks, sRGB, optional dim then hardware copy. First improve first-load latency with cancellation and lifecycle tests, compare native ImageDecoder against Glide. Never manually recycle library-owned bitmaps.
- SceneGalleryAdapter uses 192x108 static Canvas previews; no need to replace with Glide for generated previews.
- WaterAtmosphere and AquariumScene use bounded arrays, gradient shaders and periodic sine waves. Noise should be low-dimensional, bounded samples, not Java per-pixel full-screen computation. Keep weak profile and no videos.

## Selected upstream source review
| Project / revision | Evidence | Reuse decision |
|---|---|---|
| DpadRecyclerView 9846df2ed1dba954f754ad36563802dd8c64d55d | build.gradle.kts, module build.gradle.kts, gradle/libs.versions.toml, ParentAlignment.kt; Apache-2.0 metadata. Source build compileSdk 36, minSdk 21, RecyclerView 1.4.0, Fragment 1.8.2, Kotlin 2.0.0. | Strong focus prototype candidate. Current source not drop-in: RecyclerView 1.4.0 requires compileSdk >=35. Upgrade AGP/compileSdk separately; don't automatically change targetSdk or minSdk. Resolve actual chosen release metadata. No Compose dependency needed for core module. |
| FastNoiseLite 785f37a9ad76e283586a379675085f2063ae03f7 | Java/FastNoiseLite.java, 2609 lines, MIT header; seeded 2D/3D GetNoise, frequency/noise/fractal/domain-warp setters. | P1 vendor pinned Java source with copyright/license notice after review; isolate adapter, use small precomputed field or bounded sample count. Test deterministic seed/range/time loop, compare existing sine effects. No native engine initially. |
| TV-Home eb66e0c0000d62e793baecd9c84310a626b61f9e | MainActivity.java, 1246 lines, byte-sized LruCache icons, last-focused package, TvInputManager. MIT metadata. | Compare cache budget and simple source list; My TV already has advanced focus, so no whole-app fork. Verify full license and relevant files before copying. |
| OpenTV 3fd847afc57ca452cf6ae298af8e55e7d0c0da67 | SmoothRowLayoutManager.java documents focus loss from scrolling inside onRequestChildFocus; AppRowAdapter.java has synchronous focus callback and worker palette/backdrop; InputsDropdown.java queries TvInputManager and uses vendor-specific launch component. MIT metadata. | Study bounded scroll alignment and async artwork with stale-result rejection. Existing My TV source resolution retained; never blindly copy MediaTek-specific intent. Source's position-only check not sufficient if list reorders; use stable app identity + generation. |
| SimonsLauncher 0878e9a9f0d7f60b8967c3dab4d823645e88c575 | TvFocus.kt has focus-aware fresh key/long press handling and composable layer animation; GPL-3.0 metadata. | UX reference only. Existing Java remote engine already supports gestures. No code copy into MIT distribution without license decision. |
| HushLauncher 08ec0f45db8c37bc731a0a186bec0f6c44f6ece6 | repository metadata GPL-3.0; source tree targeted paths did not match. | UX reference only, source review incomplete; no tracker/DNS changes or code copy. |
| Glide | repository metadata NOASSERTION; official configuration/hardware bitmap documentation reviewed; source internals not audited. | Compare async cache in one catalog screen, target-size decoding, memory limits, transformation compatibility. Review actual artifact licenses before adoption. |
| Lounge | repository metadata MIT, Rust; source internals not reviewed this pass. | Later baseline-profile/native architecture research, not a rewrite. |

## Ordered engineering tasks
1. Toolchain compatibility: version catalog without version changes; upgrade AGP/Gradle and compileSdk together to supported API 35/36 baseline after verifying JDK/Gradle matrix. Keep targetSdk 34 until separately assessed. Run all modules tests/lint; APK opt-in only.
2. Image loading: benchmark initial synchronous wallpaper decode, implement lifecycle-safe async first load with placeholder, stale request cancellation, fixed dimensions, no frame recycling races. Compare ImageDecoder/Glide; retain static wallpaper recovery. Introduce ExifInterface/DocumentFile only with local-photo feature.
3. DpadRecyclerView: one isolated catalog proof of concept, existing main grid untouched. Compare focus restore by stable identity, row edge, repeated keys, 10 source transitions and reorder; record startup/focus latency and memory, check Android 11/Google TV physical devices.
4. FastNoise Lite: license/provenance record and deterministic pure-Java adapter, bounded cloud sample prototype; evaluate seamless loop at 600s, no allocations in draw; low-RAM complexity limited. Compare visual output and actual CPU timing before using for other scenes.
5. Native GLES prototype for API 30–32 only after these results; no Film/Filament/libGDX bundle by default.
6. Remaining source review: Glide, Leanback, Hush UX, Lounge build/profiles, networking, SBOM. Resolve graph and security advisories before merging new runtime dependencies.

## Official verification
https://developer.android.com/jetpack/androidx/releases/recyclerview — 1.4.0 compile API 35+
https://developer.android.com/build/releases/agp-8-5-0-release-notes — AGP 8.5 max API 34
https://rubensousa.github.io/DpadRecyclerView/
https://rubensousa.github.io/DpadRecyclerView/testing/
https://developer.android.com/reference/android/graphics/ImageDecoder
https://developer.android.com/topic/performance/graphics/load-bitmap
https://bumptech.github.io/glide/doc/configuration.html
https://bumptech.github.io/glide/doc/hardwarebitmaps.html
https://github.com/Auburn/FastNoiseLite/wiki/Documentation

No dependencies changed, no APK, no hardware verification. Prior CI #85 (Android 11 migration) passed; documentation changes do not trigger CI.
