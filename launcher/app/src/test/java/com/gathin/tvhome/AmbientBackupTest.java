package com.gathin.tvhome;

import org.junit.Test;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.*;
import static org.junit.Assert.*;

public class AmbientBackupTest {
    @Test public void oldBackupDoesNotChangeAmbient() throws Exception {
        assertTrue(AmbientBackup.decode(new JSONObject().put("format",1)).isEmpty());
    }
    @Test public void roundTripPortableSceneSettings() throws Exception {
        Map<String,Object> input=new HashMap<>();
        input.put(HomeLiveWallpaper.KEY,HomeLiveWallpaper.WEATHER);
        input.put(LiveSceneOptions.SCENE,"live_fireplace");
        input.put(ScenePlayback.MODE,ScenePlayback.SCHEDULE);
        input.put(ScenePlayback.DAY,"live_weather");
        input.put(ScenePlayback.NIGHT,"live_space");
        input.put(ScenePlayback.DAY_START,420);
        input.put(ScenePlayback.NIGHT_START,1140);
        input.put(ScenePlayback.INTERVAL,15);
        input.put(ScenePlayback.FAVORITES,new HashSet<>(Arrays.asList("live_fireplace","live_space")));
        input.put(LiveSceneOptions.WEATHER,false);
        JSONObject json=new JSONObject();
        AmbientBackup.encode(json,input);
        assertEquals(input,AmbientBackup.decode(json));
    }
    @Test public void deviceSpecificSettingsAreNotPortable() throws Exception {
        Map<String,Object> input=new HashMap<>();
        input.put(GpuScenePolicy.KEY,false);
        input.put("performance_mode","lite");
        input.put("camera_password","secret");
        JSONObject json=new JSONObject();
        AmbientBackup.encode(json,input);
        assertEquals(0,json.length());
        assertTrue(AmbientBackup.decode(new JSONObject().put(GpuScenePolicy.KEY,false)).isEmpty());
    }
    @Test public void invalidValuesRejected() throws Exception {
        reject(new JSONObject().put(LiveSceneOptions.SCENE,"unknown"));
        reject(new JSONObject().put(ScenePlayback.INTERVAL,6));
        reject(new JSONObject().put(ScenePlayback.DAY_START,1440));
        reject(new JSONObject().put(LiveSceneOptions.AUTO,"true"));
        reject(new JSONObject().put(ScenePlayback.FAVORITES,new JSONArray().put("live_space").put("live_space")));
        reject(new JSONObject().put(ScenePlayback.FAVORITES,new JSONArray()));
        reject(new JSONObject().put(ScenePlayback.DAY_START,420).put(ScenePlayback.NIGHT_START,420));
    }
    private static void reject(JSONObject json) throws Exception {
        try{AmbientBackup.decode(json);fail("invalid backup accepted");}
        catch(IllegalArgumentException expected){}
    }
}
