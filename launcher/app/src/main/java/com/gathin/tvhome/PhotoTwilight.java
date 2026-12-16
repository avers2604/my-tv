package com.gathin.tvhome;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/** Approximate solar elevation for the chosen weather city, evaluated on weather refresh. */
final class PhotoTwilight {
    private PhotoTwilight(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float smooth(float x){x=unit(x);return x*x*(3-2*x);}
    static float night(long epochSecond,double latitude,double longitude,float fallback){
        if(!Double.isFinite(latitude)||!Double.isFinite(longitude)||Math.abs(latitude)>90||Math.abs(longitude)>180
                ||epochSecond<0||epochSecond>4102444800L)return unit(fallback);
        ZonedDateTime utc=Instant.ofEpochSecond(epochSecond).atZone(ZoneOffset.UTC);
        double hour=utc.getHour()+utc.getMinute()/60.0+utc.getSecond()/3600.0;
        double g=2*Math.PI/utc.toLocalDate().lengthOfYear()*(utc.getDayOfYear()-1+(hour-12)/24);
        double eq=229.18*(.000075+.001868*Math.cos(g)-.032077*Math.sin(g)-.014615*Math.cos(2*g)-.040849*Math.sin(2*g));
        double decl=.006918-.399912*Math.cos(g)+.070257*Math.sin(g)-.006758*Math.cos(2*g)
                +.000907*Math.sin(2*g)-.002697*Math.cos(3*g)+.00148*Math.sin(3*g);
        double lat=Math.toRadians(latitude),angle=Math.toRadians((hour*60+eq+4*longitude)/4-180);
        double sine=Math.sin(lat)*Math.sin(decl)+Math.cos(lat)*Math.cos(decl)*Math.cos(angle);
        double altitude=Math.toDegrees(Math.asin(Math.max(-1,Math.min(1,sine))));
        return smooth((float)((10-altitude)/22));
    }
    /** Subtle warm/blue color accents, transparent at full day/night and heavy weather. */
    static int tint(float night,float cloud,float rain,float snow,float fog){
        if(!Float.isFinite(night)||!Float.isFinite(cloud)||!Float.isFinite(rain)||!Float.isFinite(snow)||!Float.isFinite(fog))return 0;
        float n=unit(night),clear=1-Math.max(unit(cloud),Math.max(unit(rain),Math.max(unit(snow),unit(fog))));
        float warm=smooth(n/.18f)*(1-smooth((n-.18f)/.32f));
        float blue=smooth((n-.30f)/.30f)*(1-smooth((n-.60f)/.40f));
        float sum=warm+blue;
        int a=Math.round(36*Math.min(1,sum)*clear*clear);
        if(a==0)return 0;
        float b=blue/sum;
        return (a<<24)|(Math.round(255-149*b)<<16)|(Math.round(174-42*b)<<8)|Math.round(98+112*b);
    }
}
