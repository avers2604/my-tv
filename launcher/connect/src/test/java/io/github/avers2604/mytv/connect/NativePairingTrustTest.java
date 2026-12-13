package io.github.avers2604.mytv.connect;
import org.junit.Test;
import java.security.cert.CertificateException;
import static org.junit.Assert.*;
public class NativePairingTrustTest {
    @Test public void rejectsInvalidPinAndMissingPeer()throws Exception{
        try{new NativePairingTrust("bad");fail();}catch(IllegalArgumentException expected){}
        NativePairingTrust trust=new NativePairingTrust(null);
        try{trust.checkServerTrusted(null,"RSA");fail();}catch(CertificateException expected){}
        try{trust.candidate();fail();}catch(CertificateException expected){}
        try{trust.checkClientTrusted(null,"RSA");fail();}catch(CertificateException expected){}
        assertEquals(0,trust.getAcceptedIssuers().length);
    }
}
