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
