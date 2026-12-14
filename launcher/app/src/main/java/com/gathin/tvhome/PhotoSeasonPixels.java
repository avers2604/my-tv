package com.gathin.tvhome;

/** Fixed-pixel seasonal grading. Mask R = vegetation, G = snow-eligible terrain. */
final class PhotoSeasonPixels {
    private PhotoSeasonPixels(){}
    static boolean supports(String scene){return "lake".equals(scene)||"city".equals(scene)||"coast".equals(scene)||"window".equals(scene);}
    private static boolean protectedPixel(String scene,float x,float y){
        if(x<=.015f||x>=.985f||y<=.015f||y>=.985f)return true;
        if("lake".equals(scene))return x>=.27f&&y>=.53f;
        if("city".equals(scene))return y>=.59f;
        if("coast".equals(scene))return x>=.40f&&x<=.88f&&y>=.46f&&y<=.76f;
        return false;
    }
    private static int clamp(int x){return Math.max(0,Math.min(255,x));}
    private static int mix(int a,int b,int weight){return (a*(255-weight)+b*weight+127)/255;}
    // 0 neutral, 1 spring, 2 summer, 3 autumn, 4 winter.
    static int apply(String scene,int season,int pixel,int mask,float x,float y){
        if(season<1||season>4||!supports(scene)||protectedPixel(scene,x,y))return pixel;
        int a=mask>>>24,veg=((mask>>>16)&255)*a/255,snow=((mask>>>8)&255)*a/255;
        if(veg==0&&(snow==0||season!=4))return pixel;
        int r=(pixel>>>16)&255,g=(pixel>>>8)&255,b=pixel&255;
        int l=(54*r+183*g+19*b)/256;
        int rr=r,gg=g,bb=b;
        switch(season){
            case 1:rr=clamp(r+12);gg=clamp(g+27);bb=clamp(b-8);break;
            case 2:rr=clamp(r-10);gg=clamp(g+13);bb=clamp(b-5);break;
            case 3:rr=clamp((l*135)/100+32);gg=clamp((l*87)/100+8);bb=clamp(l*42/100);break;
            case 4:rr=clamp(l+7);gg=clamp(l+9);bb=clamp(l+15);break;
            default:return pixel;
        }
        r=mix(r,rr,veg);g=mix(g,gg,veg);b=mix(b,bb,veg);
        if(season==4&&snow>0){
            // Keep underlying texture/luminance, rather than paint a flat white shape.
            int shade=clamp(128+l/2);
            r=mix(r,shade,snow);g=mix(g,clamp(shade+7),snow);b=mix(b,clamp(shade+15),snow);
        }
        return (pixel&0xff000000)|(r<<16)|(g<<8)|b;
    }
}
