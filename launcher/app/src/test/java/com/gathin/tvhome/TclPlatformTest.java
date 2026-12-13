package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class TclPlatformTest {
    @Test public void identifiesObservedFirmwareStrings() {
        assertEquals(TclPlatform.R51MT05, TclPlatform.detect("TCL", "TCL", "V8-R51MT05-LF1V496.020729"));
        assertEquals(TclPlatform.T221T01, TclPlatform.detect("TCL", "TCL", "V8-T221T01-LF1V108.000193"));
        assertEquals(TclPlatform.R51MT05, TclPlatform.detect("tcl", "", "r51mt05"));
    }
    @Test public void iffalconBrandRequiresActualFirmwareEvidence() {
        assertEquals(TclPlatform.R51MT05, TclPlatform.detect("iFFALCON", "iFFALCON", "V8-R51MT05-LF1V496.020729"));
        assertEquals(TclPlatform.R51MT05, TclPlatform.detect("TCL", "iFFALCON", "R51MT05"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("iFFALCON", "iFFALCON", "iFF65Q72"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("iFFALCON", "iFFALCON", "iFF50Q72"));
    }
    @Test public void genericOrOtherModelsDoNotImplyFamily() {
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("TCL", "TCL", "Smart TV Pro", "RP1A.200622.001"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("TCL", "TCL", "R51MT02", "T221T05"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("TCL", "TCL", "R51MT050"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("Other", "Other", "R51MT05"));
        assertEquals(TclPlatform.UNKNOWN, TclPlatform.detect("TCL", "TCL", "R51MT05", "T221T01"));
    }
}
