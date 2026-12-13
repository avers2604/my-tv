package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeatherSceneSelectionTest {
    @Test public void manualChoiceAlwaysWins(){
        assertEquals(LiveSceneOptions.Scene.FIREPLACE,
            WeatherSceneSelection.choose(LiveSceneOptions.Scene.FIREPLACE,false,true,true,63));
        assertEquals(LiveSceneOptions.Scene.SPACE,
            WeatherSceneSelection.choose(LiveSceneOptions.Scene.SPACE,true,false,true,63));
    }
    @Test public void weatherScenesAreSelectedByKnownConditions(){
        assertEquals(LiveSceneOptions.Scene.WINDOW,WeatherSceneSelection.choose(LiveSceneOptions.Scene.LAKE,true,true,true,61));
        assertEquals(LiveSceneOptions.Scene.WINDOW,WeatherSceneSelection.choose(LiveSceneOptions.Scene.LAKE,true,true,true,95));
        assertEquals(LiveSceneOptions.Scene.COAST,WeatherSceneSelection.choose(LiveSceneOptions.Scene.LAKE,true,true,true,48));
        assertEquals(LiveSceneOptions.Scene.LAKE,WeatherSceneSelection.choose(LiveSceneOptions.Scene.CITY,true,true,true,75));
        assertEquals(LiveSceneOptions.Scene.CITY,WeatherSceneSelection.choose(LiveSceneOptions.Scene.LAKE,true,true,true,3));
    }
    @Test public void unavailableDataKeepsManualFallback(){
        assertEquals(LiveSceneOptions.Scene.FIREPLACE,WeatherSceneSelection.choose(LiveSceneOptions.Scene.FIREPLACE,true,true,false,63));
        assertEquals(LiveSceneOptions.Scene.CITY,WeatherSceneSelection.choose(LiveSceneOptions.Scene.CITY,true,true,true,-1));
    }
}
