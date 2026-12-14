package com.gathin.tvhome;

/** Fixed-size reusable spark outputs: x, y, opacity, radius. No Android dependency. */
final class FireParticleMotion {
    private FireParticleMotion(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static double phase(float t){return Float.isFinite(t)?((t%600.0)+600.0)%600.0:0;}
    private static float wave(double t,int cycles,float offset){return (float)Math.sin(2*Math.PI*t*cycles/600+offset);}
    static void sparks(float[] x,float[] y,float[] size,int n,float time,float[] out){
        if(n<0||n>32||x==null||y==null||size==null||out==null||x.length<n||y.length<n||size.length<n
                ||out.length!=4*n||out==x||out==y||out==size)throw new IllegalArgumentException("spark buffers");
        double p=phase(time);
        for(int i=0;i<n;i++){
            float sx=unit(x[i]),sy=unit(y[i]),s=unit(size[i]/1.6f);
            double q=p*(67+i%5)/600+sy;
            float t=(float)(q-Math.floor(q));
            float rise=t+.22f*t*(1-t);
            float a=unit(t*18);a=a*a*(3-2*a)*(1-t)*(1-t);
            float drift=(.008f+.045f*t)*wave(p,29+i%7,sx*6)+.012f*t*wave(p,43+i%3,sy*9);
            int k=4*i;
            out[k]=Math.max(.02f,Math.min(.98f,.12f+sx*.76f+drift));
            out[k+1]=.88f-rise*(.42f+.23f*s);
            out[k+2]=a;
            out[k+3]=(.0015f+.002f*s)*(1-.3f*t);
        }
    }
    static float ember(float time,int index,float seed){
        double p=phase(time);float s=unit(seed);
        return unit(.52f+.30f*wave(p,29+Math.floorMod(index,7),s*9)
            +.17f*wave(p,53+Math.floorMod(index,5),s*17));
    }
}
