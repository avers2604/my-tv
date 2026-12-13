package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AquariumMotionTest {
    @Test public void fishMoveBeyondScreenBeforeWrapping(){
        assertEquals(-.2f,AquariumMotion.travel(0,true),.0001f);
        assertEquals(1.2f,AquariumMotion.travel(1,true),.0001f);
        assertEquals(1.2f,AquariumMotion.travel(0,false),.0001f);
        assertEquals(-.2f,AquariumMotion.travel(1,false),.0001f);
    }
    @Test public void tailAndDepthRemainBounded(){
        for(int i=0;i<1000;i++){
            float phase=i*.6f;
            assertTrue(Math.abs(AquariumMotion.tail(phase,3,.4f))<=.45f);
            float depth=AquariumMotion.depth(phase,3,.5f);
            assertTrue(depth>=.08f&&depth<=.78f);
        }
    }
    @Test public void motionLoopsContinuously(){
        assertEquals(AquariumMotion.tail(0,3,.4f),AquariumMotion.tail(600,3,.4f),.0001f);
        assertEquals(AquariumMotion.depth(0,3,.5f),AquariumMotion.depth(600,3,.5f),.0001f);
    }
    @Test public void onlyWeakProfileReducesDetail(){
        assertEquals(5,AquariumMotion.fish(true));
        assertEquals(12,AquariumMotion.fish(false));
        assertEquals(8,AquariumMotion.caustics(true));
        assertEquals(28,AquariumMotion.caustics(false));
    }
}
