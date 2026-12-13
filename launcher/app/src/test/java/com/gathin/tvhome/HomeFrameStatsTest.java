package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class HomeFrameStatsTest {
    @Test public void aggregatesUiDurationAndLibraryJankSeparately(){
        HomeFrameStats stats=new HomeFrameStats();
        stats.record(10_000_000L,false);
        stats.record(20_000_000L,true);
        stats.record(30_000_000L,false);
        HomeFrameStats.Result r=stats.finish();
        assertEquals(3,r.frames);assertEquals(1,r.jank);
        assertEquals(20,r.meanMs,.0001);assertEquals(30,r.p95Ms,.0001);
    }
    @Test public void boundedAndStopped(){
        HomeFrameStats stats=new HomeFrameStats();
        for(int i=0;i<HomeFrameStats.LIMIT+10;i++)stats.record(1_000_000L,true);
        HomeFrameStats.Result result=stats.finish();
        assertEquals(HomeFrameStats.LIMIT,result.frames);assertEquals(result.frames,result.jank);
        stats.record(100_000_000L,false);
        assertEquals(result.frames,stats.finish().frames);
        assertEquals(1,result.p95Ms,.0001);
    }
    @Test public void rejectsInvalidSamplesAndHandlesEmpty(){
        HomeFrameStats stats=new HomeFrameStats();
        stats.record(-1,true);stats.record(Long.MAX_VALUE,true);
        HomeFrameStats.Result r=stats.finish();
        assertEquals(0,r.frames);assertEquals(0,r.jank);assertEquals(0,r.meanMs,0);
    }
}
