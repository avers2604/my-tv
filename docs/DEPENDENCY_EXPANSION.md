# My TV — dependency expansion (Android 11+)

Owner-approved floor API 30; keep Java/XML and current compile/target 34 / AGP 8.5.2 for first migration. Candidate versions are compatibility-oriented starting points, not assertions of latest or verified safe releases. Check AAR minCompileSdk, transitive graph, licenses/advisories and actual CI before activating. Do not add unused libraries to production APK.

| Library / tool | Candidate | Purpose | Integration task |
|---|---|---|---|
| AndroidX ProfileInstaller | 1.3.1 | baseline profiles | generate profiles from measured Home cold start and focus paths |
| AndroidX Macrobenchmark | 1.2.4 | startup/frame timing | separate benchmark module, physical TV tests; not production runtime |
| AndroidX UI Automator | 2.3.0 | D-pad and HDMI smoke | instrumentation only; no external automation server |
| AndroidX JankStats | stable 1.0.0 (metadata check before integration) | frame jank | opt-in local diagnostics; prefer stable compatible release if available |
| AndroidX Tracing | 1.2.0 | Perfetto spans | Home startup, app catalog, render and source transition instrumentation |
| AndroidX ExifInterface | 1.3.7 | photo orientation | local photo collections; bounded reads, no network |
| AndroidX DocumentFile | 1.0.1 | SAF photo folders | persisted URI and limited directory scan |
| AndroidX Palette | 1.0.0 | wallpaper colors | offline extract colors, cached off UI thread |
| Glide | 4.16.0 | icon/artwork cache | compare existing cache on low-RAM TV before replacing |
| OkHttp | 4.12.0 | bounded HTTPS client | review advisories and preserve trust/pinning; no remote backend |
| MockWebServer | matching OkHttp | network regressions | JVM test-only weather/update/Connect failure paths |
| Robolectric | 4.13.2 | Android framework tests | test-only lifecycle/preferences; verify SDK/JDK support |
| AndroidX Test runner/ext.junit | 1.5.2 / 1.1.5 | instrumented checks | separate test APK only |
| AndroidX Lifecycle | 2.7.0 | lifecycle controllers | adopt selectively if simpler than current callbacks |
| AndroidX Core | 1.13.1 | compatibility helpers | already likely transitive; declare only when using API |
| AndroidX TV Provider | 1.0.0 | Watch Next/channel | verify Google TV behavior/permission, avoid replacing launcher |
| AndroidX Media3 | existing 1.4.1 | camera RTSP only | deferred camera workstream; review upgrade separately |

## Order
1. Minimum SDK migration + CI repair.
2. Gradle version catalog + resolved graph/verification, upgrade toolchain in isolated branch if needed.
3. Photo collection (DocumentFile/ExifInterface/Palette); no broad storage permission.
4. Startup/profile/diagnostic tooling; test-only dependencies first.
5. Network and cache comparisons; adopt only measured benefits.
6. Android TV/Google TV interoperability and hardware acceptance.

References: https://developer.android.com/jetpack/androidx/releases/exifinterface ; https://developer.android.com/jetpack/androidx/releases/benchmark ; https://developer.android.com/jetpack/androidx/releases/media3 . Other candidate coordinates still need metadata/security verification. No cloud analytics, Google Play Services requirement, Compose rewrite, video-based Ambient or separate server. Native Canvas remains fallback for AGSL. Android 11 does not imply RuntimeShader support.

## LIB-04 — additional researched candidates (2026-12-13)
These are candidates, not activated Gradle dependencies. Keep API 30, Java/XML, no external server. SDK 34 is still the build constraint; minSdk increase alone does not permit newest AARs. Do not mix multiple libraries for the same task.

