package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;
public class CameraInsetPolicyTest {
    @Test public void fitsSmallAndLargeTvWindows(){
        assertArrayEquals(new int[]{0,0},CameraInsetPolicy.size(0,720,1));
        assertArrayEquals(new int[]{0,0},CameraInsetPolicy.size(320,180,1));
        assertArrayEquals(new int[]{360,203},CameraInsetPolicy.size(1280,720,1));
        int[] fit=CameraInsetPolicy.size(1920,1080,2);
        assertTrue(fit[0]>0);assertTrue(fit[0]<=1920*.34);assertTrue(fit[1]+176<=1080*.60);
    }
    @Test public void neverOpensOutsideFocusedResumedHome(){
        assertTrue(CameraInsetPolicy.mayOpen(true,true,false));
        assertFalse(CameraInsetPolicy.mayOpen(false,true,false));
        assertFalse(CameraInsetPolicy.mayOpen(true,false,false));
        assertFalse(CameraInsetPolicy.mayOpen(true,true,true));
    }
}
