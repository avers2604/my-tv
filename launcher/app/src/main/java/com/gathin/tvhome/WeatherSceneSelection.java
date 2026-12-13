package com.gathin.tvhome;

/** Auto selection is opt-in and never replaces the stored manual fallback. */
final class WeatherSceneSelection {
    private WeatherSceneSelection(){}
    static LiveSceneOptions.Scene choose(LiveSceneOptions.Scene fallback,boolean automatic,
                                         boolean weather,boolean fresh,int code){
        if(!automatic||!weather||!fresh)return fallback;
        switch(LiveWeatherPolicy.kind(code)){
            case RAIN:case STORM:return LiveSceneOptions.Scene.WINDOW;
            case FOG:return LiveSceneOptions.Scene.COAST;
            case CLOUD:return LiveSceneOptions.Scene.CITY;
            case CLEAR:case SNOW:return LiveSceneOptions.Scene.LAKE;
            default:return fallback;
        }
    }
}
