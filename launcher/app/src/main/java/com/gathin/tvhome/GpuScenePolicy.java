package com.gathin.tvhome;

/** Enhanced shader is limited to supported, hardware-accelerated, non-low-RAM views. */
final class GpuScenePolicy {
    private GpuScenePolicy(){}
    static boolean eligible(int sdk,boolean weak,boolean hardware){return sdk>=33&&!weak&&hardware;}
}
