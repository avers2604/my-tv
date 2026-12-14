package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientSafetyTest {
    @Test public void manualModeAndFailureLatchAreIndependent(){
        AmbientSafety s=new AmbientSafety();
        assertFalse(s.staticOnly());
        s.manual(true);assertTrue(s.staticOnly());
        s.manual(false);assertFalse(s.staticOnly());
        assertTrue(s.fail());assertTrue(s.staticOnly());
        for(int i=0;i<1000;i++){
            s.manual(i%2==0);assertFalse(s.fail());assertTrue(s.staticOnly());
        }
        assertFalse(new AmbientSafety().staticOnly());
    }
}
