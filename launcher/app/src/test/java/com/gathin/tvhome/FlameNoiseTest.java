package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class FlameNoiseTest {
    @Test public void fixedSeedAndBoundedSamples(){
        FlameNoise first=new FlameNoise(129),second=new FlameNoise(129),other=new FlameNoise(130);
        boolean different=false, varies=false;
        float start=first.sample(0,0);
        for(int flame=0;flame<9;flame++){
            for(int t=0;t<600;t+=7){
                float a=first.sample(t,flame);
                assertTrue(Float.isFinite(a)&&a>=-1f&&a<=1f);
                assertEquals(a,second.sample(t,flame),0f);
                different|=Math.abs(a-other.sample(t,flame))>.001f;
                varies|=Math.abs(a-start)>.001f;
            }
        }
        assertTrue(different);
        assertTrue(varies);
    }
    @Test public void closesThe600SecondLoopWithoutJump(){
        FlameNoise noise=new FlameNoise(129);
        for(int flame=0;flame<9;flame++){
            assertEquals(noise.sample(0,flame),noise.sample(600,flame),0f);
            assertEquals(noise.sample(13.5f,flame),noise.sample(613.5f,flame),0f);
            assertEquals(noise.sample(0,flame),noise.sample(599.9999f,flame),.01f);
        }
    }
    @Test public void invalidPhaseIsNeutral(){
        FlameNoise noise=new FlameNoise(129);
        assertEquals(0f,noise.sample(Float.NaN,0),0f);
        assertEquals(0f,noise.sample(Float.POSITIVE_INFINITY,0),0f);
        assertEquals(0f,noise.sample(1,-1),0f);
        assertEquals(0f,noise.sample(1,9),0f);
    }
}
