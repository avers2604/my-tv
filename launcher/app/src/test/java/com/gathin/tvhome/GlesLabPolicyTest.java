package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class GlesLabPolicyTest {
    @Test public void gatesUnsupportedAndWeakDevices(){
        assertTrue(GlesLabPolicy.eligible(0x20000,false,true));
        assertTrue(GlesLabPolicy.eligible(0x30000,false,true));
        assertFalse(GlesLabPolicy.eligible(0x10000,false,true));
        assertFalse(GlesLabPolicy.eligible(0x30000,true,true));
        assertFalse(GlesLabPolicy.eligible(0x30000,false,false));
    }
    @Test public void boundsExperimentalSurfaceWithoutUpscaling(){
        assertArrayEquals(new int[]{1920,1080},GlesLabPolicy.size(3840,2160));
        assertArrayEquals(new int[]{1280,720},GlesLabPolicy.size(1280,720));
        assertArrayEquals(new int[]{1,1},GlesLabPolicy.size(0,0));
        assertArrayEquals(new int[]{540,1080},GlesLabPolicy.size(1000,2000));
    }
    @Test public void phaseClampsLongGapsAndWraps(){
        assertEquals(.1f,GlesLabPolicy.phase(0,10000),.0001f);
        assertEquals(12f,GlesLabPolicy.phase(12,-5),0f);
        assertEquals(.09f,GlesLabPolicy.phase(599.99f,100),.0002f);
        assertEquals(0f,GlesLabPolicy.phase(Float.NaN,0),0f);
    }
}
