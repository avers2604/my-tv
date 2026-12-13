package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RemoteContextTargetTest {
    @Test public void focusedHomeUsesOverrideOtherwiseDefault() {
        String target = RemoteContextTarget.wrap(TvAction.SOUND.id, "app:com.example.video");
        assertEquals("app:com.example.video", RemoteContextTarget.resolve(target, true));
        assertEquals(TvAction.SOUND.id, RemoteContextTarget.resolve(target, false));
    }
    @Test public void unsetOverridePreservesOriginalTimingAndAction() {
        assertEquals(TvAction.SOUND.id, RemoteContextTarget.wrap(TvAction.SOUND.id, null));
        assertNull(RemoteContextTarget.wrap(null, TvAction.SOUND.id));
        assertNull(RemoteContextTarget.wrap(null, null));
    }
    @Test public void malformedInternalTargetsNeverBecomeArbitraryLaunches() {
        assertNull(RemoteContextTarget.resolve("remote-context:action:evil|mytv:mute", false));
        assertNull(RemoteContextTarget.resolve("remote-context:mytv:mute|action:evil", true));
        assertNull(RemoteContextTarget.resolve("remote-context:mytv:mute", true));
    }
}
