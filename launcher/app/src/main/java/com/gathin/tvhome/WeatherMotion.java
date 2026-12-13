package com.gathin.tvhome;

/** Converts optional model values to bounded visual inputs. All units use Open-Meteo defaults. */
final class WeatherMotion {
    private WeatherMotion(){}
    static final class Target {
        final float cloud,rain,snow,fog,night,wind;
        Target(float cloud,float rain,float snow,float fog,float night,float wind){
            this.cloud=cloud;this.rain=rain;this.snow=snow;this.fog=fog;this.night=night;this.wind=wind;
        }
    }
    private static boolean valid(double n,double max){return Double.isFinite(n)&&n>=0&&n<=max;}
    private static float unit(double v){return (float)Math.max(0,Math.min(1,v));}
    static Target target(int code,int day,double cover,double windSpeed,double direction,double rain,double snow,
                         double showers,boolean localNight){
        LiveWeatherPolicy.Kind k=LiveWeatherPolicy.kind(code);
        float cloud=k==LiveWeatherPolicy.Kind.CLEAR?0:k==LiveWeatherPolicy.Kind.NEUTRAL?0.25f:
            k==LiveWeatherPolicy.Kind.CLOUD?(code==1?0.25f:code==2?0.6f:1f):0.85f;
        if(valid(cover,100))cloud=unit(cover/100);
        float rainAmount=0,snowAmount=0;
        if(k==LiveWeatherPolicy.Kind.RAIN||k==LiveWeatherPolicy.Kind.STORM){
            double combined=(valid(rain,100)?rain:0)+(valid(showers,100)?showers:0);
            boolean measured=valid(rain,100)||valid(showers,100);
            rainAmount=measured?Math.max(0.08f,unit(combined/2)):0.55f;
        }
        if(k==LiveWeatherPolicy.Kind.SNOW)snowAmount=valid(snow,100)?Math.max(0.08f,unit(snow/1.5)):0.55f;
        // Meteorological direction is where wind comes from. Scene horizontal axis is east-positive.
        float wind=valid(windSpeed,400)&&valid(direction,360)?
            (float)(-Math.sin(Math.toRadians(direction))*unit(windSpeed/60)):0;
        return new Target(cloud,rainAmount,snowAmount,k==LiveWeatherPolicy.Kind.FOG?1:0,
            LiveWeatherPolicy.night(day,localNight)?1:0,wind);
    }
    static float approach(float from,float to,float maxDelta){
        if(!Float.isFinite(maxDelta)||maxDelta<=0)return from;
        return from<to?Math.min(to,from+maxDelta):Math.max(to,from-maxDelta);
    }
}
