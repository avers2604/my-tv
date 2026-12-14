package com.gathin.tvhome;

/** Bounded light animation; no allocation or dependency on Android rendering. */
final class AmbientLightMotion {
    private AmbientLightMotion(){}
    static float unit(float v){return Float.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
    private static float wave(float phase,int cycles,float offset){
        double t=Float.isFinite(phase)?phase%600.0:0;
        return (float)Math.sin(2*Math.PI*t*cycles/600+offset);
    }
    static float fire(float phase,int index){
        return unit(.62f+.21f*wave(phase,113+index*11,index*.8f)
            +.13f*wave(phase,227+index*7,index*1.7f));
    }
    static float caustic(float phase,float x,float depth){
        float a=.5f+.5f*wave(phase,23,unit(x)*29);
        float b=.5f+.5f*wave(phase,37,unit(x)*47+1.3f);
        return unit((.25f+.75f*a*b)*(1-.65f*unit(depth)));
    }
    static int fogAlpha(float phase,int layer,float fog,float night){
        float pulse=.82f+.18f*wave(phase,2+Math.floorMod(layer,3),layer*.9f);
        return Math.round(78*unit(fog)*(1-.45f*unit(night))*pulse);
    }
    static int photoShade(float cloud,float rain,float snow,float night){
        float overcast=Math.max(unit(cloud),Math.max(unit(rain),unit(snow)));
        return Math.round(48*overcast+120*unit(night)*(1-.3f*overcast));
    }
}
