package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoLightMotionTest {
    @Test public void allProfilesHaveBoundedLoopingLightAndNeutralMotionOff() {
        for(PhotoLightMotion.Kind kind:PhotoLightMotion.Kind.values())
            for(int band=0;band<2;band++){
                assertEquals(0,PhotoLightMotion.alpha(kind,band,12,0));
                assertEquals(0,PhotoLightMotion.alpha(kind,band,12,Float.NaN));
                assertEquals(PhotoLightMotion.alpha(kind,band,0,1),PhotoLightMotion.alpha(kind,band,600,1));
                int first=PhotoLightMotion.alpha(kind,band,0,1);
                boolean varied=false;
                for(int t=0;t<600;t++){
                    int a=PhotoLightMotion.alpha(kind,band,t,1);
                    assertTrue(a>=0&&a<=255);varied|=a!=first;
                }
                assertTrue(varied);
            }
    }
    @Test public void colorMasksRespectProtectedRegions() {
        assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,0xff20d080,.5f,.5f,0));
        assertNotEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,0xff20d080,.25f,.2f,0));
        assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.SPACE,0xffffffff,.5f,.5f,0));
        assertNotEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.SPACE,0xffb04080,.25f,.5f,0));
        assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.ABSTRACT,0xff101010,.5f,.5f,0));
    }
}
