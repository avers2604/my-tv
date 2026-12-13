package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WallpaperLoadPolicyTest {
    @Test public void cacheOnlyBoundedOrdinaryThemeImages(){
        assertTrue(WallpaperLoadPolicy.glide(false,"image/jpeg",100,3840,2160,1920,1080));
        assertTrue(WallpaperLoadPolicy.glide(false,"image/png",100,1920,1080,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(true,"image/jpeg",100,3840,2160,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(false,"image/gif",100,1920,1080,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(false,"image/jpeg",100,100,100,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(false,"image/jpeg",11L*1024*1024,1920,1080,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(false,"image/jpeg",100,8000,8000,1920,1080));
        assertFalse(WallpaperLoadPolicy.glide(false,"image/jpeg",100,20000,100,100,100));
    }
    @Test public void cacheKeyTracksSourceRevisionAndColorFormat(){
        String original=WallpaperLoadPolicy.signature(100,200,true);
        assertEquals(original,WallpaperLoadPolicy.signature(100,200,true));
        assertNotEquals(original,WallpaperLoadPolicy.signature(101,200,true));
        assertNotEquals(original,WallpaperLoadPolicy.signature(100,201,true));
        assertNotEquals(original,WallpaperLoadPolicy.signature(100,200,false));
    }
    @Test public void resumePrefersSavedPictureBeforeRotation(){
        assertTrue(WallpaperLoadPolicy.keepPrevious(false,true,true));
        assertTrue(WallpaperLoadPolicy.keepPrevious(true,true,false));
        assertFalse(WallpaperLoadPolicy.keepPrevious(true,true,true));
        assertFalse(WallpaperLoadPolicy.keepPrevious(false,false,false));
    }
}
