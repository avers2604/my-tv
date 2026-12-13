package io.github.avers2604.mytv.connect;

import java.io.IOException;
import org.junit.Test;
import static org.junit.Assert.*;
import remote.Remotemessage.*;

public class NativeExtendedKeysTest {
    @Test public void swipeIsSingleDirectionalKeyOrTap(){
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_RIGHT,NativeSwipe.key(50,5,20,false));
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_LEFT,NativeSwipe.key(-50,5,20,false));
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_UP,NativeSwipe.key(5,-50,20,false));
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_DOWN,NativeSwipe.key(5,50,20,false));
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_CENTER,NativeSwipe.key(2,3,20,true));
        assertNull(NativeSwipe.key(2,3,20,false));
        assertNull(NativeSwipe.key(50,50,20,false));
        assertNull(NativeSwipe.key(Float.NaN,0,20,true));
    }
    @Test public void extendedKeysAndLongPressStayAllowlisted()throws Exception{
        NativeRemoteProtocol p=new NativeRemoteProtocol();
        p.handle(RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder().setCode1(1|2|32|64)).build());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder()).build());
        assertTrue(p.supports(RemoteKeyCode.KEYCODE_9));
        assertTrue(p.supports(RemoteKeyCode.KEYCODE_TV_INPUT));
        assertTrue(p.supports(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_1));
        assertTrue(p.supports(RemoteKeyCode.KEYCODE_CHANNEL_UP));
        assertEquals(RemoteDirection.START_LONG,p.key(RemoteKeyCode.KEYCODE_DPAD_UP,RemoteDirection.START_LONG).getRemoteKeyInject().getDirection());
        assertEquals(RemoteDirection.END_LONG,p.key(RemoteKeyCode.KEYCODE_VOLUME_UP,RemoteDirection.END_LONG).getRemoteKeyInject().getDirection());
        assertFalse(p.supportsHold(RemoteKeyCode.KEYCODE_POWER));
        assertFalse(p.supportsHold(RemoteKeyCode.KEYCODE_TV_INPUT));
        try{p.key(RemoteKeyCode.KEYCODE_POWER,RemoteDirection.START_LONG);fail();}catch(IOException expected){}
        try{p.key(RemoteKeyCode.KEYCODE_DPAD_UP,RemoteDirection.UNKNOWN_DIRECTION);fail();}catch(IOException expected){}
        assertFalse(p.supports(RemoteKeyCode.KEYCODE_UNKNOWN));
    }
}
