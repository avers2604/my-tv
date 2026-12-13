package com.gathin.tvhome;

/** Pure decisions for the optional, bounded local theme wallpaper cache. */
final class WallpaperLoadPolicy {
    private WallpaperLoadPolicy(){}
    static boolean glide(boolean lite,String mime,long bytes,int w,int h,int targetW,int targetH){
        return !lite&&bytes>0&&bytes<=10L*1024*1024&&
            ("image/jpeg".equals(mime)||"image/png".equals(mime)||"image/webp".equals(mime))&&
            targetW>0&&targetH>0&&w>=targetW&&h>=targetH&&w<=8192&&h<=8192&&
            WallpaperSize.accepted(w,h)&&WallpaperSize.accepted(targetW,targetH);
    }
    static String signature(long bytes,long modified,boolean trueColor){
        return "mytv-wallpaper-v1:"+bytes+":"+modified+":"+trueColor;
    }
    static boolean keepPrevious(boolean displayed,boolean found,boolean due){
        return found&&(!displayed||!due);
    }
}
