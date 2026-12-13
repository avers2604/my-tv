package io.github.avers2604.mytv.connect;

import java.io.*;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import com.google.polo.wire.protobuf.PoloProto;
import org.junit.Test;
import static org.junit.Assert.*;

public class NativeRemoteProtocolTest {
    @Test public void framesRoundTripAndRejectInvalidLengths()throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] payload=new byte[300];payload[299]=42;
        NativeRemoteFrame.write(out,payload);
        ByteArrayInputStream in=new ByteArrayInputStream(out.toByteArray());
        assertArrayEquals(payload,NativeRemoteFrame.read(in));
        assertNull(NativeRemoteFrame.read(in));
        for(byte[] malformed:new byte[][]{{0},{(byte)128,0},{(byte)255,(byte)255,127},{2,1},{(byte)128}}){
            try{NativeRemoteFrame.read(new ByteArrayInputStream(malformed));fail();}
            catch(IOException expected){}
        }
    }
    @Test public void pairingUsesUnsignedBigEndianRsaParameters()throws Exception{
        byte[] actual=NativePairingSecret.compute(new BigInteger("80ff",16),BigInteger.valueOf(65537),
            new BigInteger("9001",16),BigInteger.valueOf(65537),"171234");
        assertArrayEquals(ConnectIdentity.parse("1784da8db151b040cd637c97d1240baf2583668a8ba1cb48097a5f3ff73578a3"),actual);
        try{NativePairingSecret.compute(new BigInteger("80ff",16),BigInteger.valueOf(65537),
            new BigInteger("9001",16),BigInteger.valueOf(65537),"001234");fail();}
        catch(GeneralSecurityException expected){}
    }
    @Test public void pairingStartEmitsOrderedProtocolMessages()throws Exception{
        ByteArrayOutputStream incoming=new ByteArrayOutputStream();
        PoloProto.OuterMessage.Builder b=PoloProto.OuterMessage.newBuilder().setProtocolVersion(2)
            .setStatus(PoloProto.OuterMessage.Status.STATUS_OK);
        NativeRemoteFrame.write(incoming,b.setPairingRequestAck(PoloProto.PairingRequestAck.newBuilder()).build().toByteArray());
        b.clearPairingRequestAck();
        NativeRemoteFrame.write(incoming,b.setOptions(PoloProto.Options.newBuilder()).build().toByteArray());
        b.clearOptions();
        NativeRemoteFrame.write(incoming,b.setConfigurationAck(PoloProto.ConfigurationAck.newBuilder()).build().toByteArray());
        ByteArrayOutputStream outgoing=new ByteArrayOutputStream();
        NativePairingExchange exchange=new NativePairingExchange(new ByteArrayInputStream(incoming.toByteArray()),outgoing);
        exchange.begin();
        assertFalse(exchange.complete());
        ByteArrayInputStream frames=new ByteArrayInputStream(outgoing.toByteArray());
        assertTrue(PoloProto.OuterMessage.parseFrom(NativeRemoteFrame.read(frames)).hasPairingRequest());
        assertTrue(PoloProto.OuterMessage.parseFrom(NativeRemoteFrame.read(frames)).hasOptions());
        assertTrue(PoloProto.OuterMessage.parseFrom(NativeRemoteFrame.read(frames)).hasConfiguration());
        assertNull(NativeRemoteFrame.read(frames));
        try{exchange.begin();fail();}catch(IOException expected){}
    }
}
