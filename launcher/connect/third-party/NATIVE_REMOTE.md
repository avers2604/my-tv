# Native Remote v2 protocol schemas

Imported unmodified from tronikos/androidtvremote2 revision 387de891bd7d0cacf44ede7841470db153c53009:
- src/androidtvremote2/polo.proto
- src/androidtvremote2/remotemessage.proto

https://github.com/tronikos/androidtvremote2/tree/387de891bd7d0cacf44ede7841470db153c53009/src/androidtvremote2

Upstream Apache-2.0 license reproduced in androidtvremote2-LICENSE.txt.
Original Polo schema copyright 2009 Google Inc.; see original source comment and Apache-2.0 license.
Remote schema and part of Polo outer message derive from louis49/androidtv-remote (MIT, copyright 2021 louis49), license reproduced in louis49-LICENSE.txt. Remote keycode comments derive from Android Open Source Project keycodes.h; preserve source attribution. Schemas are not official current Google TV Remote API contracts. Generated Java Lite sources are generated at build time, not copied from app forks.

NativeRemoteFrame, NativePairingSecret and NativePairingExchange are new Java implementations based on documented wire behavior and the reference pairing.py/base.py. No upstream TLS implementation is imported.
