package com.gathin.tvhome;

/** Weather changes appearance, never scene identity; explicit playback chooses the scene. */
final class WeatherSceneSelection {
    private WeatherSceneSelection(){}
    // Retain the legacy AUTO argument for compatibility with old settings/backups.
    static LiveSceneOptions.Scene choose(LiveSceneOptions.Scene fallback,boolean legacyAuto,
                                         boolean weather,boolean fresh,int code){
        return fallback;
    }
}
