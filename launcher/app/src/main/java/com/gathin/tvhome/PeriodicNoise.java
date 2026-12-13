package com.gathin.tvhome;

import com.gathin.tvhome.vendor.fastnoise.FastNoiseLite;

/** Small reusable, seamless lookup table. Noise algorithm runs at construction, not per draw. */
final class PeriodicNoise {
    static final int SAMPLES=128;
    private final float[] values=new float[SAMPLES];

    PeriodicNoise(int seed){
        FastNoiseLite noise=new FastNoiseLite(seed);
        noise.SetNoiseType(FastNoiseLite.NoiseType.OpenSimplex2);
        noise.SetFrequency(.8f);
        for(int i=0;i<SAMPLES;i++){
            double angle=2.0*Math.PI*i/SAMPLES;
            float value=noise.GetNoise(1.5f*(float)Math.cos(angle),1.5f*(float)Math.sin(angle));
            values[i]=Float.isFinite(value)?Math.max(-1f,Math.min(1f,value)):0f;
        }
    }

    float sample(float phase,int cycles,double offset){
        if(!Float.isFinite(phase)||cycles<1||cycles>128||!Double.isFinite(offset))return 0f;
        double time=phase%ArtisticScenePolicy.PERIOD;
        double cycle=time*cycles/ArtisticScenePolicy.PERIOD+offset%1.0;
        double at=(cycle-Math.floor(cycle))*SAMPLES;
        int i=Math.min(SAMPLES-1,(int)at);
        float fraction=(float)(at-i);
        return values[i]+(values[(i+1)%SAMPLES]-values[i])*fraction;
    }
}
