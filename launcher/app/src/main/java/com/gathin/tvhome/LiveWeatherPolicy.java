package com.gathin.tvhome;

/** Pure visual policy for the WMO codes returned by HomeWeather. */
final class LiveWeatherPolicy {
    enum Kind { NEUTRAL,CLEAR,CLOUD,FOG,RAIN,SNOW,STORM }
    private LiveWeatherPolicy(){}
    static Kind kind(int code){
        switch(code){
            case 0:return Kind.CLEAR;
            case 1:case 2:case 3:return Kind.CLOUD;
            case 45:case 48:return Kind.FOG;
            case 51:case 53:case 55:case 56:case 57:case 61:case 63:case 65:case 66:case 67:
            case 80:case 81:case 82:return Kind.RAIN;
            case 71:case 73:case 75:case 77:case 85:case 86:return Kind.SNOW;
            case 95:case 96:case 99:return Kind.STORM;
            default:return Kind.NEUTRAL;
        }
    }
    static boolean fresh(long timestamp,long now){
        return timestamp>0&&now>=timestamp&&now-timestamp<=90*60_000L;
    }
    static boolean night(int day,boolean fallback){return day==0||day!=1&&fallback;}
    static int frameMs(boolean weak){return weak?66:33;}
    static int particles(boolean weak){return weak?48:160;}
}
