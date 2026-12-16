# PHOTO-21g — physical Ambient soak protocol

Status: NOT RUN on physical TVs. This protocol supplements AMBIENT_ACCEPTANCE.md and PHYSICAL_ACCEPTANCE.md, not a release approval. Standalone Winter Cabin is excluded. No new APK or device configuration is required by the host collector itself.

## Setup

Use one owner-authorized ADB target, an already installed known test build, and the same recorded asset pack (PHOTO-19k), profile, scene, weather and season for comparative runs. Record revision, APK package/version/signer, firmware/API, display size, Full/Lite, GPU backend, saver state and room conditions. Keep local evidence outside public Git. Confirm access to the stock Home and existing HDMI/ARC before starting. Do not select default Home, install, force-stop, clear data, change settings, disable sleep or run overnight without owner agreement. Keep the host awake and the ADB connection available; interruptions invalidate coverage, not necessarily the app.

## Run matrix

| Run | Scenario | Default sample interval | Ideal maximum sample count |
|---|---|---:|---:|
| 30 min | fixed rain/window or fireplace; repeat with rotation | 60 s | 31 |
| 8 h | one representative animated scene, then separate rotation run if needed | 60 s | 481 |
| 24 h | representative rotation and ordinary owner-authorized source/standby use; annotate hidden intervals | 60 s | 1441 |

On each supported TV first execute the nine-scene visual and remote checks in AMBIENT_ACCEPTANCE.md. For the 30-minute rotation run, use the existing five-minute visible interval. Repeat 10 Home/HDMI/app/return and 10 sleep/wake cycles separately; test quick A/B/A scene selection, seasonal reload, preview Back, low-memory trim and disabled motion. Include Full and Lite as applicable; do not assume the low-RAM property is the actual selected profile. Exercise Home/preview/Dream overlap if firmware permits, and check that stale photos are never published. Compare actual appearance before/after adaptive detail transitions. Keep primary scene objects and registered geometry intact.

From the repository root, replace DEVICE with the explicitly authorized ADB target and use the actual package ID (default shown). Choose one duration per run:

```sh
python3 tools/device_profile.py --serial DEVICE > device-profile.json
python3 tools/ambient_soak.py --serial DEVICE --minutes 30 > soak-30m.jsonl
python3 tools/ambient_soak.py --serial DEVICE --minutes 480 > soak-8h.jsonl
python3 tools/ambient_soak.py --serial DEVICE --minutes 1440 > soak-24h.jsonl
```

These are manual commands, not an instruction to start all three automatically. The collector does not launch or control the app. Use a distinct output file for every session; shell redirection overwrites existing files. Ctrl-C ends the collector, not the TV app. On unsupported firmware metrics are null, never zero-filled.

## Evidence interpretation

The JSONL header records schema, package, planned duration and interval; each flushed sample records monotonic elapsed seconds, process state, PSS/RSS in KiB when the meminfo summary matches the exact PID and package, system MemAvailable, thermal status (0–6 when exposed) and whether a different PID was observed since the last identified process. The footer records elapsed time, sample count, completion/interruption and NOT_EVALUATED. PID, serial, raw dumps, screenshots, accounts and logcat are not written. PSS/RSS are process-level memory, not GPU-only or Java heap. A missing/ambiguous PID, timeout or lost ADB connection is process_unavailable, not a crash diagnosis. process_changed_during_sample includes an unavailable second PID check; its memory fields are discarded. A changed PID does not prove a crash, and unchanged PID cannot exclude an unobserved restart or PID reuse. Thermal/MemAvailable are system-wide and may be absent. Sampling itself has overhead; do not run the collector during fine-grained FPS comparison unless the baseline uses the same sampling.

The schedule does not catch up missed samples in bursts; a slow query or host suspension reduces coverage. Ideal counts above include the initial and exact end sample, which real scheduling may miss. At most 2881 samples for 24 h at the minimum 30-second interval. Each ADB command has a 10-second host timeout. Final sample can finish after the planned duration. Completion means only the collection loop ended, not that every sample was valid. A missing footer is incomplete evidence.

Use existing Ambient diagnostics for three independent 60-second comparable sessions after 30 seconds warm-up, and MyTvPhotoLoad for opt-in stage timing. Record regular draw cadence, CPU p95, tier distribution and stalls separately from actual display presentation. For hidden/display-off callback cessation, use device traces where supported; memory sampling alone cannot establish this. Keep logs/traces locally and review before sharing. Check crash/ANR evidence and visible black screen manually; never infer their absence from PID samples.

## Proposed acceptance review

- No observed crash/ANR, persistent black screen, stale scene, blocked HDMI, focus loss or wake regression.
- Stable-tier regular draw cadence at least 90% of scheduled cadence and CPU p95 within nominal period are preliminary engineering targets, not GPU FPS or mandatory physical results.
- Compare memory at equivalent scene/profile/thermal state after warm-up and after repeated transitions; inspect sustained growth, not single peaks. Use a same-device baseline before setting numerical leak thresholds. A flat PSS series alone is not proof of no leaks.
- Record missing samples, gaps, observed PID changes, thermal throttling and hidden periods; investigate rather than silently drop them. Incomplete evidence is BLOCKED/NOT RUN for the affected case.
- Rust/SIMD promotion requires actual copy-inclusive Android measurements and fallback validation. Kotlin migration follows physical Java acceptance, not host tests.

All 30-minute, 8-hour and 24-hour physical runs remain NOT RUN. The synthetic clock test exercises scheduling only, not Android rendering or actual elapsed time.
