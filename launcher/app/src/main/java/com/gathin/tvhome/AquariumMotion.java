package com.gathin.tvhome;

/** Bounded, periodic motion for the procedural aquarium. */
final class AquariumMotion {
    private AquariumMotion(){}
    static int fish(boolean weak){return IndoorScenePolicy.fish(weak);}
    static int caustics(boolean weak){return weak?8:28;}
    static float travel(float progress,boolean right){
        return right?progress*1.4f-.2f:1.2f-progress*1.4f;
    }
    static float tail(float phase,int index,float seed){
        return .43f*AtmospherePolicy.wave(phase,140+index%5*18,seed*6);
    }
    static float depth(float phase,int index,float seed){
        return .12f+seed*.60f+.035f*AtmospherePolicy.wave(phase,9+index%4,seed*6);
    }
}
