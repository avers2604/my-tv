package com.gathin.tvhome;

/** Merge two uniform sRGB source-over overlays in draw order, with bounded rounding. */
final class PhotoOverlayComposite {
    private PhotoOverlayComposite(){}
    static int over(int bottom,int top){
        int a=bottom>>>24,b=top>>>24;
        if(b==0)return a==0?0:bottom;
        if(a==0||b==255)return top;
        int wb=a*(255-b),wt=b*255,total=wb+wt;
        int alpha=(total+127)/255;
        return (alpha<<24)|(channel(bottom,top,16,wb,wt,total)<<16)
            |(channel(bottom,top,8,wb,wt,total)<<8)|channel(bottom,top,0,wb,wt,total);
    }
    private static int channel(int bottom,int top,int shift,int wb,int wt,int total){
        return (((bottom>>>shift)&255)*wb+((top>>>shift)&255)*wt+total/2)/total;
    }
}
