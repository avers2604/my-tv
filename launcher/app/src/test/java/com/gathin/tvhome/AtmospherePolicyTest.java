package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AtmospherePolicyTest {
    @Test public void sunlightRespondsToCloudFogAndNight(){
        assertEquals(1f,AtmospherePolicy.sunlight(0,0,0),0f);
        assertEquals(0f,AtmospherePolicy.sunlight(0,0,1),0f);
        assertEquals(0f,AtmospherePolicy.sunlight(1,0,0),0f);
        assertEquals(0f,AtmospherePolicy.sunlight(0,1,0),0f);
        assertTrue(AtmospherePolicy.sunlight(.2f,.1f,0)>AtmospherePolicy.sunlight(.6f,.1f,0));
    }
    @Test public void windAndRainIncreaseWaterRoughness(){
        assertEquals(AtmospherePolicy.roughness(-.7f,.4f),AtmospherePolicy.roughness(.7f,.4f),0f);
        assertTrue(AtmospherePolicy.roughness(1,0)>AtmospherePolicy.roughness(0,0));
        assertTrue(AtmospherePolicy.roughness(0,1)>AtmospherePolicy.roughness(0,0));
        assertEquals(1f,AtmospherePolicy.roughness(5,5),0f);
    }
    @Test public void ripplesRepeatWithoutPhaseJump(){
        assertEquals(AtmospherePolicy.wave(0,9,.7f),AtmospherePolicy.wave(600,9,.7f),.0001f);
        for(int i=0;i<100;i++)assertTrue(Math.abs(AtmospherePolicy.wave(i*6,9,.7f))<=1f);
    }
    @Test public void lowRamBudgetsAreSmaller(){
        assertEquals(12,AtmospherePolicy.ripples(true));
        assertEquals(36,AtmospherePolicy.ripples(false));
        assertEquals(1,AtmospherePolicy.cloudPuffs(true));
        assertEquals(3,AtmospherePolicy.cloudPuffs(false));
    }
    @Test public void reflectionStrengthFallsWithRoughness(){
        assertTrue(AtmospherePolicy.reflectionAlpha(0,0)<AtmospherePolicy.reflectionAlpha(1,0));
        assertTrue(AtmospherePolicy.reflectionAlpha(0,0)<AtmospherePolicy.reflectionAlpha(0,1));
    }
}
