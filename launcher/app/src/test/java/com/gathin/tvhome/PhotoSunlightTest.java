package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoSunlightTest {
    @Test public void sunlightStaysWithinMaskPermission(){
        for(int a=0;a<=255;a+=5)for(int g=0;g<=255;g+=5)
            for(int r=0;r<=255;r+=17)for(int x=0;x<=10;x++){
                int v=PhotoSunlight.pixel((a<<24)|(r<<16)|(g<<8),x/10f,.55f);
                assertTrue((v>>>24)<=Math.round(40f*a*g*(255-r)/(255f*255f*255f)));
                if(a==0||g==0||r==255)assertEquals(0,v);
            }
    }
    @Test public void blockedSunlightIsZero(){
        assertEquals(0,PhotoSunlight.opacity(1,0,0,0,0,25));
        assertEquals(0,PhotoSunlight.opacity(0,1,0,0,0,25));
        assertEquals(0,PhotoSunlight.opacity(0,0,1,0,0,25));
        assertEquals(0,PhotoSunlight.opacity(0,0,0,1,0,25));
        assertEquals(0,PhotoSunlight.opacity(0,0,0,0,1,25));
        assertTrue(PhotoSunlight.opacity(0,0,0,0,0,25)>0);
    }
    @Test public void brightnessIsBoundedPeriodicAndMonotone(){
        for(int i=0;i<=10;i++)for(int j=0;j<=10;j++)for(int k=0;k<=10;k++)
            for(int l=0;l<=10;l++)for(int n=0;n<=10;n++){
                float c=i/10f,r=j/10f,s=k/10f,f=l/10f,night=n/10f;
                int v=PhotoSunlight.opacity(c,r,s,f,night,25);
                assertTrue(v>=0&&v<=255);
                assertEquals(v,PhotoSunlight.opacity(c,r,s,f,night,625));
                if(i<10)assertTrue(v>=PhotoSunlight.opacity((i+1)/10f,r,s,f,night,25));
            }
    }
    @Test public void invalidInputsFailClosed(){
        assertEquals(0,PhotoSunlight.pixel(-1,Float.NaN,0));
        assertEquals(0,PhotoSunlight.opacity(Float.NaN,0,0,0,0,25));
        assertEquals(0,PhotoSunlight.opacity(0,0,0,0,Float.NaN,25));
    }
}
