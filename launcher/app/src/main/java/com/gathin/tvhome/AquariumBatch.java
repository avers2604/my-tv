package com.gathin.tvhome;

/** Reusable aquarium outputs. Phase repeats every 600 seconds. */
final class AquariumBatch {
    private AquariumBatch(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static double phase(float t){return Float.isFinite(t)?((t%600.0)+600.0)%600.0:0;}
    private static float wave(double t,int cycles,float offset){return (float)Math.sin(2*Math.PI*t*cycles/600+offset);}
    private static void validate(float[] x,float[] y,int n,float[] out,int stride){
        if(n<0||n>64||x==null||y==null||out==null||x.length<n||y.length<n||
                out.length!=n*stride||out==x||out==y)throw new IllegalArgumentException("aquarium buffers");
    }
    // x, y, facing, tail beat, reflected light. Facing changes sign smoothly at each turn.
    static void fish(float[] x,float[] y,int n,float time,float[] out){
        validate(x,y,n,out,5);double p=phase(time);
        for(int i=0;i<n;i++){
            float sx=unit(x[i]),sy=unit(y[i]);
            double a=2*Math.PI*(p*(2+i%4)/600+sx);
            float facing=Math.max(-1,Math.min(1,2*(float)Math.cos(a)));
            int k=5*i;
            out[k]=.5f+.37f*(float)Math.sin(a);
            out[k+1]=.12f+sy*.60f+.035f*wave(p,9+i%4,sy*6);
            out[k+2]=facing*(1.5f-.5f*facing*facing);
            out[k+3]=.43f*wave(p,140+i%5*18,sx*6);
            float lightA=.5f+.5f*wave(p,23,unit(out[k])*29);
            float lightB=.5f+.5f*wave(p,37,unit(out[k])*47+1.3f);
            out[k+4]=unit((.25f+.75f*lightA*lightB)*(1-.65f*unit(out[k+1])));
        }
    }
    // x, y, radius, opacity. Independent ascent cycles and two sideways currents.
    static void bubbles(float[] x,float[] y,float[] size,int n,float time,float[] out){
        validate(x,y,n,out,4);
        if(size==null||size.length<n||out==size)throw new IllegalArgumentException("bubble sizes");
        double p=phase(time);
        for(int i=0;i<n;i++){
            float sx=unit(x[i]),sy=unit(y[i]);
            double q=p*(9+i%5)/600+sy;
            float t=(float)(q-Math.floor(q));
            float drift=(.004f+.016f*t)*wave(p,17+i%4,sx*6)+.006f*t*wave(p,31+i%3,sy*7);
            int k=i*4;
            out[k]=unit(sx+drift);out[k+1]=1-t;
            out[k+2]=.0025f*(.65f+.7f*unit((size[i]-.65f)/.7f))*(.7f+.55f*t);
            out[k+3]=unit(Math.min(t,1-t)*8);
        }
    }
    static float plantWidth(float height,float aspect){
        return Float.isFinite(height)&&height>0&&Float.isFinite(aspect)&&aspect>0?height*.5f/aspect:0;
    }
}