| Candidate | Concrete My TV task | Decision |
|---|---|---|
| androidx.leanback:leanback-grid | Prototype focus retention and row navigation in app catalog; compare existing RecyclerView | P1; prefer isolated grid artifact if compatible |
| androidx.leanback:leanback / leanback-preference | Native TV preferences and D-pad dialogs | P2; don't replace entire interface |
| androidx.constraintlayout:constraintlayout (MotionLayout) | Adaptive quick-control and phone remote layouts | P2; avoid full redesign |
| com.airbnb.android:lottie | Small local UI animations and status icons | P2; not Ambient/video substitute; disable motion as configured |
| androidx.graphics:graphics-shapes / graphics-path | Shape morph and reusable path operations | P2; test Java API, minCompileSdk and Kotlin runtime cost |
| AndroidSVG (com.caverock:androidsvg-aar) | Local trusted SVG icon import, render/cache once | P2; no network resolution of external SVG references |
| androidx.core:core-animation | Deterministic UI animation APIs | P2; compare built-in and DynamicAnimation first |
| androidx.interpolator:interpolator | Easing curves | P2; may already be transitive, avoid redundant declaration |
| androidx.collection:collection | Compact lookup structures for measured hot paths | P2; compare Android SparseArray and existing maps |
| androidx.savedstate:savedstate | Restore focus and selection after recreation | P2; use existing Bundle first |
| androidx.startup:startup-runtime | Consolidate initializer order if multiple initializers become necessary | P2; no extra eager startup for its own sake |
| androidx.benchmark:benchmark-junit4 | Microbenchmark catalog lookup, weather and renderer math | P1; instrumentation/test only |
| LeakCanary / Shark | Diagnose retained Activity, bitmap, camera/renderer and service references | P1; explicit debug/diagnostic only; no upload, no automatic production dumps |
| androidx.room:room-runtime + room-compiler (Java annotationProcessor) | Structured offline library metadata or VPN history if dataset grows | P2; don't migrate small preferences or credentials |
| androidx.paging:paging-runtime | Large local photo/media catalogs | P2; only if actual catalog warrants paging |
| androidx.mediarouter:mediarouter | Available media routes and user-selected output UI | P2; not a way to control external HDMI ARC/DSP or override OEM policy |
| JmDNS | Local discovery fallback on devices with broken NSD | P2; compare native NsdManager first, avoid persistent discovery |
| Filament | Physically based 3D aquarium or space experimental renderer | P3 separate prototype only; ABI/GPU/OpenGL/Vulkan capability and RAM gate |
| libGDX | OpenGL ES procedural particles / 2D and 3D alternative | P3 alternative to Filament, not both; separate prototype, no default dependency |

### First integration batch (after CI baseline)
- Add version catalog for current dependency versions; resolve dependency graph, check AAR metadata and advisories.
- Actual small photo feature: DocumentFile + ExifInterface; optional Palette with async cache.
- Instrumentation-only UI Automator and benchmark; JankStats stable 1.0.0 trial with opt-in window-level metrics, compare to existing draw recording stats. ProfileInstaller after generated profile and benchmark.
- Leanback-grid proof of concept in one catalog screen; retain existing D-pad behavior and no forced Leanback/Compose migration.
- LeakCanary debug opt-in and local analysis; measure low RAM before enabling.
- Optional 3D renderer prototype only after physical TV acceptance of current Canvas/AGSL. Android 11/12 cannot use RuntimeShader; a GL ES prototype could provide alternative but never assume support or measured gains. Preserve no videos, one active renderer, no background graphics.

### Research references
- https://developer.android.com/jetpack/androidx/releases/leanback
- https://developer.android.com/jetpack/androidx/releases/graphics
- https://developer.android.com/jetpack/androidx/releases/constraintlayout
- https://developer.android.com/jetpack/androidx/releases/core
- https://developer.android.com/jetpack/androidx/releases/metrics
- https://developer.android.com/jetpack/androidx/releases/benchmark
- https://developer.android.com/jetpack/androidx/releases/startup
- https://developer.android.com/jetpack/androidx/releases/collection
- https://developer.android.com/jetpack/androidx/releases/room
- https://developer.android.com/jetpack/androidx/releases/mediarouter
- https://developer.android.com/reference/android/net/nsd/NsdManager
- https://github.com/airbnb/lottie-android
- https://github.com/square/leakcanary
- https://bigbadaboom.github.io/androidsvg/
- https://github.com/google/filament
- https://libgdx.com/features/

