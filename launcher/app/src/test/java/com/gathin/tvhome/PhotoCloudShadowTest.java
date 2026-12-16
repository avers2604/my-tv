package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoCloudShadowTest {
    @Test public void onlyFoliagePermissionAllowsShadow(){
        for(int a=0;a<=255;a+=5)for(int g=0;g<=255;g+=5)
            for(int f=0;f<2;f++)for(int x=0;x<=20;x++){
                int pixel=PhotoCloudShadow.pixel((a<<24)|(g<<8),x/20f,.6f,f);
                assertTrue((pixel>>>24)<=Math.round(48f*a*g/65025f));
                if(a==0||g==0)assertEquals(0,pixel);
                assertEquals(0,PhotoCloudShadow.pixel((a<<24)|0x00ff0000|(g<<8),x/20f,.6f,f));
            }
    }
    @Test public void shadowsDisappearInClearOvercastAndNight(){
        for(int i=0;i<=100;i++){
            float v=i/100f;
            assertEquals(0,PhotoCloudShadow.opacity(0,v));
            assertEquals(0,PhotoCloudShadow.opacity(1,v));
            assertEquals(0,PhotoCloudShadow.opacity(v,1));
            assertTrue(PhotoCloudShadow.opacity(v,0)<=255);
        }
        assertEquals(255,PhotoCloudShadow.opacity(.5f,0));
    }
    @Test public void framesAreDistinctAndLoopContinuously(){
        assertNotEquals(PhotoCloudShadow.pixel(0xff00ff00,.3f,.6f,0),
                        PhotoCloudShadow.pixel(0xff00ff00,.3f,.6f,1));
        for(int t=-600;t<=600;t++){
            float v=PhotoCloudShadow.blend(t);
            assertTrue(v>=0&&v<=1);
            assertEquals(v,PhotoCloudShadow.blend(t+600),1e-6f);
        }
    }
    @Test public void invalidInputsAreSafe(){
        assertEquals(0,PhotoCloudShadow.pixel(-1,Float.NaN,0,0));
        assertEquals(0,PhotoCloudShadow.pixel(-1,.5f,.5f,2));
        assertEquals(0,PhotoCloudShadow.opacity(Float.NaN,0));
        assertEquals(0f,PhotoCloudShadow.blend(Float.NaN),0f);
    }
}
