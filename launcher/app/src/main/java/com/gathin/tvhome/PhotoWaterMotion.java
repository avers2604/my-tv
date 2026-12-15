package com.gathin.tvhome;

/** Fixed-camera profiles, registered to the three specific landscape reference masters. */
final class PhotoWaterMotion {
    enum Profile {
        LAKE("lake"), CITY("city"), COAST("coast");
        final String file;
        Profile(String file){this.file=file;}
    }
    private PhotoWaterMotion() {}
    private static float smooth(float v) {
        v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);
    }
    private static float envelope(Profile profile,float x,float y,boolean registeredV2){
        if(registeredV2&&profile==Profile.LAKE)return smooth((x-.50f)/.08f)*smooth((.94f-x)/.08f)
            *smooth((y-.61f)/.06f)*smooth((.80f-y)/.05f);
        if(registeredV2&&profile==Profile.CITY)return smooth(x/.12f)*smooth((1-x)/.12f)
            *smooth((y-.85f)/.06f)*smooth((1-y)/.05f);
        if(registeredV2&&profile==Profile.COAST)return smooth((x-.57f)/.08f)*smooth((.87f-x)/.08f)
            *smooth((y-.54f)/.05f)*smooth((.68f-y)/.04f);
        switch(profile){
            case CITY:
                return smooth(x/.12f)*smooth((1-x)/.12f)
                    *smooth((y-.66f)/.12f)*smooth((1-y)/.10f);
            case COAST:
                return smooth((x-.48f)/.09f)*smooth((.80f-x)/.09f)
                    *smooth((y-.54f)/.07f)*smooth((.68f-y)/.05f);
            default:
                return smooth((x-.32f)/.12f)*smooth((1-x)/.1f)
                    *smooth((y-.60f)/.13f)*smooth((1-y)/.10f);
        }
    }
    // Entire glint footprint must be inside the calibrated water region.
    static float glintWeight(Profile profile,float x,float y,float halfWidth,float halfHeight){
        return glintWeight(profile,x,y,halfWidth,halfHeight,false);
    }
    static float glintWeight(Profile profile,float x,float y,float halfWidth,float halfHeight,boolean registeredV2){
        if(profile==null||!Float.isFinite(x)||!Float.isFinite(y)
                ||!Float.isFinite(halfWidth)||!Float.isFinite(halfHeight)
                ||halfWidth<0||halfHeight<0)return 0;
        float weight=1;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            weight=Math.min(weight,envelope(profile,x+i*halfWidth,y+j*halfHeight,registeredV2));
        return weight;
    }
    private static float unit(float value){
        return Float.isFinite(value)?Math.max(0,Math.min(1,value)):0;
    }
    // Reduce reflected highlights as wind roughness or atmospheric extinction increases.
    static float reflectionWeight(float light,float rough,float fog){
        return unit(light)*(1-.55f*unit(rough))*(1-.65f*unit(fog));
    }
    static void mesh(Profile profile,float[] vertices,int columns,int rows,float phase,float strength) {
        mesh(profile,vertices,columns,rows,phase,strength,false);
    }
    static void mesh(Profile profile,float[] vertices,int columns,int rows,float phase,float strength,boolean registeredV2) {
        if(profile==null||columns<2||columns>32||rows<2||rows>24||vertices==null
                ||vertices.length!=2*(columns+1)*(rows+1))throw new IllegalArgumentException("mesh size/profile");
        if(!Float.isFinite(phase))phase=0;
        if(!Float.isFinite(strength))strength=0;
        strength=Math.max(0,Math.min(1,strength));
        double time=2*Math.PI*(phase%600)/600;
        int k=0;
        for(int j=0;j<=rows;j++)for(int i=0;i<=columns;i++){
            float x=i/(float)columns,y=j/(float)rows;
            float weight=strength*envelope(profile,x,y,registeredV2);
            if(registeredV2&&profile==Profile.CITY&&y-1f/rows<.75f)weight=0;
            if(registeredV2&&profile==Profile.COAST&&(x-1f/columns<.51f||x+1f/columns>.94f
                    ||y-1f/rows<.49f||y+1f/rows>.77f))weight=0;
            double wave=.58*Math.sin(66*y+13*x+time*96)+.28*Math.sin(109*y-9*x-time*137)
                +.14*Math.sin(157*y+21*x+time*181);
            vertices[k++]=x+(profile==Profile.COAST?.016f:profile==Profile.CITY?.009f:.012f)*weight*(float)wave;
            vertices[k++]=profile==Profile.COAST?y+.004f*weight*(float)Math.sin(52*y+8*x-time*83):y;
        }
    }
}
