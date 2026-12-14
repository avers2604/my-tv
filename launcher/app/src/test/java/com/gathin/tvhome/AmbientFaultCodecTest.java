package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class AmbientFaultCodecTest {
    @Test public void roundTripAndMalformedData(){
        AmbientFaultCodec.Event[] events=new AmbientFaultCodec.Event[16];
        for(int i=0;i<16;i++)events[i]=new AmbientFaultCodec.Event(100+i,AmbientFaultHistory.Component.PHOTO_BASE,AmbientFaultHistory.Kind.RUNTIME);
        String data=AmbientFaultCodec.encode(events);
        AmbientFaultCodec.Event[] decoded=AmbientFaultCodec.decode(data);
        assertEquals(16,decoded.length);
        assertEquals(100,decoded[0].timestampMs);assertEquals(115,decoded[15].timestampMs);
        assertEquals(AmbientFaultHistory.Component.PHOTO_BASE,decoded[0].component);
        assertEquals(AmbientFaultHistory.Kind.RUNTIME,decoded[15].kind);
        for(String invalid:new String[]{data+"bad\n","1\n-1,PHOTO_BASE,RUNTIME\n","1\n1,PATH,RUNTIME\n",
            "1\n"+"1,PHOTO_BASE,RUNTIME\n".repeat(17),"2\n",null,"1\n9223372036854775808,SCENE,RUNTIME\n"})
            assertEquals(0,AmbientFaultCodec.decode(invalid).length);
    }
}
