package com.gathin.tvhome;

/** Pure normalized atmosphere inputs and bounded detail budgets. */
final class AtmospherePolicy {
    private AtmospherePolicy(){}
    static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    static float sunlight(float cloud,float fog,float night){
        return (1-unit(cloud))*(1-unit(fog))*(1-unit(night));
    }
    static float roughness(float wind,float rain){
        return unit(.12f+.64f*unit(Math.abs(wind))+.48f*unit(rain));
    }
    static float wave(float phase,int cycles,float offset){
        return (float)Math.sin(2*Math.PI*phase*cycles/ArtisticScenePolicy.PERIOD+offset);
    }
    static int ripples(boolean weak){return weak?12:36;}
    static int cloudPuffs(boolean weak){return weak?1:3;}
    static int reflectionAlpha(float roughness,float fog){
        return Math.round(110+80*unit(roughness)+40*unit(fog));
    }
}
