package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class HomeStartupPolicyTest {
    @Test public void onlyRecentConfirmedIncompleteStartsCount(){
        long start=1_000_000L,now=start+15_000;
        assertEquals(1,HomeStartupPolicy.next(0,11,start,12,now,true,start+1000));
        assertEquals(2,HomeStartupPolicy.next(1,11,start,12,now,true,start+1000));
        assertTrue(HomeStartupPolicy.blocked(2));
        assertFalse(HomeStartupPolicy.blocked(1));
        assertEquals(0,HomeStartupPolicy.next(1,11,start,12,now,false,start+1000));
        assertEquals(0,HomeStartupPolicy.next(1,11,start,12,now,true,start-1));
        assertEquals(0,HomeStartupPolicy.next(1,11,start,12,now,true,now+1));
        assertEquals(0,HomeStartupPolicy.next(1,11,start,12,start+600_001,true,start+1000));
        assertEquals(1,HomeStartupPolicy.next(1,11,start,11,now,true,start+1000));
        assertEquals(0,HomeStartupPolicy.next(1,0,0,12,now,true,start+1000));
    }
}
