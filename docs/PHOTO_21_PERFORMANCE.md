# PHOTO-21 — graphics performance audit and acceptance plan

Date: 2026-12-16. Scope: My TV launcher Ambient, Android API 30+, current Java branch design/photo-rust-stability, asset pack PHOTO-19k. Winter Cabin standalone is excluded from physical acceptance. This is a source audit and arithmetic baseline, not device profiling. No release or Kotlin migration decision.

## PHOTO-21a — reviewed baseline

Reviewed LiveWeatherView (c893e76d92a1e89416664568419bf8e350119041), PhotoLandscapePilot (9c2d5674bcbdaec0bfb5f02a4e05872269271f17), PhotoNatureLayers (3c2ed7d8878b5ae93b25666be7dea0e1cbeb1cd8), PhotoNatureMotion (085513ba77fd3c24f9eb1a03f6ed98109f1b18a2), AmbientAdaptiveQuality, AmbientFrameStats, AmbientDiagnostics, AmbientBenchmark, AmbientWorkloadPolicy, AmbientCachePolicy, PhotoGradeTransaction, WaterAtmosphere, AquariumScene, GpuAbstractEffect, SeasonNative and SkyNative; cross-referenced RUST_PLAN.md, AMBIENT_ACCEPTANCE.md and PHYSICAL_ACCEPTANCE.md. Prior PHOTO-19i Android CI 49843465472 passed as recorded in PHOTO-19j; not a device result. No new runtime source or APK in this audit.

Existing strengths:
- One in-flight photo load per compositor; cooperative cancellation, generation validation, and no decode in onDraw. Published bitmaps are not forcibly recycled.
- Seasonal composition runs on a private bitmap in 8-row bands, with fallback to a clean master on failure. Uniform weather/twilight tints already merged into one drawRect.
- Paints, paths, meshes and particle buffers generally reused in reviewed classes. This is source-level observation, not proof of allocation-free platform rendering.
- Adaptive frame periods 33/50/66/100/200 ms. Thermal, power-saver and low-memory floors; 12 overloaded intervals before degradation and at least 120 healthy samples over 20 seconds before recovery.
- On-demand fixed-size diagnostics already capture CPU-side draw recording, regular draw cadence, stalls >500 ms, tier distribution and sampled Java/native heap. No need to duplicate the session engine.

## Arithmetic pixel payload budget

| Component | Full | Lite |
|---|---:|---:|
| One ARGB_8888 base | 5,760,000 B | 2,073,600 B |
| Eight sky frames | 1,843,200 B | 460,800 B |
| Two shadow fields + sunlight | 691,200 B | 0 |
| Maximum base + nature payload per loaded landscape | 7.910 MiB | 2.417 MiB |
| New base + mask + authored seasonal layer during composition | 16.479 MiB | 5.933 MiB |
| Same-scene seasonal reload with old base + nature retained, plus those three new bitmaps | 24.390 MiB | 8.350 MiB |
| Three eight-row Java int scratch arrays | 150 KiB | 90 KiB |
| Water mesh vertices, float coordinates | 850 floats | 234 floats |

Calculated from exact pixel dimensions and 4 B/pixel; max nature payload assumes all relevant optional layers exist. These are simultaneous logical pixel payload scenarios, not process RSS, allocation limits, or measured peaks. Excludes row padding, encoded input, decoder scratch, GPU uploads/caches, direct buffers, other renderer families, already retired bitmaps and concurrent views. The reload scenario is not a guaranteed process upper bound. Seasonal mask/patch are released before new nature creation on normal path. Old displayed objects remain until managed/platform references are released. On-device peak and memory after repeated transitions must be measured.

## Findings and implementation order

