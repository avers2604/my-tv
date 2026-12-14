package com.gathin.tvhome;

/** Fixed-anchor plant deformation and bounded, periodic particle/detail motion. */
final class NaturalMotion {
    private NaturalMotion(){}
    private static float unit(float v){return Float.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
    private static float wave(float phase,int cycles,float offset){
        double t=Float.isFinite(phase)?phase%600.0:0;
        return (float)Math.sin(2*Math.PI*t*cycles/600+offset);
    }
    static void plantMesh(float[] out,int columns,int rows,float phase,int index,float seed,float strength){
        if(columns<2||columns>12||rows<2||rows>16||out==null||out.length!=2*(columns+1)*(rows+1))
            throw new IllegalArgumentException("plant mesh size");
        float s=unit(strength),offset=unit(seed)*6.28f;
        for(int y=0;y<=rows;y++)for(int x=0;x<=columns;x++){
            float u=x/(float)columns-.5f,v=y/(float)rows-1,tip=-v;
            float bend=.12f*wave(phase,12+Math.floorMod(index,3),offset+tip*1.6f)
                +.06f*wave(phase,19+Math.floorMod(index,4),offset+u*3+tip*4);
            int k=2*(y*(columns+1)+x);
            out[k]=u+s*tip*tip*bend;out[k+1]=v;
        }
    }
    static float flameWidth(float phase,int index,float seed){
        return 1+.17f*wave(phase,91+Math.floorMod(index,7),unit(seed)*6)
            +.10f*wave(phase,149+Math.floorMod(index,5),unit(seed)*13);
    }
    static int flameOpacity(float phase,int index,float seed){
        return Math.round(190+30*wave(phase,113+Math.floorMod(index,9),unit(seed)*6)
            +18*wave(phase,197+Math.floorMod(index,7),unit(seed)*11));
    }
    // Smooth downward progression with faster bursts for larger drops; no upward reversal.
    static float runoff(float progress,int kind){
        float t=unit(progress);float amplitude=.35f+.17f*Math.floorMod(kind,3);
        return unit(t-amplitude*(float)Math.sin(4*Math.PI*t)/(float)(4*Math.PI));
    }
    static float snowRadius(int layer){return layer<=0?.0012f:layer==1?.0023f:.0038f;}
    static float snowSpeed(int layer){return layer<=0?.55f:layer==1?.90f:1.45f;}
    static int snowAlpha(int layer,float snow){return Math.round((layer<=0?108:layer==1?170:220)*unit(snow));}
}
