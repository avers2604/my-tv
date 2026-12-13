package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
public class RemoteWidgetTargetTest {
    @Test public void bindingRequiresExactPinAndNonce(){
        String pin="ab".repeat(32);
        RemoteWidgetTarget t=RemoteWidgetTarget.of("192.168.1.4",pin);
        assertNotNull(t);
        assertTrue(t.matches(t.nonce,pin.toUpperCase(java.util.Locale.ROOT)));
        assertFalse(t.matches(t.nonce,"cd".repeat(32)));
        assertFalse(t.matches("old",pin));
        assertFalse(t.matches(t.nonce,null));
        assertEquals(t.encode(),RemoteWidgetTarget.decode(t.encode()).encode());
        assertFalse(RemoteWidgetTarget.of(t.address,pin).matches(t.nonce,pin));
    }
    @Test public void rejectsUnsafeEndpointAndAction(){
        assertNull(RemoteWidgetTarget.of("8.8.8.8","ab".repeat(32)));
        assertNull(RemoteWidgetTarget.of("192.168.01.4","ab".repeat(32)));
        assertNull(RemoteWidgetTarget.of("192.168.1.4","bad"));
        assertNull(RemoteWidgetTarget.Action.parse("POWER"));
        assertNull(RemoteWidgetTarget.Action.parse("app:com.test.app"));
        assertEquals(RemoteWidgetTarget.Action.MUTE,RemoteWidgetTarget.Action.parse("MUTE"));
    }
}
