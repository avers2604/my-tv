package com.gathin.tvhome;

/** Two stationary, foliage-mask-bound shadow fields; no moving scene geometry. */
final class PhotoCloudShadow {
    private PhotoCloudShadow(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    static int pixel(int mask,float x,float y,int frame){
        if(!Float.isFinite(x)||!Float.isFinite(y)||x<0||x>1||y<0||y>1||frame<0||frame>1)return 0;
        float allowed=(mask>>>24)/255f*((mask>>>8)&255)/255f*(1-((mask>>>16)&255)/255f);
        if(allowed==0)return 0;
        double wave=.5+.5*Math.sin(7*x+3*y+frame*Math.PI);
        int a=Math.round(48*allowed*(float)wave);
        return a==0?0:(a<<24)|0x00232d37;
    }
    static int opacity(float cloud,float night){
        float c=unit(cloud),day=1-unit(night);
        return Math.round(255*4*c*(1-c)*day*day);
    }
    static float blend(float phase){
        double t=Float.isFinite(phase)?phase%150.0:0;
        return (float)(.5-.5*Math.cos(2*Math.PI*t/150));
    }
}
