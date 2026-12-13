package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class AvOutputPolicyTest {
    @Test public void reportsArcOnlyForArcOutputTypes() {
        assertTrue(AvOutputPolicy.arcReported(new int[]{2, 10}));
        assertTrue(AvOutputPolicy.arcReported(new int[]{29}));
        assertFalse(AvOutputPolicy.arcReported(new int[]{2, 9, 13}));
        assertFalse(AvOutputPolicy.arcReported(null));
    }
    @Test public void encodingsAreReportedWithoutInventingSupport() {
        assertEquals("PCM 16-bit, Dolby Digital (AC-3), #99", AvOutputPolicy.encodings(new int[]{2, 5, 5, 99}));
        assertEquals("", AvOutputPolicy.encodings(new int[0]));
        assertEquals("", AvOutputPolicy.encodings(null));
    }
}
