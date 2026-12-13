# My TV — dependency expansion (Android 11+)

Owner-approved floor API 30; keep Java/XML and current compile/target 34 / AGP 8.5.2 for first migration. Candidate versions are compatibility-oriented starting points, not assertions of latest or verified safe releases. Check AAR minCompileSdk, transitive graph, licenses/advisories and actual CI before activating. Do not add unused libraries to production APK.

| Library / tool | Candidate | Purpose | Integration task |
|---|---|---|---|
| AndroidX ProfileInstaller | 1.3.1 | baseline profiles | generate profiles from measured Home cold start and focus paths |
| AndroidX Macrobenchmark | 1.2.4 | startup/frame timing | separate benchmark module, physical TV tests; not production runtime |
| AndroidX UI Automator | 2.3.0 | D-pad and HDMI smoke | instrumentation only; no external automation server |
| AndroidX JankStats | 1.0.0-beta04 | frame jank | opt-in local diagnostics; prefer stable compatible release if available |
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
