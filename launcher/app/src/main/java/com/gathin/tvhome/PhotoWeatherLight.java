package com.gathin.tvhome;

/** Continuous weather-specific color grade; one overlay, no allocation. */
final class PhotoWeatherLight {
    private PhotoWeatherLight(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static int channel(float c,float r,float s,float total,float night,int a,int b,int d,int n){
        float day=total>0?(c*a+r*b+s*d)/total:a;
        return Math.round(day+(n-day)*night);
    }
    static int tint(float cloud,float rain,float snow,float night){
        float c=unit(cloud),r=unit(rain),s=unit(snow),n=unit(night);
        float overcast=Math.max(c,Math.max(r,s)),total=c+r+s;
        int alpha=Math.round(48*overcast+120*n*(1-.3f*overcast));
        if(alpha==0)return 0;
        float dayWeight=48*overcast*(1-n),nightWeight=120*n*(1-.3f*overcast);
        float mix=nightWeight/(dayWeight+nightWeight);
        int red=channel(c,r,s,total,mix,76,41,85,19);
        int green=channel(c,r,s,total,mix,80,54,94,35);
        int blue=channel(c,r,s,total,mix,84,66,108,55);
        return (alpha<<24)|(red<<16)|(green<<8)|blue;
    }
}
