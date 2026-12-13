package com.gathin.tvhome;
final class AmbientLifecycle {
    private AmbientLifecycle(){}
    static boolean running(boolean active,boolean attached,boolean windowVisible,
                           boolean focused,boolean shown,boolean displayOn){
        return active&&attached&&windowVisible&&focused&&shown&&displayOn;
    }
    static boolean motion(boolean requestedAnimations,boolean requestedReducedMotion,boolean benchmark){
        return benchmark||HomeLiveWallpaper.animated(requestedAnimations,requestedReducedMotion);
    }
    static boolean applyKey(int down,int up,boolean cancelled){
        return down>=0&&down==up&&!cancelled;
    }
}
