package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class HomeDesignTest {
    @Test public void existingAndUnknownPreferencesKeepClassic() {
        assertFalse(HomeDesign.useAmbient(null, false));
        assertFalse(HomeDesign.useAmbient(HomeDesign.CLASSIC, false));
        assertFalse(HomeDesign.useAmbient("unknown", false));
    }
    @Test public void ambientIsOptInAndRtlFallsBack() {
        assertTrue(HomeDesign.useAmbient(HomeDesign.AMBIENT, false));
        assertFalse(HomeDesign.useAmbient(HomeDesign.AMBIENT, true));
    }
    @Test public void tricolorShortcutRequiresOptInAndConfiguredInput() {
        assertFalse(HomeDesign.showTricolorShortcut(false, "HDMI1"));
        assertFalse(HomeDesign.showTricolorShortcut(true, ""));
        assertFalse(HomeDesign.showTricolorShortcut(true, null));
        assertTrue(HomeDesign.showTricolorShortcut(true, "HDMI1"));
    }
    @Test public void backupAcceptsOnlyKnownDesigns() {
        assertTrue(HomeDesign.valid(HomeDesign.CLASSIC));
        assertTrue(HomeDesign.valid(HomeDesign.AMBIENT));
        assertFalse(HomeDesign.valid(null));
        assertFalse(HomeDesign.valid("unknown"));
    }
}
