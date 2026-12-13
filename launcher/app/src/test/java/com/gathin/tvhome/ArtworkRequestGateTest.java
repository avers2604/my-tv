package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class ArtworkRequestGateTest {
    @Test public void onlyLatestTicketCanPublish(){
        ArtworkRequestGate gate=new ArtworkRequestGate();
        long first=gate.request("app/a");
        long second=gate.request("app/b");
        long third=gate.request("app/a");
        assertFalse(gate.current(first));
        assertFalse(gate.current(second));
        assertTrue(gate.current(third));
        assertTrue(gate.requested("app/a"));
        assertFalse(gate.requested("app/b"));
    }
    @Test public void hideOrReloadRejectsPendingWorkEvenForSameApp(){
        ArtworkRequestGate gate=new ArtworkRequestGate();
        long first=gate.request("app/a");
        gate.invalidate();
        assertFalse(gate.current(first));
        assertFalse(gate.requested("app/a"));
        long second=gate.request("app/a");
        assertTrue(gate.current(second));
        assertFalse(gate.current(first));
    }
    @Test public void noRequestIsCurrentInitially(){
        ArtworkRequestGate gate=new ArtworkRequestGate();
        assertFalse(gate.current(0));
        assertFalse(gate.requested(null));
    }
}
