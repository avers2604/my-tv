package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoBackendStatsTest {
    @Test public void authoredAndProceduralWorkAreNotConfused(){
        PhotoBackendStats s=new PhotoBackendStats();
        s.record(PhotoBackendStats.Kind.AUTHORED,113,0,false);
        s.record(PhotoBackendStats.Kind.PROCEDURAL,113,113,true);
        s.record(PhotoBackendStats.Kind.PROCEDURAL,113,20,true);
        s.record(PhotoBackendStats.Kind.SKY,8,0,true);
        s.recovery();
        assertEquals(" authored=1/113/0/0 procedural=2/226/133/2 sky=1/8/0/1 gradeRecovery=1",s.summary());
    }
    @Test public void invalidCountsAreRejectedWithoutMutation(){
        PhotoBackendStats s=new PhotoBackendStats();
        String empty=s.summary();
        s.record(PhotoBackendStats.Kind.AUTHORED,8,1,false);
        s.record(PhotoBackendStats.Kind.SKY,8,9,true);
        s.record(PhotoBackendStats.Kind.PROCEDURAL,0,0,true);
        s.record(PhotoBackendStats.Kind.SKY,8,1,false);
        s.record(PhotoBackendStats.Kind.SKY,9,0,true);
        assertEquals(empty,s.summary());
    }
    @Test public void diagnosticsAreOptIn(){
        PhotoLoadTicket off=new PhotoLoadTicket();
        off.recordBackend(PhotoBackendStats.Kind.SKY,8,8,true);
        off.recordGradeRecovery();
        assertNull(off.timingSummary(true));
        PhotoLoadTicket on=new PhotoLoadTicket(true);
        on.recordBackend(PhotoBackendStats.Kind.SKY,8,8,true);
        assertTrue(on.timingSummary(true).contains("sky=1/8/8/1"));
    }
}
