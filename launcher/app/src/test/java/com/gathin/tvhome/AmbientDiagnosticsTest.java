package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientDiagnosticsTest {
    @Test public void longRunKeepsCountingBeyondLegacy600Frames(){
        AmbientDiagnostics d=new AmbientDiagnostics();
        d.memory(100,50,1000,0,false,false);
        d.frame(0,0,10_000_000,0,33,"lake");
        for(int i=1;i<=36000;i++)d.frame(i*33L,33,10_000_000,0,33,"lake");
        d.breakSequence();
        d.frame(2_000_000,0,30_000_000,3,100,"window");
        d.frame(2_000_100,100,30_000_000,3,100,"window");
        d.memory(150,90,800,3,true,true);
        d.memory(110,60,900,0,false,false);
        AmbientDiagnostics.Result r=d.result();
        assertEquals(36003,r.frames);assertEquals(36001,r.intervals);
        assertEquals(1,r.sceneChanges);assertEquals(1,r.changes);
        assertEquals(36001,r.tierFrames[0]);assertEquals(2,r.tierFrames[3]);
        assertEquals(150,r.peakJavaKiB);assertEquals(90,r.peakNativeKiB);
        assertEquals(100,r.firstJavaKiB);assertEquals(110,r.lastJavaKiB);
        assertEquals(800,r.minAvailableKiB);assertEquals(3,r.maxThermal);
        assertEquals(1,r.saverSamples);assertEquals(1,r.lowMemorySamples);
        assertEquals(36000*33L+100,r.activeMs);assertEquals(10,r.p95UpperMs());
        assertTrue(r.transitions[0].contains("0->3"));
    }
    @Test public void historyIsBoundedAndDiscontinuitiesExcluded(){
        AmbientDiagnostics d=new AmbientDiagnostics();
        for(int i=0;i<1000;i++)d.frame(i*100L,100,1_000_000,i%5,100,"window");
        AmbientDiagnostics.Result r=d.result();
        assertEquals(32,r.transitions.length);assertEquals(999,r.changes);
        d.frame(200_000,1000,1_000_000,0,33,"window");
        assertEquals(r.intervals,d.result().intervals);
        assertEquals(1,d.result().stallIntervals);assertEquals(1000,d.result().stallMs);
        d.breakSequence();d.frame(200_033,33,1_000_000,0,33,"window");
        assertEquals(r.intervals,d.result().intervals);
    }
    @Test public void emptyAndUnknownMemoryAreNotReportedAsZero(){
        AmbientDiagnostics d=new AmbientDiagnostics();
        d.memory(-1,-1,-1,-1,false,false);
        assertEquals(-1,d.result().peakNativeKiB);assertEquals(-1,d.result().maxThermal);
        assertEquals(0,d.result().drawsPerSecond(),0);
    }
}
