package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientLightMotionTest {
    @Test public void fireVariesAndIsPeriodic(){
        float min=1,max=0;
        for(int i=0;i<6000;i++){
            float v=AmbientLightMotion.fire(i*.1f,0);
            assertTrue(v>=0&&v<=1);
            min=Math.min(min,v);max=Math.max(max,v);
        }
        assertTrue(max-min>.25f);
        assertEquals(AmbientLightMotion.fire(0,1),AmbientLightMotion.fire(600,1),.00001f);
    }
    @Test public void causticsAttenuateWithDepthAndLoop(){
        for(int i=0;i<6000;i++){
            float a=AmbientLightMotion.caustic(i*.1f,.42f,0),b=AmbientLightMotion.caustic(i*.1f,.42f,1);
            assertTrue(a>=b&&b>=0&&a<=1);
        }
        assertEquals(AmbientLightMotion.caustic(0,.42f,.5f),AmbientLightMotion.caustic(600,.42f,.5f),.00001f);
    }
    @Test public void fogAndNightAreBounded(){
        for(int i=0;i<6000;i++){
            assertEquals(0,AmbientLightMotion.fogAlpha(i*.1f,2,0,0));
            assertTrue(AmbientLightMotion.fogAlpha(i*.1f,2,1,1)<=AmbientLightMotion.fogAlpha(i*.1f,2,1,0));
        }
        assertEquals(0,AmbientLightMotion.photoShade(0,0,0,0));
        assertTrue(AmbientLightMotion.photoShade(0,0,0,1)>AmbientLightMotion.photoShade(1,1,1,0));
        assertTrue(AmbientLightMotion.photoShade(1,1,1,1)<=170);
    }
}
