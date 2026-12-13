package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class HomeLiveWallpaperTest {
    @Test public void defaultsToExistingWallpaperAndRejectsUnknownValues(){
        assertFalse(HomeLiveWallpaper.enabled(null));
        assertFalse(HomeLiveWallpaper.enabled("static"));
        assertFalse(HomeLiveWallpaper.enabled("other"));
        assertTrue(HomeLiveWallpaper.enabled("live_weather"));
    }
    @Test public void animationRespectsExplicitMotionPreference(){
        assertTrue(HomeLiveWallpaper.animated(true,false));
        assertFalse(HomeLiveWallpaper.animated(true,true));
        assertFalse(HomeLiveWallpaper.animated(false,false));
    }
}
