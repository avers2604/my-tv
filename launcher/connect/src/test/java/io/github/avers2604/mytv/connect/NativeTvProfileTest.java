package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
import remote.Remotemessage.RemoteKeyCode;
public class NativeTvProfileTest {
    @Test public void namedProfilesRoundTripWithTypedShortcuts(){
        NativeTvProfile p=NativeTvProfile.of("Гостиная",NativeTvProfile.Shortcut.HDMI2,NativeTvProfile.Shortcut.MUTE,NativeTvProfile.Shortcut.NONE);
        assertEquals("Гостиная",NativeTvProfile.decode(p.encode()).name);
        assertEquals(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_2,NativeTvProfile.decode(p.encode()).first.key);
        assertNull(NativeTvProfile.decode(p.encode()).third.key);
    }
    @Test public void invalidRecordsDoNotCreateCommands(){
        assertNull(NativeTvProfile.of("bad|name",NativeTvProfile.Shortcut.NONE,NativeTvProfile.Shortcut.NONE,NativeTvProfile.Shortcut.NONE));
        assertNull(NativeTvProfile.Shortcut.parse("POWER"));
        assertNull(NativeTvProfile.Shortcut.parse("intent://x"));
        assertEquals(NativeTvProfile.Shortcut.NONE,NativeTvProfile.decode("TV|POWER|MUTE|HOME").first);
        assertEquals("",NativeTvProfile.decode(null).name);
    }
}
