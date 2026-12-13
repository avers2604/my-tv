package com.gathin.tvhome;

/** Fixed camera; only the conservative open-water region of the lake master can move. */
final class PhotoLakeMotion {
    private PhotoLakeMotion() {}
    private static float smooth(float v) {
        v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);
    }
    static void mesh(float[] vertices,int columns,int rows,float phase,float strength) {
        if(columns<2||columns>32||rows<2||rows>24||vertices==null
                ||vertices.length!=2*(columns+1)*(rows+1))throw new IllegalArgumentException("mesh size");
        if(!Float.isFinite(phase))phase=0;
        if(!Float.isFinite(strength))strength=0;
        strength=Math.max(0,Math.min(1,strength));
        double time=2*Math.PI*(phase%600)/600;
        int k=0;
        for(int j=0;j<=rows;j++)for(int i=0;i<=columns;i++){
            float x=i/(float)columns,y=j/(float)rows;
            float envelope=smooth((x-.32f)/.12f)*smooth((1-x)/.1f)
                    *smooth((y-.60f)/.13f)*smooth((1-y)/.10f);
            double wave=.68*Math.sin(66*y+13*x+time*96)+.32*Math.sin(109*y-9*x-time*137);
            vertices[k++]=x+.012f*strength*envelope*(float)wave;
            vertices[k++]=y;
        }
    }
}
