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
    @Test public void ambientRecommendationsAlwaysUseCompactLayout() {
        assertTrue(HomeDesign.compactRecommendations(true, false));
        assertTrue(HomeDesign.compactRecommendations(false, true));
        assertFalse(HomeDesign.compactRecommendations(false, false));
    }
    @Test public void shelfCannotConsumeDockBudget() {
        assertTrue(HomeDesign.fitsCompactShelf(300, 180, 110));
        assertFalse(HomeDesign.fitsCompactShelf(280, 180, 110));
        assertTrue(HomeDesign.fitsCompactShelf(290, 180, 110));
        assertFalse(HomeDesign.fitsCompactShelf(0, 180, 110));
    }
    @Test public void dockPaddingCannotPushDockPastViewport() {
        assertEquals(20, HomeDesign.safeDockPadding(120, 200, 180));
        assertEquals(0, HomeDesign.safeDockPadding(100, 120, 180));
        assertEquals(40, HomeDesign.safeDockPadding(40, 300, 180));
        assertEquals(0, HomeDesign.safeDockPadding(-1, 300, 180));
    }
    @Test public void backupAcceptsOnlyKnownDesigns() {
        assertTrue(HomeDesign.valid(HomeDesign.CLASSIC));
        assertTrue(HomeDesign.valid(HomeDesign.AMBIENT));
        assertFalse(HomeDesign.valid(null));
        assertFalse(HomeDesign.valid("unknown"));
    }
}
