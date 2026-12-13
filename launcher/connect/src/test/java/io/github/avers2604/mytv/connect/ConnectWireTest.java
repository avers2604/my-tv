package io.github.avers2604.mytv.connect;

import io.github.avers2604.mytv.protocol.ConnectWire;
import org.junit.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class ConnectWireTest {
    private final String token = "A".repeat(43);
    @Test public void exactPairAndVolumeFrames() {
        assertEquals("012345", ConnectWire.pairingCode("PAIR 012345"));
        assertNull(ConnectWire.pairingCode("PAIR 123456 extra"));
        ConnectWire.Command c = ConnectWire.command("CMD 1 " + token + " mytv:volume_up");
        assertNotNull(c); assertEquals(1L,c.sequence); assertEquals(token,c.token);
        assertNull(ConnectWire.command("CMD 0 " + token + " mytv:mute"));
        assertNull(ConnectWire.command("CMD 9999999999999999999 " + token + " mytv:mute"));
        assertNull(ConnectWire.command("CMD 2 " + token + " mytv:tricolor"));
        assertNull(ConnectWire.command("CMD 2 " + token + " action:evil"));
        assertNull(ConnectWire.command("CMD 2 x mytv:mute"));
    }
    @Test public void tricolorHasSeparateArgumentFreeFrame(){
        ConnectWire.Command c=ConnectWire.tricolorCommand("TRICOLOR 12 "+token);
        assertNotNull(c);assertEquals(12L,c.sequence);assertEquals(token,c.token);
        assertEquals("mytv:tricolor",c.action);
        assertNull(ConnectWire.command("CMD 12 "+token+" mytv:tricolor"));
        assertNull(ConnectWire.tricolorCommand("TRICOLOR 12 "+token+" HDMI2"));
        assertNull(ConnectWire.tricolorCommand("TRICOLOR 0 "+token));
        assertNull(ConnectWire.tricolorCommand("TRICOLOR 9999999999999999999 "+token));
        assertNull(ConnectWire.tricolorCommand("TRICOLOR 12 bad"));
        assertNull(ConnectWire.tricolorCommand("TRICOLOR 12 "+token+" intent://x"));
        assertNull(ConnectWire.tricolorCommand("tricolor 12 "+token));
    }
    @Test public void frameBoundsAndEof() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConnectWire.write(out,"OK");
        assertEquals("OK",ConnectWire.read(new ByteArrayInputStream(out.toByteArray())));
        assertNull(ConnectWire.read(new ByteArrayInputStream(new byte[0])));
        for(String invalid:new String[]{"a".repeat(129)+"\n","OK\r\n","partial"}) {
            try { ConnectWire.read(new ByteArrayInputStream(invalid.getBytes(StandardCharsets.US_ASCII))); fail(); }
            catch(IOException expected) {}
        }
    }
}