No artifact versions pinned for new LIB-04 candidates yet; upstream docs confirm capabilities, not current project compatibility, security, or hardware performance. No build/permission/manifest changes in this research step.

## LIB-05 — deeper search: focus, shaders, security and build quality
Research only. The following additions are candidates or platform APIs, not resolved Gradle dependencies. Keep Android 11 minimum; compare with current Java/XML code and check compileSdk 34 metadata before selecting versions.

| Library / technology | Task in My TV | Decision |
|---|---|---|
| DpadRecyclerView (+ dpadrecyclerview-testing) | Compare D-pad focus retention, row scrolling and focus recovery with existing RecyclerView and Leanback Grid | P1, one screen prototype; select only one grid engine; check Java interoperability |
| FastAdapter | Reduce boilerplate in catalog RecyclerView adapters | P2, only if not redundant with chosen grid |
| FlexboxLayout | Flexible small controls and labels | P2, avoid on hot Home grid without measurements |
| Material Components | Selective dialogs and settings widgets | P2, check theme/size/focus, no global redesign |
| Android ICU APIs / ICU4J | Russian/English normalization and transliteration for app search | P1 use platform ICU where supported; no full ICU4J until needed |
| FuzzyWuzzy Java | Tolerant local app search | P2, compare tiny bounded edit-distance implementation and licensing |
| GLSurfaceView + EGL + GLSL (platform) | Optional fullscreen shader backend for API 30–32 and compatible newer devices | P1 prototype, one renderer, no background GL; query ES/driver capabilities and test surface lifecycle |
| ShaderEditor (markusfisch) | Reference implementation of Android GLSL live wallpaper | Research source, review license before reuse; no external shader code downloads |
| GPUImage | Offline transforms for own wallpaper assets | P2; not external HDMI/third-party video filtering; check maintenance and compare native API |
| Tink Android | Review misuse-resistant crypto for new data formats | P2, keep existing Android Keystore and protocol, no migration without compatibility tests |
| Conscrypt | Optional scoped TLS compatibility experiment on affected devices | P2, not global provider replacement or trust bypass; platform TLS preferred |
| Moshi | Typed JSON adapters for weather and local command data | P2, explicit size limits and validation; no parallel JSON stacks without benefit |
| Timber | Local structured diagnostic logging | P1, redact URLs, credentials, pairing data and private identifiers; no cloud log upload |
| AOSP apksig / apksigner | CI update package signature verification | P1 tooling; already apksigner in release; evaluate host verifier in test fixtures, no in-app dependency required |
| CycloneDX Gradle plugin | Generate SBOM from resolved dependencies | P1 build-only; choose Gradle/JDK-compatible release |
| OWASP Dependency-Check Gradle | Published vulnerability checks | P1 separate CI job, advisory freshness/false-positive review, no runtime dependency |
| NullAway / Error Prone | Prevent Java null bugs | P2, isolated Java modules first; latest Gradle Error Prone plugin 3+ no longer supports Android directly; don't enable blindly |

### Restrictions and alternatives
- HDMI-CEC privileged AOSP interfaces remain vendor/system restricted; do not claim libCEC/MediaRouter can bypass access on a normal installed launcher. Preserve vendor settings/known intents, user-consented native remote and actual ARC routing. No root/ADB workaround.
- androidx.security:security-crypto deprecated APIs in favor of platform Keystore; don't add as new storage foundation.
- Platform ICU first to avoid bundling large data tables. GL shaders are procedural rendering, not videos or filtering content from other apps/HDMI.
- Use native APIs where appropriate rather than dependency inflation. For prototypes, compare same scene or screen with existing implementation. CI-only libraries must not appear in APK.
- LIB-04 graphics engines still optional; native GLSL prototype is the first experiment before Filament/libGDX.

