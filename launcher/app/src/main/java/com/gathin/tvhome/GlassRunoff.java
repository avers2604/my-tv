package com.gathin.tvhome;

/** Stateless visual coalescence of one stationary bead into a nearby moving drop. */
final class GlassRunoff {
    private GlassRunoff(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    static void prepare(float[] frame,float[] seeds,boolean merge,boolean[] claimed){
        if(frame==null||seeds==null||claimed==null||frame.length%8!=0||frame.length/8>80
                ||seeds.length<frame.length/8||claimed.length<frame.length/8||frame==seeds)
            throw new IllegalArgumentException("glass runoff buffers");
        int n=frame.length/8;
        for(int i=0;i<n;i++){
            int k=i*8;
            claimed[i]=false;
            frame[k]=GlassPaneOptics.fitX(frame[k],frame[k+2]*(merge?1.4f:1),seeds[i]<.5f);
        }
        if(!merge)return;
        for(int i=0;i<n;i++){
            int k=i*8;
            if(i%3==0||!(frame[k+4]>0)||!(frame[k+2]>0)||!(frame[k+3]>0))continue;
            int nearest=-1;float best=1;
            for(int j=0;j<n;j+=3){
                int b=j*8;
                if(claimed[j]||!(frame[b+4]>0)||!(frame[b+2]>0)||!(frame[b+3]>0)
                        ||(seeds[i]<.5f)!=(seeds[j]<.5f))continue;
                float dx=(frame[k]-frame[b])/(frame[k+2]+frame[b+2]);
                float dy=(frame[k+1]-frame[b+1])/(frame[k+3]+frame[b+3]);
                float d=dx*dx+dy*dy;
                if(d<best){best=d;nearest=j;}
            }
            if(nearest<0)continue;
            int b=nearest*8;claimed[nearest]=true;
            float t=unit(1-best),blend=t*t*(3-2*t)*unit(frame[k+4]);
            float ratio=frame[b+2]/frame[k+2];
            float growth=(float)Math.sqrt(1+Math.min(.96f,ratio*ratio*blend*unit(frame[b+4])));
            frame[k+2]*=growth;frame[k+3]*=growth;
            frame[b+4]*=1-.85f*blend;
            frame[k+5]=Math.min(frame[k+5],frame[k+1]-frame[k+3]);
        }
    }
}