| ID | Finding | Action | Priority |
|---|---|---|---|
| PERF-01 | Current diagnostics do not separately time master read/hash, decode, mask/patch decode, blend and nature preparation. | Add opt-in worker-stage timing and outcome counters (success/fallback/cancel), without per-frame logging, new permissions or always-on telemetry. | P1 |
| PERF-02 | Authored layer compositor revisits scene/geometry rules per pixel. | Benchmark pre-resolved scene policy and row/column coordinates against exact old implementation, including both registered city and lake exceptions. Preserve every pixel and all validation. | P1 |
| PERF-03 | Full tier 2 is reduced() but expensive() remains true. Nature, water detail, meshes and window optics may still run at high detail. | Separate essential motion from optional effects with progressive budget per tier; retain all primary scene objects and Lite behavior; test thermal recovery and visual transitions. | P1 |
| PERF-04 | Seasonal transition may retain the prior decoded frame while loading three full-size bitmaps. | Measure load peak first; investigate a bounded memory policy and skip optional work under pressure. No unsafe recycling of published bitmaps. Keep clean fallback. | P1 |
| PERF-05 | JNI currently accelerates fallback seasonal grading and cloud preparation only, with opt-in experimental debug resources. Authored season layers bypass SeasonNative. | Evaluate the actual authored compositor and cloud kernel on the same ARM TV, including Bitmap transfers and JNI copies. Do not promote host-only weather/fire/aquarium/glass kernels. | P2 |
| PERF-06 | CPU-side draw timing is not GPU presentation time; sampled heap does not measure graphics memory. | Capture device traces, presentation metrics where supported, and dumpsys meminfo snapshots. Label unavailable metrics as unknown. | P1 |
| PERF-07 | One worker per compositor is not a global memory limit. | Audit concurrent Home/preview/Dream lifetimes and cancellation; test repeated transitions and screen-off callback cessation. | P1 |

## Proposed measurement protocol (not yet run)

Use the same TV, firmware, app package/version/signature, asset pack hash, view size, scene, weather and season. Record Full/Lite selection, thermal and saver state; compare like-for-like builds. Prefer existing Quick Settings diagnostics and MyTvAmbientBench summary. For each cold/warm load use five independent samples per variant where feasible; separate read/decode/grade/nature and ready-to-first-visible-frame time. For steady rendering warm up 30 seconds, then three 60-second diagnostic sessions per representative scene (lake/window rain, aquarium, fireplace, abstract). Record median session results plus worst p95. Compare same-target tier distribution, stalls, CPU p95 and regular draw cadence. Where supported, collect actual presentation timing and process/graphics memory via local Android tools; report the metric definition and availability. Keep only local non-sensitive reports. For reliability use existing 30-minute rotation and single-scene soaks, repeated source and sleep/wake cycles.

Proposed engineering gates, subject to physical baseline: no correctness or lifecycle regression; exact pixels for pure compositor changes; Full/Lite preserved; no sustained retained-memory growth across repeated cycles; no crash/ANR or persistent black screen. Aim for at least 90% of scheduled regular draw cadence and CPU p95 within nominal period in a stable tier, not a claim about actual display FPS. Native promotion requires repeatable >=20% median improvement in the targeted complete stage (not isolated Rust kernel), no material p95/peak-memory/thermal/visual regression, and tested fallback on both relevant ABIs. These thresholds are proposed for review, not measured outcomes.

## Next blocks

PHOTO-21b: worker instrumentation and managed hot-loop optimization (PERF-01/02). PHOTO-21c: memory pressure and transition lifetime (PERF-04/07). PHOTO-21d: copy-inclusive native evaluation, only after measurements (PERF-05). PHOTO-21e: tier-specific detail budgets (PERF-03). PHOTO-21f/g: soak, regression and comparative evidence (PERF-06). PHOTO-22: physical reliability and signing/upgrade acceptance using existing protocol. Kotlin rewrite remains after physical acceptance. Keep PHOTO-19 residual botanical/visual defects open; they cannot be closed by performance improvements.

Environment: local javac present; Android SDK and Rust compiler not available in current container; no authorized TV connection. All arithmetic reproduced locally. No new dependencies, native package, asset revision, or benchmark performance claim.
