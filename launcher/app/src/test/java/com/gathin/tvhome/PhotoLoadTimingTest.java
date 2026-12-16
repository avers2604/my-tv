package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoLoadTimingTest {
    @Test public void totalsAndCountsAreDeterministic(){
        PhotoLoadTiming t=new PhotoLoadTiming(1_000_000L);
        t.record(PhotoLoadTiming.Stage.MASTER,2_000_000L);
        t.record(PhotoLoadTiming.Stage.MASTER,3_000_000L);
        t.record(PhotoLoadTiming.Stage.DECODE,1_000_000L);
        t.record(PhotoLoadTiming.Stage.DECODE,-1);
        String s=t.summary(11_000_000L,true,false);
        assertTrue(s.startsWith("outcome=prepared totalMs=10.0"));
        assertTrue(s.contains("MASTERMs=5.0 calls=2"));
        assertTrue(s.contains("DECODEMs=1.0 calls=1"));
        assertTrue(s.contains("PATCHMs=0.0 calls=0"));
        assertTrue(t.summary(11_000_000L,false,false).startsWith("outcome=unavailable"));
        assertTrue(t.summary(11_000_000L,true,true).startsWith("outcome=cancelled"));
    }
    @Test public void ticketIsOptInAndCancellationIsPreserved(){
        PhotoLoadTicket off=new PhotoLoadTicket();
        assertEquals(0,off.startStage());
        off.finishStage(PhotoLoadTiming.Stage.GRADE,0);
        assertNull(off.timingSummary(true));
        PhotoLoadTicket on=new PhotoLoadTicket(true);
        long start=on.startStage();
        on.finishStage(PhotoLoadTiming.Stage.GRADE,start);
        assertTrue(on.timingSummary(true).contains(" calls=1"));
        on.cancel();
        assertTrue(on.timingSummary(true).startsWith("outcome=cancelled"));
        try{on.check();fail("cancelled");}catch(java.util.concurrent.CancellationException expected){}
    }
}
