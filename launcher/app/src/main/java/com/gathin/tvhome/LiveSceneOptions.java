package com.gathin.tvhome;

/** Stable scene IDs shared by Home, Ambient and local preferences. */
final class LiveSceneOptions {
    static final String SCENE="live_scene", AUTO="live_scene_auto", WEATHER="live_scene_weather",
        DAYLIGHT="live_scene_daylight", SEASON="live_scene_season", WIND="live_scene_wind";
    enum Scene {
        LAKE("live_weather"),CITY("live_city"),COAST("live_coast"),AURORA("live_aurora"),SPACE("live_space"),ABSTRACT("live_abstract"),FIREPLACE("live_fireplace"),AQUARIUM("live_aquarium"),WINDOW("live_window");
        final String id;Scene(String id){this.id=id;}
        boolean artistic(){return this==AURORA||this==SPACE||this==ABSTRACT||this==FIREPLACE||this==AQUARIUM;}
    }
    private LiveSceneOptions(){}
    static Scene scene(String id){
        for(Scene scene:Scene.values())if(scene.id.equals(id))return scene;
        return Scene.LAKE;
    }
    static boolean sceneOnly(String id){return Scene.FIREPLACE.id.equals(id)||Scene.WINDOW.id.equals(id);}
    static boolean isScene(String id){
        for(Scene scene:Scene.values())if(scene.id.equals(id))return true;
        return false;
    }
    static WeatherMotion.Target effects(WeatherMotion.Target t,boolean weather,boolean daylight,boolean wind){
        return new WeatherMotion.Target(weather?t.cloud:0,weather?t.rain:0,weather?t.snow:0,
            weather?t.fog:0,daylight?t.night:0,weather&&wind?t.wind:0);
    }
}
