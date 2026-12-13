package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AvCapabilityFormatTest {
    @Test public void hdrNamesRetainUnknownTypes() {
        assertEquals("Dolby Vision, HDR10, HLG, HDR10+, #99",
                AvCapabilityFormat.hdr(new int[]{1,2,3,4,99}));
    }
    @Test public void noAdvertisedTypesAreNotReportedAsSupported() {
        assertEquals("", AvCapabilityFormat.hdr(new int[0]));
        assertEquals("", AvCapabilityFormat.hdr(null));
    }
    @Test public void audioDeviceLabelsKeepUnknownTypes() {
        assertEquals("HDMI ARC", AvCapabilityFormat.output(10));
        assertEquals("HDMI eARC", AvCapabilityFormat.output(29));
        assertEquals("S/PDIF", AvCapabilityFormat.output(13));
        assertEquals("#99", AvCapabilityFormat.output(99));
    }
    @Test public void descriptorLabelsAreBoundedAndSingleLine() {
        assertEquals("a b", AvCapabilityFormat.safe("a\nb"));
        assertEquals("", AvCapabilityFormat.safe(null));
        assertEquals(120, AvCapabilityFormat.safe(new String(new char[200]).replace('\0', 'a')).length());
    }
}
