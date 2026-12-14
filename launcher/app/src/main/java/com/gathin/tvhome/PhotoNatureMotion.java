package com.gathin.tvhome;

/** Periodic low-resolution cloud fields and bounded foreground particle motion. */
final class PhotoNatureMotion {
    static final int SKY_FRAMES=8;
    private PhotoNatureMotion(){}
    static float unit(float v){return Float.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
    private static double phase(float t){return Float.isFinite(t)?((t%600.0)+600.0)%600.0:0;}
    static float framePosition(float t){return (float)((phase(t)%150.0)*SKY_FRAMES/150.0);}
    // Each cloud loop is 150 seconds; four loops fit the existing 600-second scene phase.
    static void fillSkyFrame(int[] mask,int[] out,int w,int h,int frame){
        if(w<=0||h<=0||w>320||h>180||mask==null||out==null||mask==out
                ||mask.length!=w*h||out.length!=w*h)throw new IllegalArgumentException("cloud frame buffers");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int k=y*w+x;
            out[k]=skyPixel(mask[k],(x+.5f)/w,(y+.5f)/h,frame);
        }
    }
    static int skyPixel(int mask,float x,float y,int frame){
        int weight=((mask>>>16)&255)*(mask>>>24)/255;
        if(weight==0)return 0;
        double p=2*Math.PI*Math.floorMod(frame,SKY_FRAMES)/SKY_FRAMES;
        double f=.48*Math.sin(13*x+5*y+p)+.28*Math.sin(25*x-9*y-p)+.24*Math.cos(8*x+17*y+2*p);
        int a=Math.round(weight*unit((float)(.42+.70*f))*.85f);
        return (a<<24)|0x00dae2ea;
    }
    static int cloudAlpha(float cloud,float night){return Math.round(150*unit(cloud)*(1-.65f*unit(night)));}
    static float leafProgress(float t,int index,float seed){
        double q=phase(t)*(15+Math.floorMod(index,7))/600+unit(seed);
        return (float)(q-Math.floor(q));
    }
    static float leafFade(float progress){float t=unit(progress);return unit(Math.min(t,1-t)*8);}
    static float leafDrift(float t,int index,float wind){
        float p=unit(t);float w=Float.isFinite(wind)?Math.max(-1,Math.min(1,wind)):0;
        return .055f*p*w+.018f*(float)Math.sin(6*Math.PI*p+index*.6)*p;
    }
    static float foamPulse(float t,int index){
        double p=phase(t)*2*Math.PI/600;
        return unit((float)(.5+.32*Math.sin((19+Math.floorMod(index,5))*p+index)+.16*Math.sin(31*p+index*.7)));
    }
}
