package com.gathin.tvhome;

/** Continuous time-based easing for independent visual weather channels. */
final class WeatherTransition {
    enum Channel {
        CLOUD(5,5), RAIN(2.5f,4), SNOW(3.5f,5), FOG(7,7), NIGHT(12,12), WIND(3,3);
        final float rise,fall;
        Channel(float rise,float fall){this.rise=rise;this.fall=fall;}
    }
    private static final float SETTLED=1f/4096;
    private WeatherTransition(){}
    private static float clamp(float x,float lo){return Math.max(lo,Math.min(1,x));}
    static float step(Channel channel,float current,float target,float dt){
        if(channel==null)throw new IllegalArgumentException("weather channel");
        float lo=channel==Channel.WIND?-1:0;
        float from=Float.isFinite(current)?clamp(current,lo):0;
        if(!Float.isFinite(target)||!Float.isFinite(dt)||dt<=0)return from;
        float to=clamp(target,lo),diff=to-from;
        if(Math.abs(diff)<=SETTLED)return to;
        float tau=diff>0?channel.rise:channel.fall;
        float weight=(float)-Math.expm1(-Math.min(dt,.25f)/tau);
        float next=from+diff*weight;
        if(Math.abs(to-next)<=SETTLED)return to;
        return Math.max(Math.min(from,to),Math.min(Math.max(from,to),next));
    }
}
