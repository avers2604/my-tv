# My TV Audio & Vision — hardware first
13.12.2026. Research and first integration, not a confirmed hardware picture/audio processing engine.
## Target devices
Second TV photo: V8-T221T01-LF1V108, TCL-AP-MT9221-01, kernel 4.19.116+ armv7l. CleanYourTV reports same firmware on TCL 32S6200 / C06 / Android TV 11. Exact model and RAM must be read locally. First TCL exact model/firmware unconfirmed; never assume the same vendor API.
## Evidence
- TCL support https://support.tcl.com/androidtv-setup-configuration/adjusting-tv-settings-on-a-tcl-android-tv-642 documents per-input picture settings, presets, luminance, contrast, black level, clarity and noise reduction, sound presets, wall/desktop placement, auto volume, PCM digital delay, audio-only, game mode. Availability varies with source/model.
- https://developer.android.com/reference/android/provider/Settings documents DISPLAY_SETTINGS and SOUND_SETTINGS. https://developer.android.com/training/package-visibility/declaring describes visibility declarations. Resolving a handler is not proof of correct panel or hardware access.
- CleanYourTV upstream notes TCL picture panels that expect the original DISPLAY_SETTINGS action: https://git.hrva.cc/karlohrvacic/cleanyourtv/commit/71c4ac6f8b4b1d9730b7c3a355b082e978584de3
- https://developer.android.com/reference/android/media/audiofx/DynamicsProcessing applies to a particular audio session, API 28+, not arbitrary HDMI audio.
- https://developer.android.com/reference/androidx/media3/effect/RgbMatrix affects accessible video frames, not external HDMI.
## First code
Quick Control uses soundIntent/displayIntent, tries the system TCL settings package handler without stripping the action, with permission/export checks; otherwise existing system fallback. Optional native TCL settings row only for an accessible allowlisted component. No new permissions or background work. Opening a menu is not applying a preset. Verify back navigation while HDMI is playing.
## On-device evidence (owner opt-in, USB or temporarily paired ADB; no network ADB required for normal use)
Read-only:
```sh
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.display.id
adb shell cat /proc/meminfo | head -n 3
adb shell cmd package resolve-activity --brief -a android.settings.DISPLAY_SETTINGS
adb shell cmd package resolve-activity --brief -a android.settings.SOUND_SETTINGS
adb shell cmd package resolve-activity --brief -a android.settings.DISPLAY_SETTINGS -p com.tcl.settings
adb shell cmd package resolve-activity --brief -a android.settings.SOUND_SETTINGS -p com.tcl.settings
```
For each TV, separately: HDMI (receiver on), launcher and Android app. Open native picture and sound screens via remote, then via My TV; verify actual screen, whether current input is retained, whether Back restores playback. Inspect available presets and settings manually. Do not collect serials, MAC addresses, accounts or logs with identifiers. Disable debugging afterwards if not needed.
## Capability policy
Unknown / native panel only / verified read / verified write, per model, firmware, source and setting. Only expose hardware toggles when lawful, documented or clearly supported and confirmed with readback. Never write arbitrary Settings.System/Secure/Global keys, access factory menus, force privileged permissions or alter calibration registers. No polling, simulated key macros, or claim of global DSP.
## Recommended first profiles (manual native menu)
TV: standard/movie as preferred, moderate sharpness, test low noise reduction on compressed video, auto volume if available, correct wall mount sound setting. Cinema: movie mode, natural color and warm white if preferred, avoid aggressive sharpening/motion smoothing. Night: reduce panel luminance, auto volume/night audio if present. Sport: test motion processing if available. Games: native game mode if available, avoid extra processing. Per-input save and native reset. Avoid arbitrary universal numerical calibration settings. Native preset selection is not automatic until supported.
## Next
AV-02: SDR test patterns (grayscale, near-black/near-white, overscan, color bars, motion, L/R at modest volume), no photo-based automatic calibration; HDMI tests need pattern played by HDMI device. Optional recommendations saved separately from actual hardware state. Own player effects only, attach to own audio session, release on stop. API-gate DynamicsProcessing, check effects availability, reduce gain before boosting and avoid clipping; Media3 filters only on supported devices. Lite uses native processing, no continuous render/DSP. Existing backgrounds and settings retained. Profile integration with Remote/Connect only for confirmed capabilities.

## AV-02 implementation (first increment)
Quick Control → Screen and sound tests. Twelve manual tests: SDR grayscale, near-black/near-white, basic RGB color bars, outer frame plus 5%/10% boundary guides, red/green/blue/black/white uniformity, left/right audio. D-pad left/right changes test, OK hides visual guidance or plays/stops a 0.6-second 440 Hz tone at 8% full scale with fade in/out. No system volume changes, no automatic tone, no persistent sound effects, no network/permissions or background rendering. Audio focus transient; stop/release on focus loss, leaving screen or switching test. On-device signal path can remix channels; not proof of actual speaker balance. UI uses Android app SDR values, not instrument calibration, HDR or HDMI levels. Native settings remain separate; for HDMI calibrate via HDMI source test material. Motion pattern, saved recommendation profiles and confirmed hardware control remain follow-up work. Unit tests cover navigation, range and stereo PCM. Actual device and CI verification required.

## AV profiles — first increment
Quick Control → Audio and picture profiles. Seven explicit viewing scenarios (TV/Tricolor, cinema/online video including VK Video/RUTUBE, sports, night, music, games, Eco). Optional night recommendation 21:00–07:00 local time, off by default; music/games/Eco/night retained. Recomputed only when opening the profile menu. Selection stored locally per TV, not hardware state. Recommendations explain native options and open native sound/picture menus on explicit action; no automatic HDMI/app detection, no hardware writes, no external app content access, no background service. Future: per-source bindings only after reliable source identification and tested firmware capabilities. Current CI failure at previous commit was HTTP 429 dependency resolution, not evidence of code compilation success/failure.

## AV-03: capability report
Quick Control → Audio and display capabilities. One-shot read-only Android probe, off the UI thread, no periodic work. Reports model/build/API/ABI, RAM/low-RAM and effective Lite setting, Android display mode and advertised modes/HDR types, audio output types/channel counts/sample rates (not active route), advertised effect types and bounded descriptor names. No network, addresses, serials, microphone, global audio session 0 or effect instantiation. Unknown or absent entries are not proof of hardware absence. AudioEffect.queryEffects() is enumeration only; HDMI/native firmware controls remain unverified. Empty sample-rate/channel arrays do not mean unsupported; report dash. Photo of this report from each TV will inform a future own-player DSP test. References: https://developer.android.com/reference/android/media/audiofx/AudioEffect ; https://developer.android.com/reference/android/media/AudioDeviceInfo ; https://developer.android.com/reference/android/view/Display . Tests cover pure formatting. Actual firmware test required.
