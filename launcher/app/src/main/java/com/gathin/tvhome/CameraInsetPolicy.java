package com.gathin.tvhome;

/** Home-only video inset dimensions, bounded by the current window rather than TV resolution. */
final class CameraInsetPolicy {
    private CameraInsetPolicy(){}
    static int[] size(int width,int height,float density){
        if(width<=0||height<=0||!Float.isFinite(density)||density<=0)return new int[]{0,0};
        int margin=Math.max(1,Math.round(16*density));
        int chrome=Math.max(1,Math.round(88*density));
        int maxWidth=Math.min((int)(width*0.34),Math.round(360*density));
        int availableHeight=Math.min((int)(height*0.60),height-2*margin)-chrome;
        int videoWidth=Math.min(maxWidth,(int)(availableHeight*16.0/9));
        if(videoWidth<Math.round(160*density))return new int[]{0,0};
        int videoHeight=Math.max(1,Math.round(videoWidth*9f/16f));
        return new int[]{videoWidth,videoHeight};
    }
    static boolean mayOpen(boolean resumed,boolean focused,boolean finishing){
        return resumed&&focused&&!finishing;
    }
}
