package com.gathin.tvhome;

/** Bounded two-pass box blur for an opaque, downsampled backdrop (not the UI). */
final class DockBlur {
    private DockBlur() {}
    static void apply(int[] pixels, int[] scratch, int w, int h, int radius) {
        if (w<1 || w>192 || h<1 || h>108 || radius<1 || radius>8 || pixels==null
                || scratch==null || pixels==scratch || pixels.length!=w*h || scratch.length!=w*h)
            throw new IllegalArgumentException("Invalid blur buffer");
        pass(pixels,scratch,w,h,radius,true);
        pass(scratch,pixels,w,h,radius,false);
    }
    private static void pass(int[] src,int[] dst,int w,int h,int radius,boolean horizontal) {
        int count=2*radius+1;
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int r=0,g=0,b=0;
            for(int d=-radius;d<=radius;d++) {
                int sx=horizontal?Math.max(0,Math.min(w-1,x+d)):x;
                int sy=horizontal?y:Math.max(0,Math.min(h-1,y+d)):y;
                int p=src[sy*w+sx]; r+=(p>>>16)&255; g+=(p>>>8)&255; b+=p&255;
            }
            dst[y*w+x]=0xff000000|((r/count)<<16)|((g/count)<<8)|(b/count);
        }
    }
}
