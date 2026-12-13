package io.github.avers2604.mytv.connect;

import org.junit.Test;
import static org.junit.Assert.*;

public class NativeRemoteHintTest {
    @Test public void acceptsCommonNativeServiceVariants() {
        assertTrue(NativeRemoteHint.accepts("_androidtvremote2._tcp.","Living room"));
        assertTrue(NativeRemoteHint.accepts("_ANDROIDTVREMOTE2._TCP","Google TV"));
        assertTrue(NativeRemoteHint.accepts("_androidtvremote2._tcp.local.","Android TV"));
        assertFalse(NativeRemoteHint.accepts("_mytvconnect._tcp.","My TV"));
        assertFalse(NativeRemoteHint.accepts("_googlecast._tcp.","Cast"));
        assertFalse(NativeRemoteHint.accepts(null,"TV"));
        assertFalse(NativeRemoteHint.accepts(NativeRemoteHint.TYPE," "));
        assertFalse(NativeRemoteHint.accepts(NativeRemoteHint.TYPE,"x".repeat(129)));
    }
    @Test public void stripsDisplayControls() {
        assertEquals("TV Room",NativeRemoteHint.label("TV\nRoom"));
    }
}
