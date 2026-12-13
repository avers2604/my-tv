package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AvTestSignalTest {
    @Test public void patternsHaveBoundedNavigationAndAudioOnlyAtEnd() {
        assertEquals(0, AvTestSignal.next(0, -1));
        assertEquals(AvTestSignal.COUNT - 1, AvTestSignal.next(AvTestSignal.COUNT - 1, 1));
        for (int i = 0; i < AvTestSignal.COUNT; i++)
            assertEquals(i >= AvTestSignal.LEFT, AvTestSignal.isAudio(i));
    }

    @Test public void stereoSignalIsQuietFiniteAndOnlyInSelectedChannel() {
        for (boolean right : new boolean[]{false, true}) {
            short[] pcm = AvTestSignal.tone(right);
            assertEquals(AvTestSignal.FRAMES * 2, pcm.length);
            int peak = 0;
            for (int i = 0; i < pcm.length; i += 2) {
                assertEquals(0, pcm[i + (right ? 0 : 1)]);
                peak = Math.max(peak, Math.abs(pcm[i + (right ? 1 : 0)]));
            }
            assertTrue(peak > 1000 && peak <= 2622);
            assertEquals(0, pcm[0]); assertEquals(0, pcm[1]);
            assertEquals(0, pcm[pcm.length - 1]); assertEquals(0, pcm[pcm.length - 2]);
        }
    }

    @Test public void grayscaleIncludesFullRangeAndSortedSteps() {
        int[] values = AvTestSignal.grayscale(11);
        assertEquals(0, values[0]); assertEquals(255, values[10]);
        for (int i = 1; i < values.length; i++) assertTrue(values[i] > values[i-1]);
    }
}
