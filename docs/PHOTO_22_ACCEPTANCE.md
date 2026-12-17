# PHOTO-22 — reliability and physical acceptance preparation

Date: 2026-12-16. Branch design/photo-rust-stability. Android 11+ (min 30, target 34), current Java implementation. My TV Launcher and Connect only; standalone Winter Cabin remains excluded from physical acceptance. No APK assembled or device accessed in this step.

## PHOTO-22a — isolate optional nature renderer failure

Previous PHOTO-21g CI 49900302344 completed successfully (selector, TV, Connect, standalone Winter build checks; acceptance APK job skipped). This confirms the previous revision, not the new changes below.

Source audit: PhotoFaultPolicy already latched a nature rendering failure independently of base rendering, but PhotoLandscapePilot retained the failed optional texture set and continued to prepare new nature layers on later seasonal/scene loads. Existing procedural fallback for base failures and AmbientSafety static fallback remain unchanged.

Added monotonic per-request nature suppression to PhotoLoadTicket, independent of memory pressure and cancellation. The main thread signals the active worker after a nature fault and drops the displayed nature reference without recycling it. Subsequent requests inherit the compositor's fault latch; loadNature exits before mask decoding, existing cooperative checkOptional checkpoints stop optional work in progress, and publication discards an unpublished nature result if suppression occurred late. Base image, seasonal grade, domestic sprites and the existing memory-pressure/native-grade policy are unaffected. The fault latch remains per compositor instance; recreation may retry. No global persistent disable, no new thread, dependency or asset. Opt-in timing adds natureSuppressed=true/false (also true under memory pressure).

Tests first: 7c0574d3fa1415b8a0bf857b5dc72d944c7111a9 (two JUnit methods). Actual local RED: javac --release 17 failed missing natureSuppressed/disableNature. GREEN: 1000 cross-thread cycles passed, including idempotence, essential work, independent pressure/cancellation and fresh ticket behavior. Exact local ticket blob 0cd19c7d119e7f2758d866e984c1ba8d7dd30ac1, dependencies f5a1b41a213436f8968784790f87113240dbdd6c and abb02e65d8b995c0e49885fb679d86e8d1776cfb. Integration 8690f425eddaf0124b0840dcfd52347c32c455b5. This proves ticket behavior, not an injected Canvas/Bitmap failure on Android. A decoder already executing a platform call cannot be interrupted immediately. No claim that native/GPU resources are freed immediately after dropping references.

## PHOTO-22b — prepare exact asset pack for reproducible test build

Existing stage_registered_photo_pack.py and stage_photo_bundle.py intentionally pin older PHOTO-13b/14d packs and must not be used for PHOTO-19k. Added tools/stage_photo19k.py, standard-library-only host staging tool, exact archive SHA-256, 24 MiB archive cap, 92 asset/sidecar pairs, strict category/profile/path validation, per-entry size caps (1 MiB or 256 KiB for nature/sprites), sidecar SHA-256 and ZIP CRC via read, fresh destination, validate before writing, temporary staging directory. No generic ZIP extraction, no APK or device action. Use a private parent directory, no concurrent writers to the destination. It accepts only the pinned archive; not a general image validator and not an independent proof of image semantics.

Archive: My-TV-PHOTO-19k-seasonal-boundaries-test.zip, 19,623,628 bytes, SHA-256 d8c4846a7a164ad459336432bdcf6793f460b03bb46767480ac611e079bddf84. Stored in the owner's My TV graphics library, not committed to public Git. Exact script blob 027f27223ce8545b0f60f17f7fed301c654775a8, tests 1200df56951a7862cb6d86c3d342eb2163645bfa. Test-first commit a477fe521f55ee9ec55b9cfa9fffac833b05b5ab, implementation 2a71def23556233eeda98c421fe0b43034314a5e. Local RED missing module, GREEN 5 unittest tests (0.035 s). Both local files match remote Git blobs. Actual staging of the pinned archive succeeded; independently compared all 184 staged files byte-for-byte to ZIP, verified CRC and decoded all 92 static WebPs with Pillow, 46 Full and 46 Lite, correct category dimensions. Pillow is not required by the staging tool. Tests are in tools, matching existing asset-tool convention; run explicitly, not assumed part of Android CI.

From repo root, after obtaining the exact archive from the owner's library:
```sh
python3 -m unittest discover -s tools -p test_stage_photo19k.py
python3 tools/stage_photo19k.py My-TV-PHOTO-19k-seasonal-boundaries-test.zip staged-photo19k
```
For a later explicitly authorized build, the existing Gradle property -PphotoAssetsDir must point to the absolute path of staged-photo19k (parent of mytv-photo), not the ZIP or the mytv-photo subdirectory. Existing external local-file override can take precedence over bundled assets; record/verify the actual active pack on the TV. Do not silently overwrite owner files or uninstall. No build command executed. Actual Android WebP decode and GPU output remain unverified.

## PHOTO-22c — next physical readiness gate