### Source references
https://github.com/rubensousa/DpadRecyclerView
https://github.com/mikepenz/FastAdapter
https://github.com/google/flexbox-layout
https://developer.android.com/guide/topics/resources/internationalization
https://github.com/xdrop/fuzzywuzzy
https://developer.android.com/develop/ui/views/graphics/opengl/environment
https://developer.android.com/reference/android/opengl/GLSurfaceView
https://github.com/markusfisch/ShaderEditor
https://github.com/wasabeef/android-gpuimage
https://github.com/tink-crypto/tink-java
https://github.com/google/conscrypt
https://developer.android.com/jetpack/androidx/releases/security
https://github.com/square/moshi
https://github.com/JakeWharton/timber
https://android.googlesource.com/platform/tools/apksig/
https://github.com/CycloneDX/cyclonedx-gradle-plugin
https://github.com/dependency-check/dependency-check-gradle
https://github.com/uber/NullAway
https://source.android.com/docs/devices/tv/hdmi-cec

Source capabilities checked; no resolved dependency graph, security clearance, version pin or measured performance established for this batch.

## LIB-06 — final extended research pass: procedural math, build governance and lightweight launcher references

Android 11+ remains the minimum. Candidate/source review, not a dependency resolution or implementation. No production additions in this commit.

| Candidate | Concrete task | Gate |
|---|---|---|
| FastNoise Lite (Java / GLSL) | Seeded noise for clouds, fog, fire and water; precompute bounded low-resolution fields or evaluate in shaders | P1; MIT, pin reviewed revision and retain notices; avoid full-screen per-pixel Java work |
| FastNoise2 (C++ SIMD) | Alternative noise generation if CPU benchmark proves bottleneck | P3; isolated NDK prototype, ABI/size and thermal comparison; do not bundle alongside Lite by default |
| JOML | Matrices, vectors and transforms for GLES scene prototype | P2; compare platform android.opengl.Matrix for small use cases; verify Android artifact/version |
| Khronos KTX-Software / Basis Universal | Compressed local texture assets if 3D renderer needs them | P3; optional prototype only; check device GPU formats, NDK/ABI and size; current procedural scenes need no textures |
| Subsampling Scale Image View | Large local photo inspection / cropped preview | P2; compare native ImageDecoder/BitmapRegionDecoder, D-pad accessibility and maintenance before adoption |
| Android ImageDecoder (platform API) | Target-size decoding and color space for local wallpapers | P1; API 28+, already available under API 30 floor, avoid redundant image stack |
| RenderNode / HardwareRenderer (platform API) | Cache stable landscape geometry; study display-list reuse | P1 experimental, preserve hardware Canvas fallback and correct invalidation; no software bitmap or second surface required for basic display-list experiment |
| Perfetto / Simpleperf | Investigate CPU/GPU scheduling, startup and render hotspots on authorized test devices | P1 development tools only; do not enable persistent collection in user APK |
| Dependency Analysis Gradle Plugin (AutonomousApps) | Find unused/transitive dependency mistakes before adding more libraries | P1 build-only; choose AGP 8.5.2 compatible version or upgrade toolchain separately; review advice rather than deleting blindly |
| Dropbox Dependency Guard | Detect unexpected resolved dependency graph changes | P1 build-only; baseline release runtime classpath and review diffs; complement or use Gradle locking, not substitute integrity verification |
| Cash App Licensee | Check licenses of resolved dependency graph | P1 build-only; approved license policy and manual review of unknowns, no automatic approval |
| Gradle dependency verification | Validate artifacts via reviewed checksums/signatures | P1 native Gradle tooling; bootstrap trusted metadata, never blindly trust first resolution |
| JCTools | Concurrent bounded queue prototype if renderer/network profiling identifies contention | P3; verify ART support and measure against existing executors; do not add merely for speed claims |

