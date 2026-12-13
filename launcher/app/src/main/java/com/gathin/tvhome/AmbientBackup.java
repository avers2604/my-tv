package com.gathin.tvhome;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Optional format-1 fields: old backups remain valid, device-specific settings stay local. */
final class AmbientBackup {
    private static final String[] FLAGS={LiveSceneOptions.AUTO,LiveSceneOptions.WEATHER,
        LiveSceneOptions.DAYLIGHT,LiveSceneOptions.SEASON,LiveSceneOptions.WIND};
    private static final String[] SCENES={LiveSceneOptions.SCENE,ScenePlayback.DAY,ScenePlayback.NIGHT};
    private static final String[] TIMES={ScenePlayback.DAY_START,ScenePlayback.NIGHT_START};
    private AmbientBackup(){}
    static void encode(JSONObject out,Map<String,?> prefs) throws org.json.JSONException {
        for(String key:FLAGS)copy(out,prefs,key);
        for(String key:SCENES)copy(out,prefs,key);
        for(String key:TIMES)copy(out,prefs,key);
        copy(out,prefs,HomeLiveWallpaper.KEY);copy(out,prefs,ScenePlayback.MODE);copy(out,prefs,ScenePlayback.INTERVAL);
        Object favorites=prefs.get(ScenePlayback.FAVORITES);
        if(favorites instanceof Set){
            JSONArray array=new JSONArray();
            for(LiveSceneOptions.Scene scene:LiveSceneOptions.Scene.values())
                if(((Set<?>)favorites).contains(scene.id))array.put(scene.id);
            if(array.length()>0)out.put(ScenePlayback.FAVORITES,array);
        }
    }
    private static void copy(JSONObject out,Map<String,?> prefs,String key) throws org.json.JSONException {
        if(prefs.containsKey(key))out.put(key,prefs.get(key));
    }
    static Map<String,Object> decode(JSONObject in) throws org.json.JSONException {
        Map<String,Object> result=new LinkedHashMap<>();
        for(String key:FLAGS)if(in.has(key)){
            Object value=in.get(key);require(value instanceof Boolean);result.put(key,value);
        }
        for(String key:SCENES)if(in.has(key)){
            Object value=in.get(key);require(value instanceof String&&LiveSceneOptions.isScene((String)value));result.put(key,value);
        }
        for(String key:TIMES)if(in.has(key)){
            int value=integer(in,key);require(value>=0&&value<1440);result.put(key,value);
        }
        if(result.containsKey(ScenePlayback.DAY_START)&&result.containsKey(ScenePlayback.NIGHT_START))
            require(!result.get(ScenePlayback.DAY_START).equals(result.get(ScenePlayback.NIGHT_START)));
        if(in.has(HomeLiveWallpaper.KEY)){
            Object value=in.get(HomeLiveWallpaper.KEY);
            require(HomeLiveWallpaper.STATIC.equals(value)||HomeLiveWallpaper.WEATHER.equals(value));
            result.put(HomeLiveWallpaper.KEY,value);
        }
        if(in.has(ScenePlayback.MODE)){
            Object value=in.get(ScenePlayback.MODE);
            require(ScenePlayback.FIXED.equals(value)||ScenePlayback.ROTATE.equals(value)||ScenePlayback.SCHEDULE.equals(value));
            result.put(ScenePlayback.MODE,value);
        }
        if(in.has(ScenePlayback.INTERVAL)){
            int value=integer(in,ScenePlayback.INTERVAL);require(value==ScenePlayback.interval(value));result.put(ScenePlayback.INTERVAL,value);
        }
        if(in.has(ScenePlayback.FAVORITES)){
            Object value=in.get(ScenePlayback.FAVORITES);require(value instanceof JSONArray);
            JSONArray array=(JSONArray)value;
            require(array.length()>0&&array.length()<=LiveSceneOptions.Scene.values().length);
            Set<String> ids=new LinkedHashSet<>();
            for(int i=0;i<array.length();i++){
                Object id=array.get(i);require(id instanceof String&&LiveSceneOptions.isScene((String)id)&&ids.add((String)id));
            }
            result.put(ScenePlayback.FAVORITES,ids);
        }
        return result;
    }
    private static int integer(JSONObject in,String key) throws org.json.JSONException {
        Object value=in.get(key);require(value instanceof Integer);return (Integer)value;
    }
    private static void require(boolean valid){
        if(!valid)throw new IllegalArgumentException("Invalid ambient preference");
    }
}
