package com.gathin.tvhome;
final class IndoorScenePolicy {
    private IndoorScenePolicy(){}
    static int fish(boolean weak){return weak?5:12;}
    static int flames(boolean weak){return weak?4:9;}
    static int drops(boolean weak){return weak?24:80;}
    static int visibleDrops(int max,float rain){
        return Float.isFinite(rain)?Math.round(max*Math.max(0,Math.min(1,rain))):0;
    }
    static float progress(float phase,int cycles,float offset){
        float x=phase*cycles/ArtisticScenePolicy.PERIOD+offset;
        return x-(float)Math.floor(x);
    }
}
