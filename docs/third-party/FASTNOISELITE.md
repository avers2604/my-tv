# FastNoiseLite provenance
Source: https://github.com/Auburn/FastNoiseLite/blob/785f37a9ad76e283586a379675085f2063ae03f7/Java/FastNoiseLite.java
Revision: 785f37a9ad76e283586a379675085f2063ae03f7
License: MIT; original copyright and permission notice retained in source and packaged asset. Upstream LICENSE included in asset as well. Local modification: prepend package com.gathin.tvhome.vendor.fastnoise; no algorithm changes. Actual use: FlameNoise precomputes 128 cyclic samples in normal-profile fireplace. Not a complete third-party security review. No other external source imported.

LIB-12c: PeriodicNoise is the shared adapter used by FlameNoise, WaterAtmosphere and AquariumScene in normal profile; upstream vendored file unchanged.
