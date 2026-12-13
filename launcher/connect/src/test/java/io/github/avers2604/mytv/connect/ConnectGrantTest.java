package io.github.avers2604.mytv.connect;
import io.github.avers2604.mytv.protocol.ConnectGrant;
import java.security.SecureRandom;
import org.junit.Test;
import static org.junit.Assert.*;
public class ConnectGrantTest {
    @Test public void randomGrantsAndExactHashVerification(){
        SecureRandom random=new SecureRandom();
        String a=ConnectGrant.generate(random),b=ConnectGrant.generate(random);
        assertEquals(43,a.length());assertNotEquals(a,b);
        String digest=ConnectGrant.digest(a);
        assertTrue(ConnectGrant.validDigest(digest));assertTrue(ConnectGrant.matches(a,digest));
        assertFalse(ConnectGrant.matches(b,digest));assertFalse(ConnectGrant.matches("bad",digest));
        assertNull(ConnectGrant.digest(null));assertFalse(ConnectGrant.matches(a,"bad"));
    }
}
