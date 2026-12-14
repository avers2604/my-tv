package com.gathin.tvhome;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class RollbackEnvelopeTest {
    @Test public void rejectsEverySingleByteCorruptionAndTruncation() throws Exception{
        byte[] raw="{\"format\":1,\"city\":\"Петербург\"}".getBytes(StandardCharsets.UTF_8);
        byte[] packet=RollbackEnvelope.seal(raw);
        assertArrayEquals(raw,RollbackEnvelope.open(new ByteArrayInputStream(packet)));
        for(int i=0;i<packet.length;i++){
            byte[] changed=packet.clone();changed[i]^=1;reject(changed);
            reject(Arrays.copyOf(packet,i));
        }
        reject(Arrays.copyOf(packet,packet.length+1));reject(raw);
    }
    @Test public void enforcesPayloadLimit()throws Exception{
        byte[] raw=new byte[RollbackEnvelope.MAX_PAYLOAD];
        assertArrayEquals(raw,RollbackEnvelope.open(new ByteArrayInputStream(RollbackEnvelope.seal(raw))));
        reject(new byte[20000]);
        try{RollbackEnvelope.seal(new byte[RollbackEnvelope.MAX_PAYLOAD+1]);fail();}
        catch(IOException expected){}
    }
    private static void reject(byte[] packet)throws Exception{
        try{RollbackEnvelope.open(new ByteArrayInputStream(packet));fail("invalid snapshot");}
        catch(IOException expected){}
    }
}
