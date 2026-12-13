package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class TvActionTest {
    @Test public void stableIdsRoundTrip() {
        for (TvAction action : TvAction.values())
            assertSame(action, TvAction.parse(action.id));
    }
    @Test public void unknownOrArbitraryTargetsAreNotCommands() {
        for (String id : new String[]{null, "", "mute", "mytv:unknown", "mytv:volume_up ",
                "action:android.settings.SETTINGS", "com.example.app", "input:HDMI1"})
            assertNull(TvAction.parse(id));
    }
    @Test public void reservedNamespaceCannotFallThroughToAppLaunch() {
        assertTrue(TvAction.reserved("mytv:unknown"));
        assertTrue(TvAction.reserved(TvAction.TRICOLOR.id));
        assertFalse(TvAction.reserved(null));
        assertFalse(TvAction.reserved("com.example.app"));
    }
}