### Additional upstream references (not dependencies)
- HushLauncher: Java-style weather/icon-pack and compact TV home reference. Review actual source and license before reusing anything; no tracker blocking or DNS changes planned.
- SimonsLauncher: study off-main-thread target-size artwork decoding, focus behavior and safe-mode UX; published measurements are maintainer reports, not My TV results. Verify license compatibility before copying.
- TV-Home (LHesiquio): minimal Java home and HDMI source presentation, useful comparison for keeping Lite small.
- OpenTV: Java Apple TV-style launcher reference, app focus restoration and artwork cache.
- Lounge: investigate baseline-profile workflow and native-module design only; current Rust/NDK/JDK 21 / SDK 37 toolchain is not a drop-in for My TV. No streaming discovery/backend integration planned.
- No ADB self-debugging, stock launcher disabling, root or extra system privileges adopted from upstream projects.

### Sources
https://github.com/Auburn/FastNoiseLite
https://github.com/Auburn/FastNoise2
https://github.com/JOML-CI/JOML
https://github.khronos.org/KTX-Software/
https://github.com/davemorrissey/subsampling-scale-image-view
https://developer.android.com/reference/android/graphics/ImageDecoder
https://developer.android.com/reference/android/graphics/RenderNode
https://developer.android.com/reference/android/graphics/HardwareRenderer
https://developer.android.com/topic/performance/inspecting-overview
https://github.com/autonomousapps/dependency-analysis-gradle-plugin
https://github.com/dropbox/dependency-guard
https://github.com/cashapp/licensee
https://docs.gradle.org/current/userguide/dependency_verification.html
https://github.com/JCTools/JCTools
https://github.com/hush-tv/HushLauncher
https://github.com/simonsruggi/simonslauncher
https://github.com/LHesiquio/TV-Home
https://github.com/titanxdevz/OpenTV
https://github.com/Gingerbreadfork/lounge

Priority next: freeze research list, migrate existing versions to version catalog, capture resolved dependencies, validate licenses and metadata, then implement small feature batches with actual usages. First: photo metadata/SAF and noise prototype, followed by diagnostics and focus comparison. No blanket addition of candidate dependencies. Actual APK size, device compatibility, security review and performance remain unverified.

## Final language migration gate
Owner decision 2026-12-13: Kotlin migration is the final planned development phase, strictly AFTER actual physical-TV acceptance of the Java version and remediation of discovered issues. Until that gate, continue Java/XML, including library integration and optimization. No early application-code conversion. Evaluate Kotlin compiler/plugin, coroutine libraries and Kotlin-specific architecture only at FINAL-KOTLIN in ROADMAP.md. Do not prohibit Kotlin-based upstream libraries needed by Java callers now; adding a library is distinct from rewriting app source. Preserve existing XML; Compose is separate scope.

## Optional Rust compute
See docs/RUST_PLAN.md for module map, candidate crates (not resolved dependencies), ABI/JNI limits and measured acceptance. Java-first implementation, native batch prototype only after baseline; Kotlin remains final Android-layer migration. Do not bundle the full candidate stack.

## LIB-08a — implementation started
Shared catalog at gradle/libs.versions.toml. AGP 8.7.3 / compileSdk 35, Gradle 8.9, JDK 17; min 30/target 34 retained. Previous SDK 34 constraints in research sections are historical. Candidate dependencies not activated yet. CI release AAR metadata + unit/lint + resolved dependency reports; actual verification pending. Next graph review, compatible first library integration, local photo feature.

