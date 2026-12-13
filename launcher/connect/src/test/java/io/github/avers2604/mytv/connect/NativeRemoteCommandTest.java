package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
import remote.Remotemessage.*;
import java.io.IOException;

public class NativeRemoteCommandTest {
    @Test public void gatesKeysUntilReadyAndIntersectsFeatures()throws Exception{
        NativeRemoteProtocol p=new NativeRemoteProtocol();
        assertFalse(p.supports(RemoteKeyCode.KEYCODE_DPAD_CENTER));
        RemoteMessage response=p.handle(RemoteMessage.newBuilder().setRemoteConfigure(
            RemoteConfigure.newBuilder().setCode1(1|2|32|512)).build());
        assertEquals(547,response.getRemoteConfigure().getCode1());
        assertFalse(p.ready());
        assertEquals(547,p.handle(RemoteMessage.newBuilder().setRemoteSetActive(
            RemoteSetActive.newBuilder()).build()).getRemoteSetActive().getActive());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder().setStarted(true)).build());
        assertTrue(p.ready());
        assertFalse(p.supports(RemoteKeyCode.KEYCODE_VOLUME_UP));
        assertTrue(p.supports(RemoteKeyCode.KEYCODE_POWER));
        RemoteKeyInject key=p.key(RemoteKeyCode.KEYCODE_DPAD_CENTER).getRemoteKeyInject();
        assertEquals(RemoteKeyCode.KEYCODE_DPAD_CENTER,key.getKeyCode());
        assertEquals(RemoteDirection.SHORT,key.getDirection());
        assertFalse(p.supports(RemoteKeyCode.KEYCODE_UNKNOWN));
    }
    @Test public void respondsToPingAndRejectsBadOrder()throws Exception{
        NativeRemoteProtocol p=new NativeRemoteProtocol();
        assertEquals(123,p.handle(RemoteMessage.newBuilder().setRemotePingRequest(
            RemotePingRequest.newBuilder().setVal1(123)).build()).getRemotePingResponse().getVal1());
        try{p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder()).build());fail();}
        catch(IOException expected){}
        try{p.key(RemoteKeyCode.KEYCODE_HOME);fail();}catch(IOException expected){}
    }
}