| Target | Current evidence | Next |
|---|---|---|
| T1 iFFALCON iFF65Q72 | NOT RUN | API/RAM/ABI, P0, ARC/CEC, Full, soak |
| T2 iFFALCON iFF50Q72 | NOT RUN | API/RAM/ABI, P0, profile, soak |
| T3 TCL 32S65A | NOT RUN | verify API >=30 first; if lower, unsupported; Lite if selected |
| T4 TCL Smart TV Pro / BeyondTV4 / AR04 | prior owner-reported preliminary P0 7 PASS, 1 N/A, 1 PARTIAL; APK identity unresolved | confirm actual package/signature/version, factory Home and Connect; repeat UI and P0/P1 on new revision |

Use existing JAVA_ACCEPTANCE_RU.md, PHYSICAL_ACCEPTANCE.md, AMBIENT_ACCEPTANCE.md and PHOTO_21_SOAK.md. Before any new APK: identify installed signer and package, retain known-good Java APK/settings and stock Home access; do not replace using mismatched test key. Prior T4 UI issues have code changes but not physical retest; new vs old style weather/cameras, dock visibility/blur, clock readability and Connect dashboard remain acceptance cases. Full static backdrop blur is not live-scene blur; Lite uses tint. Test malformed/missing local asset fallback and registered master mismatch on a separate test setup with reversible asset changes, never modify owner files without consent. Check nine scenes, geometry, visual residuals from PHOTO-19, 10 source transitions and 10 sleep/wake cycles, manual safe mode, hidden callback cessation, 30 min/8 h/24 h soak. Optional nature failure must keep the primary photo, base failure must keep procedural fallback, scene failure must keep static safe mode; actual fault injection requires isolated test harness/build and is not performed here.

CI 49901254808 for PHOTO-22a integration cancelled by subsequent pushes. Latest combined revision CI 49901475241 pending at inspection. No physical test, signature verification of installed APK, release, version bump, Rust promotion, or Kotlin migration. Do not mark the project ready for production on this basis.


## PHOTO-22c — offline APK identity and upgrade gate

CI 49901475241 completed successfully: TV, Connect and independent Winter module verification, selector success, acceptance APK skipped. This verifies PHOTO-22a/b Android integration; Winter is still excluded from physical acceptance.

Added tools/apk_preflight.py (Python 3.11+, Android SDK Build Tools aapt2 and apksigner, no ADB, no install). Compare two local owner-supplied standalone APK files: a verified copy of the currently installed APK and a proposed candidate. Check package ID, positive versionCode, min/target SDK, single verified signing certificate SHA-256, APK SHA-256 before/after inspection, and apksigner verification at the actual device API (min=max). Candidate must match project minSdk 30/targetSdk 34, same package and exact signer, strictly higher versionCode. Reject missing/ambiguous metadata, unsupported API, signer/package mismatch, equal/older version, split/extended version metadata when reported, tool errors and file changes. No signing-key access, no private paths, raw SDK output or certificate subjects in report. Exit 0 = identity MATCH only; exit 2 = BLOCKED. Acceptance always NOT_RUN. Same-signer comparison is deliberately conservative, not support for signing rotation, split installations, or general Android long-version semantics. Use only known standalone project APKs without versionCodeMajor, not arbitrary bundles. A MATCH cannot prove that the reference is the APK actually installed, nor that installation, firmware, ABI, permissions, storage, data migration, or Home recovery will succeed. Local files must not be modified concurrently.

Tests first: local RED missing module, then 5 unittest tests PASS (0.003 s), covering strict metadata, signature parsing, version/SDK/package/signer gates, actual API arguments, changed file and no automatic acceptance. Test commit 9050896a1389cb0a79eceb5d20baf1bab2f57ed5, implementation 9a19173d8bc9b29c455593b4fd6b7b6b3ae78d98. Exact local Git blobs 6ecb55c130495705eff22880d916b9db3baa560e (tests) and 8504c00c203fcce35f6e61c185196c6fd4042b2c (script). Missing SDK executable CLI test returned BLOCKED/exit 2. SDK outputs in unit tests are fixtures; no real apksigner/aapt2 available in current environment. No actual APK verification performed. Combined Android CI 49902285757 queued at inspection.

From repository root, with trusted Android SDK Build Tools on PATH and owner-confirmed APK files:
```sh
python3 -m unittest discover -s tools -p test_apk_preflight.py
python3 tools/apk_preflight.py --installed-apk installed-reference.apk --candidate-apk candidate.apk --api 30 > upgrade-preflight.json
```
Replace API 30 with measured API; use --package for actual Connect package or a known test variant. Use explicit --aapt2 and --apksigner paths if necessary. Run separately for each app. Keep output local. A blocked or missing reference means stop and resolve identity; do not uninstall, change signing keys, or force downgrade.

### Control Java revision and recovery

Current TV versionName 4.4/versionCode 25, unchanged from prior acceptance. Connect identity must be checked independently. The current branch is a source candidate, not an upgrade release. If installed TV versionCode is 25, the new strict upgrade gate will reject another code 25 APK even with the same signer. A later authorized release/build must choose an appropriate higher versionCode and known signing identity; no automatic bump or key generation. For an isolated test-only same-version reinstall, use a separate owner-approved test procedure; it is not evidence of an upgrade.

