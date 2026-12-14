package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoNatureMotionTest {
    @Test public void skyMaskAndLoopAreRespected(){
        for(int frame=0;frame<8;frame++)for(int x=0;x<100;x++)for(int y=0;y<40;y++){
            float u=x/100f,v=y/40f;
            assertEquals(0,PhotoNatureMotion.skyPixel(0xff000000,u,v,frame));
            assertTrue((PhotoNatureMotion.skyPixel(0xff800000,u,v,frame)>>>24)<=109);
            assertEquals(PhotoNatureMotion.skyPixel(0xffff0000,u,v,frame),
                PhotoNatureMotion.skyPixel(0xffff0000,u,v,frame+8));
        }
        assertEquals(PhotoNatureMotion.framePosition(0),PhotoNatureMotion.framePosition(600),0);
        assertEquals(0,PhotoNatureMotion.cloudAlpha(0,0));
        assertTrue(PhotoNatureMotion.cloudAlpha(1,1)<PhotoNatureMotion.cloudAlpha(1,0));
    }
    @Test public void foregroundParticlesStayBounded(){
        for(int t=0;t<=6000;t++)for(int i=0;i<8;i++){
            float p=PhotoNatureMotion.leafProgress(t*.1f,i,.3f);
            float a=PhotoNatureMotion.leafFade(p),d=PhotoNatureMotion.leafDrift(p,i,1);
            float f=PhotoNatureMotion.foamPulse(t*.1f,i);
            assertTrue(p>=0&&p<1&&a>=0&&a<=1&&Math.abs(d)<=.074f&&f>=0&&f<=1);
        }
        assertEquals(0,PhotoNatureMotion.leafFade(0),0);
        assertEquals(0,PhotoNatureMotion.leafFade(1),0);
    }
}
