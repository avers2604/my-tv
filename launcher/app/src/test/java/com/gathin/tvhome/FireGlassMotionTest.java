package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class FireGlassMotionTest {
    @Test public void flameHeightAndBendStayBoundedForEntireLoop(){
        for(int i=0;i<1000;i++){
            float phase=i*.6f;
            float height=FireGlassMotion.flameHeight(phase,3,1.2f,.4f);
            assertTrue(height>=.2f&&height<=.8f);
            assertTrue(Math.abs(FireGlassMotion.flameBend(phase,3,.4f))<=.6f);
        }
    }
    @Test public void flameLoopReturnsToSameShape(){
        assertEquals(FireGlassMotion.flameHeight(0,3,1.2f,.4f),FireGlassMotion.flameHeight(600,3,1.2f,.4f),.0001f);
        assertEquals(FireGlassMotion.flameBend(0,3,.4f),FireGlassMotion.flameBend(600,3,.4f),.0001f);
    }
    @Test public void dropsFadeAtLifecycleEdgesAndDryWeather(){
        assertEquals(0f,FireGlassMotion.dropAlpha(0,.5f,0),0f);
        assertEquals(0f,FireGlassMotion.dropAlpha(1,0,0),0f);
        assertEquals(0f,FireGlassMotion.dropAlpha(1,1,0),0f);
        assertTrue(FireGlassMotion.dropAlpha(.5f,.5f,0)>0);
        assertEquals(0f,FireGlassMotion.dropAlpha(.5f,.5f,1),0f);
    }
    @Test public void dropOpacityChangesContinuouslyWithRain(){
        float a=FireGlassMotion.dropAlpha(.5f,.5f,.55f);
        float b=FireGlassMotion.dropAlpha(.51f,.5f,.55f);
        assertTrue(b>a);
        assertTrue(b-a<.1f);
    }
}
