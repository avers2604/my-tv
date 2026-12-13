package com.gathin.tvhome;
/** Fixed bounded geometry budgets; phase is elapsed animation time, not wall time. */
final class ArtisticScenePolicy {
    static final float PERIOD=600f;
    private ArtisticScenePolicy(){}
    static int ribbons(boolean weak){return weak?3:7;}
    static int samples(boolean weak){return weak?18:42;}
    static int stars(boolean weak){return weak?48:144;}
    static float advance(float phase,float dt){
        if(!Float.isFinite(dt)||dt<0)return phase;
        return (phase+dt)%PERIOD;
    }
}
