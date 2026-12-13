package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientFrameStatsTest {
    @Test public void reportsDrawCadenceAndCpuTimeSeparately(){
        AmbientFrameStats stats=new AmbientFrameStats();
        stats.record(100_000_000L,2_000_000L);
        stats.record(140_000_000L,4_000_000L);
        stats.record(180_000_000L,6_000_000L);
        AmbientFrameStats.Result r=stats.result();
        assertEquals(3,r.frames);
        assertEquals(25,r.drawsPerSecond,.001);
        assertEquals(4,r.meanMs,.001);
        assertEquals(6,r.p95Ms,.001);
    }
    @Test public void focusGapDoesNotPolluteCadence(){
        AmbientFrameStats s=new AmbientFrameStats();
        s.record(100_000_000L,2_000_000L);
        s.record(140_000_000L,2_000_000L);
        s.breakSequence();
        s.record(10_000_000_000L,2_000_000L);
        s.record(10_040_000_000L,2_000_000L);
        assertEquals(25,s.result().drawsPerSecond,.001);
    }
    @Test public void samplesAreBounded(){
        AmbientFrameStats s=new AmbientFrameStats();
        for(int i=0;i<1000;i++)s.record(i*40_000_000L,2_000_000L);
        assertEquals(600,s.result().frames);
        assertTrue(s.full());
    }
    @Test public void schedulerSubtractsCpuDrawTime(){
        assertEquals(33,AmbientFrameStats.delay(33,0));
        assertEquals(25,AmbientFrameStats.delay(33,8));
        assertEquals(1,AmbientFrameStats.delay(33,50));
        assertEquals(66,AmbientFrameStats.delay(66,-1));
    }
    @Test public void noSamplesDoNotProduceNan(){
        AmbientFrameStats.Result r=new AmbientFrameStats().result();
        assertEquals(0,r.frames);
        assertEquals(0,r.drawsPerSecond,0);
        assertEquals(0,r.meanMs,0);
    }
}
