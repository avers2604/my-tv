package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeatherMotionTest {
    @Test public void actualCloudAndPrecipitationAmountsChangeIntensity(){
        WeatherMotion.Target light=WeatherMotion.target(61,1,25,10,270,0.1,0,0,false);
        WeatherMotion.Target heavy=WeatherMotion.target(65,1,95,10,270,3,0,0,false);
        assertTrue(heavy.cloud>light.cloud);
        assertTrue(heavy.rain>light.rain);
        assertEquals(0f,heavy.snow,0f);
        assertEquals(1f,heavy.rain,0f);
    }
    @Test public void windFromWestMovesEastAndViceVersa(){
        assertTrue(WeatherMotion.target(0,1,0,40,270,0,0,0,false).wind>0);
        assertTrue(WeatherMotion.target(0,1,0,40,90,0,0,0,false).wind<0);
        assertEquals(0f,WeatherMotion.target(0,1,0,40,Double.NaN,0,0,0,false).wind,0f);
    }
    @Test public void missingAndInvalidFieldsFallBackIndependently(){
        WeatherMotion.Target t=WeatherMotion.target(75,-1,120,-10,900,-1,Double.NaN,0,true);
        assertEquals(1f,t.night,0f);
        assertTrue(t.cloud>0f);
        assertTrue(t.snow>0f);
        assertEquals(0f,t.wind,0f);
        assertEquals(0f,WeatherMotion.target(0,1,0,0,0,100,100,100,false).rain,0f);
    }
    @Test public void transitionsAreBoundedAndReachTarget(){
        assertEquals(0.25f,WeatherMotion.approach(0,1,0.25f),0.0001f);
        assertEquals(0.75f,WeatherMotion.approach(1,0,0.25f),0.0001f);
        assertEquals(1f,WeatherMotion.approach(0.9f,1,0.25f),0f);
        assertEquals(0f,WeatherMotion.approach(0,1,-1),0f);
    }
    @Test public void stormUsesShowersAndNeverFlashes(){
        WeatherMotion.Target t=WeatherMotion.target(95,0,100,100,270,0,0,3,false);
        assertEquals(1f,t.rain,0f);
        assertEquals(1f,t.night,0f);
        assertEquals(1f,t.wind,0.001f);
    }
}
