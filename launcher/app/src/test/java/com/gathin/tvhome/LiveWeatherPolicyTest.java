package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class LiveWeatherPolicyTest {
    @Test public void mapsOnlyKnownWeatherCodes(){
        assertEquals(LiveWeatherPolicy.Kind.CLEAR,LiveWeatherPolicy.kind(0));
        assertEquals(LiveWeatherPolicy.Kind.CLOUD,LiveWeatherPolicy.kind(3));
        assertEquals(LiveWeatherPolicy.Kind.FOG,LiveWeatherPolicy.kind(48));
        assertEquals(LiveWeatherPolicy.Kind.RAIN,LiveWeatherPolicy.kind(57));
        assertEquals(LiveWeatherPolicy.Kind.RAIN,LiveWeatherPolicy.kind(66));
        assertEquals(LiveWeatherPolicy.Kind.RAIN,LiveWeatherPolicy.kind(82));
        assertEquals(LiveWeatherPolicy.Kind.SNOW,LiveWeatherPolicy.kind(77));
        assertEquals(LiveWeatherPolicy.Kind.SNOW,LiveWeatherPolicy.kind(86));
        assertEquals(LiveWeatherPolicy.Kind.STORM,LiveWeatherPolicy.kind(99));
        assertEquals(LiveWeatherPolicy.Kind.NEUTRAL,LiveWeatherPolicy.kind(52));
        assertEquals(LiveWeatherPolicy.Kind.NEUTRAL,LiveWeatherPolicy.kind(-1));
    }
    @Test public void rejectsOldFutureOrMissingReadings(){
        long now=10_000_000L;
        assertTrue(LiveWeatherPolicy.fresh(now,now));
        assertTrue(LiveWeatherPolicy.fresh(now-5_400_000L,now));
        assertFalse(LiveWeatherPolicy.fresh(now-5_400_001L,now));
        assertFalse(LiveWeatherPolicy.fresh(now+1,now));
        assertFalse(LiveWeatherPolicy.fresh(0,now));
    }
    @Test public void unknownDayFlagUsesLocalFallback(){
        assertTrue(LiveWeatherPolicy.night(0,false));
        assertFalse(LiveWeatherPolicy.night(1,true));
        assertTrue(LiveWeatherPolicy.night(-1,true));
    }
    @Test public void reducedCadenceOnlyOnWeakHardware(){
        assertEquals(33,LiveWeatherPolicy.frameMs(false));
        assertEquals(66,LiveWeatherPolicy.frameMs(true));
        assertTrue(LiveWeatherPolicy.particles(false)>LiveWeatherPolicy.particles(true));
    }
}
