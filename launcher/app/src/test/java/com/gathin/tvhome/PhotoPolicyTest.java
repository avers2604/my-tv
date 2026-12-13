package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoPolicyTest {
    @Test public void restrictsFormatsAndInputSize(){
        assertTrue(PhotoPolicy.accepts("image/jpeg",1));
        assertTrue(PhotoPolicy.accepts("image/png",PhotoPolicy.MAX_BYTES));
        assertTrue(PhotoPolicy.accepts("image/webp",1024));
        assertFalse(PhotoPolicy.accepts("image/gif",100));
        assertFalse(PhotoPolicy.accepts("video/mp4",100));
        assertFalse(PhotoPolicy.accepts("image/jpeg",0));
        assertFalse(PhotoPolicy.accepts("image/jpeg",PhotoPolicy.MAX_BYTES+1));
    }
    @Test public void sampleBoundsAndOrientation(){
        assertEquals(2,PhotoPolicy.sample(3840,2160,1920,1080,1));
        assertEquals(2,PhotoPolicy.sample(2160,3840,1920,1080,6));
        assertEquals(4,PhotoPolicy.sample(3840,2160,1280,720,1));
        assertEquals(1,PhotoPolicy.sample(100,50,1280,720,1));
        assertEquals(0,PhotoPolicy.sample(20000,100,1280,720,1));
        assertEquals(0,PhotoPolicy.sample(10000,10000,1280,720,1));
        assertEquals(0,PhotoPolicy.sample(0,100,1280,720,1));
    }
    @Test public void darkBackgroundAndOrientation(){
        assertEquals(0xff1f1000,PhotoPolicy.background(0xffff8000));
        assertEquals(0xff000000,PhotoPolicy.background(0xff000000));
        for(int i=1;i<=8;i++)assertEquals(i>=5,PhotoPolicy.swapped(i));
    }
}
