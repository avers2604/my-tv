package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
public class ConnectProbeTest {
    @Test public void numericPrivateAddressOnly()throws Exception{
        assertEquals("192.168.1.5",ConnectProbe.privateAddress("192.168.1.5").getHostAddress());
        for(String s:new String[]{"localhost","8.8.8.8","127.0.0.1","192.168.1.256","::1","example.com"}){
            try{ConnectProbe.privateAddress(s);fail(s);}catch(IllegalArgumentException expected){}
        }
    }
    @Test public void invalidPinAndEmptyChainRejected()throws Exception{
        try{ConnectProbe.trust("bad");fail();}catch(IllegalArgumentException expected){}
        try{ConnectProbe.trust("0".repeat(64)).checkServerTrusted(null,"EC");fail();}
        catch(java.security.cert.CertificateException expected){}
    }
}