## LIB-09a — first activated feature dependencies
DocumentFile 1.0.1, ExifInterface 1.3.7, Palette 1.0.0 added with real manual Ambient slideshow uses. Kept previously planned conservative pins, not claimed latest. SDK 35 toolchain CI #86 succeeded across all modules; new dependency CI pending. No APK. Remaining Glide, focus, profiles, noise work still planned.

## LIB-10a — use existing renderer for tiny hero backdrops
Async preparation and latest-only queue implemented, byte-bound cache and Trace span. Glide deferred to local file/URI loader comparison: existing drawable snapshot remains on UI thread, but blur processing now moves to worker. No extra dependency for a 48x27 generated backdrop. Measure before claiming improvement.

## LIB-10b — Glide activated for normal local theme wallpapers
Pinned 4.16.0, runtime and annotation compiler, internal 32 MiB transformed cache, small bounded pools, no global resource memory cache. Existing decoder retained for Lite and fallback. Initial Home picture async, latest generation checks. No network, private SAF photos not cached. Check new resolved graph and actual CI; no security or performance clearance yet.

## LIB-11a — RecyclerView upgrade
Catalog 1.3.2 -> 1.4.0 with compileSdk 35 already configured; no DpadRecyclerView dependency or focus behavior rewrite yet. Verify CI, transitive graph and real D-pad navigation on all four eligible TV targets; isolate DpadRecyclerView proof of concept after baseline. Previous Glide CI in progress when committed. No APK.

## LIB-11b — DpadRecyclerView 1.4.3 experiment
Runtime dependency connected only to a manual FocusLabActivity with synthetic tiles and standard-grid comparison. Main launcher still GridLayoutManager. CI #90 all modules passed prior code; new dependency CI pending. No application Kotlin source or Compose migration. Real firmware tests required before adopting library in production grid.

## LIB-12a — FastNoiseLite active
Vendored pinned MIT Java source (not a Gradle download), 128-sample loop, normal-profile fireplace only; see docs/third-party/FASTNOISELITE.md. Lite retains original motion. DpadRecyclerView 1.4.3 Maven group corrected after CI #91 failure; new CI pending. No APK, no hardware measurements.

## LIB-12b — platform GLES proof of concept
No additional runtime dependency; nonexported fullscreen abstract scene, GLSurfaceView/GLES20, driver string and surface dimensions, on-demand requests and bounded surface, direct Canvas fallback. Not integrated into Home. Weak profile bypasses GLES experiment. Catchable shader errors fall back, fatal EGL/driver errors cannot be guaranteed recoverable. CI #92 succeeded prior code; new CI pending.

## LIB-12c — shared periodic noise
FastNoiseLite-backed PeriodicNoise reused by flame, normal cloud/fog/water and aquarium lighting. Fixed 128-sample tables, existing draw counts, no extra dependency, Lite unchanged. CI #93 passed prior GLES lab; new CI pending.

## LIB-13a–c — JankStats and opt-in LeakCanary
JankStats 1.0.0 runtime with manual bounded Home session; LeakCanary 2.14 optional debug only (-PenableLeakCanary=true). Added host startup script, not Macrobenchmark yet. ProfileInstaller and generated profiles remain LIB-13d. CI pending; no APK or measured performance improvement.

## LIB-13d / LIB-14a
Opt-in Java :benchmark with Macrobenchmark 1.3.4, UI Automator 2.3.0 and isolated target ProfileInstaller 1.4.1. No generated profiles yet; actual compilation/device run pending. Added build-only Gradle JSON dependency inventory and release runtime guard for test/diagnostic libraries, in routine CI. Inventory not SBOM/security audit; license/vulnerability/checksum work remains.

## LIB-14b–d — scoped SBOM and advisory tooling
Actual resolved runtime CycloneDX 1.5 graph, pending license queue, manual OSV advisory scan, checksum review procedure. No new runtime dependency. CI #96 TV/Connect passed; Winter HTTP429. New CI pending. No verified checksum metadata, no vulnerability-free assertion.
