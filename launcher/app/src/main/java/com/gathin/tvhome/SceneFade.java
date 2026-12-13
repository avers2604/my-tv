package com.gathin.tvhome;

/** Fade through black, using one scene at a time; latest requested scene wins.
 * Advance only with visible elapsed time, not absolute wall time.
 */
final class SceneFade {
    private static final float HALF_SECONDS=.8f;
    private LiveSceneOptions.Scene current,requested;
    private float opacity;
    LiveSceneOptions.Scene current(){return current;}
    float opacity(){return opacity;}
    void request(LiveSceneOptions.Scene next,boolean animate){
        requested=next;
        if(current==null||!animate){current=next;opacity=0;}
    }
    void advance(float seconds){
        if(current==null||!Float.isFinite(seconds)||seconds<=0)return;
        float delta=seconds/HALF_SECONDS;
        if(current!=requested){
            opacity=Math.min(1,opacity+delta);
            if(opacity>=1){current=requested;}
        }else opacity=Math.max(0,opacity-delta);
    }
    static int combinedAlpha(int shade,float fade){
        int base=Math.max(0,Math.min(255,shade));
        return base+Math.round((255-base)*Math.max(0,Math.min(1,fade)));
    }
}
