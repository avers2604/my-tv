package com.gathin.tvhome;

/** Stable far-to-near order and a bounded 2D turning approximation for photo fish. */
final class AquariumDepth {
    private AquariumDepth(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    static void order(float[] depths,int count,int[] out){
        if(count<0||count>64||depths==null||depths.length<count||out==null||out.length!=count)
            throw new IllegalArgumentException("fish depth buffers");
        for(int i=0;i<count;i++){
            float z=unit(depths[i]);int j=i;
            while(j>0&&unit(depths[out[j-1]])>z){out[j]=out[j-1];j--;}
            out[j]=i;
        }
    }
    static float scale(float depth){return .82f+.26f*unit(depth);}
    static float turnWidth(float facing){
        float sign=Float.isFinite(facing)&&facing<0?-1:1;
        return sign*Math.max(.12f,unit(Math.abs(facing)));
    }
    static int turnAlpha(float facing){
        float t=unit(Math.abs(facing));t=t*t*(3-2*t);
        return 170+Math.round(85*t);
    }
}
