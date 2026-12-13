# My TV Cameras — local integration

## Libraries reviewed
- Media3 RTSP (Apache-2.0): official documentation https://developer.android.com/media/media3/exoplayer/rtsp currently references 1.11.1. H264 SDP SPS/PPS, RTP/TCP or UDP unicast, basic/digest authentication. Verify artifact minCompileSdk and AGP with current compileSdk34/minSdk26; do not silently bump toolchain. Evaluate redirects, SDP control URI destination checks, redacted logs and actual codecs before using credentials. No dependency added yet.
- sproctor/ONVIF-Camera-Kotlin: https://github.com/sproctor/ONVIF-Camera-Kotlin — discovery, profiles and stream URI; candidate, license/dependency and XML/network limits to review.
- Hyeon-moGu/onvif-java: https://github.com/Hyeon-moGu/onvif-java — Apache-2.0 metadata, 1.4.0, PTZ/imaging/events; Android compatibility not proven.
- voidnullvalue/Icsee-android: https://github.com/voidnullvalue/Icsee-android at 8d29e55a16b78b4e28d903c3ce004bd661cb3ce0, MIT. README reports local DVRIP/RTSP and verified PTZ/presets on contributor hardware; not evidence of compatibility with owner cameras. No source imported. Useful candidate for vendor-specific light/tracking after reading actual capabilities and documented configuration. No password changes, reboot, recording downloads or arbitrary configuration editor planned.
- Onvier remains existing working external alternative.

## First increment
Quick Control -> My TV Cameras. Max 8 manually entered local numeric RFC1918 IPv4 RTSP endpoints, path required, no userinfo or fragments. Credentials separate and encrypted along with full endpoint/name via AndroidKeyStore AES-256-GCM, per-record AAD, randomized IV, no plaintext fallback. Dedicated private preferences outside portable settings export, app allowBackup=false. Records can be deleted if key lost. UI secure flag, no state saving of inputs, request no IME personalized learning; no guarantees about third-party keyboards or live process memory. Prefer read-only camera account. TCP test checks active direct subnet, refuses VPN, uses network-bound socket, 2s timeout; no scan, no password sent, no claim of RTSP/video/auth success. No background streaming. Tests for endpoint validation. Actual Keystore and UI device tests pending.
## Next
1. Verify dependency compatibility and safe RTSP transport, single muted substream preview, explicit stop/onStop release, no background streaming.
2. ONVIF WS-Discovery user-started, bounded, validate returned endpoints against local network and approved camera; read device profiles/stream URI, SOAP XML hardening and WS-Security.
3. PTZ with explicit stop; events and light/tracking only if supported and verified, prefer standard controls then narrow DVRIP adapter. No generic config writes.
4. In-app camera inset, native TV PiP only where verified, no HDMI capture/overlay hacks. Lite one low-resolution stream. Actual owner firmware and camera compatibility pending.
