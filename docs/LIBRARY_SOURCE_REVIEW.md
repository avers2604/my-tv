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

## LIB-07b — Lounge: image preparation, startup and native boundary
Date 2026-12-13. Upstream Gingerbreadfork/lounge revision 39a87dfecd21564bd9ecacc924cffaf4a3043bc5 (MIT repository metadata; no imported code). My TV baseline 34d0adfb1664fc013411ff793ba91142bc774bb7.

### Actual reviewed implementation
- core/lounge-artwork/src/lib.rs: 1363 lines; source limits 12 MiB, 8192 side, 13 MP, style-specific target sizes, orientation handling, multi-style preparation, palette extraction and disk output. Examples: icon 160x160, banner 340x192, backdrop 160x90, wallpaper 1920x1080 or 3840x2160. It has native JPEG/WebP/PNG paths; comments describe behavior, not independent performance evidence. Do not copy limits wholesale: My TV has its own wallpaper pixel limits and device budgets.
- core/lounge-core/src/worker.rs: single core worker, artwork preparation plan, cache lookup by source metadata, optional Rayon pool and bounded work batches. Good model for deduplicating expensive work, but My TV's scale does not warrant a complete native graph/store.
- core/lounge-graph/src/color.rs: HSL and OKLab conversions, contrast checks, saturation/lightness constraints, palette-derived focus light. Good design idea; implement/measure Java/AndroidX Palette first. No claim that color math requires Rust.
- core/lounge-core/src/search.rs: generation IDs for stale responses, bounded result links (600), plugin response deadline (20 s). Transfer generation and bounds concept, not plugin timeout or streaming search: local application search must remain fast and offline.
- core/Cargo.toml: Rust 1.88 minimum, edition 2024, UniFFI 0.32, Tokio, Rayon, rusqlite bundled, image, turbojpeg, libwebp-sys, blake3, Wasmi and other crates. These are upstream declarations, not recommendations to use all. Native image module brings C/C++ build requirements as well.
- android/core/bindings/build.gradle.kts: cargo-ndk tasks for native ABIs, host build for Kotlin binding generation, NDK path, UniFFI generated sources and JNA; default native build ABI arm64-v8a, app filters arm64-v8a and armeabi-v7a. Embedded companion SPA adds Node/pnpm build. Upstream app compile/target 37, min 28, AGP declaration 9.4.1; not a verified drop-in or recommended toolchain for My TV. No external server or new companion architecture needed here.
- android/app/build.gradle.kts and tools/baseline-profile.sh: profile variant, ProfileInstaller 1.4.1, checked-in baseline-prof.txt, device script exercises launcher then dumps ART profile (script targets API 33+). Adopt measurement idea, not upstream script as-is; use AndroidX Macrobenchmark/BaselineProfileRule compatible with My TV's test environment. Keep Android 11 floor and existing signing. No automatic APK assembly in routine CI.
- Local My TV MainActivity.showHeroArt(): cache miss calls HeroArt.from on UI/focus path, LruCache bounded by 32 entries rather than bytes. WallpaperPlayer.showFirst(): synchronous decode before first frame, later single-worker rotation; existing dimensions/sRGB/hardware copy and memory trim. These are observed candidates, not measured bottlenecks.

### Design decisions and implementation gates
1. P1 Java image pipeline: prepare current wallpaper and hero art on bounded single worker; generation token, stable app key, content revision, reject results after pause/trim/close, maintain fallback background and immediate focus response. Keep no duplicate ownership of GPU buffers; do not recycle bitmap still referenced by rendering. Use byte-accounted cache (allocationByteCount), bound disk cache by bytes, prune off UI thread, invalidate by file revision/package update and size/transform variant. First measure before changing cold-start first-frame behavior. Native ImageDecoder API 28+ available at min 30; compare direct target-size decode, hardware immutability and dimming paths. Existing BitmapFactory fallback. No network or broad storage permission.
2. P1 Startup profiling: isolated benchmark/profile module/variant after toolchain migration. Measure cold/warm start and first usable focus, use generated Baseline + Startup Profiles. Compare same physical TV with/without profiles. No fabricated baseline rules or APK size/speed claim.
3. P1 Cache and UI palette: AndroidX Palette or bounded Java color sample off UI thread, contrast requirements and user theme priority. Cache by identity plus revision; no per-frame extraction.
4. P2 Rust experiment only after CPU traces demonstrate expensive batch work. Candidate single batch: procedural noise tile / large geometry array, or large local photo indexing/metadata. Compare Java FastNoiseLite/native platform decoder and native implementation inclusive of JNI transfer, allocation and startup cost. No Rust for D-pad, HDMI/CEC/ARC, Canvas lifecycle, network pult or small preference/search lists merely for speed.
5. Native gate: separate optional experiment with Java fallback, minimal JNI surface (batch primitive/direct buffer calls, no per-particle crossings), handle native errors, avoid retaining Activity references, no unsafe unchecked lengths, cargo lock and audit, reproducible build and correct 32/64-bit ABI coverage verified on target TV firmware. Check native page size compatibility and APK/native memory overhead. No mandatory Rust/JNA/UniFFI/NDK in current APK; no WASM plugin system/SQLite replacement/parallel runtime.
6. Suggested project-specific acceptance gate for native experiment (not a benchmark result): >=20% median wall time improvement for targeted workload, no p95 regression in focus or launch and no meaningful additional memory/thermal cost; compare device runs and decide explicitly. If no gain, retain Java. Do not infer native faster from language alone.

Sources: upstream paths at https://github.com/Gingerbreadfork/lounge/tree/39a87dfecd21564bd9ecacc924cffaf4a3043bc5 ; Android documentation https://developer.android.com/topic/performance/baselineprofiles/overview ; https://developer.android.com/topic/performance/baselineprofiles/measure-baselineprofile ; https://developer.android.com/topic/performance/memory/bitmaps ; https://developer.android.com/reference/android/graphics/ImageDecoder ; https://developer.android.com/ndk/guides/jni-tips ; https://developer.android.com/ndk/guides/abis .

No source copied, native dependency integrated, APK built, or device performance measured. Next: review toolchain compatibility and implement version catalog and small benchmark-first image pipeline batch.

Owner follow-up: formal Rust scope and non-goals recorded in docs/RUST_PLAN.md (RUST-01–05). No native dependency yet; 20% targeted median improvement remains proposed, not measured.
