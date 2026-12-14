package com.gathin.tvhome;

/** Allocation-free local motion; phase is in seconds in a 600-second loop. */
final class DomesticMotion {
    private DomesticMotion(){}
    private static double angle(float phase,int cycles,float offset){
        return 2*Math.PI*(phase*cycles/600.0+offset);
    }
    private static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
    static float fishX(float phase,int index,float seed){
        return .5f+.37f*(float)Math.sin(angle(phase,2+index%4,seed));
    }
    static float fishFacing(float phase,int index,float seed){
        return clamp((float)Math.cos(angle(phase,2+index%4,seed))*3,-1,1);
    }
    static float runoff(float progress){
        float t=clamp(progress,0,1);
        return t-.68f*(float)Math.sin(4*Math.PI*t)/(float)(4*Math.PI);
    }
    static float frost(float snow){return Float.isFinite(snow)?clamp(snow,0,1):0;}
    static void heatMesh(float[] out,int columns,int rows,float phase,float strength){
        if(columns<2||columns>32||rows<2||rows>24||out==null
                ||out.length!=2*(columns+1)*(rows+1))throw new IllegalArgumentException("heat mesh size");
        float s=Float.isFinite(strength)?clamp(strength,0,1):0;
        phase=Float.isFinite(phase)?phase%600:0;
        for(int y=0;y<=rows;y++)for(int x=0;x<=columns;x++){
            float u=x/(float)columns,v=y/(float)rows;
            int k=2*(y*(columns+1)+x);
            float mask=(x==0||x==columns||y==0||y==rows)?0:
                Math.max(0,1-Math.abs(v-.48f)/.42f)*(float)Math.sin(Math.PI*u);
            float shimmer=.72f*(float)Math.sin(angle(phase,47,u*1.7f+v*2.9f))
                +.28f*(float)Math.sin(angle(phase,79,u*3.1f-v*4.2f));
            out[k]=u+.007f*s*mask*shimmer;
            out[k+1]=v;
        }
    }
}
