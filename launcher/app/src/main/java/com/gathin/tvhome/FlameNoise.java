package com.gathin.tvhome;

/** Flame-specific timing over the shared bounded periodic noise table. */
final class FlameNoise {
    private final PeriodicNoise noise;
    FlameNoise(int seed){noise=new PeriodicNoise(seed);}
    float sample(float phase,int flame){
        return flame<0||flame>=9?0f:noise.sample(phase,61+flame*2,flame*.137);
    }
}
