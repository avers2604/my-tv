package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class IndoorScenePolicyTest {
    @Test public void stableIdsAndWeatherScope(){
        assertTrue(LiveSceneOptions.scene("live_fireplace").artistic());
        assertTrue(LiveSceneOptions.scene("live_aquarium").artistic());
        assertFalse(LiveSceneOptions.scene("live_window").artistic());
        assertEquals(LiveSceneOptions.Scene.WINDOW,LiveSceneOptions.scene("live_window"));
        assertTrue(LiveSceneOptions.isScene("live_fireplace"));
        assertTrue(LiveSceneOptions.isScene("live_aquarium"));
    }
    @Test public void weakOnlyBudgets(){
        assertEquals(5,IndoorScenePolicy.fish(true));
        assertEquals(12,IndoorScenePolicy.fish(false));
        assertEquals(4,IndoorScenePolicy.flames(true));
        assertEquals(9,IndoorScenePolicy.flames(false));
        assertTrue(IndoorScenePolicy.drops(false)>IndoorScenePolicy.drops(true));
    }
    @Test public void glassDropsOnlyDuringRain(){
        assertEquals(0,IndoorScenePolicy.visibleDrops(80,0));
        assertEquals(40,IndoorScenePolicy.visibleDrops(80,.5f));
        assertEquals(80,IndoorScenePolicy.visibleDrops(80,2));
        assertEquals(0,IndoorScenePolicy.visibleDrops(80,Float.NaN));
    }
    @Test public void periodicProgressWraps(){
        assertEquals(.25f,IndoorScenePolicy.progress(150,1,0),.0001f);
        assertEquals(0,IndoorScenePolicy.progress(600,1,0),.0001f);
        assertEquals(.75f,IndoorScenePolicy.progress(0,1,-.25f),.0001f);
    }
}
