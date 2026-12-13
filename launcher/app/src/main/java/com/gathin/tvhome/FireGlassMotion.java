package com.gathin.tvhome;

/** Continuous bounded flame motion and glass-drop envelopes. */
final class FireGlassMotion {
    private FireGlassMotion(){}
    static float wave(float phase,int cycles,float offset){
        return (float)Math.sin(2*Math.PI*phase*cycles/600.0+offset);
    }
    static float flameHeight(float phase,int index,float size,float offset){
        return clamp(.34f+.17f*size+.065f*wave(phase,73+index*3,offset)
            +.035f*wave(phase,127+index*2,offset*1.7f),.2f,.8f);
    }
    static float flameBend(float phase,int index,float offset){
        return .34f*wave(phase,61+index*2,offset)+.19f*wave(phase,103+index,offset*1.3f);
    }
    static float dropAlpha(float rain,float progress,float threshold){
        float density=clamp(rain*1.15f-threshold,0,.15f)/.15f;
        float life=clamp(Math.min(progress,1-progress)*8,0,1);
        return clamp(rain,0,1)*density*life;
    }
    private static float clamp(float v,float min,float max){return Float.isFinite(v)?Math.max(min,Math.min(max,v)):min;}
}
