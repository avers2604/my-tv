package com.gathin.tvhome;

/** Independent opt-in; selecting live weather never overwrites a static wallpaper choice. */
final class HomeLiveWallpaper {
    static final String KEY="home_wallpaper_mode";
    static final String STATIC="static", WEATHER="live_weather";
    private HomeLiveWallpaper(){}
    static boolean enabled(String value){return WEATHER.equals(value);}
    static boolean animated(boolean animations,boolean reducedMotion){return animations&&!reducedMotion;}
}
