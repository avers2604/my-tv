package com.gathin.tvhome;

/** Pure bounds for the owner-selected photo slideshow; no Android runtime required. */
final class PhotoPolicy {
    static final long MAX_BYTES=16L*1024*1024;
    static final int MAX_ROWS=256,MAX_PHOTOS=64;
    static final long SLIDE_MS=30_000L;
    private PhotoPolicy(){}
    static boolean accepts(String mime,long bytes){
        return bytes>0&&bytes<=MAX_BYTES&&("image/jpeg".equals(mime)||"image/png".equals(mime)||"image/webp".equals(mime));
    }
    static boolean swapped(int orientation){return orientation>=5&&orientation<=8;}
    static int sample(int w,int h,int targetW,int targetH,int orientation){
        if(w<=0||h<=0||w>12000||h>12000||(long)w*h>32_000_000L||targetW<=0||targetH<=0)return 0;
        if(swapped(orientation)){int temp=w;w=h;h=temp;}
        int sample=1;
        while((w+sample-1)/sample>targetW||(h+sample-1)/sample>targetH)sample*=2;
        return sample;
    }
    static int background(int rgb){
        return 0xff000000|(((rgb>>>16)&255)/8<<16)|(((rgb>>>8)&255)/8<<8)|(rgb&255)/8;
    }
}
