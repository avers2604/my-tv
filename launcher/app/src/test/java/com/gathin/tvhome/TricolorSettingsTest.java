package com.gathin.tvhome;

import android.view.KeyEvent;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TricolorSettingsTest {
    @Test public void cecAutoUsesTheOnlyReceiverOnTheSelectedPort() {
        assertNull(TricolorInput.cecTarget(TricolorInput.CEC_AUTO, Collections.emptyList()));
        assertEquals("receiver", TricolorInput.cecTarget(TricolorInput.CEC_AUTO,
                Collections.singletonList("receiver")));
        assertNull(TricolorInput.cecTarget(TricolorInput.CEC_AUTO, Arrays.asList("receiver", "other")));
    }

    @Test public void cecChoiceKeepsThePortWhenTheReceiverDisappears() {
        assertEquals("receiver", TricolorInput.cecTarget("receiver", Arrays.asList("receiver", "other")));
        assertNull(TricolorInput.cecTarget("receiver", Collections.singletonList("other")));
        assertNull(TricolorInput.cecTarget(TricolorInput.CEC_USE_PORT, Collections.singletonList("receiver")));
    }

    @Test public void remoteKeepsNavigationAndReceiverControlsFree() {
        for (int key : new int[]{KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_POWER,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_GUIDE, KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_TV_INPUT,
                KeyEvent.KEYCODE_1}) {
            assertFalse(TricolorRemote.canAssign(key, 123));
        }
        assertTrue(TricolorRemote.canAssign(KeyEvent.KEYCODE_PROG_RED, 0));
        assertTrue(TricolorRemote.canAssign(4062, 242));
    }

    @Test public void remoteUsesTheScanCodeWhenTwoButtonsShareAKeyCode() {
        assertTrue(TricolorRemote.matches(4062, 242, 4062, 242));
        assertFalse(TricolorRemote.matches(4062, 242, 4062, 752));
        assertFalse(TricolorRemote.matches(4062, 242, 4099, 242));
        assertTrue(TricolorRemote.matches(KeyEvent.KEYCODE_UNKNOWN, 752, KeyEvent.KEYCODE_UNKNOWN, 752));
        assertFalse(TricolorRemote.matches(KeyEvent.KEYCODE_UNKNOWN, 0, KeyEvent.KEYCODE_UNKNOWN, 0));
        assertTrue(TricolorRemote.matches(KeyEvent.KEYCODE_VIDEO_APP_1, 0, KeyEvent.KEYCODE_VIDEO_APP_1, 0));
        assertFalse(TricolorRemote.matches(TricolorRemote.UNASSIGNED, 0, KeyEvent.KEYCODE_VIDEO_APP_1, 0));
    }
}
