package com.gathin.tvhome;

/** Eight reusable fields per drop; normalized screen coordinates, no Android dependency. */
final class GlassDropBatch {
    private GlassDropBatch(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float wave(double t,int cycles,float offset){return (float)Math.sin(2*Math.PI*t*cycles/600+offset);}
    static void fill(float[] x,float[] y,float[] sizes,int n,float time,float rain,float aspect,float[] out){
        if(n<0||n>80||x==null||y==null||sizes==null||out==null||x.length<n||y.length<n||sizes.length<n
                ||out.length!=8*n||out==x||out==y||out==sizes)throw new IllegalArgumentException("glass buffers");
        double p=Float.isFinite(time)?((time%600.0)+600.0)%600.0:0;
        rain=unit(rain);
        aspect=Float.isFinite(aspect)?Math.max(.5f,Math.min(3,aspect)):1;
        for(int i=0;i<n;i++){
            float sx=unit(x[i]),sy=unit(y[i]),s=.6f+unit(sizes[i]-.6f);
            boolean bead=i%3==0;
            double q=p*(23+i%9)/600+sy;
            float t=(float)(q-Math.floor(q));
            float travel=unit(t-(.35f+.17f*(i%3))*(float)Math.sin(4*Math.PI*t)/(float)(4*Math.PI));
            float density=unit((rain*1.15f-i/(float)n)/.15f);
            float life=unit(Math.min(t,1-t)*8);
            float alpha=rain*density*life*life*(3-2*life);
            float xx=.035f+sx*.93f;
            if(!bead)xx=Math.max(.035f,Math.min(.965f,xx+.002f*wave(p,13,sx*6)));
            float yy=.03f+(bead?sy:travel)*.94f;
            float r=.002f*s*(bead?.75f:1.35f)*(.82f+.18f*unit(t*5));
            float ry=r*aspect*(bead?1:1.15f+t*.65f);
            int k=8*i;
            out[k]=xx;out[k+1]=yy;out[k+2]=r;out[k+3]=ry;out[k+4]=alpha;
            out[k+5]=Math.max(.025f,yy-ry-.07f*s*travel);
            out[k+6]=.002f*wave(p,7+i%4,sx*6)+.002f*wave(p,11+i%3,sy*8);
            out[k+7]=Math.min(.025f,ry*.65f);
        }
    }
}
