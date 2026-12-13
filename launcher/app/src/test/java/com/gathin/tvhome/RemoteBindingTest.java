package com.gathin.tvhome;

import android.view.KeyEvent;
import org.junit.Test;
import static org.junit.Assert.*;

public class RemoteBindingTest {
    @Test public void onlyExplicitSpareKeyFamiliesAreAllowed() {
        assertTrue(RemoteBinding.eligible(KeyEvent.KEYCODE_PROG_RED));
        assertTrue(RemoteBinding.eligible(KeyEvent.KEYCODE_F12));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_HOME));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_POWER));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_DPAD_CENTER));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_VOLUME_UP));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_TV_INPUT));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_BUTTON_1));
        assertFalse(RemoteBinding.eligible(4077));
    }
    @Test public void validBindingRoundTripsWithExactScan() {
        RemoteBinding b = new RemoteBinding(KeyEvent.KEYCODE_PROG_RED, 398, TvAction.PICTURE.id, TvAction.SOUND.id);
        RemoteBinding restored = RemoteBinding.decode(b.encode());
        assertNotNull(restored);
        assertTrue(restored.matches(KeyEvent.KEYCODE_PROG_RED, 398));
        assertFalse(restored.matches(KeyEvent.KEYCODE_PROG_RED, 399));
        assertEquals(TvAction.SOUND.id, restored.hold);
    }
    @Test public void brandedButtonsRequireExplicitLabelAndCapturedScan() {
        assertFalse(RemoteBinding.eligible(4062, 0, "IVI"));
        assertFalse(RemoteBinding.eligible(4062, 233, ""));
        assertTrue(RemoteBinding.eligible(4062, 233, "IVI"));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_POWER, 233, "IVI"));
        assertFalse(RemoteBinding.eligible(KeyEvent.KEYCODE_BUTTON_1, 233, "Media"));
        RemoteBinding b = RemoteBinding.decode("4062|233|mytv:picture_settings||IVI");
        assertNotNull(b);
        assertEquals("IVI", RemoteBinding.decode(b.encode()).physical);
        assertNull(RemoteBinding.decode("4062|233|mytv:picture_settings||unknown"));
        assertNotNull(RemoteBinding.decode("183|0|mytv:picture_settings|"));
    }
    @Test public void doubleActionIsOptionalAndOldRecordsStayReadable() {
        RemoteBinding old = RemoteBinding.decode("183|0|mytv:picture_settings||");
        assertNotNull(old); assertNull(old.twice);
        RemoteBinding next = new RemoteBinding(old.key, old.scan, old.tap, null, "", TvAction.SOUND.id);
        assertEquals(TvAction.SOUND.id, RemoteBinding.decode(next.encode()).twice);
        assertNull(RemoteBinding.decode("183|0|mytv:picture_settings|||mytv:unknown"));
    }
    @Test public void rejectsUnknownTargetsAndProtectedKeys() {
        assertNull(RemoteBinding.decode("3|0|mytv:volume_up|"));
        assertNull(RemoteBinding.decode("183|0|action:android.settings.SETTINGS|"));
        assertNull(RemoteBinding.decode("183|0|mytv:picture_settings|mytv:unknown"));
        assertNull(RemoteBinding.decode("183|-1|mytv:picture_settings|"));
        assertNull(RemoteBinding.decode("bad"));
    }
}
