package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiveSceneOptionsTest {
    @Test public void stableSceneIdsAndSafeFallback(){
        assertEquals(LiveSceneOptions.Scene.LAKE,LiveSceneOptions.scene(null));
        assertEquals(LiveSceneOptions.Scene.LAKE,LiveSceneOptions.scene("unknown"));
        assertEquals(LiveSceneOptions.Scene.CITY,LiveSceneOptions.scene("live_city"));
        assertEquals(LiveSceneOptions.Scene.COAST,LiveSceneOptions.scene("live_coast"));
        assertTrue(LiveSceneOptions.isScene("live_weather"));
        assertFalse(LiveSceneOptions.isScene("unknown"));
    }
    @Test public void fixedWeatherStillSupportsIndependentDayNight(){
        WeatherMotion.Target original=new WeatherMotion.Target(.9f,.8f,.2f,.4f,1f,-.5f);
        WeatherMotion.Target fixed=LiveSceneOptions.effects(original,false,true,true);
        assertEquals(0f,fixed.rain,0f);
        assertEquals(0f,fixed.snow,0f);
        assertEquals(0f,fixed.wind,0f);
        assertEquals(1f,fixed.night,0f);
    }
    @Test public void disablingWindAndDaylightDoesNotSuppressPrecipitation(){
        WeatherMotion.Target original=new WeatherMotion.Target(.9f,.8f,.2f,.4f,1f,-.5f);
        WeatherMotion.Target t=LiveSceneOptions.effects(original,true,false,false);
        assertEquals(.8f,t.rain,0f);
        assertEquals(.9f,t.cloud,0f);
        assertEquals(0f,t.night,0f);
        assertEquals(0f,t.wind,0f);
        assertEquals(-.5f,LiveSceneOptions.effects(original,true,true,true).wind,0f);
    }
}
