package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WatchingTest {
    @Test public void resumePointRequiresSomeUnfinishedPlayback() {
        assertFalse(Watching.unfinished(0, 1000));
        assertFalse(Watching.unfinished(1000, 1000));
        assertFalse(Watching.unfinished(2000, 1000));
        assertTrue(Watching.unfinished(700, 1000));
        assertTrue(Watching.unfinished(700, 0));
    }

    @Test public void progressClampsOvershootAndHandlesUnknownDuration() {
        assertEquals(70, Watching.percent(700, 1000));
        assertEquals(100, Watching.percent(2000, 1000));
        assertEquals(0, Watching.percent(700, 0));
        assertEquals(0, Watching.percent(-1, 1000));
    }

    @Test public void publishedResumeTargetStaysInsideItsOwnApp() {
        assertTrue(Watching.publisherMatches("a.tv", null, null));
        assertTrue(Watching.publisherMatches("a.tv", "a.tv", "a.tv"));
        assertFalse(Watching.publisherMatches("a.tv", "other.tv", null));
        assertFalse(Watching.publisherMatches("a.tv", null, "other.tv"));
        assertFalse(Watching.publisherMatches(null, null, null));
        assertTrue(Watching.usableScheme("https"));
        assertTrue(Watching.usableScheme("jellyfin"));
        assertFalse(Watching.usableScheme("file"));
        assertFalse(Watching.usableScheme("intent"));
        assertFalse(Watching.usableScheme(null));
    }
}
