package com.gathin.tvhome;

final class GlesLabPolicy {
    private GlesLabPolicy(){}
    static boolean eligible(int version,boolean weak,boolean hardware){return version>=0x20000&&!weak&&hardware;}
    static int[] size(int width,int height){
        width=Math.max(1,width);height=Math.max(1,height);
        double ratio=Math.min(1.0,Math.min(1920.0/width,1080.0/height));
        return new int[]{Math.max(1,(int)Math.round(width*ratio)),Math.max(1,(int)Math.round(height*ratio))};
    }
    static float phase(float previous,long elapsedMs){
        if(!Float.isFinite(previous)||previous<0||previous>=600f)previous=0f;
        return (previous+Math.max(0,Math.min(100,elapsedMs))/1000f)%600f;
    }
}
