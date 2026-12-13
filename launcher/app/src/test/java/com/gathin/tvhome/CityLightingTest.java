package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class CityLightingTest {
    @Test public void lightsAreOffInDayAndDimmedByFog(){
        assertEquals(0,CityLighting.alpha(0,0));
        assertEquals(220,CityLighting.alpha(1,0));
        assertTrue(CityLighting.alpha(1,1)<CityLighting.alpha(1,0));
        assertTrue(CityLighting.alpha(.5f,0)<CityLighting.alpha(1,0));
    }
    @Test public void finiteAndBoundedLightIntensity(){
        assertEquals(0,CityLighting.alpha(Float.NaN,0));
        assertEquals(220,CityLighting.alpha(3,-1));
        assertTrue(CityLighting.alpha(1,3)>0);
    }
    @Test public void allProfilesKeepLandmarksButReduceDecorativeDetail(){
        assertEquals(12,CityLighting.blocks(true));
        assertEquals(24,CityLighting.blocks(false));
        assertEquals(6,CityLighting.lamps(true));
        assertEquals(16,CityLighting.lamps(false));
    }
}
