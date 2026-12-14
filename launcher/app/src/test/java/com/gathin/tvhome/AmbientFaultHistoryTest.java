package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class AmbientFaultHistoryTest {
    @Test public void boundedHistoryStoresOnlyRecentEvents(){
        AmbientFaultHistory h=new AmbientFaultHistory();
        assertEquals(0,h.entries().length);
        for(int i=0;i<1000;i++)h.record(i,AmbientFaultHistory.Component.PHOTO_BASE,AmbientFaultHistory.Kind.RUNTIME);
        AmbientFaultHistory.Entry[] a=h.entries();
        assertEquals(16,a.length);assertEquals(984,a[0].timestampMs);assertEquals(999,a[15].timestampMs);
        a[0]=null;assertNotNull(h.entries()[0]);
        h.clear();assertEquals(0,h.entries().length);
    }
}
