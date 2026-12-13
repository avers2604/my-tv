package io.github.avers2604.mytv.connect;

import io.github.avers2604.mytv.protocol.ConnectQr;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectQrTest {
    private final String pin = "ab".repeat(32);
    @Test public void roundTripsCanonicalEndpoint() {
        ConnectQr result = ConnectQr.parse(ConnectQr.encode("192.168.1.5", 43210, pin.toUpperCase(java.util.Locale.ROOT)));
        assertNotNull(result);
        assertEquals("192.168.1.5", result.address);
        assertEquals(43210, result.port);
        assertEquals(pin, result.fingerprint);
    }
    @Test public void rejectsUntrustedOrMalformedInput() {
        for (String invalid : new String[]{null, "", "https://example.com", "mytv-connect:2|192.168.1.5|43210|"+pin,
                "mytv-connect:1|8.8.8.8|43210|"+pin, "mytv-connect:1|192.168.01.5|43210|"+pin,
                "mytv-connect:1|127.0.0.1|43210|"+pin, "mytv-connect:1|192.168.1.5|80|"+pin,
                "mytv-connect:1|192.168.1.5|65536|"+pin, "mytv-connect:1|192.168.1.5|43210|"+pin+"|token",
                "mytv-connect:1|192.168.1.5|43210|bad", "mytv-connect:1|192.168.1.5|43210|"+pin+"\n"})
            assertNull(invalid, ConnectQr.parse(invalid));
    }
}
