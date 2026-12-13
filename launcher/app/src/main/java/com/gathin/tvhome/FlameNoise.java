package com.gathin.tvhome;

import com.gathin.tvhome.vendor.fastnoise.FastNoiseLite;

/** Fixed-size periodic noise table: no noise evaluation or allocation in the frame loop. */
final class FlameNoise {
    static final int SAMPLES=128;
    private final float[] values=new float[SAMPLES];

    FlameNoise(int seed){
        FastNoiseLite noise=new FastNoiseLite(seed);
        noise.SetNoiseType(FastNoiseLite.NoiseType.OpenSimplex2);
        noise.SetFrequency(.8f);
        for(int i=0;i<SAMPLES;i++){
            double angle=2.0*Math.PI*i/SAMPLES;
            float value=noise.GetNoise(1.5f*(float)Math.cos(angle),1.5f*(float)Math.sin(angle));
            values[i]=Float.isFinite(value)?Math.max(-1f,Math.min(1f,value)):0f;
        }
    }

    float sample(float phase,int flame){
        if(!Float.isFinite(phase)||flame<0||flame>=9)return 0f;
        double time=phase%ArtisticScenePolicy.PERIOD;
        double cycle=time*(61+flame*2)/ArtisticScenePolicy.PERIOD+flame*.137;
        double at=(cycle-Math.floor(cycle))*SAMPLES;
        int i=(int)at;
        float fraction=(float)(at-i);
        return values[i]+(values[(i+1)%SAMPLES]-values[i])*fraction;
    }
}
