package com.gathin.tvhome;

/** Stable local scene IDs, no downloads or automatic launch policy. */
final class AmbientCatalog {
    static final String EXTRA_SCENE="com.gathin.tvhome.ambient_scene";
    static final String CABIN_PACKAGE="io.github.tylerbuza.wintercabin";
    enum Scene {
        HOME_CLOCK("home_clock"),BLACK_CLOCK("black_clock"),LIVE_WEATHER("live_weather"),LIVE_CITY("live_city"),LIVE_COAST("live_coast"),WINTER_CABIN("winter_cabin"),SYSTEM_SETTINGS("system_settings");
        final String id;Scene(String id){this.id=id;}
    }
    private AmbientCatalog(){}
    static Scene[] available(boolean cabin){
        return cabin?new Scene[]{Scene.HOME_CLOCK,Scene.BLACK_CLOCK,Scene.LIVE_WEATHER,Scene.LIVE_CITY,Scene.LIVE_COAST,Scene.WINTER_CABIN,Scene.SYSTEM_SETTINGS}
            :new Scene[]{Scene.HOME_CLOCK,Scene.BLACK_CLOCK,Scene.LIVE_WEATHER,Scene.LIVE_CITY,Scene.LIVE_COAST,Scene.SYSTEM_SETTINGS};
    }
    static boolean blackClock(String id){return Scene.BLACK_CLOCK.id.equals(id);}
}
