package com.gathin.tvhome;

/** Deterministic edge-grown crystal segments, in normalized pane coordinates. */
final class GlassFrost {
    static final int SEGMENTS=13;
    private GlassFrost(){}
    private static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    private static float unit(float x){return Float.isFinite(x)?clamp(x,0,1):0;}
    private static float smooth(float x){x=unit(x);return x*x*(3-2*x);}
    private static void segment(float[] out,int n,float x,float y,float ex,float ey,float l,float r){
        int k=4*n;
        out[k]=clamp(x,l,r);out[k+1]=clamp(y,GlassPaneOptics.TOP,GlassPaneOptics.BOTTOM);
        out[k+2]=clamp(ex,l,r);out[k+3]=clamp(ey,GlassPaneOptics.TOP,GlassPaneOptics.BOTTOM);
    }
    static int fill(float[] out,int index,float seedX,float seedY,float frost,float aspect,boolean weak){
        if(out==null||out.length!=SEGMENTS*4)throw new IllegalArgumentException("frost buffer");
        float sx=unit(seedX),sy=unit(seedY);
        float start=.18f*sx;
        float grow=smooth((unit(frost)-start)/(1-start));
        if(grow<=0)return 0;
        aspect=Float.isFinite(aspect)?clamp(aspect,.5f,3):1;
        int zone=Math.floorMod(index,6),edge=zone%3;
        float l=zone<3?GlassPaneOptics.LEFT:GlassPaneOptics.MULLION_RIGHT;
        float r=zone<3?GlassPaneOptics.MULLION_LEFT:GlassPaneOptics.RIGHT;
        float x,y,dx,dy;
        if(edge==2){
            x=l+.025f+sx*(r-l-.05f);y=GlassPaneOptics.BOTTOM-.004f;
            dx=(sy-.5f)*.5f;dy=-1;
        }else{
            x=edge==0?l+.004f:r-.004f;y=.10f+.79f*sy;
            dx=edge==0?1:-1;dy=(sx-.5f)*.5f;
        }
        float length=.023f+.047f*sx;
        segment(out,0,x,y,x+dx*length*grow,y+dy*length*grow*aspect,l,r);
        int n=1;
        for(int j=1;j<=3;j++){
            float pos=.22f*j;
            float bud=smooth((grow-pos)/(1-pos));
            if(bud<=0)continue;
            float bx=x+dx*length*pos,by=y+dy*length*pos*aspect;
            float twig=length*(.38f-.065f*j);
            for(int side=-1;side<=1;side+=2){
                // Roughly sixty-degree branches in physical screen space.
                float tx=.5f*dx-side*.866f*dy,ty=.5f*dy+side*.866f*dx;
                segment(out,n++,bx,by,bx+tx*twig*bud,by+ty*twig*bud*aspect,l,r);
                if(!weak){
                    float fine=smooth((bud-.55f)/.45f);
                    if(fine>0){
                        float fx=bx+tx*twig*.55f,fy=by+ty*twig*.55f*aspect;
                        segment(out,n++,fx,fy,fx+(.65f*dx+.35f*tx)*twig*.45f*fine,
                            fy+(.65f*dy+.35f*ty)*twig*.45f*fine*aspect,l,r);
                    }
                }
            }
        }
        return n;
    }
}
