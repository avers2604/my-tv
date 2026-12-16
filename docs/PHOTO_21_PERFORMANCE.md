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


## PHOTO-21b — authored-layer row ranges and opt-in load diagnostics

Implemented PhotoSeasonBand (blob a03c88bb650e19f45c54b6f5a12ad677f24069d6). One worker-owned instance per authored image resolves the scene and exact registered master policy, then binary-searches the original float pixel-center column bounds once; per-row ranges avoid repeated geometry/string checks on protected pixels and skip zero-alpha layers. Integer ARGB blend, winter permission and 160/255 lake reflection cap retained. Existing PhotoSeasonLayer retained as independent reference; fallback SeasonNative path unchanged. Integrating commit ea902c0901e2d14de5121b158071aa38c9bd62da. No new per-frame work, asset, dependency or JNI.

Actual repeat local javac 21 --release 17 run: 95,534,832 buffer elements exact old/new parity (six sizes including Full/Lite and tiny/odd sizes, four scenes, four seasons, null/exact/unknown digests, deterministic mixed/random ARGB and unused row tails). Compiled exact Git blobs of PhotoSeasonBand, PhotoSeasonLayer, PhotoSeasonPixels and RegisteredCitySeason. Repeat synthetic desktop JVM benchmark, one Full winter registered lake image's worth of 8-row arrays with repeated deterministic band inputs, 10 warmups per variant, 15 alternating samples, median summed pure blend time old 19.465 ms / new 10.054 ms (1.936x, 48.35% less time). Excludes Bitmap reads/writes, array initialization/copy, decoder, native, GPU and Android ART; not a device performance result or an FPS claim. The earlier interrupted turn reported a different host timing; this is the independently repeated run recorded here. Two JUnit methods commit 0e7fa6b4673795dedd046b845705dd79a60a2867 cover parity and invalid bands; Android run pending. This is a parity-preserving refactor, not a bug fix with an established failing old-output test.

PhotoLoadTiming (blob 1d03875247334468345fafb04fadaf9f50b547da) and PhotoLoadTicket (78574aed77d477fa8a353a7a63d0a6a18bb6f4eb) provide one optional fixed-size accumulator per worker request. LiveWeatherView existing explicit benchmark enables timing for subsequently started photo requests and disables at finish. Logcat tag MyTvPhotoLoad emits one summary per measured request, with scene, season, profile, total elapsed including thread startup, and accumulated milliseconds/call counts for MASTER (read/hash), DECODE, MASK and PATCH (read + decode), GRADE (Bitmap transfers and composition including recovery), NATURE (mask/decode/creation) and OTHER_DETAIL (artistic layers/aquarium sprites). Multiple domestic attempts accumulate; unused stages count zero. Outcome prepared/unavailable/cancelled is a worker result, not publication or first-visible-frame timing, and prepared may include clean/procedural fallback. A worker begun before enable is not timed; one begun before finish can log after finish. No paths, user data or network. Disabled mode has no timing arrays, clock reads for stages or timing log; only small branch checks. Runtime log formatting failure isolated from publication. Integration 5b1c7066ea467dd94730db9fc4c3c07e95be4667 and 7be1101b8bda551ee1f7d63b2324861979387ef2. Local exact-source Java timing probe PASS deterministic stage accumulation and 1000 opt-in/cancellation cycles; two JUnit methods b6aac33a880d0685f53997ec9ab9cf4914a774ae. Android CI at inspection: [{"id":49883725758,"status":"in_progress","conclusion":null}]. No SDK or actual TV run, no local APK assembly. Publication/first-visible-frame timing and detailed fallback counters remain separate future diagnostics work.

Next PHOTO-21c: memory pressure policy, seasonal reload lifetime and concurrent-view budget, without recycling displayed bitmaps. Retain PHOTO-19k asset pack and visual acceptance blockers.


## PHOTO-21c — cooperative photo memory-pressure policy

Previous PHOTO-21b Android CI 49883725758 completed successfully. Connect existing ActivityManager.MemoryInfo.lowMemory sampling to the per-view photo loader; no additional poller, permission or dependency. A low-memory transition releases the current published nature-layer reference without forcibly recycling any displayed bitmap. If a seasonal reload is pending or begins while pressure is active, drop the previous loaded frame reference rather than retain both old and new decoded sets. The existing procedural scene can temporarily be visible until the new primary photo is ready, and stays available if decoding fails. Normal-memory transitions retain the old-frame behavior.

PhotoLoadTicket blob f29d8818b033e984f4bbd999190e34913ad6164e adds a volatile, monotonic per-request memoryReduced latch independent of full cancellation. Existing or new in-flight requests under pressure skip optional nature preparation or stop it cooperatively between cloud/shadow/sunlight stages; partially prepared never-published nature bitmaps are discarded by the existing cleanup. A result posted just as pressure arrives drops its still-unpublished optional nature before display. The worker's main image and seasonal grading still run; aquarium sprites and artistic light layers are not trimmed by this policy. The low-memory state clearing does not restart a load or rebuild optional nature automatically; the next normal scene/season load restores eligibility. A reduced request remains reduced even if pressure recovers before it finishes. This avoids retry churn. Logcat MyTvPhotoLoad appends memoryReduced=true/false to the optional request summary; it describes the worker state at logging time, not necessarily publication state. No per-frame work added.

Calculated logical ARGB payload, using all existing optional nature layers:
| Scenario | Full before / pressure | Lite before / pressure |
|---|---:|---:|
| Retained landscape | 7.910 / 5.493 MiB | 2.417 / 1.978 MiB |
| Same-scene seasonal reload | 24.390 / 16.479 MiB | 8.350 / 5.933 MiB |
Potential avoided retained payload in reload: 7.910 MiB Full (32.43%), 2.417 MiB Lite (28.95%). These figures are arithmetic scenarios, not measured RSS, immediate reclamation, decoder/driver allocations or a global peak bound. Android/Canvas may retain previously displayed resources until its own reference lifetimes end. No reuse of mutable nature draw state across workers/views; process-wide concurrent compositor budget remains a separate unresolved task. Optional cancellation is cooperative, not preemption of BitmapFactory or ongoing JNI.

Actual local standalone javac --release 17 RED failed on absent pressure methods; GREEN compiled exact ticket and timing Git blobs (f29d8818b033e984f4bbd999190e34913ad6164e, 1d03875247334468345fafb04fadaf9f50b547da) and passed 11,000 assertions over 1,000 cross-thread pressure/cancellation scenarios, including no loss of essential work, optional suppression, request isolation and opt-in logging. Added two JUnit methods at 91a1f83a72673132af732f5fa018c5cae10eb8aa. Source integration: nature preparation bdf7a8aa236a0d5da64df60b3e66109e3d5017c7, loader fad13223d2b4b4cd6dfae9f752263793d91f1d7c, view d6c6cce23adf622b5ae86bf61b5ebd501f46313b. Android CI at inspection: [{"id":49891174544,"status":"in_progress","conclusion":null}]. No SDK/TV pressure simulation or measured heap reduction, no APK assembled locally, no assets changed. Acceptance: memory pressure during visible seasonal reload and during nature creation, hidden cancellation, recovery without reload loop, 30-minute rotation and real process/graphics memory snapshots. Next PHOTO-21d prepare same-TV copy-inclusive Java/native measurement and decide whether any actual Rust/SIMD hotspot warrants expansion; no release promotion before physical evidence.
