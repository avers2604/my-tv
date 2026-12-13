package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class ScenePresentationTest {
    @Test public void fireplaceAndWindowArePureFullscreenScenes(){
        assertTrue(LiveSceneOptions.sceneOnly("live_fireplace"));
        assertTrue(LiveSceneOptions.sceneOnly("live_window"));
        assertFalse(LiveSceneOptions.sceneOnly("live_weather"));
        assertFalse(LiveSceneOptions.sceneOnly("home_clock"));
        assertFalse(LiveSceneOptions.sceneOnly(null));
    }
}
