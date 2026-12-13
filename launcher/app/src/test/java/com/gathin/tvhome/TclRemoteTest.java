package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Test;

public class TclRemoteTest {
    @Test
    public void matchesThreeReportedButtonsWithoutTakingOtherKeys() {
        assertEquals(TclRemote.QUICK_SETTINGS, TclRemote.target(4077, 233));
        assertEquals(TclRemote.V2RAY_TUN, TclRemote.target(4140, 748));
        assertEquals(TclRemote.RUTUBE, TclRemote.target(4057, 236));
        assertNull(TclRemote.target(4077, 0));
        assertNull(TclRemote.target(4140, 236));
        assertNull(TclRemote.target(4058, 236));
    }

    @Test
    public void sourcesCanUseFirmwareKeysAndKeepTheThreeShortcuts() {
        assertTrue(SourceRemote.canAssign(KeyEvent.KEYCODE_TV_INPUT, 0));
        assertTrue(SourceRemote.canAssign(4200, 227));
        assertTrue(SourceRemote.matches(4200, 227, 4200, 227));
        assertFalse(SourceRemote.matches(4200, 227, 4200, 748));
        assertFalse(SourceRemote.canAssign(4077, 233));
        assertFalse(SourceRemote.canAssign(KeyEvent.KEYCODE_DPAD_CENTER, 0));
    }
}
