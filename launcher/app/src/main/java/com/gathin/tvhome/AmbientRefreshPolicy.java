package com.gathin.tvhome;

/** Exact visual-state comparison; no fuzzy thresholds that could hide weather changes. */
final class AmbientRefreshPolicy {
    private AmbientRefreshPolicy(){}
    static boolean visibilityChanged(boolean known,boolean previous,boolean current){
        return !known||previous!=current;
    }
    static boolean redraw(boolean motion,boolean wasReady,boolean ready,boolean sceneChanged,
                          boolean seasonChanged,boolean gpuChanged,boolean fadeChanged,
                          WeatherMotion.Target before,WeatherMotion.Target after){
        if(motion||!wasReady||!ready||sceneChanged||seasonChanged||gpuChanged||fadeChanged)return true;
        if(before==null||after==null)return true;
        return before.cloud!=after.cloud||before.rain!=after.rain||before.snow!=after.snow||
            before.fog!=after.fog||before.night!=after.night||before.wind!=after.wind;
    }
}
