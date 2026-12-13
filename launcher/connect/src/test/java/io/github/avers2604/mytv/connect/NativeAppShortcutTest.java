package io.github.avers2604.mytv.connect;

import java.io.IOException;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
import remote.Remotemessage.*;

public class NativeAppShortcutTest {
    @Test public void acceptsOnlyPackageIdentifiers(){
        assertEquals("market://launch?id=com.vk.tv",NativeAppShortcut.link("com.vk.tv"));
        for(String bad:new String[]{"https://example.com","intent://app","com.app&x=1","com.app?x","com..app","com.app/","com.app\n","single"})
            assertNull(NativeAppShortcut.link(bad));
        assertNull(NativeAppShortcut.of("x|y","com.vk.tv"));
        assertNull(NativeAppShortcut.of("x\ny","com.vk.tv"));
    }
    @Test public void favoritesAreBoundedAndDeduplicated(){
        NativeAppShortcut a=NativeAppShortcut.of("VK","com.vk.tv");
        assertEquals("com.vk.tv",NativeAppShortcut.decode(a.encode()).pkg);
        List<NativeAppShortcut> list=new ArrayList<>();
        for(int i=0;i<12;i++)list.add(NativeAppShortcut.of("App "+i,"com.test.app"+i));
        assertNull(NativeAppShortcut.update(list,a));
        assertEquals(12,NativeAppShortcut.update(list,NativeAppShortcut.of("Rename","com.test.app0")).size());
        assertEquals(11,NativeAppShortcut.remove(list,"com.test.app0").size());
    }
    @Test public void appLinksRequireNegotiatedFeatureAndReady()throws Exception{
        NativeRemoteProtocol p=new NativeRemoteProtocol();
        assertFalse(p.supportsApps());
        p.handle(RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder().setCode1(3|512)).build());
        assertFalse(p.supportsApps());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder()).build());
        assertTrue(p.supportsApps());
        assertEquals("market://launch?id=com.vk.tv",p.app("com.vk.tv").getRemoteAppLinkLaunchRequest().getAppLink());
        try{p.app("intent://x");fail();}catch(IOException expected){}
        p.handle(RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder().setCode1(3)).build());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder()).build());
        assertFalse(p.supportsApps());
    }
}
