package com.gathin.tvhome;

/** Warm foliage illumination on a registered nature mask, not physical relighting. */
final class PhotoSunlight {
    private PhotoSunlight(){}
    private static float unit(float x){return Math.max(0,Math.min(1,x));}
    static int pixel(int mask,float x,float y){
        if(!Float.isFinite(x)||!Float.isFinite(y)||x<0||x>1||y<0||y>1)return 0;
        float allowed=(mask>>>24)/255f*((mask>>>8)&255)/255f*(1-((mask>>>16)&255)/255f);
        if(allowed==0)return 0;
        // Broad soft patches, fixed in master coordinates.
        float field=(float)(.65+.35*Math.cos(8*x-5*y));
        int a=Math.round(40*allowed*field);
        return a==0?0:(a<<24)|0x00ffe3a2;
    }
    static int opacity(float cloud,float rain,float snow,float fog,float night,float phase){
        if(!Float.isFinite(cloud)||!Float.isFinite(rain)||!Float.isFinite(snow)
                ||!Float.isFinite(fog)||!Float.isFinite(night))return 0;
        float clear=1-Math.max(unit(cloud),Math.max(unit(rain),Math.max(unit(snow),unit(fog))));
        float day=1-unit(night);
        double t=Float.isFinite(phase)?phase%600.0:0;
        double pulse=.85+.15*Math.cos(2*Math.PI*t/30);
        return (int)Math.round(255*clear*clear*day*day*pulse);
    }
}
