package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PeriodicNoiseTest {
    @Test public void deterministicBoundedAndVarying(){
        PeriodicNoise a=new PeriodicNoise(928),b=new PeriodicNoise(928),c=new PeriodicNoise(929);
        boolean different=false, varying=false;
        for(int t=0;t<600;t+=7){
            float v=a.sample(t,17,.23);
            assertTrue(Float.isFinite(v)&&v>=-1f&&v<=1f);
            assertEquals(v,b.sample(t,17,.23),0f);
            different|=Math.abs(v-c.sample(t,17,.23))>.001f;
            varying|=Math.abs(v-a.sample(0,17,.23))>.001f;
        }
        assertTrue(different);assertTrue(varying);
    }
    @Test public void periodicAndContinuous(){
        PeriodicNoise n=new PeriodicNoise(7319);
        for(int cycles:new int[]{1,3,17,61,128}){
            assertEquals(n.sample(0,cycles,.45),n.sample(600,cycles,.45),0f);
            assertEquals(n.sample(17.5f,cycles,.45),n.sample(617.5f,cycles,.45),0f);
            assertEquals(n.sample(0,cycles,.45),n.sample(599.9999f,cycles,.45),.02f);
            assertEquals(n.sample(-.125f,cycles,.45),n.sample(599.875f,cycles,.45),.0001f);
        }
    }
    @Test public void invalidParametersAreNeutral(){
        PeriodicNoise n=new PeriodicNoise(1);
        assertEquals(0f,n.sample(Float.NaN,3,0),0f);
        assertEquals(0f,n.sample(0,0,0),0f);
        assertEquals(0f,n.sample(0,129,0),0f);
        assertEquals(0f,n.sample(0,3,Double.NaN),0f);
        assertEquals(0f,n.sample(0,3,Double.POSITIVE_INFINITY),0f);
    }
    @Test public void largeFiniteOffsetsRemainBounded(){
        PeriodicNoise n=new PeriodicNoise(1);
        float v=n.sample(1,3,Double.MAX_VALUE);
        assertTrue(Float.isFinite(v)&&v>=-1f&&v<=1f);
    }
}
