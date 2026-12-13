package com.gathin.tvhome;

/** Enhanced shader is limited to supported, hardware-accelerated, non-low-RAM views. */
final class GpuScenePolicy {
    static final String KEY="live_scene_agsl";
    private GpuScenePolicy(){}
    static boolean enabled(int sdk,boolean weak,boolean hardware,boolean allowed){return allowed&&eligible(sdk,weak,hardware);}
    static boolean eligible(int sdk,boolean weak,boolean hardware){return sdk>=33&&!weak&&hardware;}
}
