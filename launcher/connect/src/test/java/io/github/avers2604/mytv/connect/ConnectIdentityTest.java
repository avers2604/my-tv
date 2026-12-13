package io.github.avers2604.mytv.connect;

import org.junit.Test;
import java.security.MessageDigest;
import static org.junit.Assert.*;

public class ConnectIdentityTest {
    @Test public void exactPinMatchesOnlyExpectedCertificateBytes() throws Exception {
        byte[] der = {1, 2, 3};
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(der);
        String hex = ConnectIdentity.hex(hash);
        assertTrue(ConnectIdentity.matches(hex, der));
        assertTrue(ConnectIdentity.matches(hex.replaceAll("(..)(?!$)", "$1:").toUpperCase(java.util.Locale.ROOT), der));
        assertFalse(ConnectIdentity.matches(hex, new byte[]{1, 2, 4}));
        assertFalse(ConnectIdentity.matches(hex, null));
    }
    @Test public void malformedPinsFailClosed() {
        for (String value : new String[]{null, "", "00", "sha256/abc", "aa:bb", "g".repeat(64), "0".repeat(64)+" "})
            assertNull(ConnectIdentity.parse(value));
        assertNull(ConnectIdentity.parse("00:"+"0".repeat(62)));
        assertFalse(ConnectIdentity.matches("", new byte[]{1}));
    }
}
