# TCL Smart TV Pro — BeyondTV4 / AR04
Added 2026-12-13 from owner-supplied photographs of device information (fourth physical test target). No remote access to the television and no My TV APK testing performed.

| Field | Observed |
|---|---|
| Brand / manufacturer | TCL / TCL |
| Reported model | Smart TV Pro (not a confirmed retail model number) |
| Device | BeyondTV4 |
| Hardware identifier | rtd288o |
| Android release | 11 (API 30) |
| Build ID | RP1A.200622.001 |
| Build variant / revision | user / AR04 / release-keys |
| Device characteristics | nosdcard,tv |
| HDR report | DolbyVision, HDR10, HLG, HDR10+Max |
| Root report | No |

The photographed product string resembles GO3_4K_GB (letter O vs digit 0 not independently verified). Do not use it as an exact compatibility predicate. Local IP and screenshots deliberately not committed to public repository. Display luminance values in the diagnostic app are not independent panel measurements. Hardware identifier does not uniquely establish retail model, exact SoC, GPU, RAM, ABI, firmware UI type, refresh rate, HDMI/eARC capabilities or physical output resolution. Do not copy specs of other BeyondTV4 variants.

## My TV acceptance
- Compatible with minSdk 30 in OS version only. Home role/default launcher, boot behavior, D-pad repeat/focus, Settings/Inputs/Back/Home and package visibility: NOT RUN.
- Verify ActivityManager.totalMem/isLowRamDevice, supported ABIs, GL ES advertised version and actual renderer/driver, hardware acceleration, view size vs physical display mode, audio routes and HDMI port behavior. Normal/Lite follows measured capabilities and current policy; no hardcoded TCL downgrade.
- Android 11 has no RuntimeShader (API 33). Existing Canvas fallback required. Proposed GLES prototype must verify driver/surface lifecycle and measured performance, not infer capability from hardware string. No root/firmware changes.
- Static wallpaper native/Glide paths; first frame, decode timing, image rotation, low-memory/background recovery; photo folder picker availability. All NOT RUN.
- All procedural scenes, focus navigation, HDMI/CEC/ARC where attached equipment supports it, sleep/wake, Connect pairing and VPN integration: NOT RUN.
- Rust prototype ABI selection based on actual OS-supported ABIs, not presumed 64-bit SoC. Compare Java/native on same device, no production native dependency until measured.
- Include this device in pre-Kotlin Java baseline and post-Kotlin repeat acceptance.

References for platform limitations: https://developer.android.com/reference/android/graphics/RuntimeShader ; https://developer.android.com/ndk/guides/abis . No external model identification asserted.