Before any installation: record installed package, version, signer, API and reference APK hash; retain known-good APK and existing settings export if supported, confirm factory Home and settings access, HDMI source and ARC baseline. Preserve user data; rollback to an older version is not generally guaranteed by Android and may require a separately agreed recovery plan. Do not select default Home until launch and remote/HDMI checks pass. On persistent black screen, blocked input, wake failure or ANR, stop testing, use the already verified stock Home/settings recovery path, record the defect and do not proceed to the next device. No disabling stock launcher, force-stop, uninstall, clear-data, reset or firmware changes without explicit owner approval.

Next PHOTO-22d: close source-only checks and record a single control-build manifest (revision, exact asset archive SHA, signing identity, package/version, min/target, dependency/CI evidence). Actual device signature/API data and approved build/signing decision are blockers for an in-place upgrade test. Physical P0/P1 and soak remain open; Kotlin and Rust promotion remain gated.


## PHOTO-22d — Java control baseline (2026-12-18)

Source anchor: `d65eda4a8c8ba608417d7962b5370e9641cb41d8` on `design/photo-rust-stability`. The subsequent changes here are limited to the host APK checker and acceptance evidence. The separate Connect Kotlin branch is outside this baseline. Launcher (`launcher/app`), Connect (`launcher/connect`) and shared Java (`launcher/connect-common`) define the scope.

| Contract | Baseline |
|---|---|
| Launcher | `io.github.avers2604.mytv` 4.4 / 25, existing manifest entry points and XML UI |
| Connect | `io.github.avers2604.mytv.connect` 0.1-dev / 1, existing manifest, pairing and remote-control behavior |
| Settings and interchange | Launcher backup format 1 with optional Ambient fields (`AmbientBackup`), stable scene IDs (`LiveSceneOptions`) and existing Connect preference/identity stores and protobuf schema |
| Photo assets | Existing `mytv-photo` Full/Lite layout and SHA-256 sidecars. Expected PHOTO-19k ZIP SHA-256: `d8c4846a7a164ad459336432bdcf6793f460b03bb46767480ac611e079bddf84` |
| Build and dependencies | Java 17, Gradle 8.9, AGP 8.7.3, SDK 35, min/target 30/34, catalog `gradle/libs.versions.toml` and strict release compile/runtime lockfiles in both app modules |

### Evidence

- Local Windows release checks completed for both modules: AAR metadata, Android lint, 712 Launcher and 48 Connect JVM tests, zero failures or skips. The existing CI inventory tasks independently resolved locked compile and runtime graphs. Main Android CI [49902285757](https://github.com/avers2604/my-tv/actions/runs/49902285757) passed for the preceding code revision. Host tools: 13 tests passed and six fixture-dependent tests skipped because their separate historical archives were unavailable. The CI tooling suite also passed 53 tests.
- Real SDK testing exposed a difference in aapt2 badging output: Build Tools 35 supplies `minSdkVersion` while older output uses `sdkVersion`. The checker accepts either output label and rejects a report containing both. Running the corrected CLI against the installed and reference copies yielded `version_not_newer` as the sole upgrade blocker for the identical APKs. The change preserves the strictly newer version and same-package/same-signer gates.
- The exact PHOTO-19k archive was recovered from the original project conversation. Its SHA-256 matched the pinned value. Staging verified all 184 entries. An independent Pillow run decoded all 92 static WebP images (46 Full, 46 Lite).
- The authorized read-only T4 session verified Android 11/API 30, 2 GiB and 32-bit ARM. Both installed APKs matched the SHA-256 and signing certificate of CI acceptance pair #114 byte-for-byte; see the [T4 record](acceptance/T4-2026-12-14.md). This resolves the installed identity discrepancy. It does not rerun P0/P1. The #114 signer is a disposable CI test key, so its APKs are useful as reference files only for the current upgrade investigation.

### Remaining acceptance

The Windows build uses release variants for both APKs and the verified PHOTO-19k directory as the Launcher asset input. Both APKs are unsigned. Signing an installable acceptance candidate and proving an in-place upgrade remain open. Connect uses no PHOTO-19k assets. Keep the approved #114 pair for comparison. An in-place update must pass the APK gate with the installed signer and a higher version code for each package. Arrange a controlled test install before any activity switches, sleep/wake cycles or other interactive runs.

Run the existing [physical](PHYSICAL_ACCEPTANCE.md), [Ambient](AMBIENT_ACCEPTANCE.md) and [soak](PHOTO_21_SOAK.md) protocols on the resulting acceptance candidate. In addition, track 100 scene switches and 100 Full/Lite switches on a supported test setup, including hidden/resumed and recreated views, callbacks and worker counts, memory trend, and visible stale layers. Verify Connect disconnect/reconnect, camera teardown, input/HDMI and recovery on the eligible TVs. No runtime resource or GPU stability verdict follows from host lint and unit tests. Kotlin proceeds after Java device acceptance and fixes. Rust promotion requires measured on-device benefit and a separate parity check.
