package com.gathin.tvhome;

/** Bounded weather update; no per-frame allocations, separate mutable position arrays. */
final class WeatherParticleMotion {
    private WeatherParticleMotion(){}
    private static float wrap(float x){
        if(!Float.isFinite(x))return 0;
        float wrapped=x-(float)Math.floor(x);
        return wrapped>=1?0:wrapped;
    }
    static void advance(float[] seed,float[] speed,float[] rx,float[] ry,float[] sx,float[] sy,
                        float dt,float phase,float wind,boolean rain,boolean snow){
        int n=seed.length;
        if(n>256||speed.length!=n||rx.length!=n||ry.length!=n||sx.length!=n||sy.length!=n)
            throw new IllegalArgumentException("weather particle buffers");
        if(!Float.isFinite(dt)||dt<=0||(!rain&&!snow))return;
        dt=Math.min(.25f,dt);
        if(!Float.isFinite(phase))phase=0;
        if(!Float.isFinite(wind))wind=0;
        wind=Math.max(-1,Math.min(1,wind));
        for(int i=0;i<n;i++){
            float velocity=speed[i];
            if(!Float.isFinite(velocity))velocity=1;
            velocity=Math.max(.5f,Math.min(1.5f,velocity));
            if(rain){
                rx[i]=wrap(rx[i]+dt*wind*.18f*velocity);
                ry[i]=wrap(ry[i]+dt*.55f*velocity);
            }
            if(snow){
                float depth=NaturalMotion.snowSpeed(i%3);
                float origin=AtmospherePolicy.unit(seed[i]);
                float drift=.012f*AtmospherePolicy.wave(phase,6+i%5,origin*6)
                    +.005f*AtmospherePolicy.wave(phase,11+i%3,origin*11);
                sx[i]=wrap(sx[i]+dt*(drift+wind*.055f*depth)*velocity);
                sy[i]=wrap(sy[i]+dt*.045f*depth*velocity);
            }
        }
    }
}
