package com.gathin.tvhome;

/** Fixed two-pane geometry and bounded lens sampling. No Android or frame allocations. */
final class GlassPaneOptics {
    static final float LEFT=.015f, RIGHT=.985f, TOP=.025f, BOTTOM=.975f;
    static final float MULLION_LEFT=.494f,MULLION_RIGHT=.506f;
    private GlassPaneOptics(){}
    private static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    static float fitX(float x,float radius){
        x=Float.isFinite(x)?clamp(x,0,1):.25f;
        return fitX(x,radius,x<.5f);
    }
    static float fitX(float x,float radius,boolean left){
        x=Float.isFinite(x)?clamp(x,left?0:.5f,left?.5f:1):(left?.25f:.75f);
        float margin=.005f+(Float.isFinite(radius)?clamp(radius,0,.03f):0);
        float lo=(left?LEFT:MULLION_RIGHT)+margin,hi=(left?MULLION_LEFT:RIGHT)-margin;
        return lo+(hi-lo)*(left?x*2:(x-.5f)*2);
    }
    static boolean source(int w,int h,float x,float y,float rx,float ry,float offset,boolean bead,int[] out){
        if(w<1||w>4096||h<1||h>4096||out==null||out.length!=4
                ||!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(rx)||!Float.isFinite(ry)||!Float.isFinite(offset)
                ||x<LEFT||x>RIGHT||(x>MULLION_LEFT&&x<MULLION_RIGHT)||y<0||y>1||rx<=0||rx>.03f||ry<=0||ry>.09f)return false;
        boolean left=x<=MULLION_LEFT;
        int l=(int)Math.ceil((left?LEFT:MULLION_RIGHT)*w),r=(int)Math.floor((left?MULLION_LEFT:RIGHT)*w);
        int t=(int)Math.ceil(TOP*h),b=(int)Math.floor(BOTTOM*h);
        int sw=Math.min(r-l,2*Math.max(2,Math.round(rx*w*(bead?2.2f:3f))));
        int sh=Math.min(b-t,2*Math.max(2,Math.round(ry*h*3)));
        if(sw<2||sh<2)return false;
        int cx=Math.round(x*w),cy=Math.round((y+clamp(offset,-.025f,.025f))*h);
        int sx=Math.max(l,Math.min(r-sw,cx-sw/2)),sy=Math.max(t,Math.min(b-sh,cy-sh/2));
        out[0]=sx;out[1]=sy;out[2]=sx+sw;out[3]=sy+sh;
        return true;
    }
}
