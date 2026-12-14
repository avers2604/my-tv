package com.gathin.tvhome;

/** Per-view emergency latch; a recoverable rendering error must not trigger a retry every frame. */
final class AmbientSafety {
    static final String KEY="live_scene_safe_mode";
    private boolean manual,failed;
    void manual(boolean enabled){manual=enabled;}
    boolean staticOnly(){return manual||failed;}
    boolean fail(){
        if(failed)return false;
        failed=true;return true;
    }
}
