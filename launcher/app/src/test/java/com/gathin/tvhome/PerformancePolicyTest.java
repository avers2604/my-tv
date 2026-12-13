package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PerformancePolicyTest {
    @Test public void autoDetectsOneGbAndLowRamDevices() {
        assertTrue(PerformancePolicy.lite("auto", false, 1024L * 1024 * 1024));
        assertTrue(PerformancePolicy.lite("auto", true, 4L * 1024 * 1024 * 1024));
        assertFalse(PerformancePolicy.lite("auto", false, 2L * 1024 * 1024 * 1024));
        assertFalse(PerformancePolicy.lite("auto", false, 0));
    }
    @Test public void manualSelectionOverridesDetection() {
        assertTrue(PerformancePolicy.lite("lite", false, 4L * 1024 * 1024 * 1024));
        assertFalse(PerformancePolicy.lite("normal", true, 1024L * 1024 * 1024));
    }
    @Test public void liteCapsWallpaperWithoutUpscalingOrChangingAspect() {
        assertArrayEquals(new int[]{1280,720}, PerformancePolicy.wallpaperTarget(3840,2160,true));
        assertArrayEquals(new int[]{1280,720}, PerformancePolicy.wallpaperTarget(1920,1080,true));
        assertArrayEquals(new int[]{960,540}, PerformancePolicy.wallpaperTarget(960,540,true));
        assertArrayEquals(new int[]{960,720}, PerformancePolicy.wallpaperTarget(1600,1200,true));
        assertArrayEquals(new int[]{3840,2160}, PerformancePolicy.wallpaperTarget(3840,2160,false));
    }
}
