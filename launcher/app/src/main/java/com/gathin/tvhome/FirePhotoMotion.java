package com.gathin.tvhome;

/** Registered firebox: move upper flame detail, never the log bed. */
final class FirePhotoMotion {
    private FirePhotoMotion(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float smooth(float x){x=unit(x);return x*x*(3-2*x);}
    static void mesh(float[] out,int columns,int rows,float phase,float strength){
        if(columns<2||columns>32||rows<2||rows>24||out==null
                ||out.length!=2*(columns+1)*(rows+1))throw new IllegalArgumentException("fire photo mesh");
        double t=2*Math.PI*(Float.isFinite(phase)?phase%600:0)/600;
        float amount=unit(strength);
        int k=0;
        for(int j=0;j<=rows;j++)for(int i=0;i<=columns;i++){
            float x=i/(float)columns,y=j/(float)rows;
            float weight=0;
            // Include the adjacent mesh cell, not just its displaced vertex.
            if(i>0&&i<columns&&j>0&&j<rows&&y<.34f&&y+1f/rows<=.39f){
                weight=amount*smooth(x/.10f)*smooth((1-x)/.10f)*smooth(y/.10f)*smooth((.34f-y)/.10f);
            }
            // Independent, overlapping lateral bands avoid moving all flames in lockstep.
            float left=1-smooth((x-.27f)/.22f),right=smooth((x-.55f)/.22f),middle=1-left-right;
            double sway=left*Math.sin(t*89+13*y)+middle*Math.sin(t*113+9*y+1.3)+right*Math.sin(t*103+17*y+2.6);
            double shimmer=Math.sin(t*173+31*y-17*x);
            out[k++]=x+.012f*weight*(float)(.78*sway+.22*shimmer);
            out[k++]=y+.003f*weight*(float)Math.sin(t*127+18*x+11*y);
        }
    }
}
